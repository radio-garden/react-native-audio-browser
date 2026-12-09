@preconcurrency import AVFoundation
import CoreMedia
import Foundation
import Testing

@testable import AudioBrowserTestable

@Suite("AudioTapHub")
struct AudioTapHubTests {
  /// @canon spec-a-tap-attaches-only-while-a-consumer-is-subscribed
  @Test @MainActor func tapAttachesOnlyWhileAConsumerIsSubscribed() async throws {
    guard #available(macOS 15.0, iOS 18.0, *) else { return }
    let hub = AudioTapHub(isSupported: true)
    let demand = DemandRecorder()
    var attachCount = 0
    var detachCount = 0
    var sessionID: UInt64?

    let registration = try #require(
      hub.registerEngine { demanded in
        demand.record(demanded)
        if demanded {
          if sessionID == nil {
            attachCount += 1
            let id = hub.beginSession()
            sessionID = id
            _ = hub.prepareSession(id, format: standardFloatFormat(), maxFrames: 256, slotCount: 4)
          }
        } else if let current = sessionID {
          detachCount += 1
          sessionID = nil
          hub.endSession(current)
        }
      },
    )
    #expect(!registration.hasConsumers)
    #expect(attachCount == 0)
    #expect(detachCount == 0)

    let c1 = RecordingConsumer()
    let c2 = RecordingConsumer()

    let sub1 = hub.subscribe(c1)
    try await demand.waitForCount(1)
    #expect(demand.entries == [true])
    #expect(attachCount == 1)
    #expect(detachCount == 0)
    try await c1.waitForEventCount(1)

    let sub2 = hub.subscribe(c2)
    await Task.yield()
    #expect(demand.entries == [true])
    #expect(attachCount == 1)
    #expect(detachCount == 0)

    sub1.cancel()
    await Task.yield()
    #expect(demand.entries == [true])
    #expect(attachCount == 1)
    #expect(detachCount == 0)

