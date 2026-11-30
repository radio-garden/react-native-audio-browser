@testable import AudioBrowserTestable
import AVFoundation
import Testing

func makeMetadataItem(
  identifier: AVMetadataIdentifier? = nil,
  commonKey: AVMetadataKey? = nil,
  keySpace: AVMetadataKeySpace? = nil,
  key: String? = nil,
  value: String,
) -> AVMetadataItem {
  let item = AVMutableMetadataItem()
  if let identifier {
    item.identifier = identifier
  }
  if let commonKey {
    item.key = commonKey as NSString
    item.keySpace = keySpace ?? .common
  }
  if let key, let keySpace {
    item.key = key as NSString
    item.keySpace = keySpace
  }
  item.value = value as NSString
  return item
}

// MARK: - Mock PlayerEngine

@MainActor
final class MockPlayerEngine: PlayerEngine {
  var onEvent: (@MainActor (EngineEvent) -> Void)?

  /// As AVPlayerEngine: a prepared item is in the player before its event goes out.
  func emit(_ event: EngineEvent) {
    if case .itemPrepared = event {
      hasItem = true
      hasLoadedAsset = true
      itemIsCarrier = false
    }
    onEvent?(event)
  }

  var hasItem = false
  var hasLoadedAsset = false
  var currentTime: Double = 0
  var duration: Double = 0
  var bufferedPosition: Double = 0
  var resumePosition: Double?
  var liveEdge: Double?
  var liveWindowSeconds: Double?
  var offsetFromLive: Double?
  var isPlaybackLikelyToKeepUp = false
  var isPlaying = true
  var isAirPlayRoute = false
  var playerFailed = false
  var volume: Float = 1

  var resolveAndLoadCalls: [String] = []
  var shortStartBufferRequests: [Bool] = []
  var itemIsCarrier = false
  var carrierAtLoad: [Bool] = []
  var cancelLoadingCount = 0
  var dropAssetCount = 0
  var clearItemCount = 0
  var carrierCount = 0
  var stopObservingItemCount = 0
  var recreateCount = 0
  var audioTapTransitions: [AudioTapStreamTransition] = []
  enum ItemCall { case pause, carrier }
  /// Pauses and carrier swaps, in the order the Player called them.
  var pauseAndCarrierOrder: [ItemCall] = []

  /// The Channel Mode the engine held at each load, in order: the mode that load plays.
  var loadChannelModes: [ChannelMode] = []
  func resolveAndLoad(src: String, track _: Track, shortStartBuffer: Bool) {
    resolveAndLoadCalls.append(src)
    loadChannelModes.append(channelMode)
    shortStartBufferRequests.append(shortStartBuffer)
    carrierAtLoad.append(itemIsCarrier)
  }

  func cancelLoading() { cancelLoadingCount += 1 }
  func dropAsset() {
    dropAssetCount += 1
    hasLoadedAsset = false
  }

  func clearItem() {
    clearItemCount += 1
    hasItem = false
    itemIsCarrier = false
    hasLoadedAsset = false
    resumePosition = nil
  }

  func replaceItemWithNowPlayingCarrier() {
    carrierCount += 1
    pauseAndCarrierOrder.append(.carrier)
    hasItem = true
    itemIsCarrier = true
    hasLoadedAsset = false
    resumePosition = nil
    currentTime = 0
    duration = 0
    bufferedPosition = 0
    liveEdge = nil
    liveWindowSeconds = nil
    offsetFromLive = nil
  }

  func stopObservingItem() { stopObservingItemCount += 1 }
  func recreate() {
    recreateCount += 1
    playerFailed = false
  }

  var startPlaybackCallCount = 0
  var pausePlaybackCallCount = 0
  var setTimePitchCallCount = 0
  var rates: [(rate: Float, playing: Bool)] = []
  var seekCalls: [Double] = []
  /// What a seek completes with; nil leaves it in flight until `completeSeeks`.
  var seekResult: Bool? = true

  func play() { startPlaybackCallCount += 1 }
  var forwardBufferCaps: [Double?] = []
  func capForwardBuffer(_ seconds: Double?) { forwardBufferCaps.append(seconds) }
  func pause() {
    pausePlaybackCallCount += 1
    pauseAndCarrierOrder.append(.pause)
  }

  func setRate(_ rate: Float, playing: Bool) { rates.append((rate, playing)) }
  /// The mode the engine plays: what the last `setChannelMode` gave it.
  private(set) var channelMode: ChannelMode = .stereo
  var channelModeCalls: [ChannelMode] = []
  func setChannelMode(_ mode: ChannelMode) {
    channelMode = mode
    channelModeCalls.append(mode)
  }

