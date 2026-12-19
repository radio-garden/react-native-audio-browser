package com.audiobrowser.player

import android.os.Looper
import androidx.media3.common.C
import androidx.media3.common.Player as MediaPlayer
import com.audiobrowser.TestFixtures
import com.audiobrowser.model.PlayerSetupOptions
import com.margelo.nitro.audiobrowser.PlaybackState
import com.margelo.nitro.audiobrowser.RepeatMode
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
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
class PlayerCarRestoreTest {
  private val player =
    Player(RuntimeEnvironment.getApplication()).apply { setup(PlayerSetupOptions()) }

  @After fun release() = player.exoPlayer.release()

  private val engineState
    get() = player.exoPlayer.playbackState

  private val sessionState
    get() = player.forwardingPlayer.playbackState

  private fun idle() = shadowOf(Looper.getMainLooper()).idle()

  /** The playback states the session hears from here on. */
  private fun listen(): List<Int> {
    val heard = mutableListOf<Int>()
    player.forwardingPlayer.addListener(
      object : MediaPlayer.Listener {
        override fun onPlaybackStateChanged(playbackState: Int) {
          heard += playbackState
        }
      }
    )
    return heard
  }

  private fun restore() {
    player.restore(saved, expanded = null, restoreRepeatMode = true, restoreShuffle = true)
    idle()
  }

  @Test
  fun `a car connecting to a paused restore shows the session a paused, ready player`() {
    restore()

    player.carConnected = true

    assertEquals(MediaPlayer.STATE_READY, sessionState)
    assertFalse(player.forwardingPlayer.playWhenReady)
    assertEquals(PlaybackState.PAUSED, player.playbackState)
  }

  @Test
  fun `a restore landing while a car is connected shows the session a ready player`() {
    player.carConnected = true

    restore()

    assertEquals(MediaPlayer.STATE_READY, sessionState)
  }

  @Test
  fun `the session hears a restore landing while a car is connected`() {
    player.carConnected = true
    val heard = listen()

    restore()

    assertEquals(listOf(MediaPlayer.STATE_READY), heard)
  }

  @Test
  fun `a cleared paused restore reads idle with a car connected`() {
    restore()
    player.carConnected = true

    player.clear()
    idle()

    assertEquals(MediaPlayer.STATE_IDLE, sessionState)
    assertFalse(player.restoredUnprepared)
  }

  @Test
  fun `a stopped paused restore reads idle with a car connected`() {
    restore()
    player.carConnected = true

    player.stop()
    idle()

    assertEquals(MediaPlayer.STATE_IDLE, sessionState)
    // Still a restore that hasn't played: the service posts it no notification.
    assertTrue(player.restoredUnprepared)
  }

  @Test
  fun `a queue the app sets after a paused restore ends it`() {
    restore()
    player.carConnected = true

    player.setQueue(arrayOf(station))
    idle()

    assertFalse(player.restoredUnprepared)
  }

  @Test
  fun `a second restore while a car is connected keeps the session ready throughout`() {
    restore()
    player.carConnected = true
    val heard = listen()

    restore()

    assertEquals(emptyList<Int>(), heard)
    assertEquals(MediaPlayer.STATE_READY, sessionState)
  }

  @Test
  fun `a car connecting or leaving tells the player's own listeners nothing`() {
    restore()
    val heard = mutableListOf<Int>()
    player.forwardingPlayer.addEngineListener(
      object : MediaPlayer.Listener {
        override fun onPlaybackStateChanged(playbackState: Int) {
          heard += playbackState
        }
      }
    )

    player.carConnected = true
    player.carConnected = false

    assertEquals(emptyList<Int>(), heard)
  }

  @Test
  fun `a stop after a car connect tells the player's own listeners nothing`() {
    restore()
    player.carConnected = true
    val heard = mutableListOf<Int>()
    player.forwardingPlayer.addEngineListener(
      object : MediaPlayer.Listener {
        override fun onPlaybackStateChanged(playbackState: Int) {
          heard += playbackState
        }
      }
    )

    player.stop()
    idle()

    assertEquals(emptyList<Int>(), heard)
  }

  @Test
  fun `a car connecting to a paused restore opens no stream`() {
    restore()

    player.carConnected = true
    idle()

    assertEquals(MediaPlayer.STATE_IDLE, engineState)
    assertTrue(player.restoredUnprepared)
  }

  @Test
  fun `the session hears a car connect and disconnect move the view`() {
    restore()
    val heard = listen()

    player.carConnected = true
    player.carConnected = false

    assertEquals(listOf(MediaPlayer.STATE_READY, MediaPlayer.STATE_IDLE), heard)
  }

  @Test
  fun `a car disconnecting before a play shows the session an idle player again`() {
    restore()
    player.carConnected = true

    player.carConnected = false

    assertEquals(MediaPlayer.STATE_IDLE, sessionState)
  }

  @Test
  fun `a car's play on a paused restore connects the station`() {
    restore()
    player.carConnected = true

    player.forwardingPlayer.play()
    idle()

    assertNotEquals(MediaPlayer.STATE_IDLE, engineState)
    assertTrue(player.playWhenReady)
    assertFalse(player.restoredUnprepared)
  }

  @Test
  fun `a connected car leaves an idle player with nothing restored idle`() {
    player.carConnected = true

    assertEquals(MediaPlayer.STATE_IDLE, sessionState)
  }
}
