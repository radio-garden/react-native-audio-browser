package com.audiobrowser.browser

import com.audiobrowser.TestFixtures.resolvedTrack
import com.audiobrowser.TestFixtures.staticRoute
import com.audiobrowser.TestFixtures.track
import com.audiobrowser.TestFixtures.transformableConfig
import com.audiobrowser.navigationErrorFor
import com.audiobrowser.util.FALLBACK_TIMEOUT
import com.audiobrowser.util.JsPromise
import com.margelo.nitro.audiobrowser.BrowseResult
import com.margelo.nitro.audiobrowser.Func_std__shared_ptr_Promise_std__shared_ptr_Promise_TransformableRequestConfig____
import com.margelo.nitro.audiobrowser.Func_std__shared_ptr_Promise_std__shared_ptr_Promise_std__vector_Track______SearchParams
import com.margelo.nitro.audiobrowser.Func_std__shared_ptr_Promise_std__variant_ResolvedTrack__BrowseError__std__shared_ptr_Promise_std__variant_ResolvedTrack__BrowseError_______BrowserSourceCallbackParam
import com.margelo.nitro.audiobrowser.NativeRouteEntry
import com.margelo.nitro.audiobrowser.NavigationError
import com.margelo.nitro.audiobrowser.NavigationErrorType
import com.margelo.nitro.audiobrowser.Track
import com.margelo.nitro.audiobrowser.TransformableRequestConfig
import com.margelo.nitro.audiobrowser.Variant_ResolvedTrack_BrowseError_Promise_BrowseResult_
import com.margelo.nitro.core.Promise
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.async
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** A JS callback that throws or rejects fails the navigation with `callback-error`. */
@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
class BrowserManagerCallbackErrorTest {

  private val browserManager = BrowserManager()

  private fun TestScope.testBrowserManager(): BrowserManager =
    BrowserManager(pageContext = StandardTestDispatcher(testScheduler))

  private fun navigationErrorOf(block: suspend () -> Unit): NavigationError =
    navigationErrorFor(assertThrows(Exception::class.java) { runBlocking { block() } })

  private fun browseRoute(
    path: String,
    answer: () -> Promise<Variant_ResolvedTrack_BrowseError_Promise_BrowseResult_>,
  ) =
    staticRoute(path, resolvedTrack(path = path))
      .copy(
        browseStatic = null,
        browseCallback =
          Func_std__shared_ptr_Promise_std__variant_ResolvedTrack__BrowseError__std__shared_ptr_Promise_std__variant_ResolvedTrack__BrowseError_______BrowserSourceCallbackParam {
            answer()
          },
      )

  /** The bridge promise of a callback that throws before it returns. */
  private fun thrown(message: String) =
    JsPromise<Variant_ResolvedTrack_BrowseError_Promise_BrowseResult_>()
      .apply { reject(Exception(message)) }
      .promise

  @Test
  fun `a browse callback whose promise rejects fails with callback-error`() {
    val js = JsPromise<BrowseResult>().apply { reject(Exception("Error: token expired")) }
    browserManager.config =
      BrowserConfig(
        routes =
          arrayOf(
            browseRoute("/a") {
              JsPromise<Variant_ResolvedTrack_BrowseError_Promise_BrowseResult_>()
                .apply {
                  resolve(
                    Variant_ResolvedTrack_BrowseError_Promise_BrowseResult_.create(js.promise)
                  )
                }
                .promise
            }
          )
      )

    val error = navigationErrorOf { browserManager.resolve("/a") }

    assertEquals(NavigationErrorType.CALLBACK_ERROR, error.code)
    assertEquals("token expired", error.message)
  }

  @Test
  fun `a browse callback that throws fails with callback-error`() {
    browserManager.config =
      BrowserConfig(routes = arrayOf(browseRoute("/a") { thrown("token expired") }))

    val error = navigationErrorOf { browserManager.resolve("/a") }

    assertEquals(NavigationErrorType.CALLBACK_ERROR, error.code)
    assertEquals("token expired", error.message)
  }

  @Test
  fun `a search callback that rejects fails with callback-error`() {
    val js = JsPromise<Array<Track>>().apply { reject(Exception("TypeError: search is down")) }
    browserManager.config =
      BrowserConfig(
        routes =
          arrayOf(
            NativeRouteEntry(
              path = BrowserManager.SEARCH_ROUTE_PATH,
              browseCallback = null,
              browseConfig = null,
              browseStatic = null,
              searchCallback =
                Func_std__shared_ptr_Promise_std__shared_ptr_Promise_std__vector_Track______SearchParams {
                  JsPromise<Promise<Array<Track>>>().apply { resolve(js.promise) }.promise
                },
              searchConfig = null,
              media = null,
              artwork = null,
            )
          )
      )

    val error = navigationErrorOf { browserManager.search("jazz") }

    assertEquals(NavigationErrorType.CALLBACK_ERROR, error.code)
    assertEquals("search is down", error.message)
  }