  private var seeksInFlight: [@MainActor (Bool) -> Void] = []

  func seek(to seconds: Double, completion: @escaping @MainActor (Bool) -> Void) {
    seekCalls.append(seconds)
    if let seekResult { completion(seekResult) } else { seeksInFlight.append(completion) }
  }

  func completeSeeks(_ finished: Bool) {
    let pending = seeksInFlight
    seeksInFlight = []
    for completion in pending {
      completion(finished)
    }
  }

  func completeOldestSeek(_ finished: Bool) {
    seeksInFlight.removeFirst()(finished)
  }

  func applyTimePitchAlgorithm() { setTimePitchCallCount += 1 }

  var primeCount = 0
  var loadNowPlayingMetadataCalls: [Track] = []
  var clearNowPlayingCallCount = 0
  var updateRemoteRepeatModeCalls: [RepeatMode] = []
  var updateRemoteShuffleModeCalls: [Bool] = []
  var updateSkipAvailabilityCalls: [(canNext: Bool, canPrevious: Bool)] = []

  func primeNowPlaying() {
    primeCount += 1
    onSeamCall?("primeNowPlaying")
  }

  func loadNowPlayingMetadata(for track: Track) { loadNowPlayingMetadataCalls.append(track) }
  func clearNowPlaying() { clearNowPlayingCallCount += 1 }
  func updateRemoteRepeatMode(_ mode: RepeatMode) { updateRemoteRepeatModeCalls.append(mode) }
  func updateRemoteShuffleMode(_ enabled: Bool) { updateRemoteShuffleModeCalls.append(enabled) }
  func updateSkipAvailability(canNext: Bool, canPrevious: Bool) {
    updateSkipAvailabilityCalls.append((canNext, canPrevious))
  }

  var nowPlayingRenderCount = 0
  var nowPlayingTrackChangedCount = 0
  var appliedTimedMetadata: [TimedMetadata] = []
  var activateCount = 0
  var otherAudioPlaying = false
  var cancelReleaseCount = 0
  var scheduleReleaseCount = 0
  var activateRequesters: [AudioSessionPlayer] = []
  /// What the activations run once the session is active; a test runs one to stand in for the
  /// system.
  var activateThens: [@MainActor @Sendable () -> Void] = []
  var cancelReleaseRequesters: [AudioSessionPlayer] = []
  var detached: [AudioSessionPlayer?] = []
  /// Called with the name of each seam call above, so a test can interleave them with callbacks.
  var onSeamCall: ((String) -> Void)?

  func renderNowPlaying() {
    nowPlayingRenderCount += 1
    onSeamCall?("renderNowPlaying")
  }

  func nowPlayingTrackChanged() {
    nowPlayingTrackChangedCount += 1
    onSeamCall?("nowPlayingTrackChanged")
  }

  func applyTimedMetadata(_ metadata: TimedMetadata) {
    appliedTimedMetadata.append(metadata)
    onSeamCall?("applyTimedMetadata")
  }

  func clearTimedMetadata() {
    onSeamCall?("clearTimedMetadata")
  }

  var reactivateNowPlayingSessionCount = 0

  func reactivateNowPlayingSession() {
    reactivateNowPlayingSessionCount += 1
    onSeamCall?("reactivateNowPlayingSession")
  }

  func updateAudioTap(_ transition: AudioTapStreamTransition) {
    audioTapTransitions.append(transition)
  }
}

/// The engine mock stands in for the audio session too, so `onSeamCall` sees the session calls in
/// order with the engine's.
extension MockPlayerEngine: AudioSessionControlling {
  func activate(for requester: AudioSessionPlayer, then: (@MainActor @Sendable () -> Void)?) {
    activateCount += 1
    activateRequesters.append(requester)
    if let then { activateThens.append(then) }
    onSeamCall?("activate")
  }

  func cancelRelease(for requester: AudioSessionPlayer) {
    cancelReleaseCount += 1
    cancelReleaseRequesters.append(requester)
    onSeamCall?("cancelRelease")
  }

  func scheduleRelease() {
    scheduleReleaseCount += 1
    onSeamCall?("scheduleRelease")
  }

  func detach(_ player: AudioSessionPlayer?) {
    detached.append(player)
    onSeamCall?("detach")
  }

  var isOtherAudioPlaying: Bool { otherAudioPlaying }
}

