import AVFoundation
import AVKit
import Foundation
import MediaPlayer
import NitroModules
import os.log

/// The shared browser and its player, ready once the browser is configured and the player is
/// set up; CarPlay and Siri wait on it.
@MainActor let playerAndConfiguredBrowser = ReadyValue<(HybridAudioBrowser, Player)> {
  guard let browser = HybridAudioBrowser.shared,
        browser.browserManager.isConfigured,
        let player = browser.player else { return nil }
  return (browser, player)
}

/// Carries a non-Sendable value out of `MainActor.assumeIsolated`. Safe only while the caller
/// blocks until the main-actor work completes.
private struct UncheckedSendableBox<T>: @unchecked Sendable { let value: T }

/// `@unchecked Sendable` because the spec's requirements are nonisolated and Nitro calls them
/// synchronously on the JS thread, so the class can't be `@MainActor`. Isolation is per-property,
/// and the compiler won't say when a new property needs it.
public class HybridAudioBrowser: HybridAudioBrowserSpec, @unchecked Sendable {
  let logger = Logger(subsystem: "com.audiobrowser", category: "AudioBrowser")

  // MARK: - Shared Instance for CarPlay

  private(set) nonisolated(unsafe) weak static var shared: HybridAudioBrowser?

  /// Fires when a new instance becomes `shared` (a JS reload), so CarPlay re-subscribes: its
  /// listeners on the previous instance's emitters would go silent.
  static let instanceChangedEmitter = Emitter<Void>()

  // React Native posts this when a JS reload starts, before the old runtime is destroyed: the
  // earliest sign this instance's JS callbacks go stale (the replacement's `init` drops them only
  // once the new runtime is up). Observed by name, so the library needs no React-Core dependency.
  @MainActor private static let reloadObserver: NSObjectProtocol = NotificationCenter.default.addObserver(
    forName: Notification.Name("RCTTriggerReloadCommandNotification"),
    object: nil,
    queue: .main,
  ) { _ in
    MainActor.assumeIsolated {
      HybridAudioBrowser.shared?.dropStaleJSCallbacks()
    }
  }

  // MARK: - Private Properties

  // Main-confined by convention, not annotation: `deinit` reads it and can't hop. Reach it from
  // `onMainActor` or `@MainActor`.
  var player: Player?
  var engine: AVPlayerEngine?
  let networkMonitor = NetworkMonitor()
  let browserManager = BrowserManager()
  let browseGate = BrowseGate()
  let trackSelector: TrackSelector
  @MainActor private(set) var initialNavigation: Task<Void, Never>?
  /// Cancelled on a JS reload: the controller outlives this instance.
  @MainActor private var audioSessionListeners: [Subscription] = []
  @MainActor lazy var stagedPlayerState = StagedPlayerState(
    currentPlayer: { [weak self] in self?.player },
    onRepeatModeChanged: { [weak self] mode in
      let event = RepeatModeChangedEvent(repeatMode: mode)
      self?.onPlaybackRepeatModeChanged(event)
      self?.repeatModeChangedEmitter.emit(event)
    },
    onPlayWhenReadyChanged: { [weak self] intent in
      self?.onPlaybackPlayWhenReadyChanged(PlaybackPlayWhenReadyChangedEvent(playWhenReady: intent))
    },
  )
  @MainActor let playerOptions = PlayerUpdateOptions()

  @MainActor lazy var navigationError = NavigationErrorState(
    onErrorChanged: { [weak self] in self?.onNavigationError(NavigationErrorEvent(error: $0)) },
    onFormattedChanged: { [weak self] in self?.onFormattedNavigationError($0) },
  )

  // MARK: - Emitters for Native Listeners

