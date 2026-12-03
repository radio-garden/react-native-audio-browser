package com.audiobrowser.player

import android.content.Context
import android.media.AudioManager
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.Looper
import android.os.SystemClock
import androidx.media3.common.C
import androidx.media3.common.Metadata
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player as MediaPlayer
import androidx.media3.common.Timeline
import androidx.media3.common.util.StuckPlayerException
import androidx.media3.extractor.metadata.icy.IcyInfo
import com.audiobrowser.Callbacks
import com.audiobrowser.TestFixtures
import com.audiobrowser.TestFixtures.endlessRetry
import com.audiobrowser.goOnline
import com.audiobrowser.idleUntil as sharedIdleUntil
import com.audiobrowser.liveHlsUri
import com.audiobrowser.loopbackServerSocket
import com.audiobrowser.model.PlayerSetupOptions
import com.audiobrowser.model.RetryPolicy
import com.audiobrowser.refusedUrl
import com.audiobrowser.silentWavBytes
import com.audiobrowser.silentWavUri
import com.audiobrowser.util.TrackFactory
import com.margelo.nitro.audiobrowser.AndroidPlayerWakeMode
import com.margelo.nitro.audiobrowser.Playback
import com.margelo.nitro.audiobrowser.PlaybackState
import java.io.IOException
import java.net.ServerSocket
import java.net.Socket
import java.time.Duration
import java.util.concurrent.CopyOnWriteArrayList
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicInteger
import kotlin.concurrent.thread
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.cancel
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotSame
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.mockito.ArgumentMatchers.notNull
import org.mockito.Mockito.mock
import org.mockito.Mockito.mockingDetails
import org.mockito.Mockito.never
import org.mockito.Mockito.times
import org.mockito.Mockito.verify
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowNetwork
import org.robolectric.shadows.ShadowNetworkCapabilities
import org.robolectric.shadows.ShadowSystemClock

// SDK 28 and the disabled audio track as in PlayerSuppressionTest.
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [28])
class PlayerRetryTest {

  @get:Rule val folder = TemporaryFolder()

  private val context = RuntimeEnvironment.getApplication()
  private val connectivity =
    shadowOf(context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager)
  private val wifi = ShadowNetwork.newInstance(103)
  private val player = Player(context)
  private val scope = CoroutineScope(Dispatchers.Unconfined)
  private val callbacks = mock(Callbacks::class.java)

  private val servers = mutableListOf<ServerSocket>()

  @After
  fun release() {
    servers.forEach { it.close() }
    scope.cancel()
    player.networkMonitor.destroy()
    player.exoPlayer.release()
  }

  @Test
  fun `a terminal error ends the load`() {
    play(folder.silentWavUri(Duration.ofMinutes(1)))
    idleUntil("playing") { player.playbackState == PlaybackState.PLAYING }

    player.playerListener.onPlayerError(
      PlaybackException("failed", null, PlaybackException.ERROR_CODE_IO_UNSPECIFIED)
    )

    assertEquals(PlaybackState.ERROR, player.playbackState)
  }

  @Test
  fun `a pause keeps a terminal error`() {
    failTerminally()
    val failed = player.getPlayback()

    player.pause()
    shadowOf(Looper.getMainLooper()).idle()

    assertEquals(failed, player.getPlayback())
    verify(callbacks, never()).onPlaybackError(null)
  }

  @Test
  fun `a toggle after a terminal error reloads`() {
    failTerminally()

    player.togglePlayback()

    assertTrue(player.exoPlayer.playWhenReady)
    assertEquals(MediaPlayer.STATE_BUFFERING, player.exoPlayer.playbackState)
  }

  @Test
  fun `a pause during a retry stays paused and the next play reloads`() {
    pauseDuringRetry { player.pause() }

    player.play()
    awaitRetry("the reload's retry")
  }

  @Test
  fun `a session pause during a retry stays paused and a session play reloads`() {
    pauseDuringRetry { player.forwardingPlayer.pause() }

    // Masked as paused and ready, so the session's play button doesn't prepare it itself.
    assertEquals(MediaPlayer.STATE_READY, player.forwardingPlayer.playbackState)
    player.forwardingPlayer.play()
    awaitRetry("the reload's retry")
  }

  @Test
  fun `a live pause idles the engine paused, and the next play reconnects`() {
    play(folder.silentWavUri(Duration.ofMinutes(1)), live = true)
    idleUntil("playing") { player.playbackState == PlaybackState.PLAYING }

    player.pause()
    assertStaysPausedAndIdle()
    player.prepare()
    player.seekToLiveEdge()
    assertStaysPausedAndIdle()
    // A seek while paused, as far into a live window as the reconnect must not resume.
    player.seekTo(30, TimeUnit.SECONDS)
    // Masked as paused and ready, so the session shows the station paused.
    assertEquals(MediaPlayer.STATE_READY, player.forwardingPlayer.playbackState)

    player.play()
    idleUntil("the reconnect") {
      player.exoPlayer.playbackState != MediaPlayer.STATE_IDLE &&
        player.playbackState in
          setOf(PlaybackState.LOADING, PlaybackState.BUFFERING, PlaybackState.PLAYING)
    }
    assertTrue(player.exoPlayer.currentPosition < 30_000)
  }

