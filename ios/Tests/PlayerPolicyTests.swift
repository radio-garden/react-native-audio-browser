@testable import AudioBrowserTestable
import Foundation
import Testing

@MainActor
private func makeLoading(
  src: String? = "https://example.com/a.mp3",
  live: Bool = false,
  scheduler: any SleepTimerScheduling = ManualSleepTimerScheduler(),
) throws -> (Player, MockPlayerEngine, MockPlayerCallbacks) {
  let engine = MockPlayerEngine()
  let player = makePlayer(engine: engine, sleepTimerScheduler: scheduler)
  let callbacks = MockPlayerCallbacks()
  player.callbacks = callbacks
  try player.setQueue([Track(id: "t1", src: src, title: "T", live: live)])
  return (player, engine, callbacks)
}

@MainActor
private func makePlaying(
  live: Bool = false,
  scheduler: any SleepTimerScheduling = ManualSleepTimerScheduler(),
) throws -> (Player, MockPlayerEngine, MockPlayerCallbacks) {
  let (player, engine, callbacks) = try makeLoading(live: live, scheduler: scheduler)
  player.setPlayWhenReady(true)
  engine.isPlaybackLikelyToKeepUp = true
  engine.emit(.itemPrepared(likelyToKeepUp: true))
  player.transition(.avPlayerPlaying)
  return (player, engine, callbacks)
}

/// Playing with retries that follow the play intent, then stalled at 0 ms on a virtual clock: the
/// buffer ran dry and AVPlayer waits (.buffering).
@MainActor
private func makeStalling(givesUp: Bool = false) throws -> (Player, MockPlayerEngine, MockPlayerCallbacks, VirtualClock) {
  let (retry, clock) = makeVirtualRetryLoop(givesUp: givesUp)
  let engine = MockPlayerEngine()
  let player = makePlayer(engine: engine, retry: retry)
  let callbacks = MockPlayerCallbacks()
  player.callbacks = callbacks
  try player.setQueue([Track(id: "t1", src: "https://example.com/a.mp3", title: "T")], playWhenReady: true)
  engine.emit(.itemPrepared(likelyToKeepUp: true))
  player.transition(.avPlayerPlaying)
  engine.emit(.stalled)
  player.transition(.avPlayerWaiting)
  return (player, engine, callbacks, clock)
}

/// A live stream that loaded and waits to play, its retry loop on a virtual clock.
@MainActor
private func makeVirtual(online: Bool = true) throws -> (Player, MockPlayerEngine, MockPlayerCallbacks, VirtualClock) {
  let (retry, clock) = makeVirtualRetryLoop(online: online)
  let engine = MockPlayerEngine()
  let player = makePlayer(engine: engine, retry: retry)
  let callbacks = MockPlayerCallbacks()
  player.callbacks = callbacks
  try player.setQueue([Track(id: "t1", src: "https://example.com/a.mp3", title: "T", live: true)], playWhenReady: true)
  engine.emit(.itemPrepared(likelyToKeepUp: true))
  return (player, engine, callbacks, clock)
}

/// A live stream connecting, its retry loop on a virtual clock; the engine reports `previousBuffered`
/// from the item the connect replaces until the test prepares one.
@MainActor
private func makeConnecting(
  playWhenReady: Bool = true,
  previousBuffered: Double = 0,
  live: Bool = true,
) throws -> (Player, MockPlayerEngine, VirtualClock) {
  let (retry, clock) = makeVirtualRetryLoop()
  let engine = MockPlayerEngine()
  engine.bufferedPosition = previousBuffered
  let player = makePlayer(engine: engine, retry: retry)
  try player.setQueue([Track(id: "t1", src: "https://example.com/a.mp3", title: "T", live: live)], playWhenReady: playWhenReady)
  return (player, engine, clock)
}

@Suite("Player - seeking")
@MainActor
struct PlayerSeekingTests {
  @Test func aSeekWhileLoadingWaitsForTheItem_andHoldsReadyUntilItLands() throws {
    let (player, engine, _) = try makeLoading()
    engine.seekResult = nil
    player.seek(to: 30)
    #expect(engine.seekCalls.isEmpty)

    engine.emit(.itemPrepared(likelyToKeepUp: true))
    #expect(engine.seekCalls == [30])
    #expect(player.state == .loading)
  }

  @Test func theLoadBecomesReadyWhenTheDeferredSeekLands() throws {
    let (player, engine, _) = try makeLoading()
    player.seek(to: 30)
    engine.emit(.itemPrepared(likelyToKeepUp: false))
    #expect(engine.seekCalls == [30])
    #expect(player.state == .ready)
  }

  @Test func seekByWhileLoadingOffsetsTheDeferredTarget() throws {
    let (player, _, _) = try makeLoading()
    player.seek(to: 30)
    player.seek(by: 15)
    #expect(player.deferredSeek.target == 45)
  }

  @Test func aCompletionFromBeforeATrackChangeIsDropped() throws {
    let (player, engine, _) = try makePlaying()
    engine.seekResult = nil
    var landed: [Bool] = []
    player.seek(to: 10) { landed.append($0) }

    try player.setQueue([Track(id: "t2", src: "https://example.com/b.mp3", title: "B")], startPositionMs: 25000)
    engine.completeSeeks(true)

    // The old item's seek reports false; the new track's start stays pending.
    #expect(landed == [false])
    #expect(player.deferredSeek.target == 25)
    #expect(player.state == .loading)
  }

  @Test func aCompletionFromBeforeAReloadIsDropped() throws {
    let engine = MockPlayerEngine()
    let player = makePlayer(engine: engine)
    try player.setQueue([Track(id: "t1", src: "https://example.com/a.mp3", title: "T")], startPositionMs: 25000)
    engine.seekResult = nil
    engine.emit(.itemPrepared(likelyToKeepUp: true))

    player.reloadResolving(startFromCurrentTime: true)
    engine.completeSeeks(true)
    engine.completeSeeks(true)

    #expect(player.state == .loading)
    #expect(player.deferredSeek.target == 25)
    #expect(engine.seekCalls == [25])
    engine.emit(.itemPrepared(likelyToKeepUp: true))
    #expect(engine.seekCalls == [25, 25])
  }

  @Test func aStartSeekCutShortWaitsForTheNextItem() throws {
    let engine = MockPlayerEngine()
    let player = makePlayer(engine: engine)
    try player.setQueue([Track(id: "t1", src: "https://example.com/a.mp3", title: "T")], startPositionMs: 25000)
    engine.seekResult = nil
    engine.emit(.itemPrepared(likelyToKeepUp: true))

    engine.completeSeeks(false)

    #expect(player.state == .loading)
    #expect(player.deferredSeek.target == 25)
    #expect(engine.seekCalls == [25])
  }

  /// A media-load retry passes no position, so the start in flight is what it resumes from.
  @Test func aReloadThatDoesNotResumeKeepsTheStartInFlight() throws {
    let engine = MockPlayerEngine()
    let player = makePlayer(engine: engine)
    try player.setQueue([Track(id: "t1", src: "https://example.com/a.mp3", title: "T")], startPositionMs: 25000)
    engine.seekResult = nil
    engine.emit(.itemPrepared(likelyToKeepUp: true))

    player.reloadResolving(startFromCurrentTime: false)
    engine.completeSeeks(true)

    #expect(player.state == .loading)
    engine.emit(.itemPrepared(likelyToKeepUp: true))
    #expect(engine.seekCalls == [25, 25])
  }

  @Test func aMediaServicesResetDuringTheLoadKeepsTheStart() throws {
    let engine = MockPlayerEngine()
    let player = makePlayer(engine: engine)
    try player.setQueue([Track(id: "t1", src: "https://example.com/a.mp3", title: "T")], startPositionMs: 25000)

    player.mediaServicesWereReset()
    engine.emit(.itemPrepared(likelyToKeepUp: true))

    #expect(engine.seekCalls == [25])
  }

  @Test func aPlayRightAfterAStopDuringTheStartSeekStartsOver() throws {
    let engine = MockPlayerEngine()
    let player = makePlayer(engine: engine)
    try player.setQueue([Track(id: "t1", src: "https://example.com/a.mp3", title: "T")], startPositionMs: 25000)
    engine.seekResult = nil
    engine.emit(.itemPrepared(likelyToKeepUp: true))

    player.stop()
    player.play()
    engine.emit(.itemPrepared(likelyToKeepUp: true))

    #expect(engine.seekCalls == [25, 0])
    #expect(player.deferredSeek.target == nil)
  }

  @Test func theLiveEdgeDuringALoadWaitsForTheStartSeek() throws {
    let engine = MockPlayerEngine()
    let player = makePlayer(engine: engine)
    try player.setQueue([Track(id: "t1", src: "https://example.com/a.m3u8", title: "T", live: true)], startPositionMs: 25000)
    player.play()
    engine.seekResult = nil
    engine.hasItem = true
    engine.hasLoadedAsset = true
    engine.liveEdge = 120
    engine.emit(.itemPrepared(likelyToKeepUp: true))

    player.seekToLiveEdge()
    #expect(engine.seekCalls == [25])
    engine.completeSeeks(true)
    engine.completeSeeks(true)

    #expect(engine.seekCalls == [25, 120])
    #expect(player.state != .loading)
  }

  @Test func theLiveEdgeIsTheSeekableWindowsEnd_orAReconnectWithoutOne() throws {
    let (player, engine, _) = try makePlaying(live: true)
    engine.liveEdge = 120
    player.seekToLiveEdge()
    #expect(engine.seekCalls == [120])

    engine.liveEdge = nil
    player.seekToLiveEdge()
    #expect(engine.resolveAndLoadCalls.count == 2)
    #expect(engine.shortStartBufferRequests == [false, false])
    #expect(player.state == .loading)
  }

  @Test func theLiveEdgeInAnErrorIsAReconnect() throws {
    let (player, engine, _) = try makePlaying(live: true)
    engine.liveEdge = 120
    engine.emit(.failed(nil, httpStatusCode: 404))
    player.seekToLiveEdge()
    engine.emit(.itemPrepared(likelyToKeepUp: true))
    #expect(engine.seekCalls.isEmpty)
    #expect(engine.resolveAndLoadCalls.count == 2)
  }

  @Test func aSkipToThePlayingLiveItemAtItsEdgeLeavesItWhereItIs() throws {
    let (player, engine, _) = try makePlaying(live: true)
    engine.liveEdge = 120
    engine.currentTime = 118
    let loadsBefore = engine.resolveAndLoadCalls.count

    try player.skipTo(0, playWhenReady: true)

    #expect(engine.seekCalls.isEmpty)
    #expect(engine.resolveAndLoadCalls.count == loadsBefore)
  }

  @Test func aSkipToThePlayingLiveItemWithoutAWindowLeavesItWhereItIs() throws {
    let (player, engine, _) = try makePlaying(live: true)
    engine.liveEdge = nil
    let loadsBefore = engine.resolveAndLoadCalls.count

    try player.skipTo(0, playWhenReady: true)

    #expect(engine.seekCalls.isEmpty)
    #expect(engine.resolveAndLoadCalls.count == loadsBefore)
  }

  @Test func aSkipToTheLiveItemBehindItsEdgeRejoinsIt() throws {
    let (player, engine, _) = try makePlaying(live: true)
    engine.liveEdge = 120
    engine.currentTime = 60

    try player.skipTo(0, playWhenReady: true)

    #expect(engine.seekCalls == [120])
  }

  @Test func aSkipToTheLoadingLiveItemReadsNoPositionFromTheItemBefore() throws {
    let (player, engine, _) = try makeLoading(live: true)
    player.setPlayWhenReady(true)
    // The outgoing on-demand item, still in the engine until the live one is prepared.
    engine.hasItem = true
    engine.liveEdge = 300
    engine.currentTime = 30

    try player.skipTo(0, playWhenReady: true)

    #expect(engine.seekCalls.isEmpty)
    #expect(player.deferredSeek.target == nil)
  }

