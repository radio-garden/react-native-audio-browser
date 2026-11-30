@preconcurrency import AVFoundation
import CoreMedia
import Foundation
import Testing

@testable import AudioBrowserTestable

@Suite("AVPlayerAudioTap")
struct AVPlayerAudioTapTests {
  /// @canon spec-a-consumer-sees-prepare-before-buffers-and-reset-on-stream-change
  @Test @MainActor func playerDerivesTapTransitionsOnSeekStopEndSwitchReloadAndErrorNotPause() throws {
    let engine = MockPlayerEngine()
    let player = makePlayer(engine: engine)
    try player.setQueue([Track(id: "t1", src: "https://example.com/1.mp3"), Track(id: "t2", src: "https://example.com/2.mp3")])
    engine.emit(.itemPrepared(likelyToKeepUp: true))
    engine.emit(.audioDidStart)
    engine.audioTapTransitions.removeAll()

    player.seek(to: 12)
    #expect(engine.audioTapTransitions == [.restartSession])

    player.pause()
    player.play()
    #expect(engine.audioTapTransitions == [.restartSession])

    player.stop()
    #expect(engine.audioTapTransitions == [.restartSession, .endSession])

    try player.setQueue([Track(id: "solo", src: "https://example.com/solo.mp3")])
    engine.emit(.itemPrepared(likelyToKeepUp: true))
    engine.audioTapTransitions.removeAll()
    engine.emit(.playedToEnd)
    #expect(engine.audioTapTransitions == [.endSession])

    // Loading after .ended or .stopped stays inactive until prepared (no spurious resumeSession on outgoing item).
    try player.setQueue([Track(id: "a", src: "https://example.com/a.mp3"), Track(id: "b", src: "https://example.com/b.mp3")])
    #expect(engine.audioTapTransitions == [.endSession])
    engine.emit(.itemPrepared(likelyToKeepUp: true))
    engine.audioTapTransitions.removeAll()
    player.next()
    #expect(engine.audioTapTransitions == [.endSession])

    // Reloading or terminating in .error while active ends the active tap session.
    engine.emit(.itemPrepared(likelyToKeepUp: true))
    engine.audioTapTransitions.removeAll()
    player.reloadResolving(startFromCurrentTime: false)
    #expect(engine.audioTapTransitions == [.endSession])

    engine.emit(.itemPrepared(likelyToKeepUp: true))
    engine.audioTapTransitions.removeAll()
    engine.emit(.invalidSource("https://example.com/bad"))
    #expect(engine.audioTapTransitions == [.endSession])
    #expect(player.state == .error)

    try player.setQueue([])
    #expect(engine.audioTapTransitions == [.endSession])
  }

  /// @canon spec-a-tap-attaches-only-while-a-consumer-is-subscribed
  @Test @MainActor func avPlayerAudioTapAttachesThroughSeamOnlyWhileSubscribedAndDestroysCleanly() async throws {
    guard #available(macOS 15.0, iOS 18.0, *) else { return }
    let hub = AudioTapHub(isSupported: true)

    var attachedContexts: [(item: AVPlayerItem, context: TapContext)] = []
    let attachLog = EventLog<Int>()
    let player = AVPlayer()
    let tap = AVPlayerAudioTap(hub: hub) { item, context in
      attachedContexts.append((item, context))
      context.prepare(format: standardFloatFormat(), maxFrames: 256)
      attachLog.append(attachedContexts.count)
      return true
    }
    tap.setVolume(0)
    tap.observe(player) { _ in false }
    #expect(player.volume == 0)

    let item = AVPlayerItem(asset: AVMutableComposition())
    player.replaceCurrentItem(with: item)
    await Task.yield()
    #expect(attachedContexts.isEmpty)
    #expect(player.volume == 0)

    let c1 = RecordingConsumer()
    let sub1 = hub.subscribe(c1)
    try await attachLog.waitForCount(1)
    #expect(attachedContexts.first?.item === item)
    #expect(player.volume == 1)

    tap.setVolume(0.35)
    #expect(player.volume == 1)
    #expect(abs((attachedContexts.first?.context.outputGain ?? 0) - 0.35) < 1e-6)
    tap.setVolume(0)

    let c2 = RecordingConsumer()
    let sub2 = hub.subscribe(c2)
    await Task.yield()
    #expect(attachedContexts.count == 1)

    sub1.cancel()
    await Task.yield()
    #expect(attachedContexts.count == 1)

    sub2.cancel()
    let firstContext = try #require(attachedContexts.first?.context)
    try await withinTimeLimit(.seconds(5)) {
      while firstContext.isActive {
        try await Task.sleep(for: .milliseconds(5))
      }
    }
    #expect(!firstContext.isActive)
    #expect(player.volume == 0)

    let c3 = RecordingConsumer()
    let sub3 = hub.subscribe(c3)
    defer { sub3.cancel() }
    try await attachLog.waitForCount(2)
    try await attachLog.waitForCount(2)
    #expect(player.volume == 1)

    tap.destroy()
    #expect(attachedContexts.last?.context.isActive == false)
    #expect(player.volume == 0)
    let nextItem = AVPlayerItem(asset: AVMutableComposition())
    player.replaceCurrentItem(with: nextItem)
    await Task.yield()
    #expect(attachedContexts.count == 2)
  }

