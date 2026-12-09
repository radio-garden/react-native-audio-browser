package com.audiobrowser.player

import android.os.Bundle
import android.os.Looper
import androidx.core.net.toUri
import androidx.media3.common.C
import androidx.media3.common.HeartRating
import androidx.media3.common.MediaItem
import androidx.media3.session.LibraryResult
import androidx.media3.session.MediaSession
import androidx.media3.session.SessionError
import androidx.media3.session.SessionResult
import com.audiobrowser.AudioBrowser
import com.audiobrowser.TestFixtures
import com.audiobrowser.browser.BrowserConfig
import com.audiobrowser.browser.BrowserManager
import com.audiobrowser.browser.GateOutcome
import com.audiobrowser.buildService
import com.audiobrowser.model.PlayerUpdateOptions
import com.audiobrowser.session
import com.audiobrowser.settled
import com.audiobrowser.util.TrackFactory
import com.margelo.nitro.audiobrowser.NativeRouteEntry
import com.margelo.nitro.audiobrowser.Track
import java.util.concurrent.TimeUnit
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.mockito.Mockito.RETURNS_DEFAULTS
import org.mockito.Mockito.mock
import org.mockito.stubbing.Answer
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf

/**
 * Playable browse rows carry their contextual path as `mediaId`, so tapping one on a subscribed
 * level queues that row's list even after another list cached the same track identity.
 */
@RunWith(RobolectricTestRunner::class)
class TappedListQueueTest {
  private val controller = buildService()
  private val service = controller.get()
  private val player = service.player
  private val session = mock(MediaSession::class.java)
  private val car =
    MediaSession.ControllerInfo.createTestOnlyControllerInfo(
      "car",
      0,
      0,
      MediaSession.ControllerInfo.LEGACY_CONTROLLER_VERSION,
      MediaSession.ControllerInfo.LEGACY_CONTROLLER_INTERFACE_VERSION,
      false,
      Bundle.EMPTY,
      false,
    )

  private lateinit var browserManager: BrowserManager
  private val asked = mutableListOf<String>()

  @After
  fun destroy() {
    controller.destroy()
    TrackFactory.favoriteEnabled = false
  }

  private fun station(id: String, favorited: Boolean? = null) =
    TestFixtures.track(
      title = "Station $id",
      id = id,
      src = "https://s/$id.mp3",
      favorited = favorited,
    )

  private fun configureBrowser(
    routes: Array<NativeRouteEntry>,
    findTrack: (suspend (String) -> Track?)? = null,
  ) {
    browserManager =
      BrowserManager().apply {
        config =
          BrowserConfig(
            androidControllerOfflineError = false,
            routes = routes,
            findTrack =
              findTrack?.let { find ->
                val asking: suspend (String) -> Track? = { id ->
                  asked += id
                  find(id)
                }
                asking
              },
          )
      }
    val configuration = TestFixtures.browserConfiguration()
    player.browser =
      mock(
        AudioBrowser::class.java,
        Answer {
          when {
            it.method.name == "getConfiguration" -> configuration
            it.method.name.startsWith("getBrowserManager") -> browserManager
            it.method.name == "gateDecision" -> GateOutcome(false, null)
            else -> RETURNS_DEFAULTS.answer(it)
          }
        },
      )
    player.notifyBrowserConfigurationReady()
  }

  private fun browsePage(path: String, vararg tracks: Track): NativeRouteEntry =
    TestFixtures.staticRoute(
      path,
      TestFixtures.resolvedTrack(
        path = path,
        sections = arrayOf(TestFixtures.section(tracks.toList().toTypedArray())),
      ),
    )

  private fun connectAndSubscribe(path: String): List<MediaItem> {
    val callback = player.getMediaSessionCallback()
    val items =
      callback
        .onGetChildren(service.session, car, path, 0, 100, null)
        .get(5, TimeUnit.SECONDS)
        .value!!
    callback.onSubscribe(service.session, car, path, null).get(5, TimeUnit.SECONDS)
    return items
  }

  private fun visit(path: String): List<MediaItem> {
    val callback = player.getMediaSessionCallback()
    callback.onUnsubscribe(service.session, car, path)
    return connectAndSubscribe(path)
  }

  private fun tap(mediaId: String) {
    player
      .getMediaSessionCallback()
      .onSetMediaItems(
        session,
        car,
        mutableListOf(MediaItem.Builder().setMediaId(mediaId).build()),
        C.INDEX_UNSET,
        C.TIME_UNSET,
      )
      .settled()
  }

  private fun getItem(mediaId: String): LibraryResult<MediaItem> =
    player
      .getMediaSessionCallback()
      .onGetItem(service.session, car, mediaId)
      .get(5, TimeUnit.SECONDS)

