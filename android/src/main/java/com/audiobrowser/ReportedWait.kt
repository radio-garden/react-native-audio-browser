package com.audiobrowser

import android.os.SystemClock
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * How long a wait runs before [reportedWait] reports it as long, once, at WARN, which a host may
 * forward as a non-fatal. Only the report fires here: the wait goes on, and nothing ends it.
 */
internal const val LONG_WAIT_MS = 10_000L

/**
 * Runs [block], which may wait for something outside this code's control, and leaves its trail in
 * [ServiceLifecycleLog] under [instance]: a breadcrumb when it starts, one WARN line if it passes
 * [LONG_WAIT_MS], and a breadcrumb with the total when it ends, or when it is abandoned
 * (cancelled). Never fails or ends [block] on its own.
 */
internal suspend fun <T> reportedWait(
  instance: String,
  what: String,
  now: () -> Long = SystemClock::elapsedRealtime,
  block: suspend () -> T,
): T = coroutineScope {
  val startedMs = now()
  ServiceLifecycleLog.log(instance, "wait for $what started")
  val report = launch {
    delay(LONG_WAIT_MS)
    ServiceLifecycleLog.warn(instance, "still waiting for $what after ${LONG_WAIT_MS / 1000} s")
  }
  try {
    block().also {
      ServiceLifecycleLog.log(instance, "wait for $what ended after ${now() - startedMs} ms")
    }
  } catch (cancelled: CancellationException) {
    ServiceLifecycleLog.log(instance, "wait for $what abandoned after ${now() - startedMs} ms")
    throw cancelled
  } finally {
    report.cancel()
  }
}
