@preconcurrency import AVFoundation
import CoreMedia
import Foundation
import os
import Testing

@testable import AudioBrowserTestable

@Suite("AudioTapRingBuffer")
struct AudioTapRingBufferTests {
  /// @canon spec-a-slow-consumer-drops-overflow-frames-without-blocking-writes
  @Test @MainActor func slowConsumerDropsOverflowFramesWithoutBlockingWrites() async throws {
    guard #available(macOS 15.0, iOS 18.0, *) else { return }
    let format = standardFloatFormat()
    let ring = AudioTapRingBuffer(format: format, maxFrames: 256, slotCount: 4)

    for i in 0 ..< 10 {
      let pcm = makePCMBuffer(format: format, frames: 64, leftValue: Float(i), rightValue: Float(i))
      let ok = ring.write(
        bufferList: pcm.audioBufferList,
        frameCount: 64,
        presentationTime: CMTime(value: CMTimeValue(i), timescale: 48_000),
      )
      #expect(ok == (i < 4))
    }
    #expect(ring.totalDroppedFrames == 384)

    var drainedValues: [Float] = []
    var drainedDrops: [AVAudioFrameCount] = []
    while let (buf, _, droppedFrames) = ring.drainNext() {
      drainedValues.append(buf.floatChannelData![0][0])
      drainedDrops.append(droppedFrames)
    }
    #expect(drainedValues == [0, 1, 2, 3])
    #expect(drainedDrops == [0, 0, 0, 0])

    let postGap = makePCMBuffer(format: format, frames: 64, leftValue: 10, rightValue: 10)
    #expect(ring.write(bufferList: postGap.audioBufferList, frameCount: 64, presentationTime: CMTime(value: 10, timescale: 48_000)))
    let postGapDrained = try #require(ring.drainNext())
    #expect(postGapDrained.buffer.floatChannelData?[0][0] == 10)
    #expect(postGapDrained.droppedFrames == 384)

    // Also exercise the full hub with a blocked consumer on the delivery queue.
    let hub = AudioTapHub(isSupported: true)
    _ = hub.registerEngine { _ in }
    let (firstReceivedStream, firstReceivedCont) = AsyncStream.makeStream(of: Void.self)
    let unblockConsumer = DispatchSemaphore(value: 0)
    let blockedOnce = OSAllocatedUnfairLock(initialState: false)
    let slow = RecordingConsumer()
    slow.onReceiveHook = {
      let shouldBlock = blockedOnce.withLock { didBlock -> Bool in
        guard !didBlock else { return false }
        didBlock = true
        return true
      }
      if shouldBlock {
        firstReceivedCont.yield()
        firstReceivedCont.finish()
        unblockConsumer.wait()
      }
    }
    let sub = hub.subscribe(slow)
    defer { sub.cancel() }

    let session = hub.beginSession()
    let hubRing = try #require(hub.prepareSession(session, format: format, maxFrames: 256, slotCount: 2))

    let firstBuf = makePCMBuffer(format: format, frames: 64, leftValue: 1, rightValue: 1)
    #expect(hubRing.write(bufferList: firstBuf.audioBufferList, frameCount: 64, presentationTime: .zero))
    try await withinTimeLimit(.seconds(5)) {
      for await _ in firstReceivedStream {}
    }

    // Rapidly push 6 more buffers while consumer is blocked (2 fit, 4 drop = 256 dropped frames).
    for i in 2 ... 7 {
      let b = makePCMBuffer(format: format, frames: 64, leftValue: Float(i), rightValue: Float(i))
      _ = hubRing.write(bufferList: b.audioBufferList, frameCount: 64, presentationTime: .zero)
    }
    #expect(hubRing.totalDroppedFrames == 256)
    let expectedDrops = AVAudioFrameCount(hubRing.totalDroppedFrames)
    unblockConsumer.signal()
    try await slow.waitForEventCount(4)

    let recoveryBuf = makePCMBuffer(format: format, frames: 64, leftValue: 8, rightValue: 8)
    #expect(hubRing.write(bufferList: recoveryBuf.audioBufferList, frameCount: 64, presentationTime: .zero))
    try await slow.waitForEventCount(5)
    if case let .buffer(_, _, _, _, _, preGapDrops) = slow.events[2] {
      #expect(preGapDrops == 0)
    } else {
      Issue.record("Expected pre-gap buffered event")
    }
    if case let .buffer(_, _, _, _, _, reportedDrops) = slow.events[4] {
      #expect(reportedDrops == expectedDrops)
    } else {
      Issue.record("Expected recovery buffered event with overflow count")
    }
  }

