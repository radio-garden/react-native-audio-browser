package com.audiobrowser

import android.app.PendingIntent
import android.app.SearchManager
import android.content.ComponentName
import android.content.Intent
import android.content.ServiceConnection
import android.content.pm.PackageManager
import android.os.Binder
import android.os.Build
import android.os.IBinder
import android.util.Log
import androidx.annotation.MainThread
import androidx.annotation.OptIn
import androidx.core.content.ContextCompat
import androidx.core.net.toUri
import androidx.media3.common.util.UnstableApi
import androidx.media3.session.CacheBitmapLoader
import androidx.media3.session.MediaLibraryService
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService
import coil3.ImageLoader
import coil3.disk.DiskCache
import coil3.disk.directory
import coil3.svg.SvgDecoder
import com.audiobrowser.browser.displayArtworkSource
import com.audiobrowser.player.Player
import com.audiobrowser.util.ArtworkContentProvider
import com.audiobrowser.util.ArtworkProviderDeps
import com.audiobrowser.util.ArtworkProviderDepsHolder
import com.audiobrowser.util.BatteryWarningStore
import com.audiobrowser.util.CarConnectionState
import com.audiobrowser.util.CoilArtworkLoader
import com.audiobrowser.util.CoilBitmapLoader
import com.audiobrowser.util.SearchParamsFactory
import com.google.common.util.concurrent.Futures
import com.google.common.util.concurrent.ListenableFuture
import com.margelo.nitro.audiobrowser.AppKilledPlaybackBehavior
import com.margelo.nitro.audiobrowser.ImageContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.cancelChildren
import kotlinx.coroutines.isActive
import timber.log.Timber

/**
 * The MediaLibraryService behind background playback, Android Auto and other external controllers.
 *
 * As a [MediaSessionService.Listener] it records when Android 12+ refuses a foreground service
 * start from the background (a Bluetooth resume while the app is killed, under battery
 * restrictions), so the user can be warned on their next session.
 */
@MainThread
class Service : MediaLibraryService(), MediaSessionService.Listener {
  lateinit var player: Player
  private val binder = LocalBinder()
  private val scope = MainScope()
  private val foregroundHold = ForegroundHold(this)
  private lateinit var mediaSession: MediaLibrarySession
  private lateinit var imageLoader: ImageLoader

  var onBatteryWarningPendingChanged: ((Boolean) -> Unit)? = null

  private var artworkProviderDeps: ArtworkProviderDeps? = null

  /**
   * Whether AudioBrowser holds its [LocalBinder] binding. While it does, [stopSelf] cannot end the
   * service, so a task removal keeps the player.
   */
  private var moduleBound = false

  /**
   * Media3's queued `MSG_USER_ENGAGED_TIMEOUT` survives `setForegroundServiceTimeoutMs(0)`, so
   * notification updates stay suppressed after `onTaskRemoved` until playback resumes.
   */
  private var suppressNotificationUntilPlay = false

  private var stopFollowingCar: (() -> Unit)? = null

  private var headlessBound = false
  private val headlessConnection: ServiceConnection =
    object : ServiceConnection {
      override fun onServiceConnected(className: ComponentName, service: IBinder) {}

      override fun onServiceDisconnected(className: ComponentName) {}
    }

