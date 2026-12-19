@testable import AudioBrowserTestable
import Foundation
import Testing

@MainActor
private func makeCoordinator() -> (
  player: Player,
  engine: MockPlayerEngine,
  callbacks: MockPlayerCallbacks,
  clock: ManualSleepTimerScheduler,
) {
  let clock = ManualSleepTimerScheduler()
  let engine = MockPlayerEngine()
  let player = makePlayer(engine: engine, sleepTimerScheduler: clock)
  let callbacks = MockPlayerCallbacks()
  player.callbacks = callbacks
  return (player, engine, callbacks, clock)
}

@MainActor
private func loadTrack(
  _ player: Player,
  id: String = "t1",
  src: String? = "https://example.com/audio.mp3",
  title: String = "Test Track",
) throws {
  let track = Track(id: id, src: src, title: title)
  try player.setQueue([track])
}

// MARK: - Transition + Side Effects

@Suite("Player - transition + side effects")
struct TransitionTests {
  @Test @MainActor
  func toReady_startsPlayback_whenPlayWhenReady() throws {
    let (c, eh, _, _) = makeCoordinator()
    try loadTrack(c)
    c.setPlayWhenReady(true)
    eh.startPlaybackCallCount = 0

    c.transition(.bufferingSufficient)

    #expect(c.state == .ready)
    #expect(eh.startPlaybackCallCount == 1)
  }

  @Test @MainActor
  func toReady_doesNotStart_whenNotPlayWhenReady() throws {
    let (c, eh, _, _) = makeCoordinator()
    try loadTrack(c)
    c.transition(.bufferingSufficient)

    #expect(c.state == .ready)
    #expect(eh.startPlaybackCallCount == 0)
  }

  @Test @MainActor
  func toLoading_setsTimePitchAlgorithm() {
    let (c, eh, _, _) = makeCoordinator()

    c.transition(.trackLoading)

    #expect(c.state == .loading)
    #expect(eh.setTimePitchCallCount == 1)
  }

  @Test @MainActor
  func toError_setsPlaybackError() {
    let (c, _, _, _) = makeCoordinator()

    c.transition(.errorOccurred(.playbackFailed))

    #expect(c.state == .error)
    #expect(c.errorStatus.error == .playbackFailed)
  }

  @Test @MainActor
  func leavingError_clearsPlaybackError() {
    let (c, _, _, _) = makeCoordinator()
    c.transition(.errorOccurred(.playbackFailed))
    #expect(c.errorStatus.error == .playbackFailed)

    c.transition(.trackLoading)

    #expect(c.state == .loading)
    #expect(c.errorStatus.error == nil)
  }

  @Test @MainActor
  func errorToError_updatesAndEmits() {
    let (c, _, cb, _) = makeCoordinator()
    c.transition(.errorOccurred(.playbackFailed))
    cb.playbackChanges.removeAll()
    cb.errorEvents.removeAll()

    c.transition(.errorOccurred(.notConnectedToInternet))

    #expect(c.state == .error)
    #expect(c.errorStatus.error == .notConnectedToInternet)
    #expect(cb.playbackChanges.count == 1)
    #expect(cb.errorEvents.count == 1)
  }
}

// MARK: - Retrying Errors

@MainActor
private func makeRetrying() -> (
  Player, RetryLoop, MockPlayerCallbacks,
  MockPlayerEngine,
) {
  let retryHandler = makeRetryLoop()
  let engine = MockPlayerEngine()
  let player = makePlayer(engine: engine, retry: retryHandler)
  // The loop's intent alone, so a test drives the states without the engine calls a play makes.
  retryHandler.playIntentChanged(true)
  let callbacks = MockPlayerCallbacks()
  player.callbacks = callbacks
  return (player, retryHandler, callbacks, engine)
}

/// Retry-loop errors are advisory: they ride on the current state's playbackChanges,
/// never transition it and never reach playerDidError.
@Suite("Player - retrying errors")
struct RetryingErrorTests {
  /// @canon spec-a-reconnect-shows-an-advisory-error-and-no-final-one
  @Test @MainActor
  func retryingError_attachesToCurrentState() async {
    let (c, _, cb, _) = makeRetrying()
    c.transition(.trackLoading)
    cb.playbackChanges.removeAll()

    c.retry.handleError(URLError(.cannotConnectToHost), context: .mediaLoad)

    #expect(c.state == .loading)
    #expect(c.errorStatus.error == .hostUnreachable)
    #expect(cb.playbackChanges.count == 1)
    #expect(cb.playbackChanges.last?.state == .loading)
    #expect(cb.playbackChanges.last?.error?.retrying == true)
    #expect(cb.errorEvents.isEmpty)
    await c.retry.pendingTask?.value
  }

  /// Each emission re-renders now-playing, so a repeat every backoff tick must not re-emit.
  @Test @MainActor
  func repeatedIdenticalFailure_emitsOnce() async {
    let (c, _, cb, _) = makeRetrying()
    c.transition(.trackLoading)
    cb.playbackChanges.removeAll()

    c.retry.handleError(URLError(.cannotConnectToHost), context: .mediaLoad)
    await c.retry.pendingTask?.value
    c.retry.handleError(URLError(.cannotConnectToHost), context: .mediaLoad)
    await c.retry.pendingTask?.value

    #expect(cb.playbackChanges.count == 1)
  }

  /// Buffered audio still plays, so the advisory must not replace the song line (as on Android).
  @Test @MainActor
  func retryingErrorWhilePlaying_isSuppressed() async {
    let (c, _, cb, _) = makeRetrying()
    c.transition(.avPlayerPlaying)
    cb.playbackChanges.removeAll()

    c.retry.handleError(URLError(.cannotConnectToHost), context: .playback)

    #expect(c.errorStatus.error == nil)
    #expect(cb.playbackChanges.isEmpty)
    await c.retry.pendingTask?.value
  }

  @Test @MainActor
  func recovery_clearsTheRetryingError() async {
    let (c, _, cb, _) = makeRetrying()
    c.transition(.trackLoading)
    c.retry.handleError(URLError(.cannotConnectToHost), context: .mediaLoad)
    await c.retry.pendingTask?.value

    c.transition(.loadSeekCompleted)

    #expect(c.state == .ready)
    #expect(c.errorStatus.error == nil)
    #expect(cb.playbackChanges.last?.error == nil)
  }

  @Test @MainActor
  func exhaustion_hardensIntoTerminalError() async {
    let (c, retryHandler, cb, _) = makeRetrying()
    retryHandler.updatePolicy(from: .second(RetryConfig(
      maxRetries: 1, maxRetryDurationMs: nil, firstConnectMaxRetryDurationMs: nil,
    )))
    c.transition(.trackLoading)
    c.retry.handleError(URLError(.cannotConnectToHost), context: .mediaLoad)
    await c.retry.pendingTask?.value

    // With no track, the reload starts no connection: the second failure needs one of its own.
    c.retry.connectionStarted()
    c.retry.handleError(URLError(.cannotConnectToHost), context: .mediaLoad)
    await c.retry.pendingTask?.value

    #expect(c.state == .error)
    #expect(cb.playbackChanges.last?.state == .error)
    #expect(cb.playbackChanges.last?.error?.retrying == nil)
    #expect(cb.errorEvents.count == 1)
  }

  /// The listener chose to pause, so the retry the pause stops is no failure; the next play
  /// reloads where it failed, since the item it would have replaced is dead.
  @Test @MainActor
  func pauseDuringRetry_staysQuietAndReloadsOnPlay() async throws {
    let (c, eh, cb) = try makePlayingWithRetries()
    eh.resumePosition = 42
    c.retry.handleError(URLError(.cannotConnectToHost), context: .playback)
    let retrying = c.retry.pendingTask

    c.pause()
    await retrying?.value

    #expect(c.state != .error)
    #expect(cb.errorEvents.isEmpty)
    #expect(eh.resolveAndLoadCalls.isEmpty)

    c.play()

    #expect(eh.resolveAndLoadCalls.count == 1)
    #expect(c.deferredSeek.target == 42)
  }

  /// AVPlayer fails a paused live item once its data stalls.
  @Test @MainActor
  func retryableFailureWhilePaused_staysPausedAndReloadsOnPlay() throws {
    let (c, eh, cb) = try makePlayingWithRetries()
    eh.resumePosition = 42
    c.pause()
    let changesBefore = cb.playbackChanges.count

    eh.emit(.failed(NSError(domain: "CoreMediaErrorDomain", code: -16830), httpStatusCode: nil))

    #expect(c.state == .paused)
    #expect(cb.errorEvents.isEmpty)
    #expect(cb.playbackChanges.dropFirst(changesBefore).allSatisfy { $0.error == nil })
    #expect(c.retry.pendingTask == nil)
    #expect(eh.resolveAndLoadCalls.isEmpty)
    #expect(c.getPlayback().state == .paused)
    #expect(c.getPlayback().error == nil)

    c.play()

    #expect(eh.resolveAndLoadCalls.count == 1)
    #expect(c.deferredSeek.target == 42)
  }

