package com.audiobrowser.player

import androidx.media3.common.C
import androidx.media3.common.audio.AudioProcessor
import androidx.media3.common.audio.AudioProcessor.AudioFormat
import com.margelo.nitro.audiobrowser.ChannelMode
import java.nio.ByteBuffer
import java.nio.ByteOrder
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** What the processor does to interleaved 16-bit PCM in each Channel Mode. */
class ChannelModeAudioProcessorTest {
  private val stereo = AudioFormat(44_100, 2, C.ENCODING_PCM_16BIT)

  /** Two frames: left 100/300, right -200/-400. */
  private val stereoFrames = shortArrayOf(100, -200, 300, -400)

  private fun process(processor: AudioProcessor, samples: ShortArray): ShortArray {
    val input = ByteBuffer.allocateDirect(samples.size * 2).order(ByteOrder.nativeOrder())
    samples.forEach { input.putShort(it) }
    input.flip()
    processor.queueInput(input)
    val output = processor.output
    return ShortArray(output.remaining() / 2) { output.short }
  }

  private fun configured(mode: ChannelMode, format: AudioFormat = stereo) =
    ChannelModeAudioProcessor().apply {
      this.mode = mode
      configure(format)
      flush(AudioProcessor.StreamMetadata.DEFAULT)
    }

  /** @canon spec-left-and-right-play-one-channel-in-both-ears */
  @Test
  fun `left plays the left channel in both ears`() {
    assertEquals(
      listOf<Short>(100, 100, 300, 300),
      process(configured(ChannelMode.LEFT), stereoFrames).toList(),
    )
  }

  /** @canon spec-left-and-right-play-one-channel-in-both-ears */
  @Test
  fun `right plays the right channel in both ears`() {
    assertEquals(
      listOf<Short>(-200, -200, -400, -400),
      process(configured(ChannelMode.RIGHT), stereoFrames).toList(),
    )
  }

  /** @canon spec-a-wider-source-plays-its-first-two-channels */
  @Test
  fun `a source with more than two channels plays only the chosen one of its first two`() {
    val quad = AudioFormat(44_100, 4, C.ENCODING_PCM_16BIT)
    val frames = shortArrayOf(1, 2, 3, 4, 5, 6, 7, 8)

    assertEquals(
      listOf<Short>(2, 2, 0, 0, 6, 6, 0, 0),
      process(configured(ChannelMode.RIGHT, quad), frames).toList(),
    )
    assertEquals(
      listOf<Short>(1, 1, 0, 0, 5, 5, 0, 0),
      process(configured(ChannelMode.LEFT, quad), frames).toList(),
    )
  }

  /** @canon spec-a-wider-source-plays-its-first-two-channels */
  @Test
  fun `stereo plays a source with more than two channels unchanged`() {
    val quad = AudioFormat(44_100, 4, C.ENCODING_PCM_16BIT)
    val frames = shortArrayOf(1, 2, 3, 4, 5, 6, 7, 8)

    assertEquals(frames.toList(), process(configured(ChannelMode.STEREO, quad), frames).toList())
  }

  /**
   * @canon spec-stereo-plays-the-source-unchanged
   * @canon spec-left-and-right-play-one-channel-in-both-ears
   */
  @Test
  fun `a mode set during playback applies at the next buffer without reconfiguring`() {
    val processor = configured(ChannelMode.STEREO)
    assertTrue(processor.isActive)
    assertEquals(listOf<Short>(100, -200, 300, -400), process(processor, stereoFrames).toList())

    processor.mode = ChannelMode.LEFT

    assertEquals(listOf<Short>(100, 100, 300, 300), process(processor, stereoFrames).toList())
  }

  /** @canon spec-a-mono-source-plays-the-same-in-every-mode */
  @Test
  fun `a mono source passes through untouched in every mode`() {
    val mono = AudioFormat(44_100, 1, C.ENCODING_PCM_16BIT)

    ChannelMode.entries.forEach { assertFalse(configured(it, mono).isActive) }
  }

  @Test
  fun `audio that is not 16-bit PCM passes through rather than failing playback`() {
    val float = AudioFormat(44_100, 2, C.ENCODING_PCM_FLOAT)

    assertFalse(configured(ChannelMode.LEFT, float).isActive)
  }
}
