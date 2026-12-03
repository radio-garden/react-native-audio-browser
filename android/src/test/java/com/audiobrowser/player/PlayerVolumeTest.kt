package com.audiobrowser.player

import android.util.Log
import com.audiobrowser.model.PlayerSetupOptions
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import timber.log.Timber

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [28])
class PlayerVolumeTest {
  private val player = Player(RuntimeEnvironment.getApplication())

  @Before
  fun setUp() {
    player.setup(PlayerSetupOptions())
  }

  @After
  fun tearDown() {
    player.destroy()
  }

  @Test
  fun `NaN leaves the current volume unchanged and logs an error`() {
    val errors = mutableListOf<String>()
    val tree =
      object : Timber.Tree() {
        override fun log(priority: Int, tag: String?, message: String, t: Throwable?) {
          if (priority == Log.ERROR) errors += message
        }
      }
    Timber.plant(tree)
    try {
      player.volume = 0.4f
      player.volume = Float.NaN
      assertEquals(0.4f, player.volume)
      assertTrue(errors.any { it.contains("NaN") })
    } finally {
      Timber.uproot(tree)
    }
  }

  @Test
  fun `out of range and infinite levels clamp to 0 and 1`() {
    player.volume = -0.5f
    assertEquals(0f, player.volume)
    player.volume = Float.NEGATIVE_INFINITY
    assertEquals(0f, player.volume)
    player.volume = 1.5f
    assertEquals(1f, player.volume)
    player.volume = Float.POSITIVE_INFINITY
    assertEquals(1f, player.volume)
  }
}
