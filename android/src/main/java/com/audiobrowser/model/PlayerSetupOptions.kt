package com.audiobrowser.model

import androidx.media3.exoplayer.DefaultLoadControl
import com.margelo.nitro.audiobrowser.AndroidAudioContentType
import com.margelo.nitro.audiobrowser.AndroidPlayerWakeMode
import com.margelo.nitro.audiobrowser.Func_std__shared_ptr_Promise_NowPlayingUpdate___FormatNowPlayingParams as NowPlayingFormatter
import com.margelo.nitro.audiobrowser.NativeSetupPlayerOptions
import com.margelo.nitro.audiobrowser.RemoteOutputsOptions
import com.margelo.nitro.audiobrowser.Variant_Boolean_AndroidAudioOffloadSettings
import com.margelo.nitro.audiobrowser.Variant_Boolean_RetryConfig
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.Transient

/** Offload preferences; [PlayerSetupOptions.audioOffload] being null turns offload off. */
@Serializable
data class AudioOffloadOptions(
  val gaplessSupportRequired: Boolean = true,
  val rateChangeSupportRequired: Boolean = true,
)

/** How the player retries a load error (network failure, timeout). */
@Serializable
sealed class RetryPolicy {
  /** ExoPlayer's default: a few retries, then the error surfaces. */
  @Serializable data object Default : RetryPolicy()

  /**
   * Retries with exponential backoff, with no attempt cap, until a duration bound runs out; a null
   * bound takes [com.audiobrowser.player.SilenceBudget]'s default.
   */
  @Serializable
  data class Infinite(
    val maxRetryDurationMs: Long? = null,
    val firstConnectMaxRetryDurationMs: Long? = null,
  ) : RetryPolicy()

  /** Retries up to [maxRetries] times with exponential backoff. */
  @Serializable
  data class Limited(
    val maxRetries: Int,
    val maxRetryDurationMs: Long? = null,
    val firstConnectMaxRetryDurationMs: Long? = null,
  ) : RetryPolicy()
}

/**
 * The options [Player.setup] builds the engine from; see [engineOptions] for what rebuilds it. The
 * serialized form holds only those: the fields that apply without a rebuild are [Transient].
 */
@Serializable
data class PlayerSetupOptions(
  @SerialName("minBuffer")
  var minBufferMs: Double = DefaultLoadControl.DEFAULT_MIN_BUFFER_MS.toDouble(),
  var audioContentType: AndroidAudioContentType = AndroidAudioContentType.MUSIC,
  @SerialName("maxBuffer")
  var maxBufferMs: Double = DefaultLoadControl.DEFAULT_MAX_BUFFER_MS.toDouble(),
  @SerialName("playBuffer")
  var playBufferMs: Double = DefaultLoadControl.DEFAULT_BUFFER_FOR_PLAYBACK_MS.toDouble(),
  // null lets AutomaticBufferManager tune it.
  @SerialName("rebufferBuffer") var rebufferBufferMs: Double? = null,
  @SerialName("backBuffer")
  var backBufferMs: Double = DefaultLoadControl.DEFAULT_BACK_BUFFER_DURATION_MS.toDouble(),
  // 0 disables the cache.
  @SerialName("maxCacheSize") var maxCacheSizeMb: Double = 0.0,
  var handleAudioBecomingNoisy: Boolean = true,
  var wakeMode: AndroidPlayerWakeMode = AndroidPlayerWakeMode.NONE,
  var audioOffload: AudioOffloadOptions? = null,
  var retryPolicy: RetryPolicy = RetryPolicy.Default,
  // Keeps the media session through a terminal error so external controllers (Android Auto) keep
  // their transport controls. On by default to match iOS, where the session always survives.
  var keepSessionAliveOnError: Boolean = true,
  @Transient var autoUpdateNowPlayingMetadata: Boolean = true,
  @Transient var nowPlayingMetadataFormatter: NowPlayingFormatter? = null,
  @Transient var remoteOutputs: RemoteOutputsOptions? = null,
  @Transient var restore: Boolean = false,
) {
  val automaticBuffer: Boolean
    get() = rebufferBufferMs == null

  /**
   * A copy that equals another's when both build the same engine: without the now-playing options,
   * the remote outputs and the restore, which apply without a rebuild. A formatter is a new object
   * on every setup call, so leaving it in would rebuild every time.
   */
  fun engineOptions() =
    copy(
      autoUpdateNowPlayingMetadata = true,
      nowPlayingMetadataFormatter = null,
      remoteOutputs = null,
      restore = false,
    )

  fun update(options: NativeSetupPlayerOptions) {
    options.android?.let { android ->
      android.minBuffer?.let { minBufferMs = it }
      android.maxBuffer?.let { maxBufferMs = it }
      android.playBuffer?.let { playBufferMs = it }
      android.rebufferBuffer?.let { rebufferBufferMs = it.asSecondOrNull() }
      android.backBuffer?.let { backBufferMs = it }
      android.maxCacheSize?.let { maxCacheSizeMb = it }
      android.handleAudioBecomingNoisy?.let { handleAudioBecomingNoisy = it }
      android.audioContentType?.let { audioContentType = it }
      android.wakeMode?.let { wakeMode = it }
      android.audioOffload?.let {
        audioOffload =
          when (android.audioOffload) {
            is Variant_Boolean_AndroidAudioOffloadSettings.First -> {
              if (android.audioOffload.value) AudioOffloadOptions() else null
            }
            is Variant_Boolean_AndroidAudioOffloadSettings.Second -> {
              val settings = android.audioOffload.value
              AudioOffloadOptions(
                gaplessSupportRequired = settings.gaplessSupportRequired ?: false,
                rateChangeSupportRequired = settings.rateChangeSupportRequired ?: false,
              )
            }
          }
      }
    }

    options.retry?.let {
      retryPolicy =
        when (it) {
          is Variant_Boolean_RetryConfig.First -> {
            if (it.value) RetryPolicy.Infinite() else RetryPolicy.Default
          }
          is Variant_Boolean_RetryConfig.Second -> {
            val maxRetries = it.value.maxRetries?.toInt()
            val maxDurationMs = it.value.maxRetryDurationMs?.toLong()
            val firstConnectMs = it.value.firstConnectMaxRetryDurationMs?.toLong()
            if (maxRetries == null) {
              // No attempt cap: retry until a duration bound runs out.
              RetryPolicy.Infinite(
                maxRetryDurationMs = maxDurationMs,
                firstConnectMaxRetryDurationMs = firstConnectMs,
              )
            } else {
              RetryPolicy.Limited(
                maxRetries = maxRetries,
                maxRetryDurationMs = maxDurationMs,
                firstConnectMaxRetryDurationMs = firstConnectMs,
              )
            }
          }
        }
    }

    options.keepSessionAliveOnError?.let { keepSessionAliveOnError = it }
    options.autoUpdateNowPlayingMetadata?.let { autoUpdateNowPlayingMetadata = it }
    // Unlike the fields above, an absent value removes the formatter, turns remote outputs off and
    // restores nothing.
    nowPlayingMetadataFormatter = options.nowPlayingMetadataFormatter
    remoteOutputs = options.remoteOutputs
    restore = options.restore == true
  }
}
