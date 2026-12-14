package com.audiobrowser

import android.os.Process
import android.os.SystemClock
import java.util.concurrent.atomic.AtomicInteger
import timber.log.Timber

/**
 * The service's lifecycle, one line per event at INFO under [TAG], for a host app's crash reporter
 * to keep: plant a Timber tree that takes [TAG]. Each line names the service instance (`svc#n`) and
 * ends with the pid and the time since the process started.
 */
object ServiceLifecycleLog {
  const val TAG = "AudioBrowserLifecycle"

  private val instances = AtomicInteger()
  private val sessions = AtomicInteger()

  /** Sessions built and not yet released in this process; Media3 allows one. */
  val liveSessions: Int
    get() = sessions.get()

  internal fun nextInstance(): String = "svc#${instances.incrementAndGet()}"

  internal fun sessionBuilt(instance: String) =
    log(instance, "session built live=${sessions.incrementAndGet()}")

  internal fun sessionReleased(instance: String) =
    log(instance, "session released live=${sessions.decrementAndGet()}")

  internal fun log(instance: String, event: String) {
    val uptimeMs = SystemClock.elapsedRealtime() - Process.getStartElapsedRealtime()
    Timber.tag(TAG).i("$instance $event pid=${Process.myPid()} up=${uptimeMs}ms")
  }
}
