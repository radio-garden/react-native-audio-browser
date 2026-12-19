package com.audiobrowser.extension

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ClampedVolumeTest {
  @Test
  fun `keeps a level in range`() {
    assertEquals(0f, clampedVolume(0.0))
    assertEquals(0.25f, clampedVolume(0.25))
    assertEquals(1f, clampedVolume(1.0))
  }

  @Test
  fun `raises a level below zero to silence`() {
    assertEquals(0f, clampedVolume(-0.5))
    assertEquals(0f, clampedVolume(Double.NEGATIVE_INFINITY))
  }

  @Test
  fun `lowers a level above one to full`() {
    assertEquals(1f, clampedVolume(1.5))
    assertEquals(1f, clampedVolume(Double.POSITIVE_INFINITY))
  }

  @Test
  fun `has no volume for NaN`() {
    assertNull(clampedVolume(Double.NaN))
  }
}
