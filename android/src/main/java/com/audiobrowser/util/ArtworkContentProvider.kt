package com.audiobrowser.util

import android.content.ContentProvider
import android.content.ContentValues
import android.database.Cursor
import android.graphics.Bitmap
import android.net.Uri
import android.os.ParcelFileDescriptor
import com.audiobrowser.browser.ResolvedArtwork
import java.io.File
import java.io.IOException
import java.util.concurrent.Semaphore
import java.util.concurrent.TimeUnit
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import kotlinx.coroutines.withTimeoutOrNull
import timber.log.Timber

/**
 * Serves browse artwork to Android Auto and AAOS as PNG files. It is exported because both run in
 * another uid and Media3 issues no URI grant. So it never fetches a URL the caller supplies: the
 * URI carries an opaque token, and only a token in [com.audiobrowser.browser.BrowseArtworkRegistry]
 * whose URL is [ArtworkUris.isServable] resolves; anything else returns null.
 *
 * The response is an on-disk file in [ARTWORK_SUBDIR], not a pipe: the car's image loader seeks and
 * reads statSize, which a pipe reports as -1. The file doubles as the cache, keyed by token.
 */
class ArtworkContentProvider : ContentProvider() {

  private val gate = Semaphore(MAX_CONCURRENT)

  override fun onCreate(): Boolean = true

  override fun getType(uri: Uri): String = "image/png"

  override fun openFile(uri: Uri, mode: String): ParcelFileDescriptor? {
    val token = ArtworkUris.parseToken(uri) ?: return null
    val deps = CoilArtworkLoaderHolder.get() ?: return null
    val art: ResolvedArtwork = deps.registry.lookup(token) ?: return null
    val context = context ?: return null
    if (!ArtworkUris.isServable(Uri.parse(art.finalUrl), context.packageName)) return null

    val sizeHint = deps.artworkSizeHint()
    val cacheKey = if (sizeHint != null) "${token}_$sizeHint" else token
    val artworkDir = File(context.cacheDir, ARTWORK_SUBDIR)
    val file = File(artworkDir, "$cacheKey.png")
    val now = (nowMsOverride ?: System::currentTimeMillis)()

    if (isFresh(file, now)) {
      file.setLastModified(now)
      return try {
        ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY)
      } catch (e: Throwable) {
        Timber.w(e, "Artwork fast-path open failed for token=$token")
        null
      }
    }

    // openFile runs on a binder thread, which may block; the gate keeps loads from taking them all.
    if (!gate.tryAcquire(1, GATE_TIMEOUT_SECONDS, TimeUnit.SECONDS)) {
      Timber.w("Artwork gate timeout for token=$token — returning null")
      return null
    }
    try {
      // Another request may have produced the file while this one waited; if pruned since, produce.
      val postGateNow = (nowMsOverride ?: System::currentTimeMillis)()
      if (isFresh(file, postGateNow)) {
        file.setLastModified(postGateNow)
        val fd =
          try {
            ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY)
          } catch (e: Throwable) {
            Timber.w(e, "Artwork cache file vanished before re-check open; producing")
            null
          }
        if (fd != null) return fd
      }

      artworkDir.mkdirs()
      // Written aside and renamed, so the unlocked fast path never opens a half-written file.
      val tmp = File.createTempFile(token, ".png.tmp", artworkDir)

      val bitmap: Bitmap =
        try {
          runBlocking {
            withTimeout(LOAD_TIMEOUT_MS) {
              val sized = sizedArtwork(deps, art, sizeHint, token, context.packageName)
              deps.loader.load(sized.finalUrl, sized.headers, sizeHint, sized.isSvg)
            }
          }
        } catch (e: Throwable) {
          Timber.w(e, "Artwork load failed for token=$token")
          tmp.delete()
          return null
        }

      try {
        val ok =
          tmp.outputStream().use { out -> bitmap.compress(Bitmap.CompressFormat.PNG, 100, out) }
        if (!ok) throw IOException("PNG encode failed for token=$token")
        if (!tmp.renameTo(file)) {
          Timber.w("Artwork rename failed for token=$token")
          tmp.delete()
          return null
        }
        pruneCache(artworkDir)
      } catch (e: Throwable) {
        Timber.w(e, "Artwork write failed for token=$token")
        tmp.delete()
        return null
      }