  @Test
  fun `a seekable live pause keeps its position, and play resumes from it`() {
    playLiveHls(segments = 12)
    player.seekTo(30, TimeUnit.SECONDS)
    shadowOf(Looper.getMainLooper()).idle()

    player.pause()
    shadowOf(Looper.getMainLooper()).idle()
    assertPausedInPlace()
    assertEquals(30_000L, player.exoPlayer.currentPosition)

    player.play()
    shadowOf(Looper.getMainLooper()).idle()
    assertNotEquals(MediaPlayer.STATE_IDLE, player.exoPlayer.playbackState)
    assertEquals(30_000L, player.exoPlayer.currentPosition)
  }

  @Test
  fun `a jump to the live edge while a seekable live track is paused moves to the window end`() {
    val edge = playLiveHls(segments = 12)
    player.seekTo(0, TimeUnit.SECONDS)
    player.pause()
    shadowOf(Looper.getMainLooper()).idle()

    player.seekToLiveEdge()
    // ExoPlayer schedules its next step on the clock, which stands still unless advanced.
    idleUntil("the edge loaded while paused") {
      // The player's state can still hold a READY from before the seek; the engine's drops to
      // BUFFERING at once.
      player.exoPlayer.playbackState == MediaPlayer.STATE_READY &&
        player.playbackState == PlaybackState.READY
    }
    assertEquals(edge, player.exoPlayer.currentPosition)
  }

  @Test
  fun `a live window shorter than a pause is worth idles the engine like a stream with none`() {
    playLiveHls(segments = 3)
    player.pause()
    assertStaysPausedAndIdle()
  }

  /** @canon spec-a-recovery-of-a-live-stream-starts-at-the-live-edge */
  @Test
  fun `retry on a failed live stream seeks to the live edge before preparing`() {
    play(
      folder.silentWavUri(Duration.ofMinutes(1)),
      live = true,
      retryPolicy = RetryPolicy.Limited(maxRetries = 0),
    )
    idleUntil("playing") { player.playbackState == PlaybackState.PLAYING }

    player.seekTo(30, TimeUnit.SECONDS)
    shadowOf(Looper.getMainLooper()).idle()
    assertEquals(30_000L, player.exoPlayer.currentPosition)

    player.exoPlayer.stop()
    player.playerListener.onPlayerError(
      PlaybackException("bad", null, PlaybackException.ERROR_CODE_PARSING_CONTAINER_MALFORMED)
    )
    idleUntil("terminal error") { player.playbackState == PlaybackState.ERROR }
    assertEquals(MediaPlayer.STATE_IDLE, player.exoPlayer.playbackState)

    player.prepare()
    idleUntil("the recovery") {
      player.exoPlayer.playbackState != MediaPlayer.STATE_IDLE &&
        player.playbackState in
          setOf(PlaybackState.LOADING, PlaybackState.BUFFERING, PlaybackState.PLAYING)
    }
    assertTrue(player.exoPlayer.currentPosition < 30_000)
    assertTrue(player.playWhenReady)
  }

  @Test
  fun `prepare on a healthy playing live stream does not seek to default position`() {
    play(folder.silentWavUri(Duration.ofMinutes(1)), live = true)
    idleUntil("playing") { player.playbackState == PlaybackState.PLAYING }

    player.seekTo(30, TimeUnit.SECONDS)
    shadowOf(Looper.getMainLooper()).idle()
    assertEquals(30_000L, player.exoPlayer.currentPosition)

    player.prepare()
    shadowOf(Looper.getMainLooper()).idle()
    assertTrue(player.exoPlayer.currentPosition >= 30_000L)
  }

  @Test
  fun `retry on a failed undeclared live stream does not seek to default position`() {
    play(folder.liveHlsUri(segments = 3), retryPolicy = RetryPolicy.Limited(maxRetries = 0))
    idleUntil("the live window") { liveWindow()?.isPlaceholder == false }

    player.seekTo(10, TimeUnit.SECONDS)
    shadowOf(Looper.getMainLooper()).idle()
    val beforeError = player.exoPlayer.currentPosition
    assertTrue("expected position >= 10_000, was $beforeError", beforeError >= 10_000L)

    player.exoPlayer.stop()
    player.playerListener.onPlayerError(
      PlaybackException("bad", null, PlaybackException.ERROR_CODE_PARSING_CONTAINER_MALFORMED)
    )
    idleUntil("terminal error") { player.playbackState == PlaybackState.ERROR }

    player.prepare()
    idleUntil("the recovery") {
      player.exoPlayer.playbackState != MediaPlayer.STATE_IDLE &&
        player.playbackState in
          setOf(PlaybackState.LOADING, PlaybackState.BUFFERING, PlaybackState.PLAYING)
    }
    assertTrue(
      "expected position >= 10_000, was ${player.exoPlayer.currentPosition}",
      player.exoPlayer.currentPosition >= 10_000L,
    )
  }

