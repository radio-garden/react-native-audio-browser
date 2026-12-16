package com.audiobrowser.util

import org.junit.Assert.assertFalse
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class CarConnectionStateTest {
  /** @canon spec-a-refused-car-connection-watch-counts-as-no-car */
  @Test
  fun `a car connection watch the system refuses counts as no car`() {
    CarConnectionState.update(false)

    CarConnectionState.observe { throw SecurityException("Car connection provider refused") }

    assertFalse(CarConnectionState.connected)
  }
}
