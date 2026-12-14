package com.audiobrowser.sonos

import android.content.Context
import android.media.MediaRouter2
import android.os.Build
import androidx.annotation.RequiresApi
import com.audiobrowser.remote.RemotePlayback
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import timber.log.Timber

/**
 * Plays on the room selected in the Output Switcher ([SonosOutputs.selected]): a session with its
 * own [SonosPlayer] while one is selected. Selecting another room replaces it, so playback moves.
 */
internal class SonosRemote(
  private val context: Context,
  private val scope: CoroutineScope,
  private val controlOf: (SonosRoom) -> SonosControl = defaultControl(),
  private val routingControllerId: () -> String? = systemRoutingControllerId(context),
) : RemotePlayback {
  private var room: SonosRoom? = null
  private var session: SonosPlayer? = null
  private var listener: RemotePlayback.Listener? = null
  private val onSelectionChanged: () -> Unit = ::follow

  init {
    SonosOutputs.addListener(onSelectionChanged)
    follow()
  }

  override val player: SonosPlayer
    get() = checkNotNull(session) { "No Sonos room is selected" }

  override val isSessionAvailable: Boolean
    get() = session != null

  override fun setListener(listener: RemotePlayback.Listener?) {
    this.listener = listener
  }

  override fun release() {
    SonosOutputs.removeListener(onSelectionChanged)
    end(session, room)
    session = null
    room = null
  }

  private fun follow() {
    val selected = SonosOutputs.selected
    if (selected == room) return
    val ended = session
    val endedRoom = room
    room = selected
    session = selected?.let(::start)
    listener?.onSessionChanged()
    end(ended, endedRoom)
  }

  private fun start(room: SonosRoom): SonosPlayer {
    lateinit var started: SonosPlayer
    started =
      SonosPlayer(
        context.mainLooper,
        controlOf(room),
        onEnded = { if (session === started) listener?.onEnded() },
        onPlaying = { if (session === started) listener?.onPlaying() },
        onError = { if (session === started) listener?.onFailed(it) },
        onVolume = { SonosOutputs.reportVolume(room.id, it) },
        routingControllerId = routingControllerId,
        scope = scope,
        io = Dispatchers.IO,
      )
    SonosOutputs.setSession(room.id) { started.setDeviceVolume(it, 0) }
    return started
  }

  private fun end(player: SonosPlayer?, room: SonosRoom?) {
    room?.let { SonosOutputs.setSession(it.id, null) }
    player?.release()
  }

  private companion object {
    /**
     * The system's routing session for the selected room. The media session must carry it, or the
     * notification's output chip can't open the Output Switcher to move playback back.
     */
    fun systemRoutingControllerId(context: Context): () -> String? {
      if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) return { null }
      val application = context.applicationContext
      return systemRoutingControllerId { MediaRouter2.getInstance(application) }
    }

    fun defaultControl(): (SonosRoom) -> SonosControl {
      val soap = SoapClient()
      return { room -> SonosTransport(room.device, soap) }
    }
  }
}

@RequiresApi(Build.VERSION_CODES.R)
internal fun systemRoutingControllerId(router: () -> MediaRouter2): () -> String? {
  val system by lazy {
    try {
      router()
    } catch (e: RuntimeException) {
      Timber.w(e, "Sonos: media router refused, no routing session")
      null
    }
  }
  return {
    system?.let { router -> router.controllers.firstOrNull { it != router.systemController }?.id }
  }
}
