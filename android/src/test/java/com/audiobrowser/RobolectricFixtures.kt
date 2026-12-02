package com.audiobrowser

import android.os.Looper
import java.time.Duration
import org.junit.Assert.fail
import org.robolectric.Shadows.shadowOf
import org.robolectric.shadows.ShadowSystemClock

/**
 * Idles the Robolectric main looper until [condition] holds, advancing [ShadowSystemClock] by
 * [clockStep] per 10 ms iteration (defaulting to real-time pace so background ExoPlayer threads
 * stay synchronized with the looper's clock).
 */
internal fun idleUntil(
  what: String,
  clockStep: Duration = Duration.ofMillis(10),
  timeout: Duration = Duration.ofSeconds(5),
  afterIdle: () -> Unit = {},
  describe: () -> String = { "" },
  condition: () -> Boolean,
) {
  val deadline = System.nanoTime() + timeout.toNanos()
  while (System.nanoTime() < deadline) {
    if (condition()) return
    if (!clockStep.isZero) ShadowSystemClock.advanceBy(clockStep)
    shadowOf(Looper.getMainLooper()).idle()
    afterIdle()
    if (condition()) return
    Thread.sleep(10)
  }
  val detail = describe()
  val suffix = if (detail.isEmpty()) "" else " ($detail)"
  fail("timed out waiting for $what$suffix")
}
