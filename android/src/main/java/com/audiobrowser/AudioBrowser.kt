package com.audiobrowser

import android.app.ActivityManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.ServiceConnection
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import androidx.annotation.Keep
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.ProcessLifecycleOwner
import androidx.media3.session.MediaBrowser
import com.audiobrowser.browser.BrowseGate
import com.audiobrowser.browser.BrowserConfig
import com.audiobrowser.browser.BrowserManager
import com.audiobrowser.browser.CallbackException
import com.audiobrowser.browser.ContentNotFoundException
import com.audiobrowser.browser.DisabledOnLinkedPageException
import com.audiobrowser.browser.GateOutcome
import com.audiobrowser.browser.HttpStatusException
import com.audiobrowser.browser.NetworkException
import com.audiobrowser.browser.RestoreExpansion
import com.audiobrowser.browser.flattenedChildren
import com.audiobrowser.browser.handleTrackLoad
import com.audiobrowser.browser.resolveMediaUrl
import com.audiobrowser.extension.clampedVolume
import com.audiobrowser.extension.indexOfTappedTrack
import com.audiobrowser.extension.msToSeconds
import com.audiobrowser.extension.toQueueIndex
import com.audiobrowser.model.PlayerSetupOptions
import com.audiobrowser.model.PlayerUpdateOptions
import com.audiobrowser.player.PlaybackRestore
import com.audiobrowser.player.PlaybackStateStore
import com.audiobrowser.player.Player
import com.audiobrowser.player.RegistrationTimeouts
import com.audiobrowser.util.BatteryOptimizationHelper
import com.audiobrowser.util.BatteryWarningStore
import com.audiobrowser.util.BrowserPathHelper
import com.audiobrowser.util.CarConnectionState
import com.audiobrowser.util.OutputMonitor
import com.audiobrowser.util.OutputSwitcher
import com.audiobrowser.util.SystemVolumeMonitor
import com.audiobrowser.util.awaitNestedOrTimeout
import com.audiobrowser.util.awaitOrTimeout
import com.facebook.proguard.annotations.DoNotStrip
import com.google.common.util.concurrent.ListenableFuture
import com.margelo.nitro.NitroModules
import com.margelo.nitro.audiobrowser.ArtworkRequestConfig
import com.margelo.nitro.audiobrowser.BatteryOptimizationStatus
import com.margelo.nitro.audiobrowser.BatteryOptimizationStatusChangedEvent
import com.margelo.nitro.audiobrowser.BatteryWarningPendingChangedEvent
import com.margelo.nitro.audiobrowser.ChapterMetadata
import com.margelo.nitro.audiobrowser.EqualizerSettings
import com.margelo.nitro.audiobrowser.FailedRequestCount
import com.margelo.nitro.audiobrowser.FavoriteChangedEvent
import com.margelo.nitro.audiobrowser.FindTrackParams
import com.margelo.nitro.audiobrowser.FormatNavigationErrorParams
import com.margelo.nitro.audiobrowser.FormattedNavigationError
import com.margelo.nitro.audiobrowser.Func_std__shared_ptr_Promise_std__shared_ptr_Promise_std__optional_Track______FindTrackParams
import com.margelo.nitro.audiobrowser.Gate
import com.margelo.nitro.audiobrowser.GateDecision
import com.margelo.nitro.audiobrowser.GateEvent
import com.margelo.nitro.audiobrowser.HybridAudioBrowserSpec
import com.margelo.nitro.audiobrowser.MediaRequestConfig
import com.margelo.nitro.audiobrowser.NativeBrowserConfiguration
import com.margelo.nitro.audiobrowser.NativeGateReason
import com.margelo.nitro.audiobrowser.NativeGateRequest
import com.margelo.nitro.audiobrowser.NativeRouteEntry
import com.margelo.nitro.audiobrowser.NativeSetupPlayerOptions
import com.margelo.nitro.audiobrowser.NativeUpdateOptions
import com.margelo.nitro.audiobrowser.NavigationError
import com.margelo.nitro.audiobrowser.NavigationErrorEvent
import com.margelo.nitro.audiobrowser.NavigationErrorType
import com.margelo.nitro.audiobrowser.NowPlayingMetadata
import com.margelo.nitro.audiobrowser.NowPlayingUpdate
import com.margelo.nitro.audiobrowser.Options
import com.margelo.nitro.audiobrowser.Output
import com.margelo.nitro.audiobrowser.Playback
import com.margelo.nitro.audiobrowser.PlaybackActiveTrackChangedEvent
import com.margelo.nitro.audiobrowser.PlaybackError
import com.margelo.nitro.audiobrowser.PlaybackErrorEvent
import com.margelo.nitro.audiobrowser.PlaybackPlayWhenReadyChangedEvent
import com.margelo.nitro.audiobrowser.PlaybackProgressUpdatedEvent
import com.margelo.nitro.audiobrowser.PlaybackQueueEndedEvent
import com.margelo.nitro.audiobrowser.PlaybackState
import com.margelo.nitro.audiobrowser.PlayingState
import com.margelo.nitro.audiobrowser.Progress
import com.margelo.nitro.audiobrowser.RemoteJumpBackwardEvent
import com.margelo.nitro.audiobrowser.RemoteJumpForwardEvent
import com.margelo.nitro.audiobrowser.RemotePlayIdEvent
import com.margelo.nitro.audiobrowser.RemotePlaySearchEvent
import com.margelo.nitro.audiobrowser.RemoteSeekEvent
import com.margelo.nitro.audiobrowser.RemoteSkipEvent
import com.margelo.nitro.audiobrowser.RepeatMode
import com.margelo.nitro.audiobrowser.RepeatModeChangedEvent
import com.margelo.nitro.audiobrowser.ResolvedTrack
import com.margelo.nitro.audiobrowser.SleepTimer
import com.margelo.nitro.audiobrowser.TimedMetadata
import com.margelo.nitro.audiobrowser.Track
import com.margelo.nitro.audiobrowser.TrackMetadata
import com.margelo.nitro.audiobrowser.TransformableRequestConfig
import com.margelo.nitro.core.NullType
import com.margelo.nitro.core.Promise
import java.util.concurrent.TimeUnit
import java.util.concurrent.TimeoutException
import java.util.concurrent.atomic.AtomicReference
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.DelicateCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.isActive
import kotlinx.coroutines.job
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import timber.log.Timber

@Keep
@DoNotStrip
class AudioBrowser : HybridAudioBrowserSpec(), ServiceConnection {

  /**
   * Runs on an explicit JS `dispose()` and, through [disposeCurrent], on runtime teardown, which
   * Nitro itself never reports.
   *
   * The player owner outlives this object, so everything registered in `init` or on wiring is
   * undone here; left alone, the running [Player] calls into a dead JSI runtime and each reload
   * strands a ServiceConnection and lifecycle observer. The teardown is posted to main, where
   * [wireIfNew] and [unwire] write the same state; dispose itself arrives on the JS thread or the
   * teardown callback's thread.
   */
  override fun dispose() {
    current.compareAndSet(this, null)
    systemVolumeMonitor.destroy()
    outputMonitor.destroy()
    // Only when still ours: on a reload the replacement may already own the slot.
    carConnectionTarget.compareAndSet(onCarConnectedChanged, null)

    dropStaleJSCallbacks()

    handler.post {
      owner?.let { owner ->
        // Identity-guarded: both instances share the process's one owner, so a late dispose must
        // not strip the wiring a replacement has already installed.
        if (owner.player.getCallbacks() === callbacks) owner.player.setCallbacks(null)
        if (owner.player.browser === this) {
          owner.player.browser = null
          // It wraps a JS callback from this runtime: left set, every track change throws into the
          // now-playing updater's fallback until the next setup().
          owner.player.nowPlaying.formatter = null
        }
        if (owner.onBatteryWarningPendingChanged === onBatteryWarningPending) {
          owner.onBatteryWarningPendingChanged = null
        }
      }
      owner = null
      // After the player's browser is cleared: a browse in between would leave a load that never
      // runs.
      browserManager.dispose()

      // Dropping the reference disconnects nothing: the controller stays in the session's
      // connected list, holding a binder and a listener.
      mediaBrowserFuture?.let { MediaBrowser.releaseFuture(it) }
      mediaBrowserFuture = null

      serviceBinding.unbind(this)

      ProcessLifecycleOwner.get().lifecycle.removeObserver(lifecycleObserver)
      // Inside this post: run from dispose() after the post, it would drop the teardown itself.
      handler.removeCallbacksAndMessages(null)
      mainScope.cancel()
    }
    super.dispose()
  }

