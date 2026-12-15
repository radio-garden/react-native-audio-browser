package com.audiobrowser.util

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import timber.log.Timber

/** Whether the default network has INTERNET. Monitoring starts on construction. */
class NetworkConnectivityMonitor(private val context: Context) {
  private val connectivityManager =
    context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager

  private var destroyed = false
  private var registered = false

  @Volatile private var defaultNetwork: Network? = connectivityManager.activeNetwork

  private val _isOnline = MutableStateFlow(defaultNetwork?.let(::isOnline) == true)
  val isOnline: StateFlow<Boolean> = _isOnline.asStateFlow()

  fun getOnline(): Boolean = _isOnline.value

  /** Calls [onStateChanged] with the current state and on each change, on [scope]'s dispatcher. */
  fun observeOnline(scope: CoroutineScope, onStateChanged: (Boolean) -> Unit) {
    isOnline.onEach { isOnline -> onStateChanged(isOnline) }.launchIn(scope)
  }

  /** Whether [network] has INTERNET, or true when an Android 11 build refuses to say. */
  private fun isOnline(network: Network): Boolean =
    try {
      isOnline(connectivityManager.getNetworkCapabilities(network))
    } catch (e: SecurityException) {
      Timber.w(e, "Capabilities of $network refused, counting it as online")
      true
    }

  // Not VALIDATED: some networks never validate (a failing Private DNS, some hotspots and
  // corporate Wi-Fi) yet reach the stream, and the retry loop makes no connection while offline.
  private fun isOnline(capabilities: NetworkCapabilities?): Boolean =
    capabilities?.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) == true

  private val networkCallback =
    object : ConnectivityManager.NetworkCallback() {
      override fun onAvailable(network: Network) {
        Timber.d("Default network available: $network")
        defaultNetwork = network
        _isOnline.value = isOnline(network)
      }

      override fun onLost(network: Network) {
        Timber.d("Network lost: $network")
        if (network != defaultNetwork) return
        defaultNetwork = null
        _isOnline.value = false
      }

      override fun onCapabilitiesChanged(network: Network, capabilities: NetworkCapabilities) {
        if (network != defaultNetwork) return
        val online = isOnline(capabilities)
        Timber.d("Default network $network capabilities changed: online=$online")
        _isOnline.value = online
      }
    }

  init {
    try {
      connectivityManager.registerDefaultNetworkCallback(networkCallback)
      registered = true
      Timber.d(
        "Network monitoring started, initial state: ${if (_isOnline.value) "online" else "offline"}"
      )
    } catch (e: Exception) {
      Timber.e(e, "Failed to start network monitoring, counting the network as online")
      // Nothing would report a change: offline would hold the retry loop back for good.
      _isOnline.value = true
    }
  }

  /** Stops monitoring. A failed unregister leaves it running, so a later call retries. */
  fun destroy() {
    if (destroyed || !registered) {
      return
    }

    try {
      connectivityManager.unregisterNetworkCallback(networkCallback)
      destroyed = true
      Timber.d("Network monitoring stopped")
    } catch (e: Exception) {
      Timber.e(e, "Failed to stop network monitoring")
    }
  }
}