  @Test func ringBufferSupportsInterleavedInt16AndRejectsInvalidFramesAndFormats() {
    guard #available(macOS 15.0, iOS 18.0, *) else { return }
    let format = AVAudioFormat(commonFormat: .pcmFormatInt16, sampleRate: 44_100, channels: 2, interleaved: true)!
    let ring = AudioTapRingBuffer(format: format, maxFrames: 128, slotCount: 4)
    #expect(ring.isValid)

    let empty = makePCMBuffer(format: format, frames: 0, leftValue: 0, rightValue: 0)
    #expect(!ring.write(bufferList: empty.audioBufferList, frameCount: 0, presentationTime: .zero))

    let tooLarge = makePCMBuffer(format: format, frames: 256, leftValue: 0.5, rightValue: -0.5)
    #expect(!ring.write(bufferList: tooLarge.audioBufferList, frameCount: 256, presentationTime: .zero))

    let valid = makePCMBuffer(format: format, frames: 64, leftValue: 0.5, rightValue: -0.25)
    let pts = CMTime(value: 77, timescale: 44_100)
    #expect(ring.write(bufferList: valid.audioBufferList, frameCount: 64, presentationTime: pts))

    let drained = ring.drainNext()
    #expect(drained != nil)
    #expect(drained?.buffer.frameLength == 64)
    #expect(drained?.presentationTime == pts)
    #expect(drained?.droppedFrames == 0)
    #expect(drained?.buffer.int16ChannelData?[0][0] == valid.int16ChannelData?[0][0])
    #expect(drained?.buffer.int16ChannelData?[0][1] == valid.int16ChannelData?[0][1])

    var aacASBD = AudioStreamBasicDescription(
      mSampleRate: 44_100,
      mFormatID: kAudioFormatMPEG4AAC,
      mFormatFlags: 0,
      mBytesPerPacket: 0,
      mFramesPerPacket: 1024,
      mBytesPerFrame: 0,
      mChannelsPerFrame: 2,
      mBitsPerChannel: 0,
      mReserved: 0,
    )
    let nonLPCM = AVAudioFormat(streamDescription: &aacASBD)!
    let invalidRing = AudioTapRingBuffer(format: nonLPCM, maxFrames: 128, slotCount: 2)
    #expect(!invalidRing.isValid)

    let overflowRing = AudioTapRingBuffer(format: format, maxFrames: UInt32.max, slotCount: Int.max / 2)
    #expect(!overflowRing.isValid)
  }

  @Test @MainActor func droppedFramesReportsOverflowCountOnNextDeliveredBuffer() async throws {
    guard #available(macOS 15.0, iOS 18.0, *) else { return }
    let hub = AudioTapHub(isSupported: true)
    _ = hub.registerEngine { _ in }
    let consumer = RecordingConsumer()
    let sub = hub.subscribe(consumer)
    defer { sub.cancel() }

    let format = standardFloatFormat()
    let session = hub.beginSession()
    let ring = try #require(hub.prepareSession(session, format: format, maxFrames: 256, slotCount: 2))
    try await consumer.waitForEventCount(1)

    // Pre-write overflow before the delivery queue drains: 2 fit, 2 drop (128 frames dropped).
    let pcm = makePCMBuffer(format: format, frames: 64, leftValue: 0.25, rightValue: -0.25)
    #expect(ring.write(bufferList: pcm.audioBufferList, frameCount: 64, presentationTime: CMTime(value: 1, timescale: 48_000)))
    #expect(ring.write(bufferList: pcm.audioBufferList, frameCount: 64, presentationTime: CMTime(value: 2, timescale: 48_000)))
    #expect(!ring.write(bufferList: pcm.audioBufferList, frameCount: 64, presentationTime: CMTime(value: 3, timescale: 48_000)))
    #expect(!ring.write(bufferList: pcm.audioBufferList, frameCount: 64, presentationTime: CMTime(value: 4, timescale: 48_000)))
    try await consumer.waitForEventCount(3)

    #expect(ring.write(bufferList: pcm.audioBufferList, frameCount: 64, presentationTime: CMTime(value: 5, timescale: 48_000)))
    try await consumer.waitForEventCount(4)

    #expect(consumer.events[1] == .buffer(
      frameLength: 64,
      ptsValue: 1,
      ptsTimescale: 48_000,
      firstSampleL: 0.25,
      firstSampleR: -0.25,
      droppedFrames: 0,
    ))
    #expect(consumer.events[2] == .buffer(
      frameLength: 64,
      ptsValue: 2,
      ptsTimescale: 48_000,
      firstSampleL: 0.25,
      firstSampleR: -0.25,
      droppedFrames: 0,
    ))
    #expect(consumer.events[3] == .buffer(
      frameLength: 64,
      ptsValue: 5,
      ptsTimescale: 48_000,
      firstSampleL: 0.25,
      firstSampleR: -0.25,
      droppedFrames: 128,
    ))
  }
}
