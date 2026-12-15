package com.audiobrowser.player

import android.os.Handler
import android.os.Looper
import androidx.media3.common.C
import com.audiobrowser.model.EqualizerDescription
import com.audiobrowser.util.EqualizerManager
import com.margelo.nitro.audiobrowser.EqualizerSettings
import java.util.concurrent.Executor
import java.util.concurrent.Executors
import timber.log.Timber

internal interface EqualizerEffect {
  val audioSessionId: Int

  fun getSettings(): EqualizerSettings?

  /** What the device offers. Tries each preset, so only for an effect about to be released. */
  fun describe(): EqualizerDescription?

  fun setOnSettingsChanged(callback: (EqualizerSettings) -> Unit)

  fun setEnabled(enabled: Boolean)

  fun setPreset(presetName: String)

  fun setLevels(levels: DoubleArray)

  fun release()
}

/**
 * The player's equalizer. An effect exists only while the equalizer is on and the player has an
 * audio session; while off, the settings come from the device's [EqualizerDescription], stored
 * across launches, and the values last set. With no description stored, the first session gets an
 * effect that only describes the device and is released at once. An effect binds to a single
 * session, so a session change moves the values to a fresh one.
 *
 * Every call on an effect, and the description's load, runs on [worker]: each waits on the audio
 * server or the disk, which a busy device answers slowly. The methods return at once; [getSettings]
 * answers from the settings [worker] last made, and each change reaches [onSettingsChanged] on
 * [main].
 */
internal class EqualizerController(
  private val onSettingsChanged: (EqualizerSettings) -> Unit,
  private val loadDescription: () -> EqualizerDescription?,
  private val saveDescription: (EqualizerDescription) -> Unit,
  private val createEffect: (Int) -> EqualizerEffect = { EqualizerManager(it) },
  private val worker: Executor = effectThread,
  private val main: Executor = Executor(Handler(Looper.getMainLooper())::post),
) {

  // Touched on [worker] only.
  private var description: EqualizerDescription? = null
  private var audioSessionId: Int? = null
  private var effect: EqualizerEffect? = null
  private var enabled = false
  // The values while there is no effect. A preset and custom levels exclude each other: the last
  // one set wins, as on a live effect. Neither set means the device's initial ones.
  private var preset: String? = null
  private var levels: DoubleArray? = null

  @Volatile private var settings: EqualizerSettings? = null

  init {
    worker.execute {
      description = loadDescription()
      announceValues()
    }
  }

  /** An unset session defers the effect to the first [onAudioSessionChanged]. */
  fun initialize(audioSessionId: Int) = onAudioSessionChanged(audioSessionId)

  /**
   * Moves the values to a fresh effect on [newAudioSessionId]; the same session is a no-op. An
   * unset session (playback on a remote output) keeps the effect on the local session, which it
   * equalizes again on the way back: an effect on session 0 would equalize the whole device.
   */
  fun onAudioSessionChanged(newAudioSessionId: Int) {
    if (newAudioSessionId == C.AUDIO_SESSION_ID_UNSET) return
    worker.execute {
      if (audioSessionId == newAudioSessionId) return@execute
      audioSessionId = newAudioSessionId
      dropEffect()
      if (description == null) describeDevice(newAudioSessionId)
      if (enabled) install(newAudioSessionId)
    }
  }

  fun release() {
    worker.execute {
      effect?.release()
      effect = null
      settings = null
    }
  }

  /** Null until the device's equalizer is known. */
  fun getSettings(): EqualizerSettings? = settings

  fun setEnabled(enabled: Boolean) {
    worker.execute {
      if (this.enabled == enabled) return@execute
      this.enabled = enabled
      val session = audioSessionId
      if (enabled && session != null) {
        install(session)
      } else {
        dropEffect()
        announceValues()
      }
    }
  }

  fun setPreset(preset: String) {
    worker.execute {
      val effect = effect
      if (effect != null) {
        effect.setPreset(preset)
        return@execute
      }
      val known = description?.presets?.firstOrNull { it.equals(preset, ignoreCase = true) }
      if (description != null && known == null) {
        Timber.w("Preset not found: $preset")
        return@execute
      }
      this.preset = known ?: preset
      levels = null
      announceValues()
    }
  }

  fun setLevels(levels: DoubleArray) {
    worker.execute {
      val effect = effect
      if (effect != null) {
        effect.setLevels(levels)
        return@execute
      }
      this.levels = levels
      preset = null
      announceValues()
    }
  }

  // Keeps the effect's values for the next one.
  private fun dropEffect() {
    val old = effect ?: return
    old.getSettings()?.let { current ->
      preset = current.activePreset
      levels = if (current.activePreset == null) current.bandLevels else null
    }
    old.release()
    effect = null
  }

  private fun describeDevice(audioSessionId: Int) {
    val probe =
      try {
        createEffect(audioSessionId)
      } catch (e: Exception) {
        Timber.e(e, "Failed to create an equalizer to describe")
        return
      }
    try {
      probe.describe()?.let {
        description = it
        saveDescription(it)
      }
    } finally {
      probe.release()
    }
    announceValues()
  }

  private fun install(audioSessionId: Int) {
    val created =
      try {
        createEffect(audioSessionId)
      } catch (e: Exception) {
        Timber.e(e, "Failed to initialize equalizer")
        // The values stay for the next session.
        return
      }
    effect = created
    Timber.d("Equalizer initialized with session ID: $audioSessionId")

    preset?.let(created::setPreset)
    levels?.let(created::setLevels)
    created.setEnabled(true)

    // Wired after the values are applied, so their intermediate steps never reach the caller.
    created.setOnSettingsChanged(::announce)
    created.getSettings()?.let(::announce)
  }

  private fun announceValues() {
    val description = description ?: return
    val presetIndex = preset?.let(description.presets::indexOf)?.takeIf { it >= 0 }
    val untouched = preset == null && levels == null
    announce(
      EqualizerSettings(
        activePreset = if (untouched) description.initialPreset else preset,
        bandCount = description.centerFrequencies.size.toDouble(),
        bandLevels =
          levels
            ?: presetIndex?.let { description.presetLevels[it].toDoubleArray() }
            ?: description.initialLevels.toDoubleArray(),
        centerBandFrequencies = description.centerFrequencies.toDoubleArray(),
        enabled = enabled,
        lowerBandLevelLimit = description.lowerLevelLimit,
        presets = description.presets.toTypedArray(),
        upperBandLevelLimit = description.upperLevelLimit,
      )
    )
  }

  private fun announce(settings: EqualizerSettings) {
    this.settings = settings
    main.execute { onSettingsChanged(settings) }
  }

  private companion object {
    val effectThread: Executor =
      Executors.newSingleThreadExecutor { runnable ->
        Thread(runnable, "audiobrowser-equalizer").apply { isDaemon = true }
      }
  }
}