  @Test func aSkipToAPlayingLiveItemTheTrackDoesNotDeclareLeavesItWhereItIs() throws {
    let (player, engine, _) = try makePlaying()
    engine.liveWindowSeconds = 600
    engine.liveEdge = 120
    engine.currentTime = 118

    try player.skipTo(0, playWhenReady: true)

    #expect(engine.seekCalls.isEmpty)
  }

  @Test func aSkipToTheLiveItemPlayingHeldBackFromTheWindowsEndLeavesItWhereItIs() throws {
    let (player, engine, _) = try makePlaying(live: true)
    engine.liveEdge = 120
    engine.offsetFromLive = 25
    engine.currentTime = 95

    try player.skipTo(0, playWhenReady: true)

    #expect(engine.seekCalls.isEmpty)
  }

  @Test func aSkipToTheLiveItemTheToleranceBehindItsLivePositionRejoinsTheEdge() throws {
    let (player, engine, _) = try makePlaying(live: true)
    engine.liveEdge = 120
    engine.offsetFromLive = 25
    engine.currentTime = 85

    try player.skipTo(0, playWhenReady: true)

    #expect(engine.seekCalls == [120])
  }

  @Test func aSkipToThePausedLiveItemAtItsEdgeRejoinsIt() throws {
    let (player, engine, _) = try makePlaying(live: true)
    engine.liveWindowSeconds = 600
    engine.liveEdge = 120
    engine.currentTime = 118
    player.pause()

    try player.skipTo(0)

    #expect(engine.seekCalls == [120])
  }

  @Test func aSkipToTheLoadingLiveItemDropsASeekMadeDuringTheLoad() throws {
    let (player, engine, _) = try makeLoading(live: true)
    player.setPlayWhenReady(true)
    player.seek(to: 30)
    #expect(player.deferredSeek.target == 30)

    try player.skipTo(0, playWhenReady: true)

    #expect(player.deferredSeek.target == nil)
    #expect(engine.seekCalls.isEmpty)
  }

  @Test func aSkipToTheLoadingLiveItemLetsASeekInFlightLandAndBecomeReady() throws {
    let (player, engine, _) = try makeLoading(live: true)
    player.setPlayWhenReady(true)
    player.seek(to: 30)
    engine.hasItem = true
    engine.emit(.itemPrepared(likelyToKeepUp: true))
    #expect(engine.seekCalls == [30])

    try player.skipTo(0, playWhenReady: true)
    engine.completeSeeks(true)

    #expect(player.state != .loading)
  }

  @Test func aSkipToTheReadyLiveItemAtItsEdgeLeavesItWhereItIs() throws {
    let (player, engine, _) = try makeLoading(live: true)
    player.setPlayWhenReady(true)
    engine.hasItem = true
    engine.emit(.itemPrepared(likelyToKeepUp: true))
    #expect(player.state == .ready)
    engine.liveEdge = 120
    engine.currentTime = 118

    try player.skipTo(0, playWhenReady: true)

    #expect(engine.seekCalls.isEmpty)
  }

  @Test func aSkipToTheBufferingLiveItemAtItsEdgeRejoinsIt() throws {
    let (player, engine, _) = try makePlaying(live: true)
    player.transition(.avPlayerWaiting)
    #expect(player.state == .buffering)
    engine.liveEdge = 120
    engine.currentTime = 118

    try player.skipTo(0, playWhenReady: true)

    #expect(engine.seekCalls == [120])
  }

  @Test func aSkipAfterTheLiveItemsEndJoinsItsReconnect() async throws {
    let (player, engine, _) = try makePlaying(live: true)
    engine.emit(.playedToEnd)
    await player.retry.pendingTask?.value
    #expect(player.state == .loading)

    try player.skipTo(0, playWhenReady: true)

    #expect(engine.seekCalls.isEmpty)
    #expect(engine.resolveAndLoadCalls.count == 2)
  }

  @Test func aSkipToThePlayingOnDemandItemStartsItOver() throws {
    let (player, engine, _) = try makePlaying()
    engine.currentTime = 60

    try player.skipTo(0, playWhenReady: true)

    #expect(engine.seekCalls == [0])
  }
}

@Suite("Player - engine events")
@MainActor
struct PlayerEngineEventTests {
  @Test func aFailedLoadPrimesNowPlayingOncePerLoad() throws {
    let (player, engine, _) = try makeLoading()
    player.setPlayWhenReady(true)
    engine.emit(.loadFailed(URLError(.timedOut)))
    engine.emit(.loadFailed(URLError(.timedOut)))
    #expect(engine.primeCount == 1)

    try player.setQueue([Track(id: "t2", src: "https://example.com/b.mp3", title: "B")])
    engine.emit(.loadFailed(URLError(.timedOut)))
    #expect(engine.primeCount == 2)
  }

  @Test func aFailedLoadWithoutIntentDoesNotPrime_andWaitsForAPlay() throws {
    let (player, engine, _) = try makeLoading()
    engine.emit(.loadFailed(URLError(.timedOut)))
    #expect(engine.primeCount == 0)
    #expect(player.state == .paused)

    player.setPlayWhenReady(true)
    #expect(engine.resolveAndLoadCalls.count == 2)
  }

  /// An on-demand pause keeps its item, whose first audio can be reported after the pause.
  @Test func audioReportedAfterAPauseKeepsItPaused() throws {
    let (player, engine, _) = try makePlaying()
    player.pause()
    engine.emit(.timeControlStatus(.paused, waitingForNoItem: false))
    #expect(player.state == .paused)

    engine.emit(.audioDidStart)
    #expect(player.state == .paused)
  }

  @Test func aPauseWhileLoadingReachesTheEngine_aPlayDoesNot() throws {
    let (player, engine, _) = try makeLoading()
    player.setPlayWhenReady(true)
    engine.emit(.itemPrepared(likelyToKeepUp: false))
    #expect(player.state == .loading)
    let plays = engine.startPlaybackCallCount
    let pauses = engine.pausePlaybackCallCount

    player.setPlayWhenReady(false)
    #expect(engine.pausePlaybackCallCount == pauses + 1)

    player.setPlayWhenReady(true)
    #expect(engine.startPlaybackCallCount == plays)
    engine.emit(.likelyToKeepUp(true))
    #expect(engine.startPlaybackCallCount == plays + 1)
  }

  @Test func anUnplayableAssetIsTerminal() throws {
    let (player, engine, _) = try makeLoading()
    engine.emit(.unplayable)
    #expect(player.state == .error)
    #expect(player.errorStatus == .terminal(.trackWasUnplayable, report: 1))
  }

  @Test func anInvalidSourceIsTerminal() throws {
    let (player, engine, _) = try makeLoading()
    engine.emit(.invalidSource("::"))
    #expect(player.errorStatus == .terminal(.invalidSourceUrl("::"), report: 1))
  }

  @Test func aPlayerFailureCarriesItsHTTPStatus() throws {
    let (player, engine, _) = try makePlaying()
    engine.emit(.failed(nil, httpStatusCode: 404))
    #expect(player.errorStatus == .terminal(.httpStatus(404), report: 1))
  }

  @Test func aGenuineEndAdvances_aLiveEndReconnectsThroughTheRetryLoop() async throws {
    let (player, engine, _) = try makePlaying()
    engine.currentTime = 300
    engine.duration = 300
    engine.emit(.playedToEnd)
    #expect(player.state == .ended)

    let (live, liveEngine, _) = try makePlaying(live: true)
    liveEngine.emit(.playedToEnd)
    await live.retry.pendingTask?.value
    #expect(live.state == .loading)
    #expect(liveEngine.resolveAndLoadCalls.count == 2)
  }

  /// docs/adr/0014: a stream that keeps closing keeps playing, with a short gap at each close.
  @Test func aLiveEndsReconnectStartsOnAShortBuffer_theListenersConnectsDoNot() async throws {
    let (player, engine, _) = try makePlaying(live: true)
    engine.emit(.playedToEnd)
    await player.retry.pendingTask?.value
    engine.emit(.itemPrepared(likelyToKeepUp: true))
    player.retryNow()
    #expect(engine.shortStartBufferRequests == [false, true, false])
  }

  /// #299: with the ended item still in the AVPlayer, the next item reads a progressive stream's
  /// new connection over two GETs at once. The carrier keeps the now-playing surface meanwhile.
  @Test func aLiveEndsReconnectLoadsWithTheCarrierInTheEndedItemsPlace() async throws {
    let (player, engine, _) = try makePlaying(live: true)
    engine.emit(.playedToEnd)
    await player.retry.pendingTask?.value
    #expect(engine.resolveAndLoadCalls.count == 2)
    #expect(engine.carrierAtLoad.last == true)
  }

  /// An on-demand item stays until the next is prepared: its duration and buffer still read from it.
  @Test func anOnDemandReloadKeepsItsItem() throws {
    let (player, engine, _) = try makePlaying()
    player.retryNow()
    #expect(engine.resolveAndLoadCalls.count == 2)
    #expect(engine.carrierAtLoad.last == false)
    #expect(engine.hasItem)
  }

  /// AVPlayer pauses an item at its end, so a seek within its window would leave it silent.
  @Test func aLiveEndReconnectsEvenWithASeekableWindow() async throws {
    let (player, engine, _) = try makePlaying(live: true)
    engine.liveEdge = 120
    engine.emit(.playedToEnd)
    await player.retry.pendingTask?.value
    #expect(engine.seekCalls.isEmpty)
    #expect(engine.resolveAndLoadCalls.count == 2)
  }

  @Test func liveEndsThatKeepComingEndInATerminalErrorWithinTheBudget() async throws {
    let (player, engine, callbacks) = try makePlaying(live: true)
    player.retry.updatePolicy(from: .second(RetryConfig(
      maxRetries: 3, maxRetryDurationMs: nil, firstConnectMaxRetryDurationMs: nil,
    )))
    for _ in 0 ..< 20 where player.state != .error {
      engine.emit(.playedToEnd)
      await player.retry.pendingTask?.value
      engine.emit(.itemPrepared(likelyToKeepUp: true))
    }
    // The first connection played, so its end starts the count: four that deliver nothing follow.
    #expect(engine.resolveAndLoadCalls.count == 5)
    #expect(player.state == .error)
    #expect(player.errorStatus.error == .playbackStalled)
    #expect(callbacks.errorEvents.count == 1)
  }

  /// A connection that delivered audio starts `maxRetries`' count over (docs/adr/0014).
  @Test func liveEndsBetweenAudioNeverSpendMaxRetries() async throws {
    let (player, engine, callbacks) = try makePlaying(live: true)
    player.retry.updatePolicy(from: .second(RetryConfig(
      maxRetries: 1, maxRetryDurationMs: nil, firstConnectMaxRetryDurationMs: nil,
    )))
    for _ in 0 ..< 5 {
      engine.emit(.playedToEnd)
      await player.retry.pendingTask?.value
      engine.emit(.itemPrepared(likelyToKeepUp: true))
      player.transition(.avPlayerPlaying)
    }
    #expect(engine.resolveAndLoadCalls.count == 6)
    #expect(player.state == .playing)
    #expect(callbacks.errorEvents.isEmpty)
  }

  @Test func aLiveEndWithRetryOffIsTerminal_withNoBufferingOnTheWay() throws {
    let (player, engine, callbacks) = try makePlaying(live: true)
    player.retry.updatePolicy(from: nil)
    let changesBefore = callbacks.playbackChanges.count
    engine.emit(.playedToEnd)
    #expect(player.state == .error)
    #expect(engine.resolveAndLoadCalls.count == 1)
    #expect(callbacks.playbackChanges.dropFirst(changesBefore).map(\.state) == [.error])
  }

