package com.audiobrowser.player

import android.content.Context
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.TrackSelectionParameters
import androidx.media3.datasource.cache.SimpleCache
import androidx.media3.exoplayer.DefaultRenderersFactory
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.audio.AudioSink
import androidx.media3.exoplayer.audio.DefaultAudioSink
import androidx.media3.exoplayer.upstream.DefaultBandwidthMeter
import com.audiobrowser.model.AudioOffloadOptions
import com.audiobrowser.model.PlayerSetupOptions
import com.audiobrowser.tap.AudioTapHub
import com.audiobrowser.tap.AudioTapProcessor
import com.audiobrowser.util.AndroidAudioContentTypeFactory
import com.margelo.nitro.audiobrowser.AndroidPlayerWakeMode
import com.margelo.nitro.audiobrowser.MediaRequestConfig
import com.margelo.nitro.audiobrowser.Track
import java.io.IOException

// media3's no-progress stuck-buffering check (STUCK_BUFFERING_NO_PROGRESS); its 600s default
// would be ten minutes of dead air on a live stream. The not-loading check is a fixed 4s and not
// configurable.
private const val STUCK_BUFFERING_DETECTION_TIMEOUT_MS = 60_000

internal class PlayerEngine(
  val loadControl: DynamicLoadControl,
  val mediaFactory: MediaFactory,
  val exoPlayer: ExoPlayer,
  val tap: AudioTapProcessor,
)

/**
 * A null `rebufferBuffer` means automatic: post-rebuffer playback starts at `playBuffer` and
 * AutomaticBufferManager adjusts it from there.
 */
internal fun bufferConfig(options: PlayerSetupOptions): BufferConfig =
  BufferConfig(
    minBufferMs = options.minBufferMs.toInt(),
    maxBufferMs = options.maxBufferMs.toInt(),
    bufferForPlaybackMs = options.playBufferMs.toInt(),
    bufferForPlaybackAfterRebufferMs = (options.rebufferBufferMs ?: options.playBufferMs).toInt(),
    backBufferMs = options.backBufferMs.toInt(),
  )

/**
 * Constructs the load control, media factory and ExoPlayer for one `setup()` generation, and
 * nothing else: tearing down the previous engine and wiring listeners stay with [Player.setup]. The
 * lambdas run on ExoPlayer's background threads (playback and loader), never main, so they must
 * read thread-safe state.
 */
internal fun buildPlayerEngine(
  context: Context,
  options: PlayerSetupOptions,
  cache: SimpleCache?,
  onLoadFailure: (exception: IOException, inPlace: Boolean) -> Unit,
  isCurrent: (MediaItem) -> Boolean,
  resolveMediaConfig: (url: String, track: Track) -> MediaRequestConfig?,
  tapHub: AudioTapHub = AudioTapHub.shared,
): PlayerEngine {
  val tap = AudioTapProcessor(tapHub)
  val renderer =
    object : DefaultRenderersFactory(context) {
      override fun buildAudioSink(
        context: Context,
        enableFloatOutput: Boolean,
        enableAudioOutputPlaybackParams: Boolean,
      ): AudioSink =
        DefaultAudioSink.Builder(context)
          .setEnableFloatOutput(enableFloatOutput)
          .setEnableAudioOutputPlaybackParameters(enableAudioOutputPlaybackParams)
          .setAudioProcessors(arrayOf(tap))
          .build()
    }
  renderer.setExtensionRendererMode(DefaultRenderersFactory.EXTENSION_RENDERER_MODE_PREFER)

  val bandwidthMeter = DefaultBandwidthMeter.Builder(context).build()

  val loadControl = DynamicLoadControl(initialConfig = bufferConfig(options))

  val mediaFactory =
    MediaFactory(
      context,
      cache,
      options.retryPolicy,
      onLoadFailure = onLoadFailure,
      isCurrent = isCurrent,
      transferListener = bandwidthMeter,
      getRequestConfig = resolveMediaConfig,
    )

  val exoPlayer =
    ExoPlayer.Builder(context)
      .setRenderersFactory(renderer)
      .setBandwidthMeter(bandwidthMeter)
      .setHandleAudioBecomingNoisy(options.handleAudioBecomingNoisy)
      .setMediaSourceFactory(mediaFactory)
      .setStuckBufferingDetectionTimeoutMs(STUCK_BUFFERING_DETECTION_TIMEOUT_MS)
      .setWakeMode(
        when (options.wakeMode) {
          AndroidPlayerWakeMode.NONE -> C.WAKE_MODE_NONE
          AndroidPlayerWakeMode.LOCAL -> C.WAKE_MODE_LOCAL
          AndroidPlayerWakeMode.NETWORK -> C.WAKE_MODE_NETWORK
        }
      )
      .setLoadControl(loadControl)
      .setName("AudioBrowser")
      .build()

  try {
    configure(exoPlayer, options)
  } catch (e: Throwable) {
    exoPlayer.release()
    throw e
  }

  return PlayerEngine(loadControl, mediaFactory, exoPlayer, tap)
}

private fun configure(exoPlayer: ExoPlayer, options: PlayerSetupOptions) {
  exoPlayer.setAudioAttributes(
    AudioAttributes.Builder()
      .setUsage(C.USAGE_MEDIA)
      .setContentType(AndroidAudioContentTypeFactory.toMedia3(options.audioContentType))
      .build(),
    true, // handle audio focus
  )

  setAudioOffload(exoPlayer, options.audioOffload, tapped = false)
}

// Audio offload bypasses Media3's AudioProcessor pipeline, so tapping forces it off.
internal fun audioOffloadPreferences(
  offload: AudioOffloadOptions?,
  tapped: Boolean,
): TrackSelectionParameters.AudioOffloadPreferences =
  if (offload == null || tapped) TrackSelectionParameters.AudioOffloadPreferences.DEFAULT
  else
    TrackSelectionParameters.AudioOffloadPreferences.Builder()
      .setAudioOffloadMode(
        TrackSelectionParameters.AudioOffloadPreferences.AUDIO_OFFLOAD_MODE_ENABLED
      )
      .setIsGaplessSupportRequired(offload.gaplessSupportRequired)
      .setIsSpeedChangeSupportRequired(offload.rateChangeSupportRequired)
      .build()

internal fun setAudioOffload(exoPlayer: ExoPlayer, offload: AudioOffloadOptions?, tapped: Boolean) {
  val preferences = audioOffloadPreferences(offload, tapped)
  if (exoPlayer.trackSelectionParameters.audioOffloadPreferences == preferences) return
  // Assigning the field directly throws IllegalAccessError on ART, and mutating the getter's
  // snapshot never reaches the selector: go through the builder.
  exoPlayer.trackSelectionParameters =
    exoPlayer.trackSelectionParameters.buildUpon().setAudioOffloadPreferences(preferences).build()
}
