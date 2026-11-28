package com.audiobrowser.player

import android.os.Looper
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.Player as MediaPlayer
import com.audiobrowser.Callbacks
import com.audiobrowser.TestFixtures
import com.audiobrowser.goOnline
import com.audiobrowser.liveHlsUri
import com.audiobrowser.loopbackServerSocket
import com.audiobrowser.model.PlayerSetupOptions
import com.audiobrowser.model.RetryPolicy
import com.audiobrowser.refusedUrl
import com.audiobrowser.silentMp3Bytes
import com.audiobrowser.silentWavUri
import com.audiobrowser.util.TrackFactory
import com.margelo.nitro.audiobrowser.PlaybackState
import com.margelo.nitro.audiobrowser.Track
import com.margelo.nitro.audiobrowser.TrackRequest
import java.io.IOException
import java.net.ServerSocket
import java.time.Duration
import kotlin.concurrent.thread
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.mockito.Mockito.RETURNS_DEFAULTS
import org.mockito.Mockito.mock
import org.mockito.stubbing.Answer
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowSystemClock

/** A skip to the playing item, from the app or a controller's pick of it, as iOS does it. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [28])
class SkipInPlaceTest {

  @get:Rule val folder = TemporaryFolder()

  private val context = RuntimeEnvironment.getApplication()
  private val player = Player(context)

  /** The engine's state changes and seeks, from when the test starts watching. */
  private val engineEvents = mutableListOf<String>()

  private var server: ServerSocket? = null

  @After
  fun release() {
    player.destroy()
    server?.close()
  }

  /** An ICY-like stream: a minute of MP3 sent without a length, the connection held open. */
  private fun streamWithoutLength(): String {
    val server = loopbackServerSocket().also { server = it }
    thread(isDaemon = true) {
      while (!server.isClosed) {
        val socket =
          try {
            server.accept()
          } catch (_: IOException) {
            return@thread
          }
        thread(isDaemon = true) {
          socket.use {
            val request = it.getInputStream().bufferedReader()
            while (!request.readLine().isNullOrEmpty()) Unit
            it.getOutputStream().run {
              write("HTTP/1.1 200 OK\r\nContent-Type: audio/mpeg\r\n\r\n".toByteArray())
              write(silentMp3Bytes(Duration.ofMinutes(1)))
              flush()
            }
            while (!server.isClosed) Thread.sleep(10)
          }
        }
      }
    }
    return "http://127.0.0.1:${server.localPort}/stream.mp3"
  }

  @Test
  fun `a skip to the playing live item leaves it playing`() {
    playUntilReady(folder.liveHlsUri(segments = 6))

    player.skipTo(0)
    shadowOf(Looper.getMainLooper()).idle()

    assertEquals(emptyList<String>(), engineEvents)
  }

  @Test
  fun `a skip to the playing stream without a length leaves it playing`() {
    playUntilReady(streamWithoutLength())

    player.skipTo(0)
    shadowOf(Looper.getMainLooper()).idle()

    assertEquals(emptyList<String>(), engineEvents)
  }

  @Test
  fun `a skip to the playing live item behind its edge rejoins it`() {
    playUntilReady(folder.liveHlsUri(segments = 6))
    player.exoPlayer.seekTo(0)
    idleUntil("ready behind the edge") { player.exoPlayer.playbackState == MediaPlayer.STATE_READY }
    engineEvents.clear()

    player.skipTo(0)
    shadowOf(Looper.getMainLooper()).idle()

    assertTrue("seek" in engineEvents)
  }

  @Test
  fun `a playing live item given a buffering state doesn't skip in place`() {
    playUntilReady(folder.liveHlsUri(segments = 6))

    assertFalse(player.sessionPlayer.skipsInPlace(0, MediaPlayer.STATE_BUFFERING))
  }

  @Test
  fun `a stream without a length reads as live and unseekable`() {
    playUntilReady(streamWithoutLength())

    assertTrue(player.isCurrentItemLive)
    assertFalse(player.exoPlayer.isCurrentMediaItemSeekable)
  }

  @Test
  fun `a seek to the live edge of a live stream the track doesn't declare live does nothing`() {
    playUntilReady(streamWithoutLength())

    player.seekToLiveEdge()
    shadowOf(Looper.getMainLooper()).idle()

    assertEquals(emptyList<String>(), engineEvents)
  }

  @Test
  fun `a skip to the paused live item rejoins its live edge`() {
    playUntilReady(folder.liveHlsUri(segments = 6))
    player.pause()
    shadowOf(Looper.getMainLooper()).idle()
    assertEquals(MediaPlayer.STATE_READY, player.exoPlayer.playbackState)

    player.skipTo(0)
    shadowOf(Looper.getMainLooper()).idle()

    assertTrue("seek" in engineEvents)
  }

  @Test
  fun `a skip to the failed item loads it again`() {
    play(refusedUrl(), RetryPolicy.Limited(maxRetries = 0))
    idleUntil("the load to fail") { player.exoPlayer.playerError != null }
    watchEngine()

    player.skipTo(0)
    shadowOf(Looper.getMainLooper()).idle()

    assertTrue("state ${MediaPlayer.STATE_BUFFERING}" in engineEvents)
  }

  /** @canon spec-a-pick-in-error-loads-the-picked-item */
  @Test
  fun `a controller's pick of a queue item after a failed load loads it`() {
    play(refusedUrl(), RetryPolicy.Limited(maxRetries = 0))
    idleUntil("the load to fail", stepMs = 10) { player.exoPlayer.playerError != null }
    watchEngine()

    // What Media3 runs for a car's skipToQueueItem.
    player.forwardingPlayer.seekToDefaultPosition(1)
    shadowOf(Looper.getMainLooper()).idle()

    assertEquals(1, player.exoPlayer.currentMediaItemIndex)
    assertTrue("state ${MediaPlayer.STATE_BUFFERING}" in engineEvents)
  }

  /** @canon spec-a-controllers-next-after-a-failed-load-loads-the-next-item */
  @Test
  fun `a controller's skip to the next item after a failed load loads it, the session not kept alive`() {
    play(refusedUrl(), RetryPolicy.Limited(maxRetries = 0), keepSessionAliveOnError = false)
    idleUntil("the load to fail", stepMs = 10) { player.exoPlayer.playerError != null }
    watchEngine()

    // What Media3 runs for a car's skipToNext.
    player.forwardingPlayer.seekToNext()
    shadowOf(Looper.getMainLooper()).idle()

    assertEquals(1, player.exoPlayer.currentMediaItemIndex)
    assertTrue("state ${MediaPlayer.STATE_BUFFERING}" in engineEvents)
  }

  @Test
  fun `a controller's skip to the next item after a stop loads it paused`() {
    playUntilReady(folder.silentWavUri(Duration.ofMinutes(1)))
    player.stop()
    shadowOf(Looper.getMainLooper()).idle()
    engineEvents.clear()

    player.forwardingPlayer.seekToNext()
    shadowOf(Looper.getMainLooper()).idle()

    assertEquals(1, player.exoPlayer.currentMediaItemIndex)
    assertTrue("state ${MediaPlayer.STATE_BUFFERING}" in engineEvents)
    assertFalse(player.exoPlayer.playWhenReady)
  }

  @Test
  fun `a next at the queue's end on a stopped player loads nothing, on demand or live`() {
    val onDemand = folder.silentWavUri(Duration.ofMinutes(1))
    val live = folder.liveHlsUri(segments = 6)
    val controllerNext = { player.forwardingPlayer.seekToNext() }
    val appNext = { player.next() }
    val cases =
      listOf(
        Triple("a controller's on demand", onDemand, controllerNext),
        Triple("a controller's live", live, controllerNext),
        Triple("the app's on demand", onDemand, appNext),
        Triple("the app's live", live, appNext),
      )
    player.setup(PlayerSetupOptions())
    for ((name, src, next) in cases) {
      playOnlyUntilReady(src)
      player.stop()
      shadowOf(Looper.getMainLooper()).idle()
      engineEvents.clear()
      val generation = player.playGeneration

      next()
      shadowOf(Looper.getMainLooper()).idle()

      assertEquals(name, MediaPlayer.STATE_IDLE, player.exoPlayer.playbackState)
      assertFalse(name, "state ${MediaPlayer.STATE_BUFFERING}" in engineEvents)
      assertEquals(name, generation, player.playGeneration)
    }
  }

  @Test
  fun `a controller's previous that restarts the item on a stopped player loads nothing`() {
    val wav = folder.silentWavUri(Duration.ofMinutes(1))
    player.setup(PlayerSetupOptions())
    playOnlyUntilReady(wav, wav, startIndex = 1)
    player.exoPlayer.seekTo(30_000)
    idleUntil("ready at 30 s") { player.exoPlayer.playbackState == MediaPlayer.STATE_READY }
    player.stop()
    shadowOf(Looper.getMainLooper()).idle()
    engineEvents.clear()
    val generation = player.playGeneration

    player.forwardingPlayer.seekToPrevious()
    shadowOf(Looper.getMainLooper()).idle()

    assertEquals(generation, player.playGeneration)
    assertEquals(1, player.exoPlayer.currentMediaItemIndex)
    assertTrue(player.exoPlayer.currentPosition < 1_000)
    assertEquals(MediaPlayer.STATE_IDLE, player.exoPlayer.playbackState)
    assertFalse("state ${MediaPlayer.STATE_BUFFERING}" in engineEvents)
  }

  @Test
  fun `a controller's previous that restarts an item a failed load parked loads it again`() {
    play(refusedUrl(), RetryPolicy.Limited(maxRetries = 0))
    idleUntil("the load to fail", stepMs = 10) { player.exoPlayer.playerError != null }
    watchEngine()

    player.forwardingPlayer.seekToPrevious()
    shadowOf(Looper.getMainLooper()).idle()

    assertEquals(0, player.exoPlayer.currentMediaItemIndex)
    assertTrue("state ${MediaPlayer.STATE_BUFFERING}" in engineEvents)
  }

  @Test
  fun `a controller's previous that restarts an item a failed load parked loads it again, the session not kept alive`() {
    play(refusedUrl(), RetryPolicy.Limited(maxRetries = 0), keepSessionAliveOnError = false)
    idleUntil("the load to fail", stepMs = 10) { player.exoPlayer.playerError != null }
    watchEngine()

    player.forwardingPlayer.seekToPrevious()
    shadowOf(Looper.getMainLooper()).idle()

    assertTrue("state ${MediaPlayer.STATE_BUFFERING}" in engineEvents)
  }

  @Test
  fun `a controller's next at the queue's end on an item a failed load parked loads it again`() {
    goOnline(context)
    player.setup(PlayerSetupOptions(retryPolicy = RetryPolicy.Limited(maxRetries = 0)))
    player.setQueue(arrayOf(TestFixtures.track(title = "0", src = refusedUrl())))
    player.play()
    idleUntil("the load to fail", stepMs = 10) { player.exoPlayer.playerError != null }
    watchEngine()

    player.forwardingPlayer.seekToNext()
    shadowOf(Looper.getMainLooper()).idle()

    assertTrue("state ${MediaPlayer.STATE_BUFFERING}" in engineEvents)
  }

  @Test
  fun `a controller's previous that restarts an item a pause left after a cancelled retry loads it again`() {
    play(refusedUrl(), RetryPolicy.Infinite())
    idleUntil("a pending retry") { player.playbackError?.retrying == true }
    player.pause()
    idleUntil("an idle engine") { player.exoPlayer.playbackState == MediaPlayer.STATE_IDLE }
    watchEngine()

    player.forwardingPlayer.seekToPrevious()
    shadowOf(Looper.getMainLooper()).idle()

    assertTrue("state ${MediaPlayer.STATE_BUFFERING}" in engineEvents)
  }

  @Test
  fun `a controller's previous on a paused live stream it can't rewind leaves it disconnected`() =
    assertPausedLiveStaysDisconnected {
      player.forwardingPlayer.seekToPrevious()
    }

  @Test
  fun `the app's previous on a paused live stream it can't rewind leaves it disconnected`() =
    assertPausedLiveStaysDisconnected {
      player.previous()
    }

  private fun assertPausedLiveStaysDisconnected(previous: () -> Unit) {
    play(streamWithoutLength(), live = true)
    idleUntil("ready") { player.exoPlayer.playbackState == MediaPlayer.STATE_READY }
    watchEngine()
    player.pause()
    idleUntil("the connection dropped", stepMs = 10) {
      player.exoPlayer.playbackState == MediaPlayer.STATE_IDLE
    }
    engineEvents.clear()
    val generation = player.playGeneration

    previous()
    shadowOf(Looper.getMainLooper()).idle()

    assertEquals(MediaPlayer.STATE_IDLE, player.exoPlayer.playbackState)
    assertFalse("state ${MediaPlayer.STATE_BUFFERING}" in engineEvents)
    assertEquals(generation, player.playGeneration)
  }

  @Test
  fun `a controller's previous on a live item a pause left after a cancelled retry loads it again`() {
    play(refusedUrl(), RetryPolicy.Infinite(), live = true)
    idleUntil("a pending retry") { player.playbackError?.retrying == true }
    player.pause()
    idleUntil("an idle engine") { player.exoPlayer.playbackState == MediaPlayer.STATE_IDLE }
    assertEquals(PlaybackState.PAUSED, player.playbackState)
    watchEngine()
    val generation = player.playGeneration

    player.forwardingPlayer.seekToPrevious()
    shadowOf(Looper.getMainLooper()).idle()

    assertTrue("state ${MediaPlayer.STATE_BUFFERING}" in engineEvents)
    assertEquals(generation + 1, player.playGeneration)
  }

  @Test
  fun `a controller's previous on the item after a paused live stream's removal loads it`() {
    play(streamWithoutLength(), live = true)
    idleUntil("ready") { player.exoPlayer.playbackState == MediaPlayer.STATE_READY }
    player.pause()
    idleUntil("the connection dropped", stepMs = 10) {
      player.exoPlayer.playbackState == MediaPlayer.STATE_IDLE
    }
    player.remove(listOf(0))
    shadowOf(Looper.getMainLooper()).idle()
    watchEngine()

    player.forwardingPlayer.seekToPrevious()
    shadowOf(Looper.getMainLooper()).idle()

    assertTrue("state ${MediaPlayer.STATE_BUFFERING}" in engineEvents)
  }

  @Test
  fun `the app's next at the queue's end on an item a failed load parked loads it again`() {
    goOnline(context)
    player.setup(PlayerSetupOptions(retryPolicy = RetryPolicy.Limited(maxRetries = 0)))
    player.setQueue(arrayOf(TestFixtures.track(title = "0", src = refusedUrl())))
    player.play()
    idleUntil("the load to fail", stepMs = 10) { player.exoPlayer.playerError != null }
    watchEngine()
    val generation = player.playGeneration

    player.next()
    shadowOf(Looper.getMainLooper()).idle()

    assertTrue("state ${MediaPlayer.STATE_BUFFERING}" in engineEvents)
    assertEquals(generation + 1, player.playGeneration)
  }

  @Test
  fun `a controller's seek into a queue item after a failed load loads it`() {
    play(refusedUrl(), RetryPolicy.Limited(maxRetries = 0))
    idleUntil("the load to fail", stepMs = 10) { player.exoPlayer.playerError != null }
    watchEngine()

    player.forwardingPlayer.seekTo(1, 0)
    shadowOf(Looper.getMainLooper()).idle()

    assertEquals(1, player.exoPlayer.currentMediaItemIndex)
    assertTrue("state ${MediaPlayer.STATE_BUFFERING}" in engineEvents)
  }

  @Test
  fun `a skip to the playing on-demand item starts it over`() {
    playUntilReady(folder.silentWavUri(Duration.ofMinutes(1)))
    player.exoPlayer.seekTo(30_000)
    idleUntil("ready at 30 s") { player.exoPlayer.playbackState == MediaPlayer.STATE_READY }
    assertTrue(player.exoPlayer.currentPosition >= 30_000)

    player.skipTo(0)
    shadowOf(Looper.getMainLooper()).idle()

    assertTrue(player.exoPlayer.currentPosition < 1_000)
  }

  @Test
  fun `a controller's pick of the playing live item leaves it playing`() {
    playUntilReady(folder.liveHlsUri(segments = 6))

    // What Media3 runs for a controller's queue the player already holds, as from playback
    // resumption.
    val items = player.tracks.map { TrackFactory.toMedia3(it) }
    player.forwardingPlayer.setMediaItems(items, 0, C.TIME_UNSET)
    player.forwardingPlayer.prepare()
    player.forwardingPlayer.play()
    shadowOf(Looper.getMainLooper()).idle()

    assertEquals(emptyList<String>(), engineEvents)
  }

  @Test
  fun `a skip from the playing live item to another moves to it`() {
    playUntilReady(folder.liveHlsUri(segments = 6))

    player.skipTo(1)

    assertEquals(1, player.exoPlayer.currentMediaItemIndex)
  }

  @Test
  fun `a controller's pick of another item in the queue seeks to it`() {
    playUntilReady(folder.liveHlsUri(segments = 6))

    val items = player.tracks.map { TrackFactory.toMedia3(it) }
    player.forwardingPlayer.setMediaItems(items, 1, C.TIME_UNSET)
    shadowOf(Looper.getMainLooper()).idle()

    assertEquals(1, player.exoPlayer.currentMediaItemIndex)
    assertEquals(
      listOf("transition ${MediaPlayer.MEDIA_ITEM_TRANSITION_REASON_SEEK}"),
      engineEvents.filter { it.startsWith("transition") },
    )
  }

  @Test
  fun `a controller's pick in the queue moves though the app consumes remote seeks`() {
    playUntilReady(folder.liveHlsUri(segments = 6))
    player.setCallbacks(
      mock(
        Callbacks::class.java,
        Answer { if (it.method.name == "handleRemoteSeek") true else RETURNS_DEFAULTS.answer(it) },
      )
    )

    val items = player.tracks.map { TrackFactory.toMedia3(it) }
    player.forwardingPlayer.setMediaItems(items, 1, C.TIME_UNSET)

    assertEquals(1, player.exoPlayer.currentMediaItemIndex)
  }

  @Test
  fun `a controller's queue with new metadata for the playing live item updates it in place`() {
    val src = folder.liveHlsUri(segments = 6)
    play(src, ids = listOf("0", "1"))
    idleUntil("ready") { player.exoPlayer.playbackState == MediaPlayer.STATE_READY }
    watchEngine()
    val renamed = player.tracks.map { it.copy(subtitle = "renamed") }

    player.forwardingPlayer.setMediaItems(
      renamed.map { TrackFactory.toMedia3(it) },
      0,
      C.TIME_UNSET,
    )
    shadowOf(Looper.getMainLooper()).idle()

    assertEquals("renamed", player.currentTrack?.subtitle)
    assertEquals(emptyList<String>(), engineEvents)
  }

  @Test
  fun `a controller's queue with new metadata on every track tells the app once`() {
    playUntilReady(folder.liveHlsUri(segments = 6))
    val queues = mutableListOf<List<String?>>()
    player.setCallbacks(
      mock(
        Callbacks::class.java,
        Answer {
          if (it.method.name == "onPlaybackQueueChanged") {
            queues += it.getArgument<Array<Track>>(0).map { track -> track.subtitle }
          }
          RETURNS_DEFAULTS.answer(it)
        },
      )
    )
    val renamed = player.tracks.map { it.copy(subtitle = "renamed") }

    player.forwardingPlayer.setMediaItems(
      renamed.map { TrackFactory.toMedia3(it) },
      0,
      C.TIME_UNSET,
    )
    shadowOf(Looper.getMainLooper()).idle()

    assertEquals(listOf(listOf("renamed", "renamed")), queues)
  }

  @Test
  fun `a controller's queue with new request headers for the playing live item loads it again`() {
    val src = folder.liveHlsUri(segments = 6)
    play(src, ids = listOf("0", "1"))
    idleUntil("ready") { player.exoPlayer.playbackState == MediaPlayer.STATE_READY }
    watchEngine()
    val request = TrackRequest(userAgent = "renewed", headers = null, query = null)
    val renewed = player.tracks.map { it.copy(request = request) }

    player.forwardingPlayer.setMediaItems(
      renewed.map { TrackFactory.toMedia3(it) },
      0,
      C.TIME_UNSET,
    )
    shadowOf(Looper.getMainLooper()).idle()

    assertTrue("state ${MediaPlayer.STATE_BUFFERING}" in engineEvents)
  }

  @Test
  fun `a controller's empty queue on an empty player leaves it empty`() {
    goOnline(context)
    player.setup(PlayerSetupOptions())

    player.forwardingPlayer.setMediaItems(emptyList(), 0, C.TIME_UNSET)

    assertEquals(0, player.exoPlayer.mediaItemCount)
  }

  @Test
  fun `a controller's pick of another item in the queue keeps the shuffle order`() {
    playUntilReady(folder.liveHlsUri(segments = 6))

    val items = player.tracks.map { TrackFactory.toMedia3(it) }
    player.forwardingPlayer.setMediaItems(items, 1, C.TIME_UNSET)

    assertEquals(0, player.exoPlayer.currentTimeline.getFirstWindowIndex(true))
  }

  @Test
  fun `a controller's pick in the queue starts at the position it asks for`() {
    playUntilReady(folder.silentWavUri(Duration.ofMinutes(1)))

    val items = player.tracks.map { TrackFactory.toMedia3(it) }
    player.forwardingPlayer.setMediaItems(items, 0, 30_000)
    shadowOf(Looper.getMainLooper()).idle()

    assertTrue("seek" in engineEvents)
    assertTrue(player.exoPlayer.currentPosition >= 30_000)
  }

  @Test
  fun `a controller's queue with the same ids and a new src replaces the playing live item`() {
    val src = folder.liveHlsUri(segments = 6)
    play(src, ids = listOf("0", "1"))
    idleUntil("ready") { player.exoPlayer.playbackState == MediaPlayer.STATE_READY }
    val renewed =
      listOf(
        TestFixtures.track(title = "0", id = "0", src = "$src?renewed"),
        TestFixtures.track(title = "1", id = "1", src = "https://s/1.mp3"),
      )

    player.forwardingPlayer.setMediaItems(
      renewed.map { TrackFactory.toMedia3(it) },
      0,
      C.TIME_UNSET,
    )

    assertEquals("$src?renewed", player.currentTrack?.src)
  }

  @Test
  fun `a controller's other queue at the playing live item's index replaces it`() {
    playUntilReady(folder.liveHlsUri(segments = 6))
    val others =
      listOf("2", "3").map {
        TrackFactory.toMedia3(TestFixtures.track(title = it, src = "https://s/$it.mp3"))
      }

    player.forwardingPlayer.setMediaItems(others, 0, C.TIME_UNSET)

    assertEquals(others[0].mediaId, player.exoPlayer.currentMediaItem?.mediaId)
  }

  /** Plays a queue of [srcs] from [startIndex] on the player set up, until it is ready. */
  private fun playOnlyUntilReady(vararg srcs: String, startIndex: Int = 0) {
    goOnline(context)
    player.exoPlayer.trackSelectionParameters =
      player.exoPlayer.trackSelectionParameters
        .buildUpon()
        .setTrackTypeDisabled(C.TRACK_TYPE_AUDIO, true)
        .build()
    player.setQueue(
      srcs
        .mapIndexed { index, src -> TestFixtures.track(title = "$index", src = src) }
        .toTypedArray(),
      startIndex,
    )
    player.play()
    idleUntil("ready", stepMs = 10) { player.exoPlayer.playbackState == MediaPlayer.STATE_READY }
    watchEngine()
  }

  private fun playUntilReady(src: String) {
    play(src)
    idleUntil("ready") { player.exoPlayer.playbackState == MediaPlayer.STATE_READY }
    watchEngine()
  }

  private fun watchEngine() {
    player.exoPlayer.addListener(
      object : MediaPlayer.Listener {
        override fun onPlaybackStateChanged(playbackState: Int) {
          engineEvents += "state $playbackState"
        }

        override fun onPositionDiscontinuity(
          oldPosition: MediaPlayer.PositionInfo,
          newPosition: MediaPlayer.PositionInfo,
          reason: Int,
        ) {
          if (reason == MediaPlayer.DISCONTINUITY_REASON_SEEK) engineEvents += "seek"
        }

        override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
          engineEvents += "transition $reason"
        }
      }
    )
  }

  private fun play(
    src: String,
    retryPolicy: RetryPolicy = RetryPolicy.Default,
    ids: List<String?> = listOf(null, null),
    keepSessionAliveOnError: Boolean = true,
    live: Boolean? = null,
  ) {
    goOnline(context)
    player.setup(
      PlayerSetupOptions(
        retryPolicy = retryPolicy,
        keepSessionAliveOnError = keepSessionAliveOnError,
      )
    )
    player.exoPlayer.trackSelectionParameters =
      player.exoPlayer.trackSelectionParameters
        .buildUpon()
        .setTrackTypeDisabled(C.TRACK_TYPE_AUDIO, true)
        .build()
    player.setQueue(
      arrayOf(
        TestFixtures.track(title = "0", id = ids[0], src = src, live = live),
        TestFixtures.track(title = "1", id = ids[1], src = "https://s/1.mp3"),
      )
    )
    player.play()
  }

  private fun idleUntil(what: String, stepMs: Long = 100, condition: () -> Boolean) {
    val deadline = System.currentTimeMillis() + 5_000
    while (!condition()) {
      if (System.currentTimeMillis() > deadline)
        fail("timed out waiting for $what: ${player.playbackState}")
      ShadowSystemClock.advanceBy(Duration.ofMillis(stepMs))
      Thread.sleep(10)
      shadowOf(Looper.getMainLooper()).idle()
    }
  }
}
