import Foundation
import os.log

#if canImport(NitroModules)
  import NitroModules
#endif

/// The playback state machine, the queue, retries, the sleep timer and persistence: every
/// decision about loading, seeking and recovering. A `PlayerEngine` (AVPlayerEngine, a mock in
/// tests) carries the decisions out and reports what it observes.
@MainActor
final class Player {
  let logger = Logger(subsystem: "com.audiobrowser", category: "Player")

  // MARK: - Dependencies

  let engine: any PlayerEngine
  private let audioSession: any AudioSessionControlling
  weak var callbacks: PlayerCallbacks?

  let queue = QueueManager()
  let retry: RetryLoop
  let sleepTimerManager: SleepTimerManager
  var deferredSeek = DeferredSeek()
  private let scheduler: any SleepTimerScheduling

  private lazy var progressTimer = PlaybackTimer(
    isActive: { $0 == .loading || $0 == .buffering || $0 == .playing },
  ) { [weak self] in
    guard let self, queue.currentIndex >= 0 else { return }
    let progressEvent = PlaybackProgressUpdatedEvent(
      track: Double(queue.currentIndex),
      position: currentTime,
      duration: duration,
      buffered: bufferedPosition,
    )
    callbacks?.playerDidUpdateProgress(progressEvent)
  }

  private lazy var intervalTimer = PlaybackTimer(
    isActive: { $0 == .playing },
  ) { [weak self] in
    self?.callbacks?.playerDidFirePlaybackInterval()
  }

  // MARK: - State

  private(set) var state: PlaybackState = .none
  private(set) var errorStatus: ErrorStatus = .none

  /// One track's playback session, which automatic retry reloads keep (glossary: Load).
  struct Load: Equatable {
    let id: UInt
    /// The silent primer has run for this load's first failure (ADR 0005).
    var primedNowPlaying = false
    /// One of this load's items is in the engine; until then it reports the previous one's position.
    var itemPrepared = false
    /// A pause parked this load, cancelling its retry or dropping a live item: the next play reloads.
    var reloadOnPlay = false

    mutating func claimNowPlayingPrime() -> Bool {
      guard !primedNowPlaying else { return false }
      primedNowPlaying = true
      return true
    }
  }

  private(set) var load: Load?
  private var loadCount: UInt = 0
  private var reloadCount: UInt = 0
  private var audioTapStream: AudioTapStream = .inactive

  private enum AudioTapStream: Equatable {
    case inactive
    case active(load: UInt, reload: UInt, seek: Int)
  }

  private var desiredAudioTapStream: AudioTapStream {
    switch state {
    case .none, .loading, .stopped, .ended, .error:
      .inactive
    case .ready, .playing, .paused, .buffering:
      .active(load: loadCount, reload: reloadCount, seek: seekCount)
    }
  }

  private func syncAudioTap() {
    let previous = audioTapStream
    let next = desiredAudioTapStream
    guard previous != next else { return }
    audioTapStream = next
    switch (previous, next) {
    case (_, .inactive):
      engine.updateAudioTap(.endSession)
    case (.inactive, .active):
      engine.updateAudioTap(.resumeSession)
    case let (.active(oldLoad, oldReload, _), .active(newLoad, newReload, _)):
      if oldLoad != newLoad || oldReload != newReload {
        engine.updateAudioTap(.endSession)
      } else {
        engine.updateAudioTap(.restartSession)
      }
    }
  }

  /// Starts a Load: a track becoming current, or a restart of this one from a terminal error.
  /// Fresh retry budgets, no pending seek, unproven playback.
  private func beginLoad() {
    cancelIdleLivePark()
    loadCount &+= 1
    load = Load(id: loadCount)
    retry.loadStarted()
    deferredSeek.reset()
    seekInFlight = nil
  }

  /// The play intent captured when the current interruption began; its end resumes only then.
  private var shouldResumeAfterInterruption = false

  /// A non-positive rate, which could never play, is refused and the old value kept. Setting it
  /// never starts or stops playback: speed and play intent are independent, as on Android and web.
  var rate: Float = 1.0 {
    didSet {
      guard rate > 0 else {
        rate = oldValue
        return
      }
      // The intent stays up in .error, over an item the retry gave up on.
      engine.setRate(rate, playing: playWhenReady && state != .error)
      persistence.save()
    }
  }

  private let persistenceDefaults: UserDefaults
  private let persistenceSaveInterval: Duration
  lazy var persistence = PlaybackPersistence(
    defaults: persistenceDefaults, saveInterval: persistenceSaveInterval,
  ) { [unowned self] in
    currentTrack.map {
      PlaybackPersistence.snapshot(
        of: $0, at: queue.currentIndex, state: state, position: currentTime, repeatMode: repeatMode,
        shuffleEnabled: shuffleEnabled, rate: rate,
      )
    }
  }

  /// Whether the engine's item is not this Load's playable one: one loads, or a pause parked the
  /// load. A seek waits for the next item meanwhile.
  private var awaitingItem: Bool {
    state == .loading || load?.reloadOnPlay == true
  }

  /// Whether the engine reports this Load's position: not before one of its items is prepared,
  /// nor while it awaits the next one.
  private var enginePositionIsCurrent: Bool {
    !awaitingItem && load?.itemPrepared == true
  }

  /// Whether the engine's item is one of this Load's, which a reload of an on-demand track keeps
  /// until the next is prepared; a live track's gives way to the now-playing carrier.
  private var engineItemIsCurrent: Bool {
    load?.itemPrepared == true
  }

  /// The current track's position: a pending seek's target, and 0 before the engine reports it.
  var currentTime: Double {
    deferredSeek.target ?? (enginePositionIsCurrent ? engine.currentTime : 0)
  }

  /// The current track's duration, 0 until one of its items is in the engine.
  var duration: Double {
    engineItemIsCurrent ? engine.duration : 0
  }

  /// How far the current track is buffered, 0 until one of its items is in the engine.
  var bufferedPosition: Double {
    engineItemIsCurrent ? engine.bufferedPosition : 0
  }

  private var resumePosition: TimeInterval? {
    deferredSeek.target ?? (enginePositionIsCurrent ? engine.resumePosition : nil)
  }

  /// Where a reload resumes: nowhere after the end, or after a stop whose rewind may not have landed.
  private var reloadPosition: TimeInterval? {
    state == .ended || state == .stopped ? nil : resumePosition
  }

  // MARK: - Track State (for active track changed events)

  private var lastIndex: Int = -1
  private var lastTrack: Track?

  // MARK: - TrackSelectionPlayer and NowPlayingSource

  var tracks: [Track] { queue.tracks }
  var upNextIndices: [Int] { queue.upNextIndices }
  var queueVersion: Int { queue.version }
  var queueSourcePath: String? { queue.queueSourcePath }
  var currentIndex: Int { queue.currentIndex }
  var currentTrack: Track? { queue.currentTrack }
  var nitroPlaybackError: PlaybackError? { errorStatus.nitroError }

  private(set) var repeatModeVersion = 0
  private(set) var shuffleVersion = 0

