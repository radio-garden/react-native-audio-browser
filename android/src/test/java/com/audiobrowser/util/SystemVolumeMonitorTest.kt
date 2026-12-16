package com.audiobrowser.util

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.media.AudioManager
import android.os.Looper
import java.util.concurrent.CountDownLatch
import java.util.concurrent.Executor
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicInteger
import java.util.concurrent.atomic.AtomicReference
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.mockito.ArgumentMatchers.any
import org.mockito.Mockito.mock
import org.mockito.Mockito.never
import org.mockito.Mockito.times
import org.mockito.Mockito.verify
import org.mockito.Mockito.`when`
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

private const val TIMEOUT_SEC = 5L

private fun idleMain() = shadowOf(Looper.getMainLooper()).idle()

private fun awaitMain(timeoutMs: Long = 5_000L, condition: () -> Boolean) {
  val deadline = System.nanoTime() + TimeUnit.MILLISECONDS.toNanos(timeoutMs)
  while (System.nanoTime() < deadline) {
    idleMain()
    if (condition()) return
    Thread.sleep(5)
  }
  idleMain()
  assertTrue("Timed out waiting for main-thread condition", condition())
}

private fun volumeChangedIntent(streamType: Int? = AudioManager.STREAM_MUSIC): Intent {
  val intent = Intent("android.media.VOLUME_CHANGED_ACTION")
  if (streamType != null) {
    intent.putExtra("android.media.EXTRA_VOLUME_STREAM_TYPE", streamType)
  }
  return intent
}

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [32])
class SystemVolumeMonitorTest {
  private val latchesToRelease = mutableListOf<CountDownLatch>()
  private val executorsToShutdown = mutableListOf<ExecutorService>()
  private val monitorsToDestroy = mutableListOf<SystemVolumeMonitor>()

  @After
  fun tearDown() {
    latchesToRelease.forEach { while (it.count > 0) it.countDown() }
    monitorsToDestroy.forEach { it.destroy() }
    idleMain()
    executorsToShutdown.forEach {
      it.shutdown()
      it.awaitTermination(TIMEOUT_SEC, TimeUnit.SECONDS)
    }
  }

  private fun track(monitor: SystemVolumeMonitor): SystemVolumeMonitor {
    monitorsToDestroy.add(monitor)
    return monitor
  }

  private fun track(latch: CountDownLatch): CountDownLatch {
    latchesToRelease.add(latch)
    return latch
  }

  private fun singleThreadWorker(): ExecutorService {
    val service = Executors.newSingleThreadExecutor()
    executorsToShutdown.add(service)
    return service
  }

  private fun contextWith(
    audioManager: AudioManager
  ): Pair<Context, AtomicReference<BroadcastReceiver?>> {
    val context = mock(Context::class.java)
    val capturedReceiver = AtomicReference<BroadcastReceiver?>()
    `when`(context.getSystemService(Context.AUDIO_SERVICE)).thenReturn(audioManager)
    `when`(
        context.registerReceiver(any(BroadcastReceiver::class.java), any(IntentFilter::class.java))
      )
      .thenAnswer { invocation ->
        capturedReceiver.set(invocation.getArgument(0))
        null
      }
    return context to capturedReceiver
  }

  @Test
  fun `BroadcastReceiver reads AudioManager off the main thread and delivers onVolumeChanged on main`() {
    val mainThread = Thread.currentThread()
    val audioManager = mock(AudioManager::class.java)
    val getVolumeThread = AtomicReference<Thread?>()
    val getMaxVolumeThread = AtomicReference<Thread?>()

    `when`(audioManager.getStreamVolume(AudioManager.STREAM_MUSIC)).thenAnswer {
      getVolumeThread.set(Thread.currentThread())
      6
    }
    `when`(audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC)).thenAnswer {
      getMaxVolumeThread.set(Thread.currentThread())
      15
    }

    val (context, capturedReceiver) = contextWith(audioManager)
    val monitor = track(SystemVolumeMonitor(context))
    val emitThread = AtomicReference<Thread?>()
    val emitted = mutableListOf<Double>()
    monitor.setOnVolumeChanged { volume ->
      emitThread.set(Thread.currentThread())
      emitted.add(volume)
    }

    val receiver = capturedReceiver.get()
    assertNotNull(receiver)
    receiver!!.onReceive(context, volumeChangedIntent())
    awaitMain { emitted.isNotEmpty() }

