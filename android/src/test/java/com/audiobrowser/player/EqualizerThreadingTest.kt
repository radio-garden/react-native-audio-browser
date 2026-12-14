package com.audiobrowser.player

import com.audiobrowser.idleUntil
import com.margelo.nitro.audiobrowser.EqualizerSettings
import java.util.concurrent.CopyOnWriteArrayList
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotSame
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class EqualizerThreadingTest {
  /** @canon spec-android-equalizer-commands-complete-off-main */
  @Test
  fun `the default worker keeps effect IPC off main and delivers settings on main`() {
    val mainThread = Thread.currentThread()
    val operations = CopyOnWriteArrayList<Pair<String, Thread>>()
    val creating = CountDownLatch(1)
    val unblock = CountDownLatch(1)
    val released = CountDownLatch(1)
    val emitted = mutableListOf<EqualizerSettings>()
    val controller =
      EqualizerController(
        onSettingsChanged = {
          assertSame(mainThread, Thread.currentThread())
          emitted += it
        },
        createEffect = { id ->
          operations += "create" to Thread.currentThread()
          creating.countDown()
          check(unblock.await(2, TimeUnit.SECONDS))
          object : EqualizerEffect {
            override val audioSessionId = id
            private var settings =
              EqualizerSettings(
                activePreset = null,
                bandCount = 1.0,
                bandLevels = doubleArrayOf(0.0),
                centerBandFrequencies = doubleArrayOf(1000.0),
                enabled = false,
                lowerBandLevelLimit = -1500.0,
                upperBandLevelLimit = 1500.0,
                presets = emptyArray(),
              )
            private var changed: ((EqualizerSettings) -> Unit)? = null

            override fun getSettings(): EqualizerSettings {
              operations += "read" to Thread.currentThread()
              return settings
            }

            override fun setOnSettingsChanged(callback: (EqualizerSettings) -> Unit) {
              changed = callback
            }

            override fun setEnabled(enabled: Boolean) {
              operations += "write" to Thread.currentThread()
              settings = settings.copy(enabled = enabled)
              changed?.invoke(settings)
            }

            override fun setPreset(presetName: String) {}

            override fun setLevels(levels: DoubleArray) {}

            override fun release() {
              operations += "release" to Thread.currentThread()
              released.countDown()
            }
          }
        },
      )
    try {
      controller.initialize(42)
      assertTrue(creating.await(2, TimeUnit.SECONDS))
      assertNotSame("creation", mainThread, operations.first().second)
      controller.setEnabled(true)
      assertNull(controller.getSettings())
      unblock.countDown()
      idleUntil("equalizer creation and write events") { emitted.size == 2 }
      assertEquals(listOf(false, true), emitted.map { it.enabled })
      assertTrue(controller.getSettings()!!.enabled)
      controller.release()
      assertTrue(released.await(2, TimeUnit.SECONDS))
      assertEquals(setOf("create", "read", "write", "release"), operations.map { it.first }.toSet())
      operations.forEach { assertNotSame(it.first, mainThread, it.second) }
    } finally {
      unblock.countDown()
      controller.release()
      released.await(2, TimeUnit.SECONDS)
    }
  }
}