  /** Not playing, the engine loaded: READY once a load finishes while paused. */
  private fun assertPausedInPlace() {
    assertTrue(player.playbackState in setOf(PlaybackState.PAUSED, PlaybackState.READY))
    assertNotEquals(MediaPlayer.STATE_IDLE, player.exoPlayer.playbackState)
  }

  /**
   * Plays a live HLS playlist of 10-second segments until its window is known, its media unloaded
   * as the audio track is disabled.
   *
   * @return the window's default position, the live edge it starts at.
   */
  private fun playLiveHls(segments: Int): Long {
    play(folder.liveHlsUri(segments), live = true)
    idleUntil("the live window") { liveWindow()?.isPlaceholder == false }
    return liveWindow()!!.defaultPositionMs
  }

  private fun liveWindow(): Timeline.Window? {
    val timeline = player.exoPlayer.currentTimeline
    if (timeline.isEmpty) return null
    return timeline.getWindow(player.exoPlayer.currentMediaItemIndex, Timeline.Window())
  }

  @Test
  fun `an on-demand pause keeps the engine loaded`() {
    play(folder.silentWavUri(Duration.ofMinutes(1)))
    idleUntil("playing") { player.playbackState == PlaybackState.PLAYING }

    player.pause()
    shadowOf(Looper.getMainLooper()).idle()

    assertEquals(PlaybackState.PAUSED, player.playbackState)
    assertEquals(MediaPlayer.STATE_READY, player.exoPlayer.playbackState)
  }

  /** Pauses with a retry pending and runs past every backoff it would have taken. */
  private fun pauseDuringRetry(vararg next: String, pause: () -> Unit) {
    play(refusedUrl(), *next, retryPolicy = endlessRetry)
    awaitRetry("a pending retry")

    pause()
    assertStaysPausedAndIdle()
  }

  /** Runs past every backoff a retry would have taken. */
  private fun assertStaysPausedAndIdle() {
    repeat(10) {
      ShadowSystemClock.advanceBy(Duration.ofSeconds(1))
      Thread.sleep(20)
      shadowOf(Looper.getMainLooper()).idle()
    }

    assertEquals(Playback(PlaybackState.PAUSED, null), player.getPlayback())
    assertEquals(MediaPlayer.STATE_IDLE, player.exoPlayer.playbackState)
    assertFalse(
      "a terminal error was reported",
      mockingDetails(callbacks).invocations.any {
        it.method.name == "onPlaybackError" && it.arguments[0] != null
      },
    )
  }

  /**
   * Waits for the loop to hold the idle engine between connections, with the clock no faster than
   * real time. A clock ahead of ExoPlayer's lagging threads spends the reconnect's backoff before
   * its error arrives, and the loop then reconnects at once, with no hold to see.
   */
  private fun awaitHeldIdleEngine() =
    idleUntil("the loop holding the idle engine") {
      player.retryLoop!!.reconnecting && player.exoPlayer.playbackState == MediaPlayer.STATE_IDLE
    }

  private fun awaitRetry(what: String) =
    idleUntil(what, clockStep = Duration.ofMillis(100)) { player.playbackError?.retrying == true }

  @Test
  fun `removing a failed current track plays the next`() {
    failTerminally(folder.silentWavUri(Duration.ofMinutes(1)))

    player.remove(listOf(0))

    idleUntil("the next track playing") { player.playbackState == PlaybackState.PLAYING }
  }

  @Test
  fun `removing another track keeps a terminal error`() {
    failTerminally(folder.silentWavUri(Duration.ofMinutes(1)))

    player.remove(listOf(1))
    shadowOf(Looper.getMainLooper()).idle()

    assertEquals(MediaPlayer.STATE_IDLE, player.exoPlayer.playbackState)
    assertEquals(PlaybackState.ERROR, player.playbackState)
  }

  @Test
  fun `removing the current track after a cancelled retry stays idle and paused`() {
    pauseDuringRetry(folder.silentWavUri(Duration.ofMinutes(1))) { player.pause() }

    player.remove(listOf(0))
    shadowOf(Looper.getMainLooper()).idle()

    assertEquals(MediaPlayer.STATE_IDLE, player.exoPlayer.playbackState)
    assertEquals(PlaybackState.PAUSED, player.playbackState)
    assertEquals(MediaPlayer.STATE_READY, player.forwardingPlayer.playbackState)
  }