  @Test @MainActor
  func aParkedLoadThatKeepsFailingAfterPlay_endsInTheTerminalErrorOnAFullBudget() async throws {
    let (c, eh, cb) = try makePlayingWithRetries()
    c.retry.updatePolicy(from: .second(RetryConfig(
      maxRetries: 2, maxRetryDurationMs: nil, firstConnectMaxRetryDurationMs: nil,
    )))
    let stall = NSError(domain: "CoreMediaErrorDomain", code: -16830)
    // One retry spent before the pause; the play after it starts the count over.
    eh.emit(.failed(stall, httpStatusCode: nil))
    await c.retry.pendingTask?.value

    c.pause()
    eh.emit(.failed(stall, httpStatusCode: nil))
    c.play()
    eh.resolveAndLoadCalls.removeAll()

    for _ in 0 ..< 3 {
      eh.emit(.failed(stall, httpStatusCode: nil))
      await c.retry.pendingTask?.value
    }

    #expect(eh.resolveAndLoadCalls.count == 2)
    #expect(c.state == .error)
    #expect(cb.errorEvents.count == 1)
    #expect(c.getPlayback().error != nil)
  }

  @Test @MainActor
  func nonRetryableFailureWhilePaused_isTerminal() throws {
    let (c, eh, cb) = try makePlayingWithRetries()
    c.pause()
    eh.emit(.failed(URLError(.fileDoesNotExist), httpStatusCode: 404))
    #expect(c.state == .error)
    #expect(cb.errorEvents.count == 1)
  }

  @Test @MainActor
  func pauseDuringRetry_whileBuffering_reportsPausedWithoutTheRetryingError() throws {
    let (c, eh, cb) = try makePlayingWithRetries()
    c.transition(.avPlayerWaiting)
    eh.emit(.failed(URLError(.cannotConnectToHost), httpStatusCode: nil))
    #expect(cb.playbackChanges.last?.error?.retrying == true)

    c.pause()

    #expect(cb.playbackChanges.last?.state == .paused)
    #expect(cb.playbackChanges.last?.error == nil)
  }

  @Test @MainActor
  func pauseDuringRetry_whileLoading_reportsPausedWithoutTheRetryingError() throws {
    let (c, eh, cb) = try makePlayingWithRetries()
    c.reloadResolving(startFromCurrentTime: false)
    eh.emit(.loadFailed(URLError(.cannotConnectToHost)))
    #expect(cb.playbackChanges.last?.state == .loading)
    #expect(cb.playbackChanges.last?.error?.retrying == true)

    c.pause()

    #expect(cb.playbackChanges.last?.state == .paused)
    #expect(cb.playbackChanges.last?.error == nil)
  }

  @Test @MainActor
  func interruptionDuringALoadRetry_reportsPaused() throws {
    let (c, eh, cb) = try makePlayingWithRetries()
    c.reloadResolving(startFromCurrentTime: false)
    eh.hasLoadedAsset = false
    eh.emit(.loadFailed(URLError(.cannotConnectToHost)))

    c.handleInterruptionBegan()

    #expect(cb.playbackChanges.last?.state == .paused)
  }

  /// The failed item can't seek, so a seek waits for the reload, as one does while loading.
  @Test @MainActor
  func seekAfterPauseDuringRetry_landsOnTheReload() throws {
    let (c, eh, _) = try makePlayingWithRetries()
    eh.resumePosition = 42
    eh.currentTime = 42
    c.retry.handleError(URLError(.cannotConnectToHost), context: .playback)
    c.pause()

    c.seek(by: 10)
    #expect(c.deferredSeek.target == 52)
    c.seek(to: 100)
    c.play()

    #expect(eh.seekCalls.isEmpty)
    #expect(c.deferredSeek.target == 100)
  }

  @Test @MainActor
  func pauseDuringRetry_refillsTheBudgets() async throws {
    let (c, _, cb) = try makePlayingWithRetries()
    c.retry.updatePolicy(from: .second(RetryConfig(
      maxRetries: 1, maxRetryDurationMs: nil, firstConnectMaxRetryDurationMs: nil,
    )))
    c.retry.handleError(URLError(.cannotConnectToHost), context: .playback)
    await c.retry.pendingTask?.value
    c.retry.handleError(URLError(.cannotConnectToHost), context: .playback)

    c.pause()
    c.play()
    c.retry.handleError(URLError(.cannotConnectToHost), context: .playback)
    await c.retry.pendingTask?.value

    #expect(c.state != .error)
    #expect(cb.errorEvents.isEmpty)
  }

  @Test @MainActor
  func aRetryNowDuringABackoff_reloadsOnce() async throws {
    let (c, eh, cb) = try makePlayingWithRetries()
    c.retry.handleError(URLError(.cannotConnectToHost), context: .playback)
    let retrying = c.retry.pendingTask

    c.retryNow()
    await retrying?.value

    #expect(eh.resolveAndLoadCalls.count == 1)
    #expect(c.retry.pendingTask == nil)
    #expect(cb.errorEvents.isEmpty)
  }

  @Test @MainActor
  func pauseDuringRetry_thenStop_playsFromTheStart() throws {
    let (c, eh, _) = try makePlayingWithRetries()
    eh.resumePosition = 42
    c.retry.handleError(URLError(.cannotConnectToHost), context: .playback)

    c.pause()
    c.stop()
    c.play()

    #expect(eh.resolveAndLoadCalls.count == 1)
    #expect(c.deferredSeek.target ?? 0 == 0)
  }
}

/// Playing a track whose retries follow the play intent and back off long enough to pause in.
@MainActor
private func makePlayingWithRetries() throws -> (Player, MockPlayerEngine, MockPlayerCallbacks) {
  let engine = MockPlayerEngine()
  let player = makePlayer(engine: engine, retry: makeRetryLoop(delay: 0.05))
  let callbacks = MockPlayerCallbacks()
  player.callbacks = callbacks
  try startPlaying(player, engine)
  // The engine's position counts only once an item is prepared.
  engine.emit(.itemPrepared(likelyToKeepUp: false))
  engine.resolveAndLoadCalls.removeAll()
  return (player, engine, callbacks)
}

// MARK: - emitStateChange

@Suite("Player - emitStateChange")
struct EmitStateChangeTests {
  @Test @MainActor
  func alwaysEmits_playerDidChangePlayback() {
    let (c, _, cb, _) = makeCoordinator()

    c.transition(.trackLoading)

    #expect(cb.playbackChanges.count == 1)
    #expect(cb.playbackChanges.first?.state == .loading)
  }

  @Test @MainActor
  func emitsErrorCallback_onEnterError() {
    let (c, _, cb, _) = makeCoordinator()

    c.transition(.errorOccurred(.playbackFailed))

    #expect(cb.errorEvents.count == 1)
  }

  @Test @MainActor
  func emitsErrorCallback_onLeaveError() {
    let (c, _, cb, _) = makeCoordinator()
    c.transition(.errorOccurred(.playbackFailed))
    cb.errorEvents.removeAll()

    c.transition(.trackLoading)

    #expect(cb.errorEvents.count == 1)
    #expect(cb.errorEvents.first?.error == nil)
  }

  @Test @MainActor
  func emitsQueueEnded_onEndedAndLastTrack() throws {
    let (c, eh, cb, _) = makeCoordinator()
    try loadTrack(c)
    eh.currentTime = 42
    cb.queueEndedEvents.removeAll()

    c.transition(.trackEndedNaturally)

    #expect(cb.queueEndedEvents.count == 1)
    #expect(cb.queueEndedEvents.first?.position == 42)
    #expect(cb.queueEndedEvents.first?.track == 0)
  }
}

// MARK: - Observer Guards

@Suite("Player - observer guards")
struct ObserverGuardTests {
  @Test @MainActor
  func timeControlStatus_paused_nearTrackEnd_ignored() {
    let (c, eh, cb, _) = makeCoordinator()
    c.transition(.avPlayerPlaying)
    cb.playbackChanges.removeAll()
    eh.hasLoadedAsset = true
    // Within the last 0.5 s, where Player ignores a pause.
    eh.currentTime = 99.8
    eh.duration = 100

    eh.emit(.timeControlStatus(.paused, waitingForNoItem: false))

    #expect(c.state == .playing)
  }

  @Test @MainActor
  func timeControlStatus_paused_noAsset_transitionsToNone() {
    let (c, eh, _, _) = makeCoordinator()
    c.transition(.avPlayerPlaying)
    eh.hasLoadedAsset = false
    eh.currentTime = 0
    eh.duration = 0

    eh.emit(.timeControlStatus(.paused, waitingForNoItem: false))

    #expect(c.state == .none)
  }

  @Test @MainActor
  func timeControlStatus_paused_withAsset_notPlayWhenReady_transitionsToPaused() {
    let (c, eh, _, _) = makeCoordinator()
    c.transition(.avPlayerPlaying)
    eh.hasLoadedAsset = true
    eh.currentTime = 10
    eh.duration = 100
    c.setPlayWhenReady(false)

    eh.emit(.timeControlStatus(.paused, waitingForNoItem: false))

    #expect(c.state == .paused)
  }

  @Test @MainActor
  func timeControlStatus_paused_withAsset_playWhenReady_ignored() {
    let (c, eh, _, _) = makeCoordinator()
    c.transition(.avPlayerPlaying)
    eh.hasLoadedAsset = true
    eh.currentTime = 10
    eh.duration = 100
    c.setPlayWhenReady(true)

    eh.emit(.timeControlStatus(.paused, waitingForNoItem: false))

    #expect(c.state == .playing)
  }

  @Test @MainActor
  func timeControlStatus_ignored_duringLoading() {
    let (c, eh, cb, _) = makeCoordinator()
    c.transition(.trackLoading)
    cb.playbackChanges.removeAll()

    eh.emit(.timeControlStatus(.paused, waitingForNoItem: false))

    #expect(c.state == .loading)
    #expect(cb.playbackChanges.isEmpty)
  }