  public let favoriteChangedEmitter = Emitter<FavoriteChangedEvent>()
  public let activeTrackChangedEmitter = Emitter<PlaybackActiveTrackChangedEvent>()
  public let queueChangedEmitter = Emitter<[Track]>()
  public let repeatModeChangedEmitter = Emitter<RepeatModeChangedEvent>()
  public let shuffleChangedEmitter = Emitter<Bool>()
  public let externalContentChangedEmitter = Emitter<String>()
  /// Fires when a voice intent starts playback, so CarPlay shows the Now Playing template rather
  /// than the screen Siri was invoked from.
  public let showNowPlayingRequestedEmitter = Emitter<Void>()
  /// Fires after `updateOptions` applies a change, so CarPlay refreshes its now-playing buttons and
  /// Up Next.
  public let playerOptionsChangedEmitter = Emitter<Void>()

  // MARK: - Thread Safety

  /// Runs `work` on the main actor and waits for it; from another thread it blocks on
  /// `DispatchQueue.main.sync`, which is what makes a non-Sendable result safe to return.
  func onMainActor<T>(_ work: @MainActor () throws -> T) rethrows -> T {
    if Thread.isMainThread {
      try MainActor.assumeIsolated { try UncheckedSendableBox(value: work()) }.value
    } else {
      try DispatchQueue.main.sync {
        try MainActor.assumeIsolated { try UncheckedSendableBox(value: work()) }.value
      }
    }
  }

  // MARK: - Browser Properties

  public var path: String? {
    get { onMainActor { browserManager.path } }
    set {
      guard let newPath = newValue else { return }
      navigate(newPath, clearError: false)
    }
  }

  public var tabs: [Track]? {
    get { onMainActor { browserManager.tabs } }
    set { /* browserManager owns the tabs; JS cannot set them */ }
  }

  public var configuration: NativeBrowserConfiguration = .init(
    path: nil, request: nil, requestResolver: nil, browse: nil, browseResolver: nil, media: nil, artwork: nil, nowPlayingArtwork: nil, routes: nil,
    singleTrack: nil, handleTrackLoad: nil,
    androidControllerOfflineError: nil, viewMoreTitle: nil, viewMoreArtwork: nil, carPlayLoadingTitle: nil, resolveAlbumPath: nil,
    formatNavigationError: nil, findTrack: nil,
  ) {
    didSet {
      // Copied on the setter's thread: the Task below outlives this call, and Nitro can reassign
      // `configuration` (a C++ struct holding std::string/std::function) from the JS thread.
      let configuredPath = configuration.path
      onMainActor {
        browserManager.config = BrowserConfig(from: configuration)
        browserManager.clearContent()
        initialNavigation?.cancel()
        initialNavigation = Task {
          let tabs = try? await browserManager.queryTabs()
          guard !Task.isCancelled else { return }
          navigate(configuredPath ?? tabs?.first?.path ?? "/", clearError: true)
        }
      }

      Task { @MainActor in
        playerAndConfiguredBrowser.check()
      }
    }
  }

