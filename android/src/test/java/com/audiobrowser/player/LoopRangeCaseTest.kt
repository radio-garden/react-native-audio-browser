package com.audiobrowser.player

import android.os.Looper
import androidx.media3.common.C
import com.audiobrowser.Callbacks
import com.audiobrowser.TestFixtures
import com.audiobrowser.goOnline
import com.audiobrowser.model.PlayerSetupOptions
import com.audiobrowser.remote.FakeRemote
import com.audiobrowser.silentWavUri
import com.audiobrowser.util.TrackFactory
import com.margelo.nitro.audiobrowser.LoopRange
import com.margelo.nitro.audiobrowser.PlaybackPlayWhenReadyChangedEvent
import com.margelo.nitro.audiobrowser.RemoteOutputsOptions
import com.margelo.nitro.audiobrowser.RepeatMode
import java.lang.reflect.Proxy
import java.time.Duration
import java.util.concurrent.TimeUnit
import kotlin.coroutines.CoroutineContext
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.serialization.json.*
import org.junit.After
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowSystemClock

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [28])
class LoopRangeCaseTest {
  @get:Rule val folder = TemporaryFolder()
  private val application = RuntimeEnvironment.getApplication()
  private val cast = FakeRemote(Looper.getMainLooper())
  private val sonos = FakeRemote(Looper.getMainLooper())
  private val resolutions =
    object : CoroutineDispatcher() {
      var held = false
      val waiting = mutableListOf<Runnable>()

      override fun dispatch(context: CoroutineContext, block: Runnable) {
        if (held) waiting += block else block.run()
      }

      fun resume() {
        held = false
        val queued = waiting.toList()
        waiting.clear()
        queued.forEach { it.run() }
      }
    }
  private val player =
    Player(
      application,
      castRemote = { _, _ -> cast },
      sonosRemote = { _, _ -> sonos },
      remoteResolveContext = resolutions,
    )

  @After fun release() = player.destroy()

