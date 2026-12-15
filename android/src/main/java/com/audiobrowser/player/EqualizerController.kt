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

/** The platform equalizer on one audio session; it only receives values. */
internal interface EqualizerEffect {
  val audioSessionId: Int

  /** What the device offers. Tries each preset, so only for an effect about to be released. */
  fun describe(): EqualizerDescription?

  fun setEnabled(enabled: Boolean)

  fun setPreset(presetName: String)

  fun setLevels(levels: DoubleArray)

  fun release()
}

/**
 * The player's equalizer: its settings are the device's [EqualizerDescription], stored across
 * launches, and the values last set. An effect exists only while the equalizer is on and the player
 * has an audio session, and only receives those values. With no description stored, the first
 * session gets an effect that only describes the device, once per process, and is released at once.
 * An effect binds to a single session, so a session change moves the values to a fresh one.
 *
 * Every call on an effect, and the description's load, runs on [worker]: each waits on the audio
 * server or the disk, which a busy device answers slowly. The methods return at once; [getSettings]
 * answers from the settings [worker] last made, and each change reaches [onSettingsChanged] on
 * [main]. After [release], every call is ignored.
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
  private var describeTried = false
  private var audioSessionId: Int? = null
  private var effect: EqualizerEffect? = null
  private var enabled = false
  // A preset and custom levels exclude each other: the last one set wins. Neither set means the
  // device's initial ones.
  private var preset: String? = null
  private var levels: DoubleArray? = null

  @Volatile private var released = false
  @Volatile private var settings: EqualizerSettings? = null

  init {
    onWorker {
      description = loadDescription()
      announce()
    }
  }

  /** Null until the device's equalizer is known. */
  fun getSettings(): EqualizerSettings? = settings

  /**
   * Moves the effect to [newAudioSessionId]; the same session is a no-op. An unset session
   * (playback on a remote output) keeps the effect on the local session, which it equalizes again
   * on the way back: an effect on session 0 would equalize the whole device.
   */
  fun onAudioSessionChanged(newAudioSessionId: Int) {
    if (newAudioSessionId == C.AUDIO_SESSION_ID_UNSET) return
    onWorker {
      if (audioSessionId == newAudioSessionId) return@onWorker
      audioSessionId = newAudioSessionId
      releaseEffect()
      if (description == null && !describeTried) describeDevice(newAudioSessionId)
      if (enabled) install(newAudioSessionId)
    }
  }

  fun setEnabled(enabled: Boolean) {
    onWorker {
      if (this.enabled == enabled) return@onWorker
      this.enabled = enabled
      val session = audioSessionId
      if (enabled && session != null) install(session) else releaseEffect()
      announce()
    }
  }

  /** Matches [preset] case-insensitively; an unknown name is logged and changes nothing. */
  fun setPreset(preset: String) {
    onWorker {
      val presets = description?.presets
      val known = presets?.firstOrNull { it.equals(preset, ignoreCase = true) }
      if (presets != null && known == null) {
        Timber.w("Preset not found: $preset. Available presets: ${presets.joinToString()}")
        return@onWorker
      }
      this.preset = known ?: preset
      levels = null
      effect?.setPreset(this.preset!!)
      announce()
    }
  }

  /** [levels] are millibels, one per band; an array of any other length changes nothing. */
  fun setLevels(levels: DoubleArray) {
    onWorker {
      val bandCount = description?.centerFrequencies?.size
      if (bandCount != null && levels.size != bandCount) {
        Timber.w("Level array size ${levels.size} does not match band count $bandCount")
        return@onWorker
      }
      this.levels = levels
      preset = null
      effect?.setLevels(levels)
      announce()
    }
  }

  fun release() {
    onWorker {
      releaseEffect()
      released = true
      settings = null
    }
  }

  private fun onWorker(block: () -> Unit) {
    worker.execute { if (!released) block() }
  }

  private fun releaseEffect() {
    effect?.release()
    effect = null
  }

  private fun describeDevice(audioSessionId: Int) {
    describeTried = true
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
    announce()
  }

  // A refused effect turns the equalizer off, so the next request to turn it on tries again.
  private fun install(audioSessionId: Int) {
    val created =
      try {
        createEffect(audioSessionId)
      } catch (e: Exception) {
        Timber.e(e, "Failed to initialize equalizer")
        enabled = false
        announce()
        return
      }
    effect = created
    preset?.let(created::setPreset)
    levels?.let(created::setLevels)
    created.setEnabled(true)
  }

  private fun announce() {
    val description = description ?: return
    val presetIndex = preset?.let(description.presets::indexOf)?.takeIf { it >= 0 }
    val untouched = preset == null && levels == null
    val settings =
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
    this.settings = settings
    main.execute { if (!released) onSettingsChanged(settings) }
  }

  private companion object {
    val effectThread: Executor =
      Executors.newSingleThreadExecutor { runnable ->
        Thread(runnable, "audiobrowser-equalizer").apply { isDaemon = true }
      }
  }
}
