package com.audiobrowser.player

import com.audiobrowser.browser.BrowserManager
import com.audiobrowser.browser.ExpandedQueue
import com.audiobrowser.browser.RestoreExpansion
import com.audiobrowser.extension.identity
import com.margelo.nitro.audiobrowser.RepeatMode
import com.margelo.nitro.audiobrowser.Track
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

/**
 * Loads a persisted session back into the player: at setup, paused (`SetupPlayerOptions.restore`),
 * and for a system resumption request. Both queue it by the same rule, [queue].
 */
internal object PlaybackRestore {
  /** [sourcePath] is the page an expansion came from; null for the stored queue or the track. */
  data class Queue(val tracks: Array<Track>, val startIndex: Int, val sourcePath: String?)

  /**
   * What a launch restore captures before setup applies staged options so it won't undo a later
   * write or restore a cleared session.
   */
  data class Baseline(
    val queueVersion: Int,
    val clearGeneration: Int,
    val repeatModeVersion: Int,
    val shuffleVersion: Int,
  ) {
    companion object {
      fun capture(player: Player) =
        Baseline(
          queueVersion = player.queueVersion,
          clearGeneration = PlaybackStateStore.clearGeneration,
          repeatModeVersion = player.repeatModeVersion,
          shuffleVersion = player.shuffleVersion,
        )
    }
  }

  /** [expanded], else the stored queue at [state]'s track, else the track alone. */
  fun queue(state: PlaybackStateStore.PersistedState, expanded: ExpandedQueue?): Queue {
    if (expanded != null) return Queue(expanded.tracks, expanded.startIndex, expanded.sourcePath)
    state.storedQueue?.let { (tracks, index) ->
      return Queue(tracks.toTypedArray(), index, null)
    }
    return Queue(arrayOf(state.track), 0, null)
  }

  /**
   * The fresh queue of [state]'s track's contextual path, as [BrowserManager.expandQueueForRestore]
   * gives it. [browserManager] is asked for only when the track has a path.
   */
  suspend fun expand(
    state: PlaybackStateStore.PersistedState,
    browserManager: suspend () -> BrowserManager,
  ): RestoreExpansion {
    val path = state.track.path ?: return RestoreExpansion.Unavailable
    val stored = state.storedQueue?.first.orEmpty().mapNotNull { it.identity }.toSet()
    return browserManager().expandQueueForRestore(path, state.track, stored)
  }

  /**
   * The session a setup restores into [player]: the persisted one when [restore] asks and the queue
   * is empty, else null.
   */
  fun sessionForSetup(player: Player, restore: Boolean): PlaybackStateStore.PersistedState? {
    if (!restore || !player.isEmpty) return null
    return player.playbackStateStore.session()
  }

  /**
   * The intent a setup applies: paused when it restores [session], whatever it asked for, so a play
   * arriving after setup is the one the restored queue keeps.
   */
  fun setupIntent(requested: Boolean?, session: PlaybackStateStore.PersistedState?): Boolean? =
    if (session == null) requested else false

  /**
   * Applies staged setup options to [player], restoring the persisted session paused when [restore]
   * asks and [player] has no queue. Captures [Baseline] before staged options apply so a setup
   * repeat mode wins over the persisted one.
   */
  fun applySetup(
    player: Player,
    restore: Boolean,
    repeatMode: RepeatMode?,
    playWhenReady: Boolean?,
    scope: CoroutineScope,
    expand: suspend (PlaybackStateStore.PersistedState) -> RestoreExpansion,
    isCurrent: () -> Boolean,
  ) {
    val baseline = Baseline.capture(player)
    val session = sessionForSetup(player, restore)
    val intent = setupIntent(playWhenReady, session)
    repeatMode?.let { player.repeatMode = it }
    intent?.let { player.applySetupPlayWhenReady(it) }
    session?.let { scope.launch { run(player, it, baseline, expand, isCurrent) } }
  }

  /**
   * Restores [session] into [player], keeping the current intent and any repeat-mode or shuffle
   * write since [baseline], so a play, pause, repeat or shuffle sent while [expand] runs is the one
   * the queue keeps. Leaves the player alone when its queue moved, the session was cleared, it is
   * no longer [isCurrent], or the page now disables the track.
   */
  suspend fun run(
    player: Player,
    session: PlaybackStateStore.PersistedState,
    baseline: Baseline,
    expand: suspend (PlaybackStateStore.PersistedState) -> RestoreExpansion,
    isCurrent: () -> Boolean,
  ) {
    val expanded =
      when (val expansion = expand(session)) {
        is RestoreExpansion.Queue -> expansion.queue
        RestoreExpansion.Refused -> return
        RestoreExpansion.Unavailable -> null
      }
    if (!isCurrent() || player.queueVersion != baseline.queueVersion) return
    if (PlaybackStateStore.clearGeneration != baseline.clearGeneration) return
    player.restore(
      session,
      expanded,
      restoreRepeatMode = player.repeatModeVersion == baseline.repeatModeVersion,
      restoreShuffle = player.shuffleVersion == baseline.shuffleVersion,
    )
  }
}