    sub2.cancel()
    try await demand.waitForCount(2)
    #expect(demand.entries == [true, false])
    #expect(attachCount == 1)
    #expect(detachCount == 1)
    hub.unregisterEngine(token: registration.token)
  }

  /// @canon spec-a-consumer-sees-prepare-before-buffers-and-reset-on-stream-change
  @Test @MainActor func consumerSeesPrepareBeforeBuffersAndResetOnStreamChange() async throws {
    guard #available(macOS 15.0, iOS 18.0, *) else { return }
    let hub = AudioTapHub(isSupported: true)
    _ = hub.registerEngine { _ in }
    let consumer = RecordingConsumer()
    let sub = hub.subscribe(consumer)
    defer { sub.cancel() }

    let format = standardFloatFormat()
    let session1 = hub.beginSession()
    let ring1 = try #require(hub.prepareSession(session1, format: format, maxFrames: 512, slotCount: 8))

    let pcm1 = makePCMBuffer(format: format, frames: 128, leftValue: 0.25, rightValue: -0.5)
    let pts1 = CMTime(value: 1000, timescale: 48_000)
    #expect(ring1.write(bufferList: pcm1.audioBufferList, frameCount: 128, presentationTime: pts1))

    try await consumer.waitForEventCount(2)
    #expect(consumer.events == [
      .prepare(sampleRate: 48_000, channels: 2, commonFormat: .pcmFormatFloat32, interleaved: false),
      .buffer(frameLength: 128, ptsValue: 1000, ptsTimescale: 48_000, firstSampleL: 0.25, firstSampleR: -0.5),
    ])

    hub.endSession(session1)
    try await consumer.waitForEventCount(3)
    #expect(consumer.events.last == .reset)

    let format2 = standardFloatFormat(sampleRate: 44_100, channels: 1)
    let session2 = hub.beginSession()
    let ring2 = try #require(hub.prepareSession(session2, format: format2, maxFrames: 512, slotCount: 8))
    let pcm2 = makePCMBuffer(format: format2, frames: 64, leftValue: 0.75, rightValue: 0.75)
    #expect(ring2.write(bufferList: pcm2.audioBufferList, frameCount: 64, presentationTime: CMTime(value: 2048, timescale: 44_100)))

    try await consumer.waitForEventCount(5)
    #expect(consumer.events[3] == .prepare(sampleRate: 44_100, channels: 1, commonFormat: .pcmFormatFloat32, interleaved: false))
    #expect(consumer.events[4] == .buffer(frameLength: 64, ptsValue: 2048, ptsTimescale: 44_100, firstSampleL: 0.75, firstSampleR: 0.75))
  }

  /// @canon spec-a-superseded-stream-cannot-deliver-to-its-successor
  @Test @MainActor func supersededStreamCannotDeliverToItsSuccessor() async throws {
    guard #available(macOS 15.0, iOS 18.0, *) else { return }
    let hub = AudioTapHub(isSupported: true)
    _ = hub.registerEngine { _ in }
    let consumer = RecordingConsumer()
    let sub = hub.subscribe(consumer)
    defer { sub.cancel() }

    let format = standardFloatFormat()
    let session1 = hub.beginSession()
    let ring1 = try #require(hub.prepareSession(session1, format: format, maxFrames: 256, slotCount: 8))
    try await consumer.waitForEventCount(1)

    let session2 = hub.beginSession()

    let staleBuffer = makePCMBuffer(format: format, frames: 64, leftValue: 0.9, rightValue: 0.9)
    #expect(!ring1.write(bufferList: staleBuffer.audioBufferList, frameCount: 64, presentationTime: .zero))
    #expect(hub.prepareSession(session1, format: format, maxFrames: 256, slotCount: 4) == nil)

    let ring2 = try #require(hub.prepareSession(session2, format: format, maxFrames: 256, slotCount: 8))
    hub.endSession(session1)
    let freshBuffer = makePCMBuffer(format: format, frames: 64, leftValue: 0.125, rightValue: -0.125)
    #expect(ring2.write(bufferList: freshBuffer.audioBufferList, frameCount: 64, presentationTime: CMTime(value: 500, timescale: 48_000)))

    try await consumer.waitForEventCount(4)
    #expect(consumer.events == [
      .prepare(sampleRate: 48_000, channels: 2, commonFormat: .pcmFormatFloat32, interleaved: false),
      .reset,
      .prepare(sampleRate: 48_000, channels: 2, commonFormat: .pcmFormatFloat32, interleaved: false),
      .buffer(frameLength: 64, ptsValue: 500, ptsTimescale: 48_000, firstSampleL: 0.125, firstSampleR: -0.125),
    ])
  }

  /// @canon spec-multiple-consumers-share-one-tap
  @Test @MainActor func multipleConsumersShareOneTap() async throws {
    guard #available(macOS 15.0, iOS 18.0, *) else { return }
    let hub = AudioTapHub(isSupported: true)
    let demand = DemandRecorder()
    _ = hub.registerEngine { demand.record($0) }

    let c1 = RecordingConsumer()
    let c2 = RecordingConsumer()
    let sub1 = hub.subscribe(c1)
    let sub2 = hub.subscribe(c2)
    defer {
      sub1.cancel()
      sub2.cancel()
    }
    try await demand.waitForCount(1)
    #expect(demand.entries == [true])

    let format = standardFloatFormat()
    let session = hub.beginSession()
    let ring = try #require(hub.prepareSession(session, format: format, maxFrames: 256, slotCount: 8))
    let pcm = makePCMBuffer(format: format, frames: 64, leftValue: 0.5, rightValue: -0.25)
    #expect(ring.write(bufferList: pcm.audioBufferList, frameCount: 64, presentationTime: CMTime(value: 42, timescale: 48_000)))
    try await c1.waitForEventCount(2)
    try await c2.waitForEventCount(2)
    hub.endSession(session)

    try await c1.waitForEventCount(3)
    try await c2.waitForEventCount(3)
    #expect(c1.events == c2.events)
    #expect(c1.events == [
      .prepare(sampleRate: 48_000, channels: 2, commonFormat: .pcmFormatFloat32, interleaved: false),
      .buffer(frameLength: 64, ptsValue: 42, ptsTimescale: 48_000, firstSampleL: 0.5, firstSampleR: -0.25),
      .reset,
    ])
  }

  /// @canon spec-an-unsupported-os-reports-unavailable-and-never-attaches
  @Test @MainActor func anUnsupportedOSReportsUnavailableAndNeverAttaches() async {
    guard #available(macOS 15.0, iOS 18.0, *) else { return }
    let hub = AudioTapHub(isSupported: false)
    let demand = DemandRecorder()
    let registration = hub.registerEngine { demand.record($0) }
    #expect(!hub.isSupported)
    #expect(registration?.hasConsumers != true)

    let consumer = RecordingConsumer()
    let sub = hub.subscribe(consumer)
    let session = hub.beginSession()
    #expect(hub.prepareSession(session, format: standardFloatFormat(), maxFrames: 256) == nil)
    await Task.yield()

    #expect(demand.entries.isEmpty)
    #expect(consumer.events.isEmpty)
    sub.cancel()

    if !AudioTapHub.defaultIsSupported {
      #expect(!AudioTap.isSupported)
      let globalSub = AudioTap.subscribe(consumer)
      globalSub.cancel()
      #expect(consumer.events.isEmpty)
    }
  }

  /// @canon spec-buffers-deliver-off-the-audio-thread-in-order
  @Test @MainActor func buffersDeliverOffTheAudioThreadInOrder() async throws {
    guard #available(macOS 15.0, iOS 18.0, *) else { return }
    let hub = AudioTapHub(isSupported: true)
    _ = hub.registerEngine { _ in }
    let writerQueueKey = DispatchSpecificKey<Void>()
    let writerQueue = DispatchQueue(label: "test.audio-writer")
    writerQueue.setSpecific(key: writerQueueKey, value: ())
    let consumer = RecordingConsumer(hub: hub, forbiddenWriterQueueKey: writerQueueKey)
    let sub = hub.subscribe(consumer)
    defer { sub.cancel() }

    let format = standardFloatFormat()
    let session = hub.beginSession()
    let ring = try #require(hub.prepareSession(session, format: format, maxFrames: 256, slotCount: 16))

    await withCheckedContinuation { (continuation: CheckedContinuation<Void, Never>) in
      writerQueue.async {
        for i in 0 ..< 8 {
          let pcm = makePCMBuffer(format: format, frames: 100, leftValue: Float(i) * 0.1, rightValue: Float(i) * -0.1)
          let pts = CMTime(value: CMTimeValue(i * 100), timescale: 48_000)
          _ = ring.write(bufferList: pcm.audioBufferList, frameCount: 100, presentationTime: pts)
        }
        continuation.resume()
      }
    }

    try await consumer.waitForEventCount(9)
    hub.endSession(session)
    try await consumer.waitForEventCount(10)

    #expect(consumer.isMainThreadFlags.allSatisfy { !$0 })
    #expect(consumer.onWriterQueueFlags.allSatisfy { !$0 })
    #expect(consumer.onDeliveryQueueFlags.allSatisfy { $0 == true })

    var expected: [TapEvent] = [
      .prepare(sampleRate: 48_000, channels: 2, commonFormat: .pcmFormatFloat32, interleaved: false),
    ]
    for i in 0 ..< 8 {
      expected.append(
        .buffer(
          frameLength: 100,
          ptsValue: CMTimeValue(i * 100),
          ptsTimescale: 48_000,
          firstSampleL: Float(i) * 0.1,
          firstSampleR: Float(i) * -0.1,
        ),
      )
    }
    expected.append(.reset)
    #expect(consumer.events == expected)
  }

  @Test @MainActor func subscriptionDeinitAndWeakConsumerPruningDetachTap() async throws {
    guard #available(macOS 15.0, iOS 18.0, *) else { return }
    let hub = AudioTapHub(isSupported: true)
    let demand = DemandRecorder()
    _ = hub.registerEngine { demand.record($0) }

    do {
      let consumer = RecordingConsumer()
      let sub = hub.subscribe(consumer)
      try await demand.waitForCount(1)
      #expect(demand.entries == [true])
      _ = sub
    }
    try await demand.waitForCount(2)
    #expect(demand.entries == [true, false])

    var consumer: RecordingConsumer? = RecordingConsumer()
    let retainedSub = hub.subscribe(consumer!)
    try await demand.waitForCount(3)
    #expect(demand.entries == [true, false, true])

    let format = standardFloatFormat()
    let session = hub.beginSession()
    let ring = try #require(hub.prepareSession(session, format: format, maxFrames: 128, slotCount: 4))
    try await consumer?.waitForEventCount(1)

    consumer = nil
    hub.endSession(session)
    try await demand.waitForCount(4)
    #expect(demand.entries == [true, false, true, false])

    let pcm = makePCMBuffer(format: format, frames: 64, leftValue: 0.2, rightValue: 0.3)
    #expect(!ring.write(bufferList: pcm.audioBufferList, frameCount: 64, presentationTime: .zero))
    retainedSub.cancel()
  }

  @Test @MainActor func rapidUnsubscribeAndResubscribeKeepsActiveStreamAlive() async throws {
    guard #available(macOS 15.0, iOS 18.0, *) else { return }
    let hub = AudioTapHub(isSupported: true)
    let demand = DemandRecorder()
    _ = hub.registerEngine { demand.record($0) }

    let c1 = RecordingConsumer()
    let sub1 = hub.subscribe(c1)
    try await demand.waitForCount(1)
    #expect(demand.entries == [true])

    let format = standardFloatFormat()
    let session = hub.beginSession()
    let ring = try #require(hub.prepareSession(session, format: format, maxFrames: 256, slotCount: 8))
    try await c1.waitForEventCount(1)

    let c2 = RecordingConsumer()
    sub1.cancel()
    let sub2 = hub.subscribe(c2)
    defer { sub2.cancel() }

    let pts = CMTime(value: 128, timescale: 48_000)
    let pcm = makePCMBuffer(format: format, frames: 64, leftValue: 0.4, rightValue: -0.4)
    #expect(ring.write(bufferList: pcm.audioBufferList, frameCount: 64, presentationTime: pts))

    try await c2.waitForEventCount(2)
    #expect(c2.events == [
      .prepare(sampleRate: 48_000, channels: 2, commonFormat: .pcmFormatFloat32, interleaved: false),
      .buffer(frameLength: 64, ptsValue: 128, ptsTimescale: 48_000, firstSampleL: 0.4, firstSampleR: -0.4),
    ])
    #expect(demand.entries == [true])
  }

  @Test @MainActor func lateJoiningConsumerReceivesPreparedFormatBeforeBuffers() async throws {
    guard #available(macOS 15.0, iOS 18.0, *) else { return }
    let hub = AudioTapHub(isSupported: true)
    _ = hub.registerEngine { _ in }

    let c1 = RecordingConsumer()
    let sub1 = hub.subscribe(c1)
    defer { sub1.cancel() }

    let format = standardFloatFormat()
    let session = hub.beginSession()
    let ring = try #require(hub.prepareSession(session, format: format, maxFrames: 256, slotCount: 8))
    try await c1.waitForEventCount(1)

    let c2 = RecordingConsumer()
    let sub2 = hub.subscribe(c2)
    defer { sub2.cancel() }

    let pcm = makePCMBuffer(format: format, frames: 64, leftValue: 0.4, rightValue: 0.8)
    #expect(ring.write(bufferList: pcm.audioBufferList, frameCount: 64, presentationTime: CMTime(value: 10, timescale: 48_000)))

    try await c2.waitForEventCount(2)
    #expect(c2.events == [
      .prepare(sampleRate: 48_000, channels: 2, commonFormat: .pcmFormatFloat32, interleaved: false),
      .buffer(frameLength: 64, ptsValue: 10, ptsTimescale: 48_000, firstSampleL: 0.4, firstSampleR: 0.8),
    ])
  }

  @Test @MainActor func secondConcurrentEngineRegistrationIsRefusedUntilFirstUnregisters() async throws {
    guard #available(macOS 15.0, iOS 18.0, *) else { return }
    let hub = AudioTapHub(isSupported: true)
    let demand1 = DemandRecorder()
    let demand2 = DemandRecorder()

    let reg1 = try #require(hub.registerEngine { demand1.record($0) })
    #expect(hub.registerEngine { demand2.record($0) } == nil)

    let consumer = RecordingConsumer()
    let sub1 = hub.subscribe(consumer)
    try await demand1.waitForCount(1)
    #expect(demand1.entries == [true])
    #expect(demand2.entries.isEmpty)

    sub1.cancel()
    try await demand1.waitForCount(2)
    #expect(demand1.entries == [true, false])

    hub.unregisterEngine(token: reg1.token)
    let reg2 = try #require(hub.registerEngine { demand2.record($0) })
    let sub2 = hub.subscribe(consumer)
    defer { sub2.cancel() }
    try await demand2.waitForCount(1)
    #expect(demand2.entries == [true])
    #expect(demand1.entries == [true, false])
    hub.unregisterEngine(token: reg2.token)
  }

  @Test @MainActor func restartSessionAndResumeSessionReuseSameRingDroppingPreSeekSlots() async throws {
    guard #available(macOS 15.0, iOS 18.0, *) else { return }
    let hub = AudioTapHub(isSupported: true)
    _ = hub.registerEngine { _ in }
    let consumer = RecordingConsumer()
    let sub = hub.subscribe(consumer)
    defer { sub.cancel() }

    let format = standardFloatFormat()
    let session1 = hub.beginSession()
    let ring = try #require(hub.prepareSession(session1, format: format, maxFrames: 256, slotCount: 2))
    try await consumer.waitForEventCount(1)

    // Pre-seek overflow drops must not leak into post-seek delivery once the epoch advances.
    let preSeek = makePCMBuffer(format: format, frames: 64, leftValue: 0.25, rightValue: -0.25)
    #expect(ring.write(bufferList: preSeek.audioBufferList, frameCount: 64, presentationTime: CMTime(value: 1, timescale: 48_000)))
    #expect(ring.write(bufferList: preSeek.audioBufferList, frameCount: 64, presentationTime: CMTime(value: 2, timescale: 48_000)))
    #expect(!ring.write(bufferList: preSeek.audioBufferList, frameCount: 64, presentationTime: CMTime(value: 3, timescale: 48_000)))
    let session2 = try #require(hub.restartSession(session1))
    try await consumer.waitForEventCount(3)

    let postSeek = makePCMBuffer(format: format, frames: 64, leftValue: 0.75, rightValue: -0.75)
    try await withinTimeLimit(.seconds(5)) {
      while !ring.write(bufferList: postSeek.audioBufferList, frameCount: 64, presentationTime: CMTime(value: 20, timescale: 48_000)) {
        try await Task.sleep(for: .milliseconds(5))
      }
    }

    try await consumer.waitForEventCount(4)
    #expect(consumer.events == [
      .prepare(sampleRate: 48_000, channels: 2, commonFormat: .pcmFormatFloat32, interleaved: false),
      .reset,
      .prepare(sampleRate: 48_000, channels: 2, commonFormat: .pcmFormatFloat32, interleaved: false),
      .buffer(frameLength: 64, ptsValue: 20, ptsTimescale: 48_000, firstSampleL: 0.75, firstSampleR: -0.75, droppedFrames: 0),
    ])

    // Non-invalidating endSession suspends delivery, captures stop while disabled, and resumeSession reuses the slab.
    ring.setCapturing(false)
    hub.endSession(session2, invalidateRing: false)
    try await consumer.waitForEventCount(5)
    #expect(consumer.events.last == .reset)
    #expect(!ring.write(bufferList: preSeek.audioBufferList, frameCount: 64, presentationTime: .zero))

    _ = try #require(hub.resumeSession(ring: ring, format: format))
    ring.setCapturing(true)
    #expect(ring.write(bufferList: postSeek.audioBufferList, frameCount: 64, presentationTime: CMTime(value: 30, timescale: 48_000)))
    try await consumer.waitForEventCount(7)
    #expect(consumer.events[5] == .prepare(sampleRate: 48_000, channels: 2, commonFormat: .pcmFormatFloat32, interleaved: false))
    #expect(consumer.events[6] == .buffer(frameLength: 64, ptsValue: 30, ptsTimescale: 48_000, firstSampleL: 0.75, firstSampleR: -0.75))
  }

  @Test @MainActor func concurrentSPSCPreservesOrderWithNoCorruption() async throws {
    guard #available(macOS 15.0, iOS 18.0, *) else { return }
    let hub = AudioTapHub(isSupported: true)
    _ = hub.registerEngine { _ in }
    let consumer = RecordingConsumer()
    let sub = hub.subscribe(consumer)
    defer { sub.cancel() }

    let format = standardFloatFormat()
    let session = hub.beginSession()
    let ring = try #require(hub.prepareSession(session, format: format, maxFrames: 128, slotCount: 256))

    let count = 150
    let writerQueue = DispatchQueue(label: "test.spsc-writer")
    await withCheckedContinuation { continuation in
      writerQueue.async {
        for i in 0 ..< count {
          let pcm = makePCMBuffer(format: format, frames: 32, leftValue: Float(i), rightValue: Float(-i))
          _ = ring.write(
            bufferList: pcm.audioBufferList,
            frameCount: 32,
            presentationTime: CMTime(value: CMTimeValue(i), timescale: 48_000),
          )
        }
        continuation.resume()
      }
    }

    try await consumer.waitForEventCount(count + 1)
    let buffers = consumer.events.dropFirst()
    #expect(buffers.count == count)
    for (idx, event) in buffers.enumerated() {
      #expect(event == .buffer(
        frameLength: 32,
        ptsValue: CMTimeValue(idx),
        ptsTimescale: 48_000,
        firstSampleL: Float(idx),
        firstSampleR: Float(-idx),
      ))
    }
  }
}
