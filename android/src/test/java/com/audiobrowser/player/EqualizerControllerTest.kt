package com.audiobrowser.player

import androidx.media3.common.C
import com.audiobrowser.model.EqualizerDescription
import com.margelo.nitro.audiobrowser.EqualizerSettings
import java.util.concurrent.Executor
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

class EqualizerControllerTest {

  private class FakeEffect(val audioSessionId: Int, private val describes: Boolean) :
    EqualizerEffect {
    var released = false
    val presets = mutableListOf<String>()
    val levels = mutableListOf<DoubleArray>()
    val enabledCalls = mutableListOf<Boolean>()

    override fun describe(): EqualizerDescription? = DEVICE.takeIf { describes }

    override fun setEnabled(enabled: Boolean) {
      enabledCalls += enabled
    }

    override fun setPreset(index: Int) {
      presets += DEVICE.presets[index]
    }

    override fun setLevels(levels: DoubleArray) {
      this.levels += levels
    }

    override fun release() {
      released = true
    }
  }

  private class QueuedExecutor : Executor {
    private val queue = ArrayDeque<Runnable>()

    override fun execute(command: Runnable) {
      queue.addLast(command)
    }

    fun drain() {
      while (queue.isNotEmpty()) queue.removeFirst().run()
    }
  }

  private class Fixture(
    var stored: EqualizerDescription? = DEVICE,
    val failFor: MutableSet<Int> = mutableSetOf(),
    private val describes: Boolean = true,
    worker: Executor = Executor(Runnable::run),
    main: Executor = Executor(Runnable::run),
  ) {
    val emitted = mutableListOf<EqualizerSettings>()
    val created = mutableListOf<FakeEffect>()
    val controller =
      EqualizerController(
        onSettingsChanged = { emitted += it },
        loadDescription = { stored },
        saveDescription = { stored = it },
        createEffect = { audioSessionId ->
          if (audioSessionId in failFor) throw RuntimeException("no effect for $audioSessionId")
          FakeEffect(audioSessionId, describes).also { created += it }
        },
        worker = worker,
        main = main,
      )

    fun playingEnabled(): FakeEffect {
      controller.onAudioSessionChanged(42)
      controller.setEnabled(true)
      return created.single()
    }
  }

  /** @canon spec-the-launch-creates-no-equalizer-effect */
  @Test
  fun `with a stored description, the launch creates no effect and answers from it`() {
    val fixture = Fixture()

    fixture.controller.onAudioSessionChanged(42)

    assertTrue("created", fixture.created.isEmpty())
    val settings = fixture.controller.getSettings()!!
    assertEquals(3.0, settings.bandCount, 0.0)
    assertArrayEquals(doubleArrayOf(60.0, 1000.0, 14000.0), settings.centerBandFrequencies, 0.0)
    assertArrayEquals(arrayOf("Normal", "Rock"), settings.presets)
    assertEquals(-1500.0, settings.lowerBandLevelLimit, 0.0)
    assertEquals(1500.0, settings.upperBandLevelLimit, 0.0)
    assertFalse(settings.enabled)
    assertEquals("Normal", settings.activePreset)
    assertArrayEquals(doubleArrayOf(0.0, 0.0, 0.0), settings.bandLevels, 0.0)
  }

  @Test
  fun `the stored description reaches the caller before any session`() {
    val fixture = Fixture()

    assertEquals("emitted", 1, fixture.emitted.size)
    assertArrayEquals(arrayOf("Normal", "Rock"), fixture.emitted.single().presets)
  }

  /** @canon spec-an-undescribed-device-is-described-once */
  @Test
  fun `without a stored description, one effect describes the device, then is released`() {
    val fixture = Fixture(stored = null)

    fixture.controller.onAudioSessionChanged(42)

    val effect = fixture.created.single()
    assertTrue("released", effect.released)
    assertEquals("stored", DEVICE, fixture.stored)
    assertArrayEquals(arrayOf("Normal", "Rock"), fixture.emitted.single().presets)
  }

