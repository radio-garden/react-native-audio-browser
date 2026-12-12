package com.audiobrowser.tap

import androidx.media3.common.C
import androidx.media3.common.audio.AudioProcessor.AudioFormat
import androidx.media3.common.audio.AudioProcessor.StreamMetadata
import androidx.media3.common.audio.BaseAudioProcessor
import java.nio.ByteBuffer

/**
 * Extends [BaseAudioProcessor] rather than Media3's `TeeAudioProcessor` because
 * `TeeAudioProcessor.AudioBufferSink` drops [StreamMetadata.positionOffsetUs], conflates
 * flush/EOS/reset, and allocates a wrapper `ByteBuffer` per input.
 *
 * Steady-state [queueInput] runs on ExoPlayer's audio thread and must not lock or allocate.
 */
internal class AudioTapProcessor(private val hub: AudioTapHub = AudioTapHub.shared) :
  BaseAudioProcessor() {
  private var activeFormat: AudioTapFormat? = null
  private var session = NO_SESSION
  private var startUs = 0L
  private var framesSinceFlush = 0L

  // Stays active while PCM is configured so subscribing mid-stream starts tapping without flushing
  // DefaultAudioSink; untapped playback still skips ring allocation and offloads normally.
  override fun onConfigure(inputAudioFormat: AudioFormat): AudioFormat {
    val supported =
      inputAudioFormat.sampleRate > 0 &&
        inputAudioFormat.channelCount > 0 &&
        (inputAudioFormat.encoding == C.ENCODING_PCM_16BIT ||
          inputAudioFormat.encoding == C.ENCODING_PCM_FLOAT)
    return if (supported) inputAudioFormat else AudioFormat.NOT_SET
  }

  override fun queueInput(inputBuffer: ByteBuffer) {
    val start = inputBuffer.position()
    val length = inputBuffer.remaining()
    if (length == 0) return

    val format = activeFormat
    if (format != null) {
      var ring = hub.ringFor(this)
      if (ring != null) {
        if (!hub.isActiveSession(session)) {
          val started = hub.beginSession(this, format)
          session = started?.id ?: NO_SESSION
          ring = started?.ring
        }
        if (ring != null && session != NO_SESSION) {
          val ptsUs = startUs + framesToUs(framesSinceFlush, format.sampleRateHz)
          ring.write(inputBuffer, ptsUs, session, format)
          inputBuffer.position(start)
        }
      }
      framesSinceFlush += length / format.bytesPerFrame
    }

    replaceOutputBuffer(length).put(inputBuffer).flip()
  }

  override fun onFlush(streamMetadata: StreamMetadata) {
    endActiveSession()
    activeFormat =
      if (outputAudioFormat != AudioFormat.NOT_SET) {
        AudioTapFormat(
          sampleRateHz = inputAudioFormat.sampleRate,
          channelCount = inputAudioFormat.channelCount,
          encoding = inputAudioFormat.encoding,
        )
      } else {
        null
      }
    startUs = streamMetadata.positionOffsetUs
    framesSinceFlush = 0L
  }

  override fun onQueueEndOfStream() {
    endActiveSession()
  }

  override fun onReset() {
    activeFormat = null
    startUs = 0L
    framesSinceFlush = 0L
    endActiveSession()
  }

  private fun endActiveSession() {
    val current = session
    session = NO_SESSION
    if (current != NO_SESSION) {
      hub.endSession(this, current)
    }
  }
}
