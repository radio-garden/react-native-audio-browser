package com.audiobrowser.util

import android.media.audiofx.Equalizer
import org.junit.Test
import org.junit.runner.RunWith
import org.mockito.Mockito.doThrow
import org.mockito.Mockito.mockConstruction
import org.mockito.Mockito.verify
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class EqualizerManagerTest {
  /** @canon spec-android-equalizer-commands-complete-off-main */
  @Test
  fun `a refused enable write is contained and the effect can still be released`() {
    mockConstruction(Equalizer::class.java).use { construction ->
      val manager = EqualizerManager(42)
      val platform = construction.constructed().single()
      doThrow(IllegalStateException("effect refused")).`when`(platform).setEnabled(true)
      try {
        manager.setEnabled(true)
        verify(platform).setEnabled(true)
      } finally {
        manager.release()
      }
      verify(platform).release()
    }
  }
}