  /** @canon spec-a-tap-queues-the-list-it-was-tapped-in */
  @Test
  fun `a tap on a row queues that row's list after another list re-keyed the track`() {
    val x = station("x")
    val y = station("y")
    val z = station("z")
    configureBrowser(routes = arrayOf(browsePage("/recent", x, y, z), browsePage("/home", x, y)))

    // The car connects, fetches /recent, and keeps /recent subscribed while browsing /home.
    val recentRows = connectAndSubscribe("/recent")
    connectAndSubscribe("/home")

    // The car opens the already-subscribed /recent level without an onGetChildren and taps x.
    tap(recentRows[0].mediaId)

    assertEquals(listOf("x", "y", "z"), player.tracks.map { it.id })
    assertEquals(0, player.currentIndex)
    assertEquals("/recent", player.queueSourcePath)
  }

  /** @canon spec-a-tap-queues-the-list-it-was-tapped-in */
  @Test
  fun `a tap on an already-subscribed list queues its own list after playing the same track from another list`() {
    val x = station("x")
    val w = station("w")
    val y = station("y")
    val z = station("z")
    configureBrowser(routes = arrayOf(browsePage("/home", x, w), browsePage("/recent", x, y, z)))

    connectAndSubscribe("/home")
    val recentRows = connectAndSubscribe("/recent")
    val homeRows = visit("/home")

    tap(homeRows[0].mediaId)
    assertEquals(listOf("x", "w"), player.tracks.map { it.id })

    // Re-opening /recent without onGetChildren and tapping another row, then x, switches to
    // /recent.
    tap(recentRows[1].mediaId)
    tap(recentRows[0].mediaId)

    assertEquals(listOf("x", "y", "z"), player.tracks.map { it.id })
    assertEquals(0, player.currentIndex)
    assertEquals("/recent", player.queueSourcePath)
  }

  @Test
  fun `playing row mediaId differs from its browse row mediaId so Android Auto does not mark it`() {
    val x = station("x")
    val y = station("y")
    configureBrowser(routes = arrayOf(browsePage("/recent", x, y)))

    val recentRow = connectAndSubscribe("/recent")[0]
    assertEquals("/recent?__trackId=x&__index=0", recentRow.mediaId)

    tap(recentRow.mediaId)
    val playingId = player.sessionPlayer.currentMediaItem?.mediaId
    assertEquals("x", playingId)
    assertNotEquals(recentRow.mediaId, playingId)
  }

  @Test
  fun `a bare id from a legacy controller still resolves its queue through the cache`() {
    val x = station("x")
    val y = station("y")
    val z = station("z")
    configureBrowser(routes = arrayOf(browsePage("/recent", x, y, z)))

    connectAndSubscribe("/recent")
    tap("x")

    assertEquals(listOf("x", "y", "z"), player.tracks.map { it.id })
    assertEquals("/recent", player.queueSourcePath)
  }

  /** @canon spec-the-tapped-position-picks-the-copy-of-a-duplicate */
  @Test
  fun `tapping the second copy of a duplicate track with an id queues that copy's section and index`() {
    val x = station("x")
    val y = station("y")
    val a = station("a")
    val b = station("b")
    val page =
      TestFixtures.staticRoute(
        "/page",
        TestFixtures.resolvedTrack(
          path = "/page",
          sections =
            arrayOf(TestFixtures.section(arrayOf(x, y)), TestFixtures.section(arrayOf(a, x, b))),
        ),
      )
    configureBrowser(routes = arrayOf(page))

    val rows = connectAndSubscribe("/page")
    assertEquals("/page?__trackId=x&__index=3", rows[3].mediaId)

    tap(rows[1].mediaId)
    assertEquals(listOf("x", "y"), player.tracks.map { it.id })

    tap(rows[3].mediaId)
    assertEquals(listOf("a", "x", "b"), player.tracks.map { it.id })
    assertEquals(1, player.currentIndex)
    assertEquals("/page", player.queueSourcePath)
  }

  @Test
  fun `restampFavorites updates every cached list copy of a track`() {
    val x = station("x", favorited = false)
    val y = station("y", favorited = false)
    val z = station("z", favorited = false)
    configureBrowser(routes = arrayOf(browsePage("/recent", x, y, z), browsePage("/home", x, y)))
    browserManager.setFavoriteEnabled(true)
    TrackFactory.favoriteEnabled = true

    connectAndSubscribe("/recent")
    connectAndSubscribe("/home")
    browserManager.updateFavorite("x", true)

    assertEquals(true, browserManager.getCachedTrack("/recent?__trackId=x&__index=0")?.favorited)
    assertEquals(true, browserManager.getCachedTrack("/home?__trackId=x&__index=0")?.favorited)
    assertEquals(true, browserManager.getCachedTrack("x")?.favorited)
  }