  /// The engine stops observing an item on a reload; a played-to-end it delivered late is stale.
  @Test func aPlayedToEndDuringALoadIsIgnored() throws {
    let (player, engine, _) = try makePlaying(live: true)
    player.reloadResolving(startFromCurrentTime: false)
    #expect(player.state == .loading)
    engine.emit(.playedToEnd)
    #expect(player.state == .loading)
    #expect(player.retry.pendingTask == nil)
  }

  /// A truncated file stalls rather than ending (the stall watch's); a short end is a duration
  /// AVPlayer overestimated, as for a VBR file without a header.
  @Test func anOnDemandEndShortOfItsEstimatedDurationAdvances() throws {
    let (player, engine, _) = try makePlaying()
    try player.add([Track(id: "t2", src: "https://example.com/b.mp3", title: "B")])
    engine.currentTime = 120
    engine.duration = 300

    engine.emit(.playedToEnd)

    #expect(player.queue.currentIndex == 1)
    #expect(player.retry.pendingTask == nil)
  }

  @Test func aStallNudgesPlayback_onlyWithIntent() throws {
    let (player, engine, _) = try makePlaying()
    engine.startPlaybackCallCount = 0
    engine.emit(.stalled)
    #expect(engine.startPlaybackCallCount == 1)

    player.pause()
    engine.startPlaybackCallCount = 0
    engine.emit(.stalled)
    #expect(engine.startPlaybackCallCount == 0)
  }

  @Test func anAirPlayStrandingIsNudged() throws {
    let (player, engine, _) = try makePlaying()
    engine.isAirPlayRoute = true
    engine.emit(.timeControlStatus(.waitingToPlayAtSpecifiedRate, waitingForNoItem: true))
    engine.startPlaybackCallCount = 0
    engine.emit(.timeControlStatus(.paused, waitingForNoItem: false))
    #expect(engine.startPlaybackCallCount == 1)
    #expect(player.playWhenReady)
  }
}