  @Test
  fun `removing a failed current track while paused is paused`() {
    failTerminally(folder.silentWavUri(Duration.ofMinutes(1)))
    player.pause()
    shadowOf(Looper.getMainLooper()).idle()

    player.remove(listOf(0))
    shadowOf(Looper.getMainLooper()).idle()

    assertEquals(MediaPlayer.STATE_IDLE, player.exoPlayer.playbackState)
    assertEquals(Playback(PlaybackState.PAUSED, null), player.getPlayback())
  }

  @Test
  fun `adding a track after a cancelled retry stays idle and paused`() {
    pauseDuringRetry { player.pause() }

    player.add(TestFixtures.track(src = folder.silentWavUri(Duration.ofMinutes(1))))
    shadowOf(Looper.getMainLooper()).idle()

    assertEquals(MediaPlayer.STATE_IDLE, player.exoPlayer.playbackState)
    assertEquals(PlaybackState.PAUSED, player.playbackState)
  }

  @Test
  fun `adding to an empty queue loads`() {
    player.setup(PlayerSetupOptions())

    player.add(TestFixtures.track(src = folder.silentWavUri(Duration.ofMinutes(1))))
    shadowOf(Looper.getMainLooper()).idle()

    assertNotEquals(MediaPlayer.STATE_IDLE, player.exoPlayer.playbackState)
  }

  @Test
  fun `a stop after a cancelled retry tells the session`() {
    pauseDuringRetry { player.pause() }
    val states = mutableListOf<Int>()
    player.forwardingPlayer.addListener(
      object : MediaPlayer.Listener {
        override fun onPlaybackStateChanged(playbackState: Int) {
          states += playbackState
        }
      }
    )

    player.stop()
    shadowOf(Looper.getMainLooper()).idle()

    assertEquals(MediaPlayer.STATE_IDLE, player.forwardingPlayer.playbackState)
    assertEquals(listOf(MediaPlayer.STATE_IDLE), states)
  }

  @Test
  fun `a session stop after a cancelled retry is a stop the session sees`() {
    pauseDuringRetry { player.pause() }
    val states = mutableListOf<Int>()
    player.forwardingPlayer.addListener(
      object : MediaPlayer.Listener {
        override fun onPlaybackStateChanged(playbackState: Int) {
          states += playbackState
        }
      }
    )

    player.forwardingPlayer.stop()
    shadowOf(Looper.getMainLooper()).idle()

    assertEquals(PlaybackState.STOPPED, player.playbackState)
    assertEquals(MediaPlayer.STATE_IDLE, player.forwardingPlayer.playbackState)
    assertEquals(listOf(MediaPlayer.STATE_IDLE), states)
  }

  @Test
  fun `a load failing while paused stays paused and the next play reloads`() {
    val server = loopbackServerSocket()
    val wav = silentWavBytes(Duration.ofMinutes(1))
    val sent = CountDownLatch(1)
    val drop = CountDownLatch(1)
    // Serves five seconds of the minute, holds the connection until the drop, then refuses.
    thread(isDaemon = true) {
      server.accept().use { socket ->
        val request = socket.getInputStream().bufferedReader()
        while (!request.readLine().isNullOrEmpty()) Unit
        socket.getOutputStream().run {
          write("HTTP/1.1 200 OK\r\nContent-Length: ${wav.size}\r\n\r\n".toByteArray())
          write(wav, 0, 40_000)
          flush()
        }
        sent.countDown()
        drop.await(10, TimeUnit.SECONDS)
      }
      server.close()
    }
    play("http://127.0.0.1:${server.localPort}/stream.wav", retryPolicy = endlessRetry)
    // A source with no track enabled stops loading, and the load must still run when it fails.
    player.exoPlayer.trackSelectionParameters =
      player.exoPlayer.trackSelectionParameters
        .buildUpon()
        .setTrackTypeDisabled(C.TRACK_TYPE_AUDIO, false)
        .build()
    idleUntil("the first bytes", clockStep = Duration.ZERO) { sent.count == 0L }

    player.pause()
    shadowOf(Looper.getMainLooper()).idle()
    drop.countDown()
    idleUntil("the load given up", clockStep = Duration.ZERO) {
      player.exoPlayer.playbackState == MediaPlayer.STATE_IDLE
    }
    assertStaysPausedAndIdle()

    player.play()
    awaitRetry("the reload's retry")
  }

  @Test
  fun `emptying the queue clears a terminal error`() {
    failTerminally()

    player.clear()
    shadowOf(Looper.getMainLooper()).idle()

    assertEquals(Playback(PlaybackState.NONE, null), player.getPlayback())
    verify(callbacks).onPlaybackError(null)
    verify(callbacks).onPlaybackChanged(Playback(PlaybackState.NONE, null))
  }

