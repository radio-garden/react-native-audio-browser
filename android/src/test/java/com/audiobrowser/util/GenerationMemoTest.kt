package com.audiobrowser.util

import java.util.concurrent.atomic.AtomicInteger
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.cancel
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.yield
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class GenerationMemoTest {

  private class Failure : RuntimeException()

  private class Gate {
    val runs = AtomicInteger(0)
    @Volatile var input = 0
    private val waiters = mutableListOf<CompletableDeferred<Unit>>()

    suspend fun run(): Int {
      runs.incrementAndGet()
      val value = input
      val gate = CompletableDeferred<Unit>()
      synchronized(waiters) { waiters.add(gate) }
      gate.await()
      return value
    }

    fun release() {
      val pending =
        synchronized(waiters) {
          val copy = waiters.toList()
          waiters.clear()
          copy
        }
      for (waiter in pending) waiter.complete(Unit)
    }

    suspend fun waitForRuns(count: Int) {
      repeat(1000) {
        if (runs.get() >= count) return
        yield()
      }
      error("expected $count runs, saw ${runs.get()}")
    }
  }

  private class Runs {
    private val waiters = mutableListOf<CompletableDeferred<Int>>()
    val count: Int
      get() = synchronized(waiters) { waiters.size }

    suspend fun run(): Int {
      val deferred = CompletableDeferred<Int>()
      synchronized(waiters) { waiters.add(deferred) }
      return deferred.await()
    }

    fun release(index: Int, result: Result<Int>) {
      val waiter = synchronized(waiters) { waiters[index] }
      result.onSuccess { waiter.complete(it) }.onFailure { waiter.completeExceptionally(it) }
    }

    suspend fun waitForRuns(expected: Int) {
      repeat(1000) {
        if (count >= expected) return
        yield()
      }
      error("expected $expected runs, saw $count")
    }
  }

  /** @canon spec-requests-during-a-run-share-it */
  @Test
  fun `concurrent callers share one computation`() =
    runTest(timeout = 5.seconds) {
      val memo = GenerationMemo<Int>(backgroundScope)
      val gate = Gate().apply { input = 1 }
      val first = async { memo.value { gate.run() } }
      val second = async { memo.value { gate.run() } }
      gate.waitForRuns(1)
      gate.release()
      assertEquals(1, first.await())
      assertEquals(1, second.await())
      assertEquals(1, gate.runs.get())
    }

  /** @canon spec-a-resolver-is-reused-within-a-generation */
  @Test
  fun `keeps the value within a generation`() =
    runTest(timeout = 5.seconds) {
      val memo = GenerationMemo<Int>(backgroundScope)
      assertEquals(1, memo.value { 1 })
      assertEquals(1, memo.value { 2 })
    }

  @Test
  fun `keeps a null value within a generation`() =
    runTest(timeout = 5.seconds) {
      val memo = GenerationMemo<Int?>(backgroundScope)
      var calls = 0
      assertEquals(
        null,
        memo.value {
          calls += 1
          null
        },
      )
      assertEquals(
        null,
        memo.value {
          calls += 1
          2
        },
      )
      assertEquals(1, calls)
    }

  /** @canon spec-a-new-generation-runs-the-resolver-again */
  @Test
  fun `invalidate computes again`() =
    runTest(timeout = 5.seconds) {
      val memo = GenerationMemo<Int>(backgroundScope)
      assertEquals(1, memo.value { 1 })
      memo.invalidate()
      assertEquals(2, memo.value { 2 })
    }

  @Test
  fun `a result that lands after an invalidation is recomputed`() =
    runTest(timeout = 5.seconds) {
      val memo = GenerationMemo<Int>(backgroundScope)
      val gate = Gate().apply { input = 1 }
      val result = async { memo.value { gate.run() } }
      gate.waitForRuns(1)
      gate.input = 2
      memo.invalidate()
      gate.release()
      gate.waitForRuns(2)
      gate.release()
      assertEquals(2, result.await())
    }

  /** @canon spec-a-failed-resolve-is-not-kept */
  @Test
  fun `a failure is not kept`() =
    runTest(timeout = 5.seconds) {
      val memo = GenerationMemo<Int>(backgroundScope)
      val first = runCatching { memo.value { throw Failure() } }
      assertTrue(first.exceptionOrNull() is Failure)
      assertEquals(3, memo.value { 3 })
    }

  @Test
  fun `a failure that lands after an invalidation is retried`() =
    runTest(timeout = 5.seconds) {
      val memo = GenerationMemo<Int>(backgroundScope)
      val gate = Gate()
      val result = async {
        memo.value {
          val input = gate.run()
          if (input == 0) throw Failure()
          input
        }
      }
      gate.waitForRuns(1)
      gate.input = 4
      memo.invalidate()
      gate.release()
      gate.waitForRuns(2)
      gate.release()
      assertEquals(4, result.await())
    }

  @Test
  fun `a cancelled caller stops retrying`() =
    runTest(timeout = 5.seconds) {
      val memo = GenerationMemo<Int>(backgroundScope)
      val gate = Gate()
      val result = async { memo.value { gate.run() } }
      gate.waitForRuns(1)
      memo.invalidate()
      result.cancel()
      gate.release()
      val outcome = runCatching { result.await() }
      assertTrue(outcome.exceptionOrNull() is CancellationException)
      assertEquals(1, gate.runs.get())
    }

  @Test
  fun `a cancelled caller leaves while the computation runs on`() =
    runTest(timeout = 5.seconds) {
      val memo = GenerationMemo<Int>(backgroundScope)
      val gate = Gate().apply { input = 5 }
      val cancelled = async { memo.value { gate.run() } }
      val other = async { memo.value { gate.run() } }
      gate.waitForRuns(1)
      cancelled.cancel()
      val cancelledOutcome = runCatching { cancelled.await() }
      assertTrue(cancelledOutcome.exceptionOrNull() is CancellationException)
      gate.release()
      assertEquals(5, other.await())
      assertEquals(1, gate.runs.get())
    }

  @Test
  fun `a caller after a cancelled one joins the running computation`() =
    runTest(timeout = 5.seconds) {
      val memo = GenerationMemo<Int>(backgroundScope)
      val gate = Gate().apply { input = 6 }
      val cancelled = async { memo.value { gate.run() } }
      gate.waitForRuns(1)
      cancelled.cancel()
      runCatching { cancelled.await() }
      val later = async { memo.value { gate.run() } }
      repeat(20) { yield() }
      gate.release()
      assertEquals(6, later.await())
      assertEquals(1, gate.runs.get())
    }

  @Test
  fun `a failure after every caller left is not kept`() =
    runTest(timeout = 5.seconds) {
      val memo = GenerationMemo<Int>(backgroundScope)
      val gate = Gate()
      val cancelled = async {
        memo.value {
          val input = gate.run()
          if (input == 0) throw Failure()
          input
        }
      }
      gate.waitForRuns(1)
      cancelled.cancel()
      runCatching { cancelled.await() }
      gate.release()
      repeat(20) { yield() }
      gate.input = 7
      val later = async { memo.value { gate.run() } }
      gate.waitForRuns(2)
      gate.release()
      assertEquals(7, later.await())
    }

  @Test
  fun `a new generation's value releases the callers of an earlier silent run`() =
    runTest(timeout = 5.seconds) {
      val memo = GenerationMemo<Int>(backgroundScope)
      val runs = Runs()
      val early = async { memo.value { runs.run() } }
      runs.waitForRuns(1)
      memo.invalidate()
      val late = async { memo.value { runs.run() } }
      runs.waitForRuns(2)
      runs.release(1, Result.success(2))
      assertEquals(2, late.await())
      assertEquals(2, early.await())
      runs.release(0, Result.success(1))
    }

  @Test
  fun `cancelling the owning scope fails waiting callers`() =
    runTest(timeout = 5.seconds) {
      val owningScope = CoroutineScope(SupervisorJob() + StandardTestDispatcher(testScheduler))
      val memo = GenerationMemo<Int>(owningScope)
      val gate = Gate()
      val waiting = async { runCatching { memo.value { gate.run() } } }
      gate.waitForRuns(1)
      owningScope.cancel()
      val outcome = waiting.await()
      assertTrue(outcome.exceptionOrNull() is CancellationException)
    }

  @Test
  fun `concurrent callers across threads share one run per generation`() =
    kotlinx.coroutines.runBlocking(kotlinx.coroutines.Dispatchers.Default) {
      val memo = GenerationMemo<Int>(this)
      val runs = AtomicInteger(0)
      val results =
        (1..16).map {
          async {
            memo.value {
              Thread.sleep(20)
              runs.incrementAndGet()
            }
          }
        }
      assertEquals(List(16) { 1 }, results.map { it.await() })
      assertEquals(1, runs.get())
    }
}
