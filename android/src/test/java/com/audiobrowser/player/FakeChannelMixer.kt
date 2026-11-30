package com.audiobrowser.player

import androidx.annotation.OptIn
import androidx.media3.common.audio.BaseAudioProcessor
import androidx.media3.common.util.UnstableApi
import com.margelo.nitro.audiobrowser.ChannelMode
import java.nio.ByteBuffer

/** Records the mode the Player gives it. Inactive in the sink, so no audio reaches it. */
@OptIn(UnstableApi::class)
internal class FakeChannelMixer : BaseAudioProcessor(), ChannelMixer {
  override var mode: ChannelMode = ChannelMode.STEREO

  override fun queueInput(inputBuffer: ByteBuffer) = error("inactive: no audio reaches it")
}
