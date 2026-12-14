package com.audiobrowser.util

import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.os.Looper
import java.util.concurrent.CountDownLatch
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class OutputSwitcherTest {
  /** @canon spec-direct-system-routing-calls-run-off-main */
  @Test(timeout = 5000)
  fun `a stalled system switcher leaves main free and a refusal opens the settings panel`() {
    val entered = CountDownLatch(1)
    val unblock = CountDownLatch(1)
    val opened = CountDownLatch(1)
    var intent: Intent? = null
    var onMain = true
    val context =
      object : ContextWrapper(RuntimeEnvironment.getApplication()) {
        override fun getApplicationContext(): Context = this

        override fun startActivity(value: Intent) {
          intent = value
          opened.countDown()
        }
      }
    val worker = Executors.newSingleThreadExecutor()
    try {
      OutputSwitcher.open(context, worker) {
        onMain = Looper.myLooper() == Looper.getMainLooper()
        entered.countDown()
        check(unblock.await(2, TimeUnit.SECONDS))
        false
      }
      assertTrue(entered.await(2, TimeUnit.SECONDS))
      assertFalse(onMain)
      assertNull(intent)
      unblock.countDown()
      assertTrue(opened.await(2, TimeUnit.SECONDS))
      assertEquals("com.android.settings.panel.action.MEDIA_OUTPUT", intent!!.action)
      assertEquals(
        context.packageName,
        intent!!.getStringExtra("com.android.settings.panel.extra.PACKAGE_NAME"),
      )
      assertTrue(intent!!.flags and Intent.FLAG_ACTIVITY_NEW_TASK != 0)
    } finally {
      unblock.countDown()
      worker.shutdownNow()
      assertTrue(worker.awaitTermination(2, TimeUnit.SECONDS))
    }
  }
}