  var repeatMode: RepeatMode {
    get { queue.repeatMode }
    set {
      repeatModeVersion += 1
      guard queue.repeatMode != newValue else { return }
      queue.repeatMode = newValue
      engine.updateRemoteRepeatMode(newValue)
      // Persisted on each change, or a mode toggled while paused would miss the resume snapshot.
      persistence.save()
      pushSkipAvailability()
      callbacks?.playerDidChangeRepeatMode(
        RepeatModeChangedEvent(repeatMode: newValue),
      )
    }
  }

  var shuffleEnabled: Bool {
    get { queue.shuffleEnabled }
    set {
      shuffleVersion += 1
      guard queue.shuffleEnabled != newValue else { return }
      queue.shuffleEnabled = newValue
      engine.updateRemoteShuffleMode(newValue)
      persistence.save()
      pushSkipAvailability()
      callbacks?.playerDidChangeShuffleEnabled(newValue)
    }
  }

  private func pushSkipAvailability() {
    engine.updateSkipAvailability(canNext: queue.canNext, canPrevious: queue.canPrevious)
  }

  // MARK: - playWhenReady

  private(set) var playWhenReady = false

  /// Whether a car is connected (`CarConnectionTracker`). A connect, or a paused restore landing
  /// while connected, claims the now-playing surfaces for the restored track, so the car's card
  /// offers it.
  var carConnected = false {
    didSet { if carConnected, !oldValue { claimNowPlayingForCar() } }
  }

  private var carClaim = RestoreCarClaim()

  /// Activates the session and renders a burst of silence, which elects the app onto the
  /// now-playing surfaces (docs/adr/0016), then releases it. Never while another app plays audio:
  /// a non-mixable session would interrupt it.
  private func claimNowPlayingForCar() {
    guard carConnected, carClaim.claims, !playWhenReady, !audioSession.isOtherAudioPlaying else { return }
    carClaim.step(.began)
    audioSession.activate(for: self) { [weak self] in
      guard let self else { return }
      guard carClaim.inFlight else {
        // A play since owns the session; anything else cancelled the claim and leaves it idle.
        if !playWhenReady { audioSession.scheduleRelease() }
        return
      }
      engine.reactivateNowPlayingSession()
      engine.primeNowPlaying()
      carClaim.step(.took)
      audioSession.scheduleRelease()
    }
  }

  func setPlayWhenReady(_ newValue: Bool) {
    let changed = newValue != playWhenReady
    playWhenReady = newValue
    if newValue, loopRangePausedAtEnd {
      loopRangePausedAtEnd = false
      armLoopBoundary()
    }
    if newValue { carClaim.step(.played) }
    retry.playIntentChanged(newValue)
    // A play during an interruption owns the intent: a later pause must not be auto-resumed.
    if newValue { shouldResumeAfterInterruption = false }

    // A terminal state or a cancelled retry has no item to play, or one parked at its end: reload,
    // re-resolving a URL that may have expired since. Only .error and a cancelled retry resume where they failed.
    let resumes = state == .error || load?.reloadOnPlay == true
    if newValue, resumes || state.isTerminal {
      reloadResolving(startFromCurrentTime: resumes)
    }
    // While loading, the engine may still hold the previous track's item: a play waits for the new one.
    if !newValue { engine.pause() } else if state != .loading { engine.play() }
    if changed, !newValue { parkIdleLiveStream() }
    if changed, currentTrack?.live == true, liveItemPausable {
      engine.capForwardBuffer(newValue ? nil : Self.pausedLiveBufferSeconds)
    }

    guard changed else { return }
    // A resume can find the state still .buffering (a pause near the end leaves it) or .loading,
    // with no transition to start the watch.
    if newValue, state.awaitsData { retry.startStallWatch() }
    // Left to run, the retry would give up on the dropped intent and surface .error.
    if !newValue, retry.pendingTask != nil { parkForReloadOnPlay() }
    // A pause during the sleep fade ends the timer early, restoring the pre-fade volume.
    if !newValue, sleepTimerManager.isFading { sleepTimerManager.clear() }
    publish()
  }

  static func playingState(playWhenReady: Bool, state: PlaybackState) -> PlayingState {
    PlayingState(
      playing: playWhenReady && ![.error, .ended, .none, .stopped].contains(state),
      buffering: playWhenReady && (state == .loading || state == .buffering),
    )
  }

  var playingState: PlayingState {
    Self.playingState(playWhenReady: playWhenReady, state: state)
  }

  /// Whether a remote toggle pauses rather than plays.
  var remoteIsPlaying: Bool {
    playingState.playing
  }

  var playbackActive: Bool {
    switch state {
    case .none, .stopped, .ended, .error:
      false
    default: true
    }
  }

  // MARK: - Init

  /// - Parameters:
  ///   - persistenceDefaults: Where the resume snapshot is kept.
  ///   - persistenceSaveInterval: How often the snapshot is saved while the play intent is active.
  init(
    engine: any PlayerEngine,
    audioSession: any AudioSessionControlling,
    callbacks: PlayerCallbacks? = nil,
    retry: RetryLoop = RetryLoop(),
    sleepTimerScheduler: any SleepTimerScheduling = MainQueueSleepTimerScheduler(),
    persistenceDefaults: UserDefaults = PlaybackPersistence.standardDefaults,
    persistenceSaveInterval: Duration = .seconds(5),
  ) {
    self.engine = engine
    self.audioSession = audioSession
    self.callbacks = callbacks
    self.retry = retry
    self.scheduler = sleepTimerScheduler
    sleepTimerManager = SleepTimerManager(
      fader: VolumeFader(
        getVolume: { [weak engine] in engine?.volume ?? 1 },
        setVolume: { [weak engine] in engine?.volume = $0 },
        scheduler: sleepTimerScheduler,
      ),
      scheduler: sleepTimerScheduler,
    )
    self.persistenceDefaults = persistenceDefaults
    self.persistenceSaveInterval = persistenceSaveInterval
    engine.onEvent = { [weak self] in self?.engineDidEmit($0) }

    sleepTimerManager.onComplete = { [weak self] in self?.pause() }
    sleepTimerManager.onChanged = { [weak self] in self?.callbacks?.playerDidChangeSleepTimer($0) }

    retry.onError = { [weak self] error in
      guard let self else { return }
      // The deadline can pass with a connect in flight: its item must neither play nor fail
      // under the error.
      engine.cancelLoading()
      engine.stopObservingItem()
      transition(.errorOccurred(error))
    }
    retry.onRetryingError = { [weak self] in self?.reportRetryingError($0) }
    retry.onFailedWithoutIntent = { [weak self] in self?.parkForReloadOnPlay() }
    retry.onRetry = { [weak self] in self?.reloadResolving(startFromCurrentTime: $0, shortStartBuffer: true) }
    // Until the connect's item is prepared, the engine still holds the item it replaces.
    retry.bufferedPosition = { [weak self] in
      guard let self, connectionItemPrepared else { return 0 }
      return engine.bufferedPosition
    }
  }

  /// Shows a failure the retry loop is still working on over the current state: not a
  /// transition, and not a `playerDidError`, which is for terminal errors.
  private func reportRetryingError(_ error: TrackPlayerError.PlaybackError) {
    guard state.carriesAdvisoryError else { return }
    errorStatus = .retrying(error)
    publish()
  }