/// A Player whose retry loop sees a play intent of `retries`, or the real one when `retries` is
/// nil, persisting to a test-only defaults suite. Without a play intent, a retryable failure is
/// left to the next play.
@MainActor
func makePlayer(
  engine: MockPlayerEngine = MockPlayerEngine(),
  retry: RetryLoop = makeRetryLoop(),
  sleepTimerScheduler: any SleepTimerScheduling = ManualSleepTimerScheduler(),
  saveInterval: Duration = .seconds(5),
  channelMode: ChannelMode = .stereo,
) -> Player {
  let player = Player(
    engine: engine, audioSession: engine, retry: retry, sleepTimerScheduler: sleepTimerScheduler,
    persistenceDefaults: UserDefaults(suiteName: "PlayerTests")!, persistenceSaveInterval: saveInterval,
    channelMode: channelMode,
  )
  // The Player reports its play intent to the loop from here on, starting from none.
  retry.playIntentChanged(false)
  return player
}

// MARK: - Mock PlayerCallbacks

@MainActor
final class MockPlayerCallbacks: PlayerCallbacks {
  var playbackChanges: [Playback] = []
  var activeTrackChanges: [PlaybackActiveTrackChangedEvent] = []
  var progressUpdates: [PlaybackProgressUpdatedEvent] = []
  var playWhenReadyChanges: [Bool] = []
  var playingStateChanges: [PlayingState] = []
  var queueEndedEvents: [PlaybackQueueEndedEvent] = []
  var queueChanges: [[Track]] = []
  var queueAndTrackOrder: [String] = []
  var repeatModeChanges: [RepeatModeChangedEvent] = []
  var shuffleEnabledChanges: [Bool] = []
  var channelModeChanges: [ChannelModeChangedEvent] = []
  var errorEvents: [PlaybackErrorEvent] = []
  var playbackIntervalFiredCount = 0
  var timedMetadata: [TimedMetadata] = []

  var publishOrder: [String] = []
  /// Called on each repeat-mode or play-intent change, as `HybridAudioBrowser` forwards them.
  var onSettingChanged: (() -> Void)?

  func playerDidChangePlayback(_ playback: Playback) {
    publishOrder.append("playback")
    playbackChanges.append(playback)
  }

  func playerDidChangeActiveTrack(_ event: PlaybackActiveTrackChangedEvent) {
    activeTrackChanges.append(event)
    queueAndTrackOrder.append("activeTrack")
  }

  func playerDidUpdateProgress(_ event: PlaybackProgressUpdatedEvent) {
    progressUpdates.append(event)
  }

  func playerDidFirePlaybackInterval() {
    playbackIntervalFiredCount += 1
  }

  func playerDidChangePlayWhenReady(_ playWhenReady: Bool) {
    publishOrder.append("playWhenReady")
    playWhenReadyChanges.append(playWhenReady)
    onSettingChanged?()
  }

  func playerDidChangePlayingState(_ state: PlayingState) {
    publishOrder.append("playingState")
    playingStateChanges.append(state)
  }

  func playerDidEndQueue(_ event: PlaybackQueueEndedEvent) {
    queueEndedEvents.append(event)
  }

  func playerDidChangeQueue(_ tracks: [Track]) {
    queueChanges.append(tracks)
    queueAndTrackOrder.append("queue")
  }

  func playerDidChangeRepeatMode(_ event: RepeatModeChangedEvent) {
    repeatModeChanges.append(event)
    onSettingChanged?()
  }

  func playerDidChangeShuffleEnabled(_ enabled: Bool) {
    shuffleEnabledChanges.append(enabled)
  }

  func playerDidChangeChannelMode(_ event: ChannelModeChangedEvent) {
    channelModeChanges.append(event)
  }

  func playerDidError(_ event: PlaybackErrorEvent) {
    errorEvents.append(event)
  }

  func playerDidReceiveTimedMetadata(_ metadata: TimedMetadata) {
    publishOrder.append("timedMetadata")
    timedMetadata.append(metadata)
  }

  var sleepTimerChanges: [SleepTimerState?] = []
  func playerDidChangeSleepTimer(_ state: SleepTimerState?) {
    sleepTimerChanges.append(state)
  }
}

// MARK: - RetryLoop

