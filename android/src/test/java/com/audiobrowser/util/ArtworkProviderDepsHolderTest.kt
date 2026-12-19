package com.audiobrowser.util

import android.graphics.Bitmap
import com.audiobrowser.browser.BrowseArtworkRegistry
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import org.junit.After
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment

@RunWith(RobolectricTestRunner::class)
class ArtworkProviderDepsHolderTest {
  private fun deps() =
    ArtworkProviderDeps(
      loader =
        CoilArtworkLoader(
          RuntimeEnvironment.getApplication(),
          FakeImageLoader(
            RuntimeEnvironment.getApplication(),
            Bitmap.createBitmap(1, 1, Bitmap.Config.RGB_565),
          ) {},
        ),
      registry = BrowseArtworkRegistry(),
      scope = CoroutineScope(Dispatchers.Unconfined),
      resolveBrowseArtwork = { _, _ -> null },
    )

  @After
  fun tearDown() =
    ArtworkProviderDepsHolder.get()?.let { ArtworkProviderDepsHolder.clearIf(it) } ?: Unit

  @Test
  fun `get returns what was set`() {
    val d = deps()
    ArtworkProviderDepsHolder.set(d)
    assertSame(d, ArtworkProviderDepsHolder.get())
  }

  @Test
  fun `clearIf only clears the matching instance`() {
    val first = deps()
    val second = deps()
    ArtworkProviderDepsHolder.set(first)
    ArtworkProviderDepsHolder.set(second)
    ArtworkProviderDepsHolder.clearIf(first)
    assertSame(second, ArtworkProviderDepsHolder.get())
    ArtworkProviderDepsHolder.clearIf(second)
    assertNull(ArtworkProviderDepsHolder.get())
  }
}