  /** @canon spec-a-throwing-layer-resolver-fails-the-browse-with-callback-error */
  @Test
  fun `a request resolver that rejects fails with callback-error`() {
    val js =
      JsPromise<TransformableRequestConfig>().apply { reject(Exception("Error: signed out")) }
    browserManager.config =
      BrowserConfig(
        requestResolver =
          Func_std__shared_ptr_Promise_std__shared_ptr_Promise_TransformableRequestConfig____ {
            JsPromise<Promise<TransformableRequestConfig>>().apply { resolve(js.promise) }.promise
          }
      )

    val error = navigationErrorOf { browserManager.resolve("/a") }

    assertEquals(NavigationErrorType.CALLBACK_ERROR, error.code)
    assertEquals("signed out", error.message)
  }

  /** @canon spec-a-throwing-layer-resolver-fails-the-browse-with-callback-error */
  @Test
  fun `a browse resolver that throws fails with callback-error`() {
    browserManager.config =
      BrowserConfig(
        browseResolver =
          Func_std__shared_ptr_Promise_std__shared_ptr_Promise_TransformableRequestConfig____ {
            JsPromise<Promise<TransformableRequestConfig>>()
              .apply { reject(Exception("signed out")) }
              .promise
          }
      )

    val error = navigationErrorOf { browserManager.resolve("/a") }

    assertEquals(NavigationErrorType.CALLBACK_ERROR, error.code)
    assertEquals("signed out", error.message)
  }

  @Test
  fun `a browse resolver that throws fails browsing even when the request resolver answers`() {
    browserManager.config =
      BrowserConfig(
        requestResolver =
          Func_std__shared_ptr_Promise_std__shared_ptr_Promise_TransformableRequestConfig____ {
            JsPromise<Promise<TransformableRequestConfig>>()
              .apply {
                resolve(
                  JsPromise<TransformableRequestConfig>()
                    .apply { resolve(transformableConfig(baseUrl = "https://api.example.com")) }
                    .promise
                )
              }
              .promise
          },
        browseResolver =
          Func_std__shared_ptr_Promise_std__shared_ptr_Promise_TransformableRequestConfig____ {
            JsPromise<Promise<TransformableRequestConfig>>()
              .apply { reject(Exception("signed out")) }
              .promise
          },
      )

    val error = navigationErrorOf { browserManager.resolve("/a") }

    assertEquals(NavigationErrorType.CALLBACK_ERROR, error.code)
    assertEquals("signed out", error.message)
  }

  @Test
  fun `the request resolver's error wins when both resolvers throw`() {
    browserManager.config =
      BrowserConfig(
        requestResolver =
          Func_std__shared_ptr_Promise_std__shared_ptr_Promise_TransformableRequestConfig____ {
            JsPromise<Promise<TransformableRequestConfig>>()
              .apply { reject(Exception("request failed")) }
              .promise
          },
        browseResolver =
          Func_std__shared_ptr_Promise_std__shared_ptr_Promise_TransformableRequestConfig____ {
            JsPromise<Promise<TransformableRequestConfig>>()
              .apply { reject(Exception("browse failed")) }
              .promise
          },
      )

    val error = navigationErrorOf { browserManager.resolve("/a") }

    assertEquals("request failed", error.message)
  }

  private fun browseAnswer(result: Variant_ResolvedTrack_BrowseError_Promise_BrowseResult_) =
    JsPromise<Variant_ResolvedTrack_BrowseError_Promise_BrowseResult_>()
      .apply { resolve(result) }
      .promise

  private fun pendingBrowseAnswer() =
    browseAnswer(
      Variant_ResolvedTrack_BrowseError_Promise_BrowseResult_.create(
        JsPromise<BrowseResult>().promise
      )
    )

  private fun searchRoute(answer: () -> Promise<Promise<Array<Track>>>) =
    NativeRouteEntry(
      path = BrowserManager.SEARCH_ROUTE_PATH,
      browseCallback = null,
      browseConfig = null,
      browseStatic = null,
      searchCallback =
        Func_std__shared_ptr_Promise_std__shared_ptr_Promise_std__vector_Track______SearchParams {
          answer()
        },
      searchConfig = null,
      media = null,
      artwork = null,
    )