  @Test
  fun `without a stored description or a session, nothing is created and nothing is known`() {
    val fixture = Fixture(stored = null)

    fixture.controller.onAudioSessionChanged(C.AUDIO_SESSION_ID_UNSET)

    assertTrue("created", fixture.created.isEmpty())
    assertTrue("emitted", fixture.emitted.isEmpty())
    assertNull("settings", fixture.controller.getSettings())
  }

  /** @canon spec-the-launch-creates-no-equalizer-effect */
  @Test
  fun `a preset chosen while off reports its levels and creates nothing`() {
    val fixture = Fixture()
    fixture.controller.onAudioSessionChanged(42)
    fixture.emitted.clear()

    fixture.controller.setPreset("rock")

    assertTrue("created", fixture.created.isEmpty())
    val settings = fixture.emitted.single()
    assertEquals("Rock", settings.activePreset)
    assertArrayEquals(doubleArrayOf(500.0, -100.0, 300.0), settings.bandLevels, 0.0)
    assertSame(settings, fixture.controller.getSettings())
  }

  /** @canon spec-the-launch-creates-no-equalizer-effect */
  @Test
  fun `levels set while off report no preset and create nothing`() {
    val fixture = Fixture()
    fixture.controller.onAudioSessionChanged(42)
    fixture.emitted.clear()

    fixture.controller.setLevels(doubleArrayOf(100.0, 200.0, 300.0))

    assertTrue("created", fixture.created.isEmpty())
    val settings = fixture.emitted.single()
    assertNull(settings.activePreset)
    assertArrayEquals(doubleArrayOf(100.0, 200.0, 300.0), settings.bandLevels, 0.0)
  }

  /** @canon spec-turning-the-equalizer-on-creates-its-effect-and-off-releases-it */
  @Test
  fun `enabling creates the effect with the values chosen while off`() {
    val fixture = Fixture()
    fixture.controller.onAudioSessionChanged(42)
    fixture.controller.setPreset("Rock")

    fixture.controller.setEnabled(true)

    val effect = fixture.created.single()
    assertEquals("session", 42, effect.audioSessionId)
    assertEquals("presets", listOf("Rock"), effect.presets)
    assertEquals("enabled", listOf(true), effect.enabledCalls)
  }

  /** @canon spec-turning-the-equalizer-on-creates-its-effect-and-off-releases-it */
  @Test
  fun `disabling releases the effect and keeps its values for the next one`() {
    val fixture = Fixture()
    val effect = fixture.playingEnabled()
    fixture.controller.setLevels(doubleArrayOf(400.0, 0.0, 0.0))
    fixture.emitted.clear()

    fixture.controller.setEnabled(false)

    assertTrue("released", effect.released)
    val settings = fixture.emitted.single()
    assertFalse(settings.enabled)
    assertArrayEquals(doubleArrayOf(400.0, 0.0, 0.0), settings.bandLevels, 0.0)

    fixture.controller.setEnabled(true)
    assertArrayEquals(doubleArrayOf(400.0, 0.0, 0.0), fixture.created[1].levels.single(), 0.0)
  }

  @Test
  fun `enabled before the first session, the effect comes with the session`() {
    val fixture = Fixture()
    fixture.controller.onAudioSessionChanged(C.AUDIO_SESSION_ID_UNSET)
    fixture.controller.setEnabled(true)
    assertTrue("created", fixture.created.isEmpty())

    fixture.controller.onAudioSessionChanged(42)

    assertEquals("enabled", listOf(true), fixture.created.single().enabledCalls)
  }

  @Test
  fun `a preset and custom levels asked for while off do not both apply`() {
    val fixture = Fixture()
    fixture.controller.onAudioSessionChanged(42)

    fixture.controller.setPreset("Rock")
    fixture.controller.setLevels(doubleArrayOf(300.0, -200.0, 0.0))
    fixture.controller.setEnabled(true)

    val effect = fixture.created.single()
    assertTrue("presets", effect.presets.isEmpty())
    assertArrayEquals("levels", doubleArrayOf(300.0, -200.0, 0.0), effect.levels.single(), 0.0)
  }

