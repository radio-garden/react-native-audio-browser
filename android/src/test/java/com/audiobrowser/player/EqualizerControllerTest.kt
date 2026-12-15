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

  private class FakeEffect(override val audioSessionId: Int) : EqualizerEffect {
    var reported: EqualizerSettings? = equalizerSettings(preset = null, enabled = false)
    var callback: ((EqualizerSettings) -> Unit)? = null
    var released = false
    val presets = mutableListOf<String>()
    val levels = mutableListOf<DoubleArray>()
    val enabledCalls = mutableListOf<Boolean>()

    var reads = 0

    override fun getSettings(): EqualizerSettings? {
      reads++
      return reported
    }

    override fun describe(): EqualizerDescription = DEVICE

    override fun setOnSettingsChanged(callback: (EqualizerSettings) -> Unit) {
      this.callback = callback
    }

    override fun setEnabled(enabled: Boolean) {
      enabledCalls += enabled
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

  /** Runs what it is given only when [drain] is called, as a thread that hasn't got to it yet. */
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
    private val failFor: Set<Int> = emptySet(),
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
          FakeEffect(audioSessionId).also { created += it }
        },
        worker = worker,
        main = main,
      )

    /** On, on session 42, with its effect's settings reported as [settings]. */
    fun playingEnabled(settings: EqualizerSettings? = null): FakeEffect {
      controller.initialize(42)
      controller.setEnabled(true)
      return created.single().also { effect -> settings?.let { effect.reported = it } }
    }
  }

  @Test
  fun `with a stored description, the launch creates no effect and answers from it`() {
    val fixture = Fixture()

    fixture.controller.initialize(42)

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

  @Test
  fun `without a stored description, one effect describes the device, then is released`() {
    val fixture = Fixture(stored = null)

    fixture.controller.initialize(42)

    val effect = fixture.created.single()
    assertTrue("released", effect.released)
    assertEquals("stored", DEVICE, fixture.stored)
    assertArrayEquals(arrayOf("Normal", "Rock"), fixture.emitted.single().presets)
  }

  @Test
  fun `without a stored description or a session, nothing is created and nothing is known`() {
    val fixture = Fixture(stored = null)

    fixture.controller.initialize(C.AUDIO_SESSION_ID_UNSET)

    assertTrue("created", fixture.created.isEmpty())
    assertTrue("emitted", fixture.emitted.isEmpty())
    assertNull("settings", fixture.controller.getSettings())
  }

  @Test
  fun `a preset chosen while off reports its levels and creates nothing`() {
    val fixture = Fixture()
    fixture.controller.initialize(42)
    fixture.emitted.clear()

    fixture.controller.setPreset("rock")

    assertTrue("created", fixture.created.isEmpty())
    val settings = fixture.emitted.single()
    assertEquals("Rock", settings.activePreset)
    assertArrayEquals(doubleArrayOf(500.0, -100.0, 300.0), settings.bandLevels, 0.0)
    assertSame(settings, fixture.controller.getSettings())
  }

  @Test
  fun `levels set while off report no preset and create nothing`() {
    val fixture = Fixture()
    fixture.controller.initialize(42)
    fixture.emitted.clear()

    fixture.controller.setLevels(doubleArrayOf(100.0, 200.0, 300.0))

    assertTrue("created", fixture.created.isEmpty())
    val settings = fixture.emitted.single()
    assertNull(settings.activePreset)
    assertArrayEquals(doubleArrayOf(100.0, 200.0, 300.0), settings.bandLevels, 0.0)
  }

  @Test
  fun `enabling creates the effect with the values chosen while off`() {
    val fixture = Fixture()
    fixture.controller.initialize(42)
    fixture.controller.setPreset("Rock")

    fixture.controller.setEnabled(true)

    val effect = fixture.created.single()
    assertEquals("session", 42, effect.audioSessionId)
    assertEquals("presets", listOf("Rock"), effect.presets)
    assertEquals("enabled", listOf(true), effect.enabledCalls)
    assertTrue("callback wired", effect.callback != null)
  }

  @Test
  fun `disabling releases the effect and keeps its values for the next one`() {
    val fixture = Fixture()
    val effect =
      fixture.playingEnabled(
        equalizerSettings(preset = null, enabled = true, levels = doubleArrayOf(400.0, 0.0, 0.0))
      )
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
    fixture.controller.initialize(C.AUDIO_SESSION_ID_UNSET)
    fixture.controller.setEnabled(true)
    assertTrue("created", fixture.created.isEmpty())

    fixture.controller.onAudioSessionChanged(42)

    assertEquals("enabled", listOf(true), fixture.created.single().enabledCalls)
  }

  @Test
  fun `a preset and custom levels asked for while off do not both apply`() {
    val fixture = Fixture()
    fixture.controller.initialize(42)

    fixture.controller.setPreset("Rock")
    fixture.controller.setLevels(doubleArrayOf(300.0, -200.0, 0.0))
    fixture.controller.setEnabled(true)

    val effect = fixture.created.single()
    assertTrue("presets", effect.presets.isEmpty())
    assertArrayEquals("levels", doubleArrayOf(300.0, -200.0, 0.0), effect.levels.single(), 0.0)
  }

  @Test
  fun `the new effect announces its settings once, after the values are applied`() {
    val fixture = Fixture()
    fixture.controller.initialize(42)
    fixture.controller.setPreset("Rock")
    fixture.emitted.clear()

    fixture.controller.setEnabled(true)

    assertEquals("emitted", 1, fixture.emitted.size)
    assertSame(fixture.created.single().reported, fixture.emitted.single())
  }

  @Test
  fun `a live effect takes settings directly`() {
    val fixture = Fixture()
    val effect = fixture.playingEnabled()

    fixture.controller.setPreset("Jazz")
    fixture.controller.setLevels(doubleArrayOf(100.0))

    assertEquals("presets", listOf("Jazz"), effect.presets)
    assertEquals("levels", 1, effect.levels.size)
  }

  @Test
  fun `effects are created, set and released on the worker, not the caller`() {
    val worker = QueuedExecutor()
    val fixture = Fixture(worker = worker)

    fixture.controller.initialize(1)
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

  @Test
  fun `the description is loaded on the worker`() {
    val worker = QueuedExecutor()
    var loads = 0
    val controller =
      EqualizerController(
        onSettingsChanged = {},
        loadDescription = { DEVICE.also { loads++ } },
        saveDescription = {},
        createEffect = { FakeEffect(it) },
        worker = worker,
        main = Executor(Runnable::run),
      )
    assertEquals("loaded on the caller", 0, loads)

    worker.drain()

    assertEquals(1, loads)
    assertTrue(controller.getSettings() != null)
  }

  @Test
  fun `settings are read from the last the worker saw, not from the effect`() {
    val fixture = Fixture()
    val effect = fixture.playingEnabled()
    val reads = effect.reads

    val settings = fixture.controller.getSettings()

    assertSame(effect.reported, settings)
    assertEquals("effect reads", reads, effect.reads)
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
    fixture.playingEnabled(equalizerSettings(preset = "Rock", enabled = true))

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
    fixture.playingEnabled(
      equalizerSettings(preset = null, enabled = true, levels = doubleArrayOf(400.0, 0.0, 0.0))
    )

    fixture.controller.onAudioSessionChanged(43)

    val fresh = fixture.created[1]
    assertTrue("presets", fresh.presets.isEmpty())
    assertArrayEquals("levels", doubleArrayOf(400.0, 0.0, 0.0), fresh.levels.single(), 0.0)
  }

  @Test
  fun `a session change while off creates nothing`() {
    val fixture = Fixture()
    fixture.controller.initialize(42)

    fixture.controller.onAudioSessionChanged(43)

    assertTrue("created", fixture.created.isEmpty())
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
  fun `a failed create keeps the values for the next session`() {
    val fixture = Fixture(failFor = setOf(42))
    fixture.controller.initialize(C.AUDIO_SESSION_ID_UNSET)
    fixture.controller.setPreset("Rock")
    fixture.controller.setEnabled(true)

    fixture.controller.onAudioSessionChanged(42)
    assertTrue("created", fixture.created.isEmpty())

    fixture.controller.onAudioSessionChanged(43)
    assertEquals("presets", listOf("Rock"), fixture.created.single().presets)
  }

  private companion object {
    /** A three-band device with two presets, Normal flat and current on a fresh effect. */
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

    fun equalizerSettings(
      preset: String?,
      enabled: Boolean,
      levels: DoubleArray = doubleArrayOf(0.0, 0.0, 0.0),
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