  // MARK: - Playback State Machine

  func transition(_ event: PlaybackEvent) {
    guard let newState = nextPlaybackState(from: state, on: event) else { return }
    let oldState = state
    errorStatus = errorStatus.after(event: event, from: oldState, to: newState)
    guard newState != oldState else {
      publish()
      syncAudioTap()
      return
    }
    state = newState
    syncAudioTap()
    logger.debug(
      "\(oldState.stringValue, privacy: .public) → \(newState.stringValue, privacy: .public) on \(event.logDescription, privacy: .public)",
    )
    applySideEffects(old: oldState, new: newState)
    publish()
    saveSnapshotWhileNothingPlays()
    // Repeat modes never end the queue (matches web's endsQueue()): a repeat-track pause at the
    // track boundary (e.g. the end-of-track sleep timer) must not read as "playlist over".
    if newState == .ended, queue.isLastInPlaybackOrder, repeatMode == .off {
      callbacks?.playerDidEndQueue(
        PlaybackQueueEndedEvent(track: Double(queue.currentIndex), position: engine.currentTime),
      )
    }
  }

  private struct Published: Equatable {
    var state = PlaybackState.none
    var errorStatus = ErrorStatus.none
    var playWhenReady = false
    var playing = false
    var buffering = false
    var playIntentActive = false
    /// A new Player has nothing to play, and so starts releasable.
    var releasable = true
  }

  private var published = Published()

  /// Emits what changed since the last publish, in order: the play intent, the playing state,
  /// the playback (state and error), the terminal error, the active play intent. The one place
  /// these leave the Player, so each goes out once per change, with the audio-session and
  /// now-playing effects it drives.
  private func publish() {
    hold.step(hasTrack: currentTrack != nil, terminal: state.isTerminal, playWhenReady: playWhenReady)
    let playing = playingState
    let now = Published(
      state: state, errorStatus: errorStatus, playWhenReady: playWhenReady,
      playing: playing.playing, buffering: playing.buffering,
      playIntentActive: playbackActive && playWhenReady,
      releasable: canReleaseAudioSession,
    )
    let old = published
    guard now != old else { return }
    published = now
    if old.releasable, !now.releasable { audioSession.cancelRelease(for: self) }
    let playWhenReadyChanged = now.playWhenReady != old.playWhenReady
    let playingStateChanged = now.playing != old.playing || now.buffering != old.buffering
    let playbackChanged = now.state != old.state || now.errorStatus != old.errorStatus
    if playWhenReadyChanged {
      callbacks?.playerDidChangePlayWhenReady(now.playWhenReady)
    }
    if playingStateChanged {
      callbacks?.playerDidChangePlayingState(playing)
      // Activated on output, not at setup: activating at launch interrupts other apps' audio.
      if playing.playing || playing.buffering {
        audioSession.activate(for: self) { [weak self] in self?.engine.reactivateNowPlayingSession() }
      }
    }
    if playbackChanged {
      callbacks?.playerDidChangePlayback(Playback(state: now.state, error: now.errorStatus.nitroError))
    }
    if playWhenReadyChanged || playbackChanged {
      engine.renderNowPlaying()
    }
    let erred = now.state == .error, wasErred = old.state == .error
    if erred != wasErred || (erred && now.errorStatus != old.errorStatus) {
      callbacks?.playerDidError(PlaybackErrorEvent(error: now.errorStatus.nitroError))
    }
    if now.playIntentActive != old.playIntentActive {
      persistence.playIntentDidChange(active: now.playIntentActive)
    }
    if now.releasable, !old.releasable { audioSession.scheduleRelease() }
  }

  private func applySideEffects(old: PlaybackState, new: PlaybackState) {
    if new == .playing {
      markPlayedIfPlayingThrough()
      retry.playbackBecameAudible()
    } else if old == .playing {
      retry.playbackStoppedBeingAudible()
    }
    // A reload within .loading is no transition: the retry loop watches each connect itself.
    if new == .buffering, playWhenReady {
      retry.startStallWatch()
    } else if old.awaitsData, !new.awaitsData {
      retry.stopStallWatch()
    }

    switch new {
    case .ready:
      engine.applyTimePitchAlgorithm()
      if playWhenReady { engine.play() }
    case .loading:
      engine.applyTimePitchAlgorithm()
    case .ended:
      setPlayWhenReady(false)
    case .error:
      // A stall or a lost connection can fail an item that is still alive: data arriving later
      // must not play it under the error.
      engine.pause()
      retry.cancel()
    default: break
    }

    progressTimer.onPlaybackStateChanged(new)
    intervalTimer.onPlaybackStateChanged(new)
  }

  // MARK: - Player Actions

  func play() {
    setPlayWhenReady(true)
  }

  func pause() {
    setPlayWhenReady(false)
  }

  func togglePlayback() {
    setPlayWhenReady(!playingState.playing)
  }

  func stop() {
    carClaim.step(.stopped)
    // A pending retry would turn the stop into .error, and the next play must start over rather
    // than resume where it failed. Cancelled first, or the lowered intent parks it for a reload.
    retry.cancel()
    shouldResumeAfterInterruption = false
    engine.clearTimedMetadata()
    // Closed here, as dropping the intent would close it on the way to .stopped through .paused.
    // A stop during a deferred park leaves the previous track's item in the engine: closed too.
    let hadLiveConnection = holdsLiveConnection || pendingIdleLivePark != nil
    if hadLiveConnection {
      cancelIdleLivePark()
      // Paused first: a playing AVPlayer can report the carrier as playing after the stop.
      engine.pause()
      closeLiveConnection()
    }
    // Before the transition, whose render the formatter reads the intent from.
    setPlayWhenReady(false)
    transition(.stopped)
    load?.reloadOnPlay = false
    deferredSeek.reset()
    if currentTrack?.live != true {
      seek(to: 0)
    }
  }

  /// The lock screen offers a live stream a stop for its pause: it pauses there, keeping the
  /// session, so another app's audio does not take the controls. JS's `stop()` still stops.
  func stopFromRemote() {
    if currentTrack?.live == true { pause() } else { stop() }
  }

  // MARK: - Audio Session Interruptions

  /// The output route went away (headphones unplugged): pause, and cancel any interruption
  /// resume, so a call ending cannot start the built-in speaker.
  func handleRouteDisconnected() {
    dropInterruptionResume()
    pause()
  }

  /// iOS has already paused the AVPlayer, but that pause is swallowed while the intent holds, so
  /// the paused state is forced here.
  func handleInterruptionBegan() {
    carClaim.step(.interrupted)
    // A nested interruption keeps what the first one captured. `.error` holds the intent with
    // nothing playing: there is nothing to resume.
    shouldResumeAfterInterruption = shouldResumeAfterInterruption || playingState.playing
    pause()
    settlePaused()
  }

  /// The AVPlayer's own pause was swallowed while the intent held, and does not come again.
  private func settlePaused() {
    if playbackActive, state != .loading, state != .paused {
      transition(.avPlayerPaused(hasAsset: engine.hasLoadedAsset))
    }
  }

