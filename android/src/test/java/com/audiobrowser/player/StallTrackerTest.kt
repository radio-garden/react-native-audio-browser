package com.audiobrowser.player

import androidx.media3.common.C
import com.margelo.nitro.audiobrowser.PlaybackState
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class StallTrackerTest {

  private fun StallTracker.stalled(
    state: PlaybackState = PlaybackState.BUFFERING,
    playWhenReady: Boolean = true,
    positionMs: Long = 30_000L,
    durationMs: Long = 60_000L,
    isLive: Boolean = false,
  ): Boolean = isStalled(state, playWhenReady, positionMs, durationMs, isLive)

  @Test
  fun `initial connect is not a stall`() {
    val tracker = StallTracker()

    assertFalse(tracker.stalled())
  }

  @Test
  fun `buffering after playing is a stall`() {
    val tracker = StallTracker()
    tracker.played()

    assertTrue(tracker.stalled())
  }

  @Test
  fun `only buffering can be a stall`() {
    val tracker = StallTracker()
    tracker.played()

    for (state in PlaybackState.entries.filter { it != PlaybackState.BUFFERING }) {
      assertFalse("unexpected stall in $state", tracker.stalled(state = state))
    }
  }

  @Test
  fun `buffering while paused is not a stall`() {
    val tracker = StallTracker()
    tracker.played()

    assertFalse(tracker.stalled(playWhenReady = false))
  }

  @Test
  fun `buffering after reset is not a stall`() {
    val tracker = StallTracker()
    tracker.played()
    tracker.reset()

    assertFalse(tracker.stalled())

    tracker.played()
    assertTrue(tracker.stalled())
  }

  @Test
  fun `on-demand item within tolerance of its end is not a stall`() {
    val tracker = StallTracker()
    tracker.played()
    val durationMs = 60_000L

    assertTrue(
      tracker.stalled(positionMs = durationMs - ITEM_END_TOLERANCE_MS - 1, durationMs = durationMs)
    )
    assertFalse(
      tracker.stalled(positionMs = durationMs - ITEM_END_TOLERANCE_MS, durationMs = durationMs)
    )
    assertFalse(tracker.stalled(positionMs = durationMs, durationMs = durationMs))
  }

  @Test
  fun `unknown duration is not treated as the item's end`() {
    val tracker = StallTracker()
    tracker.played()

    assertTrue(tracker.stalled(durationMs = C.TIME_UNSET))
  }

  @Test
  fun `live item buffering at the end of its window is a stall`() {
    val tracker = StallTracker()
    tracker.played()

    assertTrue(tracker.stalled(positionMs = 59_500L, durationMs = 60_000L, isLive = true))
    assertTrue(tracker.stalled(positionMs = 60_000L, durationMs = 60_000L, isLive = true))
  }
}
