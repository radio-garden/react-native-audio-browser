package com.audiobrowser

import android.os.Process
import android.os.SystemClock
import android.util.Log
import java.util.concurrent.atomic.AtomicInteger
import timber.log.Timber

/**
 * The lifecycle of the service and of the player it shares with AudioBrowser, one line per event
 * under [TAG], for a host app's crash reporter to keep: plant a Timber tree that takes [TAG]. Each
 * line names the instance (`svc#n` for a service, `owner#n` for a [PlayerOwner]) and ends with the
 * pid and the time since the process started. Events are INFO; the one WARN line is a wait that
 * passed [LONG_WAIT_MS], which a host may report as a non-fatal.
 */
object ServiceLifecycleLog {
  const val TAG = "AudioBrowserLifecycle"

  private val instances = AtomicInteger()
  private val owners = AtomicInteger()
  private val sessions = AtomicInteger()

  /** Sessions built and not yet released in this process; Media3 allows one per session id. */
  val liveSessions: Int
    get() = sessions.get()

  internal fun nextInstance(): String = "svc#${instances.incrementAndGet()}"

  internal fun nextOwner(): String = "owner#${owners.incrementAndGet()}"

  internal fun sessionBuilt(instance: String) =
    log(instance, "session built live=${sessions.incrementAndGet()}")

  internal fun sessionReleased(instance: String) =
    log(instance, "session released live=${sessions.decrementAndGet()}")

  internal fun log(instance: String, event: String) = log(Log.INFO, instance, event)

  internal fun warn(instance: String, event: String) = log(Log.WARN, instance, event)

  private fun log(priority: Int, instance: String, event: String) {
    val uptimeMs = SystemClock.elapsedRealtime() - Process.getStartElapsedRealtime()
    Timber.tag(TAG).log(priority, "$instance $event pid=${Process.myPid()} up=${uptimeMs}ms")
  }
}