  /// A terminal state reached during the interruption kept the session for its resume.
  private func dropInterruptionResume() {
    guard shouldResumeAfterInterruption else { return }
    shouldResumeAfterInterruption = false
    publish()
  }

  /// The system refused the session (a call, or a nonmixable activation from the background):
  /// paused, rather than buffering under the intent with nothing to hear.
  func handleAudioSessionActivationFailed() {
    carClaim.step(.refused)
    dropInterruptionResume()
    guard playWhenReady else { return }
    pause()
    settlePaused()
  }

  /// Whether the interruption's end will resume playback, so the session reactivates first.
  var willResumeAfterInterruption: Bool { shouldResumeAfterInterruption }

  func handleInterruptionEnded(shouldResume: Bool) {
    guard shouldResumeAfterInterruption else { return }
    if shouldResume {
      shouldResumeAfterInterruption = false
      play()
    } else {
      dropInterruptionResume()
    }
  }

  private var hold = AudioSessionHold()

  /// Whether nothing needs the audio session: nothing played since playback stopped, ended,
  /// failed for good or the queue emptied, with no interruption to resume from. A pause keeps it:
  /// a released session lets another app's audio resume and take the lock screen, CarPlay and
  /// headset controls.
  var canReleaseAudioSession: Bool {
    !hold.holds(resumingAfterInterruption: shouldResumeAfterInterruption)
  }

  func getPlayback() -> Playback {
    Playback(state: state, error: errorStatus.nitroError)
  }

  /// Applies `false` before `action` and `true` after it; nil leaves the intent alone.
  private func handlePlayWhenReady(_ playWhenReady: Bool?, action: () throws -> Void) rethrows {
    if playWhenReady == false { setPlayWhenReady(false) }
    let outerIntentFollows = playIntentFollows
    playIntentFollows = playWhenReady == true
    defer { playIntentFollows = outerIntentFollows }
    try action()
    if playWhenReady == true { setPlayWhenReady(true) }
  }

  /// The running operation raises the intent once its action is done: a live track it loads
  /// connects for that play rather than park first.
  private var playIntentFollows = false

  private var toPlay: Bool { playWhenReady || playIntentFollows }

  // MARK: - Queue Methods

  private func throwIfInvalid(_ tracks: [Track]) throws {
    if let track = tracks.first(where: { $0.src == nil && $0.path == nil }) {
      throw TrackPlayerError.QueueError.invalidTrack(title: track.title)
    }
  }

  func load(_ track: Track, playWhenReady: Bool? = nil) throws {
    try throwIfInvalid([track])
    handlePlayWhenReady(playWhenReady) {
      if queue.currentIndex == -1 {
        afterQueueMutation(queue.add([track], initialIndex: 0))
      } else {
        do {
          try queue.replace(queue.currentIndex, track)
          afterQueueMutation(.tracksAndCurrent)
        } catch {
          logger.error("load: replace at \(self.queue.currentIndex) failed: \(error)")
        }
      }
    }
  }

  func replace(_ index: Int, _ track: Track) throws {
    try afterQueueMutation(queue.replace(index, track))
  }

  /// Replaces, in place, each track `transform` returns a track for; the current track keeps
  /// playing.
  func replaceEach(_ transform: (Track) -> Track?) {
    afterQueueMutation(queue.replaceEach(transform))
  }

  func setQueue(
    _ newTracks: [Track],
    initialIndex: Int = 0,
    startPositionMs: Double? = nil,
    playWhenReady: Bool? = nil,
    sourcePath: String? = nil,
    loadingOnPlay: Bool = false,
  ) throws {
    try throwIfInvalid(newTracks)
    guard !newTracks.isEmpty else {
      clear()
      return
    }
    handlePlayWhenReady(playWhenReady) {
      afterQueueMutation(
        queue.setQueue(newTracks, initialIndex: initialIndex, sourcePath: sourcePath),
        startingAt: startPositionMs.flatMap { $0 > 0 ? $0 / 1000 : nil },
        loadingOnPlay: loadingOnPlay,
      )
    }
  }

  func add(_ tracks: [Track], initialIndex: Int? = nil, playWhenReady: Bool? = nil) throws {
    try throwIfInvalid(tracks)
    handlePlayWhenReady(playWhenReady) {
      afterQueueMutation(queue.add(tracks, initialIndex: initialIndex ?? 0))
    }
  }

  func add(_ tracks: [Track], at index: Int) throws {
    try throwIfInvalid(tracks)
    try afterQueueMutation(queue.addAt(tracks, at: index))
  }

  func next() {
    let result = queue.next()
    switch result {
    case .trackChanged: handleCurrentTrackChanged()
    case .sameTrackReplay: if playWhenReady { replay() }
    case .noChange: break
    }
  }

  func previous() {
    let result = queue.previous()
    switch result {
    case .trackChanged: handleCurrentTrackChanged()
    case .sameTrackReplay: if playWhenReady { replay() }
    case .noChange: break
    }
  }

  func remove(_ index: Int) throws {
    try afterQueueMutation(queue.remove(index))
  }

  func skipTo(_ index: Int, playWhenReady: Bool? = nil) throws {
    try handlePlayWhenReady(playWhenReady) {
      guard index == queue.currentIndex else {
        try queue.skipTo(index)
        handleCurrentTrackChanged()
        return
      }
      switch Self.skipToCurrent(
        state: state,
        playWhenReady: self.playWhenReady,
        declaredLive: currentTrack?.live == true,
        positionIsCurrent: enginePositionIsCurrent,
        hasLiveWindow: engine.liveWindowSeconds != nil,
        currentTime: engine.currentTime,
        liveEdge: engine.liveEdge,
        offsetFromLive: engine.offsetFromLive,
      ) {
      case .stay:
        break
      case .rejoin:
        rejoinLiveEdge()
      case .joinAtEdge:
        deferredSeek.dropPending()
      case .restart:
        seek(to: 0)
      case .reload:
        // Not where it failed, nor at a seek made since.
        deferredSeek.reset()
        reloadResolving(startFromCurrentTime: false)
      }
    }
  }

  func move(fromIndex: Int, toIndex: Int) throws {
    try afterQueueMutation(queue.move(fromIndex: fromIndex, toIndex: toIndex))
  }

  func removeUpcomingTracks() {
    afterQueueMutation(queue.removeUpcomingTracks())
  }

  func replay() {
    seek(to: 0) { [weak self] succeeded in
      if succeeded { self?.play() }
    }
  }

  /// The one place a settled queue mutation is published: the new track list, then the
  /// current-track change, then next/previous availability.
  /// `loadingOnPlay`: a new current track without play intent loads on its play, as a parked load.
  private func afterQueueMutation(
    _ change: QueueChange, startingAt start: TimeInterval? = nil, loadingOnPlay: Bool = false,
  ) {
    if change.tracks {
      // An emptied queue keeps the last one stored, as Android's does, for a restore after a reset.
      if !queue.tracks.isEmpty {
        persistence.saveQueue(queue.tracks)
        // An edit around the current track moves its index without a track change.
        persistence.save()
      }
      callbacks?.playerDidChangeQueue(queue.tracks)
    }
    if change.currentTrack {
      handleCurrentTrackChanged(startingAt: start, loadingOnPlay: loadingOnPlay)
    } else if change.tracks {
      pushSkipAvailability()
    }
  }

