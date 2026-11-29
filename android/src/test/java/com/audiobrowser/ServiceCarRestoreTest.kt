package com.audiobrowser

import android.os.Looper
import androidx.media3.common.C
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService
import com.audiobrowser.player.PlaybackStateStore
import com.audiobrowser.util.CarConnectionState
import com.margelo.nitro.audiobrowser.RepeatMode
import org.junit.After
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf

private val station =
  TestFixtures.track(title = "a", id = "a", src = "https://example.com/a.mp3", live = true)

private val saved =
  PlaybackStateStore.PersistedState(
    track = station,
    positionMs = C.TIME_UNSET,
    repeatMode = RepeatMode.QUEUE,
    shuffleEnabled = false,
    playbackSpeed = 1f,
    queue = listOf(station),
    queueIndex = 0,
  )

@RunWith(RobolectricTestRunner::class)
class ServiceCarRestoreTest {
  private val controller = buildService()
  private val service = controller.get()
  private val player = service.player

  private var destroyed = false

  private fun destroyService() {
    if (destroyed) return
    destroyed = true
    controller.destroy()
  }

  @After
  fun tearDown() {
    CarConnectionState.update(false)
    destroyService()
  }

  @Test
  fun `the player follows the car connection`() {
    CarConnectionState.update(true)
    assertTrue(player.carConnected)

    CarConnectionState.update(false)
    assertFalse(player.carConnected)
  }

  @Test
  fun `a player created while a car is connected starts connected`() {
    destroyService()
    CarConnectionState.update(true)
    val another = buildService()

    val connected = another.get().player.carConnected

    another.destroy()
    assertTrue(connected)
  }

  @Test
  fun `a destroyed service's player no longer follows the car connection`() {
    destroyService()

    CarConnectionState.update(true)

    assertFalse(player.carConnected)
  }

  /** Whether Media3's own notification update ran, past the service's override. */
  private fun updatesNotification(startInForeground: Boolean = false): Boolean {
    val ran = MediaSessionService::class.java.getDeclaredField("defaultMethodCalled")
    ran.isAccessible = true
    ran.setBoolean(service, false)
    val session = Service::class.java.getDeclaredField("mediaSession")
    session.isAccessible = true
    service.onUpdateNotificationAsync(session.get(service) as MediaSession, startInForeground)
    return ran.getBoolean(service)
  }

  private fun restore() {
    player.restore(saved, expanded = null, restoreRepeatMode = true, restoreShuffle = true)
    shadowOf(Looper.getMainLooper()).idle()
  }

  @Test
  fun `a restore that has not played gets no notification`() {
    restore()

    assertFalse(updatesNotification())
  }

  @Test
  fun `a restore with a car connected gets no notification`() {
    CarConnectionState.update(true)
    restore()

    assertFalse(updatesNotification())
  }

  @Test
  fun `an update that must start the foreground service is never skipped`() {
    restore()

    assertTrue(updatesNotification(startInForeground = true))
  }

  @Test
  fun `a restore gets its notification once it plays`() {
    restore()

    player.play()
    shadowOf(Looper.getMainLooper()).idle()

    assertTrue(updatesNotification())
  }
}
