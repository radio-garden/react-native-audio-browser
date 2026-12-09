package com.audiobrowser.player

import androidx.media3.common.C
import androidx.media3.common.ForwardingPlayer
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player as MediaPlayer
import androidx.media3.common.Timeline
import androidx.media3.session.MediaSession
import com.audiobrowser.Callbacks
import com.audiobrowser.model.PlayerUpdateOptions
import com.audiobrowser.util.RepeatModeFactory
import com.audiobrowser.util.TrackFactory
import com.margelo.nitro.audiobrowser.PlaybackState
import com.margelo.nitro.audiobrowser.RemoteJumpBackwardEvent
import com.margelo.nitro.audiobrowser.RemoteJumpForwardEvent
import com.margelo.nitro.audiobrowser.RemoteSeekEvent
import com.margelo.nitro.audiobrowser.RepeatMode
import com.margelo.nitro.audiobrowser.Track

/**
 * What the platform session reads of an idle engine. Android Auto takes STATE_IDLE for "nothing
 * playing": it closes the now-playing screen and its next/previous buttons with it. An engine never
 * prepared since its items were set (a paused restore) reads idle whatever the state, so Media3
 * posts no notification and starts no foreground service for it. While a car is connected it reads
 * ready unless stopped, so the car's card offers the restored track, and nothing loads until a
 * play. Otherwise an ended queue reads ended, as on an ended engine (a rebuild carries an ended
 * engine idle), and with `keepAlive` a terminal error (the engine's, or ERROR once a rebuild
 * dropped it) and a pause that cancelled a retry (PAUSED) read as paused and ready.
 */
internal object SessionView {
  private val PARKED_STATES = setOf(PlaybackState.PAUSED, PlaybackState.ERROR)
  private val SETTLED_STATES = setOf(PlaybackState.STOPPED, PlaybackState.NONE)

  fun playbackState(
    engineState: Int,
    state: PlaybackState,
    engineFailed: Boolean,
    keepAlive: Boolean,
    unprepared: Boolean,
    carConnected: Boolean,
  ): Int =
    when {
      engineState != MediaPlayer.STATE_IDLE -> engineState
      unprepared ->
        if (carConnected && state != PlaybackState.STOPPED) MediaPlayer.STATE_READY else engineState
      state == PlaybackState.ENDED -> MediaPlayer.STATE_ENDED
      !keepAlive -> engineState
      state in PARKED_STATES -> MediaPlayer.STATE_READY
      // The engine keeps its error through a stop or an emptied queue, until its next prepare. It
      // counts until the player's state reaches ERROR, which follows the engine's IDLE event.
      engineFailed && state !in SETTLED_STATES -> MediaPlayer.STATE_READY
      else -> engineState
    }

  /** An idle engine read as anything else isn't loading, so it can't be about to play. */
  fun playWhenReady(raw: Boolean, engineState: Int, view: Int): Boolean =
    raw && (engineState != MediaPlayer.STATE_IDLE || view == MediaPlayer.STATE_IDLE)
}

/** How far behind its default position a live item still plays at its live edge. */
internal const val LIVE_EDGE_TOLERANCE_MS = 10_000L

/**
 * Whether a skip to [index] leaves the stream as it plays, [state] being the engine's as the retry
 * view reads it: the current item, playing, live and at its live edge, where a stream without a
 * seekable window always is. Anything else seeks: an on-demand item starts over, a live one paused
 * or behind its edge rejoins it. iOS's `Player.skipTo` keeps the same rule; its `skipToCurrent`
 * names where they differ.
 */
internal fun MediaPlayer.skipsInPlace(index: Int, @MediaPlayer.State state: Int): Boolean {
  if (index != currentMediaItemIndex || !playWhenReady || state != MediaPlayer.STATE_READY) {
    return false
  }
  val window = currentTimeline.getWindow(index, Timeline.Window())
  return window.isLive &&
    (!window.isSeekable || window.defaultPositionMs - currentPosition < LIVE_EDGE_TOLERANCE_MS)
}