  /**
   * Strips every JS function from the config, at every depth, and reverts [resolveGate]: anything
   * still holding this instance (an in-flight browse, the running player) can invoke them after the
   * runtime is gone. Those paths then degrade like a config that never had callbacks (static
   * layers, default error copy, fail-closed gate) instead of throwing into the error path. The
   * now-playing formatter is cleared in [dispose]. Mirrors iOS `dropStaleJSCallbacks`, where the
   * same invoke is fatal rather than a throw.
   */
  private fun dropStaleJSCallbacks() {
    _configuration = _configuration.strippingJSCallbacks()
    browserManager.config = buildConfig()
    resolveGate = defaultResolveGate
  }

  private val mainScope = MainScope()
  private var navigationJob: Job? = null
  private val handler = Handler(Looper.getMainLooper())
  private val context =
    NitroModules.applicationContext
      ?: throw IllegalStateException("NitroModules.applicationContext is null")

  // MARK: Browser state
  private var isConfigured = false
  private var _configuration =
    NativeBrowserConfiguration(
      path = null,
      request = null,
      requestResolver = null,
      browse = null,
      browseResolver = null,
      media = null,
      artwork = null,
      nowPlayingArtwork = null,
      routes = null,
      singleTrack = null,
      handleTrackLoad = null,
      androidControllerOfflineError = null,
      viewMoreTitle = null,
      viewMoreArtwork = null,
      carPlayLoadingTitle = null,
      resolveAlbumPath = null,
      formatNavigationError = null,
      findTrack = null,
    )

  internal val browserManager =
    BrowserManager().apply {
      setOnPathChanged { path -> onPathChanged(path) }
      setOnContentChanged { content -> onContentChanged(content) }
      setOnTabsChanged { tabs ->
        onTabsChanged(tabs)
        owner?.player?.notifyTabsChanged()
      }
      setOnArtworkRegistriesCleared { owner?.player?.browseArtworkRegistry?.clear() }
      isOnline = { owner?.player?.networkMonitor?.isOnline?.value ?: true }
      setOnPageExpired { path ->
        if (owner?.player?.isSubscribed(path) == true) {
          mainScope.launch { refreshPage(path) }
        }
      }
      setOnPageRefreshed { path -> owner?.player?.notifyPageRefreshed(path) }
    }

  private val systemVolumeMonitor = SystemVolumeMonitor(context)
  private val outputMonitor = OutputMonitor(context)

  // MARK: Player state
  private var updateOptions: PlayerUpdateOptions = PlayerUpdateOptions()
  @Volatile private var optionsSnapshot = updateOptions.toNitro()
  @Volatile private var playerSnapshot = BridgePlayerSnapshot()
  private var mediaBrowserFuture: ListenableFuture<MediaBrowser>? = null
  private var setupOptions: PlayerSetupOptions? = null
  // Written only on main (setup, onServiceConnected, dispose); read on main and, in places,
  // straight from the JS thread, where it may be stale either way: a released owner, or null
  // before setup. Keep writes on main; no read-modify-write.
  @Volatile private var owner: PlayerOwner? = null

  private var ownerScope: CoroutineScope? = null

  private val serviceBinding = ServiceBinding(context)

  // Held rather than inlined so [dispose] can tell its own wiring from a replacement's.
  private val onBatteryWarningPending: (Boolean) -> Unit = { pending ->
    post { onBatteryWarningPendingChanged(BatteryWarningPendingChangedEvent(pending)) }
  }
  // Staged by setup options or by setters called before the player exists; last write wins, and
  // [applySetupState] consumes them.
  private var pendingPlayWhenReady: Boolean? = null
  private var pendingRepeatMode: RepeatMode? = null

  private fun post(block: () -> Unit) = handler.post(block)

  // MARK: Browser callbacks
  override var onPathChanged: (String) -> Unit = {}
  override var onContentChanged: (ResolvedTrack?) -> Unit = {}
  override var onTabsChanged: (Array<Track>) -> Unit = {}
  override var onNavigationError: (NavigationErrorEvent) -> Unit = {}
  override var onFormattedNavigationError: (FormattedNavigationError?) -> Unit = {}

  // MARK: Gate callbacks (native→JS; set from JS, native CALLS them)
  // Denies by default: it is reached only while a resolver is declared but none from a live
  // runtime is bound (before JS assigns one, or after [dispose] reverts it), and an active gate
  // must not serve content in that window.
  override var resolveGate: (request: NativeGateRequest) -> Promise<Promise<GateDecision>> =
    defaultResolveGate
  override var onGate: (event: GateEvent) -> Unit = {}

  // MARK: Player callbacks
  override var onPlaybackChanged: (data: Playback) -> Unit = {}
  override var onRemoteJumpBackward: (RemoteJumpBackwardEvent) -> Unit = {}
  override var onRemoteJumpForward: (RemoteJumpForwardEvent) -> Unit = {}
  override var onRemoteNext: () -> Unit = {}
  override var onRemotePause: () -> Unit = {}
  override var onChapterMetadata: (chapters: Array<ChapterMetadata>) -> Unit = {}
  override var onTrackMetadata: (metadata: TrackMetadata) -> Unit = {}
  override var onTimedMetadata: (metadata: TimedMetadata) -> Unit = {}
  override var onPlaybackActiveTrackChanged: (data: PlaybackActiveTrackChangedEvent) -> Unit = {}
  override var onPlaybackError: (data: PlaybackErrorEvent) -> Unit = {}
  override var onPlaybackPlayWhenReadyChanged: (data: PlaybackPlayWhenReadyChangedEvent) -> Unit =
    {}
  override var onPlaybackPlayingState: (data: PlayingState) -> Unit = {}
  override var onPlaybackProgressUpdated: (data: PlaybackProgressUpdatedEvent) -> Unit = {}
  override var onPlaybackInterval: () -> Unit = {}
  override var onPlaybackQueueEnded: (data: PlaybackQueueEndedEvent) -> Unit = {}
  override var onPlaybackQueueChanged: (queue: Array<Track>) -> Unit = {}
  override var onPlaybackRepeatModeChanged: (data: RepeatModeChangedEvent) -> Unit = {}
  override var onPlaybackShuffleModeChanged: (enabled: Boolean) -> Unit = {}
  override var onRemotePlay: (() -> Unit) = {}
  override var onRemotePlayId: (RemotePlayIdEvent) -> Unit = {}
  override var onRemotePlaySearch: (RemotePlaySearchEvent) -> Unit = {}
  override var onRemotePrevious: () -> Unit = {}
  override var onRemoteSeek: (RemoteSeekEvent) -> Unit = {}
  override var onRemoteSkip: (RemoteSkipEvent) -> Unit = {}
  override var onRemoteStop: () -> Unit = {}
  override var onOptionsChanged: (Options) -> Unit = {}
  override var onFavoriteChanged: (FavoriteChangedEvent) -> Unit = {}
  override var onNowPlayingChanged: (NowPlayingMetadata) -> Unit = {}
  override var onOnlineChanged: (Boolean) -> Unit = {}
  override var onEqualizerChanged: (EqualizerSettings) -> Unit = {}
  override var onSleepTimerChanged: (SleepTimer?) -> Unit = {}
  override var onBatteryWarningPendingChanged: (BatteryWarningPendingChangedEvent) -> Unit = {}
  override var onBatteryOptimizationStatusChanged: (BatteryOptimizationStatusChangedEvent) -> Unit =
    {}
  override var onSystemVolumeChanged: (Double) -> Unit = {}
  override var onOutputChanged: (Output) -> Unit = {}

  // MARK: Remote handlers
  override var handleRemoteJumpBackward: ((RemoteJumpBackwardEvent) -> Unit)? = null
  override var handleRemoteJumpForward: ((RemoteJumpForwardEvent) -> Unit)? = null
  override var handleRemoteNext: (() -> Unit)? = null
  override var handleRemotePause: (() -> Unit)? = null
  override var handleRemotePlay: (() -> Unit)? = null
  override var handleRemotePlayId: ((RemotePlayIdEvent) -> Unit)? = null
  override var handleRemotePlaySearch: ((RemotePlaySearchEvent) -> Unit)? = null
  override var handleRemotePrevious: (() -> Unit)? = null
  override var handleRemoteSeek: ((RemoteSeekEvent) -> Unit)? = null
  override var handleRemoteSkip: (() -> Unit)? = null
  override var handleRemoteStop: (() -> Unit)? = null

