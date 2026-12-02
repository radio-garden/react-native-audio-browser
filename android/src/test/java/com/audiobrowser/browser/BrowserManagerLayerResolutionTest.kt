package com.audiobrowser.browser

import com.audiobrowser.TestFixtures.mediaConfig
import com.audiobrowser.TestFixtures.track
import com.audiobrowser.navigationErrorFor
import com.audiobrowser.util.FALLBACK_TIMEOUT
import com.audiobrowser.util.JsPromise
import com.margelo.nitro.audiobrowser.NavigationErrorType
import com.margelo.nitro.audiobrowser.TransformableRequestConfig
import com.margelo.nitro.core.Promise
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.async
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** Covers the per-generation layer cache and the viewMoreTitle callback. */
// Robolectric provides the android.util.LruCache whose evictAll() clearContentCache calls.
@RunWith(RobolectricTestRunner::class)
class BrowserManagerLayerResolutionTest {

  private lateinit var browserManager: BrowserManager

  @Before
  fun setup() {
    browserManager = BrowserManager()
  }

  private fun staticConfig(path: String): TransformableRequestConfig =
    TransformableRequestConfig(
      transform = null,
      transformSync = null,
      method = null,
      path = path,
      baseUrl = null,
      headers = null,
      query = null,
      body = null,
      contentType = null,
      userAgent = null,
    )

  private fun nested(
    config: TransformableRequestConfig
  ): Promise<Promise<TransformableRequestConfig>> =
    JsPromise<Promise<TransformableRequestConfig>>()
      .apply { resolve(JsPromise<TransformableRequestConfig>().apply { resolve(config) }.promise) }
      .promise

  @Test
  fun `static layers resolve to the config's own`() = runTest {
    val request = staticConfig("/request")
    val browse = staticConfig("/browse")
    browserManager.config = BrowserConfig(request = request, browse = browse)

    assertSame(request, browserManager.resolvedRequestConfig())
    assertSame(browse, browserManager.resolvedBrowseConfig())
  }

  @Test
  fun `a resolver runs once per generation`() = runTest {
    var calls = 0
    browserManager.config =
      BrowserConfig(
        requestResolver = {
          calls += 1
          nested(staticConfig("/v$calls"))
        }
      )

    assertEquals("/v1", browserManager.resolvedRequestConfig()?.path)
    assertEquals("/v1", browserManager.resolvedRequestConfig()?.path)
    assertEquals(1, calls)

    browserManager.clearContentCache()
    assertEquals("/v2", browserManager.resolvedRequestConfig()?.path)
    assertEquals(2, calls)
  }

  @Test
  fun `a new config re-resolves the layers`() = runTest {
    browserManager.config = BrowserConfig(request = staticConfig("/v1"))
    assertEquals("/v1", browserManager.resolvedRequestConfig()?.path)

    val request2 = staticConfig("/v2")
    browserManager.config = BrowserConfig(request = request2)
    assertSame(request2, browserManager.resolvedRequestConfig())
  }

  @Test
  fun `no layers resolve to null`() = runTest {
    browserManager.config = BrowserConfig()

    assertNull(browserManager.resolvedRequestConfig())
    assertNull(browserManager.resolvedBrowseConfig())
  }

  @Test
  fun `a throwing browseResolver leaves the request layer resolved`() = runTest {
    val request = staticConfig("/request")
    browserManager.config =
      BrowserConfig(
        request = request,
        browseResolver = { throw IllegalStateException("browse resolver failed") },
      )

    assertSame(request, browserManager.resolvedRequestConfig())
    assertThrows(CallbackException::class.java) {
      runBlocking { browserManager.resolvedBrowseConfig() }
    }
    assertSame(request, browserManager.resolvedRequestConfig())
  }

  @Test
  fun `viewMoreTitle falls back to the in-code default when unconfigured`() = runTest {
    browserManager.config = BrowserConfig()

    assertEquals(BrowserManager.DEFAULT_VIEW_MORE_TITLE, browserManager.viewMoreTitle())
  }

