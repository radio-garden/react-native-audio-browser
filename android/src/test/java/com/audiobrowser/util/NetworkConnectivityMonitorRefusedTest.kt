package com.audiobrowser.util

import android.content.Context
import android.content.ContextWrapper
import android.net.ConnectivityManager
import android.net.Network
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.mockito.ArgumentCaptor
import org.mockito.ArgumentMatchers.any
import org.mockito.Mockito.mock
import org.mockito.Mockito.verify
import org.mockito.Mockito.`when`
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.shadows.ShadowNetwork

/** Some Android 11 builds refuse `getNetworkCapabilities` to the app with a SecurityException. */
@RunWith(RobolectricTestRunner::class)
class NetworkConnectivityMonitorRefusedTest {
  private val wifi: Network = ShadowNetwork.newInstance(103)

  private val connectivityManager =
    mock(ConnectivityManager::class.java).also {
      `when`(it.activeNetwork).thenReturn(wifi)
      `when`(it.getNetworkCapabilities(any()))
        .thenThrow(SecurityException("Package android does not belong to 10258"))
    }

  private val context =
    object : ContextWrapper(RuntimeEnvironment.getApplication()) {
      override fun getSystemService(name: String): Any? =
        if (name == Context.CONNECTIVITY_SERVICE) connectivityManager
        else super.getSystemService(name)
    }

  @Test
  fun `starts, and counts as online, when the default network's capabilities are refused`() {
    val monitor = NetworkConnectivityMonitor(context)

    assertTrue(monitor.getOnline())
    monitor.destroy()
  }

  @Test
  fun `stays online when a new default network's capabilities are refused`() {
    val monitor = NetworkConnectivityMonitor(context)
    val callback = registeredCallback()

    callback.onAvailable(wifi)

    assertTrue(monitor.getOnline())
    monitor.destroy()
  }

  private fun registeredCallback(): ConnectivityManager.NetworkCallback {
    val captor = ArgumentCaptor.forClass(ConnectivityManager.NetworkCallback::class.java)
    verify(connectivityManager).registerDefaultNetworkCallback(captor.capture())
    return captor.value
  }
}
