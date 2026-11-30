@preconcurrency import AVFoundation
import CoreMedia
import Foundation
import os
import Synchronization

#if os(iOS) && compiler(>=6.4)
  import MediaToolbox
#endif

@MainActor
protocol AudioTapDriver: AnyObject {
  func observe(_ player: AVPlayer, isCarrier: @escaping @MainActor (AVPlayerItem) -> Bool)
  func setVolume(_ volume: Float)
  func handleStreamTransition(_ transition: AudioTapStreamTransition)
  func destroy()
}

/// Observes the active `AVPlayer` and attaches an `AVMutableAudioMix` tap only while consumers exist.
@available(macOS 15.0, iOS 18.0, visionOS 2.0, *)
@MainActor
final class AVPlayerAudioTap: AudioTapDriver {
  #if os(iOS) && compiler(>=6.4)
    private static let logger = Logger(subsystem: "com.audiobrowser", category: "AVPlayerAudioTap")
  #endif

  private let hub: AudioTapHub
  private let channelMode: ChannelModeSwitch?
  private let attachMix: @MainActor (AVPlayerItem, TapContext) -> Bool
  private nonisolated let engineToken = Atomic<UInt64>(0)

  private weak var observedPlayer: AVPlayer?
  private var isCarrierItem: (@MainActor (AVPlayerItem) -> Bool)?
  private var itemObservation: NSKeyValueObservation?
  private var timeControlObservation: NSKeyValueObservation?

  private weak var currentItem: AVPlayerItem?
  private weak var attachedItem: AVPlayerItem?
  /// The audio mix `attachedItem` had before the tap's mix replaced it: the engine's Channel Mode
  /// mix, or nil. Put back when the tap detaches from an item that keeps playing.
  private var replacedMix: AVAudioMix?
  private nonisolated(unsafe) var deinitContext: TapContext?
  private var activeContext: TapContext? {
    didSet { deinitContext = activeContext }
  }

  private var desiredVolume: Float = 1
  private var tapControlsOutputGain = false
  private var hasDemand = false
  private var isDestroyed = false

  /// - Parameter channelMode: The engine's Channel Mode. An item has one audio mix, so while the
  ///   tap's mix replaces the engine's Channel Mode mix, the tap plays the mode itself (ADR 0017).
  init(
    hub: AudioTapHub = .shared,
    channelMode: ChannelModeSwitch? = nil,
    attachMix: (@MainActor (AVPlayerItem, TapContext) -> Bool)? = nil,
  ) {
    self.hub = hub
    self.channelMode = channelMode
    if let attachMix {
      self.attachMix = attachMix
    } else {
      #if os(iOS) && compiler(>=6.4)
        self.attachMix = { item, context in
          guard #available(iOS 27.0, *) else { return false }
          return Self.attachDefaultMixTap(to: item, context: context)
        }
      #else
        self.attachMix = { _, _ in false }
      #endif
    }

    guard hub.isSupported else { return }
    guard let registration = hub.registerEngine(onDemandChanged: { [weak self] demanded in
      self?.handleDemandChanged(demanded)
    }) else { return }
    engineToken.store(registration.token, ordering: .relaxed)
    hasDemand = registration.hasConsumers
  }

  deinit {
    deinitContext?.deactivate()
    let token = engineToken.exchange(0, ordering: .acquiringAndReleasing)
    if token != 0 {
      hub.unregisterEngine(token: token)
    }
  }

  func observe(_ player: AVPlayer, isCarrier: @escaping @MainActor (AVPlayerItem) -> Bool) {
    guard !isDestroyed else { return }
    itemObservation = nil
    timeControlObservation = nil
    detachCurrentTap(clearMix: false)

    observedPlayer = player
    isCarrierItem = isCarrier
    player.volume = desiredVolume

    guard hub.isSupported else {
      currentItem = nil
      return
    }

    syncCurrentItem(for: player)

    itemObservation = player.observe(\.currentItem, options: [.new]) { [weak self] player, _ in
      Self.runOnMainActor {
        self?.handleObservedItemChange(for: player)
      }
    }
    timeControlObservation = player.observe(\.timeControlStatus, options: [.new]) { [weak self] player, _ in
      Self.runOnMainActor {
        self?.handleTimeControlChange(for: player)
      }
    }
  }