  /** @canon-cases spec/loop-range-cases.json */
  @Test
  fun `the real Player satisfies the shared Loop Range contract`() {
    val file =
      Json.parseToJsonElement(
          checkNotNull(javaClass.getResource("/loop-range-cases.json")).readText()
        )
        .jsonObject
    player.setup(PlayerSetupOptions())
    player.exoPlayer.trackSelectionParameters =
      player.exoPlayer.trackSelectionParameters
        .buildUpon()
        .setTrackTypeDisabled(C.TRACK_TYPE_AUDIO, true)
        .build()
    goOnline(application)
    val src = folder.silentWavUri(Duration.ofSeconds(30))
    for (entry in file.getValue("cases").jsonArray) {
      val case = entry.jsonObject
      if (case["platforms"]?.jsonArray?.none { it.jsonPrimitive.content == "android" } == true)
        continue
      val name = case.getValue("name").jsonPrimitive.content
      player.pause()
      player.clearLoopRange()
      var changes = 0
      var sleepChanges = 0
      var reportedIntent: Boolean? = null
      player.sleepTimer.clear()
      player.repeatMode = RepeatMode.OFF
      player.callbacks =
        Proxy.newProxyInstance(Callbacks::class.java.classLoader, arrayOf(Callbacks::class.java)) {
          _,
          method,
          args ->
          if (method.name == "onLoopRangeChanged") changes++
          if (method.name == "onSleepTimerChanged") sleepChanges++
          if (method.name == "onPlaybackPlayWhenReadyChanged")
            reportedIntent = (args!![0] as PlaybackPlayWhenReadyChangedEvent).playWhenReady
          if (method.returnType == Boolean::class.javaPrimitiveType) false else null
        } as Callbacks
      player.exoPlayer.clearMediaItems()
      if (case["track"] !is JsonNull) {
        val live = case["track"]?.jsonObject?.get("live")?.jsonPrimitive?.boolean
        player.exoPlayer.setMediaItems(
          listOf(TrackFactory.toMedia3(TestFixtures.track(src = src, live = live)))
        )
      }
      if (case["track"] !is JsonNull && case["durationKnown"]?.jsonPrimitive?.boolean != false) {
        player.exoPlayer.prepare()
        until("ready") {
          player.exoPlayer.playbackState == androidx.media3.common.Player.STATE_READY
        }
      }
      fun track(id: String) = TestFixtures.track(id = id, src = src)
      for (element in case.getValue("steps").jsonArray) {
        val step = element.jsonObject
        var cleared: Boolean? = null
        var caughtError: Exception? = null
        try {
          when (step.getValue("action").jsonPrimitive.content) {
            "sleepAfter" ->
              player.sleepTimer.setAfter(step.getValue("seconds").jsonPrimitive.double)
            "repeat" ->
              player.repeatMode =
                RepeatMode.valueOf(step.getValue("mode").jsonPrimitive.content.uppercase())
            "sleepAtTrackEnd" -> player.sleepTimer.setEndOfTrack()
            "advanceToPause" -> {
              repeat((step.getValue("seconds").jsonPrimitive.double * 100).toInt()) {
                if (player.playWhenReady) advance(0.01)
              }
              assertFalse(name + ": playback must pause", player.playWhenReady)
            }
            "beginRemoteOutput" -> {
              resolutions.held = true
              player.setup(
                PlayerSetupOptions(
                  remoteOutputs =
                    RemoteOutputsOptions(
                      cast = true,
                      castReceiverApplicationId = null,
                      sonos = true,
                    )
                )
              )
              (if (step.getValue("output").jsonPrimitive.content == "cast") cast else sonos)
                .startSession()
              settle()
              assertTrue(
                name + ": local output remains active during resolution",
                player.localEngine.isActive,
              )
            }
            "cancelRemoteOutput" -> {
              cast.endSession()
              sonos.endSession()
              resolutions.resume()
              settle()
              assertTrue(name + ": cancelled handover stays local", player.localEngine.isActive)
            }
            "remoteOutput" -> {
              when (val output = step.getValue("output").jsonPrimitive.content) {
                "local" -> {
                  cast.endSession()
                  sonos.endSession()
                  until("local output") { player.localEngine.isActive }
                  settle()
                }
                "cast",
                "sonos" -> {
                  player.setup(
                    PlayerSetupOptions(
                      remoteOutputs =
                        RemoteOutputsOptions(
                          cast = true,
                          castReceiverApplicationId = null,
                          sonos = true,
                        )
                    )
                  )
                  (if (output == "cast") cast else sonos).startSession()
                  until("Remote Output") { !player.localEngine.isActive }
                  settle()
                }
                else -> error("Unknown output $output")
              }
            }
            "queue" -> {
              player.setQueue(
                step
                  .getValue("tracks")
                  .jsonArray
                  .map { track(it.jsonPrimitive.content) }
                  .toTypedArray(),
                step["index"]?.jsonPrimitive?.int ?: 0,
              )
              settle()
            }
            "next" -> {
              player.next()
              settle()
            }
            "previous" -> {
              player.previous()
              settle()
            }
            "skip" -> {
              player.skipTo(step.getValue("index").jsonPrimitive.int)
              settle()
            }
            "loadTrack" -> {
              player.load(track(step.getValue("trackId").jsonPrimitive.content))
              settle()
            }
            "endTrack" -> advance(1.6)
            "restore" -> {
              player.restore(
                PlaybackStateStore.PersistedState(
                  track = checkNotNull(player.currentTrack),
                  positionMs = 0,
                  repeatMode = RepeatMode.OFF,
                  shuffleEnabled = false,
                  playbackSpeed = 1f,
                  queue = player.tracks.toList(),
                  queueIndex = player.currentIndex,
                ),
                null,
                restoreRepeatMode = true,
                restoreShuffle = true,
              )
              settle()
            }
            "favorite" -> {
              player.setActiveTrackFavorited(true)
              settle()
            }
            "set" -> {
              val r = step.getValue("range").jsonObject
              player.setLoopRange(
                LoopRange(
                  r.getValue("start").jsonPrimitive.double,
                  r.getValue("end").jsonPrimitive.double,
                )
              )
            }
            "clear" -> cleared = player.clearLoopRange()
            "seek" -> {
              player.exoPlayer.seekTo(
                (step.getValue("position").jsonPrimitive.double * 1000).toLong()
              )
              settle()
            }
            "play" -> {
              player.play()
              until("playing") { player.exoPlayer.isPlaying }
            }
            "advanceToLoop" -> {
              var previous = player.exoPlayer.currentPosition
              var looped = false
              repeat((step.getValue("seconds").jsonPrimitive.double * 100).toInt()) {
                if (!looped) {
                  advance(0.01)
                  val position = player.exoPlayer.currentPosition
                  if (position < previous - 1) looped = true
                  previous = position
                }
              }
              assertTrue(name + ": playback must loop", looped)
            }
            "prepare" -> {
              player.exoPlayer.prepare()
              until("ready") {
                player.exoPlayer.playbackState == androidx.media3.common.Player.STATE_READY
              }
            }
            "seekBy" -> {
              player.seekBy(
                (step.getValue("offset").jsonPrimitive.double * 1000).toLong(),
                TimeUnit.MILLISECONDS,
              )
              settle()
            }
            "remoteSeek" -> {
              player.forwardingPlayer.seekTo(
                (step.getValue("position").jsonPrimitive.double * 1000).toLong()
              )
              settle()
            }
            "advance" -> advance(step.getValue("seconds").jsonPrimitive.double)
            else -> error("$name: unknown action $step")
          }
        } catch (error: Exception) {
          caughtError = error
        }
        if (step["expect"]?.jsonObject?.containsKey("error") != true) assertNull(name, caughtError)
        step["expect"]?.jsonObject?.forEach { (key, value) ->
          when (key) {
            "repeatMode" ->
              assertEquals(name, value.jsonPrimitive.content, player.repeatMode.name.lowercase())
            "playWhenReady" -> {
              assertEquals(name, value.jsonPrimitive.boolean, player.playWhenReady)
              assertEquals(name + ": intent event", value.jsonPrimitive.boolean, reportedIntent)
            }
            "sleepChanges" -> assertEquals(name, value.jsonPrimitive.int, sleepChanges)
            "sleepTimer" ->
              if (value is JsonNull) assertTrue(name, player.sleepTimer.get().isFirst)
              else if (value.jsonPrimitive.content == "time")
                assertTrue(name, player.sleepTimer.get().isSecond)
              else assertTrue(name, player.sleepTimer.get().isThird)
            "activeTrack" ->
              assertEquals(
                name,
                if (value is JsonNull) null else value.jsonPrimitive.content,
                player.currentTrack?.id,
              )
            "error" ->
              assertTrue(
                name + ": " + caughtError?.message,
                caughtError?.message?.contains(value.jsonPrimitive.content) == true,
              )
            "positionAtLeast" ->
              assertTrue(
                name,
                player.exoPlayer.currentPosition / 1000.0 >= value.jsonPrimitive.double,
              )
            "positionAtMost" ->
              assertTrue(
                name,
                player.exoPlayer.currentPosition / 1000.0 <= value.jsonPrimitive.double,
              )
            "position" ->
              assertEquals(
                name,
                value.jsonPrimitive.double,
                player.exoPlayer.currentPosition / 1000.0,
                0.25,
              )
            "changes" -> assertEquals(name, value.jsonPrimitive.int, changes)
            "cleared" -> assertEquals(name, value.jsonPrimitive.boolean, cleared)
            "range" ->
              if (value is JsonNull) assertNull(name, player.getLoopRange())
              else {
                val r = checkNotNull(player.getLoopRange())
                assertEquals(
                  name,
                  value.jsonObject.getValue("start").jsonPrimitive.double,
                  r.start,
                  0.0,
                )
                assertEquals(
                  name,
                  value.jsonObject.getValue("end").jsonPrimitive.double,
                  r.end,
                  0.0,
                )
              }
            else -> error("$name: unknown expectation $key")
          }
        }
      }
    }
  }

  private fun settle() {
    repeat(5) {
      Thread.sleep(10)
      shadowOf(Looper.getMainLooper()).idle()
    }
  }

  private fun advance(seconds: Double) {
    repeat((seconds * 100).toInt()) {
      ShadowSystemClock.advanceBy(Duration.ofMillis(10))
      shadowOf(player.exoPlayer.playbackLooper).idle()
      Thread.sleep(10)
      shadowOf(Looper.getMainLooper()).idle()
    }
    settle()
  }

  private fun until(what: String, condition: () -> Boolean) {
    val deadline = System.nanoTime() + 10_000_000_000
    while (!condition()) {
      if (System.nanoTime() > deadline) fail("timed out waiting for $what")
      advance(0.01)
    }
  }
}