@Suite("Player - recovering")
@MainActor
struct PlayerRecoveringTests {
  @Test func aStallThatOutlastsTheTimeoutIsRetried() async throws {
    let (player, engine, callbacks, clock) = try makeStalling()
    await clock.run(until: 29_999)
    #expect(engine.resolveAndLoadCalls.count == 1)
    #expect(!callbacks.playbackChanges.contains { $0.error != nil })
    await clock.run(until: 30_000)
    #expect(callbacks.playbackChanges.contains {
      $0.error?.code == TrackPlayerError.PlaybackError.playbackStalled.code && $0.error?.retrying == true
    })
    #expect(engine.resolveAndLoadCalls.count == 2)
    #expect(engine.shortStartBufferRequests == [false, true])
    #expect(player.state == .loading)
  }

  @Test func aStallWithNoFailureEndsInPlaybackStalledOnceTheBudgetIsSpent() async throws {
    let (player, engine, callbacks, clock) = try makeStalling(givesUp: true)
    await clock.run(until: 30_000)
    // The stalled connection had played, so even `maxRetries: 0` reconnects it once.
    #expect(engine.resolveAndLoadCalls.count == 2)
    player.transition(.avPlayerWaiting)
    await clock.run(until: 59_999)
    #expect(player.state != .error)
    await clock.run(until: 60_000)
    #expect(player.state == .error)
    #expect(player.errorStatus.error == .playbackStalled)
    #expect(callbacks.errorEvents.count == 1)
  }

  @Test func aStallThatRecoversIsNotRetried() async throws {
    let (player, engine, _, clock) = try makeStalling()
    player.transition(.avPlayerPlaying)
    await clock.run(until: 100_000)
    #expect(player.retry.pendingTask == nil)
    #expect(engine.resolveAndLoadCalls.count == 1)
  }

  /// Without `automaticallyWaitsToMinimizeStalling`, AVPlayer reports a stall while the state
  /// stays .playing, and audio may well be playing.
  @Test func aStallReportedWhilePlayingStartsNoWatch() throws {
    let (player, engine, _) = try makePlaying()
    engine.emit(.stalled)
    #expect(player.state == .playing)
    #expect(player.retry.stallTask == nil)
  }

  @Test func aResumeIntoBufferingStartsANewWatch() throws {
    let (player, engine, _, _) = try makeStalling()
    player.pause()
    engine.emit(.timeControlStatus(.paused, waitingForNoItem: false))
    player.play()
    engine.emit(.timeControlStatus(.waitingToPlayAtSpecifiedRate, waitingForNoItem: false))
    #expect(player.state == .buffering)
    #expect(player.retry.stallTask != nil)
    player.retry.cancel()
  }

  @Test func aPauseEndsTheStallWatch() throws {
    let (player, engine, _, _) = try makeStalling()
    player.pause()
    engine.emit(.timeControlStatus(.paused, waitingForNoItem: false))
    #expect(player.retry.stallTask == nil)
    #expect(player.load?.reloadOnPlay == false)
    #expect(player.state == .paused)
  }

  @Test func aTrackChangeEndsTheStallWatch() throws {
    let (player, _, _, _) = try makeStalling()
    let stallWatch = player.retry.stallTask
    try player.setQueue([Track(id: "t2", src: "https://example.com/b.mp3", title: "B")])
    #expect(stallWatch?.isCancelled == true)
  }

  @Test func aConnectThatSendsNothingIsReplacedAfterTheTimeout() async throws {
    let (player, engine, clock) = try makeConnecting()
    await clock.run(until: 30_999)
    #expect(engine.resolveAndLoadCalls.count == 1)
    await clock.run(until: 31_000)
    #expect(engine.resolveAndLoadCalls.count == 2)
    #expect(player.state == .loading)
  }

  /// The item it replaces had buffered further than the new one has yet.
  @Test func aSlowConnectThatKeepsReceivingDataIsKept() async throws {
    let (player, engine, clock) = try makeConnecting(previousBuffered: 50)
    engine.hasItem = true
    engine.bufferedPosition = 1
    engine.emit(.itemPrepared(likelyToKeepUp: false))
    for atMs in stride(from: 20_000, through: 100_000, by: 20_000) {
      clock.at(atMs) { engine.bufferedPosition += 1 }
    }
    await clock.run(until: 100_000)
    #expect(player.state == .loading)
    #expect(engine.resolveAndLoadCalls.count == 1)
  }

  /// A stall's reconnect: the stalled item stays in the engine, still buffering, while the new
  /// connect sends nothing.
  @Test func theItemAConnectReplacesBufferingOnIsNoProgress() async throws {
    let (player, engine, _, clock) = try makeVirtual()
    engine.bufferedPosition = 50
    player.transition(.avPlayerPlaying)
    await clock.run(until: 10_000)
    player.transition(.avPlayerWaiting)
    await clock.run(until: 40_000)
    #expect(engine.resolveAndLoadCalls.count == 2)

    for atMs in stride(from: 45_000, through: 70_000, by: 5_000) {
      clock.at(atMs) { engine.bufferedPosition += 1 }
    }
    await clock.run(until: 70_000)
    await clock.run(until: 71_000)
    #expect(engine.resolveAndLoadCalls.count == 3)
  }

  @Test func aPauseDuringAnOnDemandConnectHoldsItPastTheTimeout() async throws {
    let (player, engine, clock) = try makeConnecting(live: false)
    await clock.run(until: 10_000)
    player.pause()
    await clock.run(until: 200_000)
    #expect(engine.resolveAndLoadCalls.count == 1)
    #expect(player.load?.reloadOnPlay == false)
    #expect(player.state == .loading)
  }

  @Test func withRetryOffASilentConnectIsTerminalAtTheTimeout() async throws {
    let (player, engine, clock) = try makeConnecting()
    player.retry.updatePolicy(from: nil)
    await clock.run(until: 29_999)
    #expect(player.state == .loading)
    await clock.run(until: 30_000)
    #expect(player.state == .error)
    #expect(player.errorStatus.error == .playbackStalled)
    #expect(engine.resolveAndLoadCalls.count == 1)
  }

  /// On demand: a live stream queued without play intent does not connect.
  @Test func aPlayWhileConnectingWatchesTheConnect() async throws {
    let (player, engine, clock) = try makeConnecting(playWhenReady: false, live: false)
    await clock.run(until: 10_000)
    player.play()
    await clock.run(until: 41_000)
    #expect(engine.resolveAndLoadCalls.count == 2)
  }

  /// Ready and waiting for AVPlayer to start: its waiting is a stall, watched in .buffering.
  @Test func aConnectThatIsReadyIsNoLongerWatched() async throws {
    let (player, engine, clock) = try makeConnecting()
    engine.emit(.itemPrepared(likelyToKeepUp: true))
    #expect(player.state == .ready)
    await clock.run(until: 100_000)
    #expect(engine.resolveAndLoadCalls.count == 1)
  }

  /// A link slower than the bitrate rebuffers for longer than the timeout, and a reload would
  /// throw away the buffer it is filling.
  @Test func aStallThatStillReceivesDataKeepsWaiting_untilAWindowBringsNone() async throws {
    let (player, engine, _, clock) = try makeStalling()
    engine.bufferedPosition = 12
    await clock.run(until: 30_000)
    #expect(player.retry.pendingTask == nil)
    #expect(player.retry.stallTask != nil)
    #expect(engine.resolveAndLoadCalls.count == 1)

    await clock.run(until: 59_999)
    #expect(engine.resolveAndLoadCalls.count == 1)
    await clock.run(until: 60_000)
    #expect(engine.resolveAndLoadCalls.count == 2)
    #expect(player.retry.stallTask != nil)
    await clock.run(until: 89_999)
    #expect(engine.resolveAndLoadCalls.count == 2)
  }

  /// Near a track's end, a pause leaves the state in .buffering, so the resume is no transition.
  @Test func aResumeWhileTheStateHeldBufferingStartsANewWatch() async throws {
    let (player, _, _, clock) = try makeStalling()
    player.pause()
    await clock.run(until: 30_000)
    #expect(player.state == .buffering)
    #expect(player.retry.stallTask == nil)

    player.play()
    #expect(player.retry.stallTask != nil)
    player.retry.cancel()
  }

  /// The stalled item is still alive: data arriving later must not play it under the error.
  @Test func aTerminalStallLeavesNothingThatCanPlay() async throws {
    let (player, engine, _, clock) = try makeStalling()
    player.retry.updatePolicy(from: nil)
    let pauses = engine.pausePlaybackCallCount
    await clock.run(until: 30_000)
    #expect(player.state == .error)
    #expect(engine.pausePlaybackCallCount == pauses + 1)

    engine.startPlaybackCallCount = 0
    engine.emit(.stalled)
    #expect(engine.startPlaybackCallCount == 0)
  }

  @Test func anAirPlayStrandingInAnErrorIsNotNudged() throws {
    let (player, engine, _) = try makePlaying()
    engine.isAirPlayRoute = true
    engine.emit(.timeControlStatus(.waitingToPlayAtSpecifiedRate, waitingForNoItem: true))
    player.transition(.errorOccurred(.playbackStalled))
    engine.startPlaybackCallCount = 0
    engine.emit(.timeControlStatus(.paused, waitingForNoItem: false))
    #expect(engine.startPlaybackCallCount == 0)
  }

  @Test func aStallWithRetryOffIsTerminalAtTheTimeout() async throws {
    let (player, engine, _, clock) = try makeStalling()
    player.retry.updatePolicy(from: nil)
    await clock.run(until: 29_999)
    #expect(player.state == .buffering)
    await clock.run(until: 30_000)
    #expect(player.state == .error)
    #expect(player.errorStatus.error == .playbackStalled)
    #expect(engine.resolveAndLoadCalls.count == 1)
  }

  @Test func theDeadlineEndsASilentLoadInOneError_droppingTheConnectInFlight() async throws {
    let clock = VirtualClock()
    let retry = RetryLoop(clock: clock)
    retry.updatePolicy(from: .first(true))
    let engine = MockPlayerEngine()
    let player = makePlayer(engine: engine, retry: retry)
    let callbacks = MockPlayerCallbacks()
    player.callbacks = callbacks
    try player.setQueue([Track(id: "t1", src: "https://example.com/a.mp3", title: "T")], playWhenReady: true)
    // The watch replaces the silent connect at 30 s, 1 s after it gives up on it; that failure
    // brings the deadline to 42 s.
    await clock.run(until: 31_000)
    #expect(engine.resolveAndLoadCalls.count == 2)
    let cancels = engine.cancelLoadingCount, stops = engine.stopObservingItemCount

    await clock.run(until: 41_999)
    #expect(player.state == .loading)
    await clock.run(until: 42_000)

    #expect(player.state == .error)
    #expect(player.errorStatus.error == .playbackStalled)
    #expect(callbacks.errorEvents.count == 1)
    #expect(engine.cancelLoadingCount == cancels + 1)
    #expect(engine.stopObservingItemCount == stops + 1)
  }

  /// The error pauses AVPlayer, and an item still connecting can report late: neither the pause,
  /// nor its playing, nor its failure takes the state out of .error.
  @Test func aTerminalErrorHoldsAgainstTheAVPlayersLateEvents() async throws {
    let (player, engine, callbacks, clock) = try makeStalling(givesUp: true)
    engine.emit(.failed(URLError(.badURL), httpStatusCode: nil))
    #expect(player.state == .error)
    let loads = engine.resolveAndLoadCalls.count

    engine.emit(.timeControlStatus(.paused, waitingForNoItem: false))
    engine.emit(.timeControlStatus(.playing, waitingForNoItem: false))
    engine.emit(.audioDidStart)
    engine.emit(.failed(NSError(domain: "AVFoundationErrorDomain", code: -11800), httpStatusCode: nil))
    await clock.run(until: ReconnectPacer.maxBackoffMs)

    #expect(player.state == .error)
    #expect(player.errorStatus.error == .playbackFailed)
    #expect(callbacks.errorEvents.count == 1)
    #expect(player.retry.pendingTask == nil)
    #expect(engine.resolveAndLoadCalls.count == loads)
  }

  /// The stalled connection ends with the network, before its return reaches the loop, so it
  /// grows no backoff: only the 1 s floor applies, long past.
  @Test func theNetworkReturningReconnectsAStalledStreamAtOnce() async throws {
    let (player, engine, _, clock) = try makeVirtual(online: false)
    player.transition(.avPlayerWaiting)
    #expect(player.state == .buffering)
    await clock.run(until: 5_000)

    player.networkStatusDidChange(isOnline: true)
    await clock.run(until: 5_000)

    #expect(engine.resolveAndLoadCalls.count == 2)
  }

  /// A short drop leaves the connection dead with audio still buffered: the stall comes after the
  /// network is back, and AVPlayer never fails it.
  @Test func aStallAfterAShortDropReconnectsAtOnce() async throws {
    let (player, engine, _, clock) = try makeVirtual()
    engine.bufferedPosition = 20
    player.transition(.avPlayerPlaying)
    await clock.run(until: 10_000)
    player.networkStatusDidChange(isOnline: false)
    await clock.run(until: 13_000)
    player.networkStatusDidChange(isOnline: true)
    await clock.run(until: 15_000)

    player.transition(.avPlayerWaiting)
    await clock.run(until: 15_000)

    #expect(engine.resolveAndLoadCalls.count == 2)
  }

  @Test func aConnectionThatBuffersAfterTheDropWaitsOutTheWatch() async throws {
    let (player, engine, _, clock) = try makeVirtual()
    engine.bufferedPosition = 20
    player.transition(.avPlayerPlaying)
    player.networkStatusDidChange(isOnline: false)
    player.networkStatusDidChange(isOnline: true)
    await clock.run(until: 5_000)
    engine.bufferedPosition = 25

    player.transition(.avPlayerWaiting)
    await clock.run(until: 34_999)
    #expect(engine.resolveAndLoadCalls.count == 1)
    await clock.run(until: 35_000)
    #expect(engine.resolveAndLoadCalls.count == 2)
  }

  @Test func aConnectionStartedAfterTheDropWaitsOutTheWatch() async throws {
    let (player, engine, _, clock) = try makeVirtual()
    player.networkStatusDidChange(isOnline: false)
    player.networkStatusDidChange(isOnline: true)
    player.retryNow()
    engine.emit(.itemPrepared(likelyToKeepUp: true))
    player.transition(.avPlayerPlaying)
    await clock.run(until: 5_000)

    player.transition(.avPlayerWaiting)
    await clock.run(until: 34_999)
    #expect(engine.resolveAndLoadCalls.count == 2)
    await clock.run(until: 35_000)
    #expect(engine.resolveAndLoadCalls.count == 3)
  }

  /// What arrives after the drop is reported was on its way before it.
  @Test func audioDrainingInDuringTheDropLeavesTheConnectionDead() async throws {
    let (player, engine, _, clock) = try makeVirtual()
    engine.bufferedPosition = 20
    player.transition(.avPlayerPlaying)
    await clock.run(until: 10_000)
    player.networkStatusDidChange(isOnline: false)
    engine.bufferedPosition = 20.4
    player.networkStatusDidChange(isOnline: true)

    player.transition(.avPlayerWaiting)
    await clock.run(until: 10_000)

    #expect(engine.resolveAndLoadCalls.count == 2)
  }

  @Test func aSecondDropKillsAConnectionThatLivedThroughTheFirst() async throws {
    let (player, engine, _, clock) = try makeVirtual()
    engine.bufferedPosition = 20
    player.transition(.avPlayerPlaying)
    await clock.run(until: 10_000)
    player.networkStatusDidChange(isOnline: false)
    player.networkStatusDidChange(isOnline: true)
    engine.bufferedPosition = 80
    await clock.run(until: 60_000)
    player.networkStatusDidChange(isOnline: false)
    player.networkStatusDidChange(isOnline: true)

    player.transition(.avPlayerWaiting)
    await clock.run(until: 60_000)

    #expect(engine.resolveAndLoadCalls.count == 2)
  }

  @Test func aSeekAfterTheDropWaitsForItsData_andPlayingAgainClearsTheDrop() async throws {
    let (player, engine, _, clock) = try makeVirtual()
    player.transition(.avPlayerPlaying)
    player.networkStatusDidChange(isOnline: false)
    player.networkStatusDidChange(isOnline: true)
    player.transition(.avPlayerWaiting)
    // The 1 s floor from the first connect's start.
    await clock.run(until: 1_000)
    #expect(engine.resolveAndLoadCalls.count == 2)
    engine.emit(.itemPrepared(likelyToKeepUp: true))
    player.transition(.avPlayerPlaying)
    player.networkStatusDidChange(isOnline: false)
    player.networkStatusDidChange(isOnline: true)
    player.seek(to: 300)
    player.transition(.avPlayerWaiting)
    await clock.run(until: 2_000)
    #expect(engine.resolveAndLoadCalls.count == 2)
    player.transition(.avPlayerPlaying)
    await clock.run(until: 5_000)

    player.transition(.avPlayerWaiting)
    await clock.run(until: 34_999)
    #expect(engine.resolveAndLoadCalls.count == 2)
    await clock.run(until: 35_000)
    #expect(engine.resolveAndLoadCalls.count == 3)
  }

  /// A connect that delivered nothing ends online, and counts toward `maxRetries`: only the watch
  /// gives it up, as without the drop.
  /// On demand: a live stream queued without play intent does not connect.
  @Test func aSilentConnectFromBeforeTheDropWaitsOutTheWatch() async throws {
    let clock = VirtualClock()
    let retry = RetryLoop(online: false, clock: clock)
    retry.updatePolicy(from: .second(RetryConfig(
      maxRetries: 0, maxRetryDurationMs: nil, firstConnectMaxRetryDurationMs: nil,
    )))
    let engine = MockPlayerEngine()
    let player = makePlayer(engine: engine, retry: retry)
    try player.setQueue([Track(id: "t1", src: "https://example.com/a.mp3", title: "T")])
    player.networkStatusDidChange(isOnline: true)

    player.play()
    await clock.run(until: 29_999)

    #expect(player.state == .loading)
    #expect(engine.resolveAndLoadCalls.count == 1)
  }

  /// A live stream queued, then played, as a separate call: its connect is dropped and the engine
  /// reports nothing about it, ever. The stall watch fails it at 30 s, and a Load that never played
  /// gives up 12 s after its first failure.
  @Test func aConnectThatEndsUnreportedStillEndsInTheError() async throws {
    let clock = VirtualClock()
    let retry = RetryLoop(clock: clock)
    retry.updatePolicy(from: .first(true))
    let engine = MockPlayerEngine()
    let player = makePlayer(engine: engine, retry: retry)
    try player.setQueue([Track(id: "t1", src: "https://example.com/a.mp3", title: "T", live: true)])
    player.play()

    await clock.run(until: 41_999)
    #expect(player.state == .loading)
    #expect(engine.resolveAndLoadCalls.count == 2)
    await clock.run(until: 42_000)
    #expect(player.state == .error)
    #expect(player.errorStatus.error == .playbackStalled)
  }

  @Test func aStallAfterAShortDropWithRetryOffIsLeftToAVPlayer() async throws {
    let (player, engine, callbacks, clock) = try makeVirtual()
    player.retry.updatePolicy(from: nil)
    player.transition(.avPlayerPlaying)
    player.networkStatusDidChange(isOnline: false)
    player.networkStatusDidChange(isOnline: true)

    player.transition(.avPlayerWaiting)
    await clock.run(until: 1_000)

    #expect(player.state == .buffering)
    #expect(engine.resolveAndLoadCalls.count == 1)
    #expect(callbacks.errorEvents.isEmpty)
  }

  /// The stall that follows a short drop ends at the deadline, 120 s into its silence, when no
  /// connection after it delivers audio.
  @Test func aStallAfterAShortDropStillEndsAtTheDeadline() async throws {
    let (player, engine, callbacks, clock) = try makeVirtual()
    player.transition(.avPlayerPlaying)
    await clock.run(until: 10_000)
    player.networkStatusDidChange(isOnline: false)
    await clock.run(until: 13_000)
    player.networkStatusDidChange(isOnline: true)
    await clock.run(until: 15_000)
    player.transition(.avPlayerWaiting)

    await clock.run(until: 134_999)
    #expect(player.state == .loading)
    #expect(engine.resolveAndLoadCalls.count > 1)
    await clock.run(until: 135_000)
    #expect(player.state == .error)
    #expect(player.errorStatus.error == .playbackStalled)
    #expect(callbacks.errorEvents.count == 1)
  }

  /// The watch replaces the stall at 40 s at once, having played, then each silent connect 30 s
  /// after it starts, 1 s and then 1.5 s later: the deadline still falls 120 s into the silence.
  @Test func playbackThatStopsWithNoFailureEndsAtTheDeadline() async throws {
    let (player, engine, callbacks, clock) = try makeVirtual()
    player.transition(.avPlayerPlaying)
    await clock.run(until: 10_000)
    player.transition(.avPlayerWaiting)

    await clock.run(until: 129_999)
    #expect(player.state == .loading)
    #expect(engine.resolveAndLoadCalls.count == 4)
    await clock.run(until: 130_000)
    #expect(player.state == .error)
    #expect(player.errorStatus.error == .playbackStalled)
    #expect(callbacks.errorEvents.count == 1)
  }

  @Test func aRetryNowKeepsTheSilenceDeadline() async throws {
    let (player, _, _, clock) = try makeVirtual()
    // Its watch would end the reload's connect first.
    player.retry.stallTimeout = .seconds(600)
    await clock.run(until: 60_000)
    player.retryNow()

    await clock.run(until: 119_999)
    #expect(player.state != .error)
    await clock.run(until: 120_000)
    #expect(player.state == .error)
  }

  @Test func hasPlayedSurvivesAPark_aRetryNowAndAMediaReset() async throws {
    let engine = MockPlayerEngine()
    let player = makePlayer(engine: engine, retry: makeRetryLoop(delay: 0.05))
    try player.setQueue([Track(id: "t1", src: "https://example.com/a.mp3", title: "T")], playWhenReady: true)
    engine.emit(.itemPrepared(likelyToKeepUp: true))
    player.transition(.avPlayerPlaying)
    #expect(player.retry.hasPlayed)

    engine.emit(.failed(URLError(.timedOut), httpStatusCode: nil))
    player.pause()
    #expect(player.state == .paused)
    player.play()
    player.retryNow()
    player.mediaServicesWereReset()

    #expect(player.retry.hasPlayed)
    player.retry.cancel()
  }

  @Test func aRateChangeInAnErrorLeavesTheAbandonedItemPaused() throws {
    let (player, engine, _) = try makePlaying()
    engine.emit(.failed(URLError(.badURL), httpStatusCode: nil))
    #expect(player.state == .error)
    #expect(player.playWhenReady)

    player.rate = 1.5

    #expect(engine.rates.last?.rate == 1.5)
    #expect(engine.rates.last?.playing == false)
  }

  /// `maxRetries` counts connections in a row that delivered nothing; one that plays between
  /// flaps starts it over, and only the silence deadline bounds it (docs/adr/0014).
  @Test func aFlappingConnectionThatPlaysBetweenKeepsReconnecting() async throws {
    let (player, engine, callbacks) = try makePlaying()
    player.retry.updatePolicy(from: .second(RetryConfig(
      maxRetries: 2, maxRetryDurationMs: nil, firstConnectMaxRetryDurationMs: nil,
    )))
    for _ in 1 ... 5 {
      player.transition(.avPlayerWaiting)
      player.networkStatusDidChange(isOnline: false)
      player.networkStatusDidChange(isOnline: true)
      await player.retry.pendingTask?.value
      engine.emit(.itemPrepared(likelyToKeepUp: true))
      player.transition(.avPlayerPlaying)
    }
    #expect(engine.resolveAndLoadCalls.count == 6)
    #expect(player.state == .playing)
    #expect(callbacks.errorEvents.isEmpty)
  }

  @Test func theNetworkReturningWithRetryOffLeavesTheStallToAVPlayer() throws {
    let (player, engine, callbacks) = try makePlaying()
    player.retry.updatePolicy(from: nil)
    player.transition(.avPlayerWaiting)
    player.networkStatusDidChange(isOnline: false)
    player.networkStatusDidChange(isOnline: true)
    #expect(player.state == .buffering)
    #expect(engine.resolveAndLoadCalls.count == 1)
    #expect(callbacks.errorEvents.isEmpty)
  }

  @Test func theNetworkReturningLeavesAPausedOrPlayingStreamAlone() throws {
    let (player, engine, _) = try makePlaying()
    player.networkStatusDidChange(isOnline: false)
    player.networkStatusDidChange(isOnline: true)
    player.pause()
    player.networkStatusDidChange(isOnline: false)
    player.networkStatusDidChange(isOnline: true)
    #expect(engine.resolveAndLoadCalls.count == 1)
  }

  @Test func theNetworkReturningDuringABackoffLeavesTheReloadToTheRetry() async throws {
    let engine = MockPlayerEngine()
    let player = makePlayer(engine: engine, retry: makeRetryLoop(delay: 0.05))
    try player.setQueue([Track(id: "t1", src: "https://example.com/a.mp3", title: "T")])
    player.play()
    player.transition(.avPlayerWaiting)
    engine.emit(.failed(URLError(.timedOut), httpStatusCode: nil))
    let loadsBefore = engine.resolveAndLoadCalls.count

    player.networkStatusDidChange(isOnline: false)
    player.networkStatusDidChange(isOnline: true)
    await player.retry.pendingTask?.value

    #expect(player.state == .loading)
    #expect(engine.resolveAndLoadCalls.count == loadsBefore + 1)
  }

  @Test func theNetworkGoingReRendersTheStallLineWithoutReconnecting() throws {
    let (player, engine, _) = try makePlaying()
    player.transition(.avPlayerWaiting)
    engine.nowPlayingRenderCount = 0

    player.networkStatusDidChange(isOnline: false)

    #expect(engine.nowPlayingRenderCount == 1)
    #expect(engine.resolveAndLoadCalls.count == 1)
  }

  @Test func theNetworkReturningReRendersBeforeReconnecting() async throws {
    let (player, engine, _) = try makePlaying()
    player.transition(.avPlayerWaiting)
    player.networkStatusDidChange(isOnline: false)
    var order: [String] = []
    engine.onSeamCall = { order.append($0) }
    let loadsBefore = engine.resolveAndLoadCalls.count

    player.networkStatusDidChange(isOnline: true)
    await player.retry.pendingTask?.value

    #expect(order.first == "renderNowPlaying")
    #expect(engine.resolveAndLoadCalls.count == loadsBefore + 1)
  }

  /// @canon spec-a-reload-keeps-the-now-playing-session
  @Test func aRestartFromAnErrorBeginsANewLoad() async throws {
    let (player, engine, _) = try makePlaying()
    engine.emit(.audioDidStart)
    let first = player.load
    #expect(player.retry.hasPlayed)

    engine.emit(.unplayable)
    #expect(player.state == .error)
    player.play()

    #expect(player.load?.id != first?.id)
    #expect(!player.retry.hasPlayed)
    #expect(player.load?.primedNowPlaying == false)
    #expect(engine.recreateCount == 1)
    #expect(engine.mediaServicesRecreateCount == 0)
  }

  @Test func aRetryKeepsItsLoad() async throws {
    let (player, engine, _) = try makePlaying()
    let first = player.load
    engine.emit(.failed(URLError(.timedOut), httpStatusCode: nil))
    await player.retry.pendingTask?.value
    #expect(player.load?.id == first?.id)
    #expect(engine.recreateCount == 0)
  }

  @Test func aRetryAfterTheAVPlayerItselfFailedReloadsOnANewOne_inTheSameLoad() async throws {
    let (player, engine, _) = try makePlaying()
    engine.emit(.audioDidStart)
    let first = player.load
    engine.playerFailed = true

    engine.emit(.failed(URLError(.networkConnectionLost), httpStatusCode: nil))
    await player.retry.pendingTask?.value

    #expect(engine.recreateCount == 1)
    #expect(engine.mediaServicesRecreateCount == 0)
    #expect(engine.resolveAndLoadCalls.count == 2)
    #expect(player.load?.id == first?.id)
    #expect(player.retry.hasPlayed)
  }

  @Test func aMediaServicesResetDuringABackoffReloadsOnce() async throws {
    let engine = MockPlayerEngine()
    let player = makePlayer(engine: engine, retry: makeRetryLoop(delay: 0.05))
    try player.setQueue([Track(id: "t1", src: "https://example.com/a.mp3", title: "T")], playWhenReady: true)
    engine.hasItem = true
    engine.emit(.failed(URLError(.timedOut), httpStatusCode: nil))
    let retrying = player.retry.pendingTask

    player.mediaServicesWereReset()
    await retrying?.value

    #expect(engine.resolveAndLoadCalls.count == 2)
    #expect(player.retry.pendingTask == nil)
  }

  @Test func aMediaServicesResetReloadsOnANewPlayer() throws {
    let (player, engine, _) = try makePlaying()
    player.mediaServicesWereReset()
    #expect(engine.mediaServicesRecreateCount == 1)
    #expect(engine.recreateCount == 0)
    #expect(engine.resolveAndLoadCalls.count == 2)
    #expect(player.playWhenReady)
  }

  @Test func aMediaServicesResetResumesAnOnDemandTrack_notALiveOne() throws {
    let (player, engine, _) = try makePlaying()
    engine.resumePosition = 120
    player.mediaServicesWereReset()
    engine.emit(.itemPrepared(likelyToKeepUp: true))
    #expect(engine.seekCalls == [120])

    let (live, liveEngine, _) = try makePlaying(live: true)
    liveEngine.resumePosition = 120
    live.mediaServicesWereReset()
    liveEngine.emit(.itemPrepared(likelyToKeepUp: true))
    #expect(liveEngine.seekCalls.isEmpty)
  }

  @Test func aMediaServicesResetAfterTheEndOrAStopStartsOver() throws {
    let (ended, endedEngine, _) = try makePlaying()
    endedEngine.resumePosition = 300
    ended.transition(.trackEndedNaturally)
    ended.mediaServicesWereReset()
    #expect(ended.deferredSeek.target == nil)

    let (stopped, stoppedEngine, _) = try makePlaying()
    stopped.stop()
    // The stop's rewind has not landed.
    stoppedEngine.resumePosition = 120
    stopped.mediaServicesWereReset()
    #expect(stopped.deferredSeek.target == nil)
  }

  @Test func aReloadAfterTheEndStartsOver() throws {
    let (player, engine, _) = try makePlaying()
    engine.currentTime = 300
    engine.duration = 300
    engine.resumePosition = 300
    engine.emit(.playedToEnd)
    #expect(player.state == .ended)

    player.reloadResolving(startFromCurrentTime: true)
    #expect(player.deferredSeek.target == nil)
    engine.emit(.itemPrepared(likelyToKeepUp: true))
    #expect(engine.seekCalls.isEmpty)
  }

  @Test func aReloadAfterAStopStartsOver() throws {
    let (player, engine, _) = try makePlaying()
    engine.seekResult = nil
    player.stop()
    // The stop's rewind has not landed.
    engine.resumePosition = 120
    player.reloadResolving(startFromCurrentTime: true)
    #expect(player.deferredSeek.target == nil)
  }

  @Test func aStopRewindsAFiniteTrack_notALiveOne() throws {
    let (player, engine, _) = try makePlaying()
    player.stop()
    #expect(engine.seekCalls == [0])

    let (live, liveEngine, _) = try makePlaying(live: true)
    live.stop()
    #expect(liveEngine.seekCalls.isEmpty)
  }

  @Test func aNonPositiveRateIsRefused() throws {
    let (player, engine, _) = try makePlaying()
    player.rate = 1.5
    player.rate = 0
    #expect(player.rate == 1.5)
    #expect(engine.rates.map(\.rate) == [1.5])
    #expect(engine.rates.last?.playing == true)
  }

  @Test func isStalledNeedsProgressIntentAndAThinBuffer() throws {
    let (player, engine, _) = try makePlaying()
    engine.currentTime = 10
    engine.isPlaybackLikelyToKeepUp = false
    #expect(player.isStalled)
    // Within Player.stallGraceSeconds.
    engine.currentTime = 0.2
    #expect(!player.isStalled)
  }

  @Test func aSeeksBufferingIsNoStall_bufferingAfterPlayingAgainIs() throws {
    let (player, engine, _) = try makePlaying()
    engine.currentTime = 10
    engine.isPlaybackLikelyToKeepUp = false
    player.seek(to: 60)
    engine.currentTime = 60
    player.transition(.avPlayerWaiting)
    #expect(!player.isStalled)

    engine.isPlaybackLikelyToKeepUp = true
    player.transition(.avPlayerPlaying)
    engine.currentTime = 61
    engine.isPlaybackLikelyToKeepUp = false
    player.transition(.avPlayerWaiting)
    #expect(player.isStalled)
  }

  @Test func aFlipToWaitingRightAfterPlayingIsNoStall() throws {
    let (player, engine, _) = try makePlaying()
    engine.currentTime = 10
    engine.isPlaybackLikelyToKeepUp = false
    player.seek(to: 60)
    engine.currentTime = 60
    player.transition(.avPlayerWaiting)
    engine.isPlaybackLikelyToKeepUp = true
    player.transition(.avPlayerPlaying)
    // Within Player.stallGraceSeconds of where playing began.
    engine.currentTime = 60.2
    engine.isPlaybackLikelyToKeepUp = false
    player.transition(.avPlayerWaiting)
    #expect(!player.isStalled)
  }

  @Test func playingOnAThinBufferIsNoPlaying() throws {
    // As with ios.buffer: AVPlayer starts at once, whatever the buffer.
    let (player, engine, _) = try makePlaying()
    player.pause()
    player.transition(.avPlayerPaused(hasAsset: true))
    engine.isPlaybackLikelyToKeepUp = false
    player.seek(to: 60)
    player.play()
    player.transition(.avPlayerPlaying)
    engine.currentTime = 70
    #expect(!player.isStalled)
  }

  @Test func aSeekLandingWhileAVPlayerWaitsIsNoPlaying() throws {
    let (player, engine, _) = try makePlaying()
    engine.isPlaying = false
    player.seek(to: 60)
    engine.currentTime = 60
    engine.isPlaybackLikelyToKeepUp = false
    player.transition(.avPlayerWaiting)
    #expect(!player.isStalled)
  }

  @Test func aRefillReportedFromBeforeASeekIsNoPlaying() throws {
    let (player, engine, _) = try makePlaying()
    engine.isPlaybackLikelyToKeepUp = false
    engine.seekResult = nil
    player.seek(to: 60)
    engine.emit(.likelyToKeepUp(true))
    engine.currentTime = 60
    player.transition(.avPlayerWaiting)
    #expect(!player.isStalled)
  }

  @Test func aPlayingReportedFromBeforeASeekIsNoPlaying() throws {
    let (player, engine, _) = try makePlaying()
    engine.currentTime = 10
    engine.isPlaybackLikelyToKeepUp = false
    player.transition(.avPlayerWaiting)
    engine.seekResult = nil
    player.seek(to: 60)
    engine.isPlaying = false
    player.transition(.avPlayerPlaying)
    engine.currentTime = 60
    player.transition(.avPlayerWaiting)
    #expect(!player.isStalled)
  }

  @Test func aSeekThatPlaysOnWithoutBufferingKeepsTheNextStall() throws {
    let (player, engine, _) = try makePlaying()
    engine.isPlaybackLikelyToKeepUp = true
    player.seek(to: 60)
    engine.currentTime = 70
    engine.isPlaybackLikelyToKeepUp = false
    player.transition(.avPlayerWaiting)
    #expect(player.isStalled)
  }

  @Test func aBufferThatRefillsWhilePlayingAfterASeekKeepsTheNextStall() throws {
    // As with ios.buffer: the state stays .playing while the buffer refills.
    let (player, engine, _) = try makePlaying()
    player.seek(to: 60)
    engine.isPlaybackLikelyToKeepUp = true
    engine.emit(.likelyToKeepUp(true))
    engine.currentTime = 70
    engine.isPlaybackLikelyToKeepUp = false
    #expect(player.isStalled)
  }

  @Test func aSupersededSeeksCompletionIsNoPlaying() throws {
    let (player, engine, _) = try makePlaying()
    engine.isPlaybackLikelyToKeepUp = true
    engine.seekResult = nil
    player.seek(to: 30)
    player.seek(to: 60)
    engine.completeOldestSeek(true)
    engine.currentTime = 60
    engine.isPlaybackLikelyToKeepUp = false
    player.transition(.avPlayerWaiting)
    #expect(!player.isStalled)
  }

  @Test func anUnfinishedSeekIsNoPlaying() throws {
    let (player, engine, _) = try makePlaying()
    engine.isPlaybackLikelyToKeepUp = true
    engine.seekResult = nil
    player.seek(to: 60)
    engine.completeSeeks(false)
    engine.currentTime = 60
    engine.isPlaybackLikelyToKeepUp = false
    player.transition(.avPlayerWaiting)
    #expect(!player.isStalled)
  }

  @Test func aSeekWhilePausedIsNoPlaying() throws {
    let (player, engine, _) = try makePlaying()
    player.pause()
    player.transition(.avPlayerPaused(hasAsset: true))
    engine.isPlaybackLikelyToKeepUp = true
    player.seek(to: 60)
    player.play()
    engine.currentTime = 60
    engine.isPlaybackLikelyToKeepUp = false
    player.transition(.avPlayerWaiting)
    #expect(!player.isStalled)
  }

  @Test func aRefillWhileNotPlayingIsNoPlaying() throws {
    let (player, engine, _) = try makePlaying()
    player.pause()
    player.transition(.avPlayerPaused(hasAsset: true))
    player.seek(to: 60)
    engine.isPlaybackLikelyToKeepUp = true
    engine.emit(.likelyToKeepUp(true))
    player.play()
    engine.currentTime = 60
    engine.isPlaybackLikelyToKeepUp = false
    player.transition(.avPlayerWaiting)
    #expect(!player.isStalled)
  }

  @Test func aSeekDuringAStallClearsTheStallLine() throws {
    let (player, engine, _) = try makePlaying()
    engine.currentTime = 10
    engine.isPlaybackLikelyToKeepUp = false
    player.transition(.avPlayerWaiting)
    let renders = engine.nowPlayingRenderCount
    engine.seekResult = nil
    player.seek(to: 60)
    #expect(!player.isStalled)
    #expect(engine.nowPlayingRenderCount > renders)
  }

  @Test func aReconnectsBufferingIsNoStall() throws {
    let (player, engine, _) = try makePlaying()
    engine.currentTime = 10
    player.reloadResolving(startFromCurrentTime: true)
    engine.emit(.itemPrepared(likelyToKeepUp: false))
    player.transition(.avPlayerWaiting)
    #expect(engine.hasItem)
    #expect(!player.isStalled)
  }
}

