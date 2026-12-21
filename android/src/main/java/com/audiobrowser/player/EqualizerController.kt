package com.audiobrowser.player

import android.os.Handler
import android.os.Looper
import androidx.media3.common.C
import com.audiobrowser.model.EqualizerDescription
import com.audiobrowser.util.EqualizerManager
import com.margelo.nitro.audiobrowser.EqualizerSettings
import java.util.concurrent.Executor
import java.util.concurrent.Executors
import kotlin.math.roundToInt
import timber.log.Timber

/** The platform equalizer, bound to one audio session. */
internal interface EqualizerEffect {
  /**
   * What the device offers. Applies each preset in turn, so only for an effect about to be
   * released.
   */
  fun describe(): EqualizerDescription?

  fun setEnabled(enabled: Boolean)

  /** [index] is the preset's place in the [EqualizerDescription]. */
  fun setPreset(index: Int)

  /** [levels] are millibels, one per band. */
  fun setLevels(levels: DoubleArray)

  fun release()
}

/**
 * The player's equalizer: the device's [EqualizerDescription], stored across launches, and the
 * values last set. An effect exists only while the equalizer is on and the player has an audio
 * session, and only receives those values; a session change moves them to a fresh effect. With no
 * description stored, the first session gets an effect that only describes the device, once per
 * controller, released at once.
 *
 * Effect calls and the description's load run on [worker], since each waits on the audio server or
 * the disk. The methods return at once; [getSettings] answers from the settings [worker] last made,
 * and each change reaches [onSettingsChanged] on [main]. After [release], every call is ignored.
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
      fitValues()
      announce()
    }
  }

  /** Null until the device's equalizer is known, and after [release]. */
  fun getSettings(): EqualizerSettings? = settings.takeUnless { released }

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
      // A refusal here keeps the equalizer on: the next session tries again.
      if (enabled) install(newAudioSessionId)
    }
  }

  fun setEnabled(enabled: Boolean) {
    onWorker {
      if (this.enabled == enabled) return@onWorker
      this.enabled = enabled
      val session = audioSessionId
      if (!enabled) releaseEffect()
      // A refused effect turns the equalizer off, so the next request to turn it on tries again.
      else if (session != null && !install(session)) this.enabled = false
      announce()
    }
  }

  /**
   * Matches [preset] case-insensitively. Once the device is known, an unknown name is logged and
   * changes nothing; before, the name is held, and dropped when the device turns out to lack it.
   */
  fun setPreset(preset: String) {
    onWorker {
      val description = description
      if (description == null) {
        this.preset = preset
        levels = null
        return@onWorker
      }
      val index = description.presetIndex(preset)
      if (index == null) {
        Timber.w(
          "Preset not found: $preset. Available presets: ${description.presets.joinToString()}"
        )
        return@onWorker
      }
      this.preset = description.presets[index]
      levels = null
      effect?.setPreset(index)
      announce()
    }
  }

  /**
   * [levels] are millibels, one per band, rounded and held to the device's limits. Once the device
   * is known, an array of any other length, or with a value that is not finite, changes nothing;
   * before, the array is held, and dropped when the device turns out not to take it.
   */
  fun setLevels(levels: DoubleArray) {
    onWorker {
      val description = description
      if (description == null) {
        this.levels = levels
        preset = null
        return@onWorker
      }
      val fitted = description.fit(levels)
      if (fitted == null) {
        Timber.w("Levels ${levels.contentToString()} do not fit ${description.bandCount} bands")
        return@onWorker
      }
      this.levels = fitted
      preset = null
      effect?.setLevels(fitted)
      announce()
    }
  }

  fun release() {
    released = true
    settings = null
    worker.execute(::releaseEffect)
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
    fitValues()
    announce()
  }

  /**
   * False when the device refuses the effect. Before the device is described it creates none and
   * returns true: no value is fitted to it yet.
   */
  private fun install(audioSessionId: Int): Boolean {
    val description = description ?: return true
    val created =
      try {
        createEffect(audioSessionId)
      } catch (e: Exception) {
        Timber.e(e, "Failed to initialize equalizer")
        return false
      }
    effect = created
    preset?.let { description.presetIndex(it) }?.let(created::setPreset)
    levels?.let(created::setLevels)
    created.setEnabled(true)
    return true
  }

  private fun fitValues() {
    val description = description ?: return
    preset = preset?.let { description.presetIndex(it) }?.let(description.presets::get)
    levels = levels?.let { description.fit(it) }
  }

  private fun announce() {
    val description = description ?: return
    val presetIndex = preset?.let { description.presetIndex(it) }
    val untouched = preset == null && levels == null
    val settings =
      EqualizerSettings(
        activePreset = if (untouched) description.initialPreset else preset,
        bandCount = description.bandCount.toDouble(),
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

  private fun EqualizerDescription.presetIndex(name: String) =
    presets.indexOfFirst { it.equals(name, ignoreCase = true) }.takeIf { it >= 0 }

  private fun EqualizerDescription.fit(levels: DoubleArray): DoubleArray? =
    levels
      .takeIf { it.size == bandCount && it.all(Double::isFinite) }
      ?.map { it.roundToInt().toDouble().coerceIn(lowerLevelLimit, upperLevelLimit) }
      ?.toDoubleArray()

  private companion object {
    val effectThread: Executor =
      Executors.newSingleThreadExecutor { runnable ->
        Thread(runnable, "audiobrowser-equalizer").apply { isDaemon = true }
      }
  }
}