  @Test @MainActor
  func waiting_noAsset_ignored() {
    let (c, eh, _, _) = makeCoordinator()
    c.transition(.avPlayerPlaying)
    eh.hasLoadedAsset = false

    eh.emit(.timeControlStatus(.waitingToPlayAtSpecifiedRate, waitingForNoItem: false))

    #expect(c.state == .playing)
  }

  @Test @MainActor
  func waiting_withAsset_transitionsToBuffering() {
    let (c, eh, _, _) = makeCoordinator()
    c.transition(.avPlayerPlaying)
    eh.hasLoadedAsset = true

    eh.emit(.timeControlStatus(.waitingToPlayAtSpecifiedRate, waitingForNoItem: false))

    #expect(c.state == .buffering)
  }

  @Test @MainActor
  func playbackLikelyToKeepUp_false_ignored() {
    let (c, eh, cb, _) = makeCoordinator()
    c.transition(.trackLoading)
    cb.playbackChanges.removeAll()

    eh.emit(.likelyToKeepUp(false))

    #expect(c.state == .loading)
    #expect(cb.playbackChanges.isEmpty)
  }

  @Test @MainActor
  func playbackLikelyToKeepUp_true_transitionsToReady() {
    let (c, eh, _, _) = makeCoordinator()
    c.transition(.trackLoading)
    eh.hasLoadedAsset = true
    eh.hasItem = true

    eh.emit(.likelyToKeepUp(true))

    #expect(c.state == .ready)
  }

  @Test @MainActor
  func audioDidStart_ignored_duringLoading() {
    let (c, eh, _, _) = makeCoordinator()
    c.transition(.trackLoading)

    eh.emit(.audioDidStart)

    #expect(c.state == .loading)
  }

  @Test @MainActor
  func audioDidStart_transitionsToPlaying() {
    let (c, eh, _, _) = makeCoordinator()
    c.setPlayWhenReady(true)
    c.transition(.bufferingSufficient)

    eh.emit(.audioDidStart)

    #expect(c.state == .playing)
  }
}

// MARK: - playWhenReady

@Suite("Player - playWhenReady")
struct PlayWhenReadyTests {
  /// @canon spec-a-recovery-asks-for-a-fresh-url
  @Test @MainActor
  func true_fromError_triggersReload() throws {
    let (c, eh, _, _) = makeCoordinator()
    try loadTrack(c)
    // The engine's position counts only once an item is prepared.
    eh.emit(.itemPrepared(likelyToKeepUp: false))
    c.transition(.errorOccurred(.playbackFailed))
    eh.resumePosition = 42
    let resolvesBefore = eh.resolveAndLoadCalls.count

    c.setPlayWhenReady(true)

    // .error recreates the AVPlayer and resumes where it failed.
    #expect(eh.recreateCount == 1)
    #expect(eh.resolveAndLoadCalls.count == resolvesBefore + 1)
    #expect(c.state == .loading)
    #expect(c.deferredSeek.target == 42)
  }

  @Test @MainActor
  func toggle_fromErrorWithIntentRaised_reloads() throws {
    let (c, eh, _, _) = makeCoordinator()
    try loadTrack(c)
    c.setPlayWhenReady(true)
    c.transition(.errorOccurred(.playbackFailed))
    let resolvesBefore = eh.resolveAndLoadCalls.count

    c.togglePlayback()

    #expect(c.playWhenReady)
    #expect(eh.resolveAndLoadCalls.count == resolvesBefore + 1)
    #expect(c.state == .loading)
  }

  @Test @MainActor
  func true_fromStopped_triggersReload() throws {
    let (c, eh, _, _) = makeCoordinator()
    try loadTrack(c)
    c.transition(.stopped)
    eh.resumePosition = 42
    let resolvesBefore = eh.resolveAndLoadCalls.count

    c.setPlayWhenReady(true)

    #expect(eh.recreateCount == 0)
    #expect(eh.resolveAndLoadCalls.count == resolvesBefore + 1)
    #expect(c.deferredSeek.target == nil) // a stop restarts from the start
  }

  @Test @MainActor
  func true_notLoading_startsPlayback() {
    let (c, eh, _, _) = makeCoordinator()
    c.transition(.bufferingSufficient)

    c.setPlayWhenReady(true)

    #expect(eh.startPlaybackCallCount >= 1)
  }

  @Test @MainActor
  func false_notLoading_pausesPlayback() {
    let (c, eh, _, _) = makeCoordinator()
    c.transition(.avPlayerPlaying)
    c.setPlayWhenReady(true)
    eh.pausePlaybackCallCount = 0

    c.setPlayWhenReady(false)

    #expect(eh.pausePlaybackCallCount == 1)
  }

  @Test @MainActor
  func noOp_duringLoading() {
    let (c, eh, _, _) = makeCoordinator()
    c.transition(.trackLoading)
    eh.startPlaybackCallCount = 0
    eh.pausePlaybackCallCount = 0

    c.setPlayWhenReady(true)

    #expect(eh.startPlaybackCallCount == 0)
    #expect(eh.pausePlaybackCallCount == 0)
  }

  @Test @MainActor
  func emitsCallback_onChange() {
    let (c, _, cb, _) = makeCoordinator()

    c.setPlayWhenReady(true)

    #expect(cb.playWhenReadyChanges.count == 1)
    #expect(cb.playWhenReadyChanges.first == true)
  }
}

// MARK: - Skip availability (next/previous greying)

@Suite("Player - skip availability")
struct SkipAvailabilityCoordinatorTests {
  private static func multiTrack() -> [Track] {
    [
      Track(id: "t1", src: "https://example.com/1.mp3", title: "Track 1"),
      Track(id: "t2", src: "https://example.com/2.mp3", title: "Track 2"),
    ]
  }

  @Test @MainActor
  func singleTrack_disablesBoth() throws {
    let (c, eh, _, _) = makeCoordinator()
    try c.setQueue([Track(id: "t1", src: "https://example.com/1.mp3", title: "Track 1")])

    #expect(eh.updateSkipAvailabilityCalls.last?.canNext == false)
    #expect(eh.updateSkipAvailabilityCalls.last?.canPrevious == false)
  }

  @Test @MainActor
  func firstOfMany_nextOnly() throws {
    let (c, eh, _, _) = makeCoordinator()
    try c.setQueue(Self.multiTrack())

    #expect(eh.updateSkipAvailabilityCalls.last?.canNext == true)
    #expect(eh.updateSkipAvailabilityCalls.last?.canPrevious == false)
  }

  @Test @MainActor
  func lastOfMany_previousOnly() throws {
    let (c, eh, _, _) = makeCoordinator()
    try c.setQueue(Self.multiTrack())
    try? c.skipTo(1)

    #expect(eh.updateSkipAvailabilityCalls.last?.canNext == false)
    #expect(eh.updateSkipAvailabilityCalls.last?.canPrevious == true)
  }

  @Test @MainActor
  func repeatAll_repushesAvailability_atEnd() throws {
    let (c, eh, _, _) = makeCoordinator()
    try c.setQueue(Self.multiTrack())
    try? c.skipTo(1)
    eh.updateSkipAvailabilityCalls.removeAll()

    // Repeat-all wraps, so Next is available again at the last track.
    c.repeatMode = .queue

    #expect(eh.updateSkipAvailabilityCalls.last?.canNext == true)
    #expect(eh.updateSkipAvailabilityCalls.last?.canPrevious == true)
  }
}

// MARK: - handleCurrentTrackChanged

@Suite("Player - handleCurrentTrackChanged")
struct HandleCurrentTrackChangedTests {
  @Test @MainActor
  func clearsError_beforeTransition() throws {
    let (c, eh, _, _) = makeCoordinator()
    eh.hasLoadedAsset = true
    c.transition(.errorOccurred(.playbackFailed))
    #expect(c.errorStatus.error != nil)

    try loadTrack(c)

    #expect(c.errorStatus.error == nil)
  }

  @Test @MainActor
  func preservesPlayWhenReady_acrossLoading() throws {
    let (c, _, _, _) = makeCoordinator()
    c.setPlayWhenReady(true)

    try loadTrack(c)

    #expect(c.playWhenReady == true)
    #expect(c.state == .loading)
  }

  @Test @MainActor
  func nilSrc_transitionsToError() throws {
    let (c, _, cb, _) = makeCoordinator()

    let track = Track(id: "t1", path: "/no-source", src: nil, title: "No Source")
    try c.setQueue([track])

    #expect(c.state == .error)
    #expect(c.errorStatus.error == .invalidSourceUrl("nil"))
    #expect(cb.errorEvents.count >= 1)
  }

  @Test @MainActor
  func nilSrc_errorHoldsAgainstThePauseOfTheReplacedTrack() throws {
    let (c, eh, cb, _) = makeCoordinator()
    try c.setQueue([
      Track(id: "t1", src: "https://example.com/1.mp3", title: "Track 1"),
      Track(id: "t2", path: "/no-source", src: nil, title: "No Source"),
    ])
    try c.skipTo(1)
    cb.errorEvents.removeAll()

    eh.emit(.timeControlStatus(.paused, waitingForNoItem: false))

    #expect(c.state == .error)
    #expect(c.errorStatus.error == .invalidSourceUrl("nil"))
    #expect(cb.errorEvents.isEmpty)
  }