  func setVolume(_ volume: Float) {
    desiredVolume = volume
    activeContext?.setOutputGain(volume)
    // Keep player.volume at 1.0 only while CoreAudio reaches processAudio with a Float32 ring.
    // If prepare failed or has not succeeded, player.volume drives speaker loudness directly.
    if !tapControlsOutputGain {
      observedPlayer?.volume = volume
    }
  }

  func handleStreamTransition(_ transition: AudioTapStreamTransition) {
    guard hub.isSupported, !isDestroyed else { return }
    switch transition {
    case .endSession:
      activeContext?.endSession()
    case .restartSession:
      activeContext?.restartSession()
    case .resumeSession:
      if let activeContext {
        activeContext.resumeSession()
      } else {
        attachIfDemanded()
      }
    }
  }

  func destroy() {
    guard !isDestroyed else { return }
    isDestroyed = true
    hasDemand = false
    itemObservation = nil
    timeControlObservation = nil
    detachCurrentTap(clearMix: true)
    currentItem = nil
    observedPlayer = nil
    isCarrierItem = nil
    let token = engineToken.exchange(0, ordering: .acquiringAndReleasing)
    if token != 0 {
      hub.unregisterEngine(token: token)
    }
  }

  // MARK: - Private

  private nonisolated static func runOnMainActor(_ work: @escaping @MainActor @Sendable () -> Void) {
    if Thread.isMainThread {
      MainActor.assumeIsolated(work)
    } else {
      Task { @MainActor in
        work()
      }
    }
  }

  private func handleObservedItemChange(for player: AVPlayer) {
    guard player === observedPlayer, !isDestroyed else { return }
    syncCurrentItem(for: player)
  }

  private func handleTimeControlChange(for player: AVPlayer) {
    guard player === observedPlayer, !isDestroyed else { return }
    guard player.timeControlStatus != .paused else { return }
    attachIfDemanded()
  }

  private func handleContextRenderStateChanged(_ context: TapContext) {
    guard !isDestroyed, activeContext === context else { return }
    let canControlGain = context.canControlOutputGain
    tapControlsOutputGain = canControlGain
    observedPlayer?.volume = canControlGain ? 1 : desiredVolume
  }

  private func syncCurrentItem(for player: AVPlayer) {
    let rawItem = player.currentItem
    let playableItem: AVPlayerItem? =
      if let rawItem, isCarrierItem?(rawItem) != true {
        rawItem
      } else {
        nil
      }
    guard playableItem !== currentItem else { return }
    // Keep the outgoing item's audioMix untouched right before replaceCurrentItem discards it;
    // deactivating the context ends the session and detaches PCM delivery without synchronous teardown.
    detachCurrentTap(clearMix: false)
    currentItem = playableItem
    attachIfDemanded()
  }

  private func handleDemandChanged(_ demanded: Bool) {
    guard !isDestroyed, hasDemand != demanded else { return }
    hasDemand = demanded
    if demanded {
      attachIfDemanded()
    } else {
      detachCurrentTap(clearMix: true)
    }
  }

  private func attachIfDemanded() {
    guard hub.isSupported, !isDestroyed, hasDemand, let item = currentItem else { return }
    guard attachedItem !== item else { return }
    detachCurrentTap(clearMix: false)

    // The engine gives an item an audio mix only to carry Channel Mode, and gives none to an item
    // whose audio it cannot tap that way (HLS). So the tap plays the mode for exactly the items that
    // had it, and an HLS item stays stereo whether or not a consumer is subscribed (ADR 0017).
    let itemMix = item.audioMix
    let context = TapContext(hub: hub, channelMode: itemMix == nil ? nil : channelMode) { [weak self] preparedContext in
      Self.runOnMainActor {
        self?.handleContextRenderStateChanged(preparedContext)
      }
    }
    context.setOutputGain(desiredVolume)
    guard attachMix(item, context) else { return }

    attachedItem = item
    replacedMix = itemMix
    activeContext = context
    let prepared = context.canControlOutputGain
    tapControlsOutputGain = prepared
    observedPlayer?.volume = prepared ? 1 : desiredVolume
  }

  private func detachCurrentTap(clearMix: Bool) {
    tapControlsOutputGain = false
    if let activeContext {
      activeContext.deactivate()
      self.activeContext = nil
    }
    if let attachedItem {
      if clearMix {
        attachedItem.audioMix = replacedMix
      }
      self.attachedItem = nil
    }
    replacedMix = nil
    observedPlayer?.volume = desiredVolume
  }

