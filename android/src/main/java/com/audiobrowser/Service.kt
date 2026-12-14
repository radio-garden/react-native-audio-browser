package com.audiobrowser

import android.app.PendingIntent
import android.app.SearchManager
import android.content.ComponentName
import android.content.Intent
import android.content.ServiceConnection
import android.content.pm.PackageManager
import android.os.Binder
import android.os.IBinder
import android.util.Log
import androidx.annotation.MainThread
import androidx.annotation.OptIn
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
  private lateinit var mediaSession: MediaLibrarySession
  private lateinit var imageLoader: ImageLoader

  var onBatteryWarningPendingChanged: ((Boolean) -> Unit)? = null

  private var artworkProviderDeps: ArtworkProviderDeps? = null

  /**
   * Whether AudioBrowser holds its [LocalBinder] binding. While it does, [stopSelf] cannot end the
   * service, so a task removal keeps the player.
   */
  private var moduleBound = false

  private var stopFollowingCar: (() -> Unit)? = null

  private val lifecycleId = ServiceLifecycleLog.nextInstance()
  private var tornDown = false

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
    logLifecycle("onCreate live=${ServiceLifecycleLog.liveSessions}")

    // Media3 allows one session with an id per process, and only releasing it frees the id.
    sessionHolder?.let { orphan ->
      logLifecycle("tearing down ${orphan.lifecycleId}, never destroyed")
      orphan.tearDown()
    }
    try {
      create()
    } catch (error: Throwable) {
      tearDown()
      throw error
    }
  }

  @OptIn(UnstableApi::class)
  private fun create() {
    player = Player(this)
    logLifecycle("player created")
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
    player.onPlaybackResumptionFailed = { releasePlaceholder() }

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
    ServiceLifecycleLog.sessionBuilt(lifecycleId)
    sessionHolder = this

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

  override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
    logLifecycle("onStartCommand action=${intent?.action}")

    intent
      ?.takeIf { it.action == "android.media.action.MEDIA_PLAY_FROM_SEARCH" }
      ?.let { searchIntent ->
        val searchParams =
          SearchParamsFactory.fromPlayFromSearch(
            searchIntent.getStringExtra(SearchManager.QUERY) ?: "",
            searchIntent.extras,
          )
        Timber.d("MEDIA_PLAY_FROM_SEARCH intent received: $searchParams")
        // A search that plays has waited for AudioBrowser, whose MediaBrowser connecting hands
        // the notification to Media3.
        playInForeground(scope, startId, hasMedia = { player.currentTrack != null }) {
          player.playFromSearch(searchParams)
        }
      }
    // Released by Media3's update after the play request, or by a failed resumption.
    if (intent?.isForegroundStartKey() == true) holdForeground()

    return super.onStartCommand(intent, flags, startId)
  }

  override fun onBind(intent: Intent?): IBinder? {
    logLifecycle("onBind action=${intent?.action}")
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
    logLifecycle("onRebind action=${intent?.action}")
    if (intent?.action == null) moduleBound = true
    super.onRebind(intent)
  }

  @OptIn(UnstableApi::class)
  override fun onTaskRemoved(rootIntent: Intent?) {
    val appKilledPlaybackBehavior = player.appKilledPlaybackBehavior
    logLifecycle("onTaskRemoved behavior=$appKilledPlaybackBehavior moduleBound=$moduleBound")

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
          player.pause()
          stopForeground(STOP_FOREGROUND_REMOVE)
        } else {
          Timber.d("No car connected - stopping playback, moduleBound = $moduleBound")
          stopPlaybackAndRemoveNotification()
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

  private fun stopPlaybackAndRemoveNotification() {
    // Before clear(), which leaves no track to save.
    player.playbackStateStore.stopPeriodicSave()
    // Before stop(), while a mid-ramp fade can still restore the volume.
    player.sleepTimer.clear()
    player.clear()
    player.stop()
    stopForeground(STOP_FOREGROUND_REMOVE)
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
    if (player.restoredUnprepared && !startInForegroundRequired) {
      return Futures.immediateVoidFuture()
    }
    return super.onUpdateNotificationAsync(session, startInForegroundRequired)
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
    logLifecycle("onUnbind action=${intent?.action}")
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

  /** Runs once: a swipe's shutdown runs it, and onDestroy then finds it done. */
  private fun tearDown() {
    if (tornDown) return
    tornDown = true
    // Before player.destroy(), so no in-flight artwork load reaches a destroyed player.
    artworkProviderDeps?.let {
      it.scope.cancel()
      ArtworkProviderDepsHolder.clearIf(it)
    }
    artworkProviderDeps = null
    stopFollowingCar?.invoke()
    stopFollowingCar = null
    if (::mediaSession.isInitialized) {
      mediaSession.release()
      ServiceLifecycleLog.sessionReleased(lifecycleId)
    }
    if (sessionHolder === this) sessionHolder = null
    if (::player.isInitialized) {
      player.destroy()
      logLifecycle("player destroyed")
    }
    scope.cancel()
  }

  private fun logLifecycle(event: String) = ServiceLifecycleLog.log(lifecycleId, event)

  override fun onDestroy() {
    logLifecycle("onDestroy")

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

    /** The service whose session the process holds, until its teardown releases it. */
    private var sessionHolder: Service? = null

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
              if (priority >= Log.WARN || tag == ServiceLifecycleLog.TAG) {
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
