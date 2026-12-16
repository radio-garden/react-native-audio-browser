package com.audiobrowser.player

import android.os.Looper
import androidx.media3.common.TrackSelectionParameters
import com.audiobrowser.model.AudioOffloadOptions
import com.audiobrowser.model.PlayerSetupOptions
import com.audiobrowser.tap.AudioTap
import com.audiobrowser.tap.AudioTapConsumer
import com.audiobrowser.tap.AudioTapFormat
import com.audiobrowser.tap.AudioTapHub
import java.nio.ByteBuffer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf

@RunWith(RobolectricTestRunner::class)
class PlayerAudioTapTest {
  private val noopConsumer =
    object : AudioTapConsumer {
      override fun onPrepare(format: AudioTapFormat) {}

      override fun onBuffer(buffer: ByteBuffer, presentationTimeUs: Long, droppedFrames: Int) {}

      override fun onReset() {}
    }

  @Test
  fun `player disables offload while subscribed and restores on cancel`() {
    assertTrue(AudioTap.isSupported)

    val hub = AudioTapHub(startThread = false)
    val offload =
      AudioOffloadOptions(gaplessSupportRequired = false, rateChangeSupportRequired = true)
    val player = Player(RuntimeEnvironment.getApplication(), hub)
    try {
      player.setup(PlayerSetupOptions(audioOffload = offload))
      assertEquals(
        TrackSelectionParameters.AudioOffloadPreferences.AUDIO_OFFLOAD_MODE_ENABLED,
        player.exoPlayer.trackSelectionParameters.audioOffloadPreferences.audioOffloadMode,
      )

      val sub = hub.subscribe(noopConsumer)
      try {
        shadowOf(Looper.getMainLooper()).idle()
        assertEquals(
          TrackSelectionParameters.AudioOffloadPreferences.AUDIO_OFFLOAD_MODE_DISABLED,
          player.exoPlayer.trackSelectionParameters.audioOffloadPreferences.audioOffloadMode,
        )
      } finally {
        sub.cancel()
      }

      shadowOf(Looper.getMainLooper()).idle()
      val restored = player.exoPlayer.trackSelectionParameters.audioOffloadPreferences
      assertEquals(
        TrackSelectionParameters.AudioOffloadPreferences.AUDIO_OFFLOAD_MODE_ENABLED,
        restored.audioOffloadMode,
      )
      assertEquals(false, restored.isGaplessSupportRequired)
      assertEquals(true, restored.isSpeedChangeSupportRequired)
    } finally {
      player.destroy()
    }
  }

  @Test
  fun `player starts with offload disabled when a consumer subscribed before setup and unregisters on destroy`() {
    val hub = AudioTapHub(startThread = false)
    val offload =
      AudioOffloadOptions(gaplessSupportRequired = true, rateChangeSupportRequired = false)
    val sub = hub.subscribe(noopConsumer)
    val player1 = Player(RuntimeEnvironment.getApplication(), hub)
    try {
      player1.setup(PlayerSetupOptions(audioOffload = offload))
      assertEquals(
        TrackSelectionParameters.AudioOffloadPreferences.AUDIO_OFFLOAD_MODE_DISABLED,
        player1.exoPlayer.trackSelectionParameters.audioOffloadPreferences.audioOffloadMode,
      )
    } finally {
      player1.destroy()
    }

    val player2 = Player(RuntimeEnvironment.getApplication(), hub)
    try {
      player2.setup(PlayerSetupOptions(audioOffload = offload))
      assertEquals(
        TrackSelectionParameters.AudioOffloadPreferences.AUDIO_OFFLOAD_MODE_DISABLED,
        player2.exoPlayer.trackSelectionParameters.audioOffloadPreferences.audioOffloadMode,
      )
      sub.cancel()
      shadowOf(Looper.getMainLooper()).idle()
      assertEquals(
        TrackSelectionParameters.AudioOffloadPreferences.AUDIO_OFFLOAD_MODE_ENABLED,
        player2.exoPlayer.trackSelectionParameters.audioOffloadPreferences.audioOffloadMode,
      )
    } finally {
      sub.cancel()
      player2.destroy()
    }
  }
}
