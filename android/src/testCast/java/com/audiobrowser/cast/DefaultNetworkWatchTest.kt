package com.audiobrowser.cast

import android.content.Context
import android.content.ContextWrapper
import android.net.ConnectivityManager
import android.os.Looper
import java.util.Collections
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.mockito.ArgumentMatchers.any
import org.mockito.Mockito.doThrow
import org.mockito.Mockito.mock
import org.mockito.Mockito.never
import org.mockito.Mockito.verify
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

  /** @canon spec-a-refused-registration-is-not-released */
  @Test
  fun `starts no watch, and stops cleanly, when Android refuses the callback registration`() {
    val refusing =
      mock(ConnectivityManager::class.java).also {
        doThrow(SecurityException("Package android does not belong to 10258"))
          .`when`(it)
          .registerDefaultNetworkCallback(any())
      }
    val refusingContext =
      object : ContextWrapper(context) {
        override fun getSystemService(name: String): Any? =
          if (name == Context.CONNECTIVITY_SERVICE) refusing else super.getSystemService(name)
      }

    val stop = defaultNetworkWatch(refusingContext).start {}
    stop()

    verify(refusing, never()).unregisterNetworkCallback(any<ConnectivityManager.NetworkCallback>())
  }

  /** @canon spec-a-refused-cast-network-watch-leaves-cast-without-it */
  @Test
  fun `starts no watch, and stops cleanly, when the app holds too many network requests`() {
    val refusing =
      mock(ConnectivityManager::class.java).also {
        doThrow(RuntimeException("Too many NetworkRequests filed"))
          .`when`(it)
          .registerDefaultNetworkCallback(any())
      }
    val refusingContext =
      object : ContextWrapper(context) {
        override fun getSystemService(name: String): Any? =
          if (name == Context.CONNECTIVITY_SERVICE) refusing else super.getSystemService(name)
      }

    val stop = defaultNetworkWatch(refusingContext).start {}
    stop()

    verify(refusing, never()).unregisterNetworkCallback(any<ConnectivityManager.NetworkCallback>())
  }
}