  /** @canon spec-a-layer-resolver-that-never-answers-fails-its-request-after-10-s */
  @Test
  fun `a requestResolver that never answers fails with callback-error at FALLBACK_TIMEOUT`() =
    runTest(timeout = 5.seconds) {
      val manager = BrowserManager(pageContext = StandardTestDispatcher(testScheduler))
      manager.config =
        BrowserConfig(
          requestResolver = { JsPromise<Promise<TransformableRequestConfig>>().promise }
        )
      val request = backgroundScope.async { runCatching { manager.resolvedRequestConfig() } }

      advanceTimeBy(FALLBACK_TIMEOUT - 1.milliseconds)
      runCurrent()
      assertFalse(request.isCompleted)
      advanceTimeBy(1.milliseconds)
      runCurrent()
      assertTrue(request.isCompleted)

      val error = navigationErrorFor(request.await().exceptionOrNull() as CallbackException)
      assertEquals(NavigationErrorType.CALLBACK_ERROR, error.code)
      assertEquals("JS callback outran 10s", error.message)
    }

  /** @canon spec-a-layer-resolver-that-never-answers-fails-its-request-after-10-s */
  @Test
  fun `a browseResolver that never answers fails with callback-error at FALLBACK_TIMEOUT`() =
    runTest(timeout = 5.seconds) {
      val manager = BrowserManager(pageContext = StandardTestDispatcher(testScheduler))
      manager.config =
        BrowserConfig(browseResolver = { JsPromise<Promise<TransformableRequestConfig>>().promise })
      val request = backgroundScope.async { runCatching { manager.resolvedBrowseConfig() } }

      advanceTimeBy(FALLBACK_TIMEOUT - 1.milliseconds)
      runCurrent()
      assertFalse(request.isCompleted)
      advanceTimeBy(1.milliseconds)
      runCurrent()
      assertTrue(request.isCompleted)

      val error = navigationErrorFor(request.await().exceptionOrNull() as CallbackException)
      assertEquals(NavigationErrorType.CALLBACK_ERROR, error.code)
      assertEquals("JS callback outran 10s", error.message)
    }

  /** @canon spec-a-layer-resolver-that-never-answers-fails-its-request-after-10-s */
  @Test
  fun `resolveMediaUrl falls back to the media layer when requestResolver never answers`() =
    runTest(timeout = 5.seconds) {
      val manager = BrowserManager(pageContext = StandardTestDispatcher(testScheduler))
      manager.config =
        BrowserConfig(
          request = staticConfig("/ignored").copy(baseUrl = "https://api.example.com"),
          requestResolver = { JsPromise<Promise<TransformableRequestConfig>>().promise },
          media = mediaConfig(headers = mapOf("X-Media" to "1")),
        )
      val resolved =
        backgroundScope.async { manager.resolveMediaUrl("/stream/1", track(src = "/stream/1")) }

      advanceTimeBy(FALLBACK_TIMEOUT - 1.milliseconds)
      runCurrent()
      assertFalse(resolved.isCompleted)
      advanceTimeBy(1.milliseconds)
      runCurrent()

      assertTrue(resolved.isCompleted)
      assertNull(resolved.await()?.baseUrl)
      assertEquals("/stream/1", resolved.await()?.path)
      assertEquals("1", resolved.await()?.headers?.get("X-Media"))
    }

