package com.audiobrowser

import android.os.Handler
import android.os.Looper
import com.audiobrowser.browser.BrowserManager
import com.audiobrowser.model.PlayerUpdateOptions
import com.audiobrowser.util.TrackFactory
import java.time.Duration
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.cancel
import org.junit.After
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.mockito.Mockito.CALLS_REAL_METHODS
import org.mockito.Mockito.mock
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [28])
class BridgeSnapshotTest {
  private val service = buildService()
  private val player = service.get().player
  private val scope = MainScope()
  private val worker = Executors.newSingleThreadExecutor()
  private val browser =
    mock(AudioBrowser::class.java, CALLS_REAL_METHODS).apply {
      set("mainScope", scope)
      set("handler", Handler(Looper.getMainLooper()))
      set("owner", checkNotNull(PlayerOwner.current.value))
      set(
        "context",
        mock(
          com.facebook.react.bridge.ReactApplicationContext::class.java,
          org.mockito.AdditionalAnswers.delegatesTo<Any>(RuntimeEnvironment.getApplication()),
        ),
      )
      set("browserManager", BrowserManager())
      set("serviceBinding", mock(ServiceBinding::class.java))
      val options = PlayerUpdateOptions()
      set("updateOptions", options)
      set("optionsSnapshot", options.toNitro())
      set("playerSnapshot", BridgePlayerSnapshot())
      AudioBrowser::class
        .java
        .declaredFields
        .filter { it.name.startsWith("on") }
        .forEach { field ->
          field.isAccessible = true
          if (field.type == kotlin.jvm.functions.Function0::class.java) field.set(this, {})
          if (field.type == kotlin.jvm.functions.Function1::class.java)
            field.set(this, { _: Any? -> })
        }
      set("callbacks", createCallbacks())
      player.setCallbacks(callbacks)
      startReadSnapshots()
      shadowOf(Looper.getMainLooper()).idle()
    }

  private fun AudioBrowser.set(field: String, value: Any?) {
    AudioBrowser::class.java.getDeclaredField(field).apply { isAccessible = true }.set(this, value)
  }

  private fun <T> fromJS(call: () -> T): T = worker.submit<T> { call() }.get(1, TimeUnit.SECONDS)

  @After
  fun destroy() {
    AudioBrowser::class
      .java
      .getDeclaredMethod("unwire")
      .apply { isAccessible = true }
      .invoke(browser)
    scope.cancel()
    worker.shutdownNow()
    player.setCallbacks(null)
    service.destroy()
  }

  /** @canon spec-native-bridge-reads-do-not-wait-for-main */
  @Test
  fun `getters and commands return while main is not draining`() {
    fromJS {
      browser.getProgress()
      browser.getPlayback()
      browser.getPlayingState()
      browser.getQueue()
      browser.getRepeatMode()
      browser.getShuffleEnabled()
      browser.getPlayWhenReady()
      browser.getVolume()
      browser.getRate()
      browser.getOptions()
      browser.play()
      browser.pause()
      browser.seekTo(12.0)
      browser.setFavorites(arrayOf("a"))
      browser.clearPersistedSession()
      browser.setVolume(0.25)
      browser.setRate(1.5)
    }
    assertEquals(1f, player.volume)
    shadowOf(Looper.getMainLooper()).idle()
    assertEquals(0.25, fromJS { browser.getVolume() }, 0.0001)
    assertEquals(1.5, fromJS { browser.getRate() }, 0.0001)
    assertFalse(fromJS { browser.getPlayWhenReady() })
  }

  /** @canon spec-native-bridge-reads-do-not-wait-for-main */
  @Test
  fun `native changes refresh snapshots before notifying JS`() {
    var heard = false
    browser.set(
      "onPlaybackQueueChanged",
      { _: Any ->
        heard = true
        assertEquals(listOf("a"), fromJS { browser.getQueue().map { it.id } })
      },
    )
    player.setQueue(arrayOf(TestFixtures.track(id = "a", src = "https://example.com/a.mp3")))
    shadowOf(Looper.getMainLooper()).idle()
    assertEquals(listOf("a"), fromJS { browser.getQueue().map { it.id } })
    assertTrue(heard)
    val returned = fromJS { browser.getQueue() }
    returned[0] = TestFixtures.track(id = "changed")
    assertEquals("a", fromJS { browser.getQueue()[0].id })
  }

  /** @canon spec-native-bridge-reads-do-not-wait-for-main */
  @Test
  fun `wiring an existing owner publishes its queue before returning`() {
    val owner = checkNotNull(PlayerOwner.current.value)
    player.setQueue(
      arrayOf(TestFixtures.track(id = "surviving", src = "https://example.com/a.mp3"))
    )
    browser.set("owner", null)
    browser.set("playerSnapshot", BridgePlayerSnapshot())
    AudioBrowser::class
      .java
      .getDeclaredMethod("wireIfNew", PlayerOwner::class.java)
      .apply { isAccessible = true }
      .invoke(browser, owner)
    assertEquals(listOf("surviving"), fromJS { browser.getQueue().map { it.id } })
  }

  /** @canon spec-native-bridge-reads-do-not-wait-for-main */
  @Test
  fun `progress volume and rate refresh without progress events`() {
    player.sessionPlayer.setMediaItems(
      listOf(
        TrackFactory.toMedia3(TestFixtures.track(id = "a", src = "https://example.com/a.mp3"))
      ),
      0,
      12_000,
    )
    shadowOf(Looper.getMainLooper()).idle()
    player.sessionPlayer.seekTo(24_000)
    player.volume = 0.4f
    player.playbackSpeed = 1.25f
    shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(100))
    assertEquals(0.4, fromJS { browser.getVolume() }, 0.0001)
    assertEquals(1.25, fromJS { browser.getRate() }, 0.0001)
    assertEquals(24.0, fromJS { browser.getProgress().position }, 0.0001)
  }
}
