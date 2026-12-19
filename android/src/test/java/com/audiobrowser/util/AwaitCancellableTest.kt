package com.audiobrowser.util

import com.margelo.nitro.core.Promise
import java.lang.ref.WeakReference
import java.util.concurrent.TimeoutException
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.async
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.withTimeoutOrNull
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.mockito.ArgumentMatchers.any
import org.mockito.Mockito.doAnswer
import org.mockito.Mockito.mock
import org.mockito.Mockito.withSettings

@OptIn(ExperimentalCoroutinesApi::class)
class AwaitCancellableTest {

  @Test
  fun `an answer resumes the await with its value`() =
    runTest(timeout = 5.seconds) {
      val js = JsPromise<String>()
      val result = backgroundScope.async { js.promise.awaitCancellable() }
      runCurrent()

      js.resolve("answer")
      runCurrent()

      assertTrue(result.isCompleted)
      assertEquals("answer", result.await())
    }

  @Test
  fun `a rejection resumes the await with its error`() =
    runTest(timeout = 5.seconds) {
      val js = JsPromise<String>()
      val result = backgroundScope.async { runCatching { js.promise.awaitCancellable() } }
      runCurrent()

      js.reject(IllegalStateException("rejected"))
      runCurrent()

      assertTrue(result.isCompleted)
      assertEquals("rejected", result.await().exceptionOrNull()?.message)
    }

  @Test
  fun `a cancelled caller stops waiting and ignores a later answer`() =
    runTest(timeout = 5.seconds) {
      val js = JsPromise<String>()
      var after = false
      val caller =
        backgroundScope.async {
          js.promise.awaitCancellable()
          after = true
        }
      runCurrent()

      caller.cancel()
      runCurrent()
      assertTrue(caller.isCompleted)
      js.resolve("late")
      runCurrent()

      assertFalse(after)
    }

  @Test
  fun `a promise that never settles fails at its timeout`() =
    runTest(timeout = 5.seconds) {
      val js = JsPromise<String>()
      val result = backgroundScope.async { runCatching { js.promise.awaitOrTimeout() } }

      advanceTimeBy(FALLBACK_TIMEOUT - 1.seconds)
      runCurrent()
      assertFalse(result.isCompleted)
      advanceTimeBy(2.seconds)
      runCurrent()

      assertTrue(result.isCompleted)
      val error = result.await().exceptionOrNull()
      assertTrue(error is TimeoutException)
      assertFalse(error is CancellationException)
    }

  @Test
  fun `a nested promise's timeout covers both layers`() =
    runTest(timeout = 5.seconds) {
      val outer = JsPromise<Promise<String>>()
      val inner = JsPromise<String>()
      val result = backgroundScope.async { runCatching { outer.promise.awaitNestedOrTimeout() } }
      runCurrent()

      advanceTimeBy(FALLBACK_TIMEOUT / 2)
      outer.resolve(inner.promise)
      advanceTimeBy(FALLBACK_TIMEOUT / 2 + 1.seconds)
      runCurrent()

      assertTrue(result.isCompleted)
      assertTrue(result.await().exceptionOrNull() is TimeoutException)
    }

  @Test
  fun `a nested promise answers with the inner value`() =
    runTest(timeout = 5.seconds) {
      val outer = JsPromise<Promise<String>>()
      val inner = JsPromise<String>()
      val result = backgroundScope.async { outer.promise.awaitNestedOrTimeout() }
      runCurrent()

      outer.resolve(inner.promise)
      runCurrent()
      inner.resolve("answer")
      runCurrent()

      assertTrue(result.isCompleted)
      assertEquals("answer", result.await())
    }

  @Test
  fun `an outer timeout keeps its cancellation`() =
    runTest(timeout = 5.seconds) {
      val js = JsPromise<String>()
      val result =
        backgroundScope.async {
          runCatching { withTimeoutOrNull(FALLBACK_TIMEOUT / 2) { js.promise.awaitOrTimeout() } }
        }

      advanceTimeBy(FALLBACK_TIMEOUT / 2 + 1.seconds)
      runCurrent()

      assertTrue(result.isCompleted)
      assertEquals(Result.success(null), result.await())
    }

  @Test
  fun `a nested promise's rejection leaves out Nitro's error name`() =
    runTest(timeout = 5.seconds) {
      assertEquals("token expired", nestedRejection("Error: token expired"))
      assertEquals("bad header", nestedRejection("TypeError: bad header"))
      assertEquals("upstream: 503", nestedRejection("Error: upstream: 503"))
    }

  @Test
  fun `a nested promise's rejection keeps a name that is not an error name`() =
    runTest(timeout = 5.seconds) {
      assertEquals("Timeout: took 30s", nestedRejection("Timeout: took 30s"))
      assertEquals("ErrorCode: 7", nestedRejection("ErrorCode: 7"))
    }

  @Test
  fun `a throw before the nested promise keeps its message whole`() =
    runTest(timeout = 5.seconds) {
      val outer = JsPromise<Promise<String>>()
      outer.reject(RuntimeException("Error: thrown\n\nwith a blank line"))
      val message = runCatching { outer.promise.awaitNested() }.exceptionOrNull()?.message
      assertEquals("Error: thrown\n\nwith a blank line", message)
    }