  #if os(iOS) && compiler(>=6.4)
    @available(iOS 27.0, *)
    private static func attachDefaultMixTap(to item: AVPlayerItem, context: TapContext) -> Bool {
      let createResult: (status: OSStatus, tap: MTAudioProcessingTap?) = withExtendedLifetime(context) {
        var callbacks = MTAudioProcessingTapCallbacks(
          version: kMTAudioProcessingTapCallbacksVersion_0,
          clientInfo: Unmanaged.passUnretained(context).toOpaque(),
          init: tapInit,
          finalize: tapFinalize,
          prepare: tapPrepare,
          unprepare: tapUnprepare,
          process: tapProcess,
        )
        var tapOut: MTAudioProcessingTap?
        let status = MTAudioProcessingTapCreateWithPreferredFormat(
          kCFAllocatorDefault,
          &callbacks,
          kMTAudioProcessingTapCreationFlag_PreEffects,
          makePreferredFormat(),
          &tapOut,
        )
        return (status, tapOut)
      }
      guard createResult.status == noErr, let tap = createResult.tap else {
        logger.error("Failed to create audio processing tap (OSStatus=\(createResult.status))")
        return false
      }

      // Leaving trackID unset defaults to AVAudioMixInputParametersTrackMixID (0) on iOS 27+,
      // tapping the player item's combined audio mix including multi-variant HLS streams.
      let params = AVMutableAudioMixInputParameters()
      params.audioTapProcessor = tap

      let mix = AVMutableAudioMix()
      mix.inputParameters = [params]
      item.audioMix = mix
      return true
    }

    @available(iOS 27.0, *)
    private static func makePreferredFormat() -> CMAudioFormatDescription? {
      var asbd = AudioStreamBasicDescription(
        mSampleRate: 48000,
        mFormatID: kAudioFormatLinearPCM,
        mFormatFlags: kAudioFormatFlagIsFloat | kAudioFormatFlagIsPacked | kAudioFormatFlagIsNonInterleaved,
        mBytesPerPacket: 4,
        mFramesPerPacket: 1,
        mBytesPerFrame: 4,
        mChannelsPerFrame: 2,
        mBitsPerChannel: 32,
        mReserved: 0,
      )
      var formatDesc: CMAudioFormatDescription?
      let status = CMAudioFormatDescriptionCreate(
        allocator: kCFAllocatorDefault,
        asbd: &asbd,
        layoutSize: 0,
        layout: nil,
        magicCookieSize: 0,
        magicCookie: nil,
        extensions: nil,
        formatDescriptionOut: &formatDesc,
      )
      return status == noErr ? formatDesc : nil
    }

    @available(iOS 27.0, *)
    private static let tapInit: MTAudioProcessingTapInitCallback = { _, clientInfo, tapStorageOut in
      guard let clientInfo else { return }
      tapStorageOut.pointee = Unmanaged<TapContext>.fromOpaque(clientInfo).retain().toOpaque()
    }

    @available(iOS 27.0, *)
    private static let tapFinalize: MTAudioProcessingTapFinalizeCallback = { tap in
      let raw = MTAudioProcessingTapGetStorage(tap)
      let context = Unmanaged<TapContext>.fromOpaque(raw).takeRetainedValue()
      context.unprepare()
    }

    @available(iOS 27.0, *)
    private static let tapPrepare: MTAudioProcessingTapPrepareCallback = { tap, maxFrames, processingFormat in
      let context = Unmanaged<TapContext>.fromOpaque(MTAudioProcessingTapGetStorage(tap)).takeUnretainedValue()
      guard maxFrames > 0 else {
        context.failPrepare()
        return
      }
      var asbd = processingFormat.pointee
      guard let format = AVAudioFormat(streamDescription: &asbd), format.commonFormat == .pcmFormatFloat32 else {
        context.failPrepare()
        return
      }
      context.prepare(format: format, maxFrames: AVAudioFrameCount(clamping: maxFrames))
    }

    @available(iOS 27.0, *)
    private static let tapUnprepare: MTAudioProcessingTapUnprepareCallback = { tap in
      let context = Unmanaged<TapContext>.fromOpaque(MTAudioProcessingTapGetStorage(tap)).takeUnretainedValue()
      context.unprepare()
    }

