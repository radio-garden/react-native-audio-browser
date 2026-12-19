package com.audiobrowser.util

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioDeviceCallback
import android.media.AudioDeviceInfo
import android.media.AudioManager
import android.os.Build
import android.os.Handler
import android.os.Looper
import androidx.lifecycle.LifecycleOwner
import com.audiobrowser.RemoteOutputs
import com.margelo.nitro.audiobrowser.Output
import com.margelo.nitro.audiobrowser.OutputType
import java.time.Duration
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
import org.mockito.ArgumentMatchers.anyInt
import org.mockito.Mockito.doAnswer
import org.mockito.Mockito.mock
import org.mockito.Mockito.never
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

private fun fakeDevice(type: Int, productName: String): AudioDeviceInfo {
  val device = mock(AudioDeviceInfo::class.java)
  `when`(device.type).thenReturn(type)
  `when`(device.isSink).thenReturn(true)
  `when`(device.productName).thenReturn(productName)
  return device
}

private fun contextWith(audioManager: AudioManager): Context {
  val context = mock(Context::class.java)
  `when`(context.getSystemService(Context.AUDIO_SERVICE)).thenReturn(audioManager)
  return context
}

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [32])
class OutputMonitorLegacyThreadingTest {
  private val latchesToRelease = mutableListOf<CountDownLatch>()
  private val executorsToShutdown = mutableListOf<ExecutorService>()
  private val monitorsToDestroy = mutableListOf<OutputMonitor>()

  private val owner = mock(LifecycleOwner::class.java)
  private val kitchen = Output(type = OutputType.REMOTE, name = "Kitchen", external = true)

  @After
  fun tearDown() {
    latchesToRelease.forEach { while (it.count > 0) it.countDown() }
    monitorsToDestroy.forEach { it.destroy() }
    idleMain()
    executorsToShutdown.forEach {
      it.shutdown()
      it.awaitTermination(TIMEOUT_SEC, TimeUnit.SECONDS)
    }
    RemoteOutputs.setCurrent(null)
  }

