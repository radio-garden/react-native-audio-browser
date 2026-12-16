package com.audiobrowser.tap

import java.lang.ref.WeakReference
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.ReadOnlyBufferException
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicReference
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test

class AudioTapHubTest {
  private val stereo48k = AudioTapFormat(sampleRateHz = 48_000, channelCount = 2)
  private val mono44k = AudioTapFormat(sampleRateHz = 44_100, channelCount = 1)

  private sealed class Event {
    data class Prepare(val format: AudioTapFormat) : Event()

    data class Buffer(
      val bytes: Int,
      val ptsUs: Long,
      val droppedFrames: Int,
      val firstLeft: Short,
      val firstRight: Short,
    ) : Event()

    data object Reset : Event()
  }

  private class RecordingConsumer(
    private val onPrepareHook: (() -> Unit)? = null,
    private val onBufferHook: ((ByteBuffer) -> Unit)? = null,
    private val onEventHook: ((Event) -> Unit)? = null,
  ) : AudioTapConsumer {
    val events = mutableListOf<Event>()
    val threadNames = mutableListOf<String>()

    override fun onPrepare(format: AudioTapFormat) {
      synchronized(this) {
        threadNames.add(Thread.currentThread().name)
        val ev = Event.Prepare(format)
        events.add(ev)
        onEventHook?.invoke(ev)
      }
      onPrepareHook?.invoke()
    }

    override fun onBuffer(buffer: ByteBuffer, presentationTimeUs: Long, droppedFrames: Int) {
      onBufferHook?.invoke(buffer)
      val remaining = buffer.remaining()
      val dup = buffer.duplicate().order(buffer.order())
      val left = if (dup.remaining() >= 2) dup.short else 0
      val right = if (dup.remaining() >= 2) dup.short else left
      // Advance the view to verify sibling consumers receive independent positions.
      buffer.position(buffer.limit())
      synchronized(this) {
        threadNames.add(Thread.currentThread().name)
        val ev = Event.Buffer(remaining, presentationTimeUs, droppedFrames, left, right)
        events.add(ev)
        onEventHook?.invoke(ev)
      }
    }

    override fun onReset() {
      synchronized(this) {
        threadNames.add(Thread.currentThread().name)
        events.add(Event.Reset)
        onEventHook?.invoke(Event.Reset)
      }
    }

    fun snapshot(): List<Event> = synchronized(this) { events.toList() }
  }

  /** @canon spec-a-tap-attaches-only-while-a-consumer-is-subscribed */
  @Test
  fun `tap attaches only while a consumer is subscribed`() {
    val mainQueue = mutableListOf<Runnable>()
    val hub = AudioTapHub(postToMain = { mainQueue.add(it) }, startThread = false)
    val demandLog = mutableListOf<Boolean>()
    val engine = Any()

    val reg = hub.register(engine) { demandLog.add(it) }
    assertNotNull(reg)
    assertFalse(reg!!.hasConsumers)
    assertNull(hub.ringFor(engine))
    assertEquals(emptyList<Boolean>(), demandLog)

    val c1 = RecordingConsumer()
    val c2 = RecordingConsumer()

    val sub1 = hub.subscribe(c1)
    assertNotNull(hub.ringFor(engine))
    drainMain(mainQueue)
    assertEquals(listOf(true), demandLog)

    val ringBeforeSecond = hub.ringFor(engine)
    val sub2 = hub.subscribe(c2)
    drainMain(mainQueue)
    assertEquals(listOf(true), demandLog)
    assertTrue(hub.ringFor(engine) === ringBeforeSecond)

    sub1.cancel()
    sub1.cancel() // idempotent
    drainMain(mainQueue)
    assertEquals(listOf(true), demandLog)
    assertNotNull(hub.ringFor(engine))

    sub2.close()
    drainMain(mainQueue)
    assertEquals(listOf(true, false), demandLog)
    assertNull(hub.ringFor(engine))
    assertTrue(ringBeforeSecond!!.isInvalidated)

    hub.unregister(engine)
    val sub3 = hub.subscribe(c1)
    val engine2 = Any()
    val reg2 = hub.register(engine2) { demandLog.add(it) }
    assertTrue(reg2!!.hasConsumers)
    assertNotNull(hub.ringFor(engine2))
    sub3.cancel()
    drainMain(mainQueue)
    assertEquals(listOf(true, false, false), demandLog)
  }