  @Test @MainActor
  func nilSrc_emitsActiveTrackChangedEvent() throws {
    let (c, _, cb, _) = makeCoordinator()
    try c.setQueue([
      Track(id: "t1", src: "https://example.com/1.mp3", title: "Track 1"),
      Track(id: "t2", path: "/no-source", src: nil, title: "No Source"),
    ])
    cb.activeTrackChanges.removeAll()

    try c.skipTo(1)

    #expect(cb.activeTrackChanges.count == 1)
    let event = cb.activeTrackChanges.first
    #expect(event?.track?.id == "t2")
    #expect(event?.index == 1)
    #expect(event?.lastTrack?.id == "t1")
    #expect(event?.lastIndex == 0)
    #expect(c.state == .error)
    #expect(c.errorStatus.error == .invalidSourceUrl("nil"))

    cb.activeTrackChanges.removeAll()
    try c.skipTo(0)

    #expect(cb.activeTrackChanges.first?.lastTrack?.id == "t2")
    #expect(cb.activeTrackChanges.first?.lastIndex == 1)
  }

  @Test @MainActor
  func emitsActiveTrackChangedEvent() throws {
    let (c, _, cb, _) = makeCoordinator()

    try loadTrack(c)

    #expect(cb.activeTrackChanges.count == 1)
    let event = cb.activeTrackChanges.first!
    #expect(event.lastIndex == nil)
    #expect(event.index == 0)
    #expect(event.track?.id == "t1")
  }
}

// MARK: - handleTrackDidPlayToEndTime

@Suite("Player - handleTrackDidPlayToEndTime")
struct HandleTrackDidPlayToEndTimeTests {
  @Test @MainActor
  func repeatTrack_replays() throws {
    let (c, eh, _, _) = makeCoordinator()
    try startPlaying(c, eh)
    c.repeatMode = .track
    eh.startPlaybackCallCount = 0

    eh.emit(.playedToEnd)

    #expect(eh.seekCalls == [0])
    #expect(eh.startPlaybackCallCount == 1)
  }

  /// The end-of-track sleep timer clears the intent just before this handler runs, so replaying
  /// would resume right after it paused. Without intent the track settles in .ended, where play()
  /// reloads. A repeating queue never ends, so no queue-ended event.
  @Test @MainActor
  func repeatTrack_withoutIntent_settlesEnded() throws {
    let (c, eh, cb, _) = makeCoordinator()
    try loadTrack(c)
    c.repeatMode = .track
    c.setPlayWhenReady(false)

    eh.emit(.playedToEnd)

    #expect(cb.queueEndedEvents.isEmpty)
    #expect(eh.seekCalls.isEmpty)
    #expect(c.state == .ended)
  }

  @Test @MainActor
  func lastTrack_noRepeat_transitionsToEnded() throws {
    let (c, eh, cb, _) = makeCoordinator()
    try loadTrack(c)
    c.repeatMode = .off

    eh.emit(.playedToEnd)

    #expect(c.state == .ended)
    #expect(cb.queueEndedEvents.count >= 1)
  }

  @Test @MainActor
  func midQueue_advancesToNext() throws {
    let (c, eh, cb, _) = makeCoordinator()
    let tracks = [
      Track(id: "t1", src: "https://example.com/1.mp3", title: "Track 1"),
      Track(id: "t2", src: "https://example.com/2.mp3", title: "Track 2"),
    ]
    try c.setQueue(tracks)
    cb.activeTrackChanges.removeAll()

    eh.emit(.playedToEnd)

    #expect(c.queue.currentIndex == 1)
    #expect(cb.activeTrackChanges.count == 1)
    #expect(cb.activeTrackChanges.first?.track?.id == "t2")
  }
}

// MARK: - Natural end drops play intent

/// A natural queue end leaves nothing to play, so `playWhenReady` drops. Held, it would invert
/// the play/pause toggle, hold the audio session, arm interruption resume into silence, and
/// leave play() from .ended a no-op.
@Suite("Player - natural end drops play intent")
struct NaturalEndPlayIntentTests {
  @Test @MainActor
  func naturalEnd_clearsPlayWhenReady() throws {
    let (c, eh, _, _) = makeCoordinator()
    try startPlaying(c, eh)

    eh.emit(.playedToEnd)

    #expect(c.state == .ended)
    #expect(c.playWhenReady == false)
  }

  @Test @MainActor
  func naturalEnd_requestsSessionRelease() throws {
    let (c, eh, _, _) = makeCoordinator()
    try startPlaying(c, eh)
    eh.scheduleReleaseCount = 0

    eh.emit(.playedToEnd)

    #expect(eh.scheduleReleaseCount == 1)
  }

  /// startPlayback() alone is a silent no-op on a player parked at the end of its item.
  @Test @MainActor
  func playAfterNaturalEnd_reloadsFromStart() throws {
    let (c, eh, _, _) = makeCoordinator()
    try startPlaying(c, eh)
    eh.emit(.playedToEnd)
    eh.resumePosition = 300
    let resolvesBefore = eh.resolveAndLoadCalls.count

    c.play()

    #expect(eh.resolveAndLoadCalls.count == resolvesBefore + 1)
    #expect(c.deferredSeek.target == nil)
  }

  /// The cleared intent opens the call site's `!playWhenReady` gate, so this pause reaches the
  /// state machine; the table's .ended guard must hold the state.
  @Test @MainActor
  func strayPauseAfterNaturalEnd_staysEnded() throws {
    let (c, eh, _, _) = makeCoordinator()
    try startPlaying(c, eh)
    eh.emit(.playedToEnd)
    #expect(c.state == .ended)

    eh.emit(.timeControlStatus(.paused, waitingForNoItem: false))

    #expect(c.state == .ended)
  }

  @Test @MainActor
  func interruptionAfterNaturalEnd_doesNotArmResume() throws {
    let (c, eh, _, _) = makeCoordinator()
    try startPlaying(c, eh)
    eh.emit(.playedToEnd)
    let resolvesBefore = eh.resolveAndLoadCalls.count

    c.handleInterruptionBegan()
    c.handleInterruptionEnded(shouldResume: true)

    #expect(c.playWhenReady == false)
    #expect(eh.resolveAndLoadCalls.count == resolvesBefore)
  }
}

// MARK: - Sleep Timer Fade

@Suite("Player - sleep timer fade")
struct SleepTimerFadeTests {
  /// A 20 s timer whose 10 s fade is half done.
  @MainActor
  private func startFade(_ c: Player, _ clock: ManualSleepTimerScheduler) {
    c.sleepTimerManager.set(seconds: 20, fadeDuration: 10)
    clock.advance(to: 15)
  }

  @Test @MainActor
  func fadeStart_capturesPreFadeVolume() {
    let (c, eh, _, clock) = makeCoordinator()
    eh.volume = 0.8

    startFade(c, clock)
    #expect(eh.volume < 0.8)

    #expect(c.sleepTimerManager.isFading)
    c.sleepTimerManager.clear()
    #expect(eh.volume == 0.8)
  }

  @Test @MainActor
  func completion_pausesThenRestoresPreFadeVolume() throws {
    let (c, eh, _, clock) = makeCoordinator()
    try loadTrack(c)
    c.setPlayWhenReady(true)
    c.transition(.bufferingSufficient) // leave .loading so pause reaches the player
    eh.pausePlaybackCallCount = 0

    startFade(c, clock)
    #expect(eh.volume < 1.0)

    clock.advance(to: 20)

    #expect(c.playWhenReady == false)
    #expect(eh.pausePlaybackCallCount == 1)
    #expect(eh.volume == 1.0)
    #expect(!c.sleepTimerManager.isFading)
  }

  @Test @MainActor
  func completion_withoutFade_justPauses() throws {
    let (c, eh, _, clock) = makeCoordinator()
    try loadTrack(c)
    c.setPlayWhenReady(true)
    eh.volume = 0.8
    c.sleepTimerManager.set(seconds: 20)

    clock.advance(to: 20)

    #expect(c.playWhenReady == false)
    #expect(eh.volume == 0.8)
  }

  @Test @MainActor
  func fadeCancel_restoresPreFadeVolume() {
    let (c, eh, _, clock) = makeCoordinator()
    eh.volume = 0.8

    startFade(c, clock)
    #expect(eh.volume < 0.8)

    c.sleepTimerManager.set(seconds: 60)

    #expect(eh.volume == 0.8)
    #expect(!c.sleepTimerManager.isFading)
  }

  @Test @MainActor
  func pauseDuringFade_clearsSleepTimer() throws {
    let (c, _, _, clock) = makeCoordinator()
    try loadTrack(c)
    c.setPlayWhenReady(true)

    startFade(c, clock)
    c.pause()

    #expect(c.sleepTimerManager.get() == nil)
  }

  @Test @MainActor
  func pauseWithoutFade_leavesSleepTimerAlone() throws {
    let (c, _, _, _) = makeCoordinator()
    try loadTrack(c)
    c.setPlayWhenReady(true)
    c.sleepTimerManager.set(seconds: 60, fadeDuration: 10)

    c.pause()

    #expect(c.sleepTimerManager.get() != nil)
  }
}

// MARK: - Audio Session Interruptions

@MainActor
private func startPlaying(_ c: Player, _ eh: MockPlayerEngine) throws {
  try loadTrack(c)
  eh.hasLoadedAsset = true
  eh.hasItem = true
  c.setPlayWhenReady(true)
  c.transition(.avPlayerPlaying)
}

