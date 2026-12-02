package com.audiobrowser.util

import java.io.File
import java.nio.file.Files
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class DiscardStaleArtworkTest {
  private lateinit var cacheDir: File

  @Before
  fun setUp() {
    cacheDir = Files.createTempDirectory("clean-up-artwork-cache").toFile()
  }

  @After
  fun tearDown() {
    cacheDir.deleteRecursively()
  }

  private fun filesUnderCache(): List<String> =
    cacheDir.walkTopDown().filter { it.isFile }.map { it.name }.sorted().toList()

  private fun writeArtwork(dir: File, name: String) {
    dir.mkdirs()
    File(dir, name).writeText("png")
  }

  @Test
  fun `cached png files survive startup cleanup`() = runTest {
    val artworkDir = File(cacheDir, ArtworkContentProvider.ARTWORK_SUBDIR)
    writeArtwork(artworkDir, "a.png")
    writeArtwork(artworkDir, "b.png")

    ArtworkContentProvider.cleanUpArtworkCache(
      cacheDir,
      CoroutineScope(StandardTestDispatcher(testScheduler)),
    )
    advanceUntilIdle()

    assertEquals(listOf("a.png", "b.png"), filesUnderCache())
  }

  @Test
  fun `orphaned tmp files and legacy stale directories are removed`() = runTest {
    val artworkDir = File(cacheDir, ArtworkContentProvider.ARTWORK_SUBDIR)
    writeArtwork(artworkDir, "kept.png")
    writeArtwork(artworkDir, "partial.png.tmp")
    writeArtwork(File(cacheDir, "${ArtworkContentProvider.ARTWORK_SUBDIR}-stale-1"), "left.png")

    ArtworkContentProvider.cleanUpArtworkCache(
      cacheDir,
      CoroutineScope(StandardTestDispatcher(testScheduler)),
    )
    advanceUntilIdle()

    assertEquals(listOf("kept.png"), filesUnderCache())
  }
}