  /** @canon spec-a-layer-resolver-that-never-answers-fails-its-request-after-10-s */
  @Test
  fun `a timed-out layer resolver is not kept, so the next request retries`() =
    runTest(timeout = 5.seconds) {
      val manager = BrowserManager(pageContext = StandardTestDispatcher(testScheduler))
      var calls = 0
      manager.config =
        BrowserConfig(
          requestResolver = {
            calls += 1
            if (calls == 1) {
              JsPromise<Promise<TransformableRequestConfig>>().promise
            } else {
              nested(staticConfig("/recovered"))
            }
          }
        )
      val first = backgroundScope.async { runCatching { manager.resolvedRequestConfig() } }

      advanceTimeBy(FALLBACK_TIMEOUT)
      runCurrent()
      assertTrue(first.await().exceptionOrNull() is CallbackException)

      assertEquals("/recovered", manager.resolvedRequestConfig()?.path)
      assertEquals(2, calls)
    }

  /** @canon spec-requests-during-a-run-share-it */
  @Test
  fun `requests that arrive while a resolver runs share its run`() =
    runTest(timeout = 5.seconds) {
      val manager = BrowserManager(pageContext = StandardTestDispatcher(testScheduler))
      val answer = JsPromise<TransformableRequestConfig>()
      var calls = 0
      manager.config =
        BrowserConfig(
          requestResolver = {
            calls += 1
            JsPromise<Promise<TransformableRequestConfig>>()
              .apply { resolve(answer.promise) }
              .promise
          }
        )
      val first = backgroundScope.async { manager.resolvedRequestConfig() }
      val second = backgroundScope.async { manager.resolvedRequestConfig() }
      runCurrent()
      answer.resolve(staticConfig("/a"))
      runCurrent()

      assertEquals("/a", first.await()?.path)
      assertEquals("/a", second.await()?.path)
      assertEquals(1, calls)
    }

  /** A viewMoreTitle callback answering from the next of [promises], counting its calls. */
  private class TitleCallback(vararg promises: JsPromise<String>) {
    private val queue = ArrayDeque(promises.toList())
    var calls = 0
    val callback: () -> Promise<String> = {
      calls += 1
      queue.removeFirst().promise
    }
  }

  @Test
  fun `a viewMoreTitle answering inside the timeout is kept for the generation`() =
    runTest(timeout = 5.seconds) {
      val js = JsPromise<String>()
      val title = TitleCallback(js)
      browserManager.config = BrowserConfig(viewMoreTitle = title.callback)
      val first = backgroundScope.async { browserManager.viewMoreTitle() }
      runCurrent()

      advanceTimeBy(FALLBACK_TIMEOUT - 1.seconds)
      js.resolve("More")
      runCurrent()

      assertTrue(first.isCompleted)
      assertEquals("More", first.await())
      assertEquals("More", browserManager.viewMoreTitle())
      assertEquals(1, title.calls)
    }

  @Test
  fun `a viewMoreTitle that times out falls back for the generation`() =
    runTest(timeout = 5.seconds) {
      val title = TitleCallback(JsPromise())
      browserManager.config = BrowserConfig(viewMoreTitle = title.callback)
      val first = backgroundScope.async { browserManager.viewMoreTitle() }

      advanceTimeBy(FALLBACK_TIMEOUT - 1.seconds)
      runCurrent()
      assertFalse(first.isCompleted)
      advanceTimeBy(2.seconds)
      runCurrent()

      assertTrue(first.isCompleted)
      assertEquals(BrowserManager.DEFAULT_VIEW_MORE_TITLE, first.await())
      assertEquals(BrowserManager.DEFAULT_VIEW_MORE_TITLE, browserManager.viewMoreTitle())
      assertEquals(1, title.calls)
    }

  @Test
  fun `a viewMoreTitle whose caller is cancelled caches nothing`() =
    runTest(timeout = 5.seconds) {
      val silent = JsPromise<String>()
      val next = JsPromise<String>().apply { resolve("More") }
      val title = TitleCallback(silent, next)
      browserManager.config = BrowserConfig(viewMoreTitle = title.callback)
      val first = backgroundScope.async { browserManager.viewMoreTitle() }
      runCurrent()

      first.cancel()
      runCurrent()

      assertTrue(first.isCompleted)
      assertEquals("More", browserManager.viewMoreTitle())
    }
}