    @available(iOS 27.0, *)
    private static let tapProcess: MTAudioProcessingTapProcessCallback = {
      tap, numberFrames, _, bufferListInOut, numberFramesOut, flagsOut in
      numberFramesOut.pointee = 0
      flagsOut.pointee = 0
      var timeRange = CMTimeRange.invalid
      let status = MTAudioProcessingTapGetSourceAudio(
        tap,
        numberFrames,
        bufferListInOut,
        flagsOut,
        &timeRange,
        numberFramesOut,
      )
      guard status == noErr else { return }

      let frameCount = AVAudioFrameCount(clamping: numberFramesOut.pointee)
      guard frameCount > 0 else { return }

      let context = Unmanaged<TapContext>.fromOpaque(MTAudioProcessingTapGetStorage(tap)).takeUnretainedValue()
      let pts = timeRange.start.isNumeric ? timeRange.start : .invalid
      context.processAudio(bufferList: bufferListInOut, frameCount: frameCount, presentationTime: pts)
    }
  #endif
}

/// Coordinates a single tap attachment's session and ring lifetimes without taking any lock on the audio thread.
@available(macOS 15.0, iOS 18.0, visionOS 2.0, *)
final class TapContext: @unchecked Sendable {
  private let hub: AudioTapHub
  private let channelMode: ChannelModeSwitch?
  private let onRenderStateChanged: (@Sendable (TapContext) -> Void)?
  // Synchronizes off-render-thread control calls (prepare/unprepare/deactivate/session transitions); never acquired on render thread.
  private let controlLock = NSLock()
  private let activeFlag = Atomic<Bool>(true)
  private let outputGainBits = Atomic<UInt32>(Float(1).bitPattern)
  // Unretained pointer bits to `ring`, written/cleared only outside processAudio() concurrency window.
  private let renderRingRaw = Atomic<UInt>(0)
  /// Whether the prepared format is one `ChannelModeTap.apply` can process: Float32, one buffer
  /// per channel, at least two channels.
  private let channelModeFormat = Atomic<Bool>(false)
  /// Render thread only: the mode last read, played while the main actor holds the switch's lock.
  private var lastChannelMode = ChannelMode.stereo

  private var sessionID: UInt64?
  private var preparedFormat: AVAudioFormat?
  private var ring: AudioTapRingBuffer?

  var isActive: Bool {
    activeFlag.load(ordering: .acquiring)
  }

  var canControlOutputGain: Bool {
    controlLock.withLock { activeFlag.load(ordering: .acquiring) && ring != nil }
  }

  var outputGain: Float {
    Float(bitPattern: outputGainBits.load(ordering: .relaxed))
  }

  /// - Parameter channelMode: The Channel Mode to play after capture; nil plays the audio as tapped.
  init(
    hub: AudioTapHub = .shared,
    channelMode: ChannelModeSwitch? = nil,
    onRenderStateChanged: (@Sendable (TapContext) -> Void)? = nil,
  ) {
    self.hub = hub
    self.channelMode = channelMode
    self.onRenderStateChanged = onRenderStateChanged
  }

  func setOutputGain(_ gain: Float) {
    outputGainBits.store(max(0, min(gain, 1)).bitPattern, ordering: .relaxed)
  }

  func currentRing() -> AudioTapRingBuffer? {
    controlLock.withLock { ring }
  }

  func prepare(format: AVAudioFormat, maxFrames: AVAudioFrameCount) {
    channelModeFormat.store(
      format.commonFormat == .pcmFormatFloat32 && !format.isInterleaved && format.channelCount >= 2,
      ordering: .releasing,
    )
    controlLock.withLock {
      renderRingRaw.store(0, ordering: .releasing)
      ring?.invalidate()
      ring = nil
      preparedFormat = nil
      if let staleSessionID = sessionID {
        sessionID = nil
        hub.endSession(staleSessionID)
      }

      guard activeFlag.load(ordering: .acquiring),
            format.commonFormat == .pcmFormatFloat32,
            maxFrames > 0
      else { return }

      let newSessionID = hub.beginSession()
      guard let newRing = hub.prepareSession(newSessionID, format: format, maxFrames: maxFrames) else {
        hub.endSession(newSessionID)
        return
      }
      sessionID = newSessionID
      preparedFormat = format
      ring = newRing
      renderRingRaw.store(UInt(bitPattern: Unmanaged.passUnretained(newRing).toOpaque()), ordering: .releasing)
    }
    onRenderStateChanged?(self)
  }

  func failPrepare() {
    unprepare()
  }