  private suspend fun TestScope.assertTimesOutWithCallbackError(block: suspend () -> Unit) {
    val request = backgroundScope.async { runCatching { block() } }

    advanceTimeBy(FALLBACK_TIMEOUT - 1.milliseconds)
    runCurrent()
    assertFalse(request.isCompleted)
    advanceTimeBy(1.milliseconds)
    runCurrent()
    assertTrue(request.isCompleted)

    val raw = request.await().exceptionOrNull()
    val thrown = raw as? CallbackException
    assertNotNull("Expected CallbackException, got $raw", thrown)
    val error = navigationErrorFor(thrown!!)
    assertEquals(NavigationErrorType.CALLBACK_ERROR, error.code)
    assertEquals("JS callback outran 10s", error.message)
  }

  /** @canon spec-a-browse-or-search-callback-that-never-answers-fails-after-10-s */
  @Test
  fun `a browse callback whose JS promise never settles fails with callback-error at FALLBACK_TIMEOUT`() =
    runTest(timeout = 5.seconds) {
      val manager = testBrowserManager()
      manager.config = BrowserConfig(routes = arrayOf(browseRoute("/a") { pendingBrowseAnswer() }))

      assertTimesOutWithCallbackError { manager.resolve("/a") }
    }

  /** @canon spec-a-browse-or-search-callback-that-never-answers-fails-after-10-s */
  @Test
  fun `a browse callback whose bridge promise never settles fails with callback-error at FALLBACK_TIMEOUT`() =
    runTest(timeout = 5.seconds) {
      val manager = testBrowserManager()
      manager.config =
        BrowserConfig(
          routes =
            arrayOf(
              browseRoute("/a") {
                JsPromise<Variant_ResolvedTrack_BrowseError_Promise_BrowseResult_>().promise
              }
            )
        )

      assertTimesOutWithCallbackError { manager.resolve("/a") }
    }

  /** @canon spec-a-browse-or-search-callback-that-never-answers-fails-after-10-s */
  @Test
  fun `a tabs browse callback that never settles fails with callback-error at FALLBACK_TIMEOUT`() =
    runTest(timeout = 5.seconds) {
      val manager = testBrowserManager()
      manager.config =
        BrowserConfig(
          routes = arrayOf(browseRoute(BrowserManager.TABS_ROUTE_PATH) { pendingBrowseAnswer() })
        )

      assertTimesOutWithCallbackError { manager.queryTabs() }
    }

  /** @canon spec-a-browse-or-search-callback-that-never-answers-fails-after-10-s */
  @Test
  fun `a search callback whose JS promise never settles fails with callback-error at FALLBACK_TIMEOUT`() =
    runTest(timeout = 5.seconds) {
      val manager = testBrowserManager()
      val silent = JsPromise<Array<Track>>()
      manager.config =
        BrowserConfig(
          routes =
            arrayOf(
              searchRoute {
                JsPromise<Promise<Array<Track>>>().apply { resolve(silent.promise) }.promise
              }
            )
        )

      assertTimesOutWithCallbackError { manager.search("jazz") }
    }

  /** @canon spec-a-browse-or-search-callback-that-never-answers-fails-after-10-s */
  @Test
  fun `a search callback whose bridge promise never settles fails with callback-error at FALLBACK_TIMEOUT`() =
    runTest(timeout = 5.seconds) {
      val manager = testBrowserManager()
      manager.config =
        BrowserConfig(routes = arrayOf(searchRoute { JsPromise<Promise<Array<Track>>>().promise }))

      assertTimesOutWithCallbackError { manager.search("jazz") }
    }

  @Test
  fun `a browse callback answering inside FALLBACK_TIMEOUT succeeds`() =
    runTest(timeout = 5.seconds) {
      val manager = testBrowserManager()
      var calls = 0
      val inner = JsPromise<BrowseResult>()
      manager.config =
        BrowserConfig(
          routes =
            arrayOf(
              browseRoute("/a") {
                calls += 1
                browseAnswer(
                  Variant_ResolvedTrack_BrowseError_Promise_BrowseResult_.create(inner.promise)
                )
              }
            )
        )
      val request = backgroundScope.async { manager.resolve("/a") }

      advanceTimeBy(FALLBACK_TIMEOUT - 1.milliseconds)
      runCurrent()
      assertFalse(request.isCompleted)

      inner.resolve(BrowseResult.create(resolvedTrack(path = "/a", title = "Recovered")))
      runCurrent()

      assertEquals("Recovered", request.await().title)
      assertEquals(1, calls)
    }

