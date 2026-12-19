package com.audiobrowser

import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import kotlin.concurrent.thread
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class RunBlockingOrFallbackTest {

  @Test
  fun `active scope returns the block result`() {
    val scope = CoroutineScope(SupervisorJob() + Dispatchers.Unconfined)
    try {
      assertEquals(42, scope.runBlockingOrFallback(-1) { 42 })
    } finally {
      scope.cancel()
    }
  }

  @Test
  fun `already cancelled scope returns the fallback`() {
    val scope = CoroutineScope(SupervisorJob() + Dispatchers.Unconfined)
    scope.cancel()

    assertEquals("fallback", scope.runBlockingOrFallback("fallback") { "ok" })
  }

  @Test
  fun `scope cancelled while waiting returns the fallback`() {
    val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    val entered = CountDownLatch(1)
    val gate = CompletableDeferred<Unit>()
    var result: String? = null
    val worker = thread {
      result =
        scope.runBlockingOrFallback("fallback") {
          entered.countDown()
          gate.await()
          "ok"
        }
    }

    assertTrue(entered.await(2, TimeUnit.SECONDS))
    scope.cancel()
    worker.join(2000)

    assertEquals("fallback", result)
  }

  @Test
  fun `non-cancellation exception propagates`() {
    val scope = CoroutineScope(SupervisorJob() + Dispatchers.Unconfined)
    try {
      assertThrows(IllegalStateException::class.java) {
        scope.runBlockingOrFallback("fallback") { throw IllegalStateException("boom") }
      }
    } finally {
      scope.cancel()
    }
  }

  @Test
  fun `cancellation thrown by block while scope is active propagates`() {
    val scope = CoroutineScope(SupervisorJob() + Dispatchers.Unconfined)
    try {
      assertThrows(kotlinx.coroutines.CancellationException::class.java) {
        scope.runBlockingOrFallback("fallback") {
          throw kotlinx.coroutines.CancellationException("block failed")
        }
      }
    } finally {
      scope.cancel()
    }
  }
}
