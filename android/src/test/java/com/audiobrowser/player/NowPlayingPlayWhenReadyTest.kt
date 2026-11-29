package com.audiobrowser.player

import android.content.Context
import android.media.AudioManager
import android.os.Looper
import androidx.media3.common.C
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player as MediaPlayer
import com.audiobrowser.TestFixtures
import com.audiobrowser.TestFixtures.endlessRetry
import com.audiobrowser.goOnline
import com.audiobrowser.loopbackServerSocket
import com.audiobrowser.model.PlayerSetupOptions
import com.audiobrowser.model.RetryPolicy
import com.audiobrowser.silentWavUri
import com.audiobrowser.util.JsPromise
import com.audiobrowser.util.TrackFactory
import com.margelo.nitro.audiobrowser.FormatNowPlayingParams
import com.margelo.nitro.audiobrowser.Func_std__shared_ptr_Promise_NowPlayingUpdate___FormatNowPlayingParams
import com.margelo.nitro.audiobrowser.NowPlayingUpdate
import com.margelo.nitro.audiobrowser.PlaybackState
import java.io.IOException
import java.time.Duration
import java.util.concurrent.atomic.AtomicInteger
import kotlin.concurrent.thread
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowSystemClock

// SDK 28 and the disabled audio track as in PlayerRetryTest.
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [28])
class NowPlayingPlayWhenReadyTest {

  @get:Rule val folder = TemporaryFolder()

  private val context = RuntimeEnvironment.getApplication()
  private val seen = mutableListOf<FormatNowPlayingParams>()
  private val player = Player(context)

  @Before
  fun setUp() {
    goOnline(context)
    setupFormatter()
    player.exoPlayer.trackSelectionParameters =
      player.exoPlayer.trackSelectionParameters
        .buildUpon()
        .setTrackTypeDisabled(C.TRACK_TYPE_AUDIO, true)
        .build()
  }

  @After fun release() = player.destroy()

  /** @canon spec-the-formatter-reruns-when-play-when-ready-changes */
  @Test
  fun `playing during a paused load re-runs the formatter with playWhenReady true`() {
    loopbackServerSocket().use { silent ->
      val url = "http://127.0.0.1:${silent.localPort}/stream.mp3"
      player.load(TestFixtures.track("Station", src = url))
      idleUntil("loading or buffering") {
        player.playbackState == PlaybackState.LOADING ||
          player.playbackState == PlaybackState.BUFFERING
      }
      assertFalse(player.playWhenReady)
      val stateBefore = player.playbackState
      assertEquals(false, seen.last().playWhenReady)
      val rendersBefore = seen.size

      player.play()
      shadowOf(Looper.getMainLooper()).idle()

      assertEquals(stateBefore, player.playbackState)
      assertTrue(seen.drop(rendersBefore).any { it.playWhenReady && it.state == stateBefore })
    }
  }

  /** @canon spec-the-formatter-reruns-when-play-when-ready-changes */
  @Test
  fun `pausing in error re-runs the formatter with playWhenReady false`() =
    assertPlayWhenReadyDropInError {
      player.pause()
    }

  @Test
  fun `an external playWhenReady drop in error re-runs the formatter`() =
    assertPlayWhenReadyDropInError {
      player.exoPlayer.playWhenReady = false
    }

  @Test
  fun `stopping while playing never renders stopped with playWhenReady true`() {
    val src = folder.silentWavUri(Duration.ofMinutes(1))
    player.exoPlayer.setMediaItems(
      listOf(TrackFactory.toMedia3(TestFixtures.track("Station", src = src)))
    )
    player.exoPlayer.prepare()
    player.play()
    idleUntil("playing") { player.playbackState == PlaybackState.PLAYING }
    val rendersBefore = seen.size

    player.stop()
    shadowOf(Looper.getMainLooper()).idle()

    val stopped = seen.drop(rendersBefore).filter { it.state == PlaybackState.STOPPED }
    assertEquals(PlaybackState.STOPPED, player.playbackState)
    assertTrue(stopped.isNotEmpty())
    assertTrue(stopped.all { !it.playWhenReady })
  }