  /// Ends this player for good: stops serving the audio session, then clears. Detached first, so
  /// nothing the clear sets off reaches the session as the served player's.
  func tearDown() {
    audioSession.detach(self)
    clear()
  }

  func clear() {
    afterQueueMutation(queue.clear())
    unload()
    engine.clearNowPlaying()
  }

  // MARK: - Track Loading

  private func trackDidPlayToEnd() {
    guard !loopRangePausedAtEnd else { return }
    if loopBoundaryArmed, let range = loopRange, playWhenReady,
       range.start < currentTime,
       range.end >= currentTime,
       duration <= 0 || range.end >= duration
    {
      loopRangeReachedEnd(range)
      return
    }
    sleepTimerManager.onTrackPlayedToEnd()

    if repeatMode == .track {
      // The end-of-track sleep timer has just cleared the intent: settle in .ended, not replay.
      if playWhenReady {
        replay()
      } else {
        transition(.trackEndedNaturally)
      }
    } else if repeatMode == .queue || !queue.isLastInPlaybackOrder {
      next()
    } else {
      transition(.trackEndedNaturally)
    }
  }

  /// Loads the new current track. `start` is held as the deferred seek, so the ready transition
  /// waits for it (no flash at 0) and the snapshot saved on the way records it.
  func handleCurrentTrackChanged(startingAt start: TimeInterval? = nil, loadingOnPlay: Bool = false) {
    carClaim.step(.currentTrackChanged)
    defer { pushSkipAvailability() }
    clearLoopRange()
    sleepTimerManager.onTrackChanged()

    // Read before the new Load replaces the one it belongs to.
    let lastPosition = currentTime
    engine.cancelLoading()
    beginLoad()
    if let start { deferredSeek.capture(start) }

    // Published by the transition below (.trackLoading, .trackParked, .errorOccurred, or .trackUnloaded).
    errorStatus = .none

    let shouldContinuePlayback = playWhenReady
    engine.nowPlayingTrackChanged()
    if let currentTrack {
      engine.stopObservingItem()
      engine.pause()

      let parkImmediately = loadingOnPlay && !toPlay && currentTrack.src != nil
      if !parkImmediately {
        // Loading first, so the setter does not play the item that is gone.
        transition(.trackLoading)
      }
      setPlayWhenReady(shouldContinuePlayback)

      engine.loadNowPlayingMetadata(for: currentTrack)
      persistence.save()

      if parkImmediately {
        resetPlayedSinceConnect()
        if currentTrack.live == true { engine.replaceItemWithNowPlayingCarrier() }
        parkForReloadOnPlay(event: .trackParked)
      } else if let src = currentTrack.src {
        connect(src: src, track: currentTrack)
      } else {
        logger.error("No src for track \(currentTrack.path ?? currentTrack.title)")
        engine.clearItem()
        transition(.errorOccurred(.invalidSourceUrl("nil")))
      }
    } else {
      unload()
      engine.clearNowPlaying()
    }
    syncAudioTap()

    let eventData = PlaybackActiveTrackChangedEvent(
      lastIndex: lastIndex == -1 ? nil : Double(lastIndex),
      lastTrack: lastTrack,
      lastPosition: lastPosition,
      index: queue.currentIndex == -1 ? nil : Double(queue.currentIndex),
      track: currentTrack,
    )
    callbacks?.playerDidChangeActiveTrack(eventData)
    engine.renderNowPlaying()
    lastTrack = currentTrack
    lastIndex = queue.currentIndex
  }

  /// While nothing plays, no periodic save runs: every transition and every seek rewrites the
  /// snapshot, so it never keeps a position from before a track change or a seek.
  private func saveSnapshotWhileNothingPlays() {
    if !(playbackActive && playWhenReady) { persistence.save() }
  }

  // MARK: - Loop Range

  private(set) var loopRange: LoopRange?
  private var loopBoundaryIdentifier = 0
  private var loopBoundaryArmed = false
  private var seekInFlight: (id: Int, restartingLoop: Bool)?
  private var loopRangePausedAtEnd = false

  func setLoopRange(_ range: LoopRange) throws {
    let message: String? = if range.start < 0 || range.end < 0 {
      "Loop Range positions must not be negative"
    } else if !(range.start < range.end) {
      "Loop Range start must be less than end"
    } else if currentTrack == nil {
      "Loop Range requires an Active Track"
    } else if currentTrack?.live == true {
      "Loop Range is not available for a live Active Track"
    } else {
      nil
    }
    if let message {
      throw NSError(domain: "AudioBrowser", code: 1, userInfo: [NSLocalizedDescriptionKey: message])
    }
    loopRange = range
    armLoopBoundary()
    callbacks?.playerDidChangeLoopRange(LoopRangeChangedEvent(range: range))
  }

  @discardableResult
  func clearLoopRange() -> Bool {
    guard loopRange != nil else { return false }
    loopRange = nil
    loopRangePausedAtEnd = false
    armLoopBoundary()
    callbacks?.playerDidChangeLoopRange(LoopRangeChangedEvent(range: nil))
    return true
  }

  private func armLoopBoundary() {
    loopBoundaryIdentifier += 1
    let end = loopRange.flatMap { range -> Double? in
      guard seekInFlight == nil, !loopRangePausedAtEnd else { return nil }
      let end = duration.isFinite && duration > 0 ? min(range.end, duration) : range.end
      return range.start < end && currentTime < end ? end : nil
    }
    loopBoundaryArmed = end != nil
    engine.setPlaybackBoundary(at: end, identifier: loopBoundaryIdentifier)
  }

  private func loopBoundaryReached(_ identifier: Int) {
    guard identifier == loopBoundaryIdentifier, let range = loopRange, playWhenReady else { return }
    loopRangeReachedEnd(range)
  }

  private func loopRangeReachedEnd(_ range: LoopRange) {
    sleepTimerManager.onTrackPlayedToEnd()
    if playWhenReady {
      restartLoopRange(at: range.start)
    } else {
      loopRangePausedAtEnd = true
      armLoopBoundary()
    }
  }

  private func restartLoopRange(at start: TimeInterval) {
    seekItem(to: start, restartingLoop: true) { _ in }
  }

  // MARK: - Seeking

  /// Seeks the current item. While it awaits the next item, or in .error for the restart, the
  /// target is held until the next item is ready and the ready transition waits for it
  /// (`DeferredSeek`); `completion` then reports false at once. A parked live stream ignores it.
  func seek(to seconds: TimeInterval, completion: @escaping @MainActor (Bool) -> Void = { _ in }) {
    if liveStreamClosed {
      completion(false)
    } else if awaitingItem || state == .error {
      deferredSeek.capture(seconds)
      saveSnapshotWhileNothingPlays()
      completion(false)
    } else if engine.hasItem {
      seekItem(to: seconds, completion: completion)
    } else {
      completion(false)
    }
  }

  func seek(by offset: TimeInterval) {
    if liveStreamClosed {
      return
    } else if awaitingItem || state == .error {
      seek(to: (resumePosition ?? 0) + offset)
    } else if engine.hasItem {
      seek(to: engine.currentTime + offset)
    }
  }

