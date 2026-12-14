package com.audiobrowser.player

import android.os.Handler
import android.os.Looper
import androidx.media3.common.C
import com.audiobrowser.util.EqualizerManager
import com.margelo.nitro.audiobrowser.EqualizerSettings
import java.util.concurrent.Executor
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.asExecutor
import timber.log.Timber

internal interface EqualizerEffect {
  val audioSessionId: Int

  fun getSettings(): EqualizerSettings?

  fun setOnSettingsChanged(callback: (EqualizerSettings) -> Unit)

  fun setEnabled(enabled: Boolean)

  fun setPreset(presetName: String)

  fun setLevels(levels: DoubleArray)

  fun release()
}

/**
 * Serializes effect IPC off main. Settings are the last completed snapshot, null before creation;
 * changes arrive on main after the effect applies them. Release fences queued work and callbacks.
 */
@OptIn(ExperimentalCoroutinesApi::class)
internal class EqualizerController(
  private val onSettingsChanged: (EqualizerSettings) -> Unit,
  private val worker: Executor = Dispatchers.IO.limitedParallelism(1).asExecutor(),
  private val post: ((() -> Unit) -> Unit) = { Handler(Looper.getMainLooper()).post(it) },
  createEffect: (Int) -> EqualizerEffect = { EqualizerManager(it) },
) {
  @Volatile private var released = false
  @Volatile private var snapshot: EqualizerSettings? = null
  private val session = EqualizerSession(::publish, createEffect, isReleased = { released })

  fun initialize(audioSessionId: Int) = enqueue { session.initialize(audioSessionId) }

  fun onAudioSessionChanged(audioSessionId: Int) = enqueue {
    session.onAudioSessionChanged(audioSessionId)
  }

  fun getSettings(): EqualizerSettings? = if (released) null else snapshot?.copyArrays()

  fun setEnabled(enabled: Boolean) = enqueue { session.setEnabled(enabled) }

  fun setPreset(preset: String) = enqueue { session.setPreset(preset) }

  fun setLevels(levels: DoubleArray) {
    val owned = levels.copyOf()
    enqueue { session.setLevels(owned) }
  }

  fun release() {
    if (released) return
    released = true
    snapshot = null
    worker.execute {
      try {
        session.release()
      } finally {
        snapshot = null
      }
    }
  }

  private fun enqueue(command: () -> Unit) {
    if (released) return
    worker.execute {
      if (!released) {
        try {
          command()
        } catch (e: Exception) {
          Timber.w(e, "Failed to update equalizer")
        }
      }
    }
  }

  private fun publish(settings: EqualizerSettings) {
    if (released) return
    val owned = settings.copyArrays()
    snapshot = owned
    post { if (!released) onSettingsChanged(owned.copyArrays()) }
  }
}

private fun EqualizerSettings.copyArrays() =
  copy(
    bandLevels = bandLevels.copyOf(),
    centerBandFrequencies = centerBandFrequencies.copyOf(),
    presets = presets.copyOf(),
  )

private class EqualizerSession(
  private val onSettingsChanged: (EqualizerSettings) -> Unit,
  private val createEffect: (Int) -> EqualizerEffect,
  private val isReleased: () -> Boolean,
) {
  private var effect: EqualizerEffect? = null

  // For the next effect. A preset and custom levels exclude each other: the last one set wins, as
  // on a live effect.
  private var pendingPreset: String? = null
  private var pendingLevels: DoubleArray? = null
  private var pendingEnabled: Boolean? = null

  /** An unset session defers the effect to the first [onAudioSessionChanged]. */
  fun initialize(audioSessionId: Int) {
    if (audioSessionId == C.AUDIO_SESSION_ID_UNSET) {
      Timber.d("Skipping equalizer init - no audio session yet, will init on first playback")
      return
    }
    install(audioSessionId)
  }

  /**
   * Moves the settings to a fresh effect on [newAudioSessionId]; the same session is a no-op. An
   * unset session (playback on a remote output) keeps the effect on the local session, which it
   * equalizes again on the way back: an effect on session 0 would equalize the whole device.
   */
  fun onAudioSessionChanged(newAudioSessionId: Int) {
    if (newAudioSessionId == C.AUDIO_SESSION_ID_UNSET) return
    val old = effect
    if (old != null && old.audioSessionId == newAudioSessionId) return

    old?.let {
      it.getSettings()?.let(::remember)
      it.release()
      effect = null
    }
    install(newAudioSessionId)
  }

  fun release() {
    val ended = effect
    effect = null
    pendingPreset = null
    pendingLevels = null
    pendingEnabled = null
    ended?.release()
  }

  fun setEnabled(enabled: Boolean) {
    val effect = effect
    if (effect == null) {
      pendingEnabled = enabled
      return
    }
    effect.setEnabled(enabled)
  }

  fun setPreset(preset: String) {
    val effect = effect
    if (effect == null) {
      rememberPreset(preset)
      return
    }
    effect.setPreset(preset)
  }

  fun setLevels(levels: DoubleArray) {
    val effect = effect
    if (effect == null) {
      rememberLevels(levels)
      return
    }
    effect.setLevels(levels)
  }

  private fun install(audioSessionId: Int) {
    if (isReleased()) return
    val created =
      try {
        createEffect(audioSessionId)
      } catch (e: Exception) {
        Timber.e(e, "Failed to initialize equalizer")
        // The pending settings stay for the next attempt.
        return
      }
    if (isReleased()) {
      created.release()
      return
    }
    effect = created
    Timber.d("Equalizer initialized with session ID: $audioSessionId")

    for (restore in
      listOf<() -> Unit>(
        { pendingPreset?.let(created::setPreset) },
        { pendingLevels?.let(created::setLevels) },
        { pendingEnabled?.let(created::setEnabled) },
      )) {
      if (isReleased()) {
        release()
        return
      }
      try {
        restore()
      } catch (e: Exception) {
        Timber.w(e, "Failed to restore equalizer setting")
      }
    }
    pendingPreset = null
    pendingLevels = null
    pendingEnabled = null

    if (isReleased()) {
      release()
      return
    }
    // Wired after the restore, so its intermediate steps never reach the caller.
    created.setOnSettingsChanged(onSettingsChanged)
    // Always announced: the caller reads the settings once at startup, often before any effect
    // exists, and nothing else tells it one does now.
    if (!isReleased()) created.getSettings()?.let(onSettingsChanged)
  }

  private fun remember(settings: EqualizerSettings) {
    val preset = settings.activePreset
    if (preset != null) {
      rememberPreset(preset)
    } else {
      rememberLevels(settings.bandLevels)
    }
    pendingEnabled = settings.enabled
  }

  private fun rememberPreset(preset: String) {
    pendingPreset = preset
    pendingLevels = null
  }

  private fun rememberLevels(levels: DoubleArray) {
    pendingLevels = levels
    pendingPreset = null
  }
}
