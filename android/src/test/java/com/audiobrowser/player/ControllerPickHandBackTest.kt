package com.audiobrowser.player

import android.os.Bundle
import android.os.Looper
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.session.MediaSession
import com.audiobrowser.AudioBrowser
import com.audiobrowser.TestFixtures
import com.audiobrowser.browser.BrowserConfig
import com.audiobrowser.browser.BrowserManager
import com.audiobrowser.browser.flattenedChildren
import com.audiobrowser.buildService
import com.margelo.nitro.audiobrowser.Track
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.mockito.Mockito.RETURNS_DEFAULTS
import org.mockito.Mockito.mock
import org.mockito.stubbing.Answer
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf

/**
 * A car's pick in the queue's own source list completes its future off Main, and Media3 applies
 * what it hands back later, on Main. What the app does to the queue in between stands.
 */
@RunWith(RobolectricTestRunner::class)
class ControllerPickHandBackTest {

  private val controller = buildService()
  private val player = controller.get().player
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
    val browserManager =
      BrowserManager().apply {
        config = BrowserConfig(routes = arrayOf(TestFixtures.staticRoute("/list", page)))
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
    player.setQueue(list, sourcePath = "/list", prepare = false)
    shadowOf(Looper.getMainLooper()).idle()
  }

  @After
  fun destroy() {
    controller.destroy()
  }

  /**
   * The car picks "c" from the list, [appChange] runs once the pick's future has completed, and
   * then Media3 applies the pick's hand-back as `MediaUtils.setMediaItemsWithStartIndexAndPosition`
   * does.
   */
  private fun pickThen(appChange: () -> Unit) {
    val pick =
      player
        .getMediaSessionCallback()
        .onSetMediaItems(
          session,
          car,
          mutableListOf(MediaItem.Builder().setMediaId("c").build()),
          C.INDEX_UNSET,
          C.TIME_UNSET,
        )
    for (attempt in 1..250) {
      if (pick.isDone) break
      shadowOf(Looper.getMainLooper()).idle()
      Thread.sleep(20)
    }
    val handBack = pick.get(0, TimeUnit.SECONDS)
    appChange()
    shadowOf(Looper.getMainLooper()).idle()
    player.forwardingPlayer.setMediaItems(
      handBack.mediaItems,
      handBack.startIndex,
      handBack.startPositionMs,
    )
    shadowOf(Looper.getMainLooper()).idle()
  }

  private fun queueIds() = player.tracks.map { it.id }

  @Test
  fun `a new queue from the app after a car's pick completes stands`() {
    pickThen { player.setQueue(arrayOf(station("x"), station("y")), startIndex = 1) }

    assertEquals(listOf("x", "y"), queueIds())
    assertEquals(1, player.currentIndex)
  }

  @Test
  fun `a skip by the app after a car's pick completes stands`() {
    pickThen { player.skipTo(1) }

    assertEquals(1, player.currentIndex)
  }

  @Test
  fun `an add by the app after a car's pick completes stands, and the pick plays`() {
    pickThen { player.add(station("d")) }

    assertEquals(listOf("a", "b", "c", "d"), queueIds())
    assertEquals(2, player.currentIndex)
  }

  @Test
  fun `a remove by the app after a car's pick completes stands, and the pick plays`() {
    pickThen { player.remove(listOf(0)) }

    assertEquals(listOf("b", "c"), queueIds())
    assertEquals(1, player.currentIndex)
  }

  @Test
  fun `a move by the app after a car's pick completes stands, and the pick plays`() {
    pickThen { player.move(2, 0) }

    assertEquals(listOf("c", "a", "b"), queueIds())
    assertEquals(0, player.currentIndex)
  }

  @Test
  fun `a car's pick in the queue's list skips to it`() {
    pickThen {}

    assertEquals(listOf("a", "b", "c"), queueIds())
    assertEquals(2, player.currentIndex)
  }
}