  @OptIn(UnstableApi::class)
  override fun onCreate() {
    super.onCreate()

    plantLogTree()

    player = Player(this)
    player.setupFromStore()

    // The disk cache keeps Coil's default size limit: 2% of the disk, at most 250 MB.
    imageLoader =
      ImageLoader.Builder(this)
        .components { add(SvgDecoder.Factory()) }
        .diskCache { DiskCache.Builder().directory(cacheDir.resolve("artwork")).build() }
        .build()

    val artworkScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    val coilBitmapLoader =
      CoilBitmapLoader(
        context = this,
        imageLoader = imageLoader,
        resolveDisplayArtwork = { uri, sizeHint -> player.resolveDisplayArtwork(uri, sizeHint) },
        getArtworkSizeHint = { player.artworkSizeHintPixels },
        scope = artworkScope,
      )

    player.coilBitmapLoader = coilBitmapLoader
    player.onPlaybackResumptionFailed = { foregroundHold.releasePlaceholder() }

    // ArtworkContentProvider reads the holder to serve browse artwork to Android Auto and AAOS over
    // content:// URIs.
    artworkProviderDeps =
      ArtworkProviderDeps(
        loader = CoilArtworkLoader(this, imageLoader),
        registry = player.browseArtworkRegistry,
        scope = artworkScope,
        artworkSizeHint = { player.artworkSizeHintPixels },
        resolveBrowseArtwork = { url, sizeHint ->
          val size = sizeHint.toDouble()
          player.browser?.browserManager?.displayArtworkSource(url, ImageContext(size, size))
        },
      )
    ArtworkContentProvider.cleanUpArtworkCache(cacheDir, artworkScope)
    ArtworkProviderDepsHolder.set(artworkProviderDeps!!)

    val openAppIntent =
      packageManager.getLaunchIntentForPackage(packageName)?.apply {
        flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
        // Lets the app tell that a notification click opened it.
        data = "audiobrowser://notification".toUri()
        action = Intent.ACTION_VIEW
      }
    mediaSession =
      MediaLibrarySession.Builder(this, player.forwardingPlayer, player.getMediaSessionCallback())
        .setBitmapLoader(CacheBitmapLoader(coilBitmapLoader))
        .setPeriodicPositionUpdateEnabled(periodicPositionUpdatesEnabled())
        // getLaunchIntentForPackage drops Intent extras on notification tap, so the data URI
        // identifies the launch source and FLAG_CANCEL_CURRENT delivers it fresh
        // (https://github.com/androidx/media/issues/1218).
        .setSessionActivity(
          PendingIntent.getActivity(
            this,
            0,
            openAppIntent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_CANCEL_CURRENT,
          )
        )
        .build()

    setListener(this)
    player.setMediaSession(mediaSession)

    CarConnectionState.start(this)
    player.carConnected = CarConnectionState.connected
    stopFollowingCar = CarConnectionState.listen { player.carConnected = it }

    Intent(applicationContext, HeadlessTaskService::class.java).also { headlessIntent ->
      Timber.d("Binding to HeadlessTaskService for JS execution")
      headlessBound = bindService(headlessIntent, headlessConnection, BIND_AUTO_CREATE)
      Timber.d("HeadlessTaskService bind result: $headlessBound")
    }
  }

  /** The app's [PERIODIC_POSITION_UPDATES] manifest meta-data; true when it declares none. */
  private fun periodicPositionUpdatesEnabled(): Boolean =
    packageManager
      .getApplicationInfo(packageName, PackageManager.GET_META_DATA)
      .metaData
      ?.getBoolean(PERIODIC_POSITION_UPDATES, true) ?: true

  @OptIn(UnstableApi::class)
  private fun hasMedia3ForegroundBelowApi29(): Boolean =
    Build.VERSION.SDK_INT < 29 &&
      isPlaybackOngoing &&
      player.currentTrack != null &&
      !player.restoredUnprepared &&
      !suppressNotificationUntilPlay

  @OptIn(UnstableApi::class)
  override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
    Timber.d("onStartCommand: action=${intent?.action}")

    if (!scope.isActive) {
      if (intent?.isForegroundStartIntent() == true) {
        foregroundHold.dismissForegroundStart()
      }
      stopSelf(startId)
      return START_NOT_STICKY
    }