  private val lifecycleObserver =
    object : DefaultLifecycleObserver {
      override fun onStart(owner: LifecycleOwner) {
        checkBatteryStatusChange()
      }
    }

  init {
    current.set(this)
    startReadSnapshots()

    // Wires each owner the process builds, whoever builds it, and lets go of one released. Only
    // while this instance is current: one a reload replaced, its dispose still to come, would take
    // the new owner's wiring from the replacement.
    mainScope.launch {
      PlayerOwner.current.collect { next ->
        if (current.get() !== this@AudioBrowser) return@collect
        if (next == null) unwire() else wireIfNew(next)
      }
    }

    launchInScope {
      try {
        Timber.d("Attempting to auto-bind to existing AudioBrowserService from AudioBrowser")
        val intent = Intent(context, Service::class.java)
        val bound = serviceBinding.bind(intent, this@AudioBrowser)
        Timber.d("Auto-bind result: $bound")

        if (!bound) {
          Timber.w("Failed to bind to AudioBrowserService - service may not be running")
        }
      } catch (e: Exception) {
        Timber.e(e, "Failed to auto-bind to AudioBrowserService during initialization")
      }
    }

    // LifecycleRegistry.addObserver asserts the main thread.
    handler.post { ProcessLifecycleOwner.get().lifecycle.addObserver(lifecycleObserver) }

    systemVolumeMonitor.setOnVolumeChanged { volume -> post { onSystemVolumeChanged(volume) } }

    outputMonitor.setOnOutputChanged { output -> post { onOutputChanged(output) } }
    outputMonitor.start()

    startCarConnectionObserver(context, handler)
  }

  // ============================================================================
  // MARK: Browser Configuration
  // ============================================================================

  private fun awaitingFindTrack(
    findTrack:
      Func_std__shared_ptr_Promise_std__shared_ptr_Promise_std__optional_Track______FindTrackParams
  ): suspend (String) -> Track? = { id -> findTrack(FindTrackParams(id)).awaitNestedOrTimeout() }

  internal fun buildConfig(): BrowserConfig {
    return BrowserConfig(
      request = _configuration.request,
      requestResolver = _configuration.requestResolver,
      browse = _configuration.browse,
      browseResolver = _configuration.browseResolver,
      media = _configuration.media,
      artwork = _configuration.artwork,
      nowPlayingArtwork = _configuration.nowPlayingArtwork,
      routes = _configuration.routes,
      singleTrack = _configuration.singleTrack ?: false,
      androidControllerOfflineError = _configuration.androidControllerOfflineError ?: true,
      viewMoreTitle = _configuration.viewMoreTitle,
      viewMoreArtwork = _configuration.viewMoreArtwork,
      findTrack = _configuration.findTrack?.let(::awaitingFindTrack),
    )
  }

  /**
   * The request config for [originalUrl], or null when resolution fails. Blocks: it is called from
   * [com.audiobrowser.player.TransformingDataSource.open] on ExoPlayer's loading thread, never main
   * or JS.
   */
  fun getMediaRequestConfig(originalUrl: String, track: Track): MediaRequestConfig? {
    return try {
      runBlocking { browserManager.resolveMediaUrl(originalUrl, track) }
    } catch (e: Exception) {
      Timber.e(e, "Failed to resolve the media URL: $originalUrl")
      null
    }
  }

  private fun hasValidConfiguration(): Boolean {
    return _configuration.routes?.any { it.path != BrowserManager.SEARCH_ROUTE_PATH } == true
  }

  // Suspends because queryTabs() invokes JS callbacks, which run on the JS thread. Never call it
  // through runBlocking from a Nitro setter: that runs on the JS thread and deadlocks waiting for
  // callbacks that need it.
  private suspend fun getDefaultPath(): String? {
    return try {
      browserManager.config = buildConfig()
      val tabs = browserManager.queryTabs()
      if (tabs.isNotEmpty()) {
        Timber.d("Using first tab as default path: ${tabs[0].path}")
        tabs[0].path
      } else {
        Timber.d("Using root path as default: /")
        "/"
      }
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      Timber.e(e, "Failed to get default path, falling back to /")
      "/"
    }
  }

  // ============================================================================
  // MARK: Browser Properties
  // ============================================================================

  override var path: String?
    get() = browserManager.getPath()
    set(value) {
      if (hasValidConfiguration()) {
        browserManager.config = buildConfig()
        clearNavigationError()

        navigationJob?.cancel()

        navigationJob =
          mainScope.launch {
            val path = value ?: getDefaultPath() ?: return@launch
            try {
              browserManager.navigate(path)
            } catch (e: CancellationException) {
              throw e
            } catch (e: Exception) {
              handleBrowserException(e, path, "setting path: $path")
            }
          }
      }
    }

  override var tabs: Array<Track>?
    get() = browserManager.getTabs()
    set(value) {}

  override var configuration: NativeBrowserConfiguration
    get() = _configuration
    set(value) {
      _configuration = value
      browserManager.config = buildConfig()
      browserManager.clearContentCache()

      // Reaches MediaSession, which asserts the main thread, from this JS-thread setter. Launched,
      // not blocked: what it triggers can wait on JS callbacks, which cannot run while the JS
      // thread waits. Queued on mainScope ahead of navigationJob, so the two stay ordered.
      launchInScope {
        // Here, not in the setter: wireIfNew reads it on main, and must not see it before
        // browserManager.config is set.
        isConfigured = true
        owner?.player?.notifyBrowserConfigurationReady()
      }

      clearNavigationError()

      navigationJob?.cancel()

      navigationJob =
        mainScope.launchConfigurationStart(value.path, browserManager::queryTabs) { path ->
          try {
            browserManager.navigate(path)
          } catch (e: CancellationException) {
            throw e
          } catch (e: Exception) {
            handleBrowserException(e, path, "setting configuration path: $path")
          }
        }
    }

  private var navigationError: NavigationError? = null
  private var formattedNavigationError: FormattedNavigationError? = null

  override fun getNavigationError(): NavigationError? = navigationError

  override fun takeRequestsFailedBeforeRegistration(): Array<FailedRequestCount> =
    RegistrationTimeouts.take()

  override fun getFormattedNavigationError(): FormattedNavigationError? = formattedNavigationError

  /**
   * The display form of [error] at [path]: the app's `formatNavigationError` when configured, else
   * the built-in default. Shared with the Android Auto empty tile so in-app and in-car copy cannot
   * drift (ADR 0001).
   */
  internal suspend fun resolveFormattedError(
    error: NavigationError,
    path: String,
  ): FormattedNavigationError {
    val default = defaultFormattedError(error)
    val formatter = configuration.formatNavigationError ?: return default
    return formattedOrDefault(default) {
      formatter(
          FormatNavigationErrorParams(
            error,
            default,
            path,
            BrowserPathHelper.navigationErrorKind(path),
          )
        )
        .awaitOrTimeout()
    }
  }

  private fun setNavigationError(navError: NavigationError, path: String) {
    navigationError = navError
    onNavigationError(NavigationErrorEvent(navigationError))

    // Without a formatter the field and event land in this turn, so a same-turn
    // getFormattedNavigationError or clearNavigationError cannot race a launch yet to run.
    if (_configuration.formatNavigationError == null) {
      val default = defaultFormattedError(navError)
      formattedNavigationError = default
      onFormattedNavigationError(default)
      return
    }

    mainScope.launch {
      val formatted = resolveFormattedError(navError, path)
      formattedNavigationError = formatted
      onFormattedNavigationError(formatted)
    }
  }

  private fun handleBrowserException(e: Exception, path: String, logContext: String) {
    val navError = navigationErrorFor(e)
    Timber.e(e, "${navError.code} $logContext")
    setNavigationError(navError, path)
  }

  private fun clearNavigationError() {
    if (navigationError != null || formattedNavigationError != null) {
      navigationError = null
      formattedNavigationError = null
      onNavigationError(NavigationErrorEvent(null))
      onFormattedNavigationError(null)
    }
  }

  // ============================================================================
  // MARK: Browser Navigation Methods
  // ============================================================================

