package com.audiobrowser.player

import androidx.media3.common.TrackSelectionParameters.AudioOffloadPreferences
import androidx.media3.common.TrackSelectionParameters.AudioOffloadPreferences.AUDIO_OFFLOAD_MODE_DISABLED
import androidx.media3.common.TrackSelectionParameters.AudioOffloadPreferences.AUDIO_OFFLOAD_MODE_ENABLED
import com.audiobrowser.model.AudioOffloadOptions
import com.audiobrowser.model.PlayerSetupOptions
import com.margelo.nitro.audiobrowser.ChannelMode
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment

/** Offload skips the audio processors, so a Channel Mode other than stereo turns it off. */
@RunWith(RobolectricTestRunner::class)
class PlayerChannelModeOffloadTest {
  private val player =
    Player(RuntimeEnvironment.getApplication(), createChannelMixer = ::FakeChannelMixer)

  // Not the defaults, so a match proves they are the setup's own.
  private val offload =
    AudioOffloadOptions(gaplessSupportRequired = false, rateChangeSupportRequired = false)

  private val offloadPreferences: AudioOffloadPreferences
    get() = player.exoPlayer.trackSelectionParameters.audioOffloadPreferences

  @After fun release() = player.destroy()

  /** @canon spec-channel-mode-turns-android-audio-offload-off */
  @Test
  fun `a non-stereo mode turns offload off`() {
    player.setup(PlayerSetupOptions(audioOffload = offload))

    player.channelMode = ChannelMode.LEFT

    assertEquals(AUDIO_OFFLOAD_MODE_DISABLED, offloadPreferences.audioOffloadMode)
  }

  /** @canon spec-channel-mode-turns-android-audio-offload-off */
  @Test
  fun `stereo brings back the offload preferences from setup`() {
    player.setup(PlayerSetupOptions(audioOffload = offload))

    player.channelMode = ChannelMode.RIGHT
    player.channelMode = ChannelMode.STEREO

    assertEquals(AUDIO_OFFLOAD_MODE_ENABLED, offloadPreferences.audioOffloadMode)
    assertFalse(offloadPreferences.isGaplessSupportRequired)
    assertFalse(offloadPreferences.isSpeedChangeSupportRequired)
  }

  /** @canon spec-channel-mode-turns-android-audio-offload-off */
  @Test
  fun `without offload in setup, no mode turns it on`() {
    player.setup(PlayerSetupOptions())

    for (mode in listOf(ChannelMode.LEFT, ChannelMode.STEREO, ChannelMode.RIGHT)) {
      player.channelMode = mode
      assertEquals(AUDIO_OFFLOAD_MODE_DISABLED, offloadPreferences.audioOffloadMode)
    }
  }

  /** @canon spec-channel-mode-turns-android-audio-offload-off */
  @Test
  fun `a rebuilt engine keeps offload off in a non-stereo mode`() {
    player.setup(PlayerSetupOptions(audioOffload = offload))
    player.channelMode = ChannelMode.LEFT

    player.setup(PlayerSetupOptions(audioOffload = offload, maxBuffer = 120_000.0))

    assertEquals(AUDIO_OFFLOAD_MODE_DISABLED, offloadPreferences.audioOffloadMode)
  }

  /** @canon spec-channel-mode-turns-android-audio-offload-off */
  @Test
  fun `an engine first built in a non-stereo mode starts with offload off`() {
    player.channelMode = ChannelMode.LEFT

    player.setup(PlayerSetupOptions(audioOffload = offload))

    assertEquals(AUDIO_OFFLOAD_MODE_DISABLED, offloadPreferences.audioOffloadMode)
  }
}
