package com.audiobrowser.player

import android.os.Looper
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player as MediaPlayer
import com.audiobrowser.Callbacks
import com.audiobrowser.TestFixtures
import com.audiobrowser.loopbackServerSocket
import com.audiobrowser.model.PlayerSetupOptions
import com.audiobrowser.model.RetryPolicy
import com.audiobrowser.remote.FakeReceiver
import com.audiobrowser.remote.FakeRemote
import com.audiobrowser.remote.RemoteSwitchingPlayer
import com.audiobrowser.util.TrackFactory
import com.margelo.nitro.audiobrowser.ChannelMode
import com.margelo.nitro.audiobrowser.Playback
import com.margelo.nitro.audiobrowser.PlaybackState
import com.margelo.nitro.audiobrowser.RemoteOutputsOptions
import java.net.UnknownHostException
import java.time.Duration
import kotlin.coroutines.EmptyCoroutineContext
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.mockito.ArgumentMatchers.any
import org.mockito.Mockito.doAnswer
import org.mockito.Mockito.mock
import org.mockito.Mockito.mockingDetails
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [28])
class PlayerCastTest {
  private val looper = Looper.getMainLooper()
  private val remote = FakeRemote(looper)
  private val player =
    Player(
      RuntimeEnvironment.getApplication(),
      castRemote = { _, _ -> remote },
      sonosRemote = { _, _ -> FakeRemote(looper) },
      remoteResolveContext = EmptyCoroutineContext,
      createChannelMixer = { FakeChannelMixer().also { mixers.add(it) } },
    )
  private val mixers = mutableListOf<FakeChannelMixer>()
  private val receiver: FakeReceiver
    get() = remote.player

  private val callbacks = mock(Callbacks::class.java)

  /** Takes the phone's connection and answers nothing: the phone's loads neither play nor fail. */
  private val silent = loopbackServerSocket()

  @Before
  fun cast() {
    player.setup(
      PlayerSetupOptions(
        retryPolicy = RetryPolicy.Infinite(),
        remoteOutputs =
          RemoteOutputsOptions(cast = true, castReceiverApplicationId = null, sonos = null),
      )
    )
    player.setCallbacks(callbacks)
    player.sessionPlayer.setMediaItems(
      listOf(
        TrackFactory.toMedia3(
          TestFixtures.track(title = "a", src = "http://127.0.0.1:${silent.localPort}/a.mp3")
        )
      )
    )
    player.playWhenReady = true
    remote.startSession()
    idleExpecting("remote") { !player.localEngine.isActive }
    player.sessionPlayer.prepare()
    idleExpecting("the item on the receiver") { receiver.loads.isNotEmpty() }
  }

  @After
  fun release() {
    player.destroy()
    silent.close()
  }

  /** @canon spec-a-remote-output-plays-the-source-unchanged */
  @Test
  fun `a remote output keeps the Channel Mode and the phone applies it on return`() {
    player.channelMode = ChannelMode.LEFT

    assertEquals(ChannelMode.LEFT, player.channelMode)
    remote.endSession()
    idleExpecting("local") { player.localEngine.isActive }

    assertEquals(ChannelMode.LEFT, player.channelMode)
    assertEquals(ChannelMode.LEFT, mixers.last().mode)
  }

  @Test
  fun `a controller's next at the queue's end on a stopped receiver loads nothing`() {
    player.stop()
    idle()
    val loads = receiver.loads.size

    player.forwardingPlayer.seekToNext()
    idle()

    assertEquals(loads, receiver.loads.size)
  }

  @Test
  fun `a controller's previous that restarts the item on a stopped receiver loads nothing`() {
    player.stop()
    idle()
    val loads = receiver.loads.size

    player.forwardingPlayer.seekToPrevious()
    idle()

    assertEquals(loads, receiver.loads.size)
  }

  @Test
  fun `the receiver taking over is a fresh connect, not a stall`() {
    remote.endSession()
    idleExpecting("local") { player.localEngine.isActive }
    player.setPlaybackState(PlaybackState.PLAYING)
    val stalls = mutableListOf<Boolean>()
    doAnswer { stalls.add(player.isStalled) }
      .`when`(callbacks)
      .onPlaybackChanged(any() ?: Playback(PlaybackState.NONE, null))

    remote.startSession()
    idleExpecting("the receiver playing") { player.playbackState == PlaybackState.PLAYING }

    assertTrue(stalls.isNotEmpty())
    assertEquals(emptyList<Boolean>(), stalls.filter { it })
  }

  @Test
  fun `the phone taking back over is a fresh connect, not a stall`() {
    receiver.readiness = MediaPlayer.STATE_READY
    receiver.update()
    idleExpecting("the receiver playing") { player.playbackState == PlaybackState.PLAYING }
    val stalls = mutableListOf<Boolean>()
    doAnswer { stalls.add(player.isStalled) }
      .`when`(callbacks)
      .onPlaybackChanged(any() ?: Playback(PlaybackState.NONE, null))

    remote.endSession()
    idleExpecting("the phone buffering") {
      player.localEngine.isActive && player.playbackState == PlaybackState.BUFFERING
    }

    assertEquals(emptyList<Boolean>(), stalls.filter { it })
  }