  @Test
  fun `turning the equalizer on announces it once, with its values`() {
    val fixture = Fixture()
    fixture.controller.onAudioSessionChanged(42)
    fixture.controller.setPreset("Rock")
    fixture.emitted.clear()

    fixture.controller.setEnabled(true)

    val settings = fixture.emitted.single()
    assertTrue(settings.enabled)
    assertEquals("Rock", settings.activePreset)
  }

  @Test
  fun `a live effect takes settings directly`() {
    val fixture = Fixture()
    val effect = fixture.playingEnabled()

    fixture.controller.setPreset("Rock")
    fixture.controller.setLevels(doubleArrayOf(100.0, 0.0, 0.0))

    assertEquals("presets", listOf("Rock"), effect.presets)
    assertEquals("levels", 1, effect.levels.size)
  }

  /** @canon spec-an-equalizer-effect-is-created-set-and-released-off-the-main-thread */
  @Test
  fun `effects are created, set and released on the worker, not the caller`() {
    val worker = QueuedExecutor()
    val fixture = Fixture(worker = worker)

    fixture.controller.onAudioSessionChanged(1)
    fixture.controller.setEnabled(true)
    assertTrue("created on the caller", fixture.created.isEmpty())
    worker.drain()
    val effect = fixture.created.single()

    fixture.controller.setPreset("Rock")
    fixture.controller.setEnabled(false)
    assertTrue("set on the caller", effect.presets.isEmpty())
    assertFalse("released on the caller", effect.released)
    worker.drain()

    assertEquals(listOf("Rock"), effect.presets)
    assertTrue(effect.released)
  }

  /** @canon spec-the-equalizer-description-loads-off-the-main-thread */
  @Test
  fun `the description is loaded on the worker`() {
    val worker = QueuedExecutor()
    var loads = 0
    val controller =
      EqualizerController(
        onSettingsChanged = {},
        loadDescription = { DEVICE.also { loads++ } },
        saveDescription = {},
        createEffect = { FakeEffect(it, describes = true) },
        worker = worker,
        main = Executor(Runnable::run),
      )
    assertEquals("loaded on the caller", 0, loads)

    worker.drain()

    assertEquals(1, loads)
    assertTrue(controller.getSettings() != null)
  }

  @Test
  fun `settings while on come from the values set`() {
    val fixture = Fixture()
    fixture.playingEnabled()

    fixture.controller.setPreset("Rock")

    val settings = fixture.controller.getSettings()!!
    assertTrue(settings.enabled)
    assertEquals("Rock", settings.activePreset)
    assertArrayEquals(doubleArrayOf(500.0, -100.0, 300.0), settings.bandLevels, 0.0)
  }

  @Test
  fun `settings changes reach the caller through the main executor`() {
    val main = QueuedExecutor()
    val fixture = Fixture(main = main)

    fixture.controller.setPreset("Rock")
    assertTrue("emitted off main", fixture.emitted.isEmpty())
    main.drain()

    assertEquals("Rock", fixture.emitted.last().activePreset)
  }

  @Test
  fun `playback leaving for a receiver keeps the effect on the local session`() {
    val fixture = Fixture()
    val effect = fixture.playingEnabled()

    fixture.controller.onAudioSessionChanged(C.AUDIO_SESSION_ID_UNSET)

    assertFalse("released", effect.released)
    assertEquals("session", 42, effect.audioSessionId)
  }