/// An enabled RetryLoop with play intent that waits `delay` seconds before each reconnect, or gives
/// up on the first connection that delivers nothing when `givesUp`.
@MainActor
func makeRetryLoop(givesUp: Bool = false, delay: TimeInterval = 0) -> RetryLoop {
  let clock = SkippingClock()
  let loop = RetryLoop(clock: clock, sleep: { ms in
    if delay > 0 { try await Task.sleep(for: .seconds(delay)) }
    clock.skip(ms)
  })
  loop.updatePolicy(from: givesUp ? .second(RetryConfig(
    maxRetries: 0, maxRetryDurationMs: nil, firstConnectMaxRetryDurationMs: nil,
  )) : .first(true))
  loop.playIntentChanged(true)
  return loop
}

/// An enabled RetryLoop on a `VirtualClock`, which gives up on the first connection that delivers
/// nothing when `givesUp`.
@MainActor
func makeVirtualRetryLoop(givesUp: Bool = false, online: Bool = true) -> (RetryLoop, VirtualClock) {
  let clock = VirtualClock()
  let loop = RetryLoop(online: online, clock: clock)
  loop.updatePolicy(from: givesUp ? .second(RetryConfig(
    maxRetries: 0, maxRetryDurationMs: nil, firstConnectMaxRetryDurationMs: nil,
  )) : .first(true))
  return (loop, clock)
}

/// Real time, plus every wait skipped so far: a test need not sit out the waits between connects.
final class SkippingClock: RetryClock, @unchecked Sendable {
  private let real = ContinuousRetryClock()
  private let lock = NSLock()
  private var skippedMs = 0

  var nowMs: Int { real.nowMs + lock.withLock { skippedMs } }
  nonisolated(nonsending) func sleep(ms: Int) async throws { try await real.sleep(ms: ms) }
  func skip(_ ms: Int) { lock.withLock { skippedMs += ms } }
}

/// A `RetryClock` that moves only when `run(until:)` moves it, firing what falls due in time order.
/// `run` lets woken tasks catch up by yielding 20 times on the main actor. That count is not a
/// timing margin: it holds only while every woken task stays on the main actor until its next sleep.
final class VirtualClock: RetryClock, @unchecked Sendable {
  private struct Timer {
    let atMs: Int
    let order: Int
    var action: (@MainActor () -> Void)?
    var sleeper: CheckedContinuation<Void, Error>?
  }

  private let lock = NSLock()
  private var _nowMs = 0
  private var timers: [Int: Timer] = [:]
  private var nextOrder = 0

  var nowMs: Int { lock.withLock { _nowMs } }

  private func allocate() -> Int {
    lock.withLock {
      defer { nextOrder += 1 }
      return nextOrder
    }
  }

  /// Runs `action` at `atMs` on this clock.
  func at(_ atMs: Int, _ action: @escaping @MainActor () -> Void) {
    let id = allocate()
    lock.withLock { timers[id] = Timer(atMs: atMs, order: id, action: action) }
  }

  /// Registers and wakes on the main actor, where `run`'s yields wait for it.
  nonisolated(nonsending) func sleep(ms: Int) async throws {
    if !isMainThread() { Issue.record("VirtualClock's sleep was called off the main actor") }
    let id = allocate()
    try await withTaskCancellationHandler(operation: {
      try await withCheckedThrowingContinuation(isolation: MainActor.shared) { (continuation: CheckedContinuation<Void, Error>) in
        let cancelled = lock.withLock {
          guard !Task.isCancelled else { return true }
          timers[id] = Timer(atMs: _nowMs + ms, order: id, sleeper: continuation)
          return false
        }
        if cancelled { continuation.resume(throwing: CancellationError()) }
      }
    }, onCancel: {
      // Whichever of the cancel and `run` removes the timer resumes it.
      lock.withLock { timers.removeValue(forKey: id) }?.sleeper?.resume(throwing: CancellationError())
    }, isolation: MainActor.shared)
  }

  /// Fires every timer due up to `endMs` in time order, letting the tasks each wakes run first.
  @MainActor
  func run(until endMs: Int) async {
    while true {
      await settle()
      let next = lock.withLock { () -> Timer? in
        guard let next = timers.values.min(by: { ($0.atMs, $0.order) < ($1.atMs, $1.order) }),
              next.atMs <= endMs
        else { return nil }
        timers.removeValue(forKey: next.order)
        _nowMs = max(_nowMs, next.atMs)
        return next
      }
      guard let next else { break }
      next.action?()
      next.sleeper?.resume()
    }
    lock.withLock { _nowMs = max(_nowMs, endMs) }
  }

  @MainActor
  private func settle() async {
    for _ in 0 ..< 20 {
      await Task.yield()
    }
  }
}

private func isMainThread() -> Bool { Thread.isMainThread }
