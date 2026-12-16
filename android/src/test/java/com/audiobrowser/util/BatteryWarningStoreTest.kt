package com.audiobrowser.util

import android.content.ContextWrapper
import android.content.SharedPreferences
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment

@RunWith(RobolectricTestRunner::class)
class BatteryWarningStoreTest {
  @Test(timeout = 15000)
  fun `a failure during a warning read is kept`() {
    val context = RuntimeEnvironment.getApplication()
    BatteryWarningStore.recordFailure(context)
    val entered = CountDownLatch(1)
    val release = CountDownLatch(1)
    val monitored =
      object : ContextWrapper(context) {
        override fun getSharedPreferences(name: String, mode: Int): SharedPreferences {
          val prefs = super.getSharedPreferences(name, mode)
          return object : SharedPreferences by prefs {
            override fun getBoolean(key: String, default: Boolean): Boolean {
              val pending = prefs.getBoolean(key, default)
              entered.countDown()
              assertTrue("warning read was not released", release.await(5, TimeUnit.SECONDS))
              return pending
            }
          }
        }
      }
    runBlocking {
      val expectedVersion = BatteryWarningStore.warningVersion
      val clear =
        async(Dispatchers.IO) {
          BatteryWarningStore.clearWarningIfPending(monitored, expectedVersion)
        }
      try {
        assertTrue("warning read did not start", entered.await(5, TimeUnit.SECONDS))
        BatteryWarningStore.recordFailure(context)
      } finally {
        release.countDown()
      }
      assertNull(clear.await())
      assertTrue(BatteryWarningStore.isWarningPending(context))
    }
  }

  @Test(timeout = 15000)
  fun `a failure after a clear invalidates its notification version`() {
    val context = RuntimeEnvironment.getApplication()
    BatteryWarningStore.recordFailure(context)
    val clearedAt =
      BatteryWarningStore.clearWarningIfPending(context, BatteryWarningStore.warningVersion)
    assertNotNull(clearedAt)

    BatteryWarningStore.recordFailure(context)

    assertNotEquals(clearedAt, BatteryWarningStore.warningVersion)
    assertTrue(BatteryWarningStore.isWarningPending(context))
  }
}