  @Test
  fun `a session change carries the active preset to the new effect`() {
    val fixture = Fixture()
    fixture.playingEnabled()
    fixture.controller.setPreset("Rock")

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
    fixture.playingEnabled()
    fixture.controller.setLevels(doubleArrayOf(400.0, 0.0, 0.0))

    fixture.controller.onAudioSessionChanged(43)

    val fresh = fixture.created[1]
    assertTrue("presets", fresh.presets.isEmpty())
    assertArrayEquals("levels", doubleArrayOf(400.0, 0.0, 0.0), fresh.levels.single(), 0.0)
  }

  @Test
  fun `the same session is left alone`() {
    val fixture = Fixture()
    fixture.playingEnabled()
    fixture.emitted.clear()

    fixture.controller.onAudioSessionChanged(42)

    assertEquals("created", 1, fixture.created.size)
    assertFalse("released", fixture.created.single().released)
    assertTrue("emitted", fixture.emitted.isEmpty())
  }

  @Test
  fun `a refused effect reports the equalizer off and keeps the preset for the next try`() {
    val fixture = Fixture(failFor = mutableSetOf(42))
    fixture.controller.onAudioSessionChanged(42)
    fixture.controller.setPreset("Rock")
    fixture.emitted.clear()

    fixture.controller.setEnabled(true)
    assertTrue("created", fixture.created.isEmpty())
    assertFalse("reported enabled", fixture.emitted.single().enabled)

    fixture.failFor.clear()
    fixture.controller.setEnabled(true)
    assertEquals("presets", listOf("Rock"), fixture.created.single().presets)
  }

  @Test
  fun `a refused effect at a session change keeps the equalizer on for the next session`() {
    val fixture = Fixture()
    fixture.playingEnabled()
    fixture.failFor.add(43)
    fixture.emitted.clear()

    fixture.controller.onAudioSessionChanged(43)
    assertTrue("stays on", fixture.emitted.all { it.enabled })

    fixture.controller.onAudioSessionChanged(44)
    assertEquals("session", 44, fixture.created.last().audioSessionId)
  }

  @Test
  fun `a preset set before the device is known takes the device's name for it`() {
    val fixture = Fixture(stored = null)

    fixture.controller.setPreset("rock")
    fixture.controller.onAudioSessionChanged(42)

    assertEquals("Rock", fixture.emitted.last().activePreset)
    assertArrayEquals(doubleArrayOf(500.0, -100.0, 300.0), fixture.emitted.last().bandLevels, 0.0)
  }

  @Test
  fun `a preset set before the device is known is dropped if the device has none by that name`() {
    val fixture = Fixture(stored = null)

    fixture.controller.setPreset("Jazz")
    fixture.controller.onAudioSessionChanged(42)

    assertEquals("Normal", fixture.emitted.last().activePreset)
  }

  @Test
  fun `levels set before the device is known are dropped if their count is not the device's`() {
    val fixture = Fixture(stored = null)

    fixture.controller.setLevels(doubleArrayOf(100.0, 200.0))
    fixture.controller.onAudioSessionChanged(42)

    assertEquals("Normal", fixture.emitted.last().activePreset)
    assertArrayEquals(doubleArrayOf(0.0, 0.0, 0.0), fixture.emitted.last().bandLevels, 0.0)
  }

  @Test
  fun `levels are rounded and held to the device's limits`() {
    val fixture = Fixture()
    val effect = fixture.playingEnabled()

    fixture.controller.setLevels(doubleArrayOf(100.6, 2000.0, -2000.0))

    val expected = doubleArrayOf(101.0, 1500.0, -1500.0)
    assertArrayEquals(expected, fixture.emitted.last().bandLevels, 0.0)
    assertArrayEquals(expected, effect.levels.single(), 0.0)
  }

  @Test
  fun `a release drops what the equalizer's thread has not done yet`() {
    val worker = QueuedExecutor()
    val fixture = Fixture(worker = worker)
    fixture.controller.onAudioSessionChanged(42)
    fixture.controller.setEnabled(true)
    worker.drain()
    val effect = fixture.created.single()

    fixture.controller.setPreset("Rock")
    fixture.controller.release()
    worker.drain()

    assertTrue("presets", effect.presets.isEmpty())
    assertTrue("released", effect.released)
  }