@Suite("Player - audio session interruptions")
struct InterruptionTests {
  @Test @MainActor
  func began_whilePlaying_pauses() throws {
    let (c, eh, _, _) = makeCoordinator()
    try startPlaying(c, eh)
    #expect(c.state == .playing)

    c.handleInterruptionBegan()

    #expect(c.state == .paused)
    #expect(c.playWhenReady == false)
  }

  /// iOS pauses the AVPlayer before the interruption arrives; with `playWhenReady` still true
  /// that pause is swallowed, so the handler must force the pause itself.
  @Test @MainActor
  func began_afterSwallowedTimeControlPause_stillPauses() throws {
    let (c, eh, _, _) = makeCoordinator()
    try startPlaying(c, eh)

    eh.emit(.timeControlStatus(.paused, waitingForNoItem: false))
    #expect(c.state == .playing)

    c.handleInterruptionBegan()

    #expect(c.state == .paused)
  }

  @Test @MainActor
  func ended_shouldResume_resumesWhenWasPlaying() throws {
    let (c, eh, _, _) = makeCoordinator()
    try startPlaying(c, eh)
    c.handleInterruptionBegan()
    #expect(c.playWhenReady == false)
    eh.startPlaybackCallCount = 0

    c.handleInterruptionEnded(shouldResume: true)

    #expect(c.playWhenReady == true)
    #expect(eh.startPlaybackCallCount == 1)
  }

  @Test @MainActor
  func ended_withoutShouldResume_staysPaused() throws {
    let (c, eh, _, _) = makeCoordinator()
    try startPlaying(c, eh)
    c.handleInterruptionBegan()

    c.handleInterruptionEnded(shouldResume: false)

    #expect(c.state == .paused)
    #expect(c.playWhenReady == false)
  }

  /// The host gates audio-session reactivation at interruption end on this, so a player paused
  /// when interrupted does not take a non-mixable session for a resume that never comes.
  @Test @MainActor
  func willResumeAfterInterruption_reflectsCapturedIntent() throws {
    let (c, eh, _, _) = makeCoordinator()
    try startPlaying(c, eh)

    c.handleInterruptionBegan()
    #expect(c.willResumeAfterInterruption == true)

    c.handleInterruptionEnded(shouldResume: false)
    #expect(c.willResumeAfterInterruption == false)

    // Paused by the first interruption, so nothing to resume.
    c.handleInterruptionBegan()
    #expect(c.willResumeAfterInterruption == false)
  }

  /// iOS nests interruptions (Siri, then a call): a second began must not re-capture the
  /// now-false intent.
  @Test @MainActor
  func doubleBegan_preservesResumeIntent() throws {
    let (c, eh, _, _) = makeCoordinator()
    try startPlaying(c, eh)

    c.handleInterruptionBegan()
    c.handleInterruptionBegan()
    c.handleInterruptionEnded(shouldResume: true)

    #expect(c.playWhenReady == true)
  }

  /// A refusal handled before the interruption that caused it pauses first, so the interruption
  /// captures nothing to resume.
  @Test @MainActor
  func activationFailedBeforeItsInterruption_resumesAfterIt() throws {
    let (c, eh, _, _) = makeCoordinator()
    try startPlaying(c, eh)

    c.handleAudioSessionActivationFailed()
    c.handleInterruptionBegan()
    c.handleInterruptionEnded(shouldResume: true)

    withKnownIssue("The refusal drops the play intent the interruption would have kept") {
      #expect(c.playWhenReady == true)
    }
  }

  /// Unplugging headphones during a call is a deliberate output loss: the call's end must not
  /// resume on the built-in speaker.
  @Test @MainActor
  func routeDisconnectDuringInterruption_cancelsResume() throws {
    let (c, eh, _, _) = makeCoordinator()
    try startPlaying(c, eh)
    c.handleInterruptionBegan()

    c.handleRouteDisconnected()
    c.handleInterruptionEnded(shouldResume: true)

    #expect(c.playWhenReady == false)
  }

  @Test @MainActor
  func stopDuringInterruption_isNotOverriddenByResume() throws {
    let (c, eh, _, _) = makeCoordinator()
    try startPlaying(c, eh)
    c.handleInterruptionBegan()
    let resolvesBefore = eh.resolveAndLoadCalls.count

    c.stop()
    c.handleInterruptionEnded(shouldResume: true)

    #expect(c.state == .stopped)
    #expect(c.playWhenReady == false)
    #expect(eh.resolveAndLoadCalls.count == resolvesBefore)
  }

  @Test @MainActor
  func userPauseDuringInterruption_overridesResume() throws {
    let (c, eh, _, _) = makeCoordinator()
    try startPlaying(c, eh)
    c.handleInterruptionBegan()

    c.play()
    c.pause()
    c.handleInterruptionEnded(shouldResume: true)

    #expect(c.playWhenReady == false)
  }

  @Test @MainActor
  func ended_doesNotResume_whenNotPlayingBeforeInterruption() throws {
    let (c, eh, _, _) = makeCoordinator()
    try startPlaying(c, eh)
    c.setPlayWhenReady(false)
    eh.emit(.timeControlStatus(.paused, waitingForNoItem: false))
    #expect(c.state == .paused)

    c.handleInterruptionBegan()
    c.handleInterruptionEnded(shouldResume: true)

    #expect(c.playWhenReady == false)
  }

  /// `.error` keeps the play intent, but the interruption stopped nothing: its end must not
  /// restart the stream.
  @Test @MainActor
  func ended_doesNotRestart_whenInterruptedInError() throws {
    let (c, eh, _, _) = makeCoordinator()
    try startPlaying(c, eh)
    c.transition(.errorOccurred(.playbackFailed))
    #expect(c.playWhenReady == true)
    let resolvesBefore = eh.resolveAndLoadCalls.count

    c.handleInterruptionBegan()
    #expect(c.willResumeAfterInterruption == false)
    c.handleInterruptionEnded(shouldResume: true)

    #expect(c.state == .error)
    #expect(c.playWhenReady == false)
    #expect(eh.resolveAndLoadCalls.count == resolvesBefore)
  }
}

// MARK: - Skip availability freshness

/// A mutation pushes next/previous availability once, after currentIndex and the shuffle order
/// settle; an earlier push leaves the lock-screen buttons wrong.
@Suite("Player - skip availability after mutations")
struct MutationSkipAvailabilityTests {
  @Test @MainActor
  func move_pushesPostMutationAvailability() throws {
    let (c, eh, _, _) = makeCoordinator()
    try c.setQueue([
      Track(id: "a", src: "https://example.com/a.mp3", title: "A"),
      Track(id: "b", src: "https://example.com/b.mp3", title: "B"),
    ])
    eh.updateSkipAvailabilityCalls.removeAll()

    try c.move(fromIndex: 0, toIndex: 1)

    // Current is now last.
    #expect(eh.updateSkipAvailabilityCalls.count == 1)
    #expect(eh.updateSkipAvailabilityCalls.last?.canNext == false)
  }

  @Test @MainActor
  func removeBeforeCurrent_pushesPostMutationAvailability() throws {
    let (c, eh, _, _) = makeCoordinator()
    try c.setQueue(
      [
        Track(id: "a", src: "https://example.com/a.mp3", title: "A"),
        Track(id: "b", src: "https://example.com/b.mp3", title: "B"),
        Track(id: "c", src: "https://example.com/c.mp3", title: "C"),
      ], initialIndex: 2,
    )
    eh.updateSkipAvailabilityCalls.removeAll()

    try c.remove(0)

    // Current settled at index 1 of 2.
    #expect(eh.updateSkipAvailabilityCalls.count == 1)
    #expect(eh.updateSkipAvailabilityCalls.last?.canNext == false)
    #expect(eh.updateSkipAvailabilityCalls.last?.canPrevious == true)
  }
}

// MARK: - Publishing

@Suite("Player - publishing")
struct PublishingTests {
  /// The order JS depends on: the intent, the playing state, the playback. A natural end clears
  /// the intent on the way in; each change still goes out once.
  @Test @MainActor
  func endingPublishesTheIntentThenThePlayingStateThenThePlayback() {
    let (c, _, cb, _) = makeCoordinator()
    c.setPlayWhenReady(true)
    c.transition(.avPlayerPlaying)
    cb.publishOrder.removeAll()

    c.transition(.trackEndedNaturally)

    #expect(cb.publishOrder == ["playWhenReady", "playingState", "playback"])
  }

  @Test @MainActor
  func aTransitionPublishesThePlayingStateBeforeThePlayback() {
    let (c, _, cb, _) = makeCoordinator()
    c.setPlayWhenReady(true)
    cb.publishOrder.removeAll()

    c.transition(.avPlayerPlaying)

    #expect(cb.publishOrder == ["playingState", "playback"])
  }

  @Test @MainActor
  func aRepeatedTerminalErrorIsReportedAgain() {
    let (c, _, cb, _) = makeCoordinator()
    c.transition(.errorOccurred(.playbackFailed))
    c.transition(.errorOccurred(.playbackFailed))

    #expect(cb.errorEvents.count == 2)
  }
}

// MARK: - Skip to the failed active track

