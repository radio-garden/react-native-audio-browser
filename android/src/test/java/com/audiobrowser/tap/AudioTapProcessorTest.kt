package com.audiobrowser.tap

import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.Format
import androidx.media3.common.MimeTypes
import androidx.media3.common.PlaybackParameters
import androidx.media3.common.audio.AudioProcessor
import androidx.media3.exoplayer.audio.AudioOutput
import androidx.media3.exoplayer.audio.AudioOutputProvider
import androidx.media3.exoplayer.audio.AudioSink
import androidx.media3.exoplayer.audio.DefaultAudioSink
import java.nio.ByteBuffer
import java.nio.ByteOrder
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment

@RunWith(RobolectricTestRunner::class)
class AudioTapProcessorTest {
  private class FakeAudioOutput(private val sampleRateHz: Int) : AudioOutput {
    val volumeHistory = mutableListOf<Float>()
    val writtenBytes = mutableListOf<ByteArray>()
    var playing = false
    var paused = false

    override fun play() {
      playing = true
      paused = false
    }

    override fun pause() {
      playing = false
      paused = true
    }

    override fun write(
      buffer: ByteBuffer,
      encodedAccessUnitCount: Int,
      presentationTimeUs: Long,
    ): Boolean {
      val copy = ByteArray(buffer.remaining())
      buffer.get(copy)
      writtenBytes.add(copy)
      return true
    }

    override fun flush() {}

    override fun stop() {
      playing = false
    }

    override fun release() {}

    override fun setVolume(volume: Float) {
      volumeHistory.add(volume)
    }

    override fun isOffloadedPlayback(): Boolean = false

    override fun getAudioSessionId(): Int = 1

    override fun getSampleRate(): Int = sampleRateHz

    override fun getBufferSizeInFrames(): Long = 4096L

    override fun getPositionUs(): Long = 0L

    override fun getPlaybackParameters(): PlaybackParameters = PlaybackParameters.DEFAULT

    override fun isStalled(): Boolean = false

    override fun addListener(listener: AudioOutput.Listener) {}

    override fun removeListener(listener: AudioOutput.Listener) {}

    override fun setPlaybackParameters(playbackParams: PlaybackParameters) {}

    override fun setOffloadDelayPadding(delayInFrames: Int, paddingInFrames: Int) {}

    override fun setOffloadEndOfStream() {}

    override fun attachAuxEffect(effectId: Int) {}

    override fun setAuxEffectSendLevel(level: Float) {}

    override fun setPreferredDevice(audioDeviceInfo: android.media.AudioDeviceInfo?) {}
  }

  private class FakeAudioOutputProvider : AudioOutputProvider {
    var lastOutput: FakeAudioOutput? = null

    override fun getFormatSupport(
      formatConfig: AudioOutputProvider.FormatConfig
    ): AudioOutputProvider.FormatSupport =
      AudioOutputProvider.FormatSupport.Builder()
        .setFormatSupportLevel(AudioOutputProvider.FORMAT_SUPPORTED_DIRECTLY)
        .build()

    override fun getOutputConfig(
      formatConfig: AudioOutputProvider.FormatConfig
    ): AudioOutputProvider.OutputConfig =
      AudioOutputProvider.OutputConfig.Builder()
        .setEncoding(formatConfig.format.pcmEncoding)
        .setSampleRate(formatConfig.format.sampleRate)
        .setChannelMask(
          if (formatConfig.format.channelCount == 1) android.media.AudioFormat.CHANNEL_OUT_MONO
          else android.media.AudioFormat.CHANNEL_OUT_STEREO
        )
        .setBufferSize(16 * 1024)
        .setAudioAttributes(AudioAttributes.DEFAULT)
        .build()

    override fun getAudioOutput(config: AudioOutputProvider.OutputConfig): AudioOutput =
      FakeAudioOutput(config.sampleRate).also { lastOutput = it }

    override fun addListener(listener: AudioOutputProvider.Listener) {}

    override fun removeListener(listener: AudioOutputProvider.Listener) {}

    override fun release() {}
  }

  private sealed class Event {
    data class Prepare(val format: AudioTapFormat) : Event()

    data class Buffer(val ptsUs: Long, val firstLeft: Short, val firstRight: Short) : Event()

    data object Reset : Event()
  }

  private class Collector : AudioTapConsumer {
    val events = mutableListOf<Event>()

    override fun onPrepare(format: AudioTapFormat) {
      events.add(Event.Prepare(format))
    }

    override fun onBuffer(buffer: ByteBuffer, presentationTimeUs: Long, droppedFrames: Int) {
      val left = buffer.short
      val right = if (buffer.hasRemaining()) buffer.short else left
      events.add(Event.Buffer(presentationTimeUs, left, right))
    }

    override fun onReset() {
      events.add(Event.Reset)
    }
  }

