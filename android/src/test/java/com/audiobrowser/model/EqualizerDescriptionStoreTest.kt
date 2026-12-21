package com.audiobrowser.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment

@RunWith(RobolectricTestRunner::class)
class EqualizerDescriptionStoreTest {
  private val context = RuntimeEnvironment.getApplication()

  private val description =
    EqualizerDescription(
      centerFrequencies = listOf(60.0, 14000.0),
      lowerLevelLimit = -1500.0,
      upperLevelLimit = 1500.0,
      presets = listOf("Normal", "Rock"),
      presetLevels = listOf(listOf(0.0, 0.0), listOf(500.0, 300.0)),
      initialPreset = null,
      initialLevels = listOf(0.0, 100.0),
    )

  @Test
  fun `the saved description loads as it was on the same build`() {
    EqualizerDescriptionStore.save(context, description, fingerprint = "build/a")

    assertEquals(description, EqualizerDescriptionStore.load(context, fingerprint = "build/a"))
  }

  @Test
  fun `a description saved on another build is not loaded`() {
    EqualizerDescriptionStore.save(context, description, fingerprint = "build/a")

    assertNull(EqualizerDescriptionStore.load(context, fingerprint = "build/b"))
  }

  @Test
  fun `an unreadable description loads nothing`() {
    context
      .getSharedPreferences("audio_browser_equalizer", android.content.Context.MODE_PRIVATE)
      .edit()
      .putString("description", "not a description")
      .commit()

    assertNull(EqualizerDescriptionStore.load(context, fingerprint = "build/a"))
  }

  @Test
  fun `nothing saved loads nothing`() {
    assertNull(EqualizerDescriptionStore.load(context, fingerprint = "build/a"))
  }
}
