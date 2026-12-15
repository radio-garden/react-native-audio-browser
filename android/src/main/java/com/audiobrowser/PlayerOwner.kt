package com.audiobrowser

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import androidx.annotation.MainThread
import androidx.annotation.OptIn
import androidx.annotation.VisibleForTesting
import androidx.core.net.toUri
import androidx.media3.common.util.UnstableApi
import androidx.media3.session.CacheBitmapLoader
import androidx.media3.session.MediaLibraryService.MediaLibrarySession
import coil3.ImageLoader
import coil3.disk.DiskCache
import coil3.disk.directory
import coil3.svg.SvgDecoder
import com.audiobrowser.browser.displayArtworkSource
import com.audiobrowser.player.Player
import com.audiobrowser.util.ArtworkContentProvider
import com.audiobrowser.util.ArtworkProviderDeps
import com.audiobrowser.util.ArtworkProviderDepsHolder
import com.audiobrowser.util.CarConnectionState
import com.audiobrowser.util.CoilArtworkLoader
import com.audiobrowser.util.CoilBitmapLoader
import com.margelo.nitro.audiobrowser.ImageContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first

/**
 * The process's one [Player] and [MediaLibrarySession], built by whichever needs them first:
 * AudioBrowser's setup or [Service.onCreate]. Neither waits for the other, and no binder from
 * another process is ever read for them. The [Service] attaches to it, and its teardown releases
 * it. Main thread only.
 */
@MainThread
internal class PlayerOwner private constructor(val context: Context) {
  val id = ServiceLifecycleLog.nextOwner()
  val player = Player(context)

  lateinit var session: MediaLibrarySession
    private set

  /** Set by AudioBrowser, called by the attached [Service]. */
  var onBatteryWarningPendingChanged: ((Boolean) -> Unit)? = null

  private val _service = MutableStateFlow<Service?>(null)
  val service: StateFlow<Service?> = _service

  private var artworkProviderDeps: ArtworkProviderDeps? = null
  private var stopFollowingCar: (() -> Unit)? = null
  private var released = false

  init {
    ServiceLifecycleLog.log(id, "player created")
    try {
      build()
    } catch (error: Throwable) {
      release()
      throw error
    }
  }

  @OptIn(UnstableApi::class)
  private fun build() {
    player.setupFromStore()

    // The disk cache keeps Coil's default size limit: 2% of the disk, at most 250 MB.
    val imageLoader =
      ImageLoader.Builder(context)
        .components { add(SvgDecoder.Factory()) }
        .diskCache { DiskCache.Builder().directory(context.cacheDir.resolve("artwork")).build() }
        .build()

    val artworkScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    val coilBitmapLoader =
      CoilBitmapLoader(
        context = context,
        imageLoader = imageLoader,
        resolveDisplayArtwork = { uri, sizeHint -> player.resolveDisplayArtwork(uri, sizeHint) },
        getArtworkSizeHint = { player.artworkSizeHintPixels },
        scope = artworkScope,
      )
    player.coilBitmapLoader = coilBitmapLoader

    // ArtworkContentProvider reads the holder to serve browse artwork to Android Auto and AAOS over
    // content:// URIs.
    val deps =
      ArtworkProviderDeps(
        loader = CoilArtworkLoader(context, imageLoader),
        registry = player.browseArtworkRegistry,
        scope = artworkScope,
        artworkSizeHint = { player.artworkSizeHintPixels },
        resolveBrowseArtwork = { url, sizeHint ->
          val size = sizeHint.toDouble()
          player.browser?.browserManager?.displayArtworkSource(url, ImageContext(size, size))
        },
      )
    artworkProviderDeps = deps
    ArtworkContentProvider.cleanUpArtworkCache(context.cacheDir, artworkScope)
    ArtworkProviderDepsHolder.set(deps)

    val openAppIntent =
      context.packageManager.getLaunchIntentForPackage(context.packageName)?.apply {
        flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
        // Lets the app tell that a notification click opened it.
        data = "audiobrowser://notification".toUri()
        action = Intent.ACTION_VIEW
      }
    session =
      MediaLibrarySession.Builder(
          context,
          player.forwardingPlayer,
          player.getMediaSessionCallback(),
        )
        .setBitmapLoader(CacheBitmapLoader(coilBitmapLoader))
        .setPeriodicPositionUpdateEnabled(periodicPositionUpdatesEnabled())
        // getLaunchIntentForPackage drops Intent extras on notification tap, so the data URI
        // identifies the launch source and FLAG_CANCEL_CURRENT delivers it fresh
        // (https://github.com/androidx/media/issues/1218).
        .setSessionActivity(
          PendingIntent.getActivity(
            context,
            0,
            openAppIntent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_CANCEL_CURRENT,
          )
        )
        .build()
    ServiceLifecycleLog.sessionBuilt(id)
    player.setMediaSession(session)

    CarConnectionState.start(context)
    player.carConnected = CarConnectionState.connected
    stopFollowingCar = CarConnectionState.listen { player.carConnected = it }
  }

  /**
   * The app's [Service.PERIODIC_POSITION_UPDATES] manifest meta-data; true when it declares none.
   */
  private fun periodicPositionUpdatesEnabled(): Boolean =
    context.packageManager
      .getApplicationInfo(context.packageName, PackageManager.GET_META_DATA)
      .metaData
      ?.getBoolean(Service.PERIODIC_POSITION_UPDATES, true) ?: true

  /** Attaches [service], and returns the one it replaces: a service never destroyed, or null. */
  fun attach(service: Service): Service? = _service.value.also { _service.value = service }

  /** Detaches [service], and returns whether it was the one attached. */
  fun detach(service: Service): Boolean {
    if (_service.value !== service) return false
    _service.value = null
    return true
  }

  /** The [Service] once one is attached in this process; at once if one is. */
  suspend fun awaitService(): Service = _service.filterNotNull().first()

  /** Releases the session and the player, once; the next [obtain] builds a fresh owner. */
  fun release() {
    if (released) return
    releaseAllButPlayer()
    player.destroy()
    ServiceLifecycleLog.log(id, "player destroyed")
  }

  /**
   * Releases all but the player, for a test that inherits an owner from an earlier test's
   * environment: that player's release would unregister receivers only the earlier environment
   * knows, which throws on ExoPlayer's playback thread and leaves the release waiting for it.
   */
  @VisibleForTesting
  internal fun releaseAllButPlayer() {
    released = true
    if (_current.value === this) _current.value = null
    // Before player.destroy(), so no in-flight artwork load reaches a destroyed player.
    artworkProviderDeps?.let {
      it.scope.cancel()
      ArtworkProviderDepsHolder.clearIf(it)
    }
    artworkProviderDeps = null
    stopFollowingCar?.invoke()
    stopFollowingCar = null
    if (::session.isInitialized) {
      session.release()
      ServiceLifecycleLog.sessionReleased(id)
    }
  }

  companion object {
    private val _current = MutableStateFlow<PlayerOwner?>(null)

    /** The owner the process holds; null until one is built, and again after its release. */
    val current: StateFlow<PlayerOwner?> = _current

    /** The process's owner, built now if it holds none. Throws, holding none, if the build does. */
    fun obtain(context: Context): PlayerOwner {
      _current.value?.let {
        return it
      }
      Service.plantLogTree()
      return PlayerOwner(context.applicationContext).also { _current.value = it }
    }
  }
}