  /// Jumps to the live edge of a track that declares `live`; see ``rejoinLiveEdge()``.
  func seekToLiveEdge() {
    guard currentTrack?.live == true else { return }
    rejoinLiveEdge()
  }

  /// The end of the seekable window when there is one; without one (ICY), or in .error, whose
  /// item's window is stale, it reconnects. No-op for a parked stream, whose next play reconnects
  /// at the edge.
  private func rejoinLiveEdge() {
    guard engine.hasItem, !liveStreamClosed else { return }
    if let edge = engine.liveEdge, state != .error {
      seek(to: edge)
    } else {
      reloadResolving(startFromCurrentTime: false)
    }
  }

  /// What a skip to the current item does.
  enum CurrentItemSkip: Equatable {
    /// Leaves it as it plays.
    case stay
    /// Goes to its live edge; see ``rejoinLiveEdge()``.
    case rejoin
    /// Lets it load to its live edge, dropping a seek made meanwhile.
    case joinAtEdge
    /// Starts it over at 0.
    case restart
    /// Loads it again from the start.
    case reload
  }

  /// A live item, one that declares `live` or, once loaded, has a seekable live window, stays while
  /// it plays within `liveEdgeToleranceSeconds` of its live position, `offsetFromLive` behind the
  /// window's end, or anywhere without a window. Android's `skipsInPlace` keeps the same rule,
  /// measured from Media3's default position, except that here a parked live stream waits for its
  /// next play to reconnect, a rejoin seeks to the window's end, an undeclared item reads as live
  /// only once loaded, and an undeclared progressive stream without a length (ICY) starts over:
  /// Media3 reads it as live, but nothing here tells it from an on-demand file without one.
  nonisolated static func skipToCurrent(
    state: PlaybackState,
    playWhenReady: Bool,
    declaredLive: Bool,
    positionIsCurrent: Bool,
    hasLiveWindow: Bool,
    currentTime: Double,
    liveEdge: Double?,
    offsetFromLive: Double?,
  ) -> CurrentItemSkip {
    if state == .error { return .reload }
    guard declaredLive || positionIsCurrent && hasLiveWindow else { return .restart }
    guard positionIsCurrent else { return .joinAtEdge }
    guard playWhenReady, state == .playing || state == .ready else { return .rejoin }
    guard let liveEdge else { return .stay }
    let behind = liveEdge - (offsetFromLive ?? 0) - currentTime
    return behind < liveEdgeToleranceSeconds ? .stay : .rejoin
  }

  /// A completion arriving after a track change belongs to the old item, and reports false
  /// without touching the new one's deferred seek.
  private func seekItem(
    to seconds: TimeInterval,
    restartingLoop: Bool = false,
    completion: @escaping @MainActor (Bool) -> Void,
  ) {
    loopBoundaryIdentifier += 1
    loopBoundaryArmed = false
    loopRangePausedAtEnd = false
    engine.setPlaybackBoundary(at: nil, identifier: loopBoundaryIdentifier)
    let generation = deferredSeek.generation
    resetPlayedSinceConnect()
    seekCount += 1
    let seek = seekCount
    seekInFlight = (seek, restartingLoop)
    retry.seekStarted()
    syncAudioTap()
    engine.seek(to: seconds) { [weak self] finished in
      guard let self, deferredSeek.generation == generation else {
        completion(false)
        return
      }
      if seekInFlight?.id == seek { seekInFlight = nil }
      // A seek into the buffer may play on with no transition to .playing.
      if finished, seek == seekCount { markPlayedIfPlayingThrough() }
      seekDidLand(finished: finished)
      if finished {
        saveSnapshotWhileNothingPlays()
        if seek == seekCount {
          armLoopBoundary()
          if restartingLoop, playWhenReady, !engine.isPlaying { engine.play() }
        }
      }
      completion(finished)
    }
  }

  /// Issues the deferred seek if one is pending; true when it did, so ready waits for it.
  private func beginDeferredSeek() -> Bool {
    guard let time = deferredSeek.begin() else { return false }
    seekItem(to: time) { _ in }
    return true
  }

  private func seekDidLand(finished: Bool) {
    switch deferredSeek.land(finished: finished) {
    case .done:
      if state == .loading { transition(.loadSeekCompleted) }
    case let .reseek(time):
      seekItem(to: time) { _ in }
    case .none:
      break
    }
  }

  // MARK: - Reloading

  /// Loads the current track again, re-running the media-URL resolver, so a consumer whose
  /// resolver mints short-lived URLs or tokens recovers once they expire. A track without a `src`
  /// fails as an invalid source; with no current track, nothing loads.
  /// - Parameter shortStartBuffer: For the retry loop's reconnects, which would otherwise be silent
  ///   for seconds each: see `PlayerEngine.resolveAndLoad`.
  func reloadResolving(startFromCurrentTime: Bool, shortStartBuffer: Bool = false) {
    guard let track = currentTrack else { return }
    guard let src = track.src else {
      transition(.errorOccurred(.invalidSourceUrl("nil")))
      return
    }
    prepareForReload(resumingAt: startFromCurrentTime ? reloadPosition : nil)
    connect(src: src, track: track, shortStartBuffer: shortStartBuffer)
  }

  private var connectionItemPrepared = false

  private func connect(src: String, track: Track, shortStartBuffer: Bool = false) {
    resetPlayedSinceConnect()
    if track.live == true, !toPlay { return deferIdleLivePark() }
    connectionItemPrepared = false
    retry.connectionStarted()
    engine.resolveAndLoad(src: src, track: track, shortStartBuffer: shortStartBuffer)
  }

  /// The caller's retry: reloads now, resuming where it was, in place of any retry pending. A parked
  /// live stream waits for its play.
  func retryNow() {
    guard !liveStreamClosed || toPlay else { return }
    retry.cancel()
    reloadResolving(startFromCurrentTime: true)
  }

  private func parkForReloadOnPlay(event: PlaybackEvent = .retryCancelled) {
    retry.cancel()
    if let position = reloadPosition { deferredSeek.capture(position) }
    load?.reloadOnPlay = true
    transition(event)
  }

  /// A live stream holds a connection only while it is to play: a paused AVPlayer goes on reading
  /// one, on macOS for as long as it stays paused, and a resume would play what it buffered,
  /// minutes behind the stream. Parked, the next play reconnects at the live edge.
  private func parkIdleLiveStream() {
    guard holdsLiveConnection, !toPlay else { return }
    closeLiveConnection()
    transition(.retryCancelled)
  }

  static let idleLiveParkDelaySeconds: TimeInterval = 1
  /// The window behind its live edge that lets a live item pause in place, as on-demand does (a
  /// DVR window). A shorter one is a stream that can't be rewound: a pause closes it.
  static let pausableLiveWindowSeconds: TimeInterval = 30
  /// A paused live item with a window goes on loading toward its edge at the stream's rate for as
  /// long as it stays paused: capped while paused, so it stops this far ahead of the paused position.
  static let pausedLiveBufferSeconds: TimeInterval = 10

