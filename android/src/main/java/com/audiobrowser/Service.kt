package com.audiobrowser

import android.app.SearchManager
import android.content.ComponentName
import android.content.Intent
import android.content.ServiceConnection
import android.os.Binder
import android.os.IBinder
import android.util.Log
import androidx.annotation.MainThread
import androidx.annotation.OptIn
import androidx.media3.common.util.UnstableApi
import androidx.media3.session.MediaLibraryService
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService
import com.audiobrowser.player.Player
import com.audiobrowser.util.BatteryWarningStore
import com.audiobrowser.util.SearchParamsFactory
import com.google.common.util.concurrent.Futures
import com.google.common.util.concurrent.ListenableFuture
import com.margelo.nitro.audiobrowser.AppKilledPlaybackBehavior
import kotlinx.coroutines.MainScope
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
  private lateinit var owner: PlayerOwner

  val player: Player
    get() = owner.player

  /** What onBind hands AudioBrowser. Only keeps the binding: nothing reads the service from it. */
  internal val moduleBinder: IBinder = Binder()
  private val scope = MainScope()

  /**
   * Whether AudioBrowser holds its binding. While it does, [stopSelf] cannot end the service, so a
   * task removal keeps the player.
   */
  private var moduleBound = false

  private val lifecycleId = ServiceLifecycleLog.nextInstance()
  private var tornDown = false

  private var headlessBound = false
  private val headlessConnection: ServiceConnection =
    object : ServiceConnection {
      override fun onServiceConnected(className: ComponentName, service: IBinder) {}

      override fun onServiceDisconnected(className: ComponentName) {}
    }

  override fun onCreate() {
    super.onCreate()

    plantLogTree()
    logLifecycle("onCreate live=${ServiceLifecycleLog.liveSessions}")

    val owner = PlayerOwner.obtain(this)
    this.owner = owner
    val replaced = owner.attach(this)
    logLifecycle("attached ${owner.id}" + (replaced?.let { ", replacing ${it.lifecycleId}" } ?: ""))
    replaced?.removeSession(owner.session)
    addSession(owner.session)
    setListener(this)
    player.onPlaybackResumptionFailed = { releasePlaceholder() }

    Intent(applicationContext, HeadlessTaskService::class.java).also { headlessIntent ->
      Timber.d("Binding to HeadlessTaskService for JS execution")
      // Android refuses the bind while the app is stopped or restricted, and then holds no binding
      // to release.
      headlessBound =
        try {
          bindService(headlessIntent, headlessConnection, BIND_AUTO_CREATE)
        } catch (e: SecurityException) {
          Timber.w(e, "HeadlessTaskService bind refused")
          false
        }
      Timber.d("HeadlessTaskService bind result: $headlessBound")
    }
  }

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
      Timber.d("Service being bound by module")
      moduleBound = true
      moduleBinder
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
        val session = owner.session
        val carConnected =
          session.connectedControllers.any {
            session.isAutomotiveController(it) || session.isAutoCompanionController(it)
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

    return owner.session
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
    owner.onBatteryWarningPendingChanged?.invoke(true)
  }

  /**
   * Runs once: a swipe's shutdown runs it, and onDestroy then finds it done. Releases the owner
   * only while this service is the one attached: a later service may have replaced it.
   */
  private fun tearDown() {
    if (tornDown) return
    tornDown = true
    if (::owner.isInitialized && owner.detach(this)) {
      removeSession(owner.session)
      owner.release()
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

  companion object {
    /**
     * Application meta-data that, set to false, stops media3's periodic position update: the
     * session re-sending External Surfaces the playback state every 3 s while playing or loading.
     */
    const val PERIODIC_POSITION_UPDATES = "com.audiobrowser.PERIODIC_POSITION_UPDATES"

    private var logTreePlanted = false

    /** Once per process: the service is recreated in the same process, and each tree logs anew. */
    internal fun plantLogTree() {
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
