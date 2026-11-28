package com.audiobrowser.player

import androidx.media3.common.C
import androidx.media3.common.MediaItem
import com.audiobrowser.browser.BrowserManager
import com.audiobrowser.extension.indexOfTappedTrack
import com.audiobrowser.util.BrowserPathHelper
import com.audiobrowser.util.TrackFactory
import com.margelo.nitro.audiobrowser.SearchParams
import com.margelo.nitro.audiobrowser.Track

/** What a controller's play request plays, found by [findPick] or [resolveQueue]. */
internal sealed interface PlayTarget {
  val tracks: Array<Track>
  val index: Int

  /** The item at [index] of the queue the player holds, [tracks]. */
  class Pick(override val tracks: Array<Track>, override val index: Int) : PlayTarget

  /**
   * A queue of its own, [items] carrying [tracks], from the list at [sourcePath] when it has one.
   */
  class Queue(
    val items: List<MediaItem>,
    override val tracks: Array<Track>,
    override val index: Int,
    val startPositionMs: Long,
    val sourcePath: String?,
  ) : PlayTarget
}

/**
 * The item of the queue the player holds that a tap at [contextualPath] names, when the tap is
 * within the queue's own source list; null otherwise. Main thread only.
 */
internal fun Player.findPick(contextualPath: String): PlayTarget.Pick? {
  val trackId = BrowserPathHelper.extractTrackId(contextualPath) ?: return null
  if (BrowserPathHelper.stripTrackId(contextualPath) != queueSourcePath) return null
  val tracks = tracks
  val index = tracks.indexOfTappedTrack(contextualPath, trackId, currentIndex)
  return if (index < 0) null else PlayTarget.Pick(tracks, index)
}

/**
 * The queue a request plays: [voiceSearch]'s results, or what the browser resolves [mediaItems] to.
 * A queue from a tap at [contextualPath] keeps the list it came from as its source path.
 */
internal suspend fun Player.resolveQueue(
  browserManager: BrowserManager,
  mediaItems: List<MediaItem>,
  startIndex: Int,
  startPositionMs: Long,
  voiceSearch: SearchParams?,
  contextualPath: String?,
): PlayTarget.Queue {
  if (voiceSearch != null) {
    // A failed future leaves current playback untouched.
    val found = voiceSearch(voiceSearch)
    return PlayTarget.Queue(TrackFactory.toMedia3(found), found, 0, startPositionMs, null)
  }
  var queueSource: String? = null
  val result =
    browserManager.resolveMediaItemsForPlayback(mediaItems, startIndex, startPositionMs) {
      queueSource = it
    }
  return PlayTarget.Queue(
    result.mediaItems,
    result.mediaItems.map { TrackFactory.fromMedia3(it) }.toTypedArray(),
    // An unset start index starts the queue at its first item, for a handler too.
    result.startIndex.takeIf { it != C.INDEX_UNSET } ?: 0,
    result.startPositionMs,
    contextualPath?.let { queueSource ?: BrowserPathHelper.stripTrackId(it) },
  )
}

/**
 * Sets the queue on [player], each track's favorite state as the favorite set holds it now: a
 * restamp while the queue resolved missed these copies. Main thread only.
 */
internal fun PlayTarget.Queue.applyTo(player: Player, browserManager: BrowserManager) {
  val current =
    items.mapIndexed { i, item ->
      val track = browserManager.withCurrentFavorite(tracks[i])
      if (track === tracks[i]) item else TrackFactory.toMedia3(track)
    }
  player.forwardingPlayer.setMediaItems(current, index, startPositionMs)
  player.queueSourcePath = sourcePath
}
