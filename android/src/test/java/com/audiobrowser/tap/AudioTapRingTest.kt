package com.audiobrowser.tap

import androidx.media3.common.C
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AudioTapRingTest {
  private val stereo48k = AudioTapFormat(sampleRateHz = 48_000, channelCount = 2)

  /** @canon spec-a-slow-consumer-drops-overflow-frames-without-blocking-writes */
  @Test
  fun `slow consumer drops overflow frames without blocking writes`() {
    val ring = AudioTapRing(slotCount = 4, slotBytes = 256)
    val framesPerBuf = 64

    for (i in 0 until 10) {
      val ok =
        ring.write(pcm16Buffer(framesPerBuf, i.toShort(), i.toShort()), i * 1_000L, 1L, stereo48k)
      assertEquals(i < 4, ok)
    }
    assertEquals(384L, ring.totalDroppedFrames)

    val drainedSamples = mutableListOf<Short>()
    val drainedDrops = mutableListOf<Int>()
    while (true) {
      val slot = ring.drainNext(1L) ?: break
      val buf = ByteBuffer.wrap(slot.bytes).order(ByteOrder.nativeOrder())
      drainedSamples.add(buf.short)
      drainedDrops.add(slot.droppedFrames)
    }
    assertEquals(listOf<Short>(0, 1, 2, 3), drainedSamples)
    assertEquals(listOf(0, 0, 0, 0), drainedDrops)

    assertTrue(ring.write(pcm16Buffer(framesPerBuf, 10, 10), 10_000L, 1L, stereo48k))
    val recovery = ring.drainNext(1L)!!
    assertEquals(10.toShort(), ByteBuffer.wrap(recovery.bytes).order(ByteOrder.nativeOrder()).short)
    assertEquals(384, recovery.droppedFrames)

    assertTrue(ring.write(pcm16Buffer(framesPerBuf, 11, 11), 11_000L, 1L, stereo48k))
    val postRecovery = ring.drainNext(1L)!!
    assertEquals(
      11.toShort(),
      ByteBuffer.wrap(postRecovery.bytes).order(ByteOrder.nativeOrder()).short,
    )
    assertEquals(0, postRecovery.droppedFrames)

    val hub =
      AudioTapHub(
        postToMain = { it.run() },
        startThread = true,
        ringFactory = { AudioTapRing(slotCount = 2, slotBytes = 256) },
      )
    val engine = Any()
    hub.register(engine) {}
    val enteredFirstBuffer = CountDownLatch(1)
    val drainedPreGap = CountDownLatch(3) // buffer 1 + 2 buffered slots (buffers 2 and 3)
    val releaseConsumer = CountDownLatch(1)
    val allDelivered = CountDownLatch(5) // 3 pre-gap + recovery (buf 8) + post-recovery (buf 9)
    val blockedOnce = AtomicBoolean(false)
    val receivedDrops = mutableListOf<Int>()

    val consumer =
      object : AudioTapConsumer {
        override fun onPrepare(format: AudioTapFormat) {}

        override fun onBuffer(buffer: ByteBuffer, presentationTimeUs: Long, droppedFrames: Int) {
          synchronized(receivedDrops) { receivedDrops.add(droppedFrames) }
          if (blockedOnce.compareAndSet(false, true)) {
            enteredFirstBuffer.countDown()
            assertTrue(releaseConsumer.await(5, TimeUnit.SECONDS))
          }
          drainedPreGap.countDown()
          allDelivered.countDown()
        }

        override fun onReset() {}
      }
    val sub = hub.subscribe(consumer)
    try {
      val started = hub.beginSession(engine, stereo48k)!!
      val hubRing = started.ring!!
      assertTrue(hubRing.write(pcm16Buffer(framesPerBuf, 1, 1), 0L, started.id, stereo48k))
      assertTrue(enteredFirstBuffer.await(5, TimeUnit.SECONDS))

      for (i in 2..7) {
        hubRing.write(
          pcm16Buffer(framesPerBuf, i.toShort(), i.toShort()),
          i * 1_000L,
          started.id,
          stereo48k,
        )
      }
      assertEquals(256L, hubRing.totalDroppedFrames)

      releaseConsumer.countDown()
      assertTrue(drainedPreGap.await(5, TimeUnit.SECONDS))

      assertTrue(hubRing.write(pcm16Buffer(framesPerBuf, 8, 8), 8_000L, started.id, stereo48k))
      assertTrue(hubRing.write(pcm16Buffer(framesPerBuf, 9, 9), 9_000L, started.id, stereo48k))
      assertTrue(allDelivered.await(5, TimeUnit.SECONDS))
      val dropsSnapshot = synchronized(receivedDrops) { receivedDrops.toList() }
      assertEquals(listOf(0, 0, 0, 256, 0), dropsSnapshot)
    } finally {
      sub.cancel()
      hub.unregister(engine)
    }
  }

  @Test
  fun `chunks larger than slotBytes split on frame boundaries with advancing timestamps`() {
    val format =
      AudioTapFormat(sampleRateHz = 48_000, channelCount = 2, encoding = C.ENCODING_PCM_16BIT)
    val ring = AudioTapRing(slotCount = 4, slotBytes = 98)
    val src = pcm16Buffer(frames = 60, left = 123, right = -456)
    assertTrue(ring.write(src, presentationTimeUs = 1_000_000L, session = 1L, format = format))
    assertFalse(src.hasRemaining())

    val lengths = mutableListOf<Int>()
    val timestamps = mutableListOf<Long>()
    while (true) {
      val slot = ring.drainNext(1L) ?: break
      lengths.add(slot.bytes.size)
      timestamps.add(slot.presentationTimeUs)
    }
    assertEquals(listOf(96, 96, 48), lengths)
    assertEquals(listOf(1_000_000L, 1_000_500L, 1_001_000L), timestamps)
  }

  @Test
  fun `session change clears prior overflow count and skips stale slots`() {
    val ring = AudioTapRing(slotCount = 2, slotBytes = 256)
    assertTrue(ring.write(pcm16Buffer(64, 1, 1), 100L, session = 1L, format = stereo48k))
    assertTrue(ring.write(pcm16Buffer(64, 2, 2), 200L, session = 1L, format = stereo48k))
    assertFalse(ring.write(pcm16Buffer(64, 3, 3), 300L, session = 1L, format = stereo48k))

    assertEquals(null, ring.drainNext(2L))

    assertTrue(ring.write(pcm16Buffer(64, 4, 4), 400L, session = 2L, format = stereo48k))
    val drained = ring.drainNext(2L)!!
    assertEquals(400L, drained.presentationTimeUs)
    assertEquals(0, drained.droppedFrames)
  }

  @Test
  fun `invalidated ring rejects writes and reads`() {
    val ring = AudioTapRing(slotCount = 2, slotBytes = 256)
    assertTrue(ring.write(pcm16Buffer(32, 7, 8), 0L, session = 1L, format = stereo48k))
    ring.invalidate()
    assertTrue(ring.isInvalidated)
    assertFalse(ring.write(pcm16Buffer(32, 9, 10), 0L, session = 1L, format = stereo48k))
    assertEquals(null, ring.drainNext(1L))
  }

  @Test
  fun `framesToUs avoids Long overflow for multi-decade streams`() {
    val tenYearsSeconds = 10L * 365 * 24 * 3600
    val frames = tenYearsSeconds * 48_000L + 24_000L
    assertEquals(tenYearsSeconds * 1_000_000L + 500_000L, framesToUs(frames, 48_000))
  }
}

internal fun pcm16Buffer(frames: Int, left: Short, right: Short): ByteBuffer {
  val buf = ByteBuffer.allocateDirect(frames * 4).order(ByteOrder.nativeOrder())
  repeat(frames) {
    buf.putShort(left)
    buf.putShort(right)
  }
  buf.flip()
  return buf
}