  func unprepare() {
    channelModeFormat.store(false, ordering: .releasing)
    controlLock.withLock {
      renderRingRaw.store(0, ordering: .releasing)
      ring?.invalidate()
      ring = nil
      preparedFormat = nil
      if let currentSessionID = sessionID {
        sessionID = nil
        hub.endSession(currentSessionID)
      }
    }
    onRenderStateChanged?(self)
  }

  func endSession() {
    controlLock.withLock {
      ring?.setCapturing(false)
      if let currentSessionID = sessionID {
        sessionID = nil
        hub.endSession(currentSessionID, invalidateRing: false)
      }
    }
  }

  func restartSession() {
    controlLock.withLock {
      guard activeFlag.load(ordering: .acquiring), let currentSessionID = sessionID else { return }
      sessionID = hub.restartSession(currentSessionID)
    }
  }

  func resumeSession() {
    controlLock.withLock {
      guard activeFlag.load(ordering: .acquiring),
            sessionID == nil,
            let ring,
            let preparedFormat
      else { return }
      if let newSessionID = hub.resumeSession(ring: ring, format: preparedFormat) {
        sessionID = newSessionID
        ring.setCapturing(true)
      }
    }
  }

  func deactivate() {
    controlLock.withLock {
      activeFlag.store(false, ordering: .releasing)
      // Keep `ring` alive until unprepare() clears renderRingRaw off the render thread.
      ring?.setCapturing(false)
      ring?.invalidate()
      if let currentSessionID = sessionID {
        sessionID = nil
        hub.endSession(currentSessionID)
      }
    }
  }

  /// Real-time audio path: captures full-scale PCM into the lock-free ring BEFORE applying Channel
  /// Mode and speaker attenuation, so consumers get the decoded audio whatever the speaker plays.
  func processAudio(
    bufferList: UnsafeMutablePointer<AudioBufferList>,
    frameCount: AVAudioFrameCount,
    presentationTime: CMTime,
  ) {
    let raw = renderRingRaw.load(ordering: .acquiring)
    let targetRing = UnsafeMutableRawPointer(bitPattern: raw).map {
      Unmanaged<AudioTapRingBuffer>.fromOpaque($0).takeUnretainedValue()
    }
    targetRing?.write(bufferList: bufferList, frameCount: frameCount, presentationTime: presentationTime)
    // Channel Mode applies even without a ring: this tap replaced the item's Channel Mode tap.
    applyChannelMode(to: bufferList, frameCount: frameCount)
    // Output gain only with a ring: without one, player.volume carries the volume.
    if targetRing != nil {
      Self.applyOutputGain(outputGain, to: bufferList, frameCount: frameCount)
    }
  }

  private func applyChannelMode(to bufferList: UnsafeMutablePointer<AudioBufferList>, frameCount: AVAudioFrameCount) {
    guard let channelMode, channelModeFormat.load(ordering: .acquiring) else { return }
    if let mode = channelMode.readIfAvailable() { lastChannelMode = mode }
    ChannelModeTap.apply(
      lastChannelMode,
      to: UnsafeMutableAudioBufferListPointer(bufferList),
      frames: Int(frameCount),
    )
  }

  static func applyOutputGain(
    _ gain: Float,
    to bufferList: UnsafeMutablePointer<AudioBufferList>,
    frameCount: AVAudioFrameCount,
  ) {
    guard gain < 0.999_999, frameCount > 0 else { return }
    let list = UnsafeMutableAudioBufferListPointer(bufferList)
    let sampleStride = MemoryLayout<Float>.size

    if gain <= 1e-6 {
      for index in 0 ..< list.count {
        guard let data = list[index].mData, list[index].mDataByteSize > 0 else { continue }
        let frameSamples = Int(frameCount) * max(1, Int(list[index].mNumberChannels))
        let bytesToZero = min(Int(list[index].mDataByteSize), frameSamples * sampleStride)
        memset(data, 0, bytesToZero)
      }
      return
    }

    for index in 0 ..< list.count {
      guard let data = list[index].mData else { continue }
      let frameSamples = Int(frameCount) * max(1, Int(list[index].mNumberChannels))
      let sampleCount = min(Int(list[index].mDataByteSize) / sampleStride, frameSamples)
      let samples = data.assumingMemoryBound(to: Float.self)
      for sampleIndex in 0 ..< sampleCount {
        samples[sampleIndex] *= gain
      }
    }
  }
}