  private fun rawFormat(sampleRate: Int = 48_000, channels: Int = 2): Format =
    Format.Builder()
      .setSampleMimeType(MimeTypes.AUDIO_RAW)
      .setPcmEncoding(C.ENCODING_PCM_16BIT)
      .setSampleRate(sampleRate)
      .setChannelCount(channels)
      .build()

  private fun makeSink(
    processor: AudioTapProcessor,
    provider: FakeAudioOutputProvider,
  ): DefaultAudioSink =
    DefaultAudioSink.Builder(RuntimeEnvironment.getApplication())
      .setAudioOutputProvider(provider)
      .setAudioProcessors(arrayOf(processor))
      .build()

  /** @canon spec-tapped-pcm-is-independent-of-player-volume */
  @Test
  fun `tapped pcm stays full scale while DefaultAudioSink applies volume downstream`() {
    val hub = AudioTapHub(postToMain = { it.run() }, startThread = false)
    val processor = AudioTapProcessor(hub)
    val provider = FakeAudioOutputProvider()
    val sink = makeSink(processor, provider)
    hub.register(processor) {}
    val collector = Collector()
    val sub = hub.subscribe(collector)
    try {
      sink.configure(AudioSink.AudioSinkConfig.Builder(rawFormat()).build())
      sink.play()

      sink.setVolume(0f)
      assertTrue(sink.handleBuffer(pcm16Buffer(1024, 16_000, -8_000), 10_000L, 1))
      hub.deliver()

      sink.setVolume(0.25f)
      assertTrue(sink.handleBuffer(pcm16Buffer(48, 16_000, -8_000), 31_333L, 1))
      hub.deliver()

      val output = provider.lastOutput!!
      assertTrue(output.volumeHistory.contains(0f))
      assertTrue(output.volumeHistory.contains(0.25f))

      val written = output.writtenBytes.fold(ByteArray(0)) { acc, chunk -> acc + chunk }
      assertEquals((1024 + 48) * 4, written.size)
      // Check the trailing frame (past DefaultAudioSink's 20 ms anti-pop ramp-up).
      val outBuf = ByteBuffer.wrap(written, written.size - 4, 4).order(ByteOrder.nativeOrder())
      assertEquals(16_000.toShort(), outBuf.short)
      assertEquals((-8_000).toShort(), outBuf.short)

      assertEquals(
        listOf(
          Event.Prepare(AudioTapFormat(48_000, 2)),
          Event.Buffer(10_000L, 16_000, -8_000),
          Event.Buffer(31_333L, 16_000, -8_000),
        ),
        collector.events,
      )
    } finally {
      sub.cancel()
      hub.unregister(processor)
      sink.release()
    }
  }

  /** @canon spec-a-consumer-sees-prepare-before-buffers-and-reset-on-stream-change */
  @Test
  fun `DefaultAudioSink pause emits no reset while seek gapless switch end and stop reset`() {
    val hub = AudioTapHub(postToMain = { it.run() }, startThread = false)
    val processor = AudioTapProcessor(hub)
    val provider = FakeAudioOutputProvider()
    val sink = makeSink(processor, provider)
    hub.register(processor) {}
    val collector = Collector()
    val sub = hub.subscribe(collector)
    try {
      sink.configure(AudioSink.AudioSinkConfig.Builder(rawFormat()).build())
      sink.play()
      assertTrue(sink.handleBuffer(pcm16Buffer(48, 100, -100), 0L, 1))
      hub.deliver()

      sink.pause()
      hub.deliver()
      sink.play()
      assertTrue(sink.handleBuffer(pcm16Buffer(48, 200, -200), 1_000L, 1))
      hub.deliver()
      assertEquals(
        listOf(
          Event.Prepare(AudioTapFormat(48_000, 2)),
          Event.Buffer(0L, 100, -100),
          Event.Buffer(1_000L, 200, -200),
        ),
        collector.events,
      )

      collector.events.clear()
      sink.flush()
      hub.deliver()
      assertEquals(listOf(Event.Reset), collector.events)
      assertTrue(sink.handleBuffer(pcm16Buffer(48, 300, -300), 30_000_000L, 1))
      hub.deliver()
      assertEquals(
        listOf(
          Event.Reset,
          Event.Prepare(AudioTapFormat(48_000, 2)),
          Event.Buffer(30_000_000L, 300, -300),
        ),
        collector.events,
      )

      collector.events.clear()
      sink.handleDiscontinuity()
      assertTrue(sink.handleBuffer(pcm16Buffer(48, 400, -400), 0L, 1))
      hub.deliver()
      assertEquals(
        listOf(Event.Reset, Event.Prepare(AudioTapFormat(48_000, 2)), Event.Buffer(0L, 400, -400)),
        collector.events,
      )

      collector.events.clear()
      sink.playToEndOfStream()
      hub.deliver()
      assertEquals(listOf(Event.Reset), collector.events)

      sink.flush()
      assertTrue(sink.handleBuffer(pcm16Buffer(48, 500, -500), 5_000L, 1))
      hub.deliver()
      collector.events.clear()
      sink.reset()
      hub.deliver()
      assertEquals(listOf(Event.Reset), collector.events)
    } finally {
      sub.cancel()
      hub.unregister(processor)
      sink.release()
    }
  }