  /** @canon spec-a-player-that-gave-up-stays-in-error-when-the-network-returns */
  @Test
  fun `a player that gave up stays stopped when the network returns`() {
    connectivity.setNetworkCapabilities(wifi, capabilities(internet = false))
    connectivity.networkCallbacks.forEach { it.onAvailable(wifi) }
    // A closed port: the load fails at once, the retry is pending, and the next failure is
    // terminal.
    play(refusedUrl(), retryPolicy = RetryPolicy.Limited(maxRetries = 1))
    player.observeNetworkConnectivity(scope)
    idleUntil("the retry gave up", clockStep = Duration.ofSeconds(1)) {
      player.playbackState == PlaybackState.ERROR
    }
    assertTrue(player.exoPlayer.playWhenReady)
    assertTrue(
      "a retry was pending",
      mockingDetails(callbacks).invocations.any {
        it.method.name == "onPlaybackChanged" &&
          (it.arguments[0] as Playback).error?.retrying == true
      },
    )

    connectivity.setNetworkCapabilities(wifi, capabilities(internet = true))
    connectivity.networkCallbacks.forEach {
      it.onCapabilitiesChanged(wifi, capabilities(internet = true))
    }
    shadowOf(Looper.getMainLooper()).idle()

    assertEquals(MediaPlayer.STATE_IDLE, player.exoPlayer.playbackState)
    assertEquals(PlaybackState.ERROR, player.playbackState)
  }

  @Test
  fun `the wake mode's lock is held while the loop keeps the idle engine, and let go on pause`() {
    goOnline(context)
    play(refusedUrl(), retryPolicy = endlessRetry, wakeMode = AndroidPlayerWakeMode.NETWORK)
    awaitHeldIdleEngine()
    assertTrue("no wake lock while held", player.retryLocks!!.wakeLockHeld)

    player.pause()
    shadowOf(Looper.getMainLooper()).idle()

    assertFalse("a wake lock over a pause", player.retryLocks!!.wakeLockHeld)
  }

  @Test
  fun `a track change on a stopped engine starts no Load until it is prepared`() {
    goOnline(context)
    val wav = folder.silentWavUri(Duration.ofMinutes(1))
    play(wav, wav, retryPolicy = endlessRetry)
    idleUntil("playing") { player.playbackState == PlaybackState.PLAYING }
    player.exoPlayer.stop()

    player.exoPlayer.seekToNextMediaItem()
    shadowOf(Looper.getMainLooper()).idle()

    assertTrue("a deadline runs for a track nothing connects", player.retryLoop!!.stopped)
  }

  @Test
  fun `another app taking the focus during a reconnect wait pauses, and nothing takes it back`() {
    val connections = holdIdleEngine()

    focusListener().onAudioFocusChange(AudioManager.AUDIOFOCUS_LOSS)
    val after = connections.get()
    advanceSeconds(10)

    assertFalse(player.playWhenReady)
    assertEquals("a reconnect took the focus back", after, connections.get())
    assertEquals(PlaybackState.PAUSED, player.playbackState)
  }

  @Test
  fun `a transient focus loss during a reconnect wait holds the reconnect until the focus returns`() {
    val connections = holdIdleEngine()

    focusListener().onAudioFocusChange(AudioManager.AUDIOFOCUS_LOSS_TRANSIENT)
    shadowOf(Looper.getMainLooper()).idle()
    val after = connections.get()
    advanceSeconds(10)
    assertEquals("a reconnect during the loss", after, connections.get())
    assertTrue(player.playWhenReady)

    focusListener().onAudioFocusChange(AudioManager.AUDIOFOCUS_GAIN)
    idleUntil("a reconnect once the focus returned", clockStep = Duration.ofMillis(100)) {
      connections.get() > after
    }
  }

  @Test
  fun `a transient focus loss before a 0-delay reconnect holds the reconnect until gain`() {
    goOnline(context)
    play(folder.silentWavUri(Duration.ofMinutes(1)), live = true, retryPolicy = endlessRetry)
    idleUntil("playing") { player.playbackState == PlaybackState.PLAYING }
    advanceSeconds(2)

    player.exoPlayer.stop()
    player.playerListener.onPlayerError(stuck())
    focusListener().onAudioFocusChange(AudioManager.AUDIOFOCUS_LOSS_TRANSIENT)
    shadowOf(Looper.getMainLooper()).idle()

    assertTrue(player.retryFocus.suppressed)
    assertTrue(player.playWhenReady)
    assertEquals(MediaPlayer.STATE_IDLE, player.exoPlayer.playbackState)
    advanceSeconds(2)
    assertEquals(MediaPlayer.STATE_IDLE, player.exoPlayer.playbackState)

    focusListener().onAudioFocusChange(AudioManager.AUDIOFOCUS_GAIN)
    idleUntil("a reconnect once the focus returned", clockStep = Duration.ofMillis(100)) {
      player.exoPlayer.playbackState != MediaPlayer.STATE_IDLE
    }
  }

