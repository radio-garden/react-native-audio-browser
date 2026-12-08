package com.audiobrowser.cast

import android.content.Context
import android.net.ConnectivityManager
import android.os.Looper
import java.util.Collections
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowNetwork

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [25])
class DefaultNetworkWatchTest {
  private val context: Context = RuntimeEnvironment.getApplication()
  private val connectivity =
    context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager

  @Test
  fun `dispatches onRegained on the main looper when a default network arrives below API 26`() {
    val deliveredOn = Collections.synchronizedList(mutableListOf<Thread>())
    val stop = defaultNetworkWatch(context).start { deliveredOn += Thread.currentThread() }
    try {
      val callback = shadowOf(connectivity).networkCallbacks.single()
      val network = ShadowNetwork.newInstance(100)
      val thread = Thread { callback.onAvailable(network) }
      thread.start()
      thread.join(5_000)
      assertTrue("callback thread should finish", !thread.isAlive)

      assertTrue("onRegained should be posted, not run synchronously", deliveredOn.isEmpty())

      shadowOf(Looper.getMainLooper()).idle()
      assertEquals(listOf(Looper.getMainLooper().thread), deliveredOn)
    } finally {
      stop()
    }
  }

  @Test
  fun `stop unregisters the callback, drops pending arrivals, and is idempotent`() {
    var calls = 0
    val stop = defaultNetworkWatch(context).start { calls++ }
    val callback = shadowOf(connectivity).networkCallbacks.single()
    val network = ShadowNetwork.newInstance(100)

    callback.onAvailable(network)
    stop()
    stop()
    callback.onAvailable(network)
    shadowOf(Looper.getMainLooper()).idle()

    assertTrue(shadowOf(connectivity).networkCallbacks.isEmpty())
    assertEquals(0, calls)
  }
}