    assertEquals(listOf(6.0 / 15.0), emitted)
    assertEquals(mainThread, emitThread.get())
    assertNotNull(getVolumeThread.get())
    assertNotEquals(mainThread, getVolumeThread.get())
    assertNotNull(getMaxVolumeThread.get())
    assertNotEquals(mainThread, getMaxVolumeThread.get())
  }

  @Test
  fun `a blocked AudioManager read does not block onReceive and coalesces concurrent broadcasts`() {
    val audioManager = mock(AudioManager::class.java)
    val firstReadEntered = track(CountDownLatch(1))
    val releaseFirstRead = track(CountDownLatch(1))
    val getVolumeCalls = AtomicInteger(0)
    val currentVolume = AtomicInteger(3)

    `when`(audioManager.getStreamVolume(AudioManager.STREAM_MUSIC)).thenAnswer {
      val call = getVolumeCalls.incrementAndGet()
      // Snapshot before blocking so Call 1 returns 3 and Call 2 returns 12.
      val value = currentVolume.get()
      if (call == 1) {
        firstReadEntered.countDown()
        releaseFirstRead.await(TIMEOUT_SEC, TimeUnit.SECONDS)
      }
      value
    }
    `when`(audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC)).thenReturn(15)

    val (context, capturedReceiver) = contextWith(audioManager)
    val monitor = track(SystemVolumeMonitor(context))
    val emitted = mutableListOf<Double>()
    monitor.setOnVolumeChanged { emitted.add(it) }

    val receiver = capturedReceiver.get()!!
    receiver.onReceive(context, volumeChangedIntent())
    assertTrue(firstReadEntered.await(TIMEOUT_SEC, TimeUnit.SECONDS))

    currentVolume.set(12)
    repeat(5) { receiver.onReceive(context, volumeChangedIntent()) }

    releaseFirstRead.countDown()
    awaitMain { emitted.size == 2 }

    assertEquals(listOf(3.0 / 15.0, 12.0 / 15.0), emitted)
    assertEquals(2, getVolumeCalls.get())
  }

  @Test
  fun `non-music stream broadcasts are ignored without reading AudioManager`() {
    val audioManager = mock(AudioManager::class.java)
    val (context, capturedReceiver) = contextWith(audioManager)
    val monitor = track(SystemVolumeMonitor(context, Executor(Runnable::run)))
    val emitted = mutableListOf<Double>()
    monitor.setOnVolumeChanged { emitted.add(it) }

    val receiver = capturedReceiver.get()!!
    receiver.onReceive(context, volumeChangedIntent(AudioManager.STREAM_RING))
    receiver.onReceive(context, volumeChangedIntent(null))
    idleMain()

    assertTrue(emitted.isEmpty())
    verify(audioManager, never()).getStreamVolume(AudioManager.STREAM_MUSIC)
    verify(audioManager, never()).getStreamMaxVolume(AudioManager.STREAM_MUSIC)
  }

  @Test
  fun `destroy while a read is in flight drops the late callback, skips remaining IPC, and unregisters once`() {
    val audioManager = mock(AudioManager::class.java)
    val worker = singleThreadWorker()
    val firstReadEntered = track(CountDownLatch(1))
    val releaseFirstRead = track(CountDownLatch(1))

    `when`(audioManager.getStreamVolume(AudioManager.STREAM_MUSIC)).thenAnswer {
      firstReadEntered.countDown()
      releaseFirstRead.await(TIMEOUT_SEC, TimeUnit.SECONDS)
      5
    }
    `when`(audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC)).thenReturn(10)

    val (context, capturedReceiver) = contextWith(audioManager)
    val monitor = track(SystemVolumeMonitor(context, worker))
    val emitted = mutableListOf<Double>()
    monitor.setOnVolumeChanged { emitted.add(it) }

    val receiver = capturedReceiver.get()!!
    receiver.onReceive(context, volumeChangedIntent())
    assertTrue(firstReadEntered.await(TIMEOUT_SEC, TimeUnit.SECONDS))

    // Queue a coalesced read while the first is blocked.
    receiver.onReceive(context, volumeChangedIntent())

    monitor.destroy()
    monitor.destroy()

    releaseFirstRead.countDown()
    worker.submit {}.get(TIMEOUT_SEC, TimeUnit.SECONDS)
    idleMain()

    assertTrue("Expected no emission after destroy, got $emitted", emitted.isEmpty())
    verify(audioManager, times(1)).getStreamVolume(AudioManager.STREAM_MUSIC)
    verify(audioManager, never()).getStreamMaxVolume(AudioManager.STREAM_MUSIC)
    verify(context, times(1)).unregisterReceiver(receiver)
  }

  @Test
  fun `destroy before a queued worker read runs skips AudioManager IPC completely`() {
    val audioManager = mock(AudioManager::class.java)
    val queued = mutableListOf<Runnable>()
    val (context, capturedReceiver) = contextWith(audioManager)
    val monitor = track(SystemVolumeMonitor(context, Executor { queued.add(it) }))
    val emitted = mutableListOf<Double>()
    monitor.setOnVolumeChanged { emitted.add(it) }

    capturedReceiver.get()!!.onReceive(context, volumeChangedIntent())
    monitor.destroy()
    queued.forEach(Runnable::run)
    idleMain()

    assertTrue(emitted.isEmpty())
    verify(audioManager, never()).getStreamVolume(AudioManager.STREAM_MUSIC)
    verify(audioManager, never()).getStreamMaxVolume(AudioManager.STREAM_MUSIC)
  }

  @Test
  fun `broadcast delivered after destroy neither reads AudioManager nor invokes onVolumeChanged`() {
    val audioManager = mock(AudioManager::class.java)
    val (context, capturedReceiver) = contextWith(audioManager)
    val monitor = track(SystemVolumeMonitor(context, Executor(Runnable::run)))
    val emitted = mutableListOf<Double>()
    monitor.setOnVolumeChanged { emitted.add(it) }

    monitor.destroy()
    capturedReceiver.get()!!.onReceive(context, volumeChangedIntent())
    idleMain()

    assertTrue(emitted.isEmpty())
    verify(audioManager, never()).getStreamVolume(AudioManager.STREAM_MUSIC)
    verify(audioManager, never()).getStreamMaxVolume(AudioManager.STREAM_MUSIC)
  }

  @Test
  fun `destroy clears a pending main-thread callback before it runs`() {
    val audioManager = mock(AudioManager::class.java)
    `when`(audioManager.getStreamVolume(AudioManager.STREAM_MUSIC)).thenReturn(5)
    `when`(audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC)).thenReturn(10)

    val (context, capturedReceiver) = contextWith(audioManager)
    val monitor = track(SystemVolumeMonitor(context, Executor(Runnable::run)))
    val emitted = mutableListOf<Double>()
    monitor.setOnVolumeChanged { emitted.add(it) }

    capturedReceiver.get()!!.onReceive(context, volumeChangedIntent())
    monitor.destroy()
    idleMain()

    assertTrue("Expected pending callback to be dropped, got $emitted", emitted.isEmpty())
  }

  @Test
  fun `an AudioManager exception does not break subsequent volume reads`() {
    val audioManager = mock(AudioManager::class.java)
    val calls = AtomicInteger(0)
    `when`(audioManager.getStreamVolume(AudioManager.STREAM_MUSIC)).thenAnswer {
      if (calls.incrementAndGet() == 1) {
        throw RuntimeException("AudioService died")
      }
      7
    }
    `when`(audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC)).thenReturn(10)

    val (context, capturedReceiver) = contextWith(audioManager)
    val monitor = track(SystemVolumeMonitor(context, Executor(Runnable::run)))
    val emitted = mutableListOf<Double>()
    monitor.setOnVolumeChanged { emitted.add(it) }

    val receiver = capturedReceiver.get()!!
    receiver.onReceive(context, volumeChangedIntent())
    idleMain()
    assertTrue(emitted.isEmpty())

    receiver.onReceive(context, volumeChangedIntent())
    idleMain()
    assertEquals(listOf(0.7), emitted)
  }

  @Test
  fun `maxVolume of zero normalizes to 0_0`() {
    val audioManager = mock(AudioManager::class.java)
    `when`(audioManager.getStreamVolume(AudioManager.STREAM_MUSIC)).thenReturn(5)
    `when`(audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC)).thenReturn(0)

    val (context, capturedReceiver) = contextWith(audioManager)
    val monitor = track(SystemVolumeMonitor(context, Executor(Runnable::run)))
    val emitted = mutableListOf<Double>()
    monitor.setOnVolumeChanged { emitted.add(it) }

    assertEquals(0.0, monitor.getVolume(), 0.0)

    capturedReceiver.get()!!.onReceive(context, volumeChangedIntent())
    idleMain()
    assertEquals(listOf(0.0), emitted)
  }

  /** @canon spec-a-refused-volume-receiver-reports-no-volume-changes */
  @Test
  fun `a receiver the system refuses leaves volume events off, and destroy unregisters nothing`() {
    val context = mock(Context::class.java)
    `when`(context.getSystemService(Context.AUDIO_SERVICE))
      .thenReturn(mock(AudioManager::class.java))
    `when`(
        context.registerReceiver(any(BroadcastReceiver::class.java), any(IntentFilter::class.java))
      )
      .thenThrow(IllegalStateException("Too many receivers, total of 1000, registered for pid"))

    val monitor = SystemVolumeMonitor(context, Executor { it.run() })
    monitor.destroy()

    verify(context, never()).unregisterReceiver(any(BroadcastReceiver::class.java))
  }
}
