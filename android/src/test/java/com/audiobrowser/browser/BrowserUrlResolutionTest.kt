package com.audiobrowser.browser

import com.audiobrowser.TestFixtures.artworkConfig
import com.audiobrowser.TestFixtures.mediaConfig
import com.audiobrowser.TestFixtures.nested
import com.audiobrowser.TestFixtures.track
import com.audiobrowser.TestFixtures.transformableConfig
import com.audiobrowser.util.FALLBACK_TIMEOUT
import com.audiobrowser.util.JsPromise
import com.margelo.nitro.audiobrowser.ImageContext
import com.margelo.nitro.audiobrowser.ImageQueryParams
import com.margelo.nitro.audiobrowser.RequestConfig
import com.margelo.nitro.audiobrowser.Track
import com.margelo.nitro.audiobrowser.TransformableRequestConfig
import com.margelo.nitro.core.Promise
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.async
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class BrowserUrlResolutionTest {

  private lateinit var bm: BrowserManager

  @Before
  fun setup() {
    bm = BrowserManager()
  }

  @Test
  fun `resolveMediaUrl returns null when neither media nor request layer is configured`() =
    runTest {
      bm.config = BrowserConfig()
      assertNull(
        bm.resolveMediaUrl(
          "https://cdn.example.com/a.mp3",
          track(src = "https://cdn.example.com/a.mp3"),
        )
      )
    }

  @Test
  fun `resolveMediaUrl applies the request layer to a relative src`() = runTest {
    bm.config = BrowserConfig(request = transformableConfig(baseUrl = "https://api.example.com"))
    val resolved = bm.resolveMediaUrl("/stream/123", track(src = "/stream/123"))
    assertEquals("https://api.example.com", resolved?.baseUrl)
    assertEquals("/stream/123", resolved?.path)
  }

  @Test
  fun `resolveMediaUrl merges static media config over the request layer`() = runTest {
    bm.config =
      BrowserConfig(
        request = transformableConfig(baseUrl = "https://api.example.com"),
        media =
          mediaConfig(baseUrl = "https://media.example.com", headers = mapOf("x-token" to "abc")),
      )
    val resolved = bm.resolveMediaUrl("/stream/123", track(src = "/stream/123"))
    assertEquals("https://media.example.com", resolved?.baseUrl)
    assertEquals("abc", resolved?.headers?.get("x-token"))
    assertEquals("/stream/123", resolved?.path)
  }

  @Test
  fun `resolveMediaUrl runs media resolveSync for the track it is given`() = runTest {
    val resolvedFor = mutableListOf<Track>()
    bm.config =
      BrowserConfig(
        media =
          mediaConfig(
            resolveSync = { track ->
              resolvedFor.add(track)
              throw IllegalStateException("recorded")
            }
          )
      )
    val queued = track(id = "queued", src = "https://cdn.example.com/queued.mp3")

    bm.resolveMediaUrl("https://cdn.example.com/queued.mp3", queued)

    assertEquals(listOf(queued), resolvedFor)
  }

  /** @canon spec-media-is-built-from-the-request-layer-then-the-media-layer-then-resolve */
  @Test
  fun `resolveMediaUrl runs media resolve after the media transform, and its config wins`() =
    runTest {
      val order = mutableListOf<String>()
      fun answer(config: RequestConfig) =
        JsPromise<RequestConfig>().apply { resolve(config) }.promise
      bm.config =
        BrowserConfig(
          media =
            mediaConfig(
              resolveSync = { _ ->
                order.add("resolve")
                answer(RequestConfig(null, "/signed/1", null, null, null, null, null, null))
              },
              transformSync = { request, _ ->
                order.add("transform")
                answer(request.copy(baseUrl = "https://media.example.com", path = "/transformed/1"))
              },
            )
        )

      val resolved = bm.resolveMediaUrl("/stream/1", track(src = "/stream/1"))

      assertEquals(listOf("transform", "resolve"), order)
      assertEquals("https://media.example.com", resolved?.baseUrl)
      assertEquals("/signed/1", resolved?.path)
    }

  /** @canon spec-media-is-built-from-the-request-layer-then-the-media-layer-then-resolve */
  @Test
  fun `resolveMediaUrl applies the request layer, then the media transform, then resolve`() =
    runTest {
      var seenByTransform: RequestConfig? = null
      fun answer(config: RequestConfig) =
        JsPromise<RequestConfig>().apply { resolve(config) }.promise
      bm.config =
        BrowserConfig(
          request =
            transformableConfig(
              baseUrl = "https://api.example.com",
              headers = mapOf("x-request" to "1", "x-shared" to "request"),
              query = mapOf("q-request" to "1", "q-shared" to "request"),
            ),
          media =
            mediaConfig(
              transformSync = { request, _ ->
                seenByTransform = request
                answer(
                  request.copy(
                    headers =
                      request.headers.orEmpty() + mapOf("x-media" to "1", "x-shared" to "media")
                  )
                )
              },
              resolveSync = { _ ->
                answer(
                  RequestConfig(
                    null,
                    "/signed/1",
                    null,
                    mapOf("x-resolve" to "1", "x-shared" to "resolve"),
                    mapOf("q-resolve" to "1", "q-shared" to "resolve"),
                    null,
                    null,
                    null,
                  )
                )
              },
            ),
        )

      val resolved = bm.resolveMediaUrl("/stream/1", track(src = "/stream/1"))

      assertEquals("https://api.example.com", seenByTransform?.baseUrl)
      assertEquals("/stream/1", seenByTransform?.path)
      assertEquals("https://api.example.com", resolved?.baseUrl)
      assertEquals("/signed/1", resolved?.path)
      assertEquals(
        mapOf("x-request" to "1", "x-media" to "1", "x-resolve" to "1", "x-shared" to "resolve"),
        resolved?.headers,
      )
      assertEquals(
        mapOf("q-request" to "1", "q-resolve" to "1", "q-shared" to "resolve"),
        resolved?.query,
      )
    }

  /** @canon spec-a-transform-or-resolve-that-never-answers-falls-back-after-10-s */
  @Test
  fun `resolveMediaUrl falls back to the layered config when media resolveSync never answers`() =
    runTest(timeout = 5.seconds) {
      val bm = BrowserManager(pageContext = StandardTestDispatcher(testScheduler))
      val silent = JsPromise<RequestConfig>()
      bm.config =
        BrowserConfig(
          media =
            mediaConfig(baseUrl = "https://media.example.com", resolveSync = { silent.promise })
        )
      val resolved =
        backgroundScope.async { bm.resolveMediaUrl("/stream/1", track(src = "/stream/1")) }

      advanceTimeBy(FALLBACK_TIMEOUT - 1.seconds)
      runCurrent()
      assertFalse(resolved.isCompleted)
      advanceTimeBy(2.seconds)
      runCurrent()

      assertTrue(resolved.isCompleted)
      assertEquals("https://media.example.com", resolved.await()?.baseUrl)
      assertEquals("/stream/1", resolved.await()?.path)
    }

  /** @canon spec-a-throwing-request-layer-leaves-the-media-layer-and-resolve */
  @Test
  fun `resolveMediaUrl falls back to the layered config when the requestResolver throws`() =
    runTest {
      bm.config =
        BrowserConfig(
          requestResolver = { throw IllegalStateException("resolver failed") },
          media = mediaConfig(baseUrl = "https://media.example.com"),
        )
      val resolved = bm.resolveMediaUrl("/stream/1", track(src = "/stream/1"))
      assertEquals("https://media.example.com", resolved?.baseUrl)
      assertEquals("/stream/1", resolved?.path)
    }

  /** @canon spec-a-failed-resolve-is-not-kept */
  @Test
  fun `resolveMediaUrl uses the requestResolver again once it recovers`() = runTest {
    var calls = 0
    bm.config =
      BrowserConfig(
        requestResolver = {
          if (calls++ == 0) throw IllegalStateException("resolver failed")
          nested(transformableConfig(baseUrl = "https://api.example.com"))
        }
      )
    assertNull(bm.resolveMediaUrl("/stream/1", track(src = "/stream/1"))?.baseUrl)
    val resolved = bm.resolveMediaUrl("/stream/1", track(src = "/stream/1"))
    assertEquals("https://api.example.com", resolved?.baseUrl)
  }

  /** @canon spec-a-throwing-browse-resolver-leaves-the-request-layer-to-media-and-search */
  @Test
  fun `a throwing browseResolver leaves the request layer to a relative media src`() = runTest {
    bm.config =
      BrowserConfig(
        requestResolver = { nested(transformableConfig(baseUrl = "https://api.example.com")) },
        browseResolver = { throw IllegalStateException("browse resolver failed") },
      )
    val resolved = bm.resolveMediaUrl("/stream/1", track(src = "/stream/1"))
    assertEquals("https://api.example.com", resolved?.baseUrl)
    assertEquals("/stream/1", resolved?.path)
  }

  /** @canon spec-a-throwing-browse-resolver-leaves-the-request-layer-to-media-and-search */
  @Test
  fun `a throwing browseResolver leaves the request layer to artwork`() = runTest {
    bm.config =
      BrowserConfig(
        requestResolver = { nested(transformableConfig(baseUrl = "https://api.example.com")) },
        browseResolver = { throw IllegalStateException("browse resolver failed") },
        artwork = artworkConfig(query = mapOf("sig" to "xyz")),
      )
    val source = bm.resolveArtworkUrl(track(artwork = "/art/1.png"))
    assertEquals("https://api.example.com/art/1.png?sig=xyz", source?.uri)
  }

  @Test
  fun `a throwing browseResolver leaves the request layer's headers to unattributed artwork`() =
    runTest {
      bm.config =
        BrowserConfig(
          requestResolver = { nested(transformableConfig(headers = mapOf("x-auth" to "key"))) },
          browseResolver = { throw IllegalStateException("browse resolver failed") },
        )
      val source = bm.unattributedArtworkSource("https://img.example.com/a.png")
      assertEquals("key", source?.headers?.get("x-auth"))
    }

  /** @canon spec-a-browse-resolver-that-never-answers-does-not-hold-media-and-search */
  @Test
  fun `a browseResolver that never answers does not hold a relative media src`() = runTest {
    val bm = BrowserManager(pageContext = StandardTestDispatcher(testScheduler))
    bm.config =
      BrowserConfig(
        requestResolver = { nested(transformableConfig(baseUrl = "https://api.example.com")) },
        browseResolver = { JsPromise<Promise<TransformableRequestConfig>>().promise },
      )
    val resolved =
      backgroundScope.async { bm.resolveMediaUrl("/stream/1", track(src = "/stream/1")) }
    runCurrent()
    assertTrue(resolved.isCompleted)
    val config = resolved.await()
    assertEquals("https://api.example.com", config?.baseUrl)
    assertEquals("/stream/1", config?.path)
  }

  /** @canon spec-a-browse-resolver-that-never-answers-does-not-hold-media-and-search */
  @Test
  fun `a browseResolver that never answers does not hold now-playing artwork`() = runTest {
    val bm = BrowserManager(pageContext = StandardTestDispatcher(testScheduler))
    val nowPlayingArtwork = artworkConfig(query = mapOf("sig" to "xyz"))
    bm.config =
      BrowserConfig(
        requestResolver = { nested(transformableConfig(baseUrl = "https://api.example.com")) },
        browseResolver = { JsPromise<Promise<TransformableRequestConfig>>().promise },
      )
    val source =
      backgroundScope.async {
        bm.resolveArtworkUrl(track(artwork = "/art/1.png"), perRouteConfig = nowPlayingArtwork)
      }
    runCurrent()
    assertTrue(source.isCompleted)
    assertEquals("https://api.example.com/art/1.png?sig=xyz", source.await()?.uri)
  }

  /** @canon spec-a-throwing-request-layer-leaves-the-artwork-layer */
  @Test
  fun `a throwing requestResolver leaves the artwork config's headers to unattributed artwork`() =
    runTest {
      bm.config =
        BrowserConfig(
          requestResolver = { throw IllegalStateException("resolver failed") },
          artwork = artworkConfig(headers = mapOf("x-token" to "abc")),
        )
      val source = bm.unattributedArtworkSource("https://img.example.com/a.png")
      assertEquals("abc", source?.headers?.get("x-token"))
    }

  /** @canon spec-a-throwing-request-layer-leaves-the-artwork-layer */
  @Test
  fun `resolveArtworkUrl keeps the artwork config when the requestResolver throws`() = runTest {
    bm.config =
      BrowserConfig(
        requestResolver = { throw IllegalStateException("resolver failed") },
        artwork =
          artworkConfig(baseUrl = "https://img.example.com", headers = mapOf("x-token" to "abc")),
      )
    val source = bm.resolveArtworkUrl(track(artwork = "/a.png"))
    assertEquals("https://img.example.com/a.png", source?.uri)
    assertEquals("abc", source?.headers?.get("x-token"))
  }

  /** @canon spec-a-transform-or-resolve-that-never-answers-falls-back-after-10-s */
  @Test
  fun `resolveArtworkUrl gives no artwork when artwork resolveSync never answers`() =
    runTest(timeout = 5.seconds) {
      val bm = BrowserManager(pageContext = StandardTestDispatcher(testScheduler))
      val silent = JsPromise<RequestConfig>()
      bm.config = BrowserConfig(artwork = artworkConfig(resolveSync = { silent.promise }))
      val source =
        backgroundScope.async {
          bm.resolveArtworkUrl(track(artwork = "https://img.example.com/a.png"))
        }

      advanceTimeBy(FALLBACK_TIMEOUT - 1.seconds)
      runCurrent()
      assertFalse(source.isCompleted)
      advanceTimeBy(2.seconds)
      runCurrent()

      assertTrue(source.isCompleted)
      assertNull(source.await())
    }

  /** @canon spec-a-transform-or-resolve-that-never-answers-falls-back-after-10-s */
  @Test
  fun `resolveArtworkUrl gives no artwork when the artwork transformSync never answers`() =
    runTest(timeout = 5.seconds) {
      val bm = BrowserManager(pageContext = StandardTestDispatcher(testScheduler))
      val silent = JsPromise<RequestConfig>()
      bm.config = BrowserConfig(artwork = artworkConfig(transformSync = { silent.promise }))
      val source =
        backgroundScope.async {
          bm.resolveArtworkUrl(track(artwork = "https://img.example.com/a.png"))
        }

      advanceTimeBy(FALLBACK_TIMEOUT - 1.seconds)
      runCurrent()
      assertFalse(source.isCompleted)
      advanceTimeBy(2.seconds)
      runCurrent()

      assertTrue(source.isCompleted)
      assertNull(source.await())
    }

  @Test
  fun `a cancelled artwork resolve stays cancelled`() =
    runTest(timeout = 5.seconds) {
      val silent = JsPromise<RequestConfig>()
      bm.config = BrowserConfig(artwork = artworkConfig(resolveSync = { silent.promise }))
      var wentOn = false
      val caller =
        backgroundScope.launch {
          bm.resolveArtworkUrl(track(artwork = "https://img.example.com/a.png"))
          wentOn = true
        }
      runCurrent()

      caller.cancel()
      runCurrent()

      assertTrue(caller.isCancelled)
      assertFalse(wentOn)
    }

  @Test
  fun `resolveArtworkUrl returns original artwork untouched when no artwork config`() = runTest {
    bm.config = BrowserConfig()
    val source = bm.resolveArtworkUrl(track(artwork = "https://img.example.com/a.png"))
    assertEquals("https://img.example.com/a.png", source?.uri)
  }

  @Test
  fun `resolveArtworkUrl returns null when no config and no artwork`() = runTest {
    bm.config = BrowserConfig()
    assertNull(bm.resolveArtworkUrl(track(artwork = null)))
  }

  @Test
  fun `resolveArtworkUrl layers request and artwork config over the track artwork`() = runTest {
    bm.config =
      BrowserConfig(
        request = transformableConfig(baseUrl = "https://api.example.com"),
        artwork = artworkConfig(query = mapOf("sig" to "xyz")),
      )
    val source = bm.resolveArtworkUrl(track(artwork = "/art/1.png"))
    assertEquals("https://api.example.com/art/1.png?sig=xyz", source?.uri)
  }

  @Test
  fun `resolveArtworkUrl substitutes the id token`() = runTest {
    bm.config =
      BrowserConfig(
        request = transformableConfig(baseUrl = "https://api.example.com"),
        artwork = artworkConfig(path = "/artwork/{id}"),
      )
    val source = bm.resolveArtworkUrl(track(artwork = null, id = "abc"))
    assertEquals("https://api.example.com/artwork/abc", source?.uri)
  }

  @Test
  fun `resolveArtworkUrl leaves the id token literal for a track without an id`() = runTest {
    bm.config =
      BrowserConfig(
        request = transformableConfig(baseUrl = "https://api.example.com"),
        artwork = artworkConfig(path = "/artwork/{id}"),
      )
    val source = bm.resolveArtworkUrl(track(artwork = null, id = null))
    assertEquals("https://api.example.com/artwork/{id}", source?.uri)
  }

  @Test
  fun `resolveArtworkUrl treats a blank id like a missing one`() = runTest {
    bm.config =
      BrowserConfig(
        request = transformableConfig(baseUrl = "https://api.example.com"),
        artwork = artworkConfig(path = "/artwork/{id}"),
      )
    val source = bm.resolveArtworkUrl(track(artwork = null, id = ""))
    assertEquals("https://api.example.com/artwork/{id}", source?.uri)
  }

  @Test
  fun `resolveArtworkUrl leaves the id token literal in header values without an id`() = runTest {
    bm.config =
      BrowserConfig(
        request = transformableConfig(baseUrl = "https://api.example.com"),
        artwork = artworkConfig(path = "/artwork", headers = mapOf("x-track" to "{id}")),
      )
    val source = bm.resolveArtworkUrl(track(artwork = null, id = null))
    assertEquals("{id}", source?.headers?.get("x-track"))

    val substituted = bm.resolveArtworkUrl(track(artwork = null, id = "abc"))
    assertEquals("abc", substituted?.headers?.get("x-track"))
  }

  @Test
  fun `resolveArtworkUrl applies image query params from the image context`() = runTest {
    bm.config =
      BrowserConfig(
        request = transformableConfig(baseUrl = "https://api.example.com"),
        artwork = artworkConfig(imageQueryParams = ImageQueryParams(width = "w", height = "h")),
      )
    val source =
      bm.resolveArtworkUrl(
        track(artwork = "/art/1.png"),
        perRouteConfig = null,
        imageContext = ImageContext(256.0, 256.0),
      )
    assertTrue(source!!.uri.contains("w=256"))
    assertTrue(source.uri.contains("h=256"))
  }

  @Test
  fun `resolveArtworkUrl adds image query params to an artwork url that has a query`() = runTest {
    bm.config =
      BrowserConfig(
        artwork = artworkConfig(imageQueryParams = ImageQueryParams(width = "w", height = "h"))
      )
    val source =
      bm.resolveArtworkUrl(
        track(artwork = "https://img.example.com/a.jpg?v=2"),
        perRouteConfig = null,
        imageContext = ImageContext(256.0, 256.0),
      )
    assertEquals("https://img.example.com/a.jpg?v=2&w=256&h=256", source?.uri)
  }

  @Test
  fun `displayArtworkSource re-resolves a registered uri with the display size`() = runTest {
    bm.config =
      BrowserConfig(
        request = transformableConfig(baseUrl = "https://api.example.com"),
        artwork = artworkConfig(imageQueryParams = ImageQueryParams(width = "w", height = "h")),
      )
    val t = track(artwork = "/art/1.png")
    val browseTime = bm.resolveArtworkUrl(t)
    bm.artworkResolutions.register(browseTime!!.uri, t, null)

    val displayTime = bm.displayArtworkSource(browseTime.uri, ImageContext(512.0, 512.0))
    assertTrue(displayTime!!.uri.contains("w=512"))
    assertTrue(displayTime.uri.contains("h=512"))
  }

  @Test
  fun `displayArtworkSource returns null for an unknown uri`() = runTest {
    bm.config = BrowserConfig()
    assertNull(bm.displayArtworkSource("https://img/unknown.png", ImageContext(512.0, 512.0)))
  }

  @Test
  fun `displayArtworkSource entries without a per-route config use the current global config`() =
    runTest {
      bm.config =
        BrowserConfig(
          request = transformableConfig(baseUrl = "https://api.example.com"),
          artwork = artworkConfig(query = mapOf("sig" to "old")),
        )
      val t = track(artwork = "/art/1.png")
      val browseTime = bm.resolveArtworkUrl(t)!!

      bm.config =
        BrowserConfig(
          request = transformableConfig(baseUrl = "https://api.example.com"),
          artwork = artworkConfig(query = mapOf("sig" to "new")),
        )
      // Setting the config clears the registry, so register after the swap, as a browse would.
      bm.artworkResolutions.register(browseTime.uri, t, null)

      val displayTime = bm.displayArtworkSource(browseTime.uri, null)
      assertTrue(displayTime!!.uri, displayTime.uri.contains("sig=new"))
    }

  @Test
  fun `unattributedArtworkSource keeps the uri and adds static headers`() = runTest {
    bm.config =
      BrowserConfig(
        request = transformableConfig(headers = mapOf("x-auth" to "key")),
        artwork = artworkConfig(headers = mapOf("x-art" to "1")),
      )
    val source = bm.unattributedArtworkSource("https://img.example.com/a.png?sig=1")
    assertEquals("https://img.example.com/a.png?sig=1", source?.uri)
    assertEquals("key", source?.headers?.get("x-auth"))
    assertEquals("1", source?.headers?.get("x-art"))
  }

  @Test
  fun `a user-agent or content-type header in any case wins over the field`() = runTest {
    bm.config =
      BrowserConfig(
        request =
          transformableConfig(headers = mapOf("user-agent" to "mine", "CONTENT-TYPE" to "mine"))
            .copy(userAgent = "UA", contentType = "image/png")
      )
    val source = bm.unattributedArtworkSource("https://img.example.com/a.png")
    assertEquals(mapOf("user-agent" to "mine", "CONTENT-TYPE" to "mine"), source?.headers)
  }

  @Test
  fun `unattributedArtworkSource returns null when there are no static headers`() = runTest {
    bm.config = BrowserConfig()
    assertNull(bm.unattributedArtworkSource("https://img/x.png"))
  }

  @Test
  fun `resolveArtworkUrl passes track artwork path to request transform and keeps its rewrite`() =
    runTest {
      var seenPath: String? = null
      bm.config =
        BrowserConfig(
          request =
            transformableConfig()
              .copy(
                transform = { config, _ ->
                  seenPath = config.path
                  nested(config.copy(path = "/rewritten.png"))
                }
              ),
          artwork = artworkConfig(baseUrl = "https://img.example.com"),
        )
      val source = bm.resolveArtworkUrl(track(artwork = "/orig.png"))
      assertEquals("/orig.png", seenPath)
      assertEquals("https://img.example.com/rewritten.png", source?.uri)
    }

  @Test
  fun `resolveArtworkUrl passes track artwork path to request transformSync`() = runTest {
    var seenPath: String? = null
    bm.config =
      BrowserConfig(
        request =
          transformableConfig()
            .copy(
              transformSync = { config, _ ->
                seenPath = config.path
                JsPromise<RequestConfig>()
                  .apply { resolve(config.copy(path = "/sync.png")) }
                  .promise
              }
            ),
        artwork = artworkConfig(baseUrl = "https://img.example.com"),
      )
    val source = bm.resolveArtworkUrl(track(artwork = "/orig.png"))
    assertEquals("/orig.png", seenPath)
    assertEquals("https://img.example.com/sync.png", source?.uri)
  }

  @Test
  fun `resolveArtworkUrl ignores static request path and keeps track artwork`() = runTest {
    bm.config =
      BrowserConfig(
        request = transformableConfig(baseUrl = "https://img.example.com", path = "/ignored.png"),
        artwork = artworkConfig(),
      )
    val source = bm.resolveArtworkUrl(track(artwork = "/orig.png"))
    assertEquals("https://img.example.com/orig.png", source?.uri)
  }

  /** @canon spec-an-artwork-layers-static-path-replaces-the-artworks-path */
  @Test
  fun `resolveArtworkUrl replaces track artwork when artwork layer sets static path`() = runTest {
    bm.config =
      BrowserConfig(
        request = transformableConfig(baseUrl = "https://img.example.com"),
        artwork = artworkConfig(path = "/override.png"),
      )
    val source = bm.resolveArtworkUrl(track(artwork = "/orig.png"))
    assertEquals("https://img.example.com/override.png", source?.uri)
  }
}
