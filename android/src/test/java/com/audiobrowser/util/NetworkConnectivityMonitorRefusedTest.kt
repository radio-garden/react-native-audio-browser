package com.audiobrowser.util

import android.content.Context
import android.content.ContextWrapper
import android.net.ConnectivityManager
import android.net.Network
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.mockito.ArgumentCaptor
import org.mockito.ArgumentMatchers.any
import org.mockito.Mockito.doThrow
import org.mockito.Mockito.mock
import org.mockito.Mockito.never
import org.mockito.Mockito.verify
import org.mockito.Mockito.`when`
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.shadows.ShadowNetwork

@RunWith(RobolectricTestRunner::class)
class NetworkConnectivityMonitorRefusedTest {
  private val wifi: Network = ShadowNetwork.newInstance(103)

  private val connectivityManager =
    mock(ConnectivityManager::class.java).also {
      `when`(it.activeNetwork).thenReturn(wifi)
      `when`(it.getNetworkCapabilities(any()))
        .thenThrow(SecurityException("Package android does not belong to 10258"))
    }

  private val context = contextWith(connectivityManager)

  private fun contextWith(connectivity: ConnectivityManager) =
    object : ContextWrapper(RuntimeEnvironment.getApplication()) {
      override fun getSystemService(name: String): Any? =
        if (name == Context.CONNECTIVITY_SERVICE) connectivity else super.getSystemService(name)
    }

  /** @canon spec-a-refused-network-lookup-counts-as-online */
  @Test
  fun `starts, and counts as online, when the default network's capabilities are refused`() {
    val monitor = NetworkConnectivityMonitor(context)

    assertTrue(monitor.getOnline())
    monitor.destroy()
  }

  /** @canon spec-a-refused-network-lookup-counts-as-online */
  @Test
  fun `goes online when a new default network's capabilities are refused`() {
    val monitor = NetworkConnectivityMonitor(context)
    val callback = registeredCallback()
    callback.onLost(wifi)
    assertFalse(monitor.getOnline())

    callback.onAvailable(wifi)

    assertTrue(monitor.getOnline())
    monitor.destroy()
  }

  /** @canon spec-a-refused-network-lookup-counts-as-online */
  @Test
  fun `counts as online with no default network when its callback registration is refused`() {
    val refusing =
      mock(ConnectivityManager::class.java).also {
        doThrow(SecurityException("Package android does not belong to 10258"))
          .`when`(it)
          .registerDefaultNetworkCallback(any())
      }
    val monitor = NetworkConnectivityMonitor(contextWith(refusing))

    assertTrue(monitor.getOnline())
    monitor.destroy()
  }

  /** @canon spec-a-refused-registration-is-not-released */
  @Test
  fun `stops without unregistering a callback whose registration was refused`() {
    val refusing =
      mock(ConnectivityManager::class.java).also {
        doThrow(SecurityException("Package android does not belong to 10258"))
          .`when`(it)
          .registerDefaultNetworkCallback(any())
      }
    val monitor = NetworkConnectivityMonitor(contextWith(refusing))

    monitor.destroy()

    verify(refusing, never())
      .unregisterNetworkCallback(any(ConnectivityManager.NetworkCallback::class.java))
  }

  private fun registeredCallback(): ConnectivityManager.NetworkCallback {
    val captor = ArgumentCaptor.forClass(ConnectivityManager.NetworkCallback::class.java)
    verify(connectivityManager).registerDefaultNetworkCallback(captor.capture())
    return captor.value
  }
}