  override fun navigatePath(path: String) {
    clearNavigationError()

    navigationJob?.cancel()

    navigationJob =
      mainScope.launch {
        try {
          Timber.d("Navigating to path: $path")
          browserManager.navigate(path)
        } catch (e: CancellationException) {
          throw e
        } catch (e: Exception) {
          handleBrowserException(e, path, "navigating to path: $path")
        }
      }
  }

  override fun navigateTrack(track: Track) {
    // A disabled track never plays, whichever surface delivered it (mirrors iOS
    // TrackSelector.select). Refused before any state changes: an inert tap must not clear an
    // unrelated navigation error or cancel an in-flight navigation.
    if (track.disabled == true) {
      Timber.d("Ignoring selection of disabled track: ${track.title}")
      return
    }

    clearNavigationError()

    navigationJob?.cancel()

    val path = track.path
    val playAlone: suspend () -> Unit = {
      player.load(track)
      player.play()
    }
    navigationJob =
      mainScope.launch {
        try {
          when {
            path != null && BrowserPathHelper.isContextual(path) -> {
              Timber.d("Navigating to contextual track path: $path")

              val parentPath = BrowserPathHelper.stripTrackId(path)
              val trackId = BrowserPathHelper.extractTrackId(path)

              if (trackId != null && parentPath == player.queueSourcePath) {
                val index = player.tracks.indexOfTappedTrack(path, trackId, player.currentIndex)
                if (index >= 0) {
                  Timber.d("Queue already from $parentPath, skipping to index $index")
                  handleTrackLoad(
                    _configuration.handleTrackLoad,
                    track,
                    player.tracks,
                    index.toDouble(),
                    startPosition = null,
                    intercepted = {},
                    defaultBehavior = {
                      player.skipTo(index)
                      player.play()
                    },
                  )
                  return@launch
                }
              }

              val expanded = browserManager.expandQueueFromContextualPath(path)

              if (expanded != null) {
                val (tracks, startIndex) = expanded
                Timber.d(
                  "Loading expanded queue: ${tracks.size} tracks, starting at index $startIndex"
                )
                handleTrackLoad(
                  _configuration.handleTrackLoad,
                  track,
                  tracks,
                  startIndex.toDouble(),
                  startPosition = null,
                  intercepted = {},
                  defaultBehavior = {
                    // The Player itself: this class's overrides block on main, where this runs.
                    player.setQueue(tracks, startIndex, sourcePath = expanded.sourcePath)
                    player.play()
                  },
                )
                return@launch
              } else {
                Timber.w("Queue expansion failed, loading single track")
                handleTrackLoad(
                  _configuration.handleTrackLoad,
                  track,
                  arrayOf(track),
                  0.0,
                  startPosition = null,
                  intercepted = {},
                  defaultBehavior = playAlone,
                )
              }
            }
            path != null -> {
              Timber.d("Navigating to browsable track: $path")
              browserManager.navigate(path)
            }
            track.src != null -> {
              Timber.d("Loading playable track into player: ${track.title}")
              handleTrackLoad(
                _configuration.handleTrackLoad,
                track,
                arrayOf(track),
                0.0,
                startPosition = null,
                intercepted = {},
                defaultBehavior = playAlone,
              )
            }
            else -> {
              throw IllegalArgumentException("Track must have either a 'path' or an 'src' property")
            }
          }
        } catch (e: CancellationException) {
          throw e
        } catch (e: DisabledOnLinkedPageException) {
          Timber.d(e.message)
        } catch (e: Exception) {
          handleBrowserException(e, path ?: track.src ?: "", "navigating to track: ${track.title}")
        }
      }
  }

  override fun search(query: String): Promise<Array<Track>> {
    return promise {
      Timber.d("Searching for: $query")
      // Rejects with the error a browse would raise but leaves the navigation error unset: a failed
      // search must not replace the displayed page's state (mirrors iOS HybridAudioBrowser.search).
      val searchResults =
        try {
          browserManager.search(query)
        } catch (e: CancellationException) {
          throw e
        } catch (e: Exception) {
          Timber.e(e, "Search failed for query: $query")
          throw NavigationErrorException(navigationErrorFor(e))
        }
      // Not `children`: search builds one untitled section (ADR 0010), so `children` is null.
      searchResults.flattenedChildren?.toTypedArray() ?: emptyArray()
    }
  }

  override fun getContent(): ResolvedTrack? {
    return browserManager.getContent()
  }

  override fun notifyContentChanged(path: String) {
    Timber.d("Notifying content changed for path: $path")

    browserManager.invalidateContentCache(path)

    // MediaSession asserts the main thread; this override runs on the JS thread.
    launchInScope { owner?.player?.notifyContentChanged(path) }

    if (browserManager.getPath() == path) {
      refreshContent()
    }
  }

  override fun invalidateAllContent() {
    Timber.d("Invalidating all content")

    browserManager.clearContentCache()

    // MediaSession asserts the main thread; this override runs on the JS thread.
    launchInScope { owner?.player?.invalidateAllContent() }

    mainScope.launch {
      runCatching { browserManager.queryTabs() }
        .onFailure { Timber.e(it, "Re-querying tabs failed") }
    }
    refreshContent()
  }

  /**
   * Reloads the current path. A reload that publishes clears the navigation error; one that fails
   * reports it, unless a later navigation or reload has overtaken it.
   */
  private fun refreshContent() {
    mainScope.launch {
      val path = browserManager.getPath()
      try {
        if (browserManager.refresh()) clearNavigationError()
      } catch (e: CancellationException) {
        throw e
      } catch (e: Exception) {
        handleBrowserException(e, path, "refreshing path: $path")
      }
    }
  }

  override fun setFavorites(favorites: Array<String>) {
    launchCommand {
      val change = browserManager.setFavorites(favorites.toList()) ?: return@launchCommand
      connectedPlayer?.applyFavoriteChange(change)
    }
  }

  // MARK: Gate

  private val gate = BrowseGate()

  override fun setGate(gate: Gate?, resolves: Array<NativeGateReason>) {
    this.gate.set(gate, resolves.toSet())
    // Re-queries every subscribed parent so a connected controller swaps its lists for the gate
    // tile without reconnecting; the content cache stays warm for when the gate clears.
    // MediaSession asserts the main thread; this override runs on the JS thread.
    launchInScope { owner?.player?.invalidateAllContent() }
  }

  override fun clearGate() {
    if (!gate.clear()) return
    // MediaSession asserts the main thread; this override runs on the JS thread.
    launchInScope { owner?.player?.invalidateAllContent() }
  }

  /** [BrowseGate.decide], asking [resolveGate]. */
  suspend fun gateDecision(request: NativeGateRequest): GateOutcome =
    gate.decide(request) { resolveGate(it) }

  /** [BrowseGate.tileChrome]. */
  fun gateTileChrome(): Gate? = gate.tileChrome()

  // MARK: Car connection (Android Auto / Android Automotive)

  override fun isCarConnected(): Boolean = CarConnectionState.connected

  override var onCarConnectedChanged: (Boolean) -> Unit = {}
    set(value) {
      field = value
      carConnectionTarget.set(value)
      // The car may have connected before this runtime subscribed (mirrors iOS).
      value(CarConnectionState.connected)
    }

  // ============================================================================
  // MARK: Player Setup and Options
  // ============================================================================

  override fun setupPlayer(options: NativeSetupPlayerOptions): Promise<Unit> {
    return promise {
      val setup = (setupOptions ?: PlayerSetupOptions()).also { it.update(options) }
      setupOptions = setup
      // Staged to apply together with the engine below, or at service connect. Last write wins
      // against the imperative setters.
      options.options?.let { updateOptions.updateFromBridge(it) }
      optionsSnapshot = updateOptions.toNitro()
      options.repeatMode?.let { pendingRepeatMode = it }
      options.playWhenReady?.let { pendingPlayWhenReady = it }

      // Keeps the service, which holds playback in the foreground, running in this process.
      if (!serviceBinding.bind(Intent(context, Service::class.java), this@AudioBrowser)) {
        throw RuntimeException("Failed to bind to AudioBrowserService")
      }

      val obtained = PlayerOwner.obtain(context)
      if (!wireIfNew(obtained)) {
        obtained.player.applyOptions(updateOptions)
        obtained.player.setup(setup)
        applySetupState(obtained.player)
      }
    }
  }

  override fun updateOptions(options: NativeUpdateOptions) {
    launchCommand {
      updateOptions.updateFromBridge(options)
      optionsSnapshot = updateOptions.toNitro()
      owner?.player?.applyOptions(updateOptions)
    }
  }