  @Test
  fun `a delayed focus grant on a 0-delay reconnect holds the reconnect until gain`() {
    goOnline(context)
    play(folder.silentWavUri(Duration.ofMinutes(1)), live = true, retryPolicy = endlessRetry)
    idleUntil("playing") { player.playbackState == PlaybackState.PLAYING }
    advanceSeconds(2)

    val audio = shadowOf(context.getSystemService(Context.AUDIO_SERVICE) as AudioManager)
    audio.setNextFocusRequestResponse(AudioManager.AUDIOFOCUS_REQUEST_DELAYED)
    player.exoPlayer.stop()
    player.playerListener.onPlayerError(stuck())
    shadowOf(Looper.getMainLooper()).idle()

    assertTrue(player.retryFocus.suppressed)
    assertTrue(player.playWhenReady)
    assertEquals(MediaPlayer.STATE_IDLE, player.exoPlayer.playbackState)
    advanceSeconds(2)
    assertEquals(MediaPlayer.STATE_IDLE, player.exoPlayer.playbackState)

    focusListener().onAudioFocusChange(AudioManager.AUDIOFOCUS_GAIN)
    idleUntil("a reconnect once the focus is granted", clockStep = Duration.ofMillis(100)) {
      player.exoPlayer.playbackState != MediaPlayer.STATE_IDLE
    }
  }

  /** Plays from a server that ends each connection unanswered, until the loop holds the engine. */
  private fun holdIdleEngine(): AtomicInteger {
    goOnline(context)
    val server = loopbackServerSocket()
    servers += server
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
    play("http://127.0.0.1:${server.localPort}/live", retryPolicy = endlessRetry)
    awaitHeldIdleEngine()
    val audio = shadowOf(context.getSystemService(Context.AUDIO_SERVICE) as AudioManager)
    assertNotSame(
      "no focus held during the wait",
      audio.lastAbandonedAudioFocusRequest,
      audio.lastAudioFocusRequest.audioFocusRequest,
    )
    return connections
  }

  /** The listener of the last focus request: the retry loop's, while it holds the engine. */
  private fun focusListener() =
    shadowOf(context.getSystemService(Context.AUDIO_SERVICE) as AudioManager)
      .lastAudioFocusRequest
      .listener

  @Test
  fun `a skip while the loop holds the idle engine connects the next track`() {
    goOnline(context)
    val server = loopbackServerSocket()
    val paths = CopyOnWriteArrayList<String>()
    // Reads each request line and ends the connection unanswered.
    thread(isDaemon = true) {
      while (!server.isClosed) {
        try {
          server.accept().use { paths += it.getInputStream().bufferedReader().readLine() }
        } catch (_: IOException) {
          return@thread
        }
      }
    }
    val base = "http://127.0.0.1:${server.localPort}"
    play("$base/one", "$base/two", retryPolicy = endlessRetry)
    awaitHeldIdleEngine()

    player.forwardingPlayer.seekToNext()

    idleUntil("a request for the next track", clockStep = Duration.ofMillis(100)) {
      paths.any { it.contains("/two") }
    }
    server.close()
  }

  @Test
  fun `an engine error that arrives after a stop is not terminal`() {
    goOnline(context)
    play(refusedUrl(), retryPolicy = endlessRetry)
    awaitRetry("a pending retry")
    player.stop()
    shadowOf(Looper.getMainLooper()).idle()

    deliverLateEngineError()

    assertEquals(Playback(PlaybackState.STOPPED, null), player.getPlayback())
    verify(callbacks, never()).onPlaybackError(notNull())
  }

  @Test
  fun `an engine error that arrives after a live pause is not terminal`() {
    goOnline(context)
    play(folder.silentWavUri(Duration.ofMinutes(1)), retryPolicy = endlessRetry, live = true)
    idleUntil("playing") { player.playbackState == PlaybackState.PLAYING }
    player.pause()
    shadowOf(Looper.getMainLooper()).idle()
    assertEquals(MediaPlayer.STATE_IDLE, player.exoPlayer.playbackState)

    deliverLateEngineError()

    assertEquals(Playback(PlaybackState.PAUSED, null), player.getPlayback())
    verify(callbacks, never()).onPlaybackError(notNull())
  }

