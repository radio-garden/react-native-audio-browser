package com.audiobrowser.browser

import android.os.SystemClock
import android.util.LruCache
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.session.MediaSession
import com.audiobrowser.extension.identity
import com.audiobrowser.http.Fetched
import com.audiobrowser.http.HttpClient
import com.audiobrowser.http.HttpFreshness
import com.audiobrowser.http.RequestConfigBuilder
import com.audiobrowser.util.BrowserPathHelper
import com.audiobrowser.util.SearchParamsFactory
import com.audiobrowser.util.TrackFactory
import com.audiobrowser.util.artworkOf
import com.audiobrowser.util.awaitCancellable
import com.audiobrowser.util.awaitJsPromise
import com.audiobrowser.util.awaitNestedOrTimeout
import com.audiobrowser.util.awaitOrTimeout
import com.audiobrowser.util.withCallbackTimeout
import com.margelo.nitro.audiobrowser.ArtworkRequestConfig
import com.margelo.nitro.audiobrowser.BrowserSourceCallbackParam
import com.margelo.nitro.audiobrowser.Func_std__shared_ptr_Promise_std__shared_ptr_Promise_TransformableRequestConfig____
import com.margelo.nitro.audiobrowser.ImageContext
import com.margelo.nitro.audiobrowser.MediaReference
import com.margelo.nitro.audiobrowser.MediaRequestConfig
import com.margelo.nitro.audiobrowser.NativeRouteEntry
import com.margelo.nitro.audiobrowser.RequestConfig
import com.margelo.nitro.audiobrowser.ResolvedTrack
import com.margelo.nitro.audiobrowser.SearchParams
import com.margelo.nitro.audiobrowser.Section
import com.margelo.nitro.audiobrowser.SectionQueue
import com.margelo.nitro.audiobrowser.StyleDisplay
import com.margelo.nitro.audiobrowser.Track
import com.margelo.nitro.audiobrowser.TransformableRequestConfig
import com.margelo.nitro.core.Promise
import java.io.IOException
import java.util.concurrent.ConcurrentHashMap
import kotlin.coroutines.CoroutineContext
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.cancel
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import timber.log.Timber

