package com.audiobrowser

import android.util.Log
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.async
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import timber.log.Timber

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
class ReportedWaitTest {
  private val lines = mutableListOf<Pair<Int, String>>()
  private val tree =
    object : Timber.Tree() {
      override fun log(priority: Int, tag: String?, message: String, t: Throwable?) {
        if (tag == ServiceLifecycleLog.TAG) lines += priority to message.substringBefore(" pid=")
      }
    }

  @Before fun plant() = Timber.plant(tree)

  @After fun uproot() = Timber.uproot(tree)

  private fun TestScope.waitOn(done: CompletableDeferred<Unit>) = async {
    reportedWait("owner#1", "the service", now = { testScheduler.currentTime }) { done.await() }
  }

  @Test
  fun `a short wait leaves its start and its end as breadcrumbs`() = runTest {
    val done = CompletableDeferred<Unit>()
    val wait = waitOn(done)
    runCurrent()
    advanceTimeBy(250)

    done.complete(Unit)
    wait.await()

    assertEquals(
      listOf(
        Log.INFO to "owner#1 wait for the service started",
        Log.INFO to "owner#1 wait for the service ended after 250 ms",
      ),
      lines,
    )
  }

  @Test
  fun `a long wait is reported once at the threshold, goes on, and ends as a breadcrumb`() =
    runTest {
      val done = CompletableDeferred<Unit>()
      val wait = waitOn(done)
      runCurrent()

      advanceTimeBy(LONG_WAIT_MS + 15_000)
      assertFalse(wait.isCompleted)
      done.complete(Unit)
      wait.await()

      assertEquals(
        listOf(
          Log.INFO to "owner#1 wait for the service started",
          Log.WARN to "owner#1 still waiting for the service after ${LONG_WAIT_MS / 1000} s",
          Log.INFO to "owner#1 wait for the service ended after ${LONG_WAIT_MS + 15_000} ms",
        ),
        lines,
      )
    }

  @Test
  fun `a cancelled wait is logged as abandoned, not ended`() = runTest {
    val wait = waitOn(CompletableDeferred())
    runCurrent()
    advanceTimeBy(500)

    wait.cancel()
    runCurrent()

    assertEquals(
      listOf(
        Log.INFO to "owner#1 wait for the service started",
        Log.INFO to "owner#1 wait for the service abandoned after 500 ms",
      ),
      lines,
    )
  }

  @Test
  fun `a wait never ends on its own`() = runTest {
    val done = CompletableDeferred<Unit>()
    val wait = waitOn(done)
    runCurrent()

    advanceTimeBy(LONG_WAIT_MS * 100)

    assertFalse(wait.isCompleted)
    assertEquals(1, lines.count { it.first == Log.WARN })
    done.complete(Unit)
    wait.await()
  }
}
