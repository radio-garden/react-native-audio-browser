package com.audiobrowser.sonos

import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [30])
class SystemRoutingControllerIdTest {
  /** @canon spec-a-refused-media-router-gives-no-routing-session */
  @Test
  fun `a router the system refuses gives no routing session, each time it is asked`() {
    val controllerId = systemRoutingControllerId {
      throw RuntimeException("MediaRouterService refused")
    }

    assertNull(controllerId())
    assertNull(controllerId())
  }
}