      return try {
        ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY)
      } catch (e: Throwable) {
        Timber.w(e, "Artwork final open failed for token=$token")
        null
      }
    } finally {
      gate.release()
    }
  }

  /**
   * [art] re-resolved for [sizeHint], so the request asks for the size the car draws; [art] itself
   * when there is no hint, nothing resolves it within [RESOLVE_TIMEOUT_MS], the resolution fails,
   * or it resolves to a URL this provider would not serve.
   */
  private suspend fun sizedArtwork(
    deps: ArtworkProviderDeps,
    art: ResolvedArtwork,
    sizeHint: Int?,
    token: String,
    packageName: String,
  ): ResolvedArtwork {
    if (sizeHint == null) return art
    val source =
      try {
        withTimeoutOrNull(resolveTimeoutMsOverride ?: RESOLVE_TIMEOUT_MS) {
          deps.resolveBrowseArtwork(art.finalUrl, sizeHint)
        }
      } catch (e: CancellationException) {
        throw e
      } catch (e: Exception) {
        Timber.w(e, "Artwork resolution failed for token=$token; fetching it as registered")
        null
      } ?: return art
    if (!ArtworkUris.isServable(Uri.parse(source.uri), packageName)) return art
    // A URL resolved at size is its own source: a registered SVG may resolve to a raster.
    val isSvg =
      if (source.uri == art.finalUrl) art.isSvg else SvgArtworkRenderer.isSvgUrl(source.uri)
    return ResolvedArtwork(source.uri, source.headers, isSvg)
  }

  override fun query(
    uri: Uri,
    p: Array<String>?,
    s: String?,
    a: Array<String>?,
    o: String?,
  ): Cursor? = null

  override fun insert(uri: Uri, values: ContentValues?): Uri? = null

  override fun update(uri: Uri, v: ContentValues?, s: String?, a: Array<String>?): Int = 0

  override fun delete(uri: Uri, s: String?, a: Array<String>?): Int = 0

  companion object {
    private const val MAX_CONCURRENT = 6
    private const val GATE_TIMEOUT_SECONDS = 5L
    private const val LOAD_TIMEOUT_MS = 8_000L
    /** Within [LOAD_TIMEOUT_MS], leaving the fetch most of it. */
    internal const val RESOLVE_TIMEOUT_MS = 2_000L
    private const val ARTWORK_SUBDIR_PREFIX = "audiobrowser-artwork"
    internal const val ARTWORK_SUBDIR = "$ARTWORK_SUBDIR_PREFIX-v1"
    const val MAX_CACHE_FILES = 512
    internal const val MAX_CACHE_AGE_MS = 7L * 24 * 60 * 60 * 1000
    internal const val TMP_MAX_AGE_MS = 60_000L
    /** Tests only. */
    @JvmField internal var maxCacheFilesOverride: Int? = null
    /** Tests only. */
    @JvmField internal var resolveTimeoutMsOverride: Long? = null
    /** Tests only. */
    @JvmField internal var nowMsOverride: (() -> Long)? = null

    private fun isFresh(file: File, now: Long): Boolean =
      file.exists() && file.length() > 0 && now - file.lastModified() <= MAX_CACHE_AGE_MS

    /**
     * Sweeps superseded artwork cache directories, expired `.png` entries, and orphaned `.png.tmp`
     * files older than [TMP_MAX_AGE_MS] so active encodes are left alone.
     */
    internal fun cleanUpArtworkCache(
      cacheDir: File,
      scope: CoroutineScope,
      nowMs: () -> Long = System::currentTimeMillis,
    ) {
      val artworkDir = File(cacheDir, ARTWORK_SUBDIR)
      scope.launch {
        val now = nowMs()
        cacheDir
          .listFiles { f -> f.name.startsWith(ARTWORK_SUBDIR_PREFIX) && f.name != ARTWORK_SUBDIR }
          ?.forEach { runCatching { it.deleteRecursively() } }
        artworkDir
          .listFiles { f ->
            f.isFile &&
              ((f.name.endsWith(".png") && now - f.lastModified() > MAX_CACHE_AGE_MS) ||
                (f.name.endsWith(".png.tmp") && now - f.lastModified() > TMP_MAX_AGE_MS))
          }
          ?.forEach { runCatching { it.delete() } }
      }
    }
  }

  private fun pruneCache(dir: File) {
    val limit = maxCacheFilesOverride ?: MAX_CACHE_FILES
    val files = dir.listFiles { f -> f.isFile && f.name.endsWith(".png") } ?: return
    if (files.size <= limit) return
    files
      .sortedBy { it.lastModified() }
      .take(files.size - limit)
      .forEach { runCatching { it.delete() } }
  }
}