  @Test
  fun `a release frees the live effect`() {
    val fixture = Fixture()
    val effect = fixture.playingEnabled()

    fixture.controller.release()

    assertTrue(effect.released)
  }

  @Test
  fun `a release drops an event still on its way to the main thread`() {
    val main = QueuedExecutor()
    val fixture = Fixture(main = main)
    fixture.controller.setPreset("Rock")

    fixture.controller.release()
    main.drain()

    assertTrue("emitted", fixture.emitted.isEmpty())
  }

  @Test
  fun `levels that are not all numbers change nothing`() {
    val fixture = Fixture()
    fixture.controller.onAudioSessionChanged(42)
    fixture.emitted.clear()

    fixture.controller.setLevels(doubleArrayOf(Double.NaN, 0.0, 0.0))

    assertTrue("emitted", fixture.emitted.isEmpty())
  }

  @Test
  fun `levels that are not all numbers, set before the device is known, are dropped`() {
    val fixture = Fixture(stored = null)

    fixture.controller.setLevels(doubleArrayOf(Double.NaN, 0.0, 0.0))
    fixture.controller.onAudioSessionChanged(42)

    assertEquals("Normal", fixture.emitted.last().activePreset)
  }

  @Test
  fun `an undescribed device gets no effect when the equalizer is turned on`() {
    val fixture = Fixture(stored = null, describes = false)
    fixture.controller.setEnabled(true)

    fixture.controller.onAudioSessionChanged(42)

    assertTrue("probe released", fixture.created.single().released)
  }

  @Test
  fun `a released controller answers no settings, even from work it had begun`() {
    lateinit var controller: EqualizerController
    controller =
      EqualizerController(
        onSettingsChanged = {},
        loadDescription = { null },
        saveDescription = { controller.release() },
        createEffect = { FakeEffect(it, describes = true) },
        worker = Executor(Runnable::run),
        main = Executor(Runnable::run),
      )

    controller.onAudioSessionChanged(42)

    assertNull(controller.getSettings())
  }

  /** @canon spec-an-undescribed-device-is-described-once */
  @Test
  fun `a device that cannot be described is asked once`() {
    val fixture = Fixture(stored = null, describes = false)

    fixture.controller.onAudioSessionChanged(42)
    fixture.controller.onAudioSessionChanged(43)

    assertEquals("created", 1, fixture.created.size)
    assertNull(fixture.controller.getSettings())
  }

  @Test
  fun `levels of another band count are ignored`() {
    val fixture = Fixture()
    fixture.controller.onAudioSessionChanged(42)
    fixture.emitted.clear()

    fixture.controller.setLevels(doubleArrayOf(100.0, 200.0))
    fixture.controller.setEnabled(true)

    assertTrue("levels", fixture.created.single().levels.isEmpty())
    assertEquals("Normal", fixture.emitted.last().activePreset)
  }

  @Test
  fun `a released controller creates nothing and announces nothing`() {
    val fixture = Fixture()
    fixture.controller.onAudioSessionChanged(42)
    fixture.controller.release()
    fixture.emitted.clear()

    fixture.controller.setEnabled(true)
    fixture.controller.setPreset("Rock")
    fixture.controller.onAudioSessionChanged(43)

    assertTrue("created", fixture.created.isEmpty())
    assertTrue("emitted", fixture.emitted.isEmpty())
  }

  private companion object {
    val DEVICE =
      EqualizerDescription(
        centerFrequencies = listOf(60.0, 1000.0, 14000.0),
        lowerLevelLimit = -1500.0,
        upperLevelLimit = 1500.0,
        presets = listOf("Normal", "Rock"),
        presetLevels = listOf(listOf(0.0, 0.0, 0.0), listOf(500.0, -100.0, 300.0)),
        initialPreset = "Normal",
        initialLevels = listOf(0.0, 0.0, 0.0),
      )
  }
}