  @Test
  fun `a search callback answering inside FALLBACK_TIMEOUT succeeds`() =
    runTest(timeout = 5.seconds) {
      val manager = testBrowserManager()
      var calls = 0
      val inner = JsPromise<Array<Track>>()
      manager.config =
        BrowserConfig(
          routes =
            arrayOf(
              searchRoute {
                calls += 1
                JsPromise<Promise<Array<Track>>>().apply { resolve(inner.promise) }.promise
              }
            )
        )
      val request = backgroundScope.async { manager.search("jazz") }

      advanceTimeBy(FALLBACK_TIMEOUT - 1.milliseconds)
      runCurrent()
      assertFalse(request.isCompleted)

      inner.resolve(arrayOf(track(title = "Jazz FM", src = "https://s/1.mp3")))
      runCurrent()

      assertEquals(listOf("Jazz FM"), request.await().flattenedChildren?.map { it.title })
      assertEquals(1, calls)
    }

  @Test
  fun `a browse callback answering after FALLBACK_TIMEOUT is dropped and caches nothing`() =
    runTest(timeout = 5.seconds) {
      val manager = testBrowserManager()
      var calls = 0
      val stale = JsPromise<BrowseResult>()
      manager.config =
        BrowserConfig(
          routes =
            arrayOf(
              browseRoute("/a") {
                calls += 1
                if (calls == 1) {
                  browseAnswer(
                    Variant_ResolvedTrack_BrowseError_Promise_BrowseResult_.create(stale.promise)
                  )
                } else {
                  browseAnswer(
                    Variant_ResolvedTrack_BrowseError_Promise_BrowseResult_.create(
                      resolvedTrack(path = "/a", title = "Fresh")
                    )
                  )
                }
              }
            )
        )
      val first = backgroundScope.async { runCatching { manager.resolve("/a") } }

      advanceTimeBy(FALLBACK_TIMEOUT)
      runCurrent()
      assertTrue(first.await().exceptionOrNull() is CallbackException)

      stale.resolve(
        BrowseResult.create(
          resolvedTrack(
            path = "/a",
            title = "Stale",
            children = arrayOf(track(title = "Stale Track", src = "https://s/stale.mp3")),
          )
        )
      )
      runCurrent()
      assertNull(manager.getCachedTrack("https://s/stale.mp3"))

      val fresh = manager.resolve("/a")
      assertEquals("Fresh", fresh.title)
      assertEquals(2, calls)
    }

  @Test
  fun `a search callback answering after FALLBACK_TIMEOUT is dropped and caches nothing`() =
    runTest(timeout = 5.seconds) {
      val manager = testBrowserManager()
      var calls = 0
      val stale = JsPromise<Array<Track>>()
      val fresh =
        JsPromise<Array<Track>>().apply {
          resolve(arrayOf(track(title = "Fresh", src = "https://s/fresh.mp3")))
        }
      manager.config =
        BrowserConfig(
          routes =
            arrayOf(
              searchRoute {
                calls += 1
                val inner = if (calls == 1) stale.promise else fresh.promise
                JsPromise<Promise<Array<Track>>>().apply { resolve(inner) }.promise
              }
            )
        )
      val first = backgroundScope.async { runCatching { manager.search("jazz") } }

      advanceTimeBy(FALLBACK_TIMEOUT)
      runCurrent()
      assertTrue(first.await().exceptionOrNull() is CallbackException)

      stale.resolve(arrayOf(track(title = "Stale", src = "https://s/stale.mp3")))
      runCurrent()
      assertNull(manager.getCachedSearchResults("jazz"))

      val recovered = manager.search("jazz")
      assertEquals(listOf("Fresh"), recovered.flattenedChildren?.map { it.title })
      assertEquals(2, calls)
    }

  @Test
  fun `cancelling a waiting browse or search callback propagates CancellationException`() =
    runTest(timeout = 5.seconds) {
      val manager = testBrowserManager()
      var browseStarted = false
      var searchStarted = false
      manager.config =
        BrowserConfig(
          routes =
            arrayOf(
              browseRoute("/a") {
                browseStarted = true
                pendingBrowseAnswer()
              },
              searchRoute {
                searchStarted = true
                JsPromise<Promise<Array<Track>>>()
                  .apply { resolve(JsPromise<Array<Track>>().promise) }
                  .promise
              },
            )
        )

      var browseError: Throwable? = null
      var searchError: Throwable? = null
      val browseJob =
        backgroundScope.launch {
          try {
            manager.resolve("/a")
          } catch (e: Throwable) {
            browseError = e
          }
        }
      val searchJob =
        backgroundScope.launch {
          try {
            manager.search("jazz")
          } catch (e: Throwable) {
            searchError = e
          }
        }
      runCurrent()
      assertTrue(browseStarted)
      assertTrue(searchStarted)
      browseJob.cancel()
      searchJob.cancel()
      browseJob.join()
      searchJob.join()

      assertTrue(browseError is CancellationException)
      assertTrue(searchError is CancellationException)
    }
}