  @Test
  fun `dropped subscription token detaches and restores demand on gc even while consumer is reachable`() {
    val mainQueue = mutableListOf<Runnable>()
    val hub = AudioTapHub(postToMain = { mainQueue.add(it) }, startThread = false)
    val demandLog = mutableListOf<Boolean>()
    val engine = Any()
    hub.register(engine) { demandLog.add(it) }

    val retainedConsumer = RecordingConsumer()
    val tokenRef = subscribeDroppingToken(hub, retainedConsumer)
    drainMain(mainQueue)
    assertEquals(listOf(true), demandLog)
    assertNotNull(hub.ringFor(engine))

    awaitGarbageCollection(tokenRef)

    // Idle beginSession detects the GC'd token, detaches the ring, and notifies demand = false.
    assertNull(hub.beginSession(engine, stereo48k))
    drainMain(mainQueue)
    assertNull(hub.ringFor(engine))
    assertEquals(listOf(true, false), demandLog)
    // Keep retainedConsumer strongly reachable past GC to prove token GC alone detaches.
    assertEquals(emptyList<Event>(), retainedConsumer.snapshot())
    hub.unregister(engine)
  }

  /** @canon spec-a-consumer-sees-prepare-before-buffers-and-reset-on-stream-change */
  @Test
  fun `consumer sees prepare before buffers and reset on stream change`() {
    val hub = AudioTapHub(postToMain = { it.run() }, startThread = false)
    val engine = Any()
    hub.register(engine) {}
    val consumer = RecordingConsumer()
    val sub = hub.subscribe(consumer)
    try {
      val s1 = hub.beginSession(engine, stereo48k)!!
      val ring = s1.ring!!
      assertTrue(ring.write(pcm16Buffer(64, 100, -200), 1_000L, s1.id, stereo48k))
      hub.deliver()

      assertEquals(
        listOf(Event.Prepare(stereo48k), Event.Buffer(256, 1_000L, 0, 100, -200)),
        consumer.snapshot(),
      )

      val late = RecordingConsumer()
      val lateSub = hub.subscribe(late)
      try {
        assertTrue(ring.write(pcm16Buffer(32, 300, -400), 2_000L, s1.id, stereo48k))
        hub.deliver()
        assertEquals(
          listOf(Event.Prepare(stereo48k), Event.Buffer(128, 2_000L, 0, 300, -400)),
          late.snapshot(),
        )
      } finally {
        lateSub.cancel()
      }

      hub.endSession(engine, s1.id)
      hub.deliver()
      assertEquals(Event.Reset, consumer.snapshot().last())

      val s2 = hub.beginSession(engine, mono44k)!!
      val monoBuf = ByteBuffer.allocateDirect(64).order(ByteOrder.nativeOrder())
      repeat(32) { monoBuf.putShort(777) }
      monoBuf.flip()
      assertTrue(ring.write(monoBuf, 5_000L, s2.id, mono44k))
      hub.deliver()

      assertEquals(
        listOf(
          Event.Prepare(stereo48k),
          Event.Buffer(256, 1_000L, 0, 100, -200),
          Event.Buffer(128, 2_000L, 0, 300, -400),
          Event.Reset,
          Event.Prepare(mono44k),
          Event.Buffer(64, 5_000L, 0, 777, 777),
        ),
        consumer.snapshot(),
      )
    } finally {
      sub.cancel()
      hub.unregister(engine)
    }
  }

  /** @canon spec-a-superseded-stream-cannot-deliver-to-its-successor */
  @Test
  fun `superseded stream cannot deliver to its successor`() {
    val hub = AudioTapHub(postToMain = { it.run() }, startThread = false)
    val engine1 = Any()
    val engine2 = Any()
    assertNotNull(hub.register(engine1) {})
    assertNull(hub.register(engine2) {})

    val consumer = RecordingConsumer()
    val sub = hub.subscribe(consumer)
    try {
      val s1 = hub.beginSession(engine1, stereo48k)!!
      val ring1 = s1.ring!!
      hub.deliver()
      assertEquals(listOf(Event.Prepare(stereo48k)), consumer.snapshot())

      assertTrue(ring1.write(pcm16Buffer(32, 999, 999), 100L, s1.id, stereo48k))
      val s2 = hub.beginSession(engine1, stereo48k)!!
      hub.endSession(engine1, s1.id)
      assertTrue(ring1.write(pcm16Buffer(32, 111, -111), 200L, s2.id, stereo48k))
      hub.deliver()

      assertEquals(
        listOf(
          Event.Prepare(stereo48k),
          Event.Reset,
          Event.Prepare(stereo48k),
          Event.Buffer(128, 200L, 0, 111, -111),
        ),
        consumer.snapshot(),
      )

      hub.unregister(engine1)
      assertNull(hub.beginSession(engine1, stereo48k))
      assertFalse(ring1.write(pcm16Buffer(32, 888, 888), 300L, s2.id, stereo48k))
      assertNotNull(hub.register(engine2) {})
      val s3 = hub.beginSession(engine2, mono44k)!!
      val ring2 = s3.ring!!
      val monoBuf = ByteBuffer.allocateDirect(32).order(ByteOrder.nativeOrder())
      repeat(16) { monoBuf.putShort(222) }
      monoBuf.flip()
      assertTrue(ring2.write(monoBuf, 400L, s3.id, mono44k))
      hub.deliver()

      assertEquals(
        listOf(
          Event.Prepare(stereo48k),
          Event.Reset,
          Event.Prepare(stereo48k),
          Event.Buffer(128, 200L, 0, 111, -111),
          Event.Reset,
          Event.Prepare(mono44k),
          Event.Buffer(32, 400L, 0, 222, 222),
        ),
        consumer.snapshot(),
      )
    } finally {
      sub.cancel()
      hub.unregister(engine2)
    }
  }