  @Test
  fun `ending while playing renders ENDED once with playWhenReady false`() {
    val src = folder.silentWavUri(Duration.ofMillis(500))
    player.exoPlayer.setMediaItems(
      listOf(TrackFactory.toMedia3(TestFixtures.track("Station", src = src)))
    )
    player.exoPlayer.prepare()
    player.play()
    idleUntil("playing") { player.playbackState == PlaybackState.PLAYING }
    val rendersBefore = seen.size

    idleUntil("ended") { player.playbackState == PlaybackState.ENDED }
    shadowOf(Looper.getMainLooper()).idle()

    val ended = seen.drop(rendersBefore).filter { it.state == PlaybackState.ENDED }
    assertEquals(1, ended.size)
    assertFalse(ended.single().playWhenReady)
  }

  @Test
  fun `transient focus loss during a retry wait re-runs the formatter and gain restores it`() {
    holdIdleEngine {
      val stateWhileWaiting = player.playbackState
      val rendersBeforeLoss = seen.size

      focusListener().onAudioFocusChange(AudioManager.AUDIOFOCUS_LOSS_TRANSIENT)
      shadowOf(Looper.getMainLooper()).idle()

      assertEquals(stateWhileWaiting, player.playbackState)
      assertFalse(player.shouldPlayWhenReady)
      assertTrue(
        seen.drop(rendersBeforeLoss).any { !it.playWhenReady && it.state == stateWhileWaiting }
      )

      val rendersBeforeGain = seen.size
      focusListener().onAudioFocusChange(AudioManager.AUDIOFOCUS_GAIN)
      shadowOf(Looper.getMainLooper()).idle()

      assertEquals(stateWhileWaiting, player.playbackState)
      assertTrue(player.shouldPlayWhenReady)
      assertTrue(
        seen.drop(rendersBeforeGain).any { it.playWhenReady && it.state == stateWhileWaiting }
      )
    }
  }

  private fun setupFormatter(retryPolicy: RetryPolicy = RetryPolicy.Default) {
    player.setup(
      PlayerSetupOptions(
        retryPolicy = retryPolicy,
        nowPlayingMetadataFormatter =
          Func_std__shared_ptr_Promise_NowPlayingUpdate___FormatNowPlayingParams {
            seen.add(it)
            JsPromise<NowPlayingUpdate>()
              .apply { resolve(NowPlayingUpdate(null, null, null)) }
              .promise
          },
      )
    )
  }

  private fun assertPlayWhenReadyDropInError(drop: () -> Unit) {
    loopbackServerSocket().use { silent ->
      val url = "http://127.0.0.1:${silent.localPort}/stream.mp3"
      player.load(TestFixtures.track("Station", src = url))
      player.play()
      shadowOf(Looper.getMainLooper()).idle()
      player.playerListener.surface(
        PlaybackException("failed", null, PlaybackException.ERROR_CODE_IO_UNSPECIFIED)
      )
      shadowOf(Looper.getMainLooper()).idle()
      assertEquals(PlaybackState.ERROR, player.playbackState)
      assertTrue(player.playWhenReady)
      val rendersBefore = seen.size

      drop()
      shadowOf(Looper.getMainLooper()).idle()

      assertEquals(PlaybackState.ERROR, player.playbackState)
      assertFalse(player.playWhenReady)
      assertTrue(
        seen.drop(rendersBefore).any { !it.playWhenReady && it.state == PlaybackState.ERROR }
      )
    }
  }

  private fun holdIdleEngine(block: () -> Unit) {
    setupFormatter(retryPolicy = endlessRetry)
    loopbackServerSocket().use { server ->
      val connections = AtomicInteger()
      thread(isDaemon = true) {
        while (!server.isClosed) {
          try {
            server.accept().close()
            connections.incrementAndGet()
          } catch (_: IOException) {
            return@thread
          }
        }
      }
      player.load(TestFixtures.track("Station", src = "http://127.0.0.1:${server.localPort}/live"))
      player.play()
      idleUntil("the loop holding the idle engine") {
        player.retryLoop!!.reconnecting && player.exoPlayer.playbackState == MediaPlayer.STATE_IDLE
      }
      block()
    }
  }

  private fun focusListener() =
    shadowOf(context.getSystemService(Context.AUDIO_SERVICE) as AudioManager)
      .lastAudioFocusRequest
      .listener

  private fun idleUntil(what: String, condition: () -> Boolean) {
    val deadline = System.currentTimeMillis() + 5_000
    while (!condition()) {
      if (System.currentTimeMillis() > deadline)
        fail("timed out waiting for $what: ${player.playbackState}")
      ShadowSystemClock.advanceBy(Duration.ofMillis(100))
      Thread.sleep(10)
      shadowOf(Looper.getMainLooper()).idle()
    }
  }
}
