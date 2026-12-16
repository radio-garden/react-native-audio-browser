package com.audiobrowser

import org.junit.Assert.assertFalse
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf

@RunWith(RobolectricTestRunner::class)
class ServiceHeadlessBindRefusedTest {

  /** A controller whose bind to HeadlessTaskService Android refuses, as it does a stopped app. */
  private fun refusingController() =
    serviceController().also {
      shadowOf(RuntimeEnvironment.getApplication())
        .setThrowInBindService(SecurityException("Not allowed to bind to service"))
    }

  @Test
  fun `a refused bind to the headless service still creates the service and its session`() {
    val controller = refusingController().create()

    controller.get().session
    assertFalse(controller.get().player.exoPlayer.isReleased)
    controller.destroy()
  }

  @Test
  fun `a service whose headless bind was refused is destroyed without unbinding it`() {
    val controller = refusingController().create()

    controller.destroy()
  }
}