  /** @canon spec-multiple-consumers-share-one-tap */
  @Test
  fun `multiple consumers share one tap with read-only isolated buffer views`() {
    val hub = AudioTapHub(postToMain = { it.run() }, startThread = false)
    val demandLog = mutableListOf<Boolean>()
    val engine = Any()
    hub.register(engine) { demandLog.add(it) }

    val assertReadOnly: (ByteBuffer) -> Unit = { buf ->
      assertTrue(buf.isReadOnly)
      assertEquals(0, buf.position())
      try {
        buf.put(0, 0)
        fail("Expected ReadOnlyBufferException")
      } catch (_: ReadOnlyBufferException) {}
    }
    val c1 = RecordingConsumer(onBufferHook = assertReadOnly)
    val c2 = RecordingConsumer(onBufferHook = assertReadOnly)
    val sub1 = hub.subscribe(c1)
    val sub2 = hub.subscribe(c2)
    try {
      assertEquals(listOf(true), demandLog)
      val started = hub.beginSession(engine, stereo48k)!!
      assertTrue(started.ring!!.write(pcm16Buffer(64, 500, -500), 42L, started.id, stereo48k))
      hub.deliver()
      hub.endSession(engine, started.id)
      hub.deliver()

      val expected =
        listOf(Event.Prepare(stereo48k), Event.Buffer(256, 42L, 0, 500, -500), Event.Reset)
      assertEquals(expected, c1.snapshot())
      assertEquals(expected, c2.snapshot())
    } finally {
      sub1.cancel()
      sub2.cancel()
      hub.unregister(engine)
    }
  }

  /** @canon spec-buffers-deliver-off-the-audio-thread-in-order */
  @Test
  fun `buffers deliver off the audio thread in stream order`() {
    val hub =
      AudioTapHub(
        postToMain = { it.run() },
        startThread = true,
        ringFactory = { AudioTapRing(slotCount = 256) },
      )
    val engine = Any()
    hub.register(engine) {}

    val bufferCount = 120
    val allEventsLatch = CountDownLatch(bufferCount + 2) // prepare + buffers + reset
    val onDeliveryThreadFlags = mutableListOf<Boolean>()
    val consumer =
      RecordingConsumer(
        onEventHook = {
          synchronized(onDeliveryThreadFlags) { onDeliveryThreadFlags.add(hub.isOnDeliveryThread) }
          allEventsLatch.countDown()
        }
      )
    val sub = hub.subscribe(consumer)
    try {
      val started = hub.beginSession(engine, stereo48k)!!
      val ring = started.ring!!
      val writerName = "test-audio-writer"
      val writerDone = CountDownLatch(1)
      Thread(
          {
            for (i in 0 until bufferCount) {
              assertTrue(
                ring.write(
                  pcm16Buffer(32, i.toShort(), (-i).toShort()),
                  i * 1_000L,
                  started.id,
                  stereo48k,
                )
              )
            }
            writerDone.countDown()
          },
          writerName,
        )
        .start()

      assertTrue(writerDone.await(5, TimeUnit.SECONDS))
      val deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(5)
      while (consumer.snapshot().size < bufferCount + 1) {
        assertTrue(System.nanoTime() < deadline)
        Thread.sleep(5)
      }
      hub.endSession(engine, started.id)
      assertTrue(allEventsLatch.await(5, TimeUnit.SECONDS))

      assertTrue(onDeliveryThreadFlags.all { it })
      assertTrue(consumer.threadNames.all { it == "com.audiobrowser.audio-tap" })
      assertTrue(consumer.threadNames.none { it == writerName })

      val expected = buildList {
        add(Event.Prepare(stereo48k))
        for (i in 0 until bufferCount) {
          add(Event.Buffer(128, i * 1_000L, 0, i.toShort(), (-i).toShort()))
        }
        add(Event.Reset)
      }
      assertEquals(expected, consumer.snapshot())
    } finally {
      sub.cancel()
      hub.unregister(engine)
    }
  }

