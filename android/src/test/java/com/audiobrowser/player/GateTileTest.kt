package com.audiobrowser.player

import android.os.Bundle
import androidx.media3.session.MediaLibraryService
import androidx.media3.session.MediaSession
import androidx.media3.session.SessionError
import com.audiobrowser.AudioBrowser
import com.audiobrowser.browser.BrowserConfig
import com.audiobrowser.browser.BrowserManager
import com.audiobrowser.browser.GateOutcome
import com.audiobrowser.buildService
import com.audiobrowser.util.BrowserPathHelper
import com.margelo.nitro.audiobrowser.Gate
import java.util.concurrent.TimeUnit
import kotlin.reflect.KProperty
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.mockito.Mockito.RETURNS_DEFAULTS
import org.mockito.Mockito.mock
import org.mockito.Mockito.mockingDetails
import org.mockito.stubbing.Answer
import org.robolectric.RobolectricTestRunner

/** A look at the gate tile's sentinel path is answered natively, never by the resolver. */
@RunWith(RobolectricTestRunner::class)
class GateTileTest {
  private val service = buildService()
  private val player = service.get().player
  private val librarySession = mock(MediaLibraryService.MediaLibrarySession::class.java)
  private val callback = player.getMediaSessionCallback()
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

  @After
  fun release() {
    service.destroy()
  }

  private fun browserWithGateTile(chrome: Gate?): AudioBrowser {
    val browserManager =
      BrowserManager().apply { config = BrowserConfig(androidControllerOfflineError = false) }
    val browser =
      mock(
        AudioBrowser::class.java,
        Answer {
          when {
            it.method.name == AudioBrowser::gateTileChrome.name -> chrome
            it.method.name == AudioBrowser::gateDecision.name -> GateOutcome(false, null)
            it.method.name.startsWith("getBrowserManager") -> browserManager
            else -> RETURNS_DEFAULTS.answer(it)
          }
        },
      )
    player.browser = browser
    player.notifyBrowserConfigurationReady()
    return browser
  }

  private fun asked(browser: AudioBrowser, method: String): Int =
    mockingDetails(browser).invocations.count { it.method.name == method }

  // The JVM name of a Kotlin property's getter, so a rename breaks the build.
  private fun getterOf(property: KProperty<*>) =
    "get" + property.name.replaceFirstChar { it.uppercase() }

  @Test
  fun `with a gate up, the sentinel's item and children are the gate tile, without a decision`() {
    val browser = browserWithGateTile(Gate("Premium", "Subscribe"))

    val item =
      callback.onGetItem(librarySession, car, BrowserPathHelper.GATE_PATH).get(5, TimeUnit.SECONDS)
    val children =
      callback
        .onGetChildren(librarySession, car, BrowserPathHelper.GATE_PATH, 0, Int.MAX_VALUE, null)
        .get(5, TimeUnit.SECONDS)

    assertEquals(BrowserPathHelper.GATE_PATH, item.value?.mediaId)
    assertEquals("Premium", item.value?.mediaMetadata?.title)
    assertEquals(listOf(BrowserPathHelper.GATE_PATH), children.value?.map { it.mediaId })
    assertEquals("Subscribe", children.value?.single()?.mediaMetadata?.subtitle)
    assertEquals(0, asked(browser, AudioBrowser::gateDecision.name))
    assertEquals(0, asked(browser, getterOf(AudioBrowser::onGate)))
  }

  @Test
  fun `with no gate, the sentinel is a bad value with no children`() {
    val browser = browserWithGateTile(null)

    val item =
      callback.onGetItem(librarySession, car, BrowserPathHelper.GATE_PATH).get(5, TimeUnit.SECONDS)
    val children =
      callback
        .onGetChildren(librarySession, car, BrowserPathHelper.GATE_PATH, 0, Int.MAX_VALUE, null)
        .get(5, TimeUnit.SECONDS)

    assertEquals(SessionError.ERROR_BAD_VALUE, item.resultCode)
    assertTrue(children.value!!.isEmpty())
    assertEquals(0, asked(browser, AudioBrowser::gateDecision.name))
  }
}
