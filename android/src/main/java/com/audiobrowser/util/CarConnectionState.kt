package com.audiobrowser.util

import android.content.Context
import androidx.annotation.MainThread
import androidx.car.app.connection.CarConnection
import java.util.concurrent.CopyOnWriteArraySet

/**
 * Whether Android Auto or Automotive is connected, from androidx.car.app's [CarConnection]: one
 * observer for the process, which JS and the player both read.
 */
object CarConnectionState {
  @Volatile
  var connected = false
    private set

  private val listeners = CopyOnWriteArraySet<(Boolean) -> Unit>()
  private var started = false

  /** Starts observing, once per process. */
  @MainThread
  fun start(context: Context) {
    if (started) return
    started = true
    CarConnection(context.applicationContext).type.observeForever {
      update(it != CarConnection.CONNECTION_TYPE_NOT_CONNECTED)
    }
  }

  @MainThread
  internal fun update(connected: Boolean) {
    if (connected == this.connected) return
    this.connected = connected
    listeners.forEach { it(connected) }
  }

  /** Calls [listener] on main with each change, until the returned function is called. */
  fun listen(listener: (Boolean) -> Unit): () -> Unit {
    listeners += listener
    return { listeners -= listener }
  }
}