  override fun getOptions(): Options = optionsSnapshot

  // ============================================================================
  // MARK: Player Control Methods
  // ============================================================================

  override fun load(track: Track) {
    // Throws without a player, as on iOS: a track asked for and silently dropped hides a mistake.
    // Blocks rather than launching, so a track the player refuses fails this call.
    runBlockingOnMain(Unit) { player.load(track) }
  }

  override fun reset() =
    commandPlayerAsync("reset") { player ->
      player.stop()
      player.clear()
      // clear() while idle emits no engine event, so the state would otherwise stay STOPPED.
      player.setPlaybackState(PlaybackState.NONE)
    }

  override fun play() = commandPlayerAsync("play") { it.play() }

  override fun pause() = commandPlayerAsync("pause") { it.pause() }

  override fun togglePlayback() = commandPlayerAsync("togglePlayback") { it.togglePlayback() }

  override fun stop() = commandPlayerAsync("stop") { it.stop() }

  override fun setPlayWhenReady(playWhenReady: Boolean) = launchCommand {
    owner?.player?.let { it.playWhenReady = playWhenReady }
      ?: run { pendingPlayWhenReady = playWhenReady }
  }

  // On main, with the setup that reads the session and the restore that checks the clear.
  override fun clearPersistedSession() = launchCommand { PlaybackStateStore.clear(context) }

  override fun getPlayWhenReady(): Boolean = playerSnapshot.playWhenReady

  override fun seekTo(position: Double) =
    commandPlayerAsync("seekTo") { player ->
      player.seekTo((position * 1000).toLong(), TimeUnit.MILLISECONDS)
    }

  override fun seekBy(offset: Double) =
    commandPlayerAsync("seekBy") { player ->
      player.seekBy((offset * 1000).toLong(), TimeUnit.MILLISECONDS)
    }

  override fun seekToLiveEdge() = commandPlayerAsync("seekToLiveEdge") { it.seekToLiveEdge() }

  override fun setVolume(level: Double) {
    val volume = clampedVolume(level)
    if (volume == null) {
      Timber.e("setVolume ignored a NaN level")
      return
    }
    commandPlayerAsync("setVolume") { it.volume = volume }
  }

  override fun getVolume(): Double = playerSnapshot.volume

  override fun setRate(rate: Double) {
    val speed = rate.toFloat()
    if (!(speed > 0)) {
      commandPlayer("setRate") { it.playbackSpeed = speed }
      return
    }
    commandPlayerAsync("setRate") { it.playbackSpeed = speed }
  }

  override fun getRate(): Double = playerSnapshot.rate

  override fun getProgress(): Progress = playerSnapshot.progress

  override fun getPlayback(): Playback = playerSnapshot.playback

  override fun getPlayingState(): PlayingState = playerSnapshot.playing

  override fun getRepeatMode(): RepeatMode = playerSnapshot.repeatMode

  override fun setRepeatMode(mode: RepeatMode) =
    runBlockingOnMain(Unit) {
      owner?.player?.let { it.repeatMode = mode } ?: run { pendingRepeatMode = mode }
    }

  override fun getShuffleEnabled(): Boolean = playerSnapshot.shuffleEnabled

  override fun setShuffleEnabled(enabled: Boolean) =
    commandPlayer("setShuffleEnabled") { player -> player.shuffleMode = enabled }

  override fun setPlaybackIntervalEnabled(enabled: Boolean) =
    commandPlayer("setPlaybackIntervalEnabled") { player ->
      player.setPlaybackIntervalEnabled(enabled)
    }

  override fun getPlaybackError(): PlaybackError? = readPlayer(null) { it.playbackError }

  override fun retry() = commandPlayer("retry") { it.prepare() }

  // ============================================================================
  // MARK: Queue Management
  // ============================================================================

  override fun add(tracks: Array<Track>, insertBeforeIndex: Double?) =
    commandPlayer("add") { player ->
      val inputIndex = insertBeforeIndex?.toQueueIndex() ?: -1
      player.add(tracks, inputIndex)
    }

  override fun move(fromIndex: Double, toIndex: Double) =
    commandPlayer("move") { player ->
      player.move(fromIndex.toQueueIndex(), toIndex.toQueueIndex())
    }

  override fun remove(indexes: DoubleArray) =
    commandPlayer("remove") { player ->
      val indexList = indexes.map { it.toQueueIndex() }
      player.remove(indexList)
    }

  override fun removeUpcomingTracks() =
    commandPlayer("removeUpcomingTracks") { it.removeUpcomingTracks() }

  override fun skip(index: Double, initialPosition: Double?) =
    commandPlayer("skip") { player ->
      player.skipTo(index.toQueueIndex())

      if (initialPosition != null && initialPosition >= 0) {
        player.seekTo((initialPosition * 1000).toLong(), TimeUnit.MILLISECONDS)
      }
    }

  override fun skipToNext(initialPosition: Double?) =
    commandPlayer("skipToNext") { player ->
      player.next()

      if (initialPosition != null && initialPosition >= 0) {
        player.seekTo((initialPosition * 1000).toLong(), TimeUnit.MILLISECONDS)
      }
    }

  override fun skipToPrevious(initialPosition: Double?) =
    commandPlayer("skipToPrevious") { player ->
      player.previous()

      if (initialPosition != null && initialPosition >= 0) {
        player.seekTo((initialPosition * 1000).toLong(), TimeUnit.MILLISECONDS)
      }
    }

  override fun setQueue(tracks: Array<Track>, startIndex: Double?, startPosition: Double?) =
    commandPlayer("setQueue") { player ->
      player.setQueue(
        tracks,
        startIndex?.toQueueIndex() ?: 0,
        ((startPosition ?: 0.0) * 1000).toLong(),
      )
    }

  override fun setActiveTrackFavorited(favorited: Boolean): Unit =
    commandPlayer("setActiveTrackFavorited") { player ->
      // The applied result serves MediaSession; the JS API is fire-and-forget.
      player.setActiveTrackFavorited(favorited)
    }

  override fun toggleActiveTrackFavorited(): Unit =
    commandPlayer("toggleActiveTrackFavorited") { it.toggleActiveTrackFavorited() }

  override fun getQueue(): Array<Track> = playerSnapshot.tracks.copyOf()

  override fun getQueueVersion(): Double = playerSnapshot.queueVersion

  override fun getTrack(index: Double): Track? =
    readPlayer(null) { player ->
      try {
        player.getTrack(index.toQueueIndex())
      } catch (e: IllegalArgumentException) {
        null
      }
    }

  override fun getActiveTrackIndex(): Double? = readPlayer(null) { it.currentIndex?.toDouble() }

  override fun getActiveTrack(): Track? = readPlayer(null) { it.currentTrack }

  // ============================================================================
  // MARK: Now Playing Metadata
  // ============================================================================

  override fun updateNowPlaying(update: NowPlayingUpdate?) =
    commandPlayer("updateNowPlaying") { player -> player.nowPlaying.updateNowPlaying(update) }

  override fun flashNowPlaying(update: NowPlayingUpdate, durationMs: Double) =
    commandPlayer("flashNowPlaying") { player ->
      player.nowPlaying.flashNowPlaying(update, durationMs)
    }

  override fun clearNowPlayingFlash() =
    commandPlayer("clearNowPlayingFlash") { player -> player.nowPlaying.clearNowPlayingFlash() }

  override fun getNowPlaying(): NowPlayingMetadata? =
    readPlayer(null) { player -> player.nowPlaying.getNowPlaying() }

  override fun getTimedMetadata(): TimedMetadata? =
    readPlayer(null) { player -> player.nowPlaying.timedMetadata }

  // ============================================================================
  // MARK: Network Connectivity
  // ============================================================================

  override fun getOnline(): Boolean = connectedPlayer?.getOnline() ?: true

  // ============================================================================
  // MARK: System Volume
  // ============================================================================

  override fun getSystemVolume(): Double = systemVolumeMonitor.getVolume()

  override fun setSystemVolume(volume: Double) = systemVolumeMonitor.setVolume(volume)

  // ============================================================================
  // MARK: External Audio Output
  // ============================================================================

  override fun getOutput(): Output? = outputMonitor.current

  override fun supportsOutputSwitcher(): Boolean = OutputSwitcher.isSupported()

  override fun openOutputPicker() {
    OutputSwitcher.open(context)
  }