class BrowserManager(
  pageContext: CoroutineContext = Dispatchers.Default,
  now: () -> Long = SystemClock::elapsedRealtime,
) {
  private val router = SimpleRouter()
  private val httpClient = HttpClient()
  private val json = Json {
    ignoreUnknownKeys = true
    isLenient = true
  }

  private var onPathChanged: ((String) -> Unit)? = null
  private var onContentChanged: ((ResolvedTrack?) -> Unit)? = null
  private var onTabsChanged: ((Array<Track>) -> Unit)? = null
  private var onArtworkRegistriesCleared: (() -> Unit)? = null
  private var onPageExpired: ((String) -> Unit)? = null
  private var onPageRefreshed: ((String) -> Unit)? = null

  /** Whether an expired page may be refetched now; offline it is served as it is. */
  @Volatile var isOnline: () -> Boolean = { true }

  private var path: String = "/"
    set(value) {
      val previous = field
      field = value
      if (previous != value) {
        onPathChanged?.invoke(value)
      }
    }

  private var content: ResolvedTrack? = null
    set(value) {
      val previous = field
      field = value
      if (previous != value) {
        onContentChanged?.invoke(value)
        Timber.d("content changed", content?.title)
      }
    }

  private var tabs: Array<Track>? = null
    set(value) {
      val previous = field
      field = value
      if (value != null && !value.contentEquals(previous)) {
        onTabsChanged?.invoke(value)
      } else if (value == null && previous != null) {
        onTabsChanged?.invoke(emptyArray())
      }
    }

  // Keyed by id, path and src (see cacheTrack), so one track takes up to three entries.
  private val trackCache = LruCache<String, Track>(3000)
  private val trackCacheLock = Any()

  private val pageScope = CoroutineScope(SupervisorJob() + pageContext)
  private val contentCache =
    PageCache<ResolvedTrack>(
      maxSize = 20,
      scope = pageScope,
      now = now,
      canRefetch = { isOnline() },
      keepsStale = ::keepsStalePage,
      onExpired = { path -> onPageExpired?.invoke(path) },
      onRefreshed = { path -> onPageRefreshed?.invoke(path) },
    )

  // Moves on every clearContentCache, so a search or tabs query that outlives one stores nothing;
  // separate from layerGeneration, which also moves on every path change. Car browses run on IO
  // threads and the clear on the JS thread: a search or tabs check and its write hold [cacheLock],
  // as clearContentCache does around the clear.
  @Volatile private var clearEpoch = 0
  private var tabsEpoch = -1
  private val cacheLock = Any()

  // Query and results stored as one pair, so a concurrent reader never matches one query with
  // another query's results.
  @Volatile private var lastSearch: Pair<String, Array<Track>>? = null

  // Track identities: id when non-blank, else src (ADR 0008).
  private var favoriteIds = setOf<String>()

  private var favoriteEnabled: Boolean = false

  @Volatile private var currentNavigationId = 0

  /**
   * Setting a new config re-resolves the request/browse resolver layers and the "view more" title
   * on the next request, and clears the artwork registries: their registrations pin the previous
   * config's JS callback handles.
   */
  var config: BrowserConfig = BrowserConfig()
    set(value) {
      field = value
      layerGeneration += 1
      artworkResolutions.clear()
      onArtworkRegistriesCleared?.invoke()
    }

  // Request/browse resolver layers, each resolved once per generation and merged per request. The
  // generation moves on a new config or clearContentCache (invalidateAllContent).
  @Volatile private var layerGeneration = 0
  private val requestLayer = ResolvedLayer({ config.request }, { config.requestResolver })
  private val browseLayer = ResolvedLayer({ config.browse }, { config.browseResolver })

  // Cached on the same generation, but resolved lazily: only a browse that appends a "view more"
  // row asks for it.
  private var resolvedViewMoreTitleGeneration = -1
  private var resolvedViewMoreTitle = DEFAULT_VIEW_MORE_TITLE

  /**
   * Maps produced artwork URIs back to the track and config that made them, so display-time loading
   * (which gets only a URI from Media3) can re-resolve with a size. See
   * [ArtworkResolutionRegistry].
   */
  val artworkResolutions = ArtworkResolutionRegistry()

  /**
   * Sets the favorited track identities (id when non-blank, else src) and restamps the content on
   * screen, the content cache and the track cache. Main thread only.
   *
   * @return the change, for the queue to follow; null when the set already held these identities
   */
  fun setFavorites(favorites: List<String>): FavoriteChange? {
    val replaced = favorites.toSet()
    val change = FavoriteChange.between(favoriteIds, replaced)
    favoriteIds = replaced
    Timber.d("Set ${favoriteIds.size} favorite IDs")
    change?.let(::restampFavorites)
    return change
  }

  fun setFavoriteEnabled(enabled: Boolean) {
    favoriteEnabled = enabled
  }

  fun updateFavorite(identity: String, favorited: Boolean) {
    favoriteIds =
      if (favorited) {
        favoriteIds + identity
      } else {
        favoriteIds - identity
      }
    Timber.d("Updated favorite for '$identity' to $favorited (total: ${favoriteIds.size})")
    restampFavorites(FavoriteChange.toggle(identity, favorited))
  }

  private fun restampFavorites(change: FavoriteChange) {
    content?.let { change.restamp(it) }?.let { content = it }
    // A cache hit re-keys the track cache from the cached page, so the page must follow too.
    synchronized(cacheLock) {
      contentCache.update { page -> change.restamp(page) { change.restampStamped(it) } }
    }
    // Every cached key for a changed identity follows: bare id, src, and each list's contextual
    // path.
    synchronized(trackCacheLock) {
      trackCache.snapshot().forEach { (key, track) ->
        change.restampStamped(track)?.let { trackCache.put(key, it) }
      }
    }
  }

  /**
   * Sets `favorited` to true or false, so a track that isn't a favorite still shows an empty heart.
   * A value the source already set wins; a track without an identity is left unset.
   */
  private fun hydrateFavorite(track: Track): Track {
    if (!favoriteEnabled) return track
    if (track.favorited != null) return track
    if (track.identity == null) return track

    return track.copy(favorited = isFavorite(track))
  }

  /**
   * [track] with the favorite state the favorite set holds for it now, where it carries one. Main
   * thread only.
   */
  fun withCurrentFavorite(track: Track): Track {
    if (!favoriteEnabled || track.favorited == null || track.identity == null) return track
    val favorited = isFavorite(track)
    return if (favorited == track.favorited) track else track.copy(favorited = favorited)
  }

  private fun isFavorite(track: Track): Boolean =
    track.identity?.let { favoriteIds.contains(it) } == true

  // Pages arrive normalized (ADR 0010): `sections` is the only structure to walk.
  private fun hydrateChildren(resolvedTrack: ResolvedTrack): ResolvedTrack {
    val sections = resolvedTrack.sections ?: return resolvedTrack
    return resolvedTrack.copy(
      sections =
        sections
          .map { section ->
            section.copy(children = section.children.map { hydrateFavorite(it) }.toTypedArray())
          }
          .toTypedArray()
    )
  }

  /** With [rekey] false, keeps a key that already names a track. */
  private fun cacheTrack(track: Track, rekey: Boolean = true) {
    synchronized(trackCacheLock) {
      val put = { key: String ->
        if (rekey || trackCache.get(key) == null) trackCache.put(key, track)
      }
      track.id?.takeUnless { it.isBlank() }?.let(put)
      track.path?.let(put)
      track.src?.let(put)
    }
  }

  private fun cacheChildren(resolvedTrack: ResolvedTrack, rekey: Boolean = true) {
    resolvedTrack.flattenedChildren?.forEach { cacheTrack(it, rekey) }
  }

  // Warns once per page: the check runs again on every onGetChildren serve. Concurrent: those
  // serves run several at once on the IO pool.
  private val promiseWarnedPaths = java.util.concurrent.ConcurrentHashMap.newKeySet<String>()

  /**
   * Dev diagnostic (ADR 0011): an all-grid page under a browsable handle that declares no
   * `style.display` renders as a list on Android Auto, which takes the layout from the parent-level
   * hint, emitted only when the handle declares it. A handle missing from the cache (cold start
   * straight into the page) skips the check. A mixed page never warns: the parent hint lays out the
   * whole page, so grid would tile its list sections too.
   */
  fun warnIfGridPageLacksPromise(path: String, sections: List<Section>) {
    if (sections.isEmpty() || !sections.all { it.style?.display == StyleDisplay.GRID }) return
    val handle = trackCache.get(path) ?: return
    if (handle.src != null) return // rendered playable: opens no page
    if (handle.style?.display == null && promiseWarnedPaths.add(path)) {
      Timber.w(
        "Page '%s' serves grid sections, but its browsable handle declares no style.display — " +
          "Android Auto's parent-level hint was not emitted, so this page renders as a list " +
          "there. Declare `style: { display: 'grid' }` on the handle track.",
        path,
      )
    }
  }

  /**
   * Returns the cached track for a mediaId (id, path or src, or a contextual path's trackId), with
   * favorites re-hydrated, or null when it isn't cached.
   */
  fun getCachedTrack(mediaId: String): Track? {
    trackCache.get(mediaId)?.let { track ->
      val hydratedTrack = hydrateFavorite(track)
      Timber.d("Cache HIT for mediaId='$mediaId' → '${track.title}'")
      return hydratedTrack
    }

    val trackId = BrowserPathHelper.extractTrackId(mediaId)
    if (trackId != null) {
      trackCache.get(trackId)?.let { track ->
        val hydratedTrack = hydrateFavorite(track)
        Timber.d("Cache HIT (extracted identity) for mediaId='$mediaId' → '${track.title}'")
        return hydratedTrack
      }
    }

    Timber.w("Cache MISS for mediaId='$mediaId'")
    return null
  }

  /**
   * The contextual path to expand a queue from, or null. Browse rows carry their contextual path
   * directly as `mediaId`; bare ids from a legacy controller or older session resolve through the
   * track cache to the container they were most recently browsed in.
   */
  fun contextualPathFor(mediaId: String): String? {
    if (BrowserPathHelper.isContextual(mediaId)) return mediaId
    return getCachedTrack(mediaId)?.path?.takeIf { BrowserPathHelper.isContextual(it) }
  }

  /**
   * The track for [id]: the cached one, else the one `findTrack` answers (see [findUncachedTrack]).
   */
  suspend fun trackFor(id: String): Track? = getCachedTrack(id) ?: findUncachedTrack(id)

  private fun bareTrackId(mediaId: String): String? =
    BrowserPathHelper.trackIdOf(mediaId).takeIf(BrowserPathHelper::isBareId)

  /**
   * Whether [id] is `findTrack`'s alone to answer: a bare id, or a contextual path whose
   * `__trackId` is one, while `findTrack` is set. Such an id is never browsed as a path.
   */
  fun answersOnlyByFindTrack(id: String): Boolean =
    config.findTrack != null && bareTrackId(id) != null

  private val findScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
  private val findsInFlight = ConcurrentHashMap<String, Deferred<Track?>>()

  /**
   * The playable track the consumer's `findTrack` answers for [id] (bare or contextual
   * `__trackId`), carrying that bare id as its own and cached under it alone. Concurrent calls for
   * one id share one `findTrack` call, which a caller's cancellation leaves running for the others.
   * Null when [id] is a non-contextual path or http(s) URL, or when `findTrack` is unset, answers
   * nothing, answers a track without `src`, throws, or outruns [FALLBACK_TIMEOUT].
   */
  suspend fun findUncachedTrack(id: String): Track? {
    val bareId = bareTrackId(id) ?: return null
    val findTrack = config.findTrack ?: return null
    val found =
      findsInFlight
        .computeIfAbsent(bareId) {
          findScope
            .async(start = CoroutineStart.LAZY) { find(findTrack, bareId) }
            .also { lookup -> lookup.invokeOnCompletion { findsInFlight.remove(bareId, lookup) } }
        }
        .await()
    return found?.let(::hydrateFavorite)
  }

  private suspend fun find(findTrack: suspend (String) -> Track?, id: String): Track? {
    val track =
      try {
        findTrack(id)
      } catch (e: CancellationException) {
        throw e
      } catch (e: Exception) {
        Timber.e(e, "findTrack failed for id='$id'")
        return null
      }
    if (track?.src == null) {
      Timber.w("findTrack found no playable track for id='$id'")
      return null
    }
    // Keep the requested bare id as the track's own (a legacy controller may replay by it). Not
    // under its path or src: a found track must not answer for a browse path it names.
    return track.copy(id = id).also { synchronized(trackCacheLock) { trackCache.put(id, it) } }
  }

  /**
   * A cache miss is reachable: a controller can replay a mediaId this process never browsed (a
   * search result or the last track after process death). When the mediaId is a playable URL, or
   * the item's requestMetadata carries the playable uri (stamped by TrackFactory), it builds a
   * minimal track from the item's metadata on a cache miss; otherwise it asks [trackFor].
   *
   * @throws IllegalStateException when the mediaId is neither cached, a playable URL, nor found
   */
  private suspend fun resolveMediaItemToTrack(mediaItem: MediaItem): Track {
    val mediaId = mediaItem.mediaId

    val fallbackSrc =
      if (BrowserPathHelper.isHttpUrl(mediaId)) {
        mediaId
      } else {
        mediaItem.requestMetadata.mediaUri?.toString()
      }
    if (fallbackSrc == null) {
      return trackFor(mediaId)
        ?: throw IllegalStateException("MediaItem neither cached nor found: $mediaId")
    }

    getCachedTrack(mediaId)?.let { cachedTrack ->
      Timber.d("Resolved mediaId='$mediaId' from cache: '${cachedTrack.title}'")
      return cachedTrack
    }

    Timber.w("Cache MISS for mediaId='$mediaId' - building minimal track from media item")
    val metadata = mediaItem.mediaMetadata
    return hydrateFavorite(
      Track(
        id = BrowserPathHelper.trackIdOf(mediaId).takeIf { it != fallbackSrc },
        path = mediaId.takeIf(BrowserPathHelper::isContextual),
        src = fallbackSrc,
        artwork = artworkOf(metadata.artworkUri?.toString()),
        artworkSource = null,
        request = null,
        title = metadata.title?.toString() ?: mediaId,
        subtitle = metadata.artist?.toString(),
        artist = null,
        albumPath = null,
        album = metadata.albumTitle?.toString(),
        description = metadata.description?.toString(),
        genre = metadata.genre?.toString(),
        duration = null,
        style = null,
        disabled = null,
        favorited = null,
        live = null,
        icyCharset = null,
      )
    )
  }

  /**
   * Resolves the items `MediaSessionCallback.onSetMediaItems()` receives. A single item with a
   * search query plays the search results from that item; a single contextual item expands to the
   * tapped section's queue, its source page passed to [onQueueSource]. Otherwise each item resolves
   * through the track cache. Disabled tracks are dropped and the start index shifts to match.
   *
   * @throws IllegalStateException when the start track is disabled, every track is disabled, or a
   *   mediaId is neither cached, a playable URL, nor found by `findTrack`
   * @throws DisabledOnLinkedPageException when a single item's linked page holds it only disabled
   */
  suspend fun resolveMediaItemsForPlayback(
    mediaItems: List<MediaItem>,
    startIndex: Int,
    startPositionMs: Long,
    onQueueSource: (String) -> Unit = {},
  ): MediaSession.MediaItemsWithStartPosition {
    if (mediaItems.size == 1) {
      val mediaItem = mediaItems[0]

      val searchQuery = mediaItem.requestMetadata.searchQuery
      if (searchQuery != null) {
        Timber.d("Handling search playback request for query: $searchQuery")

        val searchTracks =
          (getCachedSearchResults(searchQuery) ?: searchedOrNull(searchQuery))
            ?.filterNot { it.disabled == true }
            ?.toTypedArray()

        if (searchTracks != null && searchTracks.isNotEmpty()) {
          val mediaId = mediaItem.mediaId
          val selectedIndex =
            searchTracks.indexOfFirst { track ->
              track.id == mediaId || track.path == mediaId || track.src == mediaId
            }

          if (selectedIndex >= 0) {
            Timber.d(
              "Playing search result at index $selectedIndex of ${searchTracks.size} results"
            )

            val searchMediaItems = searchTracks.map { track -> TrackFactory.toMedia3(track) }

            return MediaSession.MediaItemsWithStartPosition(
              searchMediaItems,
              selectedIndex,
              startPositionMs,
            )
          } else {
            Timber.w("Selected track not found in search results, falling back to single track")
          }
        } else {
          Timber.w("Search returned no results for query: $searchQuery")
        }
      }

      // A failed search match falls through to plain resolution, never to browse expansion: the
      // user asked for that one result, not a browsed list.
      val mediaId = mediaItems[0].mediaId
      val contextualPath = if (searchQuery == null) contextualPathFor(mediaId) else null

      if (contextualPath != null) {
        Timber.d("Attempting queue expansion for mediaId='$mediaId' via '$contextualPath'")

        val expanded = expandQueueFromContextualPath(contextualPath)

        if (expanded != null) {
          val (tracks, selectedIndex) = expanded
          onQueueSource(expanded.sourcePath)

          val expandedMediaItems = tracks.map { track -> TrackFactory.toMedia3(track) }

          return MediaSession.MediaItemsWithStartPosition(
            expandedMediaItems,
            selectedIndex,
            startPositionMs,
          )
        }
      }
    }

    val resolvedTracks = mediaItems.map { resolveMediaItemToTrack(it) }

    // Refusal fails the future, which the session reports to the controller, and current playback
    // stays untouched, where an empty item list would clear the timeline. Android Auto and
    // Assistant request playback through Media3's legacy path, which passes C.INDEX_UNSET for
    // "the first item": normalize before the guard, or the refusal misses the cars.
    val effectiveStartIndex = if (startIndex == C.INDEX_UNSET) 0 else startIndex
    val startTrack = resolvedTracks.getOrNull(effectiveStartIndex)
    if (startTrack != null && startTrack.disabled == true) {
      Timber.w("Refusing playback of disabled track: ${startTrack.title}")
      throw IllegalStateException("Refusing playback of disabled track: ${startTrack.title}")
    }
    val playableTracks = resolvedTracks.filterNot { it.disabled == true }
    if (playableTracks.isEmpty()) {
      Timber.w("Refusing playback: every requested track is disabled")
      throw IllegalStateException("Refusing playback: every requested track is disabled")
    }
    // Positional, not indexOf: value equality would map a duplicated track to its first copy.
    val adjustedStartIndex =
      when {
        startIndex == C.INDEX_UNSET -> C.INDEX_UNSET
        startTrack == null -> 0
        else -> resolvedTracks.take(effectiveStartIndex).count { it.disabled != true }
      }

    val resolvedMediaItems = playableTracks.map { track -> TrackFactory.toMedia3(track) }

    return MediaSession.MediaItemsWithStartPosition(
      resolvedMediaItems,
      adjustedStartIndex,
      startPositionMs,
    )
  }

  private fun validateTrack(track: Track, context: String) {
    if (track.path == null && track.src == null) {
      throw IllegalStateException(
        "$context must have either 'path' or 'src' property for stable identification. Track: ${track.title}"
      )
    }
  }

  /**
   * Resolves the page at [path]; a contextual path resolves its parent container. With [rekey]
   * false, a track the cache already holds keeps its entry, so `contextualPathFor` still names the
   * page it was browsed on.
   */
  suspend fun resolve(path: String, rekey: Boolean = true): ResolvedTrack {
    Timber.d("=== RESOLVE: path='$path' ===")

    val normalizedPath = BrowserPathHelper.stripTrackId(path)
    if (normalizedPath != path) {
      Timber.d("Stripped __trackId from contextual path: '$normalizedPath'")
    }

    val resolvedTrack = contentCache.value(normalizedPath) { resolveUncached(normalizedPath) }
    // Re-keyed on a cache hit too: contextualPathFor must see the most recently browsed container.
    cacheChildren(resolvedTrack, rekey)

    return hydrateChildren(resolvedTrack)
  }

  /** @throws IllegalArgumentException when [path] is contextual rather than a container path */
  fun invalidateContentCache(path: String) {
    require(!BrowserPathHelper.isContextual(path)) {
      "invalidateContentCache() expects a container path, not a contextual path: $path"
    }
    contentCache.remove(path)
    Timber.d("Invalidated content cache for path='$path'")
  }

  /**
   * Clears every cached page and the last search, which nothing else evicts, and re-resolves the
   * tabs, resolver layers and "view more" title on the next request. A fetch in flight caches
   * nothing.
   */
  fun clearContentCache() {
    synchronized(cacheLock) {
      contentCache.clear()
      clearEpoch += 1
      lastSearch = null
    }
    layerGeneration += 1
    artworkResolutions.clear()
    onArtworkRegistriesCleared?.invoke()
    Timber.d("Cleared all content cache")
  }

  private suspend fun resolveUncached(path: String): Fetched<ResolvedTrack> {
    // With no route matched, the implicit default fetches the path via the request + browse config.
    val match = config.routes?.let { findBestRouteMatch(path, it) }

    val fetched: Fetched<ResolvedTrack>
    val effectiveArtworkConfig: ArtworkRequestConfig?
    if (match != null) {
      val (routeEntry, routeParams) = match
      Timber.d("Matched route: ${routeEntry.path} with params: $routeParams")
      fetched = resolveRouteEntry(routeEntry, path, routeParams)
      effectiveArtworkConfig = routeEntry.artwork ?: config.artwork
    } else {
      Timber.d("No route matched for path: $path — using implicit default")
      fetched = executeApiRequest(null, path, mapOf("path" to path))
      effectiveArtworkConfig = config.artwork
    }

    val resolvedTrack = fetched.value
    val sections = resolvedTrack.normalizedSections ?: return fetched
    // Before the sections are folded, while each level is still attributable.
    InertStyleDiagnostic.warn(path, resolvedTrack.style, sections)
    // The contextual index is the flat page position: children in section order (ADR 0009).
    var flatIndex = 0
    // One scope for the page: every child's artwork transform launches up front, so a slow section
    // doesn't hold up the ones after it.
    val transformedSections = coroutineScope {
      sections
        .map { section ->
          val base = flatIndex
          flatIndex += section.children.size
          val linkedPath =
            section.path?.takeIf { it.isNotEmpty() && section.queue == SectionQueue.PATH }
          section to
            section.children.mapIndexed { offset, track ->
              async {
                val index = base + offset
                validateTrack(track, "Child track")

                var transformedTrack = track

                val trackIdentity = track.identity
                // Regenerated on every browse so the path names the container it was browsed in;
                // the flat position breaks ties between duplicate identities.
                if (track.src != null && trackIdentity != null) {
                  val contextualPath =
                    if (linkedPath != null)
                      BrowserPathHelper.buildLinked(linkedPath, trackIdentity, path, index)
                    else BrowserPathHelper.build(path, trackIdentity, index)
                  transformedTrack = transformedTrack.copy(path = contextualPath)

                  Timber.d(
                    "[$path] Child[$index] '${track.title}': Playable, contextualPath=$contextualPath (identity=$trackIdentity)"
                  )
                } else {
                  Timber.d(
                    "[$path] Child[$index] '${track.title}': Browsable with path=${track.path}"
                  )
                }

                // No display size at browse time.
                transformArtworkUrl(
                  transformedTrack,
                  effectiveArtworkConfig,
                  path,
                  index,
                  ImageContext(null, null),
                )
              }
            }
        }
        .map { (section, transformedChildren) ->
          section.copy(children = transformedChildren.awaitAll().toTypedArray())
        }
    }

    return fetched.map { it.copy(sections = transformedSections.toTypedArray(), children = null) }
  }

  private suspend fun transformArtworkUrl(
    track: Track,
    artworkConfig: ArtworkRequestConfig?,
    path: String,
    index: Int,
    imageContext: ImageContext? = null,
  ): Track {
    if (artworkConfig == null && track.artwork == null) {
      return track
    }

    return try {
      val imageSource = resolveArtworkUrl(track, artworkConfig, imageContext)

      when {
        imageSource == null -> {
          Timber.d(
            "[$path] Child[$index] '${track.title}': Artwork resolver returned null, no artworkSource"
          )
          track.copy(artworkSource = null)
        }
        else -> {
          Timber.d("[$path] Child[$index] '${track.title}': artworkSource set: ${imageSource.uri}")
          // Registers a per-route config only, so display-time resolution reads the current
          // config.artwork rather than a stale global.
          artworkResolutions.register(
            imageSource.uri,
            track,
            artworkConfig?.takeIf { it !== config.artwork },
          )
          track.copy(artworkSource = imageSource)
        }
      }
    } catch (e: Exception) {
      Timber.e(
        e,
        "[$path] Child[$index] '${track.title}': Artwork transform failed, clearing artworkSource",
      )
      track.copy(artworkSource = null)
    }
  }

  /**
   * Expands a contextual path into the playable, enabled tracks of the tapped section (ADR 0006)
   * and the start index, or only the tapped track when `singleTrack` is set. Returns null when the
   * path is not contextual, the tapped identity is no longer on the page or is disabled, or
   * resolution fails; the caller then plays the stored single track. A `'path'`-queued section's
   * child that its linked page does not queue queues its own section, on the page it was tapped on,
   * which is then the queue's [ExpandedQueue.sourcePath].
   *
   * @throws DisabledOnLinkedPageException when that linked page holds the track only disabled
   */
  suspend fun expandQueueFromContextualPath(contextualPath: String): ExpandedQueue? {
    expandScoped(contextualPath)?.let { (tracks, index) ->
      return ExpandedQueue(tracks, index, BrowserPathHelper.stripTrackId(contextualPath))
    }
    val origin = BrowserPathHelper.extractOrigin(contextualPath) ?: return null
    Timber.d("Linked page gave no queue for $contextualPath, queueing its origin: $origin")
    return expandScoped(origin)?.let { (tracks, index) ->
      ExpandedQueue(tracks, index, BrowserPathHelper.stripTrackId(origin))
    }
  }

  /**
   * What a restore of the contextual [contextualPath]'s [track] loads, resolving each page once: a
   * linked path's page as a tap queues it, then, when that gives nothing, the page it was tapped
   * on, where a track gone from it goes in (see [SectionScope.restoreQueue]).
   *
   * @param stored the identities of the stored queue [track] is current in
   */
  suspend fun expandQueueForRestore(
    contextualPath: String,
    track: Track,
    stored: Set<String>,
  ): RestoreExpansion {
    val origin =
      BrowserPathHelper.extractOrigin(contextualPath)
        ?: return restoreExpansion(contextualPath, track, stored, insertGone = true)
    val linked = restoreExpansion(contextualPath, track, stored, insertGone = false)
    if (linked != RestoreExpansion.Unavailable) return linked
    return restoreExpansion(origin, track, stored, insertGone = true)
  }

  private suspend fun restoreExpansion(
    contextualPath: String,
    track: Track,
    stored: Set<String>,
    insertGone: Boolean,
  ): RestoreExpansion {
    val sections = pageSections(contextualPath) ?: return RestoreExpansion.Unavailable
    return SectionScope.restoreQueue(
      sections,
      contextualPath,
      track,
      stored,
      insertGone,
      config.singleTrack,
    )
  }

  /** The sections of a contextual path's page; null when it has none or fails to resolve. */
  private suspend fun pageSections(contextualPath: String): List<Section>? =
    try {
      resolve(contextualPath, rekey = false).normalizedSections?.takeIf { it.isNotEmpty() }
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      Timber.w(e, "Restore could not resolve $contextualPath")
      null
    }

  private suspend fun expandScoped(contextualPath: String): Pair<Array<Track>, Int>? {
    if (BrowserPathHelper.extractTrackId(contextualPath) == null) return null

    Timber.d("Expanding queue from contextual path: $contextualPath")

    try {
      val sections = resolve(contextualPath, rekey = false).normalizedSections
      if (sections.isNullOrEmpty()) {
        Timber.w("Parent has no children, cannot expand queue")
        return null
      }
      // A vanished identity gives no queue: queueing the changed list would resume the wrong
      // station.
      return SectionScope.queue(sections, contextualPath, config.singleTrack)
    } catch (e: CancellationException) {
      throw e
    } catch (e: DisabledOnLinkedPageException) {
      throw e
    } catch (e: Exception) {
      Timber.e(e, "Error expanding queue from contextual path: $contextualPath")
      return null
    }
  }

  /**
   * Sets the path and clears the content at once, then resolves. Only the latest navigation or
   * refresh publishes its content; an overtaken one still returns its result.
   */
  suspend fun navigate(path: String): ResolvedTrack {
    Timber.d("Navigating to path: $path")

    val navigationId = ++currentNavigationId

    this.path = path
    this.content = null
    val content = resolve(path)

    if (navigationId == currentNavigationId) {
      this.content = content
    }
    return content
  }

  /**
   * Re-resolves the current path, bypassing the cache, and returns whether it published the
   * content. Overtaken by a later navigation or refresh, it publishes nothing and returns false,
   * its failure only logged.
   *
   * @throws Exception when resolution fails and nothing has overtaken it
   */
  suspend fun refresh(): Boolean {
    val navigationId = ++currentNavigationId

    val currentPath = path
    Timber.d("Refreshing content for path: $currentPath")

    try {
      contentCache.remove(BrowserPathHelper.stripTrackId(currentPath))
      val content = resolve(currentPath)

      if (navigationId != currentNavigationId) return false
      this.content = content
      return true
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      if (navigationId == currentNavigationId) throw e
      Timber.e(e, "Error in overtaken refresh for path: $currentPath")
      return false
    }
  }

  /** A fresh search's results, or null when it fails. */
  private suspend fun searchedOrNull(query: String): Array<Track>? =
    try {
      search(query).flattenedChildren?.toTypedArray()
    } catch (e: Exception) {
      if (e is CancellationException) throw e
      null
    }

  /** Returns the results of the most recent search when [query] matches it, else null. */
  fun getCachedSearchResults(query: String): Array<Track>? {
    val (cachedQuery, cachedResults) = lastSearch ?: return null
    if (query != cachedQuery) return null
    return cachedResults.map { hydrateFavorite(it) }.toTypedArray()
  }

  suspend fun searchPlayable(query: String): Array<Track>? {
    return searchPlayable(SearchParamsFactory.fromQuery(query))
  }

  /**
   * Returns the playable results, or null when there are none. A browsable first result plays its
   * children instead.
   *
   * @throws Exception when the search fails
   */
  suspend fun searchPlayable(params: SearchParams): Array<Track>? {
    val searchResults = search(params)
    // Disabled tracks go before the first result is picked, so one can't capture the play.
    val tracks = searchResults.flattenedChildren?.filter { it.disabled != true }?.toTypedArray()

    if (tracks.isNullOrEmpty()) {
      return null
    }

    val firstResult = tracks[0]

    val firstResultPath = firstResult.path
    val tracksToFilter =
      if (firstResult.src == null && firstResultPath != null) {
        Timber.d("First search result is browsable-only, resolving: $firstResultPath")
        val resolvedTrack = resolve(firstResultPath)
        resolvedTrack.flattenedChildren
          ?.filter { it.src != null && it.disabled != true }
          ?.takeIf { it.isNotEmpty() }
          ?.toTypedArray() ?: tracks
      } else {
        tracks
      }

    return tracksToFilter.filter { it.src != null }.takeIf { it.isNotEmpty() }?.toTypedArray()
  }

  suspend fun search(query: String): ResolvedTrack {
    return search(SearchParamsFactory.fromQuery(query))
  }

  /**
   * Runs a fresh search and keeps its results for [getCachedSearchResults].
   *
   * @throws Exception when the search fails
   */
  suspend fun search(params: SearchParams): ResolvedTrack {
    Timber.d("Executing fresh search for: ${params.query} (mode=${params.mode})")

    val searchPath = BrowserPathHelper.createSearchPath(params.query)
    val epoch = clearEpoch

    try {
      // Search results skip validateTrack, so one without a path or src is dropped here:
      // TrackFactory.toMedia3 needs one.
      val searchResults =
        resolveSearch(params)
          .filter { track ->
            val valid = track.path != null || track.src != null
            if (!valid) {
              Timber.w("Dropping search result without path or src: '${track.title}'")
            }
            valid
          }
          .toTypedArray()

      val searchResolvedTrack =
        ResolvedTrack(
          id = null,
          path = searchPath,
          title = "Search: ${params.query}",
          sections = arrayOf(untitledSection(searchResults)),
          children = null,
          carPlaySiriListButton = null,
          artwork = null,
          artworkSource = null,
          request = null,
          artist = null,
          albumPath = null,
          description = null,
          subtitle = null,
          album = null,
          genre = null,
          duration = null,
          src = null,
          style = null,
          disabled = null,
          favorited = null,
          live = null,
          icyCharset = null,
        )

      synchronized(cacheLock) {
        if (epoch == clearEpoch) lastSearch = params.query to searchResults
      }

      cacheChildren(searchResolvedTrack)
      Timber.d(
        "Cached search results for query: ${params.query} with ${searchResults.size} results"
      )

      return searchResolvedTrack
    } catch (e: Exception) {
      // Propagates, like iOS `search`: a caller must tell a failed search from an empty one.
      Timber.e(e, "Error during search for query: ${params.query}")
      throw e
    }
  }

  fun getPath(): String {
    return path
  }

  fun getContent(): ResolvedTrack? {
    return content
  }

  fun getTabs(): Array<Track>? {
    return tabs
  }

  fun setOnPathChanged(callback: (String) -> Unit) {
    onPathChanged = callback
  }

  fun setOnContentChanged(callback: (ResolvedTrack?) -> Unit) {
    onContentChanged = callback
  }

  fun setOnTabsChanged(callback: (Array<Track>) -> Unit) {
    onTabsChanged = callback
  }

  /**
   * Called whenever [artworkResolutions] and the browse-artwork registry are cleared. The caller
   * clears any [BrowseArtworkRegistry] it owns.
   */
  fun setOnArtworkRegistriesCleared(callback: () -> Unit) {
    onArtworkRegistriesCleared = callback
  }

  /** Stops every page fetch and expiry timer; nothing is pushed after. */
  fun dispose() {
    pageScope.cancel()
  }

  /**
   * Refetches the page [path] resolves to when it has expired, and returns once that settles;
   * [setOnPageRefreshed]'s callback tells when it replaced the page.
   */
  suspend fun refreshPage(path: String) {
    val normalizedPath = BrowserPathHelper.stripTrackId(path)
    contentCache.revalidate(normalizedPath) { resolveUncached(normalizedPath) }
  }

  /** Called with a cached page's path once a refetch replaced it. */
  fun setOnPageRefreshed(callback: (String) -> Unit) {
    onPageRefreshed = callback
  }

  /** Called with a cached page's path once the lifetime its response stated has passed. */
  fun setOnPageExpired(callback: (String) -> Unit) {
    onPageExpired = callback
  }

  /**
   * Resolves the tabs once per [clearContentCache]; later calls return that result. The previous
   * tabs stay until new ones resolve.
   */
  suspend fun queryTabs(): Array<Track> {
    val epoch = clearEpoch
    synchronized(cacheLock) { tabs.takeIf { tabsEpoch == epoch } }
      ?.let {
        return it
      }

    Timber.d("Getting navigation tabs")

    val tabs = resolveTabs()

    tabs.forEachIndexed { index, tab ->
      validateTrack(tab, "Tab")
      Timber.d("[TABS] Tab[$index] '${tab.title}': path=${tab.path}")
    }

    synchronized(cacheLock) {
      if (epoch == clearEpoch) {
        this.tabs = tabs
        tabsEpoch = epoch
      }
    }
    return tabs
  }

  companion object {
    internal const val DEFAULT_ROUTE_PATH = "__default__"

    internal const val TABS_ROUTE_PATH = "__tabs__"

    internal const val SEARCH_ROUTE_PATH = "__search__"

    // English, like defaultFormattedError's copy: it still resolves when the JS runtime is gone.
    internal const val DEFAULT_VIEW_MORE_TITLE = "View more"
  }

  private fun findBestRouteMatch(
    path: String,
    routes: Array<NativeRouteEntry>,
  ): Pair<NativeRouteEntry, Map<String, String>>? {
    val routeMap = routes.filter { it.path != DEFAULT_ROUTE_PATH }.associateBy { it.path }

    router.findBestMatch(path, routeMap)?.let { (routePattern, match) ->
      val routeEntry = routeMap[routePattern]!!
      return Pair(routeEntry, match.params)
    }

    routes
      .find { it.path == DEFAULT_ROUTE_PATH }
      ?.let { defaultRoute ->
        return Pair(defaultRoute, emptyMap())
      }

    return null
  }

  private suspend fun resolveRouteEntry(
    entry: NativeRouteEntry,
    path: String,
    routeParams: Map<String, String>,
  ): Fetched<ResolvedTrack> {
    entry.browseCallback?.let { callback ->
      Timber.d("Resolving route via callback")
      val param = BrowserSourceCallbackParam(path, routeParams)
      // Nitro flattens `(ResolvedTrack | BrowseError) | Promise<BrowseResult>` into three arms.
      return Fetched(
        fromCallback {
          withCallbackTimeout {
            callback
              .invoke(param)
              .awaitCancellable()
              .match(
                first = { resolvedTrack -> resolvedTrack },
                second = { browseError -> throw CallbackException(browseError.error) },
                third = { promise ->
                  promise
                    .awaitJsPromise()
                    .match(
                      first = { resolvedTrack -> resolvedTrack },
                      second = { browseError -> throw CallbackException(browseError.error) },
                    )
                },
              )
          }
        }
      )
    }

    entry.browseConfig?.let { apiConfig ->
      Timber.d("Resolving route via API config")
      return executeApiRequest(apiConfig, path, routeParams)
    }

    entry.browseStatic?.let { staticTrack ->
      Timber.d("Resolving route via static track")
      return Fetched(staticTrack)
    }

    throw ContentNotFoundException(path)
  }

  private suspend fun resolveSearch(params: SearchParams): Array<Track> {
    val routes = config.routes ?: return emptyArray()

    val searchEntry = routes.find { it.path == SEARCH_ROUTE_PATH }
    if (searchEntry == null) {
      Timber.w("No search route configured")
      return emptyArray()
    }

    searchEntry.searchCallback?.let { callback ->
      Timber.d("Resolving search via callback")
      return fromCallback { callback.invoke(params).awaitNestedOrTimeout() }
    }

    searchEntry.searchConfig?.let { apiConfig ->
      Timber.d("Resolving search via API config")
      return executeSearchApiRequest(apiConfig, params)
    }

    Timber.w("Search route has no callback or config")
    return emptyArray()
  }

  private suspend fun resolveTabs(): Array<Track> {
    val routes = config.routes ?: return emptyArray()

    val tabsEntry = routes.find { it.path == TABS_ROUTE_PATH }
    if (tabsEntry == null) {
      Timber.d("No tabs route configured")
      return emptyArray()
    }

    Timber.d("Resolving tabs via route entry")
    val resolvedTrack = resolveRouteEntry(tabsEntry, TABS_ROUTE_PATH, emptyMap()).value

    return resolvedTrack.flattenedChildren?.toTypedArray() ?: emptyArray()
  }

  /**
   * One resolver layer, cached apart from the other so a throwing browseResolver leaves the request
   * layer to media, artwork and search. A resolver that throws caches nothing, so the next read
   * retries.
   */
  private inner class ResolvedLayer(
    private val staticConfig: () -> TransformableRequestConfig?,
    private val resolver:
      () -> Func_std__shared_ptr_Promise_std__shared_ptr_Promise_TransformableRequestConfig____?,
  ) {
    // One field, so a reader on another thread never pairs a generation with another's layer.
    @Volatile private var cached: Pair<Int, TransformableRequestConfig?>? = null

    suspend fun get(): TransformableRequestConfig? {
      val current = layerGeneration
      cached?.let { (generation, layer) -> if (generation == current) return layer }
      val resolve = resolver()
      // The TS layer wraps the thunk in Promise.resolve: await the bridge promise, then the JS one.
      val resolved =
        if (resolve == null) staticConfig()
        else fromCallback { resolve.invoke().awaitNestedOrTimeout() }
      if (current == layerGeneration) cached = current to resolved
      return resolved
    }
  }

  /**
   * The request layer for the current generation. Media URLs and artwork read it through here,
   * never `config.request`, which a resolver-only config leaves unset.
   */
  internal suspend fun resolvedRequestConfig(): TransformableRequestConfig? = requestLayer.get()

  /** The browse layer for the current generation. */
  internal suspend fun resolvedBrowseConfig(): TransformableRequestConfig? = browseLayer.get()

  /**
   * The title of the "view more" row appended to a pathed section where the header can't be tapped
   * (Android Auto). Re-read once per generation, so invalidateAllContent picks up a new language.
   * Falls back to [DEFAULT_VIEW_MORE_TITLE] when unset, blank, throwing or outrunning
   * [FALLBACK_TIMEOUT].
   */
  internal suspend fun viewMoreTitle(): String {
    val generation = layerGeneration
    if (resolvedViewMoreTitleGeneration == generation) return resolvedViewMoreTitle
    val title =
      try {
        config.viewMoreTitle?.invoke()?.awaitOrTimeout()?.takeIf { it.isNotBlank() }
      } catch (e: CancellationException) {
        throw e
      } catch (e: Exception) {
        Timber.e(e, "viewMoreTitle callback failed; falling back to the default")
        null
      } ?: DEFAULT_VIEW_MORE_TITLE
    if (generation != layerGeneration) return title
    resolvedViewMoreTitle = title
    resolvedViewMoreTitleGeneration = generation
    return title
  }

  /**
   * Layers request → kind (browse/search) → route; each transform receives the previous output.
   * [path] seeds the base because no layer's static path ever applies; [initialQuery] seeds it
   * because a layer with a transform receives only the base, so its static query never applies.
   * Mirrors iOS `buildApiRequest`.
   *
   * @throws ContentNotFoundException when no layer supplies a baseUrl
   */
  internal suspend fun buildApiRequest(
    kindConfig: TransformableRequestConfig?,
    routeConfig: TransformableRequestConfig?,
    path: String?,
    params: Map<String, String>,
    initialQuery: Map<String, String>? = null,
  ): HttpClient.HttpRequest {
    var merged =
      RequestConfig(
        method = null,
        path = path,
        baseUrl = null,
        headers = null,
        query = null,
        body = null,
        contentType = null,
        userAgent = null,
      )
    resolvedRequestConfig()?.let { merged = RequestConfigBuilder.mergeConfig(merged, it, params) }
    if (!initialQuery.isNullOrEmpty()) {
      merged = merged.copy(query = (merged.query ?: emptyMap()) + initialQuery)
    }
    kindConfig?.let { merged = RequestConfigBuilder.mergeConfig(merged, it, params) }
    routeConfig?.let { merged = RequestConfigBuilder.mergeConfig(merged, it, params) }

    if (merged.baseUrl.isNullOrBlank()) {
      throw ContentNotFoundException(path ?: "")
    }
    return RequestConfigBuilder.buildHttpRequest(merged)
  }

  private suspend fun executeApiRequest(
    apiConfig: TransformableRequestConfig?,
    path: String,
    routeParams: Map<String, String>,
  ): Fetched<ResolvedTrack> {
    return withContext(Dispatchers.IO) {
      // The request layer first, as on iOS and web: its resolver's error wins when both fail.
      resolvedRequestConfig()
      // apiConfig is null for the implicit default.
      val httpRequest = buildApiRequest(resolvedBrowseConfig(), apiConfig, path, routeParams)
      val fetched =
        fetchJson<JsonResolvedTrack>(httpRequest, "a page") {
          // A browse page needs its title (BrowserSource); the tabs page does not.
          if (it.title == null && path != TABS_ROUTE_PATH) {
            throw SerializationException("Field 'title' is required for a browse page")
          }
        }
      fetched.map { it.toNitro(requestedPath = path) }
    }
  }

  private suspend fun executeSearchApiRequest(
    apiConfig: TransformableRequestConfig,
    params: SearchParams,
  ): Array<Track> {
    return withContext(Dispatchers.IO) {
      val searchQueryParams = buildMap {
        put("q", params.query)
        params.mode?.let { put("mode", it.toString().lowercase()) }
        if (params.reference == MediaReference.MY) put("reference", "my")
        params.genre?.let { put("genre", it) }
        params.artist?.let { put("artist", it) }
        params.album?.let { put("album", it) }
        params.title?.let { put("title", it) }
        params.playlist?.let { put("playlist", it) }
      }

      // No browse layer and no route: search is its own kind.
      val httpRequest =
        buildApiRequest(
          kindConfig = apiConfig,
          routeConfig = null,
          // A layer's static path never applies, so the search config's path seeds the base.
          path = apiConfig.path,
          params = emptyMap(),
          initialQuery = searchQueryParams,
        )
      // A bare Track array, unlike browse's page object.
      fetchJson<List<JsonTrack>>(httpRequest, "a track list")
        .value
        .map { it.toNitro() }
        .toTypedArray()
    }
  }

  /**
   * The body of [httpRequest]'s response decoded as [T], which [validate] may still refuse by
   * throwing, kept for the response's [HttpFreshness].
   *
   * @throws HttpStatusException for a non-2xx response, or a 2xx body that is not [expected]
   * @throws NetworkException when the request fails in transit; a request [HttpClient] refuses (an
   *   invalid URL, an unsupported method) throws as it is
   */
  private suspend inline fun <reified T> fetchJson(
    httpRequest: HttpClient.HttpRequest,
    expected: String,
    validate: (T) -> Unit = {},
  ): Fetched<T> {
    val httpResponse =
      httpClient.request(httpRequest).getOrElse { exception ->
        if (exception !is IOException) throw exception
        throw NetworkException("Network request failed: ${exception.message}", exception)
      }
    if (!httpResponse.isSuccessful) {
      Timber.w(
        "HTTP request failed with status ${httpResponse.code} for ${httpRequest.url}: ${httpResponse.body}"
      )
      throw HttpStatusException(httpResponse.code, "Server returned ${httpResponse.code}")
    }
    return try {
      Fetched(
        json.decodeFromString<T>(httpResponse.body).also(validate),
        HttpFreshness.of(httpResponse.headers),
      )
    } catch (e: Exception) {
      throw HttpStatusException(
        httpResponse.code,
        "Server returned ${httpResponse.code} with a response that is not $expected: ${e.message}",
        e,
      )
    }
  }
}

