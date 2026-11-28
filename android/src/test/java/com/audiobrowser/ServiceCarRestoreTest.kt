package com.audiobrowser

import com.audiobrowser.util.CarConnectionState
import org.junit.After
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class ServiceCarRestoreTest {
  private val controller = buildService()
  private val service = controller.get()
  private val player = service.player

  private var destroyed = false

  private fun destroyService() {
    if (destroyed) return
    destroyed = true
    controller.destroy()
  }

  @After
  fun tearDown() {
    CarConnectionState.update(false)
    destroyService()
  }

  @Test
  fun `the player follows the car connection`() {
    CarConnectionState.update(true)
    assertTrue(player.carConnected)

    CarConnectionState.update(false)
    assertFalse(player.carConnected)
  }

  @Test
  fun `a player created while a car is connected starts connected`() {
    destroyService()
    CarConnectionState.update(true)
    val another = buildService()

    val connected = another.get().player.carConnected

    another.destroy()
    assertTrue(connected)
  }

  @Test
  fun `a destroyed service's player no longer follows the car connection`() {
    destroyService()

    CarConnectionState.update(true)

    assertFalse(player.carConnected)
  }
}