/**
 * The player the MediaSession sees. Offers each transport command from an external surface (lock
 * screen, notification, Bluetooth, Android Auto) to the app's `handleRemote*` callback first: true
 * consumes it, anything else runs the default. Shows the session the [SessionView] of an idle
 * engine; the error still reaches JS through `onPlaybackError` and `playbackState`.
 */
internal class InterceptingPlayer(
  player: MediaPlayer,
  private val callbacksProvider: () -> Callbacks?,
  private val optionsProvider: () -> PlayerUpdateOptions,
  private val keepSessionAliveOnError: Boolean,
  private val playerState: () -> PlaybackState,
  /** The engine state shown for the engine's own; see [Player.retryView]. */
  private val engineView: (Int) -> Int,
  /** Whether the engine's playing is a blip the retry loop hides. */
  private val masksPlaying: () -> Boolean,
  /** Whether the engine has not been prepared since a paused restore set its items. */
  private val unprepared: () -> Boolean,
  private val carConnected: () -> Boolean,
  /** Leads the engine's shuffle order with a start index, given the queue's size. */
  private val leadShuffleOrder: (startIndex: Int, count: Int) -> Unit,
  /** The app's own skip, past the intercepted seeks. */
  private val skipTo: (index: Int, positionMs: Long) -> Unit,
  /** The app's own next and previous around a move: loads the item it lands on, as they do. */
  private val moveAndLoad: (move: () -> Unit) -> Unit,
  /** Replaces each track of the queue with the one at its index, in place. */
  private val replaceTracks: (tracks: List<Track>) -> Unit,
  private val playPlayer: () -> Unit,
  private val stopPlayer: () -> Unit,
  private val setRepeat: (RepeatMode) -> Unit,
  private val setShuffle: (Boolean) -> Unit,
) : ForwardingPlayer(player) {

  private val engineListeners = mutableSetOf<MediaPlayer.Listener>()

  /** Each listener the session added, and the [SessionViewListener] it hears the engine through. */
  private val views = mutableMapOf<MediaPlayer.Listener, SessionViewListener>()

  /** Adds the player's own listener, which hears the engine's events as they are. */
  fun addEngineListener(listener: MediaPlayer.Listener) {
    engineListeners += listener
    super.addListener(listener)
  }

  override fun addListener(listener: MediaPlayer.Listener) {
    super.addListener(views.getOrPut(listener) { SessionViewListener(listener, this) })
  }

  override fun removeListener(listener: MediaPlayer.Listener) {
    engineListeners -= listener
    super.removeListener(views.remove(listener) ?: listener)
  }

  /**
   * Call when the player's state changes from [old]: on an idle engine the view can move with no
   * engine event. The player's own listeners hear it without the car, which they never see.
   */
  fun onStateChanged(old: PlaybackState) {
    val view = view(carConnected = false)
    if (view != view(state = old, carConnected = false))
      engineListeners.toList().forEach { it.onPlaybackStateChanged(view) }
    refreshViews()
  }

  private fun view(
    state: PlaybackState = playerState(),
    carConnected: Boolean = carConnected(),
  ): Int =
    SessionView.playbackState(
      engineView(super.getPlaybackState()),
      state,
      engineFailed,
      keepSessionAliveOnError,
      unprepared(),
      carConnected,
    )

  // Media3 maps a player error to the legacy STATE_ERROR, which Android Auto and the notification
  // show as a disruptive error. Hidden whatever keepSessionAliveOnError says.
  override fun getPlayerError(): PlaybackException? = null

  private val engineFailed: Boolean
    get() = super.getPlayerError() != null

  /**
   * Tells the session's listeners where the view moved with no event of the engine's. Call when
   * [unprepared] or [carConnected] changes; the engine didn't move, so the player's own listeners
   * aren't told.
   */
  fun refreshViews() = views.values.toList().forEach { it.refresh() }

  override fun isPlaying(): Boolean = super.isPlaying() && !masksPlaying()

  override fun getPlaybackState(): Int = view()

  override fun getPlayWhenReady(): Boolean =
    SessionView.playWhenReady(
      super.getPlayWhenReady(),
      engineView(super.getPlaybackState()),
      playbackState,
    )

  private inline fun intercept(handler: (Callbacks) -> Boolean, fallback: () -> Unit) {
    if (callbacksProvider()?.let(handler) == true) return
    fallback()
  }

  override fun play() = intercept({ it.handleRemotePlay() }) { playPlayer() }

  override fun pause() = intercept({ it.handleRemotePause() }) { super.pause() }

  // Media3 controllers can send play/pause as setPlayWhenReady, which would bypass the handlers and
  // the recovery.
  override fun setPlayWhenReady(playWhenReady: Boolean) = if (playWhenReady) play() else pause()

  override fun stop() = intercept({ it.handleRemoteStop() }) { stopPlayer() }

  override fun setRepeatMode(repeatMode: Int) = setRepeat(RepeatModeFactory.fromMedia3(repeatMode))

  override fun setShuffleModeEnabled(shuffleModeEnabled: Boolean) = setShuffle(shuffleModeEnabled)

  override fun seekToNext() =
    intercept({ it.handleRemoteNext() }) { moveAndLoad { super.seekToNext() } }

  override fun seekToNextMediaItem() =
    intercept({ it.handleRemoteNext() }) { moveAndLoad { super.seekToNextMediaItem() } }

  override fun seekToPrevious() =
    intercept({ it.handleRemotePrevious() }) { moveAndLoad { super.seekToPrevious() } }

  override fun seekToPreviousMediaItem() =
    intercept({ it.handleRemotePrevious() }) { moveAndLoad { super.seekToPreviousMediaItem() } }

  override fun seekForward() =
    intercept({
      it.handleRemoteJumpForward(
        RemoteJumpForwardEvent(interval = optionsProvider().forwardJumpIntervalSeconds)
      )
    }) {
      super.seekForward()
    }

  override fun seekBack() =
    intercept({
      it.handleRemoteJumpBackward(
        RemoteJumpBackwardEvent(interval = optionsProvider().backwardJumpIntervalSeconds)
      )
    }) {
      super.seekBack()
    }

  // The session withholds the command from controllers while the capability is off; this refuses
  // one that arrives anyway. The app's own skips go to the wrapped player, not through here.
  private fun refusesQueueItem(mediaItemIndex: Int): Boolean =
    mediaItemIndex != currentMediaItemIndex &&
      !optionsProvider().capabilities.isEnabled(Capability.SKIP_TO_QUEUE_ITEM)

  /**
   * A controller's pick of the queue item at [mediaItemIndex] is the app's skip, which loads it on
   * an engine an error or a stop left idle, and leaves the playing live item at its edge playing.
   * An index past the queue's end, which a controller still showing a longer queue can send, goes
   * to the engine as [seek], which ignores it where the app's skip throws.
   */
  private inline fun pick(mediaItemIndex: Int, positionMs: Long, seek: () -> Unit) {
    if (mediaItemIndex in 0 until mediaItemCount) skipTo(mediaItemIndex, positionMs) else seek()
  }

  override fun seekToDefaultPosition(mediaItemIndex: Int) {
    if (refusesQueueItem(mediaItemIndex)) return
    pick(mediaItemIndex, C.TIME_UNSET) { super.seekToDefaultPosition(mediaItemIndex) }
  }

  override fun seekTo(mediaItemIndex: Int, positionMs: Long) {
    if (refusesQueueItem(mediaItemIndex)) return
    intercept({ it.handleRemoteSeek(RemoteSeekEvent(position = positionMs.toDouble() / 1000.0)) }) {
      if (mediaItemIndex == currentMediaItemIndex) super.seekTo(mediaItemIndex, positionMs)
      else pick(mediaItemIndex, positionMs) { super.seekTo(mediaItemIndex, positionMs) }
    }
  }

  override fun seekTo(positionMs: Long) =
    intercept({ it.handleRemoteSeek(RemoteSeekEvent(position = positionMs.toDouble() / 1000.0)) }) {
      super.seekTo(positionMs)
    }

  override fun setMediaItem(mediaItem: MediaItem) {
    if (!AppliedRequest.isIn(listOf(mediaItem))) super.setMediaItem(mediaItem)
  }

  override fun setMediaItems(mediaItems: List<MediaItem>) {
    if (!AppliedRequest.isIn(mediaItems)) super.setMediaItems(mediaItems)
  }

  override fun setMediaItem(mediaItem: MediaItem, startPositionMs: Long) {
    if (!AppliedRequest.isIn(listOf(mediaItem))) super.setMediaItem(mediaItem, startPositionMs)
  }

  override fun setMediaItem(mediaItem: MediaItem, resetPosition: Boolean) {
    if (!AppliedRequest.isIn(listOf(mediaItem))) super.setMediaItem(mediaItem, resetPosition)
  }

  override fun setMediaItems(mediaItems: List<MediaItem>, resetPosition: Boolean) {
    if (!AppliedRequest.isIn(mediaItems)) super.setMediaItems(mediaItems, resetPosition)
  }

  // Sets the queue of a controller's play from a list, of playback resumption and of a load a
  // handler took. A queue the player holds is a skip, and new metadata on its tracks replaces
  // theirs in place.
  override fun setMediaItems(mediaItems: List<MediaItem>, startIndex: Int, startPositionMs: Long) {
    if (AppliedRequest.isIn(mediaItems)) return
    val tracks = mediaItems.map { it.localConfiguration?.tag as? Track }
    if (!holds(tracks)) {
      super.setMediaItems(mediaItems, startIndex, startPositionMs)
      leadShuffleOrder(startIndex, mediaItems.size)
      return
    }
    val held = (0 until mediaItemCount).map { TrackFactory.fromMedia3(getMediaItemAt(it)) }
    // The held copies follow every favorite restamp; a controller's copy can predate one.
    val incoming =
      tracks.requireNoNulls().mapIndexed { index, track ->
        track.copy(favorited = held[index].favorited)
      }
    if (incoming != held) replaceTracks(incoming)
    skipTo(startIndex, startPositionMs)
  }

  private fun holds(tracks: List<Track?>): Boolean =
    tracks.isNotEmpty() &&
      tracks.size == mediaItemCount &&
      tracks.withIndex().all { (index, track) ->
        val held = getMediaItemAt(index).localConfiguration?.tag as? Track
        track != null && held != null && track.loading() == held.loading()
      }
}

/**
 * What a session callback hands Media3 for a request it has already applied to the player. Media3
 * still sets its items, and [InterceptingPlayer] sets nothing for them.
 */
internal object AppliedRequest {
  private val item = MediaItem.Builder().setMediaId("applied").build()

  val result = MediaSession.MediaItemsWithStartPosition(listOf(item), 0, C.TIME_UNSET)

  fun isIn(mediaItems: List<MediaItem>): Boolean = mediaItems.singleOrNull() === item
}

/**
 * The fields of a track a media source reads, all but what a car shows: a source keeps the Track it
 * was built from, and the app's media resolver reads all of it.
 */
private fun Track.loading(): Track =
  copy(
    path = null,
    artwork = null,
    artworkSource = null,
    title = "",
    subtitle = null,
    artist = null,
    albumPath = null,
    album = null,
    description = null,
    genre = null,
    duration = null,
    style = null,
    favorited = null,
  )