  private struct Callbacks {
    var onPathChanged: (String) -> Void = { _ in }
    var onContentChanged: (ResolvedTrack?) -> Void = { _ in }
    var onTabsChanged: ([Track]) -> Void = { _ in }
    var onNavigationError: (NavigationErrorEvent) -> Void = { _ in }
    var onFormattedNavigationError: (FormattedNavigationError?) -> Void = { _ in }
    var resolveGate: (NativeGateRequest) -> Promise<Promise<GateDecision>> = HybridAudioBrowser.defaultResolveGate
    var onGate: (GateEvent) -> Void = { _ in }
    var onChapterMetadata: ([ChapterMetadata]) -> Void = { _ in }
    var onTrackMetadata: (TrackMetadata) -> Void = { _ in }
    var onTimedMetadata: (TimedMetadata) -> Void = { _ in }
    var onPlaybackActiveTrackChanged: (PlaybackActiveTrackChangedEvent) -> Void = { _ in }
    var onPlaybackError: (PlaybackErrorEvent) -> Void = { _ in }
    var onPlaybackPlayWhenReadyChanged: (PlaybackPlayWhenReadyChangedEvent) -> Void = { _ in }
    var onPlaybackPlayingState: (PlayingState) -> Void = { _ in }
    var onPlaybackProgressUpdated: (PlaybackProgressUpdatedEvent) -> Void = { _ in }
    var onPlaybackInterval: () -> Void = {}
    var onPlaybackQueueEnded: (PlaybackQueueEndedEvent) -> Void = { _ in }
    var onPlaybackQueueChanged: ([Track]) -> Void = { _ in }
    var onPlaybackRepeatModeChanged: (RepeatModeChangedEvent) -> Void = { _ in }
    var onPlaybackShuffleModeChanged: (Bool) -> Void = { _ in }
    var onSleepTimerChanged: (SleepTimer?) -> Void = { _ in }
    var onPlaybackChanged: (Playback) -> Void = { _ in }
    var onRemoteJumpBackward: (RemoteJumpBackwardEvent) -> Void = { _ in }
    var onRemoteJumpForward: (RemoteJumpForwardEvent) -> Void = { _ in }
    var onRemoteNext: () -> Void = {}
    var onRemotePause: () -> Void = {}
    var onRemotePlay: () -> Void = {}
    var onRemotePlayId: (RemotePlayIdEvent) -> Void = { _ in }
    var onRemotePlaySearch: (RemotePlaySearchEvent) -> Void = { _ in }
    var onRemotePrevious: () -> Void = {}
    var onRemoteSeek: (RemoteSeekEvent) -> Void = { _ in }
    var onRemoteSkip: (RemoteSkipEvent) -> Void = { _ in }
    var onRemoteStop: () -> Void = {}
    var handleRemoteJumpBackward: ((RemoteJumpBackwardEvent) -> Void)?
    var handleRemoteJumpForward: ((RemoteJumpForwardEvent) -> Void)?
    var handleRemoteNext: (() -> Void)?
    var handleRemotePause: (() -> Void)?
    var handleRemotePlay: (() -> Void)?
    var handleRemotePlayId: ((RemotePlayIdEvent) -> Void)?
    var handleRemotePlaySearch: ((RemotePlaySearchEvent) -> Void)?
    var handleRemotePrevious: (() -> Void)?
    var handleRemoteSeek: ((RemoteSeekEvent) -> Void)?
    var handleRemoteSkip: (() -> Void)?
    var handleRemoteStop: (() -> Void)?
    var onOptionsChanged: (Options) -> Void = { _ in }
    var onFavoriteChanged: (FavoriteChangedEvent) -> Void = { _ in }
    var onNowPlayingChanged: (NowPlayingMetadata) -> Void = { _ in }
    var onOnlineChanged: (Bool) -> Void = { _ in }
    var onEqualizerChanged: (EqualizerSettings) -> Void = { _ in }
    var onBatteryWarningPendingChanged: (BatteryWarningPendingChangedEvent) -> Void = { _ in }
    var onBatteryOptimizationStatusChanged: (BatteryOptimizationStatusChangedEvent) -> Void = { _ in }
    var onSystemVolumeChanged: (Double) -> Void = { _ in }
    var onOutputChanged: (Output) -> Void = { _ in }
    var onCarConnectedChanged: (Bool) -> Void = { _ in }
  }

  /// Nitro sets these on the JS thread while the player reads them on main.
  private let callbacks = Locked(Callbacks())

  // MARK: - Browser Callbacks

  public var onPathChanged: (String) -> Void {
    get { callbacks.read(\.onPathChanged) }
    set { callbacks.write { $0.onPathChanged = newValue } }
  }

  public var onContentChanged: (ResolvedTrack?) -> Void {
    get { callbacks.read(\.onContentChanged) }
    set { callbacks.write { $0.onContentChanged = newValue } }
  }

  public var onTabsChanged: ([Track]) -> Void {
    get { callbacks.read(\.onTabsChanged) }
    set { callbacks.write { $0.onTabsChanged = newValue } }
  }

  public var onNavigationError: (NavigationErrorEvent) -> Void {
    get { callbacks.read(\.onNavigationError) }
    set { callbacks.write { $0.onNavigationError = newValue } }
  }

  public var onFormattedNavigationError: (FormattedNavigationError?) -> Void {
    get { callbacks.read(\.onFormattedNavigationError) }
    set { callbacks.write { $0.onFormattedNavigationError = newValue } }
  }

