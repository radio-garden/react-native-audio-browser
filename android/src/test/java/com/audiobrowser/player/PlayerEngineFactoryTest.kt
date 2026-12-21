package com.audiobrowser.player

import androidx.media3.common.TrackSelectionParameters
import androidx.media3.exoplayer.ExoPlayer
import com.audiobrowser.model.AudioOffloadOptions
import com.audiobrowser.model.PlayerSetupOptions
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.mockito.Mockito.mock
import org.mockito.Mockito.never
import org.mockito.Mockito.times
import org.mockito.Mockito.verify
import org.mockito.Mockito.`when`

class PlayerEngineFactoryTest {

  @Test
  fun `maps the buffer fields and converts to Int millis`() {
    val config =
      bufferConfig(
        PlayerSetupOptions(
          minBufferMs = 1000.0,
          maxBufferMs = 5000.0,
          playBufferMs = 1500.0,
          backBufferMs = 2000.0,
          rebufferBufferMs = 3000.0,
        )
      )
    assertEquals(1000, config.minBufferMs)
    assertEquals(5000, config.maxBufferMs)
    assertEquals(1500, config.bufferForPlaybackMs)
    assertEquals(3000, config.bufferForPlaybackAfterRebufferMs)
    assertEquals(2000, config.backBufferMs)
  }

  @Test
  fun `automatic rebuffer falls back to playBuffer`() {
    val config = bufferConfig(PlayerSetupOptions(playBufferMs = 1500.0, rebufferBufferMs = null))
    assertEquals(1500, config.bufferForPlaybackAfterRebufferMs)
  }

  @Test
  fun `audioOffloadPreferences enables offload when configured and untapped and disables while tapped`() {
    val offload =
      AudioOffloadOptions(gaplessSupportRequired = true, rateChangeSupportRequired = false)

    val enabled = audioOffloadPreferences(offload, tapped = false)
    assertEquals(
      TrackSelectionParameters.AudioOffloadPreferences.AUDIO_OFFLOAD_MODE_ENABLED,
      enabled.audioOffloadMode,
    )
    assertTrue(enabled.isGaplessSupportRequired)
    assertFalse(enabled.isSpeedChangeSupportRequired)

    val tapped = audioOffloadPreferences(offload, tapped = true)
    assertEquals(TrackSelectionParameters.AudioOffloadPreferences.DEFAULT, tapped)
    assertEquals(
      TrackSelectionParameters.AudioOffloadPreferences.AUDIO_OFFLOAD_MODE_DISABLED,
      tapped.audioOffloadMode,
    )

    assertEquals(
      TrackSelectionParameters.AudioOffloadPreferences.DEFAULT,
      audioOffloadPreferences(offload = null, tapped = false),
    )
    assertEquals(
      TrackSelectionParameters.AudioOffloadPreferences.DEFAULT,
      audioOffloadPreferences(offload = null, tapped = true),
    )
  }

  @Test
  fun `setAudioOffload toggles trackSelectionParameters on demand change and skips no-op writes`() {
    val offload =
      AudioOffloadOptions(gaplessSupportRequired = false, rateChangeSupportRequired = true)
    val exoPlayer = mock(ExoPlayer::class.java)
    var currentParams = TrackSelectionParameters.DEFAULT
    `when`(exoPlayer.trackSelectionParameters).thenAnswer { currentParams }
    `when`(exoPlayer.setTrackSelectionParameters(org.mockito.ArgumentMatchers.any())).thenAnswer {
      currentParams = it.getArgument(0)
      Unit
    }

    setAudioOffload(exoPlayer, offload = null, tapped = true)
    verify(exoPlayer, never()).setTrackSelectionParameters(org.mockito.ArgumentMatchers.any())

    setAudioOffload(exoPlayer, offload = offload, tapped = false)
    setAudioOffload(exoPlayer, offload = offload, tapped = false)
    verify(exoPlayer, times(1)).setTrackSelectionParameters(org.mockito.ArgumentMatchers.any())
    assertEquals(
      TrackSelectionParameters.AudioOffloadPreferences.AUDIO_OFFLOAD_MODE_ENABLED,
      currentParams.audioOffloadPreferences.audioOffloadMode,
    )
    assertFalse(currentParams.audioOffloadPreferences.isGaplessSupportRequired)
    assertTrue(currentParams.audioOffloadPreferences.isSpeedChangeSupportRequired)

    setAudioOffload(exoPlayer, offload = offload, tapped = true)
    assertEquals(
      TrackSelectionParameters.AudioOffloadPreferences.AUDIO_OFFLOAD_MODE_DISABLED,
      currentParams.audioOffloadPreferences.audioOffloadMode,
    )

    setAudioOffload(exoPlayer, offload = offload, tapped = false)
    assertEquals(
      TrackSelectionParameters.AudioOffloadPreferences.AUDIO_OFFLOAD_MODE_ENABLED,
      currentParams.audioOffloadPreferences.audioOffloadMode,
    )
    assertFalse(currentParams.audioOffloadPreferences.isGaplessSupportRequired)
    assertTrue(currentParams.audioOffloadPreferences.isSpeedChangeSupportRequired)
  }
}