    return when {
      intent?.isMedia3StartSelf() == true -> {
        if (isForeground() || foregroundHold.isPlaceholderActive) {
          // Pass null to super so Media3's uid check never runs stopSelfSafely() when a stale
          // startSelfIntent from a previous instance arrives ahead of this instance's own.
          super.onStartCommand(null, flags, startId)
        } else if (player.playWhenReady || hasMedia3ForegroundBelowApi29()) {
          foregroundHold.holdForeground(recordFailure = false)
          super.onStartCommand(null, flags, startId)
        } else {
          foregroundHold.dismissForegroundStart()
          if (player.currentTrack == null || player.restoredUnprepared || !isPlaybackOngoing) {
            stopSelf(startId)
          }
          START_NOT_STICKY
        }
      }

      intent?.action == "android.media.action.MEDIA_PLAY_FROM_SEARCH" -> {
        val searchParams =
          SearchParamsFactory.fromPlayFromSearch(
            intent.getStringExtra(SearchManager.QUERY) ?: "",
            intent.extras,
          )
        Timber.d("MEDIA_PLAY_FROM_SEARCH intent received: $searchParams")
        // A search that plays has waited for AudioBrowser, whose MediaBrowser connecting hands
        // the notification to Media3.
        foregroundHold.playInForeground(
          scope,
          startId,
          hasMedia = { player.currentTrack != null },
        ) {
          player.playFromSearch(searchParams)
        }
        super.onStartCommand(intent, flags, startId)
      }

      else -> {
        // Released by Media3's update after the play request, or by a failed resumption.
        if (intent?.isForegroundStartKey() == true) {
          foregroundHold.holdForeground()
        } else if (
          Build.VERSION.SDK_INT in 26..30 &&
            intent?.action == Intent.ACTION_MEDIA_BUTTON &&
            !isForeground() &&
            !foregroundHold.isPlaceholderActive
        ) {
          // On API 26-30, MediaSessionLegacyStub routes all ACTION_MEDIA_BUTTON events via
          // PendingIntent.getForegroundService.
          if (player.playWhenReady || hasMedia3ForegroundBelowApi29()) {
            foregroundHold.holdForeground(recordFailure = false)
          } else {
            foregroundHold.dismissForegroundStart()
          }
        }
        super.onStartCommand(intent, flags, startId)
      }
    }
  }

  override fun onBind(intent: Intent?): IBinder? {
    Timber.d("action: ${intent?.action}, package: ${intent?.`package`}")
    return if (intent?.action != null) {
      Timber.d("Returning MediaLibraryService binder for ${intent.action}")
      super.onBind(intent)
    } else {
      Timber.d("Service being bound by module - returning LocalBinder")
      moduleBound = true
      binder
    }
  }

  override fun onRebind(intent: Intent?) {
    if (intent?.action == null) moduleBound = true
    super.onRebind(intent)
  }

  @OptIn(UnstableApi::class)
  override fun onTaskRemoved(rootIntent: Intent?) {
    val appKilledPlaybackBehavior = player.appKilledPlaybackBehavior

    Timber.d("player = $player, appKilledPlaybackBehavior = $appKilledPlaybackBehavior")

    when (appKilledPlaybackBehavior) {
      AppKilledPlaybackBehavior.PAUSE_PLAYBACK -> {
        Timber.d("Pausing playback - appKilledPlaybackBehavior = $appKilledPlaybackBehavior")
        player.pause()
      }

      AppKilledPlaybackBehavior.STOP_PLAYBACK_AND_REMOVE_NOTIFICATION -> {
        // Only a car keeps the session through a swipe: the Bluetooth stack connects as a
        // controller whenever Bluetooth is on, with or without a device.
        val carConnected =
          mediaSession.connectedControllers.any {
            mediaSession.isAutomotiveController(it) || mediaSession.isAutoCompanionController(it)
          }
        if (carConnected) {
          Timber.d("A car is connected - pausing instead of stopping")
          suppressNotificationUntilPlay = true
          player.pause()
          detachSessionNotification(keepSession = true)
        } else {
          Timber.d("No car connected - stopping playback, moduleBound = $moduleBound")
          stopPlaybackAndRemoveNotification(keepSession = moduleBound)
          // Ends a waiting play-from-search, also while AudioBrowser is bound.
          scope.coroutineContext.cancelChildren()
          // AudioBrowser keeps the player. Otherwise tear down now: a media controller still bound
          // keeps the service alive after stopSelf().
          if (!moduleBound) tearDown()
          stopSelf()
        }
      }

      AppKilledPlaybackBehavior.CONTINUE_PLAYBACK -> {
        Timber.d("Continuing playback - service remains available for Android Auto")
      }
    }
  }

  private fun stopPlaybackAndRemoveNotification(keepSession: Boolean) {
    // Before clear(), which leaves no track to save.
    player.playbackStateStore.stopPeriodicSave()
    // Before stop(), while a mid-ramp fade can still restore the volume.
    player.sleepTimer.clear()
    suppressNotificationUntilPlay = true
    player.clear()
    player.stop()
    detachSessionNotification(keepSession)
  }

  /**
   * Synchronously runs Media3's `removeNotification()`, invalidating any in-flight bitmap callback
   * before it can call `startForegroundService()`.
   */
  @OptIn(UnstableApi::class)
  private fun detachSessionNotification(keepSession: Boolean) {
    if (!::mediaSession.isInitialized || !isSessionAdded(mediaSession)) {
      foregroundHold.stopForeground()
      return
    }
    // Zero the timeout before removeSession(), whose synchronous MediaController disconnect runs
    // shouldRunInForeground() and would otherwise arm Media3's 10-minute foreground timeout.
    setForegroundServiceTimeoutMs(0)
    removeSession(mediaSession)
    super.onUpdateNotificationAsync(mediaSession, false)
    foregroundHold.onMedia3NotificationUpdated()
    if (keepSession) {
      addSession(mediaSession)
    }
  }

  // A restore that has not played posts no notification, car or not; a play may reach Media3
  // before the restore's flag clears, so an update that must start the foreground goes through.
  // Here, not in onUpdateNotification: once its default has run, Media3 posts whatever the
  // override does.
  @OptIn(UnstableApi::class)
  override fun onUpdateNotificationAsync(
    session: MediaSession,
    startInForegroundRequired: Boolean,
  ): ListenableFuture<Void?> {
    if (!scope.isActive) return Futures.immediateVoidFuture()
    if (suppressNotificationUntilPlay) {
      if (!player.playWhenReady) return Futures.immediateVoidFuture()
      suppressNotificationUntilPlay = false
      setForegroundServiceTimeoutMs(DEFAULT_FOREGROUND_SERVICE_TIMEOUT_MS)
    }
    if (player.restoredUnprepared && !startInForegroundRequired) {
      return Futures.immediateVoidFuture()
    }
    val future = super.onUpdateNotificationAsync(session, startInForegroundRequired)
    val clearPlaceholder = {
      if (runCatching { Futures.getDone(future) }.isSuccess) {
        foregroundHold.onMedia3NotificationUpdated()
      }
    }
    if (future.isDone) {
      clearPlaceholder()
    } else {
      future.addListener(clearPlaceholder, ContextCompat.getMainExecutor(this))
    }
    return future
  }

  override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaLibrarySession? {
    Timber.d("onGetSession requested by: ${controllerInfo.packageName}")

    // Cancelled with the session's release. A client still bound keeps the service alive after
    // a swipe's shutdown, and Media3 throws on adding a released session.
    if (!scope.isActive) return null

    // No setup() here: default options would replace the ones setupPlayer applied.
    if (player.getCallbacks() == null) {
      Timber.w("External controller connecting before React Native setup - using default options")
    }

    return mediaSession
  }

  override fun onUnbind(intent: Intent?): Boolean {
    Timber.d("onUnbind called - action: ${intent?.action}, package: ${intent?.`package`}")
    if (intent?.action == null) {
      moduleBound = false
      // Android calls onBind once per distinct Intent while the service lives and caches the
      // binder, so only onRebind tells of the next binding, and only when this returns true.
      return true
    }
    return super.onUnbind(intent)
  }

  @OptIn(UnstableApi::class)
  override fun onForegroundServiceStartNotAllowedException() {
    Timber.w("Foreground service start blocked by Android - recording battery warning")
    BatteryWarningStore.recordFailure(this)
    onBatteryWarningPendingChanged?.invoke(true)
  }

  /** Idempotent: a swipe's shutdown runs it, and onDestroy runs it again. */
  @OptIn(UnstableApi::class)
  private fun tearDown() {
    // Before player.destroy(), so no in-flight artwork load reaches a destroyed player.
    artworkProviderDeps?.let {
      it.scope.cancel()
      ArtworkProviderDepsHolder.clearIf(it)
    }
    artworkProviderDeps = null
    stopFollowingCar?.invoke()
    stopFollowingCar = null
    if (::mediaSession.isInitialized) {
      detachSessionNotification(keepSession = false)
      mediaSession.release()
    }
    player.destroy()
    scope.cancel()
  }

  override fun onDestroy() {
    Timber.d("onDestroy called")

    // Unbinding a connection that never bound throws IllegalArgumentException.
    if (headlessBound) {
      unbindService(headlessConnection)
      headlessBound = false
    }

    tearDown()

    super.onDestroy()
  }

  inner class LocalBinder : Binder() {
    val service = this@Service
  }

  companion object {
    /**
     * Application meta-data that, set to false, stops media3's periodic position update: the
     * session re-sending External Surfaces the playback state every 3 s while playing or loading.
     */
    const val PERIODIC_POSITION_UPDATES = "com.audiobrowser.PERIODIC_POSITION_UPDATES"

    private var logTreePlanted = false

    /** Once per process: the service is recreated in the same process, and each tree logs anew. */
    private fun plantLogTree() {
      if (logTreePlanted) return
      logTreePlanted = true
      if (BuildConfig.DEBUG) {
        Timber.Forest.plant(
          object : Timber.DebugTree() {
            override fun createStackElementTag(element: StackTraceElement): String? {
              return "${element.className.substringAfterLast('.')}:${element.methodName}"
            }
          }
        )
      } else {
        Timber.Forest.plant(
          object : Timber.Tree() {
            override fun log(priority: Int, tag: String?, message: String, t: Throwable?) {
              if (priority >= Log.WARN) {
                Log.println(priority, tag ?: "AudioBrowser", message)
                t?.let { throwable ->
                  Log.println(priority, tag ?: "AudioBrowser", throwable.toString())
                }
              }
            }
          }
        )
      }
    }
  }
}
