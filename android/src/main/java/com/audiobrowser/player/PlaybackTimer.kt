package com.audiobrowser.player

import com.margelo.nitro.audiobrowser.PlaybackState
import kotlinx.coroutines.Job
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Runs [onTick] on the main thread every interval seconds while the latest playback state passed to
 * [onPlaybackStateChanged] satisfies [isActive]. Starts inactive until the first state arrives.
 */
class PlaybackTimer(
  private val isActive: (PlaybackState) -> Boolean,
  private val onTick: () -> Unit,
) {
  private val scope = MainScope()
  private var job: Job? = null
  private var intervalSeconds: Double? = null
  private var active = false

  /**
   * Sets the tick interval; null or <= 0 stops the timer. A new value restarts the timer, so the
   * next tick comes a full new interval later.
   */
  fun setIntervalSeconds(seconds: Double?) {
    val normalized = if (seconds != null && seconds > 0) seconds else null
    if (normalized == intervalSeconds) return
    intervalSeconds = normalized
    stop() // start() is a no-op while a job runs
    reconcile()
  }

  fun onPlaybackStateChanged(state: PlaybackState) {
    active = isActive(state)
    reconcile()
  }

  private fun reconcile() {
    val interval = intervalSeconds
    if (interval != null && active) start(interval) else stop()
  }

  private fun start(intervalSeconds: Double) {
    if (job != null) return
    job =
      scope.launch {
        while (true) {
          delay((intervalSeconds * 1000).toLong())
          onTick()
        }
      }
  }

  private fun stop() {
    job?.cancel()
    job = null
  }
}