  private var liveItemPausable: Bool {
    (engine.liveWindowSeconds ?? 0) >= Self.pausableLiveWindowSeconds
  }

  private var pendingIdleLivePark: (any SleepTimerJob)?

  /// A live track loaded without play intent opens no connection and stays .loading, so a play
  /// sent as a separate call (`setQueue`, then `play()`) connects with no `paused` between. With
  /// no play after `idleLiveParkDelaySeconds`, it parks.
  private func deferIdleLivePark() {
    retry.cancel()
    engine.cancelLoading()
    load?.reloadOnPlay = true
    cancelIdleLivePark()
    pendingIdleLivePark = scheduler.schedule(after: Self.idleLiveParkDelaySeconds) { [weak self] in
      guard let self else { return }
      pendingIdleLivePark = nil
      engine.replaceItemWithNowPlayingCarrier()
      transition(.retryCancelled)
    }
  }

  private func cancelIdleLivePark() {
    pendingIdleLivePark?.cancel()
    pendingIdleLivePark = nil
  }

  /// A retry that gave up leaves its item in place, connected still: .error holds one too.
  private var holdsLiveConnection: Bool {
    currentTrack?.live == true && !liveItemPausable && (playbackActive || state == .error)
      && load?.reloadOnPlay != true
  }

  /// Parked or stopped: its next play is at the live edge, so a seek has no position to go to.
  private var liveStreamClosed: Bool {
    currentTrack?.live == true && (load?.reloadOnPlay == true || state == .stopped && !liveItemPausable)
  }

  private func closeLiveConnection() {
    retry.cancel()
    engine.cancelLoading()
    engine.replaceItemWithNowPlayingCarrier()
    load?.reloadOnPlay = true
  }

  /// A restart from a terminal error begins a new Load on a new AVPlayer; automatic retries
  /// never get here in .error, since the retry loop keeps the state non-terminal, but get a new
  /// AVPlayer in the same Load when the AVPlayer itself failed. `time`, else the pending target,
  /// is held as the deferred seek before the loading transition saves the snapshot.
  private func prepareForReload(resumingAt time: TimeInterval?) {
    cancelIdleLivePark()
    load?.reloadOnPlay = false
    let target = time ?? deferredSeek.target
    deferredSeek.reset()
    let restart = state == .error
    reloadCount &+= 1
    if restart { beginLoad() }
    if restart || engine.playerFailed {
      engine.clearItem()
      engine.recreate()
    } else {
      engine.cancelLoading()
      engine.stopObservingItem()
      engine.pause()
      // Without a loaded asset the item is already the carrier: a parked stream's.
      if currentTrack?.live == true, engine.hasLoadedAsset { engine.replaceItemWithNowPlayingCarrier() }
    }
    if let target { deferredSeek.capture(target) }
    transition(.trackLoading)
    syncAudioTap()
  }

  private func unload() {
    engine.clearItem()
    transition(.trackUnloaded)
  }

  /// Recovers from a media-services reset: every AVPlayer and session handle is invalid, so a
  /// new player reloads the current track, keeping the play intent, so a live stream reconnects
  /// instead of going silent. An on-demand track resumes where it was, unless it ended, or was
  /// stopped and its rewind may not have landed. Replaces any retry pending. No-op when nothing is
  /// loaded.
  func mediaServicesWereReset() {
    guard let track = currentTrack else { return }
    logger.info("Media services were reset — recreating player and reloading current track")
    retry.cancel()
    if track.live != true, let position = reloadPosition {
      deferredSeek.capture(position)
    }
    engine.clearItem()
    engine.recreate()
    reloadResolving(startFromCurrentTime: false)
  }

  // MARK: - Engine Events

  private func engineDidEmit(_ event: EngineEvent) {
    switch event {
    case let .itemPrepared(likelyToKeepUp):
      load?.itemPrepared = true
      connectionItemPrepared = true
      armLoopBoundary()
      if playWhenReady { engine.play() }
      if !beginDeferredSeek(), likelyToKeepUp { bufferBecameSufficient() }
    case .durationChanged:
      armLoopBoundary()
    case let .loadFailed(error):
      // A failure after the terminal error is the same connection's, reported late.
      guard state != .error else { return }
      primeNowPlayingIfNeeded()
      retry.handleError(error, context: .mediaLoad)
    case .unplayable:
      primeNowPlayingIfNeeded()
      transition(.errorOccurred(.trackWasUnplayable))
    case let .invalidSource(url):
      primeNowPlayingIfNeeded()
      transition(.errorOccurred(.invalidSourceUrl(url)))
    case let .failed(error, httpStatusCode):
      guard state != .error else { return }
      retry.handleError(error, context: .playback, httpStatusCode: httpStatusCode)
    case let .likelyToKeepUp(isLikely):
      // With ios.buffer, AVPlayer stays .playing while it starves: no transition follows a refill.
      markPlayedIfPlayingThrough()
      guard isLikely, engine.hasItem, !beginDeferredSeek() else { return }
      bufferBecameSufficient()
    case let .timeControlStatus(status, waitingForNoItem):
      recoverIfAirPlayStalled(transitioningTo: status, waitingForNoItem: waitingForNoItem)
      timeControlStatusDidChange(status)
    case .audioDidStart:
      if !awaitingItem, playWhenReady { transition(.audioFrameDecoded) }
    case let .playedToEnd(position):
      // A boundary can seek back before the same pass's end notification reaches this actor.
      guard seekInFlight?.restartingLoop != true, !(position > engine.currentTime) else { return }
      itemDidPlayToEnd()
    case let .playbackBoundaryReached(identifier):
      loopBoundaryReached(identifier)
    case .stalled:
      // A nudge only: this also arrives while audio plays, so the stall watch keys on the state.
      if playWhenReady, state != .error { engine.play() }
    case let .timedMetadata(metadata):
      callbacks?.playerDidReceiveTimedMetadata(metadata)
      engine.applyTimedMetadata(metadata)
    }
  }

  /// The item can play through: ready, unless a seek still holds the ready transition.
  private func bufferBecameSufficient() {
    guard engine.hasLoadedAsset, !deferredSeek.defersReady, state != .playing else { return }
    transition(.bufferingSufficient)
  }

  /// While the load awaits its item, a status change belongs to the one it replaces, or to none. A
  /// pause near the end is the end arriving, which `.playedToEnd` handles; one with the play intent
  /// is a buffer or a seek.
  private func timeControlStatusDidChange(_ status: PlayerTimeControlStatus) {
    guard !awaitingItem else { return }
    switch status {
    case .paused:
      let duration = engine.duration
      guard duration <= 0 || engine.currentTime < duration - 0.5 else { return }
      if !engine.hasLoadedAsset {
        if state != .stopped { transition(.avPlayerPaused(hasAsset: false)) }
      } else if state != .error, state != .stopped, !playWhenReady {
        transition(.avPlayerPaused(hasAsset: true))
      }
    case .waitingToPlayAtSpecifiedRate:
      if engine.hasLoadedAsset { transition(.avPlayerWaiting) }
    case .playing:
      transition(.avPlayerPlaying)
    }
  }

