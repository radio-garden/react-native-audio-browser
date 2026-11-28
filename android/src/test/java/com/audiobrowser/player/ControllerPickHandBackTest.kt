package com.audiobrowser.player

import android.os.Bundle
import android.os.Looper
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.Player as MediaPlayer
import androidx.media3.exoplayer.source.ShuffleOrder.DefaultShuffleOrder
import androidx.media3.session.MediaController
import androidx.media3.session.MediaSession
import com.audiobrowser.AudioBrowser
import com.audiobrowser.TestFixtures
import com.audiobrowser.browser.BrowserConfig
import com.audiobrowser.browser.BrowserManager
import com.audiobrowser.browser.flattenedChildren
import com.audiobrowser.buildService
import com.audiobrowser.session
import com.audiobrowser.settled
import com.audiobrowser.util.TrackFactory
import com.margelo.nitro.audiobrowser.Track
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.fail
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.mockito.Mockito.RETURNS_DEFAULTS
import org.mockito.Mockito.mock
import org.mockito.stubbing.Answer
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf

/**
 * A car's play request completes its future off Main, and Media3 applies what it hands back later,
 * on Main. What the app does to the queue in between stands, whether the car picked in the queue's
 * own source list or played from another.
 */
@RunWith(RobolectricTestRunner::class)
class ControllerPickHandBackTest {

  private val service = buildService()
  private val player = service.get().player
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
  private val session = mock(MediaSession::class.java)

  private fun station(id: String) =
    TestFixtures.track(title = "Station", id = id, src = "https://s/$id.mp3")

  private lateinit var list: Array<Track>

  private lateinit var browserManager: BrowserManager

  /** Enough items that a fresh shuffle order starts at the first only by a rare chance. */
  private val many = Array(16) { station("m$it") }

