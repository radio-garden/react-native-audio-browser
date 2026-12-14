package com.audiobrowser.player

import androidx.media3.common.C
import com.margelo.nitro.audiobrowser.EqualizerSettings
import java.util.concurrent.CountDownLatch
import java.util.concurrent.Executor
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class EqualizerControllerTest {

  private class FakeEffect(override val audioSessionId: Int) : EqualizerEffect {
    var reported: EqualizerSettings? = equalizerSettings(preset = null, enabled = false)
    var callback: ((EqualizerSettings) -> Unit)? = null
    var released = false
    var reads = 0
    val presets = mutableListOf<String>()
    val levels = mutableListOf<DoubleArray>()
    val enabledCalls = mutableListOf<Boolean>()

    override fun getSettings(): EqualizerSettings? {
      reads++
      return reported
    }

    override fun setOnSettingsChanged(callback: (EqualizerSettings) -> Unit) {
      this.callback = callback
    }

    override fun setEnabled(enabled: Boolean) {
      enabledCalls += enabled
      reported = reported?.copy(enabled = enabled)
      reported?.let { callback?.invoke(it) }
    }

    override fun setPreset(presetName: String) {
      presets += presetName
    }

    override fun setLevels(levels: DoubleArray) {
      this.levels += levels
    }

    override fun release() {
      released = true
    }
  }

  private class Fixture(
    private val failFor: Set<Int> = emptySet(),
    worker: Executor = Executor { it.run() },
    post: ((() -> Unit) -> Unit) = { it() },
  ) {
    val emitted = mutableListOf<EqualizerSettings>()
    val created = mutableListOf<FakeEffect>()
    val controller =
      EqualizerController({ emitted += it }, worker, post) { audioSessionId ->
        if (audioSessionId in failFor) throw RuntimeException("no effect for $audioSessionId")
        FakeEffect(audioSessionId).also { created += it }
      }
  }

  @Test
  fun `an unset session defers creation and emits nothing`() {
    val fixture = Fixture()

    fixture.controller.initialize(C.AUDIO_SESSION_ID_UNSET)

    assertTrue("created", fixture.created.isEmpty())
    assertTrue("emitted", fixture.emitted.isEmpty())
    assertNull("settings", fixture.controller.getSettings())
  }

  @Test
  fun `the first effect announces its settings`() {
    val fixture = Fixture()
    fixture.controller.initialize(C.AUDIO_SESSION_ID_UNSET)

    fixture.controller.onAudioSessionChanged(42)

    assertEquals("created", 1, fixture.created.size)
    assertEquals("emitted", 1, fixture.emitted.size)
    assertEquals("emitted settings", fixture.created[0].reported, fixture.emitted[0])
  }

  @Test
  fun `settings asked for before any effect exists land on the first one`() {
    val fixture = Fixture()
    fixture.controller.initialize(C.AUDIO_SESSION_ID_UNSET)

    fixture.controller.setPreset("Rock")
    fixture.controller.setEnabled(true)
    fixture.controller.onAudioSessionChanged(42)

    val effect = fixture.created.single()
    assertEquals("presets", listOf("Rock"), effect.presets)
    assertEquals("enabled", listOf(true), effect.enabledCalls)
  }

  @Test
  fun `a preset and custom levels asked for in a gap do not both apply`() {
    val fixture = Fixture()
    fixture.controller.initialize(C.AUDIO_SESSION_ID_UNSET)

    fixture.controller.setPreset("Rock")
    fixture.controller.setLevels(doubleArrayOf(300.0, -200.0))
    fixture.controller.onAudioSessionChanged(42)

    val effect = fixture.created.single()
    assertTrue("presets", effect.presets.isEmpty())
    assertArrayEquals("levels", doubleArrayOf(300.0, -200.0), effect.levels.single(), 0.0)
  }

  @Test
  fun `restoring pending settings emits once, after the restore`() {
    val fixture = Fixture()
    fixture.controller.initialize(C.AUDIO_SESSION_ID_UNSET)
    fixture.controller.setPreset("Rock")

    fixture.controller.onAudioSessionChanged(42)

    assertEquals("emitted", 1, fixture.emitted.size)
    assertTrue("callback wired", fixture.created.single().callback != null)
  }

  @Test
  fun `a live effect takes settings directly`() {
    val fixture = Fixture()
    fixture.controller.initialize(42)

    fixture.controller.setPreset("Jazz")
    fixture.controller.setLevels(doubleArrayOf(100.0))
    fixture.controller.setEnabled(true)

    val effect = fixture.created.single()
    assertEquals("presets", listOf("Jazz"), effect.presets)
    assertEquals("levels", 1, effect.levels.size)
    assertEquals("enabled", listOf(true), effect.enabledCalls)
  }

  @Test
  fun `playback leaving for a receiver keeps the effect on the local session`() {
    val fixture = Fixture()
    fixture.controller.initialize(42)

    fixture.controller.onAudioSessionChanged(C.AUDIO_SESSION_ID_UNSET)

    val effect = fixture.created.single()
    assertFalse("released", effect.released)
    assertEquals("session", 42, effect.audioSessionId)
  }

  @Test
  fun `a session change carries the active preset to the new effect`() {
    val fixture = Fixture()
    fixture.controller.initialize(42)
    fixture.created.single().reported = equalizerSettings(preset = "Rock", enabled = true)

    fixture.controller.onAudioSessionChanged(43)

    assertTrue("old released", fixture.created[0].released)
    val fresh = fixture.created[1]
    assertEquals("session", 43, fresh.audioSessionId)
    assertEquals("presets", listOf("Rock"), fresh.presets)
    assertEquals("enabled", listOf(true), fresh.enabledCalls)
  }

  @Test
  fun `a session change carries custom levels when no preset is active`() {
    val fixture = Fixture()
    fixture.controller.initialize(42)
    fixture.created.single().reported =
      equalizerSettings(preset = null, enabled = true, levels = doubleArrayOf(400.0, 0.0))

    fixture.controller.onAudioSessionChanged(43)

    val fresh = fixture.created[1]
    assertTrue("presets", fresh.presets.isEmpty())
    assertArrayEquals("levels", doubleArrayOf(400.0, 0.0), fresh.levels.single(), 0.0)
  }

  @Test
  fun `the same session is left alone`() {
    val fixture = Fixture()
    fixture.controller.initialize(42)
    fixture.emitted.clear()

    fixture.controller.onAudioSessionChanged(42)

    assertEquals("created", 1, fixture.created.size)
    assertFalse("released", fixture.created.single().released)
    assertTrue("emitted", fixture.emitted.isEmpty())
  }

  @Test
  fun `a failed create keeps the pending settings for the next session`() {
    val fixture = Fixture(failFor = setOf(42))
    fixture.controller.initialize(C.AUDIO_SESSION_ID_UNSET)
    fixture.controller.setPreset("Rock")

    fixture.controller.onAudioSessionChanged(42)
    assertTrue("created", fixture.created.isEmpty())
    assertNull("settings", fixture.controller.getSettings())

    fixture.controller.onAudioSessionChanged(43)
    assertEquals("presets", listOf("Rock"), fixture.created.single().presets)
  }

  private class Queue : Executor {
    private val tasks = ArrayDeque<Runnable>()

    override fun execute(command: Runnable) {
      tasks.addLast(command)
    }

    fun drain() {
      while (tasks.isNotEmpty()) tasks.removeFirst().run()
    }
  }

  /** @canon spec-android-equalizer-commands-complete-off-main */
  @Test
  fun `creation and writes wait for the worker while reads use the completed snapshot`() {
    val worker = Queue()
    val fixture = Fixture(worker = worker)
    fixture.controller.initialize(42)
    assertTrue(fixture.created.isEmpty())
    assertNull(fixture.controller.getSettings())
    worker.drain()
    val effect = fixture.created.single()
    val reads = effect.reads
    fixture.controller.setEnabled(true)
    assertFalse(fixture.controller.getSettings()!!.enabled)
    assertTrue(effect.enabledCalls.isEmpty())
    assertEquals(reads, effect.reads)
    worker.drain()
    assertTrue(fixture.controller.getSettings()!!.enabled)
    assertTrue(fixture.emitted.last().enabled)
  }

  /** @canon spec-android-equalizer-commands-complete-off-main */
  @Test
  fun `release discards queued writes and callbacks and prevents later creation`() {
    val worker = Queue()
    val main = Queue()
    val fixture = Fixture(worker = worker, post = { main.execute(it) })
    fixture.controller.initialize(42)
    worker.drain()
    fixture.controller.setEnabled(true)
    fixture.controller.release()
    main.drain()
    worker.drain()
    assertTrue(fixture.created.single().released)
    assertTrue(fixture.created.single().enabledCalls.isEmpty())
    assertTrue(fixture.emitted.isEmpty())
    assertNull(fixture.controller.getSettings())

    fixture.controller.initialize(43)
    worker.drain()
    assertEquals(1, fixture.created.size)
  }

  /** @canon spec-android-equalizer-commands-complete-off-main */
  @Test(timeout = 5000)
  fun `release returns while creation is blocked and releases the effect when it finishes`() {
    val worker = Executors.newSingleThreadExecutor()
    val creating = CountDownLatch(1)
    val unblock = CountDownLatch(1)
    val cleaned = CountDownLatch(1)
    val emitted = mutableListOf<EqualizerSettings>()
    val controller =
      EqualizerController({ emitted += it }, worker, { it() }) { id ->
        creating.countDown()
        check(unblock.await(2, TimeUnit.SECONDS))
        object : EqualizerEffect by FakeEffect(id) {
          override fun release() {
            cleaned.countDown()
          }
        }
      }
    try {
      controller.initialize(42)
      assertTrue(creating.await(2, TimeUnit.SECONDS))
      controller.release()
      assertNull(controller.getSettings())
      unblock.countDown()
      assertTrue(cleaned.await(2, TimeUnit.SECONDS))
      assertTrue(emitted.isEmpty())
    } finally {
      unblock.countDown()
      controller.release()
      worker.shutdownNow()
      assertTrue(worker.awaitTermination(2, TimeUnit.SECONDS))
    }
  }

  /** @canon spec-android-equalizer-commands-complete-off-main */
  @Test
  fun `snapshot readers and listeners cannot mutate cached arrays`() {
    val fixture = Fixture()
    fixture.controller.initialize(42)
    fixture.emitted.single().bandLevels[0] = 900.0
    val reading = fixture.controller.getSettings()!!
    assertEquals(0.0, reading.bandLevels[0], 0.0)
    reading.bandLevels[0] = 800.0
    reading.presets[0] = "Changed"
    assertEquals(0.0, fixture.controller.getSettings()!!.bandLevels[0], 0.0)
    assertEquals("Normal", fixture.controller.getSettings()!!.presets[0])
  }

  /** @canon spec-android-equalizer-commands-complete-off-main */
  @Test
  fun `pending levels copy the input before the worker sees it`() {
    val worker = Queue()
    val fixture = Fixture(worker = worker)
    val levels = doubleArrayOf(100.0, 200.0)
    fixture.controller.setLevels(levels)
    levels[0] = 900.0
    fixture.controller.initialize(42)
    worker.drain()
    assertArrayEquals(doubleArrayOf(100.0, 200.0), fixture.created.single().levels.single(), 0.0)
  }

  /** @canon spec-android-equalizer-commands-complete-off-main */
  @Test
  fun `a refused effect write leaves later commands usable`() {
    var presets = 0
    val controller =
      EqualizerController({}, Executor { it.run() }, { it() }) { id ->
        object : EqualizerEffect by FakeEffect(id) {
          override fun setEnabled(enabled: Boolean) {
            throw IllegalStateException("effect refused")
          }

          override fun setPreset(presetName: String) {
            presets++
          }
        }
      }
    controller.initialize(42)
    controller.setEnabled(true)
    controller.setPreset("Rock")
    assertEquals(1, presets)
    controller.release()
  }

  /** @canon spec-android-equalizer-commands-complete-off-main */
  @Test
  fun `a refused pending restore still publishes settings and wires subsequent changes`() {
    for (refused in listOf("enabled", "preset", "levels")) {
      var refuse = true
      val reported = mutableListOf<EqualizerSettings>()
      val state = FakeEffect(42)
      val controller =
        EqualizerController({ reported += it }, Executor { it.run() }, { it() }) {
          object : EqualizerEffect by state {
            override fun setPreset(presetName: String) {
              if (refuse && refused == "preset") throw IllegalStateException("preset refused")
              state.setPreset(presetName)
            }

            override fun setLevels(levels: DoubleArray) {
              if (refuse && refused == "levels") throw IllegalStateException("levels refused")
              state.setLevels(levels)
            }

            override fun setEnabled(enabled: Boolean) {
              if (refuse && refused == "enabled") throw IllegalStateException("enabled refused")
              state.setEnabled(enabled)
            }
          }
        }
      try {
        if (refused == "preset") controller.setPreset("Rock")
        if (refused == "levels") controller.setLevels(doubleArrayOf(100.0, 200.0))
        controller.setEnabled(true)
        controller.initialize(42)
        assertEquals(refused, 1, reported.size)
        assertEquals(refused, refused != "enabled", controller.getSettings()!!.enabled)
        refuse = false
        controller.setEnabled(false)
        assertFalse(refused, controller.getSettings()!!.enabled)
        controller.setEnabled(true)
        assertTrue(refused, controller.getSettings()!!.enabled)
        assertEquals(refused, listOf(false, true), reported.takeLast(2).map { it.enabled })
      } finally {
        controller.release()
      }
    }
  }

  /** @canon spec-android-equalizer-commands-complete-off-main */
  @Test(timeout = 5000)
  fun `release during creation frees the returned effect without further reads or writes`() {
    val worker = Executors.newSingleThreadExecutor()
    val creating = CountDownLatch(1)
    val unblock = CountDownLatch(1)
    val cleaned = CountDownLatch(1)
    val state = FakeEffect(42)
    val emitted = mutableListOf<EqualizerSettings>()
    val controller =
      EqualizerController({ emitted += it }, worker, { it() }) {
        creating.countDown()
        check(unblock.await(2, TimeUnit.SECONDS))
        object : EqualizerEffect by state {
          override fun release() {
            state.release()
            cleaned.countDown()
          }
        }
      }
    try {
      controller.setPreset("Rock")
      controller.setEnabled(true)
      controller.initialize(42)
      assertTrue(creating.await(2, TimeUnit.SECONDS))
      controller.release()
      unblock.countDown()
      assertTrue(cleaned.await(2, TimeUnit.SECONDS))
      assertEquals(0, state.reads)
      assertTrue(state.presets.isEmpty())
      assertTrue(state.enabledCalls.isEmpty())
      assertNull(state.callback)
      assertNull(controller.getSettings())
      assertTrue(emitted.isEmpty())
    } finally {
      unblock.countDown()
      controller.release()
      worker.shutdownNow()
      assertTrue(worker.awaitTermination(2, TimeUnit.SECONDS))
    }
  }

  private companion object {
    fun equalizerSettings(
      preset: String?,
      enabled: Boolean,
      levels: DoubleArray = doubleArrayOf(0.0, 0.0),
    ) =
      EqualizerSettings(
        activePreset = preset,
        bandCount = levels.size.toDouble(),
        bandLevels = levels,
        centerBandFrequencies = DoubleArray(levels.size),
        enabled = enabled,
        lowerBandLevelLimit = -1500.0,
        presets = arrayOf("Normal", "Rock", "Jazz"),
        upperBandLevelLimit = 1500.0,
      )
  }
}