@Suite("Player - skip to the failed active track")
struct SkipToFailedTrackTests {
  /// A player whose only track failed at 42 s.
  @MainActor
  private func failedPlayer() throws -> (Player, MockPlayerEngine) {
    let (c, eh, _, _) = makeCoordinator()
    try loadTrack(c)
    eh.emit(.itemPrepared(likelyToKeepUp: false))
    c.transition(.errorOccurred(.playbackFailed))
    eh.resumePosition = 42
    return (c, eh)
  }

  @Test @MainActor
  func reloadsWithoutAPlayIntent_fromTheStart() throws {
    let (c, eh) = try failedPlayer()
    c.seek(to: 30)
    let resolvesBefore = eh.resolveAndLoadCalls.count

    try c.skipTo(0)

    #expect(eh.resolveAndLoadCalls.count == resolvesBefore + 1)
    #expect(c.state == .loading)
    #expect(!c.playWhenReady)
    #expect((c.deferredSeek.target ?? 0) == 0)
  }

  @Test @MainActor
  func withAPlayIntent_loadsOnce_fromTheStart() throws {
    let (c, eh) = try failedPlayer()
    let resolvesBefore = eh.resolveAndLoadCalls.count

    try c.skipTo(0, playWhenReady: true)

    #expect(eh.resolveAndLoadCalls.count == resolvesBefore + 1)
    #expect(c.playWhenReady)
    #expect((c.deferredSeek.target ?? 0) == 0)
  }

  @Test @MainActor
  func startsFromTheRequestedPosition() throws {
    let (c, _) = try failedPlayer()

    // What the bridge's `skip(index, initialPosition)` does.
    try c.skipTo(0)
    c.seek(to: 7)

    #expect(c.state == .loading)
    #expect(c.deferredSeek.target == 7)
  }
}

// MARK: - Load

@Suite("Player - Load")
struct LoadTests {
  @MainActor
  private func track(_ id: String) -> Track {
    Track(id: id, src: "https://example.com/\(id).mp3", title: id)
  }

  @Test @MainActor
  func aNewTrackStartsAnUnprovenLoad() throws {
    let (c, eh, _, _) = makeCoordinator()
    try c.setQueue([track("a"), track("b")])
    let first = c.load
    c.transition(.avPlayerPlaying)
    #expect(c.retry.hasPlayed)

    c.next()

    #expect(c.load != nil && c.load?.id != first?.id)
    #expect(!c.retry.hasPlayed)
  }

  @Test
  func theNowPlayingPrimeIsClaimedOnce() {
    var load = Player.Load(id: 1)
    let first = load.claimNowPlayingPrime()
    let second = load.claimNowPlayingPrime()
    #expect(first)
    #expect(!second)
  }
}

// MARK: - Queue publication

@Suite("Player - queue publication")
struct QueuePublicationTests {
  @MainActor
  private func threeTracks() -> [Track] {
    ["a", "b", "c"].map { Track(id: $0, src: "https://example.com/\($0).mp3", title: $0) }
  }

  @Test @MainActor
  func setQueue_publishesTheQueueBeforeTheActiveTrack() throws {
    let (c, _, cb, _) = makeCoordinator()
    try c.setQueue(threeTracks())
    #expect(cb.queueChanges.map { $0.map(\.id) } == [["a", "b", "c"]])
    #expect(cb.queueAndTrackOrder == ["queue", "activeTrack"])
  }

  @Test @MainActor
  func move_publishesTheSettledQueueOnce() throws {
    let (c, _, cb, _) = makeCoordinator()
    try c.setQueue(threeTracks())
    cb.queueChanges.removeAll()
    try c.move(fromIndex: 0, toIndex: 2)
    #expect(cb.queueChanges.map { $0.map(\.id) } == [["b", "c", "a"]])
  }

  @Test @MainActor
  func replaceEach_publishesTheQueueOnceAndKeepsTheActiveTrack() throws {
    let (c, eh, cb, _) = makeCoordinator()
    try c.setQueue(threeTracks())
    cb.queueChanges.removeAll()
    cb.activeTrackChanges.removeAll()
    let loads = eh.resolveAndLoadCalls.count

    c.replaceEach { $0.id == "b" ? nil : $0.copying(favorited: true) }

    #expect(cb.queueChanges.map { $0.map(\.favorited) } == [[true, nil, true]])
    #expect(c.currentTrack?.favorited == true)
    #expect(cb.activeTrackChanges.isEmpty)
    #expect(eh.resolveAndLoadCalls.count == loads)
  }

  @Test @MainActor
  func replaceEach_publishesNothingWhenNoTrackIsReplaced() throws {
    let (c, _, cb, _) = makeCoordinator()
    try c.setQueue(threeTracks())
    cb.queueChanges.removeAll()
    c.replaceEach { _ in nil }
    #expect(cb.queueChanges.isEmpty)
  }

  @Test @MainActor
  func clear_publishesAnEmptyQueue() throws {
    let (c, _, cb, _) = makeCoordinator()
    try c.setQueue(threeTracks())
    cb.queueChanges.removeAll()
    c.clear()
    #expect(cb.queueChanges.map(\.count) == [0])
  }

  @Test @MainActor
  func navigation_publishesNoQueue() throws {
    let (c, _, cb, _) = makeCoordinator()
    try c.setQueue(threeTracks())
    cb.queueChanges.removeAll()
    c.next()
    c.previous()
    try c.skipTo(2)
    #expect(cb.queueChanges.isEmpty)
  }
}

// MARK: - Stop cancels pending retry

@Suite("Player - stop cancels pending retry")
struct StopCancelsRetryTests {
  @Test @MainActor
  func stop_cancelsPendingRetry_andStaysSilent() async {
    let errorHandler = makeRetryLoop(delay: 0.05)
    let engine = MockPlayerEngine()
    let player = makePlayer(engine: engine, retry: errorHandler)
    errorHandler.playIntentChanged(true)
    let callbacks = MockPlayerCallbacks()
    player.callbacks = callbacks

    errorHandler.handleError(URLError(.timedOut), context: .playback)
    let task = errorHandler.pendingTask
    #expect(task != nil)

    player.stop()
    #expect(errorHandler.pendingTask == nil)

    await task?.value
    #expect(player.state == .stopped)
    #expect(callbacks.errorEvents.isEmpty)
  }

  /// Guards where stop() cancels the retry, not the order of its render: lowering the intent with
  /// a retry pending would park it for a reload on play, and a stop is no pause.
  @Test @MainActor
  func stop_duringARetry_goesStraightToStopped() throws {
    let (c, eh, cb, _) = makeCoordinator()
    try startPlaying(c, eh)
    eh.emit(.failed(URLError(.timedOut), httpStatusCode: nil))
    #expect(c.retry.pendingTask != nil)
    cb.playbackChanges.removeAll()

    c.stop()

    #expect(cb.playbackChanges.map(\.state) == [.stopped])
    #expect(c.load?.reloadOnPlay == false)
  }
}

// MARK: - Audio session release (#60)

@Suite("Player - audio session release")
struct SessionReleaseTests {
  @Test @MainActor
  func pause_keepsTheSession() throws {
    let (c, eh, _, _) = makeCoordinator()
    try startPlaying(c, eh)
    eh.scheduleReleaseCount = 0
    c.pause()
    #expect(eh.scheduleReleaseCount == 0)
    #expect(c.canReleaseAudioSession == false)
  }

  @Test @MainActor
  func stop_requestsRelease() throws {
    let (c, eh, _, _) = makeCoordinator()
    try startPlaying(c, eh)
    eh.scheduleReleaseCount = 0
    c.stop()
    #expect(eh.scheduleReleaseCount == 1)
    #expect(c.canReleaseAudioSession == true)
  }

  @Test @MainActor
  func stopAfterPause_requestsRelease() throws {
    let (c, eh, _, _) = makeCoordinator()
    try startPlaying(c, eh)
    c.pause()
    eh.scheduleReleaseCount = 0
    c.stop()
    #expect(eh.scheduleReleaseCount == 1)
  }

  @Test @MainActor
  func play_doesNotRequestRelease() throws {
    let (c, eh, _, _) = makeCoordinator()
    try startPlaying(c, eh)
    #expect(eh.scheduleReleaseCount == 0)
  }

  @Test @MainActor
  func interruptionBegan_doesNotRequestRelease() throws {
    // A call pauses but is meant to resume, so the session is held.
    let (c, eh, _, _) = makeCoordinator()
    try startPlaying(c, eh)
    eh.scheduleReleaseCount = 0
    c.handleInterruptionBegan()
    #expect(eh.scheduleReleaseCount == 0)
  }

  @Test @MainActor
  func interruptionEnded_withResume_doesNotRequestRelease() throws {
    let (c, eh, _, _) = makeCoordinator()
    try startPlaying(c, eh)
    c.handleInterruptionBegan()
    eh.scheduleReleaseCount = 0
    c.handleInterruptionEnded(shouldResume: true)
    #expect(eh.scheduleReleaseCount == 0)
  }

  @Test @MainActor
  func interruptionEnded_withoutResume_doesNotRequestRelease() throws {
    let (c, eh, _, _) = makeCoordinator()
    try startPlaying(c, eh)
    c.handleInterruptionBegan()
    eh.scheduleReleaseCount = 0
    c.handleInterruptionEnded(shouldResume: false)
    #expect(eh.scheduleReleaseCount == 0)
  }

  @Test @MainActor
  func pauseDuringRetry_keepsTheSession() async throws {
    let (c, eh, _) = try makePlayingWithRetries()
    c.retry.handleError(URLError(.cannotConnectToHost), context: .playback)
    let retrying = c.retry.pendingTask
    eh.scheduleReleaseCount = 0

    c.pause()
    await retrying?.value

    #expect(eh.scheduleReleaseCount == 0)
  }