  // ============================================================================
  // MARK: Equalizer (Android only)
  // ============================================================================

  override fun getEqualizerSettings(): EqualizerSettings? =
    readPlayer(null) { player -> player.equalizer.getSettings() }

  override fun setEqualizerEnabled(enabled: Boolean) =
    commandPlayer("setEqualizerEnabled") { player -> player.equalizer.setEnabled(enabled) }

  override fun setEqualizerPreset(preset: String) =
    commandPlayer("setEqualizerPreset") { player -> player.equalizer.setPreset(preset) }

  override fun setEqualizerLevels(levels: DoubleArray) =
    commandPlayer("setEqualizerLevels") { player -> player.equalizer.setLevels(levels) }

  // ============================================================================
  // MARK: Sleep Timer
  // ============================================================================

  override fun getSleepTimer(): SleepTimer =
    readPlayer(SleepTimer.create(NullType.NULL)) { it.sleepTimer.get() }

  override fun setSleepTimer(seconds: Double, fadeDuration: Double?) =
    commandPlayer("setSleepTimer") { player -> player.sleepTimer.setAfter(seconds, fadeDuration) }

  override fun setSleepTimerToEndOfTrack() =
    commandPlayer("setSleepTimerToEndOfTrack") { it.sleepTimer.setEndOfTrack() }

  override fun clearSleepTimer(): Boolean = readPlayer(false) { it.sleepTimer.clear() }

  // ============================================================================
  // MARK: Battery Optimization (Android only)
  // ============================================================================

  private var lastKnownBatteryStatus: BatteryOptimizationHelper.Status? = null

  override fun getBatteryWarningPending(): Boolean {
    val rawPending = BatteryWarningStore.isWarningPending(context)
    val status = BatteryOptimizationHelper.getStatus(context)

    return if (rawPending && status == BatteryOptimizationHelper.Status.UNRESTRICTED) {
      BatteryWarningStore.clearWarning(context)
      post { onBatteryWarningPendingChanged(BatteryWarningPendingChangedEvent(false)) }
      false
    } else {
      rawPending
    }
  }

  override fun getBatteryOptimizationStatus(): BatteryOptimizationStatus {
    return BatteryOptimizationHelper.getStatus(context).toNitro()
  }

  override fun dismissBatteryWarning() {
    BatteryWarningStore.clearWarning(context)
    post { onBatteryWarningPendingChanged(BatteryWarningPendingChangedEvent(false)) }
  }

  override fun openBatterySettings() {
    BatteryOptimizationHelper.openSettings(context)
  }

  private fun checkBatteryStatusChange() {
    val currentStatus = BatteryOptimizationHelper.getStatus(context)
    if (lastKnownBatteryStatus != null && lastKnownBatteryStatus != currentStatus) {
      post {
        onBatteryOptimizationStatusChanged(
          BatteryOptimizationStatusChangedEvent(currentStatus.toNitro())
        )
      }

      if (
        currentStatus == BatteryOptimizationHelper.Status.UNRESTRICTED &&
          BatteryWarningStore.isWarningPending(context)
      ) {
        BatteryWarningStore.clearWarning(context)
        post { onBatteryWarningPendingChanged(BatteryWarningPendingChangedEvent(false)) }
      }
    }
    lastKnownBatteryStatus = currentStatus
  }

  private fun BatteryOptimizationHelper.Status.toNitro(): BatteryOptimizationStatus {
    return when (this) {
      BatteryOptimizationHelper.Status.UNRESTRICTED -> BatteryOptimizationStatus.UNRESTRICTED
      BatteryOptimizationHelper.Status.OPTIMIZED -> BatteryOptimizationStatus.OPTIMIZED
      BatteryOptimizationHelper.Status.RESTRICTED -> BatteryOptimizationStatus.RESTRICTED
    }
  }

  // ============================================================================
  // MARK: Service Connection
  // ============================================================================

  /**
   * Reads nothing from [serviceBinder]: Android can hand over the binder of the service in another,
   * dying process of the app. It only logs whether the binder is this process's.
   */
  override fun onServiceConnected(name: ComponentName, serviceBinder: IBinder) {
    val held = PlayerOwner.current.value
    val local = serviceBinder === held?.service?.value?.moduleBinder
    ServiceLifecycleLog.log(
      held?.id ?: "module",
      "connected local=$local binder=${serviceBinder.javaClass.name}" +
        if (local) "" else " servicePid=${runningServicePid()}",
    )
  }

  @Suppress("DEPRECATION") // Still answers for the caller's own services.
  private fun runningServicePid(): Int? {
    val component = ComponentName(context, Service::class.java)
    return (context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager)
      .getRunningServices(Int.MAX_VALUE)
      .firstOrNull { it.service == component }
      ?.pid
  }

  /** Wires [next] unless it is the owner wired already; returns whether it wired. */
  private fun wireIfNew(next: PlayerOwner): Boolean {
    if (next === owner) return false
    unwire()
    // What runs for this owner's wiring alone; unwire cancels it.
    val scope =
      CoroutineScope(mainScope.coroutineContext + SupervisorJob(mainScope.coroutineContext.job))
    ownerScope = scope
    owner =
      next.apply {
        player.setCallbacks(callbacks)
        player.applyOptions(updateOptions)
        player.setupForModule(setupOptions)
        applySetupState(player)
        player.observeNetworkConnectivity(scope)
        player.browser = this@AudioBrowser

        // The configuration setter's notify finds no player when it runs before wiring.
        if (isConfigured) player.notifyBrowserConfigurationReady()
      }

    refreshPlayerSnapshot()
    next.onBatteryWarningPendingChanged = onBatteryWarningPending

    // The session's own token connects in this process, never to another process's service.
    mediaBrowserFuture = MediaBrowser.Builder(context, next.session.token).buildAsync()

    if (next.service.value == null) {
      // Nothing waits for it: playback runs without the service until it starts here.
      scope.launch {
        reportedWait(next.id, "AudioBrowserService onCreate in this process") {
          next.awaitService()
        }
      }
    }
    return true
  }

  private fun unwire() {
    ownerScope?.cancel()
    ownerScope = null
    mediaBrowserFuture?.let { MediaBrowser.releaseFuture(it) }
    mediaBrowserFuture = null
    owner = null
    refreshPlayerSnapshot()
  }

  /**
   * Consumes staged setup state, restoring the last session when the setup asks to and [player] has
   * no queue. The restore overrides the staged intent and runs after setup returns, so setup never
   * waits on its expansion.
   */
  private fun applySetupState(player: Player) {
    val repeatMode = pendingRepeatMode.also { pendingRepeatMode = null }
    val playWhenReady = pendingPlayWhenReady.also { pendingPlayWhenReady = null }
    PlaybackRestore.applySetup(
      player,
      restore = setupOptions?.restore == true,
      repeatMode = repeatMode,
      playWhenReady = playWhenReady,
      scope = mainScope,
      expand = { state ->
        try {
          PlaybackRestore.expand(state) { player.awaitBrowser(null).browserManager }
        } catch (e: TimeoutException) {
          RestoreExpansion.Unavailable
        }
      },
      isCurrent = { owner?.player === player },
    )
  }

  // A service in this process never disconnects while this object lives: only one in another,
  // dying process does, and nothing here was wired from it.
  override fun onServiceDisconnected(name: ComponentName) {
    Timber.d("AudioBrowser.onServiceDisconnected()")
  }

  // Android never reconnects a dead binding: bind afresh, which keeps the service in this process.
  override fun onBindingDied(name: ComponentName) {
    serviceBinding.unbind(this)
    // Android refuses the bind while the app is stopped or restricted, as a dead binding suggests.
    runCatching { serviceBinding.bind(Intent(context, Service::class.java), this) }
      .onSuccess { bound -> if (!bound) Timber.w("AudioBrowserService rebind refused") }
      .onFailure { Timber.w(it, "AudioBrowserService rebind refused") }
  }

  // The service handed no binder; binding again gets none either.
  override fun onNullBinding(name: ComponentName) = serviceBinding.unbind(this)

  // ============================================================================
  // MARK: Internal Helpers
  // ============================================================================

  private fun <T> promise(run: suspend () -> T): Promise<T> {
    val promise = Promise<T>()
    mainScope.launchSettled({ it.fold(promise::resolve, promise::reject) }) {
      try {
        run()
      } finally {
        refreshPlayerSnapshot()
      }
    }
    return promise
  }

