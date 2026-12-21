package com.audiobrowser.model

import android.content.Context
import android.os.Build
import androidx.core.content.edit
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/**
 * What the device's equalizer offers, as a fresh effect reports it: one center frequency per band,
 * the level limits, and each preset with its band levels. Levels are millibels.
 */
@Serializable
internal data class EqualizerDescription(
  val centerFrequencies: List<Double>,
  val lowerLevelLimit: Double,
  val upperLevelLimit: Double,
  val presets: List<String>,
  val presetLevels: List<List<Double>>,
  val initialPreset: String?,
  val initialLevels: List<Double>,
) {
  val bandCount: Int
    get() = centerFrequencies.size
}

/**
 * The device's [EqualizerDescription], kept so a launch learns it without creating an effect. It
 * holds for one build of the system: an update may change the equalizer.
 */
internal object EqualizerDescriptionStore {
  private const val PREFS_NAME = "audio_browser_equalizer"
  private const val KEY_DESCRIPTION = "description"

  @Serializable
  private data class Stored(val fingerprint: String, val description: EqualizerDescription)

  private val json = Json { ignoreUnknownKeys = true }

  fun save(
    context: Context,
    description: EqualizerDescription,
    fingerprint: String = Build.FINGERPRINT,
  ) {
    prefs(context).edit {
      putString(
        KEY_DESCRIPTION,
        json.encodeToString(Stored.serializer(), Stored(fingerprint, description)),
      )
    }
  }

  /** Null when none is stored, it was stored on another build, or it is unreadable. */
  fun load(context: Context, fingerprint: String = Build.FINGERPRINT): EqualizerDescription? =
    prefs(context)
      .getString(KEY_DESCRIPTION, null)
      ?.let { runCatching { json.decodeFromString(Stored.serializer(), it) }.getOrNull() }
      ?.takeIf { it.fingerprint == fingerprint }
      ?.description

  private fun prefs(context: Context) =
    context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
}
