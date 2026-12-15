package com.audiobrowser.remote

import android.content.Context
import android.os.Handler
import android.os.Looper
import androidx.annotation.MainThread
import androidx.media3.common.MediaItem
import androidx.media3.common.Player as MediaPlayer
import com.audiobrowser.RemoteOutputs
import com.audiobrowser.cast.castRouteCategory
import com.audiobrowser.sonos.SonosOutputs
import com.margelo.nitro.audiobrowser.OutputType
import com.margelo.nitro.audiobrowser.RemoteOutputsOptions
import com.margelo.nitro.audiobrowser.Track
import kotlin.coroutines.CoroutineContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.cancel
import kotlinx.coroutines.withContext
import timber.log.Timber

/** What a receiver fetches for a track: its media URL, after the media transform, and artwork. */
internal data class RemoteUrls(val url: String, val artworkUrl: String?)

/**
 * Sets up the Output Switcher's routes and the Sonos route provider as [RemoteOutputsOptions] says,
 * and owns the remote of each output turned on and the [RemoteSwitchingPlayer] that plays on them,
 * resolving the items it sends through [resolveUrls].
 */
internal class RemoteOutputsController(
  private val context: Context,
  /** The phone's player, which the switch plays on while no remote does. */
  private val local: () -> MediaPlayer,
  private val resolveUrls: suspend (Track) -> RemoteUrls,
  private val castRemote: (Context, String?) -> RemotePlayback?,
  private val sonosRemote: (Context, CoroutineScope) -> RemotePlayback,
  private val resolveContext: CoroutineContext,
  /** Whether the phone's idle engine is the retry loop's, between connections of a load. */
  private val localHeld: () -> Boolean = { false },
  /** Called on the main thread whenever [player] changes. */
  private val onPlayerChanged: () -> Unit = {},
) {
  private val scope = MainScope()
  private val main = Handler(Looper.getMainLooper())
  private var pendingCast: Runnable? = null
  private var options: RemoteOutputsOptions? = null
  private var cast: RemotePlayback? = null
  private var sonos: RemotePlayback? = null

  /** Plays while any output is on; null when none is. */
  var player: RemoteSwitchingPlayer? = null
    private set

  private fun createCast(receiver: String?): RemotePlayback? =
    try {
      castRemote(context, receiver)
    } catch (e: RuntimeException) {
      Timber.w(e, "Cast: setup refused, playing without Cast")
      null
    }

  /**
   * Turns the outputs in [options] on and the rest off; null turns remote outputs off. An output
   * that stays on keeps its remote, session and what it plays, even if the receiver ID changes.
   * Cast starts in a main-thread message after this call returns.
   */
  @MainThread
  fun apply(options: RemoteOutputsOptions?) {
    val wantCast = options?.cast == true
    val wantSonos = options?.sonos == true
    val receiver = options?.castReceiverApplicationId
    val types = buildMap {
      castRouteCategory(receiver)?.takeIf { wantCast }?.let { put(it, OutputType.CAST) }
      if (wantSonos) put(SonosOutputs.CATEGORY, OutputType.SONOS)
    }
    // Before Cast's start: the router's start message then runs first, and Cast's finds it built.
    RemoteOutputs.setEnabled(context, options != null, types)
    SonosOutputs.setEnabled(context, wantSonos)
    val had = this.options
    this.options = options
    // A remote turned off is only dropped here; the switch releases it below.
    if (wantCast != (had?.cast == true)) {
      cast = null
      pendingCast?.let(main::removeCallbacks)
      pendingCast = null
      if (wantCast) startCast(receiver)
    }
    if (wantSonos != (had?.sonos == true))
      sonos = if (wantSonos) sonosRemote(context, scope) else null
    updatePlayer()
  }

  /** Moves the switch to the player [local] now returns. */
  fun localChanged() {
    player?.setLocal(local())
  }

  // Its own main-thread message: starting Cast builds the MediaRouter, which waits on the audio
  // service.
  private fun startCast(receiver: String?) {
    val start = Runnable {
      pendingCast = null
      cast = createCast(receiver)
      updatePlayer()
    }
    pendingCast = start
    main.post(start)
  }

  private fun updatePlayer() {
    val remotes = listOfNotNull(cast, sonos)
    val previous = player
    player =
      when {
        remotes.isEmpty() -> null.also { previous?.release() }
        previous == null ->
          RemoteSwitchingPlayer(local(), remotes, ::resolve, scope, localHeld = localHeld)
        else -> previous.also { it.setRemotes(remotes) }
      }
    if (player !== previous) onPlayerChanged()
  }

  /**
   * Brings playback back to the local player and lets go of the remotes; the controller is unusable
   * after. The Output Switcher routes and Sonos route provider stay as [apply] left them.
   */
  fun release() {
    pendingCast?.let(main::removeCallbacks)
    pendingCast = null
    player?.release()
    player = null
    cast = null
    sonos = null
    options = null
    scope.cancel()
  }

  /** [item] as a receiver loads it; an item without a [Track] tag plays its own URI. */
  private suspend fun resolve(item: MediaItem): MediaItem {
    val track = item.localConfiguration?.tag as? Track
    val urls =
      if (track != null) withContext(resolveContext) { resolveUrls(track) }
      else RemoteUrls(checkNotNull(item.localConfiguration?.uri) { "No URL" }.toString(), null)
    return remoteItemOf(item, urls.url, urls.artworkUrl, live = track?.live == true)
  }
}
