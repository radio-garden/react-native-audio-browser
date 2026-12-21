package com.audiobrowser.cast

import androidx.media3.cast.Cast
import androidx.media3.cast.CastParams
import com.google.android.gms.common.ConnectionResult
import com.google.android.gms.common.GoogleApiAvailability
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.mockito.ArgumentMatchers.any
import org.mockito.Mockito.doThrow
import org.mockito.Mockito.mock
import org.mockito.Mockito.mockStatic
import org.mockito.Mockito.times
import org.mockito.Mockito.verify
import org.mockito.Mockito.`when`
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment

@RunWith(RobolectricTestRunner::class)
class CreateCastRemoteTest {
  /** @canon spec-a-cast-that-fails-to-start-leaves-playback-on-the-phone */
  @Test
  fun `a Cast that fails to start leaves playback local`() {
    val availability = mock(GoogleApiAvailability::class.java)
    `when`(availability.isGooglePlayServicesAvailable(any())).thenReturn(ConnectionResult.SUCCESS)
    val cast = mock(Cast::class.java)
    doThrow(NullPointerException("Attempt to read from field 'packageName' on a null object"))
      .`when`(cast)
      .initialize(any(CastParams::class.java))

    mockStatic(GoogleApiAvailability::class.java).use { availabilityStatic ->
      availabilityStatic
        .`when`<GoogleApiAvailability> { GoogleApiAvailability.getInstance() }
        .thenReturn(availability)
      mockStatic(Cast::class.java).use { castStatic ->
        castStatic.`when`<Cast> { Cast.getSingletonInstance(any()) }.thenReturn(cast)

        assertNull(createCastRemote(RuntimeEnvironment.getApplication(), null))
      }
    }
  }

  @Test
  fun `a Cast that failed to start is started again at the next setup`() {
    val availability = mock(GoogleApiAvailability::class.java)
    `when`(availability.isGooglePlayServicesAvailable(any())).thenReturn(ConnectionResult.SUCCESS)
    val cast = mock(Cast::class.java)
    doThrow(NullPointerException()).`when`(cast).initialize(any(CastParams::class.java))

    mockStatic(GoogleApiAvailability::class.java).use { availabilityStatic ->
      availabilityStatic
        .`when`<GoogleApiAvailability> { GoogleApiAvailability.getInstance() }
        .thenReturn(availability)
      mockStatic(Cast::class.java).use { castStatic ->
        castStatic.`when`<Cast> { Cast.getSingletonInstance(any()) }.thenReturn(cast)

        createCastRemote(RuntimeEnvironment.getApplication(), null)
        createCastRemote(RuntimeEnvironment.getApplication(), null)

        verify(cast, times(2)).initialize(any(CastParams::class.java))
      }
    }
  }
}