  @Test
  fun `a receiver falling behind the live window is a remote error, not a local restart`() {
    remote.fail(PlaybackException.ERROR_CODE_BEHIND_LIVE_WINDOW)
    idle()

    assertEquals(PlaybackState.ERROR, player.playbackState)
    assertTrue(calls("onPlaybackError").isNotEmpty())
    assertEquals(MediaPlayer.STATE_IDLE, player.exoPlayer.playbackState)
  }

  @Test
  fun `a receiver failing to play is an error, not a local restart`() {
    remote.fail()
    idle()

    assertEquals(PlaybackState.ERROR, player.playbackState)
    assertTrue(calls("onPlaybackError").isNotEmpty())
    assertEquals(MediaPlayer.STATE_IDLE, player.exoPlayer.playbackState)
  }

  @Test
  fun `stopping a cast after the receiver failed plays on the phone`() {
    remote.fail()
    idle()
    assertEquals(PlaybackState.ERROR, player.playbackState)

    remote.endSession()

    idleExpecting("the phone playing") { player.exoPlayer.playbackState != MediaPlayer.STATE_IDLE }
    assertTrue(player.exoPlayer.playWhenReady)
    assertNotEquals(PlaybackState.ERROR, player.playbackState)
  }

  @Test
  fun `a new queue while remote plays its start item on the receiver`() {
    player.setQueue(
      arrayOf(
        TestFixtures.track(title = "b", src = "https://s/b.mp3"),
        TestFixtures.track(title = "c", src = "https://s/c.mp3"),
      ),
      startIndex = 1,
    )
    idleExpecting("the start item on the receiver") { receiver.loads.size == 2 }

    assertEquals("https://s/c.mp3", receiver.loads.last().item.localConfiguration?.uri.toString())
    assertEquals(1, player.currentIndex)
  }

  @Test
  fun `the volume moves the receiver's volume, not the local one`() {
    player.volume = 0.5f
    idle()

    assertEquals(FakeReceiver.MAX_VOLUME / 2, receiver.volume)
    assertEquals(1f, player.exoPlayer.volume)
    assertEquals(0.5f, player.volume)
  }

  @Test
  fun `the sleep timer pauses the receiver without fading its volume`() {
    player.sleepTimer.setAfter(seconds = 2.0, fadeDuration = 2.0)
    shadowOf(looper).idleFor(Duration.ofSeconds(3))

    assertFalse(receiver.playWhenReady)
    // The receiver's starting volume: the fade never touched it.
    assertEquals(10, receiver.volume)
  }

  @Test
  fun `the end-of-track sleep pauses when the receiver ends a track short of its duration`() {
    player.setQueue(
      arrayOf(
        TestFixtures.track(title = "b", src = "https://s/b.mp3"),
        TestFixtures.track(title = "c", src = "https://s/c.mp3"),
      )
    )
    idleExpecting("the first item on the receiver") { receiver.loads.size == 2 }
    receiver.durationMs = 180_000
    receiver.positionMs = 179_000
    receiver.update()
    idle()
    player.sleepTimer.setEndOfTrack()

    remote.end()
    idleExpecting("the next item on the receiver") { receiver.loads.size == 3 }

    assertTrue(player.sleepTimer.get().isFirst)
    assertFalse(receiver.loads.last().autoplay)
  }

  @Test
  fun `a connection that fails before the hand-back is heard is retried, not an error`() {
    // The only failure report is the one the listener below makes.
    player.load(TestFixtures.track(title = "b", src = "http://127.0.0.1:${silent.localPort}/a"))
    idleExpecting("the track on the receiver") { receiver.loads.size == 2 }
    // The playback thread can fail an offline load before the main thread hears of the
    // hand-back that prepared it. Robolectric starts offline.
    player.exoPlayer.addListener(
      object : MediaPlayer.Listener {
        override fun onPlaybackStateChanged(playbackState: Int) {
          if (playbackState != MediaPlayer.STATE_BUFFERING) return
          player.exoPlayer.removeListener(this)
          player.onLoadFailure(UnknownHostException(), inPlace = false)
        }
      }
    )

    remote.endSession()
    idle()
    player.playerListener.onPlayerError(
      PlaybackException("offline", null, PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_FAILED)
    )
    idle()

    assertNotEquals(PlaybackState.ERROR, player.playbackState)
    assertEquals(true, player.getPlayback().error?.retrying)
    assertTrue("the loop holds the engine to reconnect it", player.retryLoop!!.reconnecting)
  }

  private fun calls(name: String) =
    mockingDetails(callbacks).invocations.filter { it.method.name == name }

  private fun idle() = shadowOf(looper).idle()

  private fun idleExpecting(what: String, condition: () -> Boolean) {
    idle()
    if (!condition()) fail("not $what\n${state()}")
  }

  private fun state(): String {
    val events =
      mockingDetails(callbacks).invocations.toList().takeLast(20).joinToString("\n  ") {
        "${it.method.name}(${it.arguments.joinToString().take(160)})"
      }
    return """
      |state=${player.playbackState} route=${(player.sessionPlayer as? RemoteSwitchingPlayer)?.routeDescription}
      |phone: active=${player.localEngine.isActive} state=${player.exoPlayer.playbackState} playWhenReady=${player.exoPlayer.playWhenReady} items=${player.exoPlayer.mediaItemCount} error=${player.exoPlayer.playerError?.errorCodeName}
      |retry: reconnecting=${player.retryLoop?.reconnecting}
      |last callbacks:
      |  $events
    """
      .trimMargin()
  }
}
