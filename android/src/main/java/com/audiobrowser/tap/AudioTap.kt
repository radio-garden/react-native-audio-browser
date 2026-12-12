package com.audiobrowser.tap

import androidx.media3.common.C
import androidx.media3.common.util.Util
import java.nio.ByteBuffer

/**
 * Interleaved linear PCM format delivered to an [AudioTapConsumer] before volume and output
 * effects; [encoding] is [C.ENCODING_PCM_16BIT] or [C.ENCODING_PCM_FLOAT] in native byte order.
 */
data class AudioTapFormat(
  val sampleRateHz: Int,
  val channelCount: Int,
  val encoding: Int = C.ENCODING_PCM_16BIT,
) {
  val bytesPerFrame: Int
    get() = Util.getPcmFrameSize(encoding, channelCount)
}

/**
 * Receives decoded PCM buffers and stream lifecycle events from the active player.
 *
 * Every callback runs sequentially on the dedicated `com.audiobrowser.audio-tap` thread in stream
 * order, never on the audio playback thread.
 */
interface AudioTapConsumer {
  /** Called before any buffer for the active stream. */
  fun onPrepare(format: AudioTapFormat)

  /**
   * Called with decoded PCM samples starting at [presentationTimeUs]. [buffer] is a per-consumer
   * read-only view in native byte order; [droppedFrames] counts overflow frames dropped before it.
   */
  fun onBuffer(buffer: ByteBuffer, presentationTimeUs: Long, droppedFrames: Int)

  /**
   * Called when the tapped stream ends, seeks, changes, stops or detaches. Pausing causes a gap in
   * buffer delivery with no reset event.
   */
  fun onReset()
}

/** Token keeping an [AudioTap] subscription alive until [cancel] or [close]. */
class AudioTapSubscription internal constructor(consumer: AudioTapConsumer, onCancel: () -> Unit) :
  AutoCloseable {
  // Holds a strong ref while live; AudioTapHub keeps only WeakReferences so uncancelled tokens GC.
  private var retainedConsumer: AudioTapConsumer? = consumer
  private var onCancel: (() -> Unit)? = onCancel

  /** Detaches the consumer. Safe to call more than once. */
  fun cancel() {
    val action =
      synchronized(this) {
        val current = onCancel
        onCancel = null
        retainedConsumer = null
        current
      }
    action?.invoke()
  }

  override fun close() = cancel()
}

/** Process-wide registry for native PCM audio tap consumers. */
object AudioTap {
  /** Always true on Android. */
  const val isSupported: Boolean = true

  /**
   * Subscribes [consumer] to the active player's decoded PCM stream.
   *
   * Retain the returned token while subscribed and call [AudioTapSubscription.cancel] to detach
   * immediately. All consumers share one bounded ring and delivery thread, so a slow consumer can
   * cause overflow drops for every subscriber.
   */
  @JvmStatic
  fun subscribe(consumer: AudioTapConsumer): AudioTapSubscription =
    AudioTapHub.shared.subscribe(consumer)
}