// Serialized: every test shares makePlayer's "PlayerTests" defaults suite.
@Suite("Player - review regressions", .serialized)
@MainActor
struct PlayerReviewRegressionTests {
  @Test func aRestartFromAnErrorDuringTheStartSeekKeepsTheStart() async throws {
    UserDefaults(suiteName: "PlayerTests")!.removePersistentDomain(forName: "PlayerTests")
    let engine = MockPlayerEngine()
    let player = makePlayer(engine: engine)
    try player.setQueue([Track(id: "t1", src: "https://example.com/a.mp3", title: "T")], startPositionMs: 25000)
    engine.seekResult = nil
    engine.emit(.itemPrepared(likelyToKeepUp: true))
    // The failed item's own time.
    engine.resumePosition = 0
    engine.emit(.unplayable)
    #expect(player.state == .error)
    let saved = await PlaybackPersistence(defaults: UserDefaults(suiteName: "PlayerTests")!) { nil }.load()
    #expect(saved?.positionMs == 25000)

    player.play()
    engine.emit(.itemPrepared(likelyToKeepUp: true))

    #expect(engine.seekCalls == [25, 25])
  }

  @Test func aSeekInAnErrorDuringTheStartSeekReplacesTheStart() throws {
    let engine = MockPlayerEngine()
    let player = makePlayer(engine: engine)
    try player.setQueue([Track(id: "t1", src: "https://example.com/a.mp3", title: "T")], startPositionMs: 25000)
    engine.seekResult = nil
    engine.emit(.itemPrepared(likelyToKeepUp: true))
    engine.emit(.failed(nil, httpStatusCode: 404))
    #expect(player.state == .error)

    player.seek(to: 40)
    player.seek(by: 5)
    engine.completeSeeks(false)
    player.play()
    engine.emit(.itemPrepared(likelyToKeepUp: true))

    #expect(engine.seekCalls == [25, 45])
  }

