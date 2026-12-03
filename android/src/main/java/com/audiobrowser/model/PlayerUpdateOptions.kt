package com.audiobrowser.model

import com.margelo.nitro.audiobrowser.AndroidOptions
import com.margelo.nitro.audiobrowser.AppKilledPlaybackBehavior
import com.margelo.nitro.audiobrowser.NativeUpdateOptions
import com.margelo.nitro.audiobrowser.Options
import com.margelo.nitro.audiobrowser.PlayerCapabilities
import com.margelo.nitro.audiobrowser.RemoteButtonLayout
import com.margelo.nitro.audiobrowser.Variant_NullType_Double
import com.margelo.nitro.audiobrowser.Variant_NullType_RemoteButtonLayout

data class PlayerUpdateOptions(
  var forwardJumpIntervalSeconds: Double = DEFAULT_JUMP_INTERVAL_SECONDS,
  var backwardJumpIntervalSeconds: Double = DEFAULT_JUMP_INTERVAL_SECONDS,
  var progressUpdateEventIntervalSeconds: Double? = null,

  // A null capability is enabled; only false disables. Jumps are off until enabled.
  var capabilities: PlayerCapabilities =
    PlayerCapabilities(
      play = null,
      pause = null,
      stop = null,
      seekTo = null,
      skipToNext = null,
      skipToPrevious = null,
      skipToQueueItem = null,
      jumpForward = false,
      jumpBackward = false,
      favorite = null,
      shuffleMode = null,
      repeatMode = null,
      playbackRate = null,
    ),

  // null: the layout follows the capabilities.
  var remoteButtonLayout: RemoteButtonLayout? = null,
  var appKilledPlaybackBehavior: AppKilledPlaybackBehavior =
    AppKilledPlaybackBehavior.STOP_PLAYBACK_AND_REMOVE_NOTIFICATION,
  var skipSilence: Boolean = false,
) {
  companion object {
    const val DEFAULT_JUMP_INTERVAL_SECONDS = 15.0
  }

  fun updateFromBridge(options: NativeUpdateOptions) {
    options.forwardJumpInterval?.let { forwardJumpIntervalSeconds = it }
    options.backwardJumpInterval?.let { backwardJumpIntervalSeconds = it }

    // The variants tell an explicit null (First), which clears, from an absent value, which keeps.
    options.progressUpdateEventInterval?.let { variant ->
      progressUpdateEventIntervalSeconds =
        when (variant) {
          is Variant_NullType_Double.First -> null
          is Variant_NullType_Double.Second -> variant.value
        }
    }

    options.capabilities?.let { newCaps -> capabilities = mergeCapabilities(capabilities, newCaps) }

    options.android?.let { androidOptions ->
      androidOptions.appKilledPlaybackBehavior?.let { appKilledPlaybackBehavior = it }

      androidOptions.skipSilence?.let { skipSilence = it }

      androidOptions.remoteButtonLayout?.let { variant ->
        remoteButtonLayout =
          when (variant) {
            is Variant_NullType_RemoteButtonLayout.First -> null
            is Variant_NullType_RemoteButtonLayout.Second -> variant.value
          }
      }
    }
  }

  /** The resolved options in their wire shape, as getOptions and onOptionsChanged report them. */
  fun toNitro(): Options {
    return Options(
      android =
        AndroidOptions(
          appKilledPlaybackBehavior = appKilledPlaybackBehavior,
          skipSilence = skipSilence,
          remoteButtonLayout =
            remoteButtonLayout?.let { Variant_NullType_RemoteButtonLayout.create(it) },
        ),
      forwardJumpInterval = forwardJumpIntervalSeconds,
      backwardJumpInterval = backwardJumpIntervalSeconds,
      progressUpdateEventInterval =
        progressUpdateEventIntervalSeconds?.let { Variant_NullType_Double.create(it) },
      capabilities = capabilities,
      ios = null,
    )
  }

  private fun mergeCapabilities(
    existing: PlayerCapabilities,
    incoming: PlayerCapabilities,
  ): PlayerCapabilities {
    return PlayerCapabilities(
      play = incoming.play ?: existing.play,
      pause = incoming.pause ?: existing.pause,
      stop = incoming.stop ?: existing.stop,
      seekTo = incoming.seekTo ?: existing.seekTo,
      skipToNext = incoming.skipToNext ?: existing.skipToNext,
      skipToPrevious = incoming.skipToPrevious ?: existing.skipToPrevious,
      skipToQueueItem = incoming.skipToQueueItem ?: existing.skipToQueueItem,
      jumpForward = incoming.jumpForward ?: existing.jumpForward,
      jumpBackward = incoming.jumpBackward ?: existing.jumpBackward,
      favorite = incoming.favorite ?: existing.favorite,
      shuffleMode = incoming.shuffleMode ?: existing.shuffleMode,
      repeatMode = incoming.repeatMode ?: existing.repeatMode,
      playbackRate = incoming.playbackRate ?: existing.playbackRate,
    )
  }
}