  @Test @MainActor
  func terminalError_requestsRelease_withTheIntentHeld() throws {
    let (c, eh, _, _) = makeCoordinator()
    try startPlaying(c, eh)
    eh.scheduleReleaseCount = 0

    c.transition(.errorOccurred(.playbackFailed))

    #expect(c.playWhenReady == true)
    #expect(eh.scheduleReleaseCount == 1)
    #expect(c.canReleaseAudioSession == true)
  }

  /// A play from `.error` activates the session, which cancels the pending release, and leaves
  /// `canReleaseAudioSession` false for the controller's check when the release fires.
  @Test @MainActor
  func tearDown_detachesFromTheSession_beforeTheClearReleasesIt() throws {
    let (c, eh, _, _) = makeCoordinator()
    try startPlaying(c, eh)
    var seams: [String] = []
    eh.onSeamCall = { seams.append($0) }

    c.tearDown()

    #expect(eh.detached.map { $0.map(ObjectIdentifier.init) } == [ObjectIdentifier(c)])
    #expect(seams.first == "detach")
    #expect(seams.contains("scheduleRelease"))
    #expect(c.currentTrack == nil)
  }

  @Test @MainActor
  func anActiveSession_reactivatesTheNowPlayingSession() throws {
    let (c, eh, _, _) = makeCoordinator()
    try startPlaying(c, eh)
    #expect(eh.reactivateNowPlayingSessionCount == 0)

    let then = try #require(eh.activateThens.last)
    then()

    #expect(eh.reactivateNowPlayingSessionCount == 1)
  }

  @Test @MainActor
  func playFromError_activatesTheSession_andBlocksTheRelease() throws {
    let (c, eh, _, _) = makeCoordinator()
    try startPlaying(c, eh)
    c.transition(.errorOccurred(.playbackFailed))
    eh.activateCount = 0
    eh.activateRequesters = []

    c.play()

    #expect(c.state == .loading)
    #expect(c.canReleaseAudioSession == false)
    #expect(eh.activateCount == 1)
    #expect(eh.activateRequesters.map(ObjectIdentifier.init) == [ObjectIdentifier(c)])
  }

  @Test @MainActor
  func canReleaseAudioSession_waitsForAnInterruptionThatMayResume() throws {
    let (c, eh, _, _) = makeCoordinator()
    try startPlaying(c, eh)
    #expect(c.canReleaseAudioSession == false)

    c.handleInterruptionBegan()
    #expect(c.playWhenReady == false)
    #expect(c.canReleaseAudioSession == false)

    c.handleInterruptionEnded(shouldResume: false)
    #expect(c.canReleaseAudioSession == false)

    c.stop()
    #expect(c.canReleaseAudioSession == true)
  }

  @Test @MainActor
  func failureWhilePaused_requestsRelease() throws {
    let (c, eh, _, _) = makeCoordinator()
    try startPlaying(c, eh)
    c.pause()
    eh.scheduleReleaseCount = 0

    c.transition(.errorOccurred(.playbackFailed))

    #expect(eh.scheduleReleaseCount == 1)
  }

  /// `reset()`, an empty `setQueue` and removing the last track all clear the queue.
  @Test @MainActor
  func clear_requestsRelease_withTheIntentHeld() throws {
    let (c, eh, _, _) = makeCoordinator()
    try startPlaying(c, eh)
    eh.scheduleReleaseCount = 0

    c.clear()

    #expect(c.playWhenReady == true)
    #expect(eh.scheduleReleaseCount == 1)
    #expect(c.canReleaseAudioSession == true)
  }

  /// A play with nothing queued has nothing to play: the release a reset scheduled stands.
  @Test @MainActor
  func playAfterClear_keepsTheRelease() throws {
    let (c, eh, _, _) = makeCoordinator()
    try startPlaying(c, eh)
    c.pause()
    c.clear()
    eh.cancelReleaseCount = 0

    c.play()

    #expect(eh.cancelReleaseCount == 0)
  }

  /// Nobody asked for the session back: the other app's audio the release returns keeps playing.
  @Test @MainActor
  func loadAfterStop_withoutAPlay_keepsTheRelease() throws {
    let (c, eh, _, _) = makeCoordinator()
    try startPlaying(c, eh)
    c.stop()
    eh.cancelReleaseCount = 0

    try loadTrack(c, id: "t2")

    #expect(eh.cancelReleaseCount == 0)
    #expect(c.canReleaseAudioSession == true)

    eh.cancelReleaseRequesters = []
    c.play()

    #expect(eh.cancelReleaseCount == 1)
    #expect(eh.cancelReleaseRequesters.map(ObjectIdentifier.init) == [ObjectIdentifier(c)])
  }

  @Test @MainActor
  func trackQueuedUnderAHeldIntent_takesTheSessionBack() throws {
    let (c, eh, _, _) = makeCoordinator()
    try startPlaying(c, eh)
    c.pause()
    c.clear()
    c.play()
    #expect(c.canReleaseAudioSession == true)
    eh.cancelReleaseCount = 0

    try loadTrack(c, id: "t2")

    #expect(eh.cancelReleaseCount == 1)
    #expect(c.canReleaseAudioSession == false)
  }

  /// `.none` with a track loaded: a pause observed before the asset arrived.
  @Test @MainActor
  func clear_fromNoneWithATrack_requestsRelease() throws {
    let (c, eh, _, _) = makeCoordinator()
    try loadTrack(c)
    c.setPlayWhenReady(true)
    c.transition(.avPlayerPaused(hasAsset: false))
    eh.scheduleReleaseCount = 0

    c.clear()

    #expect(eh.scheduleReleaseCount == 1)
  }

  @Test @MainActor
  func interruptionEndingWithoutResume_releasesATerminalSession() throws {
    let (c, eh, _, _) = makeCoordinator()
    try startPlaying(c, eh)
    c.handleInterruptionBegan()
    c.transition(.errorOccurred(.playbackFailed))
    eh.scheduleReleaseCount = 0

    c.handleInterruptionEnded(shouldResume: false)

    #expect(eh.scheduleReleaseCount == 1)
  }

  @Test @MainActor
  func unplugDuringAnInterruption_releasesATerminalSession() throws {
    let (c, eh, _, _) = makeCoordinator()
    try startPlaying(c, eh)
    c.handleInterruptionBegan()
    c.transition(.errorOccurred(.playbackFailed))
    eh.scheduleReleaseCount = 0

    c.handleRouteDisconnected()

    #expect(eh.scheduleReleaseCount == 1)
  }

  /// The AVPlayer's own pause, swallowed while the intent held, does not come again.
  @Test @MainActor
  func activationFailed_pausesThePlayer() throws {
    let (c, eh, _, _) = makeCoordinator()
    try startPlaying(c, eh)
    eh.emit(.timeControlStatus(.paused, waitingForNoItem: false))

    c.handleAudioSessionActivationFailed()

    #expect(c.playWhenReady == false)
    #expect(c.state == .paused)
  }

  @Test @MainActor
  func activationFailedDuringAnInterruption_releasesATerminalSession() throws {
    let (c, eh, _, _) = makeCoordinator()
    try startPlaying(c, eh)
    c.handleInterruptionBegan()
    c.transition(.errorOccurred(.playbackFailed))
    eh.scheduleReleaseCount = 0

    c.handleAudioSessionActivationFailed()

    #expect(eh.scheduleReleaseCount == 1)
  }

  @Test @MainActor
  func activationFailed_dropsTheInterruptionResume() throws {
    let (c, eh, _, _) = makeCoordinator()
    try startPlaying(c, eh)
    c.handleInterruptionBegan()

    c.handleAudioSessionActivationFailed()

    #expect(c.willResumeAfterInterruption == false)
  }
}

// MARK: - Remote stop

@Suite("Player - remote stop")
struct RemoteStopTests {
  @Test @MainActor
  func remoteStop_onALiveTrack_pausesAndKeepsTheSession() throws {
    let (c, eh, _, _) = makeCoordinator()
    try c.setQueue([Track(id: "t1", src: "https://example.com/live.mp3", title: "Live", live: true)])
    eh.hasLoadedAsset = true
    eh.hasItem = true
    c.setPlayWhenReady(true)
    c.transition(.avPlayerPlaying)
    eh.scheduleReleaseCount = 0

    c.stopFromRemote()

    #expect(c.playWhenReady == false)
    #expect(c.state != .stopped)
    #expect(eh.scheduleReleaseCount == 0)
  }

  @Test @MainActor
  func remoteStop_onATrackThatIsNotLive_stopsAndRequestsRelease() throws {
    let (c, eh, _, _) = makeCoordinator()
    try startPlaying(c, eh)
    eh.scheduleReleaseCount = 0

    c.stopFromRemote()

    #expect(c.state == .stopped)
    #expect(eh.scheduleReleaseCount == 1)
  }
}

// MARK: - Media-stack effects of a publish

/// The audio-session and now-playing effects the Player drives through its engine, in order
/// with the callbacks JS hears.
@Suite("Player - media-stack effects")
struct MediaStackEffectTests {
  @MainActor
  private func makeTraced() -> (Player, MockPlayerEngine, MockPlayerCallbacks) {
    let (c, eh, cb, _) = makeCoordinator()
    eh.onSeamCall = { [weak cb] in cb?.publishOrder.append($0) }
    return (c, eh, cb)
  }