  @Test func aSeekInAnErrorIsWhereThePlayResumes() throws {
    let (player, engine, _) = try makePlaying()
    engine.resumePosition = 120
    engine.emit(.failed(nil, httpStatusCode: 404))
    #expect(player.state == .error)

    player.seek(by: -80)
    player.play()
    engine.emit(.itemPrepared(likelyToKeepUp: true))

    #expect(engine.seekCalls == [40])
  }

  @Test func endingWithTheIntentAlreadyOffSavesPositionZero() async throws {
    UserDefaults(suiteName: "PlayerTests")!.removePersistentDomain(forName: "PlayerTests")
    let (player, engine, _) = try makePlaying()
    engine.currentTime = 300
    engine.duration = 300
    player.pause()
    // An end-of-track sleep timer drops the intent while still .playing; without the save on
    // entering .ended, a cold resume seeks to the end and re-ends.
    player.transition(.trackEndedNaturally)
    let saved = await PlaybackPersistence(defaults: UserDefaults(suiteName: "PlayerTests")!) { nil }.load()
    #expect(saved?.positionMs == 0)
  }

  @Test func skippingWhilePausedSavesTheNewTrackAtItsStart() async throws {
    UserDefaults(suiteName: "PlayerTests")!.removePersistentDomain(forName: "PlayerTests")
    let (player, engine, _) = try makePlaying()
    try player.add([Track(id: "t2", src: "https://example.com/b.mp3", title: "B")])
    player.pause()
    // The engine still reports the old item's position until the new item is prepared.
    engine.currentTime = 1800
    player.next()
    let saved = await PlaybackPersistence(defaults: UserDefaults(suiteName: "PlayerTests")!) { nil }.load()
    #expect(saved?.track.id == "t2")
    #expect(saved?.positionMs == 0)
  }

  @Test func aRetryWhilePausedSavesWhereItWas() async throws {
    UserDefaults(suiteName: "PlayerTests")!.removePersistentDomain(forName: "PlayerTests")
    let (player, engine, _) = try makePlaying()
    player.pause()
    engine.currentTime = 120
    engine.resumePosition = 120
    // The reload holds its resume position before the loading transition saves the snapshot.
    player.reloadResolving(startFromCurrentTime: true)
    let saved = await PlaybackPersistence(defaults: UserDefaults(suiteName: "PlayerTests")!) { nil }.load()
    #expect(saved?.positionMs == 120_000)
    #expect(player.deferredSeek.target == 120)
  }

  @Test func aSeekWhilePausedSavesWhereItLands() async throws {
    UserDefaults(suiteName: "PlayerTests")!.removePersistentDomain(forName: "PlayerTests")
    let (player, engine, _) = try makePlaying()
    engine.currentTime = 120
    player.pause()
    engine.seekResult = nil
    player.seek(to: 30)
    // A seek inside the buffer lands without any engine event.
    engine.currentTime = 30
    engine.completeSeeks(true)
    let saved = await PlaybackPersistence(defaults: UserDefaults(suiteName: "PlayerTests")!) { nil }.load()
    #expect(saved?.positionMs == 30000)
  }

  @Test func aSeekInAnErrorSavesItsTarget() async throws {
    UserDefaults(suiteName: "PlayerTests")!.removePersistentDomain(forName: "PlayerTests")
    let (player, engine, _) = try makePlaying()
    engine.currentTime = 120
    engine.resumePosition = 120
    engine.emit(.failed(nil, httpStatusCode: 404))
    #expect(player.state == .error)

    player.seek(to: 30)
    let saved = await PlaybackPersistence(defaults: UserDefaults(suiteName: "PlayerTests")!) { nil }.load()
    #expect(saved?.positionMs == 30000)
  }