  @Test
  fun `an engine error that arrives after a pause cancelled its reconnect is not terminal`() {
    goOnline(context)
    val server = loopbackServerSocket()
    servers += server
    val connections = AtomicInteger()
    // Ends the first connection unanswered, then holds each reconnect open without an answer.
    thread(isDaemon = true) {
      val held = mutableListOf<Socket>()
      while (!server.isClosed) {
        try {
          val socket = server.accept()
          if (connections.incrementAndGet() == 1) socket.close() else held += socket
        } catch (_: IOException) {
          held.forEach { it.close() }
          return@thread
        }
      }
    }
    play("http://127.0.0.1:${server.localPort}/live", retryPolicy = endlessRetry)
    awaitRetry("a pending retry")
    idleUntil("a reconnect in flight", clockStep = Duration.ofMillis(100)) {
      connections.get() >= 2
    }

    // The connection's failure report, posted before the pause and dropped by it.
    player.onLoadFailure(IOException("refused"), inPlace = false)
    player.pause()
    shadowOf(Looper.getMainLooper()).idle()
    assertEquals(MediaPlayer.STATE_IDLE, player.exoPlayer.playbackState)
    deliverLateEngineError()

    assertEquals(Playback(PlaybackState.PAUSED, null), player.getPlayback())
    verify(callbacks, never()).onPlaybackError(notNull())
  }

  @Test
  fun `an engine error that arrives after a give-up is not a second terminal error`() {
    failTerminally()
    val error = player.playbackError

    deliverLateEngineError()

    assertEquals(Playback(PlaybackState.ERROR, error), player.getPlayback())
    verify(callbacks, times(1)).onPlaybackError(notNull())
  }

  @Test
  fun `a failure report that arrives after a reconnect is not the new connection's`() {
    goOnline(context)
    play(folder.silentWavUri(Duration.ofMinutes(1)), retryPolicy = endlessRetry)
    idleUntil("playing") { player.playbackState == PlaybackState.PLAYING }

    // Posted from the playback thread before the go-live reconnect, run after it.
    player.onLoadFailure(IOException("closed"), inPlace = false)
    player.localEngine.reconnectAtLiveEdge()
    shadowOf(Looper.getMainLooper()).idle()

    assertFalse(player.retryLoop!!.failurePending)
    assertEquals(null, player.playbackError)
  }

  @Test
  fun `a seek over a held connection failure is a new connection for the loop`() {
    goOnline(context)
    play(folder.silentWavUri(Duration.ofMinutes(1)), retryPolicy = endlessRetry)
    idleUntil("playing") { player.playbackState == PlaybackState.PLAYING }
    player.onLoadFailure(IOException("dropped"), inPlace = false)
    shadowOf(Looper.getMainLooper()).idle()
    assertTrue("the failure is held", player.retryLoop!!.failurePending)

    player.seekTo(10, TimeUnit.SECONDS)
    shadowOf(Looper.getMainLooper()).idle()

    assertFalse(player.retryLoop!!.failurePending)
    assertFalse(player.retryLoop!!.reconnecting)
  }

  @Test
  fun `a failure report that arrives after a seek is not the new connection's`() {
    goOnline(context)
    play(folder.silentWavUri(Duration.ofMinutes(1)), retryPolicy = endlessRetry)
    idleUntil("playing") { player.playbackState == PlaybackState.PLAYING }

    // Posted from the playback thread before the seek, run after it.
    player.onLoadFailure(IOException("dropped"), inPlace = false)
    player.seekTo(10, TimeUnit.SECONDS)
    shadowOf(Looper.getMainLooper()).idle()

    assertFalse(player.retryLoop!!.failurePending)
    assertEquals(null, player.playbackError)
  }

  @Test
  fun `a failure report that arrives after a new queue is not its track's`() {
    goOnline(context)
    val wav = folder.silentWavUri(Duration.ofMinutes(1))
    play(wav, retryPolicy = endlessRetry)
    idleUntil("playing") { player.playbackState == PlaybackState.PLAYING }

    // Posted from the playback thread before the new queue, run after it.
    player.onLoadFailure(IOException("dropped"), inPlace = false)
    player.setQueue(arrayOf(TestFixtures.track(title = "next", src = wav)))
    shadowOf(Looper.getMainLooper()).idle()

    assertFalse(player.retryLoop!!.failurePending)
    assertEquals(null, player.playbackError)
  }

  @Test
  fun `with retry, a stuck engine reconnects and never ends in an error`() {
    goOnline(context)
    play(folder.silentWavUri(Duration.ofMinutes(1)), retryPolicy = endlessRetry)
    idleUntil("playing") { player.playbackState == PlaybackState.PLAYING }

    // As media3 leaves a stuck engine: idle, with the error.
    player.exoPlayer.stop()
    player.playerListener.onPlayerError(stuck())
    advanceSeconds(2)

    assertNotEquals("no reconnect", MediaPlayer.STATE_IDLE, player.exoPlayer.playbackState)
    assertEquals(null, player.playbackError)
    assertNotEquals(PlaybackState.ERROR, player.playbackState)
  }

