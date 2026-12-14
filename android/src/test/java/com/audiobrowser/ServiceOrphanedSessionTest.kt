package com.audiobrowser

import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.session.MediaSession
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment

@RunWith(RobolectricTestRunner::class)
class ServiceOrphanedSessionTest {

  @Test
  fun `a service created while an earlier one was never destroyed builds its session`() {
    buildService()

    val later = buildService()

    later.get().session
    later.destroy()
  }

  @Test
  fun `a service created while an earlier one was never destroyed tears the earlier one down`() {
    val earlier = buildService().get()

    val later = buildService()

    assertTrue(earlier.player.exoPlayer.isReleased)
    assertTrue(runCatching { earlier.session }.isFailure)
    later.destroy()
  }

  @Test
  fun `an onCreate that throws after creating the player destroys it and rethrows`() {
    val application = RuntimeEnvironment.getApplication()
    // Holds the default session id, so the service's own session build throws.
    val foreign = MediaSession.Builder(application, ExoPlayer.Builder(application).build()).build()
    val failed = serviceController()

    assertTrue(runCatching { failed.create() }.isFailure)

    assertTrue(failed.get().player.exoPlayer.isReleased)
    foreign.release()
    buildService().destroy()
  }
}