  /// Whether a browse path or search interaction is gated, and with what gate; set by JS. The
  /// outer Promise resolves to JS's Promise, the inner to the decision.
  ///
  /// The default fails closed (`gated: true`). It answers only in the window where the gate is
  /// resolved but JS has not (re)bound its resolver (a JS reload, CarPlay deciding its tabs at
  /// scene connect); serving content there would leak, like the resolver-error path in
  /// `BrowseGate.decide`. Android defaults the same way.
  public var resolveGate: (NativeGateRequest) -> Promise<Promise<GateDecision>> {
    get { callbacks.read(\.resolveGate) }
    set { callbacks.write { $0.resolveGate = newValue } }
  }

  static var defaultResolveGate: (NativeGateRequest) -> Promise<Promise<GateDecision>> {
    { _ in
      Promise.resolved(withResult: Promise.resolved(withResult: GateDecision(gated: true, gate: nil)))
    }
  }

  public var onGate: (GateEvent) -> Void {
    get { callbacks.read(\.onGate) }
    set { callbacks.write { $0.onGate = newValue } }
  }

  // MARK: - Player Callbacks

  public var onChapterMetadata: ([ChapterMetadata]) -> Void {
    get { callbacks.read(\.onChapterMetadata) }
    set { callbacks.write { $0.onChapterMetadata = newValue } }
  }

  public var onTrackMetadata: (TrackMetadata) -> Void {
    get { callbacks.read(\.onTrackMetadata) }
    set { callbacks.write { $0.onTrackMetadata = newValue } }
  }

  public var onTimedMetadata: (TimedMetadata) -> Void {
    get { callbacks.read(\.onTimedMetadata) }
    set { callbacks.write { $0.onTimedMetadata = newValue } }
  }

  public var onPlaybackActiveTrackChanged: (PlaybackActiveTrackChangedEvent) -> Void {
    get { callbacks.read(\.onPlaybackActiveTrackChanged) }
    set { callbacks.write { $0.onPlaybackActiveTrackChanged = newValue } }
  }

  public var onPlaybackError: (PlaybackErrorEvent) -> Void {
    get { callbacks.read(\.onPlaybackError) }
    set { callbacks.write { $0.onPlaybackError = newValue } }
  }

  public var onPlaybackPlayWhenReadyChanged: (PlaybackPlayWhenReadyChangedEvent) -> Void {
    get { callbacks.read(\.onPlaybackPlayWhenReadyChanged) }
    set { callbacks.write { $0.onPlaybackPlayWhenReadyChanged = newValue } }
  }

  public var onPlaybackPlayingState: (PlayingState) -> Void {
    get { callbacks.read(\.onPlaybackPlayingState) }
    set { callbacks.write { $0.onPlaybackPlayingState = newValue } }
  }

  public var onPlaybackProgressUpdated: (PlaybackProgressUpdatedEvent) -> Void {
    get { callbacks.read(\.onPlaybackProgressUpdated) }
    set { callbacks.write { $0.onPlaybackProgressUpdated = newValue } }
  }

  public var onPlaybackInterval: () -> Void {
    get { callbacks.read(\.onPlaybackInterval) }
    set { callbacks.write { $0.onPlaybackInterval = newValue } }
  }

  public var onPlaybackQueueEnded: (PlaybackQueueEndedEvent) -> Void {
    get { callbacks.read(\.onPlaybackQueueEnded) }
    set { callbacks.write { $0.onPlaybackQueueEnded = newValue } }
  }

  public var onPlaybackQueueChanged: ([Track]) -> Void {
    get { callbacks.read(\.onPlaybackQueueChanged) }
    set { callbacks.write { $0.onPlaybackQueueChanged = newValue } }
  }

  public var onPlaybackRepeatModeChanged: (RepeatModeChangedEvent) -> Void {
    get { callbacks.read(\.onPlaybackRepeatModeChanged) }
    set { callbacks.write { $0.onPlaybackRepeatModeChanged = newValue } }
  }

  public var onPlaybackShuffleModeChanged: (Bool) -> Void {
    get { callbacks.read(\.onPlaybackShuffleModeChanged) }
    set { callbacks.write { $0.onPlaybackShuffleModeChanged = newValue } }
  }

