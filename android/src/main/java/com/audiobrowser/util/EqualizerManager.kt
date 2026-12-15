package com.audiobrowser.util

import android.media.audiofx.Equalizer
import com.audiobrowser.model.EqualizerDescription
import com.audiobrowser.player.EqualizerEffect
import timber.log.Timber

/** The platform [Equalizer] on one audio session; throws when the device refuses to create one. */
internal class EqualizerManager(override val audioSessionId: Int) : EqualizerEffect {
  private val equalizer = Equalizer(0, audioSessionId).apply { enabled = false }

  // Some devices return preset names with trailing NUL characters.
  private fun cleanPresetName(name: String): String {
    return name.trim().replace("\u0000", "")
  }

  private fun presetName(index: Int) = cleanPresetName(equalizer.getPresetName(index.toShort()))

  override fun describe(): EqualizerDescription? {
    val eq = equalizer

    return try {
      val bands = (0 until eq.numberOfBands).map { it.toShort() }
      fun levels() = bands.map { eq.getBandLevel(it).toDouble() }
      val initialPreset = runCatching { eq.currentPreset.toInt() }.getOrNull()?.takeIf { it >= 0 }
      val initialLevels = levels()
      val presetLevels =
        (0 until eq.numberOfPresets).map { preset ->
          eq.usePreset(preset.toShort())
          levels()
        }
      EqualizerDescription(
        centerFrequencies = bands.map { eq.getCenterFreq(it).toDouble() },
        lowerLevelLimit = eq.bandLevelRange[0].toDouble(),
        upperLevelLimit = eq.bandLevelRange[1].toDouble(),
        presets = (0 until eq.numberOfPresets).map(::presetName),
        presetLevels = presetLevels,
        initialPreset = initialPreset?.let(::presetName),
        initialLevels = initialLevels,
      )
    } catch (e: Exception) {
      Timber.e(e, "Failed to describe the equalizer")
      null
    }
  }

  override fun setEnabled(enabled: Boolean) {
    try {
      equalizer.enabled = enabled
    } catch (e: Exception) {
      Timber.e(e, "Failed to turn the equalizer ${if (enabled) "on" else "off"}")
    }
  }

  /** Matches [presetName] case-insensitively; an unknown name changes nothing. */
  override fun setPreset(presetName: String) {
    try {
      val presetIndex =
        (0 until equalizer.numberOfPresets).firstOrNull {
          presetName(it).equals(presetName, ignoreCase = true)
        } ?: return
      equalizer.usePreset(presetIndex.toShort())
    } catch (e: Exception) {
      Timber.e(e, "Failed to apply preset: $presetName")
    }
  }

  /** [levels] are millibels, one per band. */
  override fun setLevels(levels: DoubleArray) {
    try {
      levels.forEachIndexed { index, level ->
        equalizer.setBandLevel(index.toShort(), level.toInt().toShort())
      }
    } catch (e: Exception) {
      Timber.e(e, "Failed to apply custom levels")
    }
  }

  override fun release() {
    try {
      equalizer.release()
    } catch (e: Exception) {
      Timber.e(e, "Failed to release equalizer")
    }
  }
}