  private fun launchInScope(block: suspend () -> Unit) {
    mainScope.launch { block() }
  }

  // For calls arriving on the JS thread: called on main it waits on itself and deadlocks.
  private fun <T> runBlockingOnMain(fallback: T, block: suspend () -> T): T =
    mainScope.runBlockingOrFallback(fallback) {
      try {
        block()
      } finally {
        refreshPlayerSnapshot()
      }
    }

  private val wiredOwner: PlayerOwner
    get() = owner ?: throw Exception("Player not initialized")

  private val connectedPlayer: Player?
    get() = owner?.player

  /** What [read] gets from the player, or without one [fallback], the answer iOS gives then. */
  private fun <T> readPlayer(fallback: T, read: suspend (Player) -> T): T =
    runBlockingOnMain(fallback) {
      val player = connectedPlayer ?: return@runBlockingOnMain fallback
      read(player)
    }

  /** Runs [command] on the player; without one it is dropped with a warning, as iOS drops it. */
  private fun commandPlayer(name: String, command: suspend (Player) -> Unit) =
    runBlockingOnMain(Unit) {
      val player = connectedPlayer
      if (player == null) {
        Timber.w("$name before the player is set up, or while its service restarts: ignored")
      } else {
        command(player)
      }
    }

  private fun launchCommand(block: suspend () -> Unit) {
    mainScope.launch {
      try {
        block()
      } finally {
        refreshPlayerSnapshot()
      }
    }
  }

  private fun commandPlayerAsync(name: String, command: suspend (Player) -> Unit) {
    launchCommand {
      val player = connectedPlayer
      if (player == null) {
        Timber.w("$name before the player is set up, or while its service restarts: ignored")
      } else {
        command(player)
      }
    }
  }

  internal fun startReadSnapshots() {
    mainScope.launch {
      while (isActive) {
        refreshPlayerSnapshot()
        delay(50)
      }
    }
  }

  private fun refreshPlayerSnapshot() {
    val player = connectedPlayer
    val previous = playerSnapshot
    val version = player?.queueVersion?.toDouble() ?: -1.0
    playerSnapshot =
      BridgePlayerSnapshot(
        progress =
          player?.let {
            Progress(
              duration = it.duration.msToSeconds(),
              position = it.position.msToSeconds(),
              buffered = it.bufferedPosition.msToSeconds(),
            )
          } ?: Progress(duration = 0.0, position = 0.0, buffered = 0.0),
        playback = player?.getPlayback() ?: Playback(PlaybackState.NONE, null),
        playing = player?.getPlayingState() ?: PlayingState(playing = false, buffering = false),
        playWhenReady = player?.playWhenReady ?: pendingPlayWhenReady ?: false,
        repeatMode = player?.repeatMode ?: pendingRepeatMode ?: RepeatMode.OFF,
        shuffleEnabled = player?.shuffleMode ?: false,
        volume = player?.volume?.toDouble() ?: 1.0,
        rate = player?.playbackSpeed?.toDouble() ?: 1.0,
        tracks =
          if (previous.queueVersion == version) previous.tracks else player?.tracks ?: emptyArray(),
        queueVersion = version,
      )
  }

  private fun postPlayerChange(block: () -> Unit) {
    refreshPlayerSnapshot()
    post(block)
  }

  internal val player
    get() = wiredOwner.player

  // ============================================================================
  // MARK: Player Callbacks
  // ============================================================================

  val callbacks = createCallbacks()

  internal fun createCallbacks(): Callbacks =
    object : Callbacks {
      override fun onPlaybackChanged(playback: Playback) {
        postPlayerChange { this@AudioBrowser.onPlaybackChanged(playback) }
      }

      override fun onPlaybackActiveTrackChanged(event: PlaybackActiveTrackChangedEvent) {
        postPlayerChange { this@AudioBrowser.onPlaybackActiveTrackChanged(event) }
      }

      override fun onPlaybackProgressUpdated(event: PlaybackProgressUpdatedEvent) {
        postPlayerChange { this@AudioBrowser.onPlaybackProgressUpdated(event) }
      }

      override fun onPlaybackInterval() {
        postPlayerChange { this@AudioBrowser.onPlaybackInterval() }
      }

      override fun onPlaybackPlayWhenReadyChanged(event: PlaybackPlayWhenReadyChangedEvent) {
        postPlayerChange { this@AudioBrowser.onPlaybackPlayWhenReadyChanged(event) }
      }

      override fun onPlaybackPlayingState(event: PlayingState) {
        postPlayerChange {
          Timber.d(
            "AudioBrowser forwarding PlayingState to JS: playing=${event.playing}, buffering=${event.buffering}"
          )
          this@AudioBrowser.onPlaybackPlayingState(event)
        }
      }

      override fun onPlaybackQueueEnded(event: PlaybackQueueEndedEvent) {
        postPlayerChange { this@AudioBrowser.onPlaybackQueueEnded(event) }
      }

      override fun onPlaybackQueueChanged(queue: Array<Track>) {
        postPlayerChange { this@AudioBrowser.onPlaybackQueueChanged(queue) }
      }

      override fun onPlaybackRepeatModeChanged(event: RepeatMode) {
        postPlayerChange {
          this@AudioBrowser.onPlaybackRepeatModeChanged(RepeatModeChangedEvent(event))
        }
      }

      override fun onPlaybackShuffleModeChanged(enabled: Boolean) {
        postPlayerChange { this@AudioBrowser.onPlaybackShuffleModeChanged(enabled) }
      }

      override fun onPlaybackError(error: PlaybackError?) {
        postPlayerChange { this@AudioBrowser.onPlaybackError(PlaybackErrorEvent(error)) }
      }

      override fun onTrackMetadata(metadata: TrackMetadata) {
        postPlayerChange { this@AudioBrowser.onTrackMetadata(metadata) }
      }

      override fun onChapterMetadata(chapters: List<ChapterMetadata>) {
        postPlayerChange { this@AudioBrowser.onChapterMetadata(chapters.toTypedArray()) }
      }

      override fun onTimedMetadata(metadata: TimedMetadata) {
        postPlayerChange { this@AudioBrowser.onTimedMetadata(metadata) }
      }

      override fun handleRemotePlay(): Boolean {
        val handled =
          this@AudioBrowser.handleRemotePlay?.let {
            it.invoke()
            true
          } ?: false

        postPlayerChange { this@AudioBrowser.onRemotePlay() }

        return handled
      }

      override fun handleRemotePause(): Boolean {
        val handled =
          this@AudioBrowser.handleRemotePause?.let {
            it.invoke()
            true
          } ?: false

        postPlayerChange { this@AudioBrowser.onRemotePause() }

        return handled
      }

      override fun handleRemoteStop(): Boolean {
        val handled =
          this@AudioBrowser.handleRemoteStop?.let {
            it.invoke()
            true
          } ?: false

        postPlayerChange { this@AudioBrowser.onRemoteStop() }

        return handled
      }

      override fun handleRemoteNext(): Boolean {
        val handled =
          this@AudioBrowser.handleRemoteNext?.let {
            it.invoke()
            true
          } ?: false

        postPlayerChange { this@AudioBrowser.onRemoteNext() }

        return handled
      }

      override fun handleRemotePrevious(): Boolean {
        val handled =
          this@AudioBrowser.handleRemotePrevious?.let {
            it.invoke()
            true
          } ?: false

        postPlayerChange { this@AudioBrowser.onRemotePrevious() }

        return handled
      }

      override fun handleRemoteJumpForward(event: RemoteJumpForwardEvent): Boolean {
        val handled =
          this@AudioBrowser.handleRemoteJumpForward?.let {
            it.invoke(event)
            true
          } ?: false

        postPlayerChange { this@AudioBrowser.onRemoteJumpForward(event) }

        return handled
      }

      override fun handleRemoteJumpBackward(event: RemoteJumpBackwardEvent): Boolean {
        val handled =
          this@AudioBrowser.handleRemoteJumpBackward?.let {
            it.invoke(event)
            true
          } ?: false

        postPlayerChange { this@AudioBrowser.onRemoteJumpBackward(event) }

        return handled
      }

      override fun handleRemoteSeek(event: RemoteSeekEvent): Boolean {
        val handled =
          this@AudioBrowser.handleRemoteSeek?.let {
            it.invoke(event)
            true
          } ?: false

        postPlayerChange { this@AudioBrowser.onRemoteSeek(event) }

        return handled
      }