  @Test
  fun `subscribing mid-stream receives prepare and accurate elapsed presentation time`() {
    val hub = AudioTapHub(postToMain = { it.run() }, startThread = false)
    val processor = AudioTapProcessor(hub)
    hub.register(processor) {}

    val fmt = AudioProcessor.AudioFormat(48_000, 2, C.ENCODING_PCM_16BIT)
    assertEquals(fmt, processor.configure(fmt))
    processor.flush(AudioProcessor.StreamMetadata.Builder().setPositionOffsetUs(100_000L).build())

    processor.queueInput(pcm16Buffer(480, 10, -10))
    val out1 = processor.output
    assertEquals(480 * 4, out1.remaining())

    val collector = Collector()
    val sub = hub.subscribe(collector)
    try {
      processor.queueInput(pcm16Buffer(48, 77, -77))
      hub.deliver()
      assertEquals(
        listOf(Event.Prepare(AudioTapFormat(48_000, 2)), Event.Buffer(110_000L, 77, -77)),
        collector.events,
      )
    } finally {
      sub.cancel()
      hub.unregister(processor)
    }
  }

  @Test
  fun `resubscribing mid-stream without flush reopens session and preserves pass-through output`() {
    val hub = AudioTapHub(postToMain = { it.run() }, startThread = false)
    val processor = AudioTapProcessor(hub)
    hub.register(processor) {}

    val fmt = AudioProcessor.AudioFormat(48_000, 2, C.ENCODING_PCM_16BIT)
    assertEquals(fmt, processor.configure(fmt))
    processor.flush(AudioProcessor.StreamMetadata.Builder().setPositionOffsetUs(50_000L).build())

    val c1 = Collector()
    val sub1 = hub.subscribe(c1)
    processor.queueInput(pcm16Buffer(48, 11, -11))
    assertEquals(48 * 4, processor.output.remaining())
    hub.deliver()
    assertEquals(
      listOf(Event.Prepare(AudioTapFormat(48_000, 2)), Event.Buffer(50_000L, 11, -11)),
      c1.events,
    )

    sub1.cancel()
    val c2 = Collector()
    val sub2 = hub.subscribe(c2)
    try {
      processor.queueInput(pcm16Buffer(48, 22, -22))
      val out = processor.output.order(ByteOrder.nativeOrder())
      assertEquals(48 * 4, out.remaining())
      assertEquals(22.toShort(), out.short)
      assertEquals((-22).toShort(), out.short)
      hub.deliver()
      assertEquals(
        listOf(Event.Prepare(AudioTapFormat(48_000, 2)), Event.Buffer(51_000L, 22, -22)),
        c2.events,
      )
    } finally {
      sub2.cancel()
      hub.unregister(processor)
    }
  }

  @Test
  fun `unsupported encoding stays inactive and float PCM taps and passes through`() {
    val hub = AudioTapHub(postToMain = { it.run() }, startThread = false)
    val processor = AudioTapProcessor(hub)
    hub.register(processor) {}

    assertEquals(
      AudioProcessor.AudioFormat.NOT_SET,
      processor.configure(AudioProcessor.AudioFormat(48_000, 2, C.ENCODING_AC3)),
    )
    assertFalse(processor.isActive)

    val floatFmt = AudioProcessor.AudioFormat(48_000, 2, C.ENCODING_PCM_FLOAT)
    assertEquals(floatFmt, processor.configure(floatFmt))
    assertTrue(processor.isActive)
    processor.flush(AudioProcessor.StreamMetadata.Builder().setPositionOffsetUs(0L).build())

    var prepared: AudioTapFormat? = null
    val tappedFloats = mutableListOf<Float>()
    val sub =
      hub.subscribe(
        object : AudioTapConsumer {
          override fun onPrepare(format: AudioTapFormat) {
            prepared = format
          }

          override fun onBuffer(buffer: ByteBuffer, presentationTimeUs: Long, droppedFrames: Int) {
            while (buffer.remaining() >= 4) tappedFloats.add(buffer.float)
          }

          override fun onReset() {}
        }
      )
    try {
      val input = ByteBuffer.allocateDirect(16).order(ByteOrder.nativeOrder())
      input.putFloat(0.5f).putFloat(-0.5f).putFloat(0.25f).putFloat(-0.25f).flip()
      processor.queueInput(input)
      val out = processor.output.order(ByteOrder.nativeOrder())
      assertEquals(16, out.remaining())
      assertEquals(0.5f, out.float, 0f)
      assertEquals(-0.5f, out.float, 0f)
      hub.deliver()

      assertEquals(AudioTapFormat(48_000, 2, C.ENCODING_PCM_FLOAT), prepared)
      assertEquals(listOf(0.5f, -0.5f, 0.25f, -0.25f), tappedFloats)
    } finally {
      sub.cancel()
      hub.unregister(processor)
    }
  }
}
