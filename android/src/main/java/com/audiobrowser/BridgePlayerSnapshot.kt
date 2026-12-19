package com.audiobrowser

import com.margelo.nitro.audiobrowser.Playback
import com.margelo.nitro.audiobrowser.PlaybackState
import com.margelo.nitro.audiobrowser.PlayingState
import com.margelo.nitro.audiobrowser.Progress
import com.margelo.nitro.audiobrowser.RepeatMode
import com.margelo.nitro.audiobrowser.Track

internal data class BridgePlayerSnapshot(
  val progress: Progress = Progress(duration = 0.0, position = 0.0, buffered = 0.0),
  val playback: Playback = Playback(PlaybackState.NONE, null),
  val playing: PlayingState = PlayingState(playing = false, buffering = false),
  val playWhenReady: Boolean = false,
  val repeatMode: RepeatMode = RepeatMode.OFF,
  val shuffleEnabled: Boolean = false,
  val volume: Double = 1.0,
  val rate: Double = 1.0,
  val tracks: Array<Track> = emptyArray(),
  val queueVersion: Double = -1.0,
)