  private fun track(monitor: OutputMonitor): OutputMonitor {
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

  @Test
  fun `AudioManager calls run off the main thread while onOutputChanged arrives on main`() {
    val mainThread = Thread.currentThread()
    val audioManager = mock(AudioManager::class.java)
    val registerThread = AtomicReference<Thread?>()
    val getDevicesThread = AtomicReference<Thread?>()
    val a2dpThread = AtomicReference<Thread?>()
    val unregisterThread = AtomicReference<Thread?>()
    val registered = track(CountDownLatch(1))
    val unregistered = track(CountDownLatch(1))
    val capturedCallback = AtomicReference<AudioDeviceCallback?>()

    doAnswer { invocation ->
        registerThread.set(Thread.currentThread())
        capturedCallback.set(invocation.getArgument(0))
        registered.countDown()
        null
      }
      .`when`(audioManager)
      .registerAudioDeviceCallback(any(AudioDeviceCallback::class.java), any(Handler::class.java))

    doAnswer {
        unregisterThread.set(Thread.currentThread())
        unregistered.countDown()
        null
      }
      .`when`(audioManager)
      .unregisterAudioDeviceCallback(any(AudioDeviceCallback::class.java))

    `when`(audioManager.getDevices(anyInt())).thenAnswer {
      getDevicesThread.set(Thread.currentThread())
      arrayOf(fakeDevice(AudioDeviceInfo.TYPE_BUILTIN_SPEAKER, "Speaker"))
    }
    @Suppress("DEPRECATION")
    `when`(audioManager.isBluetoothA2dpOn).thenAnswer {
      a2dpThread.set(Thread.currentThread())
      false
    }

    val monitor = track(OutputMonitor(contextWith(audioManager)))
    val emitThread = AtomicReference<Thread?>()
    val emitted = mutableListOf<Output>()
    monitor.setOnOutputChanged { output ->
      emitThread.set(Thread.currentThread())
      emitted.add(output)
    }

    monitor.start()
    idleMain()
    assertTrue(
      "registerAudioDeviceCallback timed out",
      registered.await(TIMEOUT_SEC, TimeUnit.SECONDS),
    )
    assertNotNull(registerThread.get())
    assertNotEquals(mainThread, registerThread.get())

    capturedCallback.get()!!.onAudioDevicesAdded(arrayOf())
    awaitMain { emitted.isNotEmpty() }

    assertEquals(OutputType.SPEAKER, emitted.last().type)
    assertEquals(mainThread, emitThread.get())
    assertNotNull(getDevicesThread.get())
    assertNotEquals(mainThread, getDevicesThread.get())
    assertNotNull(a2dpThread.get())
    assertNotEquals(mainThread, a2dpThread.get())

    monitor.destroy()
    idleMain()
    assertTrue(
      "unregisterAudioDeviceCallback timed out",
      unregistered.await(TIMEOUT_SEC, TimeUnit.SECONDS),
    )
    assertNotNull(unregisterThread.get())
    assertNotEquals(mainThread, unregisterThread.get())
  }

  @Test
  fun `a blocked AudioManager read does not block main and coalesces concurrent triggers`() {
    val audioManager = mock(AudioManager::class.java)
    val firstReadEntered = track(CountDownLatch(1))
    val releaseFirstRead = track(CountDownLatch(1))
    val getDevicesCalls = AtomicInteger(0)
    val currentDevice = AtomicReference(fakeDevice(AudioDeviceInfo.TYPE_BUILTIN_SPEAKER, "Speaker"))
    val registered = track(CountDownLatch(1))
    val capturedCallback = AtomicReference<AudioDeviceCallback?>()

    doAnswer { invocation ->
        capturedCallback.set(invocation.getArgument(0))
        registered.countDown()
        null
      }
      .`when`(audioManager)
      .registerAudioDeviceCallback(any(AudioDeviceCallback::class.java), any(Handler::class.java))

    `when`(audioManager.getDevices(anyInt())).thenAnswer {
      val call = getDevicesCalls.incrementAndGet()
      // Snapshot before blocking so Call 1 returns SPEAKER and only Call 2 can emit HEADPHONES.
      val device = currentDevice.get()
      if (call == 1) {
        firstReadEntered.countDown()
        releaseFirstRead.await(TIMEOUT_SEC, TimeUnit.SECONDS)
      }
      arrayOf(device)
    }
    @Suppress("DEPRECATION") `when`(audioManager.isBluetoothA2dpOn).thenReturn(false)

    val monitor = track(OutputMonitor(contextWith(audioManager)))
    val emitted = mutableListOf<Output>()
    monitor.setOnOutputChanged { emitted.add(it) }

    monitor.start()
    idleMain()
    assertTrue(registered.await(TIMEOUT_SEC, TimeUnit.SECONDS))

    monitor.onStart(owner)
    assertTrue(firstReadEntered.await(TIMEOUT_SEC, TimeUnit.SECONDS))

    currentDevice.set(fakeDevice(AudioDeviceInfo.TYPE_WIRED_HEADPHONES, "Headphones"))
    repeat(5) { capturedCallback.get()!!.onAudioDevicesAdded(arrayOf()) }

    releaseFirstRead.countDown()
    awaitMain { emitted.lastOrNull()?.type == OutputType.HEADPHONES }

    assertEquals(listOf(OutputType.SPEAKER, OutputType.HEADPHONES), emitted.map { it.type })
    assertEquals(2, getDevicesCalls.get())
  }

  @Test
  fun `selecting a remote output emits immediately while a local read is blocked and drops the stale local result`() {
    val audioManager = mock(AudioManager::class.java)
    val worker = singleThreadWorker()
    val firstReadEntered = track(CountDownLatch(1))
    val releaseFirstRead = track(CountDownLatch(1))

    `when`(audioManager.getDevices(anyInt())).thenAnswer {
      firstReadEntered.countDown()
      releaseFirstRead.await(TIMEOUT_SEC, TimeUnit.SECONDS)
      arrayOf(fakeDevice(AudioDeviceInfo.TYPE_BUILTIN_SPEAKER, "Speaker"))
    }
    @Suppress("DEPRECATION") `when`(audioManager.isBluetoothA2dpOn).thenReturn(false)

    val monitor = track(OutputMonitor(contextWith(audioManager), worker))
    val emitted = mutableListOf<Output>()
    monitor.setOnOutputChanged { emitted.add(it) }

    monitor.start()
    idleMain()
    monitor.onStart(owner)
    assertTrue(firstReadEntered.await(TIMEOUT_SEC, TimeUnit.SECONDS))

    RemoteOutputs.setCurrent(kitchen)
    assertEquals(listOf(kitchen), emitted)

    releaseFirstRead.countDown()
    worker.submit {}.get(TIMEOUT_SEC, TimeUnit.SECONDS)
    idleMain()

    assertEquals(listOf(kitchen), emitted)
  }

  @Test
  fun `a stale local read started before a remote detour is dropped after returning to local`() {
    val audioManager = mock(AudioManager::class.java)
    val worker = singleThreadWorker()
    val firstReadEntered = track(CountDownLatch(1))
    val releaseFirstRead = track(CountDownLatch(1))
    val calls = AtomicInteger(0)

    `when`(audioManager.getDevices(anyInt())).thenAnswer {
      if (calls.incrementAndGet() == 1) {
        firstReadEntered.countDown()
        releaseFirstRead.await(TIMEOUT_SEC, TimeUnit.SECONDS)
        // Empty so a leaked stale read would hit the PHONE_SPEAKER fallback while cached holds
        // kitchen.
        emptyArray()
      } else {
        arrayOf(fakeDevice(AudioDeviceInfo.TYPE_WIRED_HEADPHONES, "Headphones"))
      }
    }
    @Suppress("DEPRECATION") `when`(audioManager.isBluetoothA2dpOn).thenReturn(false)

    val monitor = track(OutputMonitor(contextWith(audioManager), worker))
    val emitted = mutableListOf<Output>()
    monitor.setOnOutputChanged { emitted.add(it) }

    monitor.start()
    idleMain()
    monitor.onStart(owner)
    assertTrue(firstReadEntered.await(TIMEOUT_SEC, TimeUnit.SECONDS))

    RemoteOutputs.setCurrent(kitchen)
    RemoteOutputs.setCurrent(null)

    releaseFirstRead.countDown()
    worker.submit {}.get(TIMEOUT_SEC, TimeUnit.SECONDS)
    idleMain()

    assertEquals(listOf(OutputType.REMOTE, OutputType.HEADPHONES), emitted.map { it.type })
  }

  @Test
  fun `destroy while a read is in flight drops the late emission and unregisters off main`() {
    val mainThread = Thread.currentThread()
    val audioManager = mock(AudioManager::class.java)
    val firstReadEntered = track(CountDownLatch(1))
    val releaseFirstRead = track(CountDownLatch(1))
    val unregistered = track(CountDownLatch(1))
    val unregisterThread = AtomicReference<Thread?>()

    doAnswer {
        unregisterThread.set(Thread.currentThread())
        unregistered.countDown()
        null
      }
      .`when`(audioManager)
      .unregisterAudioDeviceCallback(any(AudioDeviceCallback::class.java))

    `when`(audioManager.getDevices(anyInt())).thenAnswer {
      firstReadEntered.countDown()
      releaseFirstRead.await(TIMEOUT_SEC, TimeUnit.SECONDS)
      arrayOf(fakeDevice(AudioDeviceInfo.TYPE_BUILTIN_SPEAKER, "Speaker"))
    }
    @Suppress("DEPRECATION") `when`(audioManager.isBluetoothA2dpOn).thenReturn(false)

    val monitor = track(OutputMonitor(contextWith(audioManager)))
    val emitted = mutableListOf<Output>()
    monitor.setOnOutputChanged { emitted.add(it) }

    monitor.start()
    idleMain()
    monitor.onStart(owner)
    assertTrue(firstReadEntered.await(TIMEOUT_SEC, TimeUnit.SECONDS))

    monitor.destroy()
    idleMain()

    releaseFirstRead.countDown()
    assertTrue(unregistered.await(TIMEOUT_SEC, TimeUnit.SECONDS))
    idleMain()

    assertTrue("Expected no emission after destroy, got $emitted", emitted.isEmpty())
    assertNotNull(unregisterThread.get())
    assertNotEquals(mainThread, unregisterThread.get())
  }

  @Test
  fun `on API below 33, foregrounding reads once and schedules no poll loop`() {
    val audioManager = mock(AudioManager::class.java)
    val getDevicesCalls = AtomicInteger(0)
    `when`(audioManager.getDevices(anyInt())).thenAnswer {
      getDevicesCalls.incrementAndGet()
      arrayOf(fakeDevice(AudioDeviceInfo.TYPE_BUILTIN_SPEAKER, "Speaker"))
    }
    @Suppress("DEPRECATION") `when`(audioManager.isBluetoothA2dpOn).thenReturn(false)

    val monitor = track(OutputMonitor(contextWith(audioManager), Executor(Runnable::run)))
    monitor.start()
    idleMain()
    monitor.onStart(owner)
    idleMain()

    assertEquals(1, getDevicesCalls.get())

    shadowOf(Looper.getMainLooper()).idleFor(Duration.ofSeconds(5))
    assertEquals(1, getDevicesCalls.get())
  }

  @Test
  fun `an AudioManager exception does not break subsequent reads`() {
    val audioManager = mock(AudioManager::class.java)
    val calls = AtomicInteger(0)
    `when`(audioManager.getDevices(anyInt())).thenAnswer {
      if (calls.incrementAndGet() == 1) {
        throw RuntimeException("AudioService died")
      }
      arrayOf(fakeDevice(AudioDeviceInfo.TYPE_BUILTIN_SPEAKER, "Speaker"))
    }
    @Suppress("DEPRECATION") `when`(audioManager.isBluetoothA2dpOn).thenReturn(false)

    val monitor = track(OutputMonitor(contextWith(audioManager), Executor(Runnable::run)))
    val emitted = mutableListOf<Output>()
    monitor.setOnOutputChanged { emitted.add(it) }

    monitor.start()
    idleMain()
    monitor.onStart(owner)
    idleMain()
    assertTrue(emitted.isEmpty())

    monitor.onStart(owner)
    idleMain()
    assertEquals(OutputType.SPEAKER, emitted.last().type)
  }

  @Test
  fun `current falls back to phone speaker after leaving remote while the async local read has not settled`() {
    val audioManager = mock(AudioManager::class.java)
    `when`(audioManager.getDevices(anyInt())).thenReturn(emptyArray())
    @Suppress("DEPRECATION") `when`(audioManager.isBluetoothA2dpOn).thenReturn(false)

    // Never drained so cached still holds kitchen when current is read.
    val queued = mutableListOf<Runnable>()
    val monitor = track(OutputMonitor(contextWith(audioManager), Executor { queued.add(it) }))
    monitor.start()
    idleMain()

    RemoteOutputs.setCurrent(kitchen)
    assertEquals(kitchen, monitor.current)

    RemoteOutputs.setCurrent(null)
    val expectedSpeaker = Output(type = OutputType.SPEAKER, name = Build.MODEL, external = false)
    assertEquals(expectedSpeaker, monitor.current)
  }

  @Test
  fun `destroy before worker registration runs skips both register and unregister`() {
    val audioManager = mock(AudioManager::class.java)
    val queued = mutableListOf<Runnable>()
    val monitor = track(OutputMonitor(contextWith(audioManager), Executor { queued.add(it) }))

    monitor.start()
    idleMain()
    monitor.destroy()
    idleMain()
    queued.forEach(Runnable::run)

    verify(audioManager, never())
      .registerAudioDeviceCallback(any(AudioDeviceCallback::class.java), any(Handler::class.java))
    verify(audioManager, never())
      .unregisterAudioDeviceCallback(any(AudioDeviceCallback::class.java))
  }
}

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33])
class OutputMonitorRouteThreadingTest {
  private val monitorsToDestroy = mutableListOf<OutputMonitor>()
  private val owner = mock(LifecycleOwner::class.java)