  public var onSleepTimerChanged: (SleepTimer?) -> Void {
    get { callbacks.read(\.onSleepTimerChanged) }
    set { callbacks.write { $0.onSleepTimerChanged = newValue } }
  }

  public var onPlaybackChanged: (Playback) -> Void {
    get { callbacks.read(\.onPlaybackChanged) }
    set { callbacks.write { $0.onPlaybackChanged = newValue } }
  }

  // MARK: - Remote Callbacks

  public var onRemoteJumpBackward: (RemoteJumpBackwardEvent) -> Void {
    get { callbacks.read(\.onRemoteJumpBackward) }
    set { callbacks.write { $0.onRemoteJumpBackward = newValue } }
  }

  public var onRemoteJumpForward: (RemoteJumpForwardEvent) -> Void {
    get { callbacks.read(\.onRemoteJumpForward) }
    set { callbacks.write { $0.onRemoteJumpForward = newValue } }
  }

  public var onRemoteNext: () -> Void {
    get { callbacks.read(\.onRemoteNext) }
    set { callbacks.write { $0.onRemoteNext = newValue } }
  }

  public var onRemotePause: () -> Void {
    get { callbacks.read(\.onRemotePause) }
    set { callbacks.write { $0.onRemotePause = newValue } }
  }

  public var onRemotePlay: () -> Void {
    get { callbacks.read(\.onRemotePlay) }
    set { callbacks.write { $0.onRemotePlay = newValue } }
  }

  public var onRemotePlayId: (RemotePlayIdEvent) -> Void {
    get { callbacks.read(\.onRemotePlayId) }
    set { callbacks.write { $0.onRemotePlayId = newValue } }
  }

  public var onRemotePlaySearch: (RemotePlaySearchEvent) -> Void {
    get { callbacks.read(\.onRemotePlaySearch) }
    set { callbacks.write { $0.onRemotePlaySearch = newValue } }
  }

  public var onRemotePrevious: () -> Void {
    get { callbacks.read(\.onRemotePrevious) }
    set { callbacks.write { $0.onRemotePrevious = newValue } }
  }

  public var onRemoteSeek: (RemoteSeekEvent) -> Void {
    get { callbacks.read(\.onRemoteSeek) }
    set { callbacks.write { $0.onRemoteSeek = newValue } }
  }

  public var onRemoteSkip: (RemoteSkipEvent) -> Void {
    get { callbacks.read(\.onRemoteSkip) }
    set { callbacks.write { $0.onRemoteSkip = newValue } }
  }

  public var onRemoteStop: () -> Void {
    get { callbacks.read(\.onRemoteStop) }
    set { callbacks.write { $0.onRemoteStop = newValue } }
  }

  // MARK: - Remote Handlers (optional overrides from JS)

  public var handleRemoteJumpBackward: ((RemoteJumpBackwardEvent) -> Void)? {
    get { callbacks.read(\.handleRemoteJumpBackward) }
    set { callbacks.write { $0.handleRemoteJumpBackward = newValue } }
  }

  public var handleRemoteJumpForward: ((RemoteJumpForwardEvent) -> Void)? {
    get { callbacks.read(\.handleRemoteJumpForward) }
    set { callbacks.write { $0.handleRemoteJumpForward = newValue } }
  }

  public var handleRemoteNext: (() -> Void)? {
    get { callbacks.read(\.handleRemoteNext) }
    set { callbacks.write { $0.handleRemoteNext = newValue } }
  }

  public var handleRemotePause: (() -> Void)? {
    get { callbacks.read(\.handleRemotePause) }
    set { callbacks.write { $0.handleRemotePause = newValue } }
  }

  public var handleRemotePlay: (() -> Void)? {
    get { callbacks.read(\.handleRemotePlay) }
    set { callbacks.write { $0.handleRemotePlay = newValue } }
  }

  public var handleRemotePlayId: ((RemotePlayIdEvent) -> Void)? {
    get { callbacks.read(\.handleRemotePlayId) }
    set { callbacks.write { $0.handleRemotePlayId = newValue } }
  }