  @Before
  fun queueFromTheList() {
    val page =
      TestFixtures.resolvedTrack(
        path = "/list",
        sections =
          arrayOf(
            TestFixtures.section(children = arrayOf(station("a"), station("b"), station("c")))
          ),
      )
    val other =
      TestFixtures.resolvedTrack(
        path = "/other",
        sections =
          arrayOf(
            TestFixtures.section(children = arrayOf(station("d"), station("e"), station("f")))
          ),
      )
    val manyPage =
      TestFixtures.resolvedTrack(
        path = "/many",
        sections = arrayOf(TestFixtures.section(children = many)),
      )
    browserManager =
      BrowserManager().apply {
        config =
          BrowserConfig(
            routes =
              arrayOf(
                TestFixtures.staticRoute("/list", page),
                TestFixtures.staticRoute("/other", other),
                TestFixtures.staticRoute("/many", manyPage),
              )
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
            else -> RETURNS_DEFAULTS.answer(it)
          }
        },
      )
    player.notifyBrowserConfigurationReady()
    list = runBlocking { browserManager.navigate("/list") }.flattenedChildren!!.toTypedArray()
    runBlocking { browserManager.navigate("/other") }
    runBlocking { browserManager.navigate("/many") }
    player.setQueue(list, sourcePath = "/list", prepare = false)
    shadowOf(Looper.getMainLooper()).idle()
  }

  @After
  fun destroy() {
    mediaControllers.forEach { it.release() }
    service.destroy()
  }

  /**
   * The car plays [mediaId], "c" from the queue's list unless given, [appChange] runs once the
   * request's future has completed, and then Media3 applies the hand-back as its legacy
   * `playFromMediaId` does: `MediaUtils.setMediaItemsWithStartIndexAndPosition`, then a prepare of
   * an idle player or a seek of an ended one, then play.
   */
  private fun pickThen(mediaId: String = "c", appChange: () -> Unit) {
    val handBack =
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
    appChange()
    shadowOf(Looper.getMainLooper()).idle()
    val session = player.forwardingPlayer
    session.setMediaItems(handBack.mediaItems, handBack.startIndex, handBack.startPositionMs)
    when (session.playbackState) {
      MediaPlayer.STATE_IDLE -> session.prepare()
      MediaPlayer.STATE_ENDED -> session.seekToDefaultPosition()
    }
    session.play()
    shadowOf(Looper.getMainLooper()).idle()
  }

  private fun queueIds() = player.tracks.map { it.id }

  /** @canon spec-the-apps-queue-change-after-a-pick-stands */
  @Test
  fun `a new queue from the app after a car's pick completes stands`() {
    pickThen { player.setQueue(arrayOf(station("x"), station("y")), startIndex = 1) }

    assertEquals(listOf("x", "y"), queueIds())
    assertEquals(1, player.currentIndex)
  }

  /** @canon spec-the-apps-queue-change-after-a-pick-stands */
  @Test
  fun `a skip by the app after a car's pick completes stands`() {
    pickThen { player.skipTo(1) }

    assertEquals(1, player.currentIndex)
  }

  /** @canon spec-the-apps-queue-change-after-a-pick-stands */
  @Test
  fun `an add by the app after a car's pick completes stands, and stays at the pick`() {
    pickThen { player.add(station("d")) }

    assertEquals(listOf("a", "b", "c", "d"), queueIds())
    assertEquals(2, player.currentIndex)
  }

  /** @canon spec-the-apps-queue-change-after-a-pick-stands */
  @Test
  fun `a remove by the app after a car's pick completes stands, and stays at the pick`() {
    pickThen { player.remove(listOf(0)) }

    assertEquals(listOf("b", "c"), queueIds())
    assertEquals(1, player.currentIndex)
  }

  /** @canon spec-the-apps-queue-change-after-a-pick-stands */
  @Test
  fun `a move by the app after a car's pick completes stands, and stays at the pick`() {
    pickThen { player.move(2, 0) }

    assertEquals(listOf("c", "a", "b"), queueIds())
    assertEquals(0, player.currentIndex)
  }

  /** @canon spec-the-apps-queue-change-after-a-pick-stands */
  @Test
  fun `a new queue from the app after a car's play from another list completes stands`() {
    pickThen("e") { player.setQueue(arrayOf(station("x"), station("y")), startIndex = 1) }

    assertEquals(listOf("x", "y"), queueIds())
    assertEquals(1, player.currentIndex)
  }

  @Test
  fun `a car's play from another list sets that list's queue`() {
    pickThen("e") {}

    assertEquals(listOf("d", "e", "f"), queueIds())
    assertEquals(1, player.currentIndex)
  }

  @Test
  fun `a hand-back sets nothing on any setMediaItem route, where a real item still sets`() {
    pickThen {}
    val handBack = AppliedRequest.result
    val item = handBack.mediaItems.single()
    val session = player.forwardingPlayer

    session.setMediaItem(item)
    session.setMediaItem(item, 0L)
    session.setMediaItem(item, true)
    session.setMediaItems(handBack.mediaItems)
    session.setMediaItems(handBack.mediaItems, true)
    session.setMediaItems(handBack.mediaItems, 0, C.TIME_UNSET)
    shadowOf(Looper.getMainLooper()).idle()

    assertEquals(listOf("a", "b", "c"), queueIds())
    assertEquals(2, player.currentIndex)

    session.setMediaItem(TrackFactory.toMedia3(station("x")))
    shadowOf(Looper.getMainLooper()).idle()

    assertEquals(listOf("x"), queueIds())
  }

  @Test
  fun `a car's queue that names no start index starts at its first item, which leads the shuffle`() {
    player.shuffleMode = true
    // The engine's own order, which a new queue clears then inserts into, seeded so that it would
    // not start at the first item.
    val seed =
      (0L..1_000L).first {
        DefaultShuffleOrder(list.size, it)
          .cloneAndClear()
          .cloneAndInsert(0, many.size)
          .firstIndex != 0
      }
    player.exoPlayer.setShuffleOrder(DefaultShuffleOrder(list.size, seed))

    player
      .getMediaSessionCallback()
      .onSetMediaItems(
        session,
        car,
        many.map { MediaItem.Builder().setMediaId(it.id!!).build() }.toMutableList(),
        C.INDEX_UNSET,
        C.TIME_UNSET,
      )
      .settled()

    assertEquals(many.map { it.id }, queueIds())
    assertEquals(0, player.currentIndex)
    assertEquals(0, player.exoPlayer.currentTimeline.getFirstWindowIndex(true))
  }

  @Test
  fun `a controller's copy of the held queue keeps the favorite state the queue has now`() {
    val favorited = list.map { it.copy(favorited = it.id == "a") }.toTypedArray()
    player.setQueue(favorited, sourcePath = "/list", prepare = false)
    shadowOf(Looper.getMainLooper()).idle()

    val stale = list.map { TrackFactory.toMedia3(it.copy(favorited = false)) }
    player.forwardingPlayer.setMediaItems(stale, 2, C.TIME_UNSET)
    shadowOf(Looper.getMainLooper()).idle()

    assertEquals(listOf(true, false, false), player.tracks.map { it.favorited })
    assertEquals(2, player.currentIndex)
  }

  @Test
  fun `a car's queue takes the favorite state the favorite set holds when it is applied`() {
    browserManager.setFavoriteEnabled(true)
    val resolved = station("x").copy(favorited = false)
    browserManager.setFavorites(listOf("x"))

    PlayTarget.Queue(arrayOf(resolved), 0, 0, null).applyTo(player, browserManager)
    shadowOf(Looper.getMainLooper()).idle()

    assertEquals(listOf(true), player.tracks.map { it.favorited })
  }

  @Test
  fun `a car's pick in the queue's list skips to it`() {
    pickThen {}

    assertEquals(listOf("a", "b", "c"), queueIds())
    assertEquals(2, player.currentIndex)
  }

  private val mediaControllers = mutableListOf<MediaController>()

  /** A Media3 controller connected to the session, which runs Media3's own apply of a request. */
  private fun mediaController(): MediaController =
    MediaController.Builder(RuntimeEnvironment.getApplication(), service.get().session.token)
      .buildAsync()
      .settled()
      .also { mediaControllers += it }

  private fun idleUntil(what: String, condition: () -> Boolean) {
    repeat(500) {
      if (condition()) return
      shadowOf(Looper.getMainLooper()).idle()
      Thread.sleep(10)
    }
    fail("timed out waiting for $what: ${queueIds()} at ${player.currentIndex}")
  }

  @Test
  fun `a controller's pick in the queue's list, applied by Media3, skips to it in the queue`() {
    mediaController().setMediaItem(MediaItem.Builder().setMediaId("c").build())

    idleUntil("the pick") { player.currentIndex == 2 }
    assertEquals(listOf("a", "b", "c"), queueIds())
  }

  @Test
  fun `a controller's play from another list, then a pick in it, applied by Media3, ends at the pick`() {
    val car = mediaController()

    car.setMediaItem(MediaItem.Builder().setMediaId("e").build())
    car.setMediaItem(MediaItem.Builder().setMediaId("f").build())

    idleUntil("the pick") { queueIds() == listOf("d", "e", "f") && player.currentIndex == 2 }
  }
}