  @Test
  fun `a title after a reconnect inside the retry loop shows`() {
    goOnline(context)
    play(folder.silentWavUri(Duration.ofMinutes(1)), retryPolicy = endlessRetry)
    idleUntil("playing") { player.playbackState == PlaybackState.PLAYING }
    player.exoPlayer.stop()
    player.playerListener.onPlayerError(stuck())
    advanceSeconds(2)
    assertNotEquals("no reconnect", MediaPlayer.STATE_IDLE, player.exoPlayer.playbackState)

    player.playerListener.onMetadata(Metadata(IcyInfo(ByteArray(0), "Song", null)))

    assertEquals("Song", player.nowPlaying.timedMetadata?.title)
  }

  /** @canon spec-an-error-that-cannot-be-retried-is-final-at-once */
  @Test
  fun `with retry off, a stuck engine ends in the stalled error`() {
    play(folder.silentWavUri(Duration.ofMinutes(1)))
    idleUntil("playing") { player.playbackState == PlaybackState.PLAYING }

    player.playerListener.onPlayerError(stuck())

    assertEquals(PlaybackState.ERROR, player.playbackState)
    assertEquals("playback-stalled", player.playbackError?.code)
  }

  private fun deliverLateEngineError() {
    player.playerListener.onPlayerError(
      PlaybackException("refused", null, PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_FAILED)
    )
    shadowOf(Looper.getMainLooper()).idle()
  }

  private fun stuck() =
    PlaybackException(
      "stuck",
      StuckPlayerException(StuckPlayerException.STUCK_BUFFERING_NO_PROGRESS, 60_000),
      PlaybackException.ERROR_CODE_TIMEOUT,
    )

  private fun advanceSeconds(seconds: Int) =
    repeat(seconds) {
      ShadowSystemClock.advanceBy(Duration.ofSeconds(1))
      Thread.sleep(10)
      shadowOf(Looper.getMainLooper()).idle()
    }

  /** A closed port: the load fails at once, and with no retries the failure is terminal. */
  private fun failTerminally(vararg next: String) {
    play(refusedUrl(), *next, retryPolicy = RetryPolicy.Limited(maxRetries = 0))
    idleUntil("a terminal error", clockStep = Duration.ofSeconds(1)) {
      player.playbackState == PlaybackState.ERROR
    }
  }

  @Test
  fun `RetryPolicy Infinite uses 120s recovery and 12s first-connect default budgets`() {
    goOnline(context)
    player.setup(PlayerSetupOptions(retryPolicy = RetryPolicy.Infinite()))
    val loop = player.retryLoop!!
    val t0 = SystemClock.elapsedRealtime()

    loop.loadStarted()
    loop.playIntentChanged(true)
    assertEquals(t0 + 120_000L, loop.deadlineMs)

    loop.connectionFailed(inPlace = false, atMs = t0)
    assertEquals(t0 + 12_000L, loop.deadlineMs)
  }

  @Test
  fun `RetryPolicy Limited with null budgets uses 120s recovery and 12s first-connect defaults`() {
    goOnline(context)
    player.setup(PlayerSetupOptions(retryPolicy = RetryPolicy.Limited(maxRetries = 1)))
    val loop = player.retryLoop!!
    val t0 = SystemClock.elapsedRealtime()

    loop.loadStarted()
    loop.playIntentChanged(true)
    assertEquals(t0 + 120_000L, loop.deadlineMs)

    loop.connectionFailed(inPlace = false, atMs = t0)
    assertEquals(t0 + 12_000L, loop.deadlineMs)
  }

  private fun play(
    vararg srcs: String,
    retryPolicy: RetryPolicy = RetryPolicy.Default,
    wakeMode: AndroidPlayerWakeMode = AndroidPlayerWakeMode.NONE,
    live: Boolean? = null,
  ) {
    player.setup(PlayerSetupOptions(retryPolicy = retryPolicy, wakeMode = wakeMode))
    player.setCallbacks(callbacks)
    player.exoPlayer.trackSelectionParameters =
      player.exoPlayer.trackSelectionParameters
        .buildUpon()
        .setTrackTypeDisabled(C.TRACK_TYPE_AUDIO, true)
        .build()
    player.exoPlayer.setMediaItems(
      srcs.mapIndexed { i, src ->
        TrackFactory.toMedia3(TestFixtures.track(title = "$i", src = src, live = live))
      }
    )
    player.exoPlayer.prepare()
    player.play()
  }

  private fun capabilities(internet: Boolean) =
    ShadowNetworkCapabilities.newInstance().also {
      if (internet) shadowOf(it).addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    }

  private fun idleUntil(
    what: String,
    clockStep: Duration = Duration.ofMillis(10),
    condition: () -> Boolean,
  ) =
    sharedIdleUntil(
      what,
      clockStep = clockStep,
      describe = {
        "${player.playbackState}, exo ${player.exoPlayer.playbackState}, ${player.exoPlayer.playerError}"
      },
      condition = condition,
    )
}