  @Test
  fun `reentrant cancel and throwing consumer never stall sibling consumers`() {
    val hub = AudioTapHub(postToMain = { it.run() }, startThread = false)
    val engine = Any()
    hub.register(engine) {}

    val selfCancellingSub = AtomicReference<AudioTapSubscription>()
    val selfCancelling = RecordingConsumer(onPrepareHook = { selfCancellingSub.get()?.cancel() })
    val throwing =
      object : AudioTapConsumer {
        override fun onPrepare(format: AudioTapFormat) = throw RuntimeException("prepare boom")

        override fun onBuffer(buffer: ByteBuffer, presentationTimeUs: Long, droppedFrames: Int) =
          throw RuntimeException("buffer boom")

        override fun onReset() = throw RuntimeException("reset boom")
      }
    val healthy = RecordingConsumer()

    val subSelf = hub.subscribe(selfCancelling).also { selfCancellingSub.set(it) }
    val subThrow = hub.subscribe(throwing)
    val subHealthy = hub.subscribe(healthy)
    try {
      val started = hub.beginSession(engine, stereo48k)!!
      assertTrue(started.ring!!.write(pcm16Buffer(32, 42, -42), 10L, started.id, stereo48k))
      hub.deliver()
      hub.endSession(engine, started.id)
      hub.deliver()

      assertEquals(listOf(Event.Prepare(stereo48k)), selfCancelling.snapshot())
      assertEquals(
        listOf(Event.Prepare(stereo48k), Event.Buffer(128, 10L, 0, 42, -42), Event.Reset),
        healthy.snapshot(),
      )
    } finally {
      subSelf.cancel()
      subThrow.cancel()
      subHealthy.cancel()
      hub.unregister(engine)
    }
  }

  @Test
  fun `rapid subscribe and cancel before main runs produces no spurious offload toggle`() {
    val mainQueue = mutableListOf<Runnable>()
    val hub = AudioTapHub(postToMain = { mainQueue.add(it) }, startThread = false)
    val demandLog = mutableListOf<Boolean>()
    val engine = Any()
    hub.register(engine) { demandLog.add(it) }

    val sub = hub.subscribe(RecordingConsumer())
    sub.cancel()
    drainMain(mainQueue)
    assertEquals(emptyList<Boolean>(), demandLog)
  }

  @Test
  fun `rapid unsubscribe and resubscribe coalesces demand and invalidates prior session`() {
    val mainQueue = mutableListOf<Runnable>()
    val hub = AudioTapHub(postToMain = { mainQueue.add(it) }, startThread = false)
    val demandLog = mutableListOf<Boolean>()
    val engine = Any()
    hub.register(engine) { demandLog.add(it) }

    val c1 = RecordingConsumer()
    val sub1 = hub.subscribe(c1)
    drainMain(mainQueue)
    assertEquals(listOf(true), demandLog)

    val s1 = hub.beginSession(engine, stereo48k)!!
    hub.deliver()
    assertEquals(listOf(Event.Prepare(stereo48k)), c1.snapshot())

    val c2 = RecordingConsumer()
    sub1.cancel()
    val sub2 = hub.subscribe(c2)
    drainMain(mainQueue)
    assertEquals(listOf(true), demandLog)
    assertFalse(hub.isActiveSession(s1.id))

    val s2 = hub.beginSession(engine, stereo48k)!!
    assertTrue(s2.ring!!.write(pcm16Buffer(32, 321, -321), 500L, s2.id, stereo48k))
    hub.deliver()
    assertEquals(
      listOf(Event.Prepare(stereo48k), Event.Buffer(128, 500L, 0, 321, -321)),
      c2.snapshot(),
    )
    sub2.cancel()
    hub.unregister(engine)
  }

  private fun subscribeDroppingToken(
    hub: AudioTapHub,
    consumer: AudioTapConsumer,
  ): WeakReference<AudioTapSubscription> = WeakReference(hub.subscribe(consumer))

  private fun awaitGarbageCollection(ref: WeakReference<*>) {
    repeat(50) {
      System.gc()
      if (ref.get() == null) return
      Thread.sleep(20)
    }
    assertNull("Expected reference to be garbage-collected", ref.get())
  }

  private fun drainMain(queue: MutableList<Runnable>) {
    while (queue.isNotEmpty()) {
      queue.removeAt(0).run()
    }
  }
}
