package com.audiobrowser.util

import android.app.ActivityManager
import android.content.Context
import android.content.ContextWrapper
import android.content.SharedPreferences
import android.os.PowerManager
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withContext
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNotSame
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.mockito.Mockito.mock
import org.mockito.Mockito.`when`
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment

@RunWith(RobolectricTestRunner::class)
class BatteryStatusMonitorTest {
  /** @canon spec-android-foreground-battery-checks-leave-main */
  @Test(timeout = 15000)
  fun `a blocked system lookup leaves main free and a changed status clears the warning off main`() {
    val mainThread = Thread.currentThread()
    val entered = CountDownLatch(1)
    val release = CountDownLatch(1)
    val context = RuntimeEnvironment.getApplication()
    val power = mock(PowerManager::class.java)
    val activity = mock(ActivityManager::class.java)
    var unrestricted = false
    var preferencesOpened = false
    `when`(power.isIgnoringBatteryOptimizations(context.packageName)).thenAnswer {
      assertNotSame(mainThread, Thread.currentThread())
      unrestricted
    }
    `when`(activity.isBackgroundRestricted).thenAnswer {
      assertNotSame(mainThread, Thread.currentThread())
      false
    }
    val monitoredContext =
      object : ContextWrapper(context) {
        override fun getSystemService(name: String): Any? {
          assertNotSame(mainThread, Thread.currentThread())
          entered.countDown()
          assertTrue("system lookup was not released", release.await(5, TimeUnit.SECONDS))
          return when (name) {
            Context.POWER_SERVICE -> power
            Context.ACTIVITY_SERVICE -> activity
            else -> super.getSystemService(name)
          }
        }

        override fun getSharedPreferences(name: String, mode: Int): SharedPreferences {
          assertNotSame(mainThread, Thread.currentThread())
          preferencesOpened = true
          return super.getSharedPreferences(name, mode)
        }
      }
    val monitor = BatteryStatusMonitor(monitoredContext)
    BatteryWarningStore.recordFailure(context)

    runBlocking {
      val baseline =
        async(start = CoroutineStart.UNDISPATCHED) {
          monitor.check(BatteryWarningStore.warningVersion)
        }
      try {
        withContext(Dispatchers.IO) {
          assertTrue("system lookup did not start", entered.await(5, TimeUnit.SECONDS))
        }
        assertFalse(baseline.isCompleted)
      } finally {
        release.countDown()
      }
      assertNull(baseline.await())
      unrestricted = true
      val change = monitor.check(BatteryWarningStore.warningVersion)
      assertEquals(BatteryOptimizationHelper.Status.UNRESTRICTED, change?.status)
      assertNotNull(change?.warningClearedAt)
      assertTrue(preferencesOpened)
      assertFalse(BatteryWarningStore.isWarningPending(context))
      assertNull(monitor.check(BatteryWarningStore.warningVersion))
    }
  }

  /** @canon spec-android-foreground-battery-checks-leave-main */
  @Test(timeout = 15000)
  fun `a failure during a status lookup survives an unrestricted result`() {
    val context = RuntimeEnvironment.getApplication()
    val entered = CountDownLatch(1)
    val release = CountDownLatch(1)
    val power = mock(PowerManager::class.java)
    val activity = mock(ActivityManager::class.java)
    var unrestricted = false
    var blockLookup = false
    `when`(power.isIgnoringBatteryOptimizations(context.packageName)).thenAnswer { unrestricted }
    `when`(activity.isBackgroundRestricted).thenReturn(false)
    val monitoredContext =
      object : ContextWrapper(context) {
        override fun getSystemService(name: String): Any? {
          if (blockLookup && name == Context.POWER_SERVICE) {
            entered.countDown()
            assertTrue("status lookup was not released", release.await(5, TimeUnit.SECONDS))
          }
          return when (name) {
            Context.POWER_SERVICE -> power
            Context.ACTIVITY_SERVICE -> activity
            else -> super.getSystemService(name)
          }
        }
      }
    val monitor = BatteryStatusMonitor(monitoredContext)
    runBlocking {
      assertNull(monitor.check(BatteryWarningStore.warningVersion))
      unrestricted = true
      blockLookup = true
      val admittedVersion = BatteryWarningStore.warningVersion
      val check = async(start = CoroutineStart.UNDISPATCHED) { monitor.check(admittedVersion) }
      try {
        withContext(Dispatchers.IO) {
          assertTrue("status lookup did not start", entered.await(5, TimeUnit.SECONDS))
        }
        BatteryWarningStore.recordFailure(context)
      } finally {
        release.countDown()
      }
      val change = check.await()
      assertEquals(BatteryOptimizationHelper.Status.UNRESTRICTED, change?.status)
      assertNull(change?.warningClearedAt)
      assertTrue(BatteryWarningStore.isWarningPending(context))
    }
  }
}