  /// @canon spec-tapped-pcm-is-independent-of-player-volume
  @Test @MainActor func processAudioCapturesFullScalePCMIntoRingBeforeApplyingOutputGain() async throws {
    guard #available(macOS 15.0, iOS 18.0, *) else { return }
    let hub = AudioTapHub(isSupported: true)
    _ = hub.registerEngine { _ in }
    let consumer = RecordingConsumer()
    let sub = hub.subscribe(consumer)
    defer { sub.cancel() }

    let context = TapContext(hub: hub)
    let format = standardFloatFormat()
    context.prepare(format: format, maxFrames: 256)
    try await consumer.waitForEventCount(1)

    // Gain 0.0 zeroes speaker output while captured ring PCM retains full-scale 0.8 / -0.4.
    context.setOutputGain(0)
    let buf1 = makePCMBuffer(format: format, frames: 32, leftValue: 0.8, rightValue: -0.4)
    context.processAudio(
      bufferList: buf1.mutableAudioBufferList,
      frameCount: 32,
      presentationTime: CMTime(value: 1, timescale: 48_000),
    )
    #expect(buf1.floatChannelData?[0][0] == 0)
    #expect(buf1.floatChannelData?[1][0] == 0)

    // Gain 0.25 scales speaker output to 0.2 / -0.1 while ring captures full-scale 0.8 / -0.4.
    context.setOutputGain(0.25)
    let buf2 = makePCMBuffer(format: format, frames: 32, leftValue: 0.8, rightValue: -0.4)
    context.processAudio(
      bufferList: buf2.mutableAudioBufferList,
      frameCount: 32,
      presentationTime: CMTime(value: 2, timescale: 48_000),
    )
    #expect(abs((buf2.floatChannelData?[0][0] ?? 0) - 0.2) < 1e-5)
    #expect(abs((buf2.floatChannelData?[1][0] ?? 0) + 0.1) < 1e-5)

    try await consumer.waitForEventCount(3)
    #expect(consumer.events[1] == .buffer(
      frameLength: 32,
      ptsValue: 1,
      ptsTimescale: 48_000,
      firstSampleL: 0.8,
      firstSampleR: -0.4,
    ))
    #expect(consumer.events[2] == .buffer(
      frameLength: 32,
      ptsValue: 2,
      ptsTimescale: 48_000,
      firstSampleL: 0.8,
      firstSampleR: -0.4,
    ))
  }

  /// @canon spec-tapped-pcm-precedes-channel-mode
  @Test @MainActor func processAudioCapturesThePCMBeforeChannelModeAndPlaysTheModeAfter() async throws {
    guard #available(macOS 15.0, iOS 18.0, *) else { return }
    let hub = AudioTapHub(isSupported: true)
    _ = hub.registerEngine { _ in }
    let consumer = RecordingConsumer()
    let sub = hub.subscribe(consumer)
    defer { sub.cancel() }

    let modeSwitch = ChannelModeSwitch()
    modeSwitch.mode = .left
    let context = TapContext(hub: hub, channelMode: modeSwitch)
    let format = standardFloatFormat()
    context.prepare(format: format, maxFrames: 256)
    try await consumer.waitForEventCount(1)

    let left = makePCMBuffer(format: format, frames: 32, leftValue: 0.8, rightValue: -0.4)
    context.processAudio(bufferList: left.mutableAudioBufferList, frameCount: 32, presentationTime: CMTime(value: 1, timescale: 48_000))
    #expect(left.floatChannelData?[0][0] == 0.8)
    #expect(left.floatChannelData?[1][0] == 0.8)

    modeSwitch.mode = .right
    let right = makePCMBuffer(format: format, frames: 32, leftValue: 0.8, rightValue: -0.4)
    context.processAudio(bufferList: right.mutableAudioBufferList, frameCount: 32, presentationTime: CMTime(value: 2, timescale: 48_000))
    #expect(right.floatChannelData?[0][0] == -0.4)
    #expect(right.floatChannelData?[1][0] == -0.4)

    try await consumer.waitForEventCount(3)
    #expect(consumer.events[1] == .buffer(frameLength: 32, ptsValue: 1, ptsTimescale: 48_000, firstSampleL: 0.8, firstSampleR: -0.4))
    #expect(consumer.events[2] == .buffer(frameLength: 32, ptsValue: 2, ptsTimescale: 48_000, firstSampleL: 0.8, firstSampleR: -0.4))
  }

  /// @canon spec-tapped-pcm-precedes-channel-mode
  @Test @MainActor func tapContextPlaysChannelModeWithoutARingAndOnlyOnFloatNonInterleavedAudio() throws {
    guard #available(macOS 15.0, iOS 18.0, *) else { return }
    let hub = AudioTapHub(isSupported: true)
    let modeSwitch = ChannelModeSwitch()
    modeSwitch.mode = .right

    // No consumer, so prepare leaves no ring: the item's Channel Mode still plays.
    let context = TapContext(hub: hub, channelMode: modeSwitch)
    let format = standardFloatFormat()
    context.prepare(format: format, maxFrames: 256)
    #expect(context.currentRing() == nil)
    let pcm = makePCMBuffer(format: format, frames: 8, leftValue: 0.5, rightValue: -0.5)
    context.processAudio(bufferList: pcm.mutableAudioBufferList, frameCount: 8, presentationTime: .zero)
    #expect(pcm.floatChannelData?[0][0] == -0.5)

    // A context made without the switch plays the audio as tapped.
    let plain = TapContext(hub: hub)
    plain.prepare(format: format, maxFrames: 256)
    let untouched = makePCMBuffer(format: format, frames: 8, leftValue: 0.5, rightValue: -0.5)
    plain.processAudio(bufferList: untouched.mutableAudioBufferList, frameCount: 8, presentationTime: .zero)
    #expect(untouched.floatChannelData?[0][0] == 0.5)
    #expect(untouched.floatChannelData?[1][0] == -0.5)

    // After unprepare the format is unknown, so the mode no longer applies.
    context.unprepare()
    let afterUnprepare = makePCMBuffer(format: format, frames: 8, leftValue: 0.5, rightValue: -0.5)
    context.processAudio(bufferList: afterUnprepare.mutableAudioBufferList, frameCount: 8, presentationTime: .zero)
    #expect(afterUnprepare.floatChannelData?[0][0] == 0.5)
  }

  /// @canon spec-tapped-pcm-precedes-channel-mode
  @Test @MainActor func theTapTakesOverAnItemsChannelModeMixAndPutsItBackOnDetach() async throws {
    guard #available(macOS 15.0, iOS 18.0, *) else { return }
    let hub = AudioTapHub(isSupported: true)
    let modeSwitch = ChannelModeSwitch()
    modeSwitch.mode = .left

    var attached: [(item: AVPlayerItem, context: TapContext)] = []
    let attachLog = EventLog<Int>()
    let player = AVPlayer()
    // AVPlayerItem copies the mix it is given, so each mix is told apart by its input's track ID.
    func mix(trackID: CMPersistentTrackID) -> AVAudioMix {
      let parameters = AVMutableAudioMixInputParameters()
      parameters.trackID = trackID
      let mix = AVMutableAudioMix()
      mix.inputParameters = [parameters]
      return mix
    }
    func trackID(of item: AVPlayerItem) -> CMPersistentTrackID? {
      item.audioMix?.inputParameters.first?.trackID
    }
    let tapMix = mix(trackID: 2)
    let tap = AVPlayerAudioTap(hub: hub, channelMode: modeSwitch) { item, context in
      item.audioMix = tapMix
      attached.append((item, context))
      context.prepare(format: standardFloatFormat(), maxFrames: 256)
      attachLog.append(attached.count)
      return true
    }
    tap.observe(player) { _ in false }

    // A progressive item carries the engine's Channel Mode mix; an HLS item carries none.
    let channelModeMix = mix(trackID: 1)
    let progressive = AVPlayerItem(asset: AVMutableComposition())
    progressive.audioMix = channelModeMix
    player.replaceCurrentItem(with: progressive)

    let consumer = RecordingConsumer()
    let sub = hub.subscribe(consumer)
    try await attachLog.waitForCount(1)
    #expect(trackID(of: progressive) == 2)
    let format = standardFloatFormat()
    let pcm = makePCMBuffer(format: format, frames: 8, leftValue: 0.5, rightValue: -0.5)
    attached[0].context.processAudio(bufferList: pcm.mutableAudioBufferList, frameCount: 8, presentationTime: .zero)
    #expect(pcm.floatChannelData?[1][0] == 0.5)

    sub.cancel()
    for _ in 0 ..< 1000 where trackID(of: progressive) != 1 {
      try await Task.sleep(for: .milliseconds(5))
    }
    #expect(trackID(of: progressive) == 1)

    let hls = AVPlayerItem(asset: AVMutableComposition())
    player.replaceCurrentItem(with: hls)
    let consumer2 = RecordingConsumer()
    let sub2 = hub.subscribe(consumer2)
    try await attachLog.waitForCount(2)
    let hlsPCM = makePCMBuffer(format: format, frames: 8, leftValue: 0.5, rightValue: -0.5)
    attached[1].context.processAudio(bufferList: hlsPCM.mutableAudioBufferList, frameCount: 8, presentationTime: .zero)
    #expect(hlsPCM.floatChannelData?[1][0] == -0.5)

    sub2.cancel()
    for _ in 0 ..< 1000 where hls.audioMix != nil {
      try await Task.sleep(for: .milliseconds(5))
    }
    #expect(hls.audioMix == nil)
    tap.destroy()
  }

  @Test @MainActor func reprepareFailureAndUnprepareRestorePlayerVolumeToDesiredVolume() async throws {
    guard #available(macOS 15.0, iOS 18.0, *) else { return }
    let hub = AudioTapHub(isSupported: true)
    let consumer = RecordingConsumer()
    let sub = hub.subscribe(consumer)
    defer { sub.cancel() }

    var contexts: [TapContext] = []
    let attachLog = EventLog<Int>()
    let player = AVPlayer()
    let tap = AVPlayerAudioTap(hub: hub) { _, context in
      contexts.append(context)
      context.prepare(format: standardFloatFormat(), maxFrames: 256)
      attachLog.append(contexts.count)
      return true
    }
    tap.setVolume(0)
    tap.observe(player) { _ in false }
    let item = AVPlayerItem(asset: AVMutableComposition())
    player.replaceCurrentItem(with: item)
    try await attachLog.waitForCount(1)
    let context = try #require(contexts.first)
    #expect(player.volume == 1)

    // Simulated failing re-prepare (e.g. non-Float32 format): player.volume must fall back to desiredVolume (0).
    let int16Format = AVAudioFormat(commonFormat: .pcmFormatInt16, sampleRate: 48_000, channels: 2, interleaved: true)!
    context.prepare(format: int16Format, maxFrames: 256)
    try await withinTimeLimit(.seconds(5)) {
      while player.volume != 0 {
        try await Task.sleep(for: .milliseconds(5))
      }
    }
    #expect(player.volume == 0)
    tap.setVolume(0.4)
    #expect(player.volume == 0.4)

    // Valid prepare raises player.volume to 1; unprepare restores desiredVolume (0.4).
    context.prepare(format: standardFloatFormat(), maxFrames: 256)
    try await withinTimeLimit(.seconds(5)) {
      while player.volume != 1 {
        try await Task.sleep(for: .milliseconds(5))
      }
    }
    context.unprepare()
    try await withinTimeLimit(.seconds(5)) {
      while player.volume == 1 {
        try await Task.sleep(for: .milliseconds(5))
      }
    }
    #expect(abs(player.volume - 0.4) < 1e-6)
  }

  @Test @MainActor func avPlayerAudioTapSeekRestartsSessionOnSameRingWithoutRebuildingMixOrFlippingVolume() async throws {
    guard #available(macOS 15.0, iOS 18.0, *) else { return }
    let hub = AudioTapHub(isSupported: true)
    let consumer = RecordingConsumer()
    let sub = hub.subscribe(consumer)
    defer { sub.cancel() }

    var contexts: [TapContext] = []
    let attachLog = EventLog<Int>()
    let player = AVPlayer()
    let tap = AVPlayerAudioTap(hub: hub) { _, context in
      contexts.append(context)
      context.prepare(format: standardFloatFormat(), maxFrames: 256)
      attachLog.append(contexts.count)
      return true
    }
    tap.setVolume(0.25)
    tap.observe(player) { _ in false }
    player.replaceCurrentItem(with: AVPlayerItem(asset: AVMutableComposition()))
    try await attachLog.waitForCount(1)
    let context = try #require(contexts.first)
    #expect(player.volume == 1)

    let format = standardFloatFormat()
    let preSeek = makePCMBuffer(format: format, frames: 32, leftValue: 0.2, rightValue: -0.2)
    context.processAudio(bufferList: preSeek.mutableAudioBufferList, frameCount: 32, presentationTime: CMTime(value: 1, timescale: 48_000))
    try await consumer.waitForEventCount(2)

    tap.handleStreamTransition(.restartSession)
    #expect(contexts.count == 1)
    #expect(player.volume == 1)

    let postSeek = makePCMBuffer(format: format, frames: 32, leftValue: 0.9, rightValue: -0.9)
    context.processAudio(bufferList: postSeek.mutableAudioBufferList, frameCount: 32, presentationTime: CMTime(value: 50, timescale: 48_000))
    try await consumer.waitForEventCount(5)
    #expect(consumer.events[2] == .reset)
    #expect(consumer.events[3] == .prepare(sampleRate: 48_000, channels: 2, commonFormat: .pcmFormatFloat32, interleaved: false))
    #expect(consumer.events[4] == .buffer(frameLength: 32, ptsValue: 50, ptsTimescale: 48_000, firstSampleL: 0.9, firstSampleR: -0.9))
  }

  @Test func applyOutputGainScalesFloat32BoundedToFrameCount() {
    guard #available(macOS 15.0, iOS 18.0, *) else { return }
    let format = standardFloatFormat()
    let pcm = makePCMBuffer(format: format, frames: 32, leftValue: 0.8, rightValue: -0.4)
    TapContext.applyOutputGain(0.25, to: pcm.mutableAudioBufferList, frameCount: 32)
    #expect(abs((pcm.floatChannelData?[0][0] ?? 0) - 0.2) < 1e-5)
    #expect(abs((pcm.floatChannelData?[1][0] ?? 0) + 0.1) < 1e-5)

    let partial = makePCMBuffer(format: format, frames: 8, leftValue: 0.5, rightValue: 0.5)
    TapContext.applyOutputGain(0, to: partial.mutableAudioBufferList, frameCount: 4)
    #expect(partial.floatChannelData?[0][3] == 0)
    #expect(partial.floatChannelData?[0][4] == 0.5)
  }

  @Test func rnAudioTapBridgeSubscribesAndCancelsCleanly() {
    #expect(RNABAudioTapBridge.isSupported == AudioTap.isSupported)
    weak var weakToken: RNABAudioTapSubscriptionBridge?
    do {
      let token = RNABAudioTapBridge.subscribe(
        onPrepare: { _ in },
        onReceive: { _, _, _ in },
        onReset: {},
      )
      weakToken = token
      token.cancel()
      token.cancel()
      #expect(weakToken != nil)
    }
    #expect(weakToken == nil)
  }

  @Test @MainActor func tapContextInvalidatesRingOnDeactivateAndReleasesOnUnprepare() async throws {
    guard #available(macOS 15.0, iOS 18.0, *) else { return }
    let hub = AudioTapHub(isSupported: true)
    _ = hub.registerEngine { _ in }
    let consumer = RecordingConsumer()
    let sub = hub.subscribe(consumer)
    defer { sub.cancel() }

    let context = TapContext(hub: hub)
    let format1 = standardFloatFormat()
    context.prepare(format: format1, maxFrames: 256)
    try await consumer.waitForEventCount(1)

    weak var ringRef: AudioTapRingBuffer?
    do {
      let ring = try #require(context.currentRing())
      ringRef = ring
    }

    let holdWriterAlive = DispatchSemaphore(value: 0)
    defer { holdWriterAlive.signal() }
    let writerThreadID = await withCheckedContinuation { continuation in
      Thread.detachNewThread {
        let id = UInt(bitPattern: pthread_self())
        let pcm = makePCMBuffer(format: format1, frames: 32, leftValue: 0.25, rightValue: -0.25)
        context.processAudio(bufferList: pcm.mutableAudioBufferList, frameCount: 32, presentationTime: .zero)
        continuation.resume(returning: id)
        holdWriterAlive.wait()
      }
    }
    try await consumer.waitForEventCount(2)

    context.deactivate()
    #expect(!context.isActive)
    let stalePcm = makePCMBuffer(format: format1, frames: 32, leftValue: 0.5, rightValue: 0.5)
    #expect(ringRef?.write(bufferList: stalePcm.audioBufferList, frameCount: 32, presentationTime: .zero) == false)

    let unprepareQueue = DispatchQueue(label: "test.unprepare-thread")
    let unprepareThreadID = await withCheckedContinuation { continuation in
      unprepareQueue.async {
        context.unprepare()
        continuation.resume(returning: UInt(bitPattern: pthread_self()))
      }
    }
    #expect(unprepareThreadID != writerThreadID)
    #expect(context.currentRing() == nil)
    #expect(ringRef == nil)
  }
}
