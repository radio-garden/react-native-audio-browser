package com.audiobrowser.player

import androidx.annotation.OptIn
import androidx.media3.common.C
import androidx.media3.common.audio.AudioProcessor
import androidx.media3.common.audio.AudioProcessor.AudioFormat
import androidx.media3.common.audio.BaseAudioProcessor
import androidx.media3.common.util.UnstableApi
import com.margelo.nitro.audiobrowser.ChannelMode
import java.nio.ByteBuffer

private const val BYTES_PER_SAMPLE = 2

/**
 * The Channel Mode's mixing boundary in the local engine's audio sink. The Player writes [mode];
 * the sink reads it on the playback thread. One per engine: a sink's processors are not shared.
 */
internal interface ChannelMixer : AudioProcessor {
  var mode: ChannelMode
}

/**
 * Mixes 16-bit PCM by [mode]: `LEFT` plays channel 0 in the first two channels, `RIGHT` channel 1,
 * and both silence any further channel, so only the chosen one of the first two is heard. `STEREO`
 * copies. 16-bit is the only encoding that reaches it: the sink converts every other linear PCM
 * encoding to 16-bit ahead of the app's processors (see [channelModeAudioSink]).
 */
@OptIn(UnstableApi::class)
internal class ChannelModeAudioProcessor : BaseAudioProcessor(), ChannelMixer {
  @Volatile override var mode: ChannelMode = ChannelMode.STEREO

  /**
   * Active for every mode, `STEREO` included, with the input format unchanged: the sink only checks
   * which processors are active when its format changes, so a mode set mid-track applies at the
   * next buffer. Mono and other encodings pass through; throwing here would fail playback.
   */
  override fun onConfigure(inputAudioFormat: AudioFormat): AudioFormat =
    if (inputAudioFormat.encoding == C.ENCODING_PCM_16BIT && inputAudioFormat.channelCount >= 2)
      inputAudioFormat
    else AudioFormat.NOT_SET

  override fun queueInput(inputBuffer: ByteBuffer) {
    val frameSize = inputAudioFormat.bytesPerFrame
    val output = replaceOutputBuffer(inputBuffer.remaining())
    // Read once per buffer: the Player writes it on main while this runs on the playback thread.
    val mode = mode
    while (inputBuffer.remaining() >= frameSize) {
      val left = inputBuffer.short
      val right = inputBuffer.short
      val further = frameSize / BYTES_PER_SAMPLE - 2
      when (mode) {
        ChannelMode.LEFT -> output.putShort(left).putShort(left)
        ChannelMode.RIGHT -> output.putShort(right).putShort(right)
        ChannelMode.STEREO -> output.putShort(left).putShort(right)
      }
      repeat(further) {
        val sample = inputBuffer.short
        output.putShort(if (mode == ChannelMode.STEREO) sample else 0)
      }
    }
    output.flip()
  }
}
