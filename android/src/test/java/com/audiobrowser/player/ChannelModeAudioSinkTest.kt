package com.audiobrowser.player

import androidx.annotation.OptIn
import androidx.media3.common.C
import androidx.media3.common.Format
import androidx.media3.common.MimeTypes
import androidx.media3.common.audio.AudioProcessor.AudioFormat
import androidx.media3.common.audio.BaseAudioProcessor
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.audio.AudioSink
import com.margelo.nitro.audiobrowser.ChannelMode
import java.nio.ByteBuffer
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

/**
 * Which PCM the local engine's sink hands its mixer. The mixer handles only 16-bit, so every other
 * linear PCM encoding must reach it converted.
 */
@OptIn(UnstableApi::class)
// API 28: from 33 the sink asks AudioManager for routed devices, which Robolectric returns as null.
@Config(sdk = [28])
@RunWith(RobolectricTestRunner::class)
class ChannelModeAudioSinkTest {
  /** Records the format the sink configures it with. */
  private class RecordingMixer : BaseAudioProcessor(), ChannelMixer {
    override var mode: ChannelMode = ChannelMode.STEREO
    var configuredWith: AudioFormat? = null

    override fun onConfigure(inputAudioFormat: AudioFormat): AudioFormat {
      configuredWith = inputAudioFormat
      return inputAudioFormat
    }

    override fun queueInput(inputBuffer: ByteBuffer) = error("not played")
  }

  private fun encodingReachingTheMixer(encoding: Int): Int? {
    val mixer = RecordingMixer()
    val sink = channelModeAudioSink(RuntimeEnvironment.getApplication(), mixer)
    val format =
      Format.Builder()
        .setSampleMimeType(MimeTypes.AUDIO_RAW)
        .setPcmEncoding(encoding)
        .setChannelCount(2)
        .setSampleRate(44_100)
        .build()
    sink.configure(AudioSink.AudioSinkConfig.Builder(format).build())
    return mixer.configuredWith?.encoding
  }

  @Test
  fun `every common linear PCM encoding reaches the mixer as 16-bit`() {
    for (encoding in
      listOf(
        C.ENCODING_PCM_8BIT,
        C.ENCODING_PCM_16BIT,
        C.ENCODING_PCM_24BIT,
        C.ENCODING_PCM_32BIT,
        C.ENCODING_PCM_FLOAT,
      )) {
      assertEquals("encoding $encoding", C.ENCODING_PCM_16BIT, encodingReachingTheMixer(encoding))
    }
  }
}