  @After
  fun tearDown() {
    monitorsToDestroy.forEach { it.destroy() }
    idleMain()
    RemoteOutputs.setCurrent(null)
  }

  @Test
  fun `API 33 reads and foreground polls run off main and onStop halts polling`() {
    val mainThread = Thread.currentThread()
    val audioManager = mock(AudioManager::class.java)
    val calls = AtomicInteger(0)
    val callThreads = mutableListOf<Thread>()
    val secondCallDone = CountDownLatch(1)
    val currentDevice = AtomicReference(fakeDevice(AudioDeviceInfo.TYPE_BUILTIN_SPEAKER, "Speaker"))

    `when`(audioManager.getAudioDevicesForAttributes(any(AudioAttributes::class.java))).thenAnswer {
      synchronized(callThreads) { callThreads.add(Thread.currentThread()) }
      val n = calls.incrementAndGet()
      val device = currentDevice.get()
      if (n >= 2) secondCallDone.countDown()
      listOf(device)
    }

    val monitor = OutputMonitor(contextWith(audioManager)).also(monitorsToDestroy::add)
    val emitted = mutableListOf<Output>()
    val emitThreads = mutableListOf<Thread>()
    monitor.setOnOutputChanged { output ->
      emitThreads.add(Thread.currentThread())
      emitted.add(output)
    }

    monitor.start()
    idleMain()
    monitor.onStart(owner)
    awaitMain { emitted.size == 1 }
    assertEquals(OutputType.SPEAKER, emitted.last().type)

    currentDevice.set(fakeDevice(AudioDeviceInfo.TYPE_BLUETOOTH_A2DP, "Headset"))
    shadowOf(Looper.getMainLooper()).idleFor(Duration.ofSeconds(1))
    assertTrue("Expected poll read", secondCallDone.await(TIMEOUT_SEC, TimeUnit.SECONDS))
    awaitMain { emitted.lastOrNull()?.type == OutputType.BLUETOOTH }

    synchronized(callThreads) {
      assertTrue(callThreads.size >= 2)
      callThreads.forEach { thread -> assertNotEquals(mainThread, thread) }
    }
    emitThreads.forEach { thread -> assertEquals(mainThread, thread) }

    monitor.onStop(owner)
    val countAfterStop = calls.get()
    shadowOf(Looper.getMainLooper()).idleFor(Duration.ofSeconds(5))
    assertEquals(countAfterStop, calls.get())
  }
}