  public var handleRemotePlaySearch: ((RemotePlaySearchEvent) -> Void)? {
    get { callbacks.read(\.handleRemotePlaySearch) }
    set { callbacks.write { $0.handleRemotePlaySearch = newValue } }
  }

  public var handleRemotePrevious: (() -> Void)? {
    get { callbacks.read(\.handleRemotePrevious) }
    set { callbacks.write { $0.handleRemotePrevious = newValue } }
  }

  public var handleRemoteSeek: ((RemoteSeekEvent) -> Void)? {
    get { callbacks.read(\.handleRemoteSeek) }
    set { callbacks.write { $0.handleRemoteSeek = newValue } }
  }

  public var handleRemoteSkip: (() -> Void)? {
    get { callbacks.read(\.handleRemoteSkip) }
    set { callbacks.write { $0.handleRemoteSkip = newValue } }
  }

  public var handleRemoteStop: (() -> Void)? {
    get { callbacks.read(\.handleRemoteStop) }
    set { callbacks.write { $0.handleRemoteStop = newValue } }
  }

  // MARK: - Other Callbacks

  public var onOptionsChanged: (Options) -> Void {
    get { callbacks.read(\.onOptionsChanged) }
    set { callbacks.write { $0.onOptionsChanged = newValue } }
  }

  public var onFavoriteChanged: (FavoriteChangedEvent) -> Void {
    get { callbacks.read(\.onFavoriteChanged) }
    set { callbacks.write { $0.onFavoriteChanged = newValue } }
  }

  public var onNowPlayingChanged: (NowPlayingMetadata) -> Void {
    get { callbacks.read(\.onNowPlayingChanged) }
    set { callbacks.write { $0.onNowPlayingChanged = newValue } }
  }

  public var onOnlineChanged: (Bool) -> Void {
    get { callbacks.read(\.onOnlineChanged) }
    set {
      callbacks.write { $0.onOnlineChanged = newValue }
      // A new subscriber hears the current state at once.
      newValue(networkMonitor.isOnline)
    }
  }

  public var onEqualizerChanged: (EqualizerSettings) -> Void {
    get { callbacks.read(\.onEqualizerChanged) }
    set { callbacks.write { $0.onEqualizerChanged = newValue } }
  }

  public var onBatteryWarningPendingChanged: (BatteryWarningPendingChangedEvent) -> Void {
    get { callbacks.read(\.onBatteryWarningPendingChanged) }
    set { callbacks.write { $0.onBatteryWarningPendingChanged = newValue } }
  }

  public var onBatteryOptimizationStatusChanged: (BatteryOptimizationStatusChangedEvent) -> Void {
    get { callbacks.read(\.onBatteryOptimizationStatusChanged) }
    set { callbacks.write { $0.onBatteryOptimizationStatusChanged = newValue } }
  }

  public var onSystemVolumeChanged: (Double) -> Void {
    get { callbacks.read(\.onSystemVolumeChanged) }
    set { callbacks.write { $0.onSystemVolumeChanged = newValue } }
  }

  public var onOutputChanged: (Output) -> Void {
    get { callbacks.read(\.onOutputChanged) }
    set { callbacks.write { $0.onOutputChanged = newValue } }
  }

  public var onCarConnectedChanged: (Bool) -> Void {
    get { callbacks.read(\.onCarConnectedChanged) }
    set {
      callbacks.write { $0.onCarConnectedChanged = newValue }
      // A new subscriber hears the current state at once: the scene may have connected before
      // this JS runtime subscribed.
      newValue(HybridAudioBrowser.carPlayConnected)
    }
  }

  // MARK: - Initialization