  @Test func aFailedSkipKeepsTheNewTrackAtItsStart() async throws {
    UserDefaults(suiteName: "PlayerTests")!.removePersistentDomain(forName: "PlayerTests")
    let (player, engine, _) = try makePlaying()
    try player.add([Track(id: "t2", src: "https://example.com/b.mp3", title: "B")])
    engine.currentTime = 1800
    engine.resumePosition = 1800
    player.next()
    // The failed load leaves the previous item, and its position, in the engine.
    engine.emit(.unplayable)
    #expect(player.state == .error)
    let saved = await PlaybackPersistence(defaults: UserDefaults(suiteName: "PlayerTests")!) { nil }.load()
    #expect(saved?.track.id == "t2")
    #expect(saved?.positionMs == 0)

    player.play()
    #expect(player.state == .loading)
    #expect(player.deferredSeek.target == nil)
  }

  @Test func aStartPositionIsSavedWithTheTrackChange() async throws {
    UserDefaults(suiteName: "PlayerTests")!.removePersistentDomain(forName: "PlayerTests")
    let player = makePlayer()
    try player.setQueue([Track(id: "t1", src: "https://example.com/a.mp3", title: "A")], startPositionMs: 30000)
    let saved = await PlaybackPersistence(defaults: UserDefaults(suiteName: "PlayerTests")!) { nil }.load()
    #expect(saved?.positionMs == 30000)
    #expect(player.deferredSeek.target == 30)
  }

  @Test func playOnATrackWithoutASourceFailsInsteadOfReloading() throws {
    let (player, engine, _) = try makePlaying()
    try player.setQueue([Track(id: "t2", path: "/no-source", src: nil, title: "No source")])
    #expect(player.state == .error)
    let resolves = engine.resolveAndLoadCalls.count

    // The media loader's last URL belongs to the earlier track: play must not reload it.
    player.play()

    #expect(player.state == .error)
    #expect(player.nitroPlaybackError?.code == TrackPlayerError.PlaybackError.invalidSourceUrl("nil").code)
    #expect(engine.resolveAndLoadCalls.count == resolves)
  }

  @Test func anErrorWhilePausedSavesWhereItStopped() async throws {
    UserDefaults(suiteName: "PlayerTests")!.removePersistentDomain(forName: "PlayerTests")
    let (player, engine, _) = try makePlaying()
    player.pause()
    engine.currentTime = 42
    // Nothing plays, so no periodic save runs: the transition alone rewrites the snapshot.
    engine.emit(.failed(nil, httpStatusCode: nil))
    #expect(player.state == .error)
    let saved = await PlaybackPersistence(defaults: UserDefaults(suiteName: "PlayerTests")!) { nil }.load()
    #expect(saved?.positionMs == 42000)
  }

  @Test func playingSavesPeriodically() async throws {
    UserDefaults(suiteName: "PlayerTests")!.removePersistentDomain(forName: "PlayerTests")
    let engine = MockPlayerEngine()
    let player = makePlayer(engine: engine, saveInterval: .milliseconds(10))
    try player.setQueue([Track(id: "t1", src: "https://example.com/a.mp3", title: "T")], playWhenReady: true)
    engine.emit(.itemPrepared(likelyToKeepUp: true))
    player.transition(.avPlayerPlaying)
    engine.currentTime = 7
    let persistence = PlaybackPersistence(defaults: UserDefaults(suiteName: "PlayerTests")!) { nil }
    for _ in 0 ..< 100 where await persistence.load()?.positionMs != 7000 {
      try await Task.sleep(for: .milliseconds(10))
    }
    #expect(await persistence.load()?.positionMs == 7000)
    player.pause()
  }

  @Test func aPersistedSessionResumesWhereItWasSaved() async throws {
    let defaults = UserDefaults(suiteName: "PlayerTests")!
    defaults.removePersistentDomain(forName: "PlayerTests")
    let saved = PersistedPlaybackState(
      track: JsonTrack(from: Track(id: "t1", src: "https://example.com/a.mp3", title: "A")),
      positionMs: 30000, repeatMode: "queue", shuffleEnabled: false, playbackSpeed: 1.5,
      queue: nil, queueIndex: nil,
    )
    PlaybackPersistence(defaults: defaults) { saved }.save()

    let player = makePlayer()
    let session = try #require(await player.persistence.loadSession())
    player.restore(session, queue: nil, playWhenReady: true)
    #expect(player.currentTrack?.id == "t1")
    #expect(player.deferredSeek.target == 30)
    #expect(player.repeatMode == .queue)
    #expect(player.rate == 1.5)
    #expect(player.playWhenReady)
  }

  @Test func aDisabledPersistedTrackIsNotResumed() async {
    let defaults = UserDefaults(suiteName: "PlayerTests")!
    defaults.removePersistentDomain(forName: "PlayerTests")
    let saved = PersistedPlaybackState(
      track: JsonTrack(from: Track(id: "t1", src: "https://example.com/a.mp3", title: "A", disabled: true)),
      positionMs: nil, repeatMode: "off", shuffleEnabled: false, playbackSpeed: 1,
      queue: nil, queueIndex: nil,
    )
    PlaybackPersistence(defaults: defaults) { saved }.save()
    #expect(await makePlayer().persistence.loadSession() == nil)
  }

  @Test func aTrackChangeClearsTheRetryingErrorOfTheTrackItLeaves() async throws {
    let (player, engine, callbacks) = try makeLoading()
    player.setPlayWhenReady(true)
    engine.emit(.loadFailed(URLError(.timedOut)))
    #expect(callbacks.playbackChanges.last?.error != nil)

    try player.setQueue([Track(id: "t2", src: "https://example.com/b.mp3", title: "B")])

    #expect(callbacks.playbackChanges.last?.state == .loading)
    #expect(callbacks.playbackChanges.last?.error == nil)
    player.retry.cancel()
  }

  @Test func skippingAwayFromAnErrorNeverPublishesAnErrorlessError() throws {
    let (player, engine, callbacks) = try makeLoading()
    engine.emit(.unplayable)
    callbacks.playbackChanges.removeAll()
    callbacks.errorEvents.removeAll()
    try player.setQueue([Track(id: "t2", src: "https://example.com/b.mp3", title: "B")])
    #expect(!callbacks.playbackChanges.contains { $0.state == .error })
    #expect(callbacks.errorEvents.count == 1)
  }
}

@Suite("Player - pausing a live stream")
@MainActor
struct PlayerLivePauseTests {
  @Test func aLivePauseClosesTheConnection() throws {
    let (player, engine, _) = try makePlaying(live: true)
    let carriers = engine.carrierCount
    player.pause()
    #expect(engine.carrierCount == carriers + 1)
    #expect(player.state == .paused)
    #expect(player.load?.reloadOnPlay == true)
  }

  /// A skip back from the lock screen while paused, then a play.
  @Test func aPlayAfterALivePauseReconnectsAtTheLiveEdge() throws {
    let (player, engine, _) = try makePlaying(live: true)
    player.pause()
    engine.resumePosition = 120
    player.seek(by: -15)
    player.play()
    #expect(engine.resolveAndLoadCalls.count == 2)
    #expect(player.state == .loading)

    engine.emit(.itemPrepared(likelyToKeepUp: true))
    #expect(engine.seekCalls.isEmpty)
  }

  /// A live HLS stream with a DVR window, playing 2 minutes behind its edge.
  @MainActor private func makePlayingSeekableLive(window: Double = 600) throws -> (Player, MockPlayerEngine) {
    let (player, engine, _) = try makePlaying(live: true)
    engine.liveWindowSeconds = window
    engine.liveEdge = 1000
    engine.currentTime = 880
    engine.resumePosition = 880
    return (player, engine)
  }

  @Test func aSeekableLivePauseKeepsItsPositionAndResumesFromIt() throws {
    let (player, engine) = try makePlayingSeekableLive()
    let plays = engine.startPlaybackCallCount
    player.pause()
    engine.emit(.timeControlStatus(.paused, waitingForNoItem: false))
    #expect(engine.carrierCount == 0)
    #expect(player.state == .paused)
    #expect(player.load?.reloadOnPlay == false)
    #expect(engine.currentTime == 880)

    player.play()
    #expect(engine.resolveAndLoadCalls.count == 1)
    #expect(engine.startPlaybackCallCount == plays + 1)
    #expect(engine.seekCalls.isEmpty)
  }

  @Test func aJumpToTheLiveEdgeWhileASeekableLiveTrackIsPausedSeeksToTheWindowEnd() throws {
    let (player, engine) = try makePlayingSeekableLive()
    player.pause()
    player.seekToLiveEdge()
    #expect(engine.seekCalls == [1000])
    #expect(engine.resolveAndLoadCalls.count == 1)
  }

  @Test func aPausedSeekableLiveItemCapsItsBufferUntilPlay() throws {
    let (player, engine) = try makePlayingSeekableLive()
    engine.forwardBufferCaps.removeAll()
    player.pause()
    #expect(engine.forwardBufferCaps == [Player.pausedLiveBufferSeconds])
    player.play()
    #expect(engine.forwardBufferCaps == [Player.pausedLiveBufferSeconds, nil])
  }

  @Test func aStoppedSeekableLiveItemCapsItsBuffer() throws {
    let (player, engine) = try makePlayingSeekableLive()
    engine.forwardBufferCaps.removeAll()
    player.stop()
    #expect(engine.forwardBufferCaps == [Player.pausedLiveBufferSeconds])
  }

  @Test func aPausedOnDemandItemKeepsItsBuffer() throws {
    let (player, engine, _) = try makePlaying()
    engine.forwardBufferCaps.removeAll()
    player.pause()
    #expect(!engine.forwardBufferCaps.contains { $0 != nil })
  }

  @Test func aSeekableLiveStopKeepsItsItem() throws {
    let (player, engine) = try makePlayingSeekableLive()
    player.stop()
    #expect(engine.carrierCount == 0)
    #expect(player.state == .stopped)
    player.seekToLiveEdge()
    #expect(engine.seekCalls == [1000])
  }

  @Test func aLiveWindowShorterThanAPauseIsWorthClosesLikeAStreamWithNone() throws {
    let (player, engine) = try makePlayingSeekableLive(window: Player.pausableLiveWindowSeconds - 1)
    player.pause()
    #expect(engine.carrierCount == 1)
    #expect(player.load?.reloadOnPlay == true)
  }

  @Test func anOnDemandPauseKeepsTheItem() throws {
    let (player, engine, _) = try makePlaying()
    player.pause()
    engine.emit(.timeControlStatus(.paused, waitingForNoItem: false))
    #expect(engine.carrierCount == 0)
    #expect(player.state == .paused)
    #expect(player.load?.reloadOnPlay == false)
  }

  @Test func aLiveStopClosesTheConnectionWithoutPassingThroughPaused() throws {
    let (player, engine, callbacks) = try makePlaying(live: true)
    let carriers = engine.carrierCount
    callbacks.playbackChanges.removeAll()
    player.stop()
    #expect(engine.carrierCount == carriers + 1)
    #expect(callbacks.playbackChanges.map(\.state) == [.stopped])
    player.play()
    #expect(engine.resolveAndLoadCalls.count == 2)
  }

  @Test func aLiveStreamLoadedWithoutIntentOpensNoConnection() throws {
    let scheduler = ManualSleepTimerScheduler()
    let (player, engine, _) = try makeLoading(live: true, scheduler: scheduler)
    #expect(engine.resolveAndLoadCalls.isEmpty)
    #expect(engine.carrierCount == 0)
    #expect(player.state == .loading)

    scheduler.advance(to: Player.idleLiveParkDelaySeconds)
    #expect(engine.resolveAndLoadCalls.isEmpty)
    #expect(engine.carrierCount == 1)
    #expect(player.state == .paused)
    player.play()
    #expect(engine.resolveAndLoadCalls.count == 1)
  }