  @Test @MainActor
  func playIntent_cancelsTheReleaseBeforeJSHearsIt_thenActivatesOnOutput() throws {
    let (c, _, cb) = makeTraced()
    try loadTrack(c)
    cb.publishOrder.removeAll()

    c.setPlayWhenReady(true)

    #expect(cb.publishOrder == [
      "cancelRelease", "playWhenReady",
      "playingState", "activate", "renderNowPlaying",
    ])
  }

  /// A retry from `.error` keeps the play intent: leaving the terminal state is what cancels.
  @Test @MainActor
  func retryFromError_cancelsTheReleaseBeforeJSHearsIt() throws {
    let (c, eh, cb) = makeTraced()
    try startPlaying(c, eh)
    c.transition(.errorOccurred(.playbackFailed))
    cb.publishOrder.removeAll()

    c.retryNow()

    #expect(cb.publishOrder.first == "cancelRelease")
    #expect(cb.publishOrder.count(where: { $0 == "cancelRelease" }) == 1)
  }

  @Test @MainActor
  func pause_rendersWithoutActivatingOrReleasing() throws {
    let (c, eh, cb) = makeTraced()
    try startPlaying(c, eh)
    cb.publishOrder.removeAll()

    c.pause()

    #expect(cb.publishOrder == ["playWhenReady", "playingState", "renderNowPlaying"])
  }

  @Test @MainActor
  func playbackChange_rendersAfterJSHearsIt() throws {
    let (c, _, cb) = makeTraced()
    try loadTrack(c)
    cb.publishOrder.removeAll()

    c.transition(.errorOccurred(.playbackFailed))

    #expect(cb.publishOrder == ["playback", "renderNowPlaying"])
  }

  /// @canon spec-the-formatter-reruns-when-play-when-ready-changes
  @Test @MainActor
  func playDuringPausedLoad_rendersNowPlayingWithPlayWhenReadyTrue() throws {
    let (c, eh, _, _) = makeCoordinator()
    try loadTrack(c)
    #expect(c.state == .loading)
    #expect(!c.playWhenReady)
    var renders: [(PlaybackState, Bool)] = []
    eh.onSeamCall = { [unowned c] in
      if $0 == "renderNowPlaying" { renders.append((c.state, c.playWhenReady)) }
    }

    c.setPlayWhenReady(true)

    #expect(c.state == .loading)
    #expect(renders.contains { $0.0 == .loading && $0.1 })
  }

  /// @canon spec-the-formatter-reruns-when-play-when-ready-changes
  @Test @MainActor
  func pauseInError_rendersNowPlayingWithPlayWhenReadyFalse() throws {
    let (c, eh, _, _) = makeCoordinator()
    try startPlaying(c, eh)
    c.transition(.errorOccurred(.playbackFailed))
    #expect(c.state == .error)
    #expect(c.playWhenReady)
    var renders: [(PlaybackState, Bool)] = []
    eh.onSeamCall = { [unowned c] in
      if $0 == "renderNowPlaying" { renders.append((c.state, c.playWhenReady)) }
    }

    c.pause()

    #expect(c.state == .error)
    #expect(!c.playWhenReady)
    #expect(renders.contains { $0.0 == .error && !$0.1 })
  }

  @Test @MainActor
  func activeTrackChange_clearsTheTrackStateBeforeJSHearsIt_thenRendersTheLines() throws {
    let (c, eh, cb, _) = makeCoordinator()
    eh.onSeamCall = { [weak cb] call in
      if call == "nowPlayingTrackChanged" || call == "renderNowPlaying" {
        cb?.queueAndTrackOrder.append(call)
      }
    }

    try c.setQueue([Track(id: "t1", src: "https://example.com/a.mp3", title: "A")])

    let order = cb.queueAndTrackOrder
    let cleared = try #require(order.firstIndex(of: "nowPlayingTrackChanged"))
    let heard = try #require(order.firstIndex(of: "activeTrack"))
    #expect(cleared < heard)
    #expect(try #require(order.lastIndex(of: "renderNowPlaying")) > heard)
    #expect(eh.nowPlayingTrackChangedCount == 1)
  }

  @Test @MainActor
  func timedMetadata_reachesJSThenTheNowPlayingLines() {
    let (c, eh, cb) = makeTraced()
    let metadata = TimedMetadata(title: "Song", artist: "Artist")

    eh.emit(.timedMetadata(metadata))
    withExtendedLifetime(c) {}

    #expect(cb.publishOrder == ["timedMetadata", "applyTimedMetadata"])
    #expect(cb.timedMetadata == [metadata])
    #expect(eh.appliedTimedMetadata == [metadata])
  }

  @Test @MainActor
  func stop_clearsTheStreamTitleBeforeRendering() throws {
    let (c, eh, cb) = makeTraced()
    try startPlaying(c, eh)
    cb.publishOrder.removeAll()

    c.stop()

    let cleared = try #require(cb.publishOrder.firstIndex(of: "clearTimedMetadata"))
    #expect(try cleared < #require(cb.publishOrder.firstIndex(of: "renderNowPlaying")))
  }

  @Test @MainActor
  func stop_rendersTheStoppedStateWithThePlayIntentDown() throws {
    let (c, eh, _, _) = makeCoordinator()
    try startPlaying(c, eh)
    var renders: [(PlaybackState, Bool)] = []
    eh.onSeamCall = { [unowned c] in
      if $0 == "renderNowPlaying" { renders.append((c.state, c.playWhenReady)) }
    }

    c.stop()

    let stopped = renders.filter { $0.0 == .stopped }
    #expect(!stopped.isEmpty)
    #expect(stopped.allSatisfy { !$0.1 })
  }

  @Test @MainActor
  func pause_keepsTheStreamTitle() throws {
    let (c, eh, cb) = makeTraced()
    try startPlaying(c, eh)
    cb.publishOrder.removeAll()

    c.pause()

    #expect(!cb.publishOrder.contains("clearTimedMetadata"))
  }

  @Test @MainActor
  func trackEnd_keepsTheStreamTitle() throws {
    let (c, eh, cb) = makeTraced()
    try startPlaying(c, eh)
    cb.publishOrder.removeAll()

    eh.emit(.playedToEnd)

    #expect(c.state == .ended)
    #expect(!cb.publishOrder.contains("clearTimedMetadata"))
  }

  /// The stream resends its current title after the reload; nothing may drop it as unchanged.
  @Test @MainActor
  func stopThenPlay_appliesTheSameTitleAgain() throws {
    let (c, eh, cb) = makeTraced()
    let metadata = TimedMetadata(title: "Song", artist: "Artist")
    try startPlaying(c, eh)
    eh.emit(.timedMetadata(metadata))

    c.stop()
    c.play()
    eh.emit(.timedMetadata(metadata))

    #expect(eh.appliedTimedMetadata == [metadata, metadata])
    #expect(cb.timedMetadata == [metadata, metadata])
  }
}

@Suite("Player - now-playing preview")
struct NowPlayingPreviewTests {
  @Test @MainActor
  func preview_showsTheTappedTrackWithoutLoadingIt() {
    let (c, eh, _, _) = makeCoordinator()
    let tapped = Track(id: "tapped", src: "https://example.com/tapped.mp3", title: "Tapped")

    c.previewNowPlaying(tapped)

    #expect(eh.loadNowPlayingMetadataCalls.map(\.id) == ["tapped"])
    #expect(eh.resolveAndLoadCalls.isEmpty)
    #expect(c.currentTrack == nil)
  }

  @Test @MainActor
  func endingPreview_restoresTheCurrentTrackAndRendersItsLines() throws {
    let (c, eh, _, _) = makeCoordinator()
    try loadTrack(c, id: "current")
    c.previewNowPlaying(Track(id: "tapped", src: "https://example.com/tapped.mp3", title: "Tapped"))
    let rendersBefore = eh.nowPlayingRenderCount

    c.endNowPlayingPreview()

    #expect(eh.loadNowPlayingMetadataCalls.last?.id == "current")
    #expect(eh.nowPlayingRenderCount == rendersBefore + 1)
    #expect(eh.clearNowPlayingCallCount == 0)
  }

  @Test @MainActor
  func endingPreview_withNothingCurrent_clearsTheSurface() {
    let (c, eh, _, _) = makeCoordinator()
    c.previewNowPlaying(Track(id: "tapped", src: "https://example.com/tapped.mp3", title: "Tapped"))

    c.endNowPlayingPreview()

    #expect(eh.clearNowPlayingCallCount == 1)
    #expect(eh.loadNowPlayingMetadataCalls.map(\.id) == ["tapped"])
    #expect(eh.nowPlayingRenderCount == 0)
  }
}

@Suite("Player - remote mode updates")
struct RemoteModeUpdateTests {
  /// @canon spec-shuffle-and-repeat-changes-do-not-rebuild-the-now-playing-row
  @Test @MainActor
  func shuffleAndRepeatChangesPushToRemoteCommandCenter() {
    let (c, eh, _, _) = makeCoordinator()

    c.shuffleEnabled = true
    c.shuffleEnabled = false
    c.repeatMode = .track
    c.repeatMode = .queue
    c.repeatMode = .off

    #expect(eh.updateRemoteShuffleModeCalls == [true, false])
    #expect(eh.updateRemoteRepeatModeCalls == [.track, .queue, .off])
  }
}