  override public init() {
    trackSelector = TrackSelector(browserManager: browserManager)
    super.init()

    // Stops the previous instance's player (a JS reload) so two streams never play at once.
    onMainActor {
      // Statics are lazy: touching the observer installs it from the first instance on.
      _ = HybridAudioBrowser.reloadObserver
      HybridAudioBrowser.shared?.destroyPlayer()
      HybridAudioBrowser.shared?.dropStaleJSCallbacks()
      HybridAudioBrowser.shared = self
      audioSessionListeners = [
        AudioSessionController.shared.outputChanged.subscribe { [weak self] in self?.onOutputChanged($0) },
        AudioSessionController.shared.routeChanged.subscribeOnMain { HybridAudioBrowser.carConnection.output = $0 },
        AudioSessionController.shared.volumeChanged.subscribe { [weak self] in self?.onSystemVolumeChanged($0) },
      ]
      HybridAudioBrowser.carConnection.output = AudioSessionController.currentOutput?.type
      // Registered whether or not JS subscribes: the player needs it too.
      networkMonitor.changed.addListener { [weak self] isOnline in
        guard let self else { return }
        MainActor.assumeIsolated {
          self.onOnlineChanged(isOnline)
          self.player?.networkStatusDidChange(isOnline: isOnline)
        }
      }
      browseGate.resolve = { [weak self] request in
        guard let self else { throw CancellationError() }
        return try await resolveGate(request).awaitNested(timeout: callbackFallbackTimeout)
      }
      // Unconditional: `shared` is weak, so after a reload the old instance may be gone while
      // CarPlay is still subscribed to its emitters.
      HybridAudioBrowser.instanceChangedEmitter.emit(())
    }
    forwardBrowserEventsToJS()
  }

  @MainActor private(set) var didDropJSCallbacks = false

  /// Runs `setupPlayer` calls one at a time, in call order.
  let setupTurns = SerialTurns()

  /// Drops every JS callback native code can invoke on its own (browse resolvers,
  /// `handleTrackLoad`, `resolveAlbumPath`, `formatNavigationError`, `resolveGate`, the now-playing
  /// formatter): calling into a dead runtime aborts the process (Nitro throws across a `noexcept`
  /// boundary). Native code still bound here (CarPlay mid-reload) keeps the data-only config, and
  /// `resolveGate` reverts to its fail-closed default. One-shot: the reload notification and the
  /// replacement's `init` both reach the dying instance, and a second strip would re-run the
  /// config setter's cascade.
  @MainActor
  private func dropStaleJSCallbacks() {
    guard !didDropJSCallbacks else { return }
    didDropJSCallbacks = true
    audioSessionListeners = []
    // Assigning `config` marks the browser configured, and a never-configured browser must keep
    // CarPlay and Siri waiting on `playerAndConfiguredBrowser`, not serve them an empty config.
    if browserManager.isConfigured {
      browserManager.config = browserManager.config.strippingJSCallbacks()
    }
    resolveGate = Self.defaultResolveGate
    engine?.nowPlayingUpdater.formatter = nil
  }

  deinit {
    // Safety net: the AVPlayer must not outlive this instance. `self` can't reach the main actor
    // from here, so the teardown captures what it releases.
    let player = self.player, engine = self.engine
    let tearDown: @Sendable () -> Void = { MainActor.assumeIsolated { Self.destroy(player, engine) } }
    if Thread.isMainThread { tearDown() } else { DispatchQueue.main.async(execute: tearDown) }
  }

  /// Stops the player and releases its media stack; the AVPlayer and the now-playing session
  /// otherwise outlive a dropped reference.
  @MainActor
  func destroyPlayer() {
    Self.destroy(player, engine)
  }

  @MainActor
  private static func destroy(_ player: Player?, _ engine: AVPlayerEngine?) {
    player?.tearDown()
    engine?.destroy()
  }

  // Only the browser's events: the bridge's own events call JS where they are emitted, and their
  // emitters serve native listeners (CarPlay).
  private func forwardBrowserEventsToJS() {
    browserManager.pathChanged.addListener { [weak self] in self?.onPathChanged($0) }
    browserManager.tabsChanged.addListener { [weak self] in self?.onTabsChanged($0) }
    browserManager.contentChanged.addListener { [weak self] in self?.onContentChanged($0) }
  }
}

// MARK: - Autolinking Alias

// Nitro autolinking expects a class named `AudioBrowser`.
public typealias AudioBrowser = HybridAudioBrowser
