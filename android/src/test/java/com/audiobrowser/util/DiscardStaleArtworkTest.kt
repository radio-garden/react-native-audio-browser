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

  private fun writeArtwork(dir: File, name: String, lastModifiedMs: Long = 10_000L): File {
    dir.mkdirs()
    return File(dir, name).apply {
      writeText("png")
      setLastModified(lastModifiedMs)
    }
  }

  @Test
  fun `fresh cached png files survive startup cleanup while expired ones are removed`() = runTest {
    val now = ArtworkContentProvider.MAX_CACHE_AGE_MS + 100_000L
    val artworkDir = File(cacheDir, ArtworkContentProvider.ARTWORK_SUBDIR)
    writeArtwork(artworkDir, "fresh.png", lastModifiedMs = now - 1_000L)
    writeArtwork(
      artworkDir,
      "expired.png",
      lastModifiedMs = now - ArtworkContentProvider.MAX_CACHE_AGE_MS - 1L,
    )

    ArtworkContentProvider.cleanUpArtworkCache(
      cacheDir,
      CoroutineScope(StandardTestDispatcher(testScheduler)),
      nowMs = { now },
    )
    advanceUntilIdle()

    assertEquals(listOf("fresh.png"), filesUnderCache())
  }

  @Test
  fun `only old tmp files and superseded artwork directories are removed`() = runTest {
    val now = ArtworkContentProvider.MAX_CACHE_AGE_MS + 100_000L
    val artworkDir = File(cacheDir, ArtworkContentProvider.ARTWORK_SUBDIR)
    writeArtwork(artworkDir, "kept.png", lastModifiedMs = now - 1_000L)
    writeArtwork(artworkDir, "inflight.png.tmp", lastModifiedMs = now - 1_000L)
    writeArtwork(
      artworkDir,
      "orphan.png.tmp",
      lastModifiedMs = now - ArtworkContentProvider.TMP_MAX_AGE_MS - 1L,
    )
    writeArtwork(File(cacheDir, "audiobrowser-artwork"), "unversioned.png")
    writeArtwork(File(cacheDir, "audiobrowser-artwork-stale-1"), "left.png")

    ArtworkContentProvider.cleanUpArtworkCache(
      cacheDir,
      CoroutineScope(StandardTestDispatcher(testScheduler)),
      nowMs = { now },
    )
    advanceUntilIdle()

    assertEquals(listOf("inflight.png.tmp", "kept.png"), filesUnderCache())
  }
}