class ContentNotFoundException(val path: String) : Exception("Content not found")

/** A non-2xx response, or a 2xx response whose body does not parse. */
class HttpStatusException(val statusCode: Int, message: String, cause: Throwable? = null) :
  Exception(message, cause)

class NetworkException(message: String, cause: Throwable? = null) : Exception(message, cause)

/** Mirrors NativeBrowserConfiguration from JS. */
data class BrowserConfig(
  val request: TransformableRequestConfig? = null,
  // Resolved once per content generation and merged per request. When set, it replaces `request`,
  // which is then ignored (the JS bridge sets only one of the two).
  val requestResolver:
    Func_std__shared_ptr_Promise_std__shared_ptr_Promise_TransformableRequestConfig____? =
    null,
  val browse: TransformableRequestConfig? = null,
  val browseResolver:
    Func_std__shared_ptr_Promise_std__shared_ptr_Promise_TransformableRequestConfig____? =
    null,
  val media: MediaRequestConfig? = null,
  val artwork: ArtworkRequestConfig? = null,
  // Falls back to `artwork` when null.
  val nowPlayingArtwork: ArtworkRequestConfig? = null,
  // Includes the special __tabs__, __search__ and __default__ routes.
  val routes: Array<NativeRouteEntry>? = null,
  val singleTrack: Boolean = false,
  val androidControllerOfflineError: Boolean = true,
  val viewMoreTitle: (() -> Promise<String>)? = null,
  val viewMoreArtwork: String? = null,
  val findTrack: (suspend (id: String) -> Track?)? = null,
) {
  val hasSearch: Boolean
    get() {
      val searchEntry = routes?.find { it.path == BrowserManager.SEARCH_ROUTE_PATH }
      return searchEntry?.searchCallback != null || searchEntry?.searchConfig != null
    }
}

/** A tap's queue, its start index, and the page it was expanded from. */
data class ExpandedQueue(val tracks: Array<Track>, val startIndex: Int, val sourcePath: String)

/** What a restore's expansion of a persisted track's contextual path gives. */
sealed interface RestoreExpansion {
  data class Queue(val queue: ExpandedQueue) : RestoreExpansion

  /** The page now holds the track only disabled: it never plays. */
  data object Refused : RestoreExpansion

  /** No fresh queue (no contextual path, a failed page): the stored queue loads instead. */
  data object Unavailable : RestoreExpansion
}

/** The page a linked path queues marks the tapped track disabled: the tap plays nothing. */
class DisabledOnLinkedPageException(trackId: String) :
  IllegalStateException("Refusing playback of a track its linked page disables: $trackId")

/**
 * Whether a failed refetch leaves its stale page cached: anything but a definite refusal, which is
 * a 4xx other than 408 and 429, or a 2xx whose body is not a page.
 */
internal fun keepsStalePage(e: Exception): Boolean {
  if (e !is HttpStatusException) return true
  val code = e.statusCode
  return code == 408 || code == 429 || code !in 200..299 && code !in 400..499
}