  @Test
  fun `a JS promise's rejection leaves out Nitro's error name`() =
    runTest(timeout = 5.seconds) {
      val js = JsPromise<String>().apply { reject(RuntimeException("RangeError: too far")) }
      assertEquals(
        "too far",
        runCatching { js.promise.awaitJsPromise() }.exceptionOrNull()?.message,
      )
    }

  @Test
  fun `a settled awaitOrTimeout releases its promise while its listeners stay rooted`() =
    runTest(timeout = 5.seconds) {
      val retainedListeners = mutableListOf<Any>()
      val ref = awaitSettledWithRetainedListeners(retainedListeners)
      assertEquals(2, retainedListeners.size)
      assertCollected(ref)
    }

  @Test
  fun `a timed-out awaitOrTimeout releases its promise while its listeners stay rooted`() =
    runTest(timeout = 5.seconds) {
      val retainedListeners = mutableListOf<Any>()
      val ref = awaitTimedOutWithRetainedListeners(retainedListeners)
      assertEquals(2, retainedListeners.size)
      assertCollected(ref)
    }

  @Test
  fun `a settled awaitNestedOrTimeout with an already-resolved inner promise skips inner catch and releases both promises`() =
    runTest(timeout = 5.seconds) {
      val retainedListeners = mutableListOf<Any>()
      var innerCatchCount = 0
      val (outerRef, innerRef) =
        awaitNestedSettledWithRetainedListeners(retainedListeners) { innerCatchCount++ }
      assertEquals(0, innerCatchCount)
      assertCollected(outerRef)
      assertCollected(innerRef)
    }

  private suspend fun nestedRejection(what: String): String? {
    val inner = JsPromise<String>().apply { reject(RuntimeException(what)) }
    val outer = JsPromise<Promise<String>>().apply { resolve(inner.promise) }
    return runCatching { outer.promise.awaitNested() }.exceptionOrNull()?.message
  }

  private fun <T> retainedPromise(
    retainedListeners: MutableList<Any>,
    preResolved: Result<T>? = null,
    onCatchRegistered: () -> Unit = {},
  ): Pair<Promise<T>, (T) -> Unit> {
    @Suppress("UNCHECKED_CAST")
    val promise = mock(Promise::class.java, withSettings().stubOnly()) as Promise<T>
    var state = preResolved
    val onResolved = mutableListOf<(T) -> Unit>()

    doAnswer {
        @Suppress("UNCHECKED_CAST") val listener = it.arguments[0] as (T) -> Unit
        retainedListeners.add(listener)
        state?.onSuccess(listener) ?: onResolved.add(listener)
        it.mock
      }
      .`when`(promise)
      .then(any() ?: {})

    doAnswer {
        @Suppress("UNCHECKED_CAST") val listener = it.arguments[0] as (Throwable) -> Unit
        onCatchRegistered()
        retainedListeners.add(listener)
        state?.onFailure(listener)
        it.mock
      }
      .`when`(promise)
      .catch(any() ?: {})

    val resolve: (T) -> Unit = { value ->
      state = Result.success(value)
      onResolved.forEach { it(value) }
      onResolved.clear()
    }
    return promise to resolve
  }

  private suspend fun TestScope.awaitSettledWithRetainedListeners(
    retainedListeners: MutableList<Any>
  ): WeakReference<Promise<String>> {
    val (promise, resolve) = retainedPromise<String>(retainedListeners)
    val job = backgroundScope.async { promise.awaitOrTimeout() }
    runCurrent()
    resolve("answer")
    runCurrent()
    assertEquals("answer", job.await())
    return WeakReference(promise)
  }

  private suspend fun TestScope.awaitTimedOutWithRetainedListeners(
    retainedListeners: MutableList<Any>
  ): WeakReference<Promise<String>> {
    val (promise, _) = retainedPromise<String>(retainedListeners)
    val job = backgroundScope.async { runCatching { promise.awaitOrTimeout() } }
    runCurrent()
    advanceTimeBy(FALLBACK_TIMEOUT + 1.seconds)
    runCurrent()
    assertTrue(job.await().exceptionOrNull() is TimeoutException)
    return WeakReference(promise)
  }

  private suspend fun TestScope.awaitNestedSettledWithRetainedListeners(
    retainedListeners: MutableList<Any>,
    onInnerCatch: () -> Unit,
  ): Pair<WeakReference<Promise<Promise<String>>>, WeakReference<Promise<String>>> {
    val (inner, _) =
      retainedPromise(
        retainedListeners,
        preResolved = Result.success("answer"),
        onCatchRegistered = onInnerCatch,
      )
    val (outer, resolveOuter) = retainedPromise<Promise<String>>(retainedListeners)
    val job = backgroundScope.async { outer.awaitNestedOrTimeout() }
    runCurrent()
    resolveOuter(inner)
    runCurrent()
    assertEquals("answer", job.await())
    return WeakReference(outer) to WeakReference(inner)
  }

  private fun assertCollected(ref: WeakReference<*>) {
    // Flush Mockito's thread-local last-invocation slot before running GC.
    mock(Runnable::class.java).run()
    repeat(20) {
      System.gc()
      System.runFinalization()
      if (ref.get() == null) return
      Thread.sleep(15)
    }
    assertNull(ref.get())
  }
}