      override fun onOptionsChanged(options: PlayerUpdateOptions) {
        postPlayerChange { this@AudioBrowser.onOptionsChanged(options.toNitro()) }
      }

      override fun onFavoriteChanged(event: FavoriteChangedEvent) {
        postPlayerChange { this@AudioBrowser.onFavoriteChanged(event) }
      }

      override fun onNowPlayingChanged(metadata: NowPlayingMetadata) {
        postPlayerChange { this@AudioBrowser.onNowPlayingChanged(metadata) }
      }

      override fun onOnlineChanged(online: Boolean) {
        postPlayerChange { this@AudioBrowser.onOnlineChanged(online) }
      }

      override fun onEqualizerChanged(settings: EqualizerSettings) {
        postPlayerChange { this@AudioBrowser.onEqualizerChanged(settings) }
      }

      override fun onSleepTimerChanged(timer: SleepTimer?) {
        postPlayerChange { this@AudioBrowser.onSleepTimerChanged(timer) }
      }
    }

  companion object {
    // The latest instance's callback is the single target of [CarConnectionState] (mirrors iOS):
    // instances are re-created on each JS reload. Compare-and-set, not @Volatile: a disposing
    // instance clears the slot only if it still owns it, and a replacement may be claiming it at
    // the same moment.
    private val carConnectionTarget = AtomicReference<((Boolean) -> Unit)?>(null)

    init {
      CarConnectionState.listen { carConnectionTarget.get()?.invoke(it) }
    }

    // The instance the current JS runtime uses: Nitro keeps no registry for teardown to find it in.
    private val current = AtomicReference<AudioBrowser?>(null)

    /** Called by [AudioBrowserLifecycleModule] when the React instance is torn down. */
    internal fun disposeCurrent() {
      current.getAndSet(null)?.dispose()
    }

    private val defaultResolveGate: (NativeGateRequest) -> Promise<Promise<GateDecision>> = {
      Promise.resolved(Promise.resolved(GateDecision(gated = true, gate = null)))
    }

    private fun startCarConnectionObserver(context: Context, handler: Handler) {
      handler.post { CarConnectionState.start(context) }
    }
  }
}

// MARK: Deep JS-callback stripping (used by dispose)
// A JS function field added at any level of the config must be nulled by its type's strip.

private fun NativeBrowserConfiguration.strippingJSCallbacks() =
  copy(
    requestResolver = null,
    browseResolver = null,
    handleTrackLoad = null,
    viewMoreTitle = null,
    resolveAlbumPath = null,
    formatNavigationError = null,
    findTrack = null,
    request = request?.strippingJSCallbacks(),
    browse = browse?.strippingJSCallbacks(),
    media = media?.strippingJSCallbacks(),
    artwork = artwork?.strippingJSCallbacks(),
    nowPlayingArtwork = nowPlayingArtwork?.strippingJSCallbacks(),
    routes = routes?.map { it.strippingJSCallbacks() }?.toTypedArray(),
  )

private fun TransformableRequestConfig.strippingJSCallbacks() =
  copy(transform = null, transformSync = null)

private fun MediaRequestConfig.strippingJSCallbacks() =
  copy(resolve = null, resolveSync = null, transform = null, transformSync = null)

private fun ArtworkRequestConfig.strippingJSCallbacks() =
  copy(resolve = null, resolveSync = null, transform = null, transformSync = null)

private fun NativeRouteEntry.strippingJSCallbacks() =
  copy(
    browseCallback = null,
    browseConfig = browseConfig?.strippingJSCallbacks(),
    searchCallback = null,
    searchConfig = searchConfig?.strippingJSCallbacks(),
    media = media?.strippingJSCallbacks(),
    artwork = artwork?.strippingJSCallbacks(),
  )

/**
 * The navigation error [e] raises, shared by failed navigations, the rejection
 * [AudioBrowser.search] hands JS and the Android Auto browse-error tile, so one failure is named
 * one way wherever it surfaces.
 */
internal fun navigationErrorFor(e: Exception): NavigationError =
  when (e) {
    is HttpStatusException ->
      NavigationError(
        NavigationErrorType.HTTP_ERROR,
        e.message ?: "Server error",
        e.statusCode.toDouble(),
        e.statusCode in 200..299,
      )
    is NetworkException ->
      NavigationError(
        NavigationErrorType.NETWORK_ERROR,
        e.message ?: "Network request failed",
        null,
        null,
      )
    is ContentNotFoundException ->
      NavigationError(
        NavigationErrorType.CONTENT_NOT_FOUND,
        e.message ?: "Content not found",
        null,
        null,
      )
    is CallbackException ->
      NavigationError(
        NavigationErrorType.CALLBACK_ERROR,
        e.message ?: "An error occurred",
        null,
        null,
      )
    else ->
      NavigationError(
        NavigationErrorType.UNKNOWN_ERROR,
        e.message ?: "An unexpected error occurred",
        null,
        null,
      )
  }

/** Carries a [NavigationError] across a rejected Promise, whose JS error keeps its message. */
class NavigationErrorException(val error: NavigationError) : Exception(error.message)

/** The built-in display copy for [error], and the fallback when the app's formatter fails. */
internal fun defaultFormattedError(error: NavigationError): FormattedNavigationError {
  val title =
    when (error.code) {
      NavigationErrorType.CONTENT_NOT_FOUND -> "Content Not Found"
      NavigationErrorType.NETWORK_ERROR -> "Network Error"
      NavigationErrorType.HTTP_ERROR -> {
        error.statusCode?.let { httpStatusText(it.toInt()) } ?: "Server Error"
      }
      NavigationErrorType.CALLBACK_ERROR -> "Error"
      NavigationErrorType.UNKNOWN_ERROR -> "Error"
      // Not a failure: a container that resolved with no children (ADR 0001).
      NavigationErrorType.EMPTY_CONTENT -> "Nothing here"
      NavigationErrorType.TIMEOUT -> "Couldn't load"
    }
  // An empty message is omitted so it renders title-only.
  return FormattedNavigationError(title, error.message.takeIf { it.isNotEmpty() })
}

/** The app's formatted error from [format], or [default] when it returns null or throws. */
internal suspend fun formattedOrDefault(
  default: FormattedNavigationError,
  format: suspend () -> FormattedNavigationError?,
): FormattedNavigationError =
  try {
    format()
  } catch (e: CancellationException) {
    throw e
  } catch (e: Exception) {
    null
  } ?: default

/**
 * Runs [run] in this scope and hands its outcome to [settle] once. Unlike Nitro's `Promise.async`,
 * a scope cancelled before [run] starts still settles, with the cancellation, and [run] never runs.
 */
@OptIn(DelicateCoroutinesApi::class)
internal fun <T> CoroutineScope.launchSettled(settle: (Result<T>) -> Unit, run: suspend () -> T) {
  launch(start = CoroutineStart.ATOMIC) {
    settle(
      runCatching {
        ensureActive()
        run()
      }
    )
  }
}

internal fun <T> CoroutineScope.runBlockingOrFallback(fallback: T, block: suspend () -> T): T =
  try {
    runBlocking(coroutineContext) { block() }
  } catch (e: CancellationException) {
    if (isActive) throw e
    fallback
  }

private fun httpStatusText(statusCode: Int): String {
  return when (statusCode) {
    400 -> "Bad Request"
    401 -> "Unauthorized"
    403 -> "Forbidden"
    404 -> "Not Found"
    405 -> "Method Not Allowed"
    408 -> "Request Timeout"
    429 -> "Too Many Requests"
    500 -> "Internal Server Error"
    502 -> "Bad Gateway"
    503 -> "Service Unavailable"
    504 -> "Gateway Timeout"
    else -> "Server Error"
  }
}

/**
 * Starts a configuration: queries the tabs, and navigates to [configuredPath], else the first
 * tab's, else "/". A failed tabs query keeps the previous tabs and falls back as if there were
 * none. Cancelling the returned navigation, as a later navigation does, leaves the tabs query
 * running.
 */
internal fun CoroutineScope.launchConfigurationStart(
  configuredPath: String?,
  queryTabs: suspend () -> Array<Track>,
  navigate: suspend (String) -> Unit,
): Job {
  val tabs = async {
    runCatching { queryTabs() }.onFailure { Timber.e(it, "Querying the tabs failed") }.getOrNull()
  }
  return launch { navigate(configuredPath ?: tabs.await()?.firstOrNull()?.path ?: "/") }
}
