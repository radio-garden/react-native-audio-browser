package com.audiobrowser.player

import androidx.media3.common.C
import com.margelo.nitro.audiobrowser.PlaybackState

internal const val ITEM_END_TOLERANCE_MS = 1_000L

/**
 * Playback that had started waits for data. As iOS's `isStalled`, except that waiting at an
 * on-demand item's end for the next, which ExoPlayer reports before the transition, isn't a stall.
 */
internal class StallTracker {
  private var playedSinceConnect = false

  fun played() {
    playedSinceConnect = true
  }

  fun reset() {
    playedSinceConnect = false
  }

  fun isStalled(
    state: PlaybackState,
    playWhenReady: Boolean,
    positionMs: Long,
    durationMs: Long,
    isLive: Boolean,
  ): Boolean =
    state == PlaybackState.BUFFERING &&
      playWhenReady &&
      playedSinceConnect &&
      !isAwaitingNextItem(positionMs, durationMs, isLive)

  // ExoPlayer reports BUFFERING once the old item's audio has drained, its position at the end.
  // A live item's duration is its window, whose end a stalled stream also plays out to.
  private fun isAwaitingNextItem(positionMs: Long, durationMs: Long, isLive: Boolean): Boolean =
    !isLive && durationMs != C.TIME_UNSET && positionMs + ITEM_END_TOLERANCE_MS >= durationMs
}