  /// A station started from paused as two calls, the way a consumer without `playWhenReady` does.
  @Test func aLiveStreamQueuedThenPlayedFromPausedNeverReportsPaused() throws {
    let scheduler = ManualSleepTimerScheduler()
    let (player, engine, callbacks) = try makePlaying(live: true, scheduler: scheduler)
    player.pause()
    let carriers = engine.carrierCount
    callbacks.playbackChanges.removeAll()

    try player.setQueue([Track(id: "t2", src: "https://example.com/b.mp3", title: "B", live: true)])
    player.play()
    scheduler.advance(to: Player.idleLiveParkDelaySeconds)
    #expect(engine.resolveAndLoadCalls.count == 2)
    #expect(engine.carrierCount == carriers)
    #expect(!callbacks.playbackChanges.contains { $0.state == .paused })
    #expect(player.state == .loading)
  }

  @Test func withNoPlayTheDeferredParkFiresOnTheMainQueue() async throws {
    let (player, engine, _) = try makeLoading(live: true, scheduler: MainQueueSleepTimerScheduler())
    try await Task.sleep(for: .seconds(Player.idleLiveParkDelaySeconds + 0.5))
    #expect(engine.carrierCount == 1)
    #expect(player.state == .paused)
  }

  @Test func aStopDuringTheDeferredParkClosesTheItemAndStaysStopped() throws {
    let scheduler = ManualSleepTimerScheduler()
    let (player, engine, _) = try makeLoading(live: true, scheduler: scheduler)
    player.stop()
    #expect(engine.carrierCount == 1)
    scheduler.advance(to: Player.idleLiveParkDelaySeconds)
    #expect(player.state == .stopped)
    #expect(engine.carrierCount == 1)
  }

  @Test func aPauseDuringTheDeferredParkStillParksAtTheDeadline() throws {
    let scheduler = ManualSleepTimerScheduler()
    let (player, engine, _) = try makeLoading(live: true, scheduler: scheduler)
    player.pause()
    #expect(player.state == .loading)
    scheduler.advance(to: Player.idleLiveParkDelaySeconds)
    #expect(player.state == .paused)
    #expect(engine.resolveAndLoadCalls.isEmpty)
  }

  @Test func aPlayPauseAndPlayInsideTheDelayIsNotParkedByIt() throws {
    let scheduler = ManualSleepTimerScheduler()
    let (player, engine, _) = try makeLoading(live: true, scheduler: scheduler)
    player.play()
    player.pause()
    player.play()
    let carriers = engine.carrierCount
    scheduler.advance(to: Player.idleLiveParkDelaySeconds)
    #expect(engine.carrierCount == carriers)
    #expect(player.state == .loading)
    #expect(engine.resolveAndLoadCalls.count == 2)
  }

  @Test func aLiveStreamQueuedToPlayConnectsWithoutParking() throws {
    let engine = MockPlayerEngine()
    let player = makePlayer(engine: engine)
    let callbacks = MockPlayerCallbacks()
    player.callbacks = callbacks
    try player.setQueue([Track(id: "t1", src: "https://example.com/a.mp3", title: "T", live: true)], playWhenReady: true)
    #expect(engine.carrierCount == 0)
    #expect(engine.resolveAndLoadCalls.count == 1)
    #expect(!callbacks.playbackChanges.contains { $0.state == .paused })
  }

  @Test func skippingToALiveStreamWhilePausedDoesNotConnect() throws {
    let scheduler = ManualSleepTimerScheduler()
    let (player, engine, _) = try makePlaying(scheduler: scheduler)
    try player.add([Track(id: "t2", src: "https://example.com/b.mp3", title: "B", live: true)])
    player.pause()
    player.next()
    scheduler.advance(to: Player.idleLiveParkDelaySeconds)
    #expect(engine.resolveAndLoadCalls.count == 1)
    #expect(player.state == .paused)
  }

  @Test func aMediaServicesResetWhileParkedDoesNotConnect() throws {
    let scheduler = ManualSleepTimerScheduler()
    let (player, engine, _) = try makePlaying(live: true, scheduler: scheduler)
    player.pause()
    player.mediaServicesWereReset()
    scheduler.advance(to: Player.idleLiveParkDelaySeconds)
    #expect(engine.resolveAndLoadCalls.count == 1)
    #expect(player.state == .paused)
  }

  /// The carrier item has no asset: the AVPlayer reports a pause without one.
  @Test func thePausedStatusOfTheEmptiedPlayerKeepsItPaused() throws {
    let (player, engine, _) = try makePlaying(live: true)
    player.pause()
    engine.emit(.timeControlStatus(.paused, waitingForNoItem: false))
    #expect(player.state == .paused)
  }

  /// The dropped item's first audio, reported after the pause that dropped it.
  @Test func audioReportedAfterTheDropKeepsItPaused() throws {
    let (player, engine, _) = try makePlaying(live: true)
    player.pause()
    engine.emit(.audioDidStart)
    #expect(player.state == .paused)
  }

  @Test func aLivePauseDuringAConnectClosesIt() async throws {
    let (player, engine, clock) = try makeConnecting()
    await clock.run(until: 10_000)
    player.pause()
    await clock.run(until: 200_000)
    #expect(engine.carrierCount == 1)
    #expect(engine.resolveAndLoadCalls.count == 1)
    #expect(player.state == .paused)
  }

  @Test func aLivePauseDuringAStallLeavesNoReconnect() async throws {
    let (player, engine, _, clock) = try makeVirtual()
    player.transition(.avPlayerPlaying)
    await clock.run(until: 10_000)
    player.transition(.avPlayerWaiting)
    #expect(player.retry.stallTask != nil)

    player.pause()
    #expect(player.retry.stallTask == nil)
    #expect(player.retry.pendingTask == nil)
    await clock.run(until: 600_000)
    #expect(engine.resolveAndLoadCalls.count == 1)
    #expect(player.state == .paused)
  }

  @Test func aLivePauseAfterTheRetryGaveUpClosesTheConnection() throws {
    let (player, engine, _) = try makePlaying(live: true)
    player.transition(.errorOccurred(.playbackStalled))
    let carriers = engine.carrierCount
    player.pause()
    #expect(engine.carrierCount == carriers + 1)
    #expect(player.state == .error)
    player.play()
    #expect(engine.resolveAndLoadCalls.count == 2)
  }

  @Test func aJumpToTheLiveEdgeAfterAStopStaysStopped() throws {
    let (player, engine, _) = try makePlaying(live: true)
    player.stop()
    player.seekToLiveEdge()
    player.retryNow()
    #expect(player.state == .stopped)
    #expect(engine.resolveAndLoadCalls.count == 1)
  }

  /// Paused longer than any silence the loop tolerates: the reconnect gets a whole budget.
  @Test func aPlayAfterAPauseLongerThanTheBudgetReconnectsWithoutError() async throws {
    let (player, engine, callbacks, clock) = try makeVirtual()
    player.transition(.avPlayerPlaying)
    await clock.run(until: 10_000)
    player.pause()
    await clock.run(until: 610_000)
    player.play()
    await clock.run(until: 615_000)
    #expect(engine.resolveAndLoadCalls.count == 2)
    #expect(player.state == .loading)
    #expect(callbacks.errorEvents.isEmpty)
  }
}

/// A stopped or ended track plays again only through a reload: an AVPlayer event that lands after
/// the stop or the end must not move it out of that state, or the next play resumes the item left
/// behind.
@Suite("A late AVPlayer event does not cost the next play its reload")
@MainActor
struct LateEngineEventTests {
  enum LateAfterStop: String, CaseIterable, Sendable {
    case liveLatePlayingThenPaused = "live, a late playing then paused status"
    case liveLateFirstAudio = "live, a late first audio"
    case onDemandLateWaitingAfterTheRewind = "on-demand, a late waiting status after the rewind"
    case onDemandLatePlaying = "on-demand, a late playing status"

    var live: Bool {
      switch self {
      case .liveLatePlayingThenPaused, .liveLateFirstAudio: true
      case .onDemandLateWaitingAfterTheRewind, .onDemandLatePlaying: false
      }
    }

    var events: [EngineEvent] {
      switch self {
      case .liveLatePlayingThenPaused:
        [.timeControlStatus(.playing, waitingForNoItem: false), .timeControlStatus(.paused, waitingForNoItem: false)]
      case .liveLateFirstAudio: [.audioDidStart]
      case .onDemandLateWaitingAfterTheRewind: [.timeControlStatus(.waitingToPlayAtSpecifiedRate, waitingForNoItem: false)]
      case .onDemandLatePlaying: [.timeControlStatus(.playing, waitingForNoItem: false)]
      }
    }
  }

  @Test(arguments: LateAfterStop.allCases)
  func aStoppedTrackReloadsOnPlay(_ late: LateAfterStop) throws {
    let (player, engine, _) = try makePlaying(live: late.live)
    player.stop()
    for event in late.events {
      engine.emit(event)
    }
    #expect(player.state == .stopped)
    engine.resolveAndLoadCalls.removeAll()
    player.play()
    #expect(engine.resolveAndLoadCalls.count == 1)
  }

  @Test func anEndedTrackReloadsOnPlayAfterALateWaitingStatus() throws {
    let (player, engine, _) = try makePlaying()
    engine.currentTime = 300
    engine.duration = 300
    engine.emit(.playedToEnd)
    engine.emit(.timeControlStatus(.waitingToPlayAtSpecifiedRate, waitingForNoItem: false))
    #expect(player.state == .ended)
    engine.resolveAndLoadCalls.removeAll()
    player.play()
    #expect(engine.resolveAndLoadCalls.count == 1)
  }

  @Test func aSecondStopThenPlayReloads() throws {
    let (player, engine, _) = try makePlaying(live: true)
    player.stop()
    player.stop()
    engine.resolveAndLoadCalls.removeAll()
    player.play()
    #expect(engine.resolveAndLoadCalls.count == 1)
  }

  /// The stop keeps the on-demand item under observation, rewound to 0: its end, delivered after
  /// the stop, is not the track ending.
  @Test(arguments: [false, true])
  func aLatePlayedToEndAfterAStopLeavesTheQueueAlone(withANextTrack: Bool) throws {
    let (player, engine, callbacks) = try makePlaying()
    if withANextTrack {
      try player.add([Track(id: "t2", src: "https://example.com/b.mp3", title: "B")])
    }
    player.stop()
    let loads = engine.resolveAndLoadCalls.count
    let playbackChanges = callbacks.playbackChanges.count
    let activeTrackChanges = callbacks.activeTrackChanges.count

    engine.emit(.playedToEnd)

    #expect(player.queue.currentIndex == 0)
    #expect(player.state == .stopped)
    #expect(engine.resolveAndLoadCalls.count == loads)
    #expect(callbacks.playbackChanges.count == playbackChanges)
    #expect(callbacks.activeTrackChanges.count == activeTrackChanges)
    #expect(callbacks.queueEndedEvents.isEmpty)
  }

  @Test func aLiveStopPausesBeforeTheCarrierGoesIn() throws {
    let (player, engine, _) = try makePlaying(live: true)
    engine.pauseAndCarrierOrder.removeAll()
    player.stop()
    let pause = try #require(engine.pauseAndCarrierOrder.firstIndex(of: .pause))
    let carrier = try #require(engine.pauseAndCarrierOrder.firstIndex(of: .carrier))
    #expect(pause < carrier)
  }
}