  @Test
  fun `a rating naming a contextual browse mediaId toggles the playing track's favorite`() {
    controller.bind()
    player.applyOptions(
      PlayerUpdateOptions().let { it.copy(capabilities = it.capabilities.copy(favorite = true)) }
    )
    player.load(station("x", favorited = false))
    shadowOf(Looper.getMainLooper()).idle()

    val callback = player.getMediaSessionCallback()
    val matching =
      callback
        .onSetRating(service.session, car, "/recent?__trackId=x&__index=0", HeartRating(true))
        .get(5, TimeUnit.SECONDS)
    shadowOf(Looper.getMainLooper()).idle()

    assertEquals(SessionResult.RESULT_SUCCESS, matching.resultCode)
    assertEquals(true, player.currentTrack?.favorited)

    val other =
      callback
        .onSetRating(service.session, car, "/recent?__trackId=y&__index=1", HeartRating(false))
        .get(5, TimeUnit.SECONDS)
    shadowOf(Looper.getMainLooper()).idle()

    assertEquals(SessionResult.RESULT_ERROR_NOT_SUPPORTED, other.resultCode)
    assertEquals(true, player.currentTrack?.favorited)
  }

  @Test
  fun `a contextual mediaId cache miss after process death asks findTrack for the bare id instead of browsing the path`() {
    val browsedPaths = mutableListOf<String>()
    val defaultRoute =
      NativeRouteEntry(
        path = BrowserManager.DEFAULT_ROUTE_PATH,
        browseCallback = { param ->
          browsedPaths += param.path
          throw IllegalStateException("unexpected browse of ${param.path}")
        },
        browseConfig = null,
        browseStatic = null,
        searchCallback = null,
        searchConfig = null,
        media = null,
        artwork = null,
      )
    configureBrowser(routes = arrayOf(defaultRoute)) { id ->
      if (id == "track-1" || id == "track-2") station(id) else null
    }

    val itemResult = getItem("/recent?__trackId=track-1&__index=0")
    assertEquals(LibraryResult.RESULT_SUCCESS, itemResult.resultCode)
    assertEquals("/recent?__trackId=track-1&__index=0", itemResult.value?.mediaId)
    assertEquals("Station track-1", itemResult.value?.mediaMetadata?.title.toString())
    assertEquals(listOf("track-1"), asked)
    assertEquals(emptyList<String>(), browsedPaths)

    val missingItem = getItem("/recent?__trackId=missing&__index=0")
    assertEquals(SessionError.ERROR_BAD_VALUE, missingItem.resultCode)
    assertEquals(listOf("track-1", "missing"), asked)
    assertEquals(emptyList<String>(), browsedPaths)

    tap("/missing?__trackId=track-2&__index=0")
    assertEquals(listOf("track-1", "missing", "track-2"), asked)
    assertEquals("track-2", player.sessionPlayer.currentMediaItem?.mediaId)
    assertEquals("https://s/track-2.mp3", player.currentTrack?.src)
  }

  @Test
  fun `onGetItem returns the requested mediaId when cache falls back to another list or a bare id`() {
    val x = station("x")
    val y = station("y")
    configureBrowser(routes = arrayOf(browsePage("/home", x, y)))

    connectAndSubscribe("/home")

    val contextual = getItem("/recent?__trackId=x&__index=0")
    assertEquals(LibraryResult.RESULT_SUCCESS, contextual.resultCode)
    assertEquals("/recent?__trackId=x&__index=0", contextual.value?.mediaId)

    val bare = getItem("x")
    assertEquals(LibraryResult.RESULT_SUCCESS, bare.resultCode)
    assertEquals("x", bare.value?.mediaId)
  }

  @Test
  fun `a contextual mediaId cache miss without findTrack returns ERROR_BAD_VALUE instead of browsing the path`() {
    configureBrowser(
      routes =
        arrayOf(
          TestFixtures.staticRoute(
            BrowserManager.DEFAULT_ROUTE_PATH,
            TestFixtures.resolvedTrack(path = "/recent", title = "Recent"),
          )
        ),
      findTrack = null,
    )

    val result = getItem("/recent?__trackId=track-1&__index=0")

    assertEquals(SessionError.ERROR_BAD_VALUE, result.resultCode)
  }

  @Test
  fun `a contextual mediaId with requestMetadata mediaUri on cache miss keeps the bare id on the fallback track`() {
    configureBrowser(
      routes = arrayOf(TestFixtures.staticRoute("/missing", TestFixtures.resolvedTrack("/missing")))
    )
    browserManager.setFavoriteEnabled(true)
    browserManager.setFavorites(listOf("track-1"))
    assertNull(browserManager.getCachedTrack("/missing?__trackId=track-1&__index=0"))

    player
      .getMediaSessionCallback()
      .onSetMediaItems(
        session,
        car,
        mutableListOf(
          MediaItem.Builder()
            .setMediaId("/missing?__trackId=track-1&__index=0")
            .setRequestMetadata(
              MediaItem.RequestMetadata.Builder()
                .setMediaUri("https://s/track-1.mp3".toUri())
                .build()
            )
            .build()
        ),
        C.INDEX_UNSET,
        C.TIME_UNSET,
      )
      .settled()

    assertEquals("track-1", player.currentTrack?.id)
    assertEquals("/missing?__trackId=track-1&__index=0", player.currentTrack?.path)
    assertEquals(true, player.currentTrack?.favorited)
    assertEquals("track-1", player.sessionPlayer.currentMediaItem?.mediaId)
  }
}