  /// A failed load renders no audio, and without it iOS never elects the app onto the
  /// now-playing surfaces (ADR 0005). Once per load: one burst either elects it or never will.
  private func primeNowPlayingIfNeeded() {
    guard playWhenReady, load?.claimNowPlayingPrime() == true else { return }
    engine.primeNowPlaying()
  }

  /// An on-demand item's end is the end, whatever its duration estimate said: a truncated file
  /// stalls instead, which is the stall watch's. A live stream's is a dropped connection, a
  /// failure for the retry loop, since AVPlayer will not play on from an item it has ended.
  private func itemDidPlayToEnd() {
    // stop() keeps an on-demand item under observation: its end can land after the stop.
    guard state != .stopped else { return }
    guard currentTrack?.live == true else { return trackDidPlayToEnd() }
    // The engine stops observing the item it replaces: an end delivered during the load is stale.
    guard state != .loading else { return }
    // AVPlayer pauses an ended item, which the play intent hides: the state would read playing.
    if playWhenReady, retry.isEnabled { transition(.avPlayerWaiting) }
    retry.handleFailure(.liveEnd)
  }

  private var previousTimeControlStatus: PlayerTimeControlStatus?
  private var previousWaitingForNoItem = false

  /// AVPlayer can strand itself in .paused after a `.noItemToPlay` wait over AirPlay while the
  /// intent is to play: play() is re-issued on exactly that transition. Outside the retry loop:
  /// nothing failed, and play() is the whole recovery; an item that is dead fails, and that
  /// failure goes through the loop.
  private func recoverIfAirPlayStalled(transitioningTo current: PlayerTimeControlStatus, waitingForNoItem: Bool) {
    let stalled = AirPlayStallJudgement(
      previous: previousTimeControlStatus,
      current: current,
      previousWaitingReasonWasNoItemToPlay: previousWaitingForNoItem,
      isAirPlay: engine.isAirPlayRoute,
      playWhenReady: playWhenReady && state != .error,
    ).shouldNudge
    previousTimeControlStatus = current
    previousWaitingForNoItem = current == .waitingToPlayAtSpecifiedRate && waitingForNoItem
    if stalled {
      logger.info("AirPlay waiting→paused stall detected — nudging play()")
      engine.play()
    }
  }

  // MARK: - Connectivity

  /// Re-renders the now-playing lines, whose stall line tells offline from buffering, and passes
  /// the change to the retry loop.
  func networkStatusDidChange(isOnline: Bool) {
    engine.renderNowPlaying()
    retry.onlineChanged(isOnline)
  }

  /// How far playback must progress past where it was proven before a buffer dip counts as a
  /// stall: AVPlayer can flip between playing and waiting as playback starts. Android has no grace.
  private static let stallGraceSeconds: TimeInterval = 0.5
  /// How far behind its live position a live item still plays at its live edge.
  private nonisolated static let liveEdgeToleranceSeconds: TimeInterval = 10

  /// The position at which playback since the last connect was proven: nil until then.
  private var playedSinceConnectFrom: TimeInterval?
  private var seekCount = 0

  /// Reads AVPlayer and its buffer live: an event may have been queued before a seek's reset.
  private func markPlayedIfPlayingThrough() {
    guard state == .playing, engine.isPlaying, engine.isPlaybackLikelyToKeepUp else { return }
    playedSinceConnectFrom = engine.currentTime
  }

  /// Call where playback starts over: a seek, a track change, a load, a reconnect.
  private func resetPlayedSinceConnect() {
    let wasStalled = isStalled
    playedSinceConnectFrom = nil
    if wasStalled { engine.renderNowPlaying() }
  }

  /// Playback that had started since the last connect is waiting for data, as on Android: proven
  /// by playing with a buffer likely to keep up.
  var isStalled: Bool {
    guard engine.hasItem, let from = playedSinceConnectFrom else { return false }
    return engine.currentTime > from + Self.stallGraceSeconds && playWhenReady
      && !engine.isPlaybackLikelyToKeepUp
  }

  // MARK: - Resume

  /// Loads a persisted session: its settings, then its queue — `expanded`, the expansion of the
  /// track's contextual path, else the stored queue, else the track alone. `playWhenReady` true
  /// plays it (a cold-start resume); nil keeps the intent, so a paused restore opens no stream.
  /// `restoreRepeatMode` / `restoreShuffle` are false when the caller moved them since setup.
  func restore(
    _ snapshot: PersistedPlaybackState,
    queue expanded: (tracks: [Track], selectedIndex: Int, sourcePath: String)?,
    playWhenReady: Bool?,
    restoreRepeatMode: Bool = true,
    restoreShuffle: Bool = true,
  ) {
    let track = snapshot.track.toNitro()
    logger.info("restore: loading the persisted session")
    // Settings first: `setQueue` builds the shuffle order, and the mode events then precede the
    // queue change, as on Android.
    if restoreRepeatMode {
      repeatMode = RepeatMode(fromString: snapshot.repeatMode) ?? .off
    }
    if restoreShuffle {
      shuffleEnabled = snapshot.shuffleEnabled
    }
    rate = snapshot.playbackSpeed
    let startMs = track.live == true ? nil : snapshot.positionMs
    let stored = snapshot.storedQueue ?? ([track], 0)
    do {
      try setQueue(
        expanded?.tracks ?? stored.tracks,
        initialIndex: expanded?.selectedIndex ?? stored.selectedIndex,
        startPositionMs: startMs,
        playWhenReady: playWhenReady,
        sourcePath: expanded?.sourcePath,
        loadingOnPlay: true,
      )
    } catch {
      logger.error("restore: \(error)")
      return
    }
    carClaim.step(.restored(paused: !self.playWhenReady))
    claimNowPlayingForCar()
  }

  /// Plays what `TrackSelector` resolved a picked track to.
  func execute(_ intent: TrackSelector.PlaybackIntent) {
    do {
      switch intent {
      case let .skipTo(index):
        try skipTo(index, playWhenReady: true)
      case let .setQueue(tracks, startIndex, sourcePath):
        try setQueue(tracks, initialIndex: startIndex, playWhenReady: true, sourcePath: sourcePath)
      case let .loadTrack(track):
        try load(track, playWhenReady: true)
      }
    } catch {
      logger.error("Failed to play the selected track: \(error)")
    }
  }

  // MARK: - Now Playing Preview

  /// Shows `track` on the now-playing surface before it is current, so a tapped track shows at
  /// once while its queue and media resolve.
  func previewNowPlaying(_ track: Track) {
    engine.loadNowPlayingMetadata(for: track)
  }

  /// Puts the current track back over a preview that will not play, or clears the surface when
  /// nothing is current.
  func endNowPlayingPreview() {
    guard let currentTrack else {
      engine.clearNowPlaying()
      return
    }
    engine.loadNowPlayingMetadata(for: currentTrack)
    engine.renderNowPlaying()
  }

  // MARK: - Progress Updates

  func setProgressUpdateInterval(_ interval: TimeInterval?) {
    progressTimer.setInterval(interval)
  }

  func setPlaybackIntervalEnabled(_ enabled: Bool) {
    intervalTimer.setInterval(enabled ? 1 : nil)
  }
}

extension Player: TrackSelectionPlayer, NowPlayingSource {}
