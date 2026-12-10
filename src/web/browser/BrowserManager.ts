import type { NavigationErrorType } from '../../features'
import type {
  ArtworkRequestConfig,
  ImageContext,
  ImageSource,
  Track,
  ResolvedTrack,
  SearchParams,
  Section,
  TransformableRequestConfig
} from '../../types'
import type {
  NativeBrowserConfiguration,
  NativeRouteEntry
} from '../../types/browser-native'
import type { HttpClient } from '../http/HttpClient'
import type { FavoriteManager } from './FavoriteManager'
import type { NavigationErrorManager } from './NavigationErrorManager'
import { getTrackIdentity } from '../../utils/getTrackIdentity'
import { assertedNotNullish } from '../../utils/validation'
import { RequestConfigBuilder } from '../http/RequestConfigBuilder'
import { SimpleRouter } from '../SimpleRouter'
import { BrowserPathHelper } from '../util/BrowserPathHelper'
import { fromCallback, runCallback } from '../util/callback'
import { GenerationMemo } from '../util/GenerationMemo'
import { assertBrowsePageShape } from './assertBrowsePageShape'
import { parseSearchResponse } from './parseSearchResponse'
import {
  flattenSections,
  flattenedChildren,
  normalizePage,
  sectionContaining
} from './sections'

/** The page a linked path queues marks the tapped track disabled: the tap plays nothing. */
export class DisabledOnLinkedPageError extends Error {}

/**
 * Manages browser navigation, route resolution, and content loading.
 * Coordinates between HTTP client, favorite manager, and error manager.
 * Matches Android's BrowserManager architecture.
 */
export class BrowserManager {
  private _path: string | undefined
  private _tabs: Track[] | undefined
  private _content: ResolvedTrack | undefined
  private _configuration: NativeBrowserConfiguration = {}
  private router = new SimpleRouter()

  // The request and browse layers: each resolver's result, else the static
  // layer, for the current content generation. The generation bumps on
  // config-set and on invalidateAllContent().
  private requestLayer = new GenerationMemo<
    TransformableRequestConfig | undefined
  >()
  private browseLayer = new GenerationMemo<
    TransformableRequestConfig | undefined
  >()

  // Navigation tracking to prevent race conditions (matches Android's @Volatile currentNavigationId)
  private currentNavigationId = 0

  // Queue expansion tracking (matches Android's queueSourcePath)
  private _queueSourcePath: string | undefined

  // Event callbacks
  onPathChanged: (path: string) => void = () => {}
  onContentChanged: (content: ResolvedTrack | undefined) => void = () => {}
  onTabsChanged: (tabs: Track[]) => void = () => {}

  constructor(
    private httpClient: HttpClient,
    private favoriteManager: FavoriteManager,
    private navigationErrorManager: NavigationErrorManager
  ) {}

  /**
   * Handles navigation errors by extracting error details and setting the navigation error.
   * Extracts code, message, and statusCode from typed errors, or falls back to generic network error.
   * Does nothing once a navigation newer than `navigationId` has started, so a
   * late failure never lands on the page the user moved to.
   */
  private handleNavigationError(
    error: unknown,
    path: string,
    navigationId: number
  ): void {
    if (navigationId !== this.currentNavigationId) return
    if (
      error &&
      typeof error === 'object' &&
      'code' in error &&
      'message' in error &&
      typeof error.message === 'string'
    ) {
      const navError = error as {
        code: NavigationErrorType
        message: string
        statusCode?: number
      }
      this.navigationErrorManager.setNavigationError(
        navError.code,
        navError.message,
        path,
        navError.statusCode
      )
    } else {
      this.navigationErrorManager.setNavigationError(
        'network-error',
        'Failed to load content',
        path
      )
    }
  }

  /**
   * Gets the current navigation path.
   */
  get path(): string | undefined {
    return this._path
  }

  /**
   * Sets the navigation path and triggers navigation.
   */
  set path(value: string | undefined) {
    if (this.hasValidConfiguration()) {
      const pathToNavigate =
        value ?? this._configuration.path ?? this.getDefaultPath()
      if (pathToNavigate) {
        void this.navigate(pathToNavigate)
      }
    }
  }

  /**
   * Gets the current tabs.
   */
  get tabs(): Track[] | undefined {
    return this._tabs
  }

  /**
   * Gets the current content.
   */
  get content(): ResolvedTrack | undefined {
    return this._content
  }

  /**
   * Replaces each track of the current content that `restamp` returns a
   * track for, and emits the content when any was replaced.
   */
  restampContent(restamp: (track: Track) => Track | undefined): void {
    const sections = this._content?.sections
    if (!this._content || !sections) return
    let replaced = false
    const updated = sections.map((section) => ({
      ...section,
      children: section.children.map((track) => {
        const replacement = restamp(track)
        if (!replacement) return track
        replaced = true
        return replacement
      })
    }))
    if (!replaced) return
    this._content = { ...this._content, sections: updated }
    this.onContentChanged(this._content)
  }

  /**
   * Gets the current browser configuration.
   */
  get configuration(): NativeBrowserConfiguration {
    return this._configuration
  }

  /**
   * Gets the current queue source path.
   * Used to track where the current playback queue came from.
   */
  get queueSourcePath(): string | undefined {
    return this._queueSourcePath
  }

  /**
   * Sets the queue source path.
   */
  set queueSourcePath(value: string | undefined) {
    this._queueSourcePath = value
  }

  /**
   * Sets the browser configuration and triggers initial navigation.
   */
  set configuration(value: NativeBrowserConfiguration) {
    this._configuration = value
    this.invalidateLayers()
    this.navigationErrorManager.setFormatCallback(value.formatNavigationError)

    const tabsRoute = value.routes?.find((r) => r.path === '__tabs__')
    if (!tabsRoute && this._tabs) {
      this._tabs = undefined
      this.onTabsChanged([])
    }

    // Determine initial path
    let initialPath = value.path

    // If no path specified, try to get first tab path
    if (!initialPath) {
      const staticTabs = tabsRoute?.browseStatic
        ? flattenedChildren(tabsRoute.browseStatic)
        : []
      initialPath = staticTabs[0]?.path ?? '/'
    }

    if (
      initialPath &&
      (this.hasValidConfiguration() || this.hasBrowseLayer())
    ) {
      void this.navigate(initialPath)
    }
  }

  /**
   * Navigates to a specific path.
   */
  async navigatePath(path: string): Promise<void> {
    await this.navigate(path)
  }

  /**
   * Navigates to a track's path.
   */
  async navigateTrack(track: Track): Promise<void> {
    this.navigationErrorManager.clearNavigationError()
    const path = track.path
    if (!path) {
      console.warn('Track has no path to navigate to')
      return
    }
    await this.navigate(path)
  }

  /**
   * Notifies that content at a specific path has changed.
   * If the path is currently displayed, triggers a refresh.
   */
  notifyContentChanged(path: string): void {
    if (this._path === path) {
      void this.navigate(path, { refresh: true })
    }
  }

  /**
   * Invalidates all browse content. Web shows a single path at a time and
   * doesn't keep a content cache, so this just re-navigates the current path
   * to re-resolve it.
   */
  invalidateAllContent(): void {
    this.invalidateLayers()
    if (this._path) {
      void this.navigate(this._path, { refresh: true })
    }
  }

  /**
   * Main navigation logic.
   * Resolves content for the given path and updates state.
   * Uses navigation ID to prevent race conditions (matches Android's BrowserManager.kt:586-607).
   * A `refresh` keeps the current content until a new page replaces it, so a
   * failed reload leaves it on screen.
   */
  private async navigate(
    path: string,
    { refresh = false }: { refresh?: boolean } = {}
  ): Promise<void> {
    // Increment navigation ID and capture for this navigation
    // This prevents stale responses from overwriting newer ones
    const navigationId = ++this.currentNavigationId

    try {
      // Show the loading state: a refresh keeps the content meanwhile
      this._path = path
      this.navigationErrorManager.clearNavigationError()
      this.onPathChanged(path)
      if (!refresh) {
        this._content = undefined
        this.onContentChanged(undefined)
      }

      // Resolve content for this path
      // Search paths use a separate code path that doesn't add contextual URLs
      // This matches Android where search() bypasses resolve() entirely
      const isSearchPath = path.startsWith(BrowserPathHelper.SEARCH_PATH_PREFIX)
      let content = isSearchPath
        ? await this.resolveSearchContent(path)
        : await this.resolveContent(path)

      // Check if this is still the current navigation before applying result
      if (navigationId !== this.currentNavigationId) {
        // A newer navigation started - discard this result
        return
      }

      // Resolution returns canonical sectioned pages; add contextual paths
      // to non-search content (matches Android behavior where search()
      // bypasses the resolve() contextual-path logic). Copies avoid mutating
      // the original config object (e.g., browseStatic from routes), which
      // would break search that reads from the same source.
      if (content?.sections && !isSearchPath) {
        content = {
          ...content,
          sections: this.addContextualPaths(path, content.sections)
        }
      }

      // Transform artwork URLs (populates artworkSource)
      if (content) {
        content = await this.transformArtworkForContent(content)
      }

      // After the last await, so a setFavorites made while the page resolved
      // reaches it.
      if (content) {
        content = this.favoriteManager.hydrateChildren(content)
      }

      // Final check before applying result
      if (navigationId !== this.currentNavigationId) {
        return
      }

      if (content || !refresh) {
        this._content = content
        this.onContentChanged(content)
      }

      // Query and update tabs if configuration has __tabs__ route
      const tabsRoute = this._configuration.routes?.find(
        (r) => r.path === '__tabs__'
      )
      if (tabsRoute) {
        const tabs = await this.queryTabs()

        // Check again before applying tabs
        if (navigationId !== this.currentNavigationId) {
          return
        }

        if (tabs) {
          this._tabs = tabs
          this.onTabsChanged(tabs)
        }
      }
    } catch (error) {
      // Only apply error if this is still the current navigation
      if (navigationId !== this.currentNavigationId) {
        return
      }

      console.error('Navigation failed:', error)
      if (!refresh) {
        this._content = undefined
        this.onContentChanged(undefined)
      }

      this.handleNavigationError(error, path, navigationId)
    }
  }

  /**
   * Stamps contextual paths onto a page's sections. A playable track gets a
   * contextual path carrying its identity (id ?? src) so the queue can be
   * re-expanded from it later, plus its flat page position (children
   * concatenated in section order — ADR 0009/0010) as a duplicate-identity
   * tie-breaker. A section that queues its `path` stamps its tracks against
   * that page, by identity alone. Non-playable tracks are shallow-copied to
   * avoid mutating original config objects (e.g., browseStatic from routes).
   */
  private addContextualPaths(path: string, sections: Section[]): Section[] {
    let index = 0
    return sections.map((section) => {
      const linkedPath = section.queue === 'path' ? section.path : undefined
      return {
        ...section,
        children: section.children.map((track) => {
          const flatIndex = index++
          const identity = getTrackIdentity(track)
          if (track.src && identity) {
            return {
              ...track,
              path: linkedPath
                ? BrowserPathHelper.buildLinked(
                    linkedPath,
                    identity,
                    path,
                    flatIndex
                  )
                : BrowserPathHelper.build(path, identity, flatIndex)
            }
          }
          return { ...track }
        })
      }
    })
  }

  /**
   * Resolves search content from a search path.
   * Returns a canonical sectioned page — one untitled section of raw search
   * results (no contextual URLs), like the native `makeSearchResult`.
   * Matches Android's BrowserManager.search() which bypasses resolve() entirely.
   *
   * A failed search propagates, so `navigate` turns it into a navigation error
   * the way it does a failed browse resolve.
   *
   * @param searchPath The search path (format: /__search?q=query)
   * @returns ResolvedTrack containing search results as one untitled section
   */
  private async resolveSearchContent(
    searchPath: string
  ): Promise<ResolvedTrack | undefined> {
    // Extract query from search path
    const queryMatch = searchPath.match(/[?&]q=([^&]*)/)
    if (!queryMatch) {
      console.warn('Invalid search path, missing query parameter:', searchPath)
      return undefined
    }
    const query = decodeURIComponent(queryMatch[1] ?? '')

    const searchResults = await this.executeSearch({
      query,
      reference: 'unknown'
    })
    if (!searchResults) {
      console.warn('No __search__ route configured')
      return undefined
    }

    // Search callbacks should return fresh tracks without contextual paths (like Android)
    return normalizePage({
      path: searchPath,
      title: `Search: ${query}`,
      children: searchResults
    })
  }

  /**
   * Transforms artwork URLs for content and its children.
   * Supports both static config and resolve/transform callbacks.
   * Matches Android's artwork URL transformation with full Track access.
   */
  private async transformArtworkForContent(
    content: ResolvedTrack
  ): Promise<ResolvedTrack> {
    // No short-circuit on a missing artwork config: Android gates per *track*
    // (`artworkConfig == null && track.artwork == null`), so a track carrying a
    // plain `artwork` URL still gets an `artworkSource`. Returning early here
    // meant an app with no `artwork` block never populated the field at all —
    // `resolveArtworkSourceAsync` already handles the no-config case the way
    // `resolveArtworkUrl` does on Android.
    // Transform parent artwork
    const parentArtworkSource = await this.resolveArtworkSource(content)

    // Transform children artwork, section by section
    const transformTrack = async (track: Track): Promise<Track> => {
      const artworkSource = await this.resolveArtworkSource(track)
      if (artworkSource && !track.artworkSource) {
        return { ...track, artworkSource }
      }
      return track
    }
    let transformedSections: Section[] | undefined
    if (content.sections) {
      transformedSections = await Promise.all(
        content.sections.map(async (section) => ({
          ...section,
          children: await Promise.all(section.children.map(transformTrack))
        }))
      )
    }

    return {
      ...content,
      artworkSource: parentArtworkSource ?? content.artworkSource,
      sections: transformedSections ?? content.sections
    }
  }

  /**
   * Resolves content for a single route entry (callback, static, or config).
   * Returns `undefined` only when the route defines no source; any failure
   * throws so `navigate` turns it into a navigation error and `queryTabs` can
   * keep prior tabs without surfacing an error.
   */
  private async resolveRouteContent(
    route: NativeRouteEntry,
    path: string,
    routeParams: Record<string, string>
  ): Promise<ResolvedTrack | undefined> {
    if (route.browseCallback) {
      const browseCallback = route.browseCallback
      const result = await runCallback(() =>
        browseCallback({ path, routeParams })
      )
      if ('error' in result) {
        throw Object.assign(new Error(result.error), {
          code: 'callback-error' satisfies NavigationErrorType
        })
      }
      return normalizePage(result)
    }

    // normalizePage also copies, so the config object itself is never handed out
    if (route.browseStatic) {
      return normalizePage(route.browseStatic)
    }

    if (route.browseConfig) {
      return normalizePage(
        await this.resolveFromConfig(
          this._configuration.browse,
          route.browseConfig,
          path,
          routeParams
        )
      )
    }

    return undefined
  }

  /**
   * Ensures the request layer is resolved for the current generation and
   * returns it — the resolver's result when a `requestResolver` is configured,
   * else the static `request`.
   *
   * Consumers outside the browse path (media URL building, artwork) must reach
   * the request layer through this rather than reading `configuration.request`,
   * or a resolver-only config silently loses its baseUrl, headers and transform
   * exactly where a credential is needed. Mirrors Android's
   * `BrowserManager.resolvedRequestConfig()`, which carries the same warning.
   */
  async resolvedRequestConfig(): Promise<
    TransformableRequestConfig | undefined
  > {
    return this.requestLayer.value(async () => {
      const { requestResolver, request } = this._configuration
      return requestResolver ? runCallback(() => requestResolver()) : request
    })
  }

  /**
   * {@link resolvedRequestConfig} for media and artwork, where a failing
   * resolver costs only its own layer: `undefined` once it rejects. Mirrors
   * Android's `resolvedRequestConfigOrNull`.
   */
  async resolvedRequestConfigOrNone(
    what: string
  ): Promise<TransformableRequestConfig | undefined> {
    try {
      return await this.resolvedRequestConfig()
    } catch (e) {
      console.error(`Failed to resolve the request layer for ${what}`, e)
      return undefined
    }
  }

  /**
   * `track`'s artwork through the resolved request layer and `artworkConfig`,
   * else the `artwork` config.
   */
  async resolveArtworkSource(
    track: Track,
    imageContext?: ImageContext,
    artworkConfig: ArtworkRequestConfig | undefined = this._configuration
      .artwork
  ): Promise<ImageSource | undefined> {
    return RequestConfigBuilder.resolveArtworkSourceAsync(
      track,
      await this.resolvedRequestConfigOrNone('artwork'),
      artworkConfig,
      imageContext
    )
  }

  private invalidateLayers(): void {
    this.requestLayer.invalidate()
    this.browseLayer.invalidate()
  }

  private resolvedBrowseConfig(): Promise<
    TransformableRequestConfig | undefined
  > {
    return this.browseLayer.value(async () => {
      const { browseResolver, browse } = this._configuration
      return browseResolver ? runCallback(() => browseResolver()) : browse
    })
  }

  /**
   * Resolves content from the layered request config chain:
   * `request` (shared) → `kindConfig` (browse/search) → `routeConfig` (route).
   * Each layer's transform receives the previous layer's output; a layer with no
   * transform merges its static fields. `routeConfig` is undefined for the
   * implicit browse default; `kindConfig` is undefined for search.
   *
   * Mirrors native's BrowserManager.resolveFromConfig.
   */
  private async resolveFromConfig(
    kindConfig: TransformableRequestConfig | undefined,
    routeConfig: TransformableRequestConfig | undefined,
    path: string,
    params: Record<string, string>
  ): Promise<ResolvedTrack> {
    const request = await this.resolvedRequestConfig()
    const browse = await this.resolvedBrowseConfig()
    const merged = await fromCallback(() =>
      RequestConfigBuilder.applyLayers(
        { path },
        [
          request,
          // fall back to the route's kind config when no browse layer is configured
          browse ?? kindConfig,
          routeConfig
        ],
        params
      )
    )
    return this.httpClient.executeRequest(merged, (body) =>
      assertBrowsePageShape(body, path)
    )
  }

  /**
   * Executes a search against the configured `__search__` route.
   * Returns `undefined` when no `__search__` route is configured.
   */
  async executeSearch(params: SearchParams): Promise<Track[] | undefined> {
    const searchRoute = this._configuration.routes?.find(
      (r) => r.path === '__search__'
    )
    if (!searchRoute) {
      return undefined
    }

    if (searchRoute.searchCallback) {
      const searchCallback = searchRoute.searchCallback
      return runCallback(() => searchCallback(params))
    }

    if (searchRoute.searchConfig) {
      const searchQueryParams: Record<string, string> = { q: params.query }
      if (params.mode) searchQueryParams.mode = params.mode
      if (params.reference === 'my') searchQueryParams.reference = 'my'
      if (params.genre) searchQueryParams.genre = params.genre
      if (params.artist) searchQueryParams.artist = params.artist
      if (params.album) searchQueryParams.album = params.album
      if (params.title) searchQueryParams.title = params.title
      if (params.playlist) searchQueryParams.playlist = params.playlist
      return this.fetchSearchResults(
        searchRoute.searchConfig,
        searchQueryParams
      )
    }

    return []
  }

  /**
   * Fetches search results via the layered `request → search` chain (search is
   * its own kind — no browse layer). Query params are seeded on the base so
   * they survive both static merge and a search `transform`.
   */
  private async fetchSearchResults(
    searchConfig: TransformableRequestConfig,
    queryParams: Record<string, string>
  ): Promise<Track[]> {
    const request = await this.resolvedRequestConfig()
    const merged = await fromCallback(() =>
      RequestConfigBuilder.applyLayers(
        { path: searchConfig.path, query: queryParams },
        [request, searchConfig],
        queryParams
      )
    )
    return this.httpClient.executeRequest(merged, parseSearchResponse)
  }

  /**
   * Resolves content for a specific path using configured routes.
   * Like the native resolve pipelines, the returned page is canonical
   * sectioned shape — `children` sugar is normalized away at this seam.
   */
  private async resolveContent(path: string): Promise<ResolvedTrack> {
    const routes = this._configuration.routes
    let matched:
      | { route: NativeRouteEntry; params: Record<string, string> }
      | undefined

    if (routes && routes.length > 0) {
      const routePatterns: Record<string, NativeRouteEntry> = {}
      for (const route of routes) {
        if (!route.path.startsWith('__') && !(route.path in routePatterns)) {
          routePatterns[route.path] = route
        }
      }

      const match = this.router.findBestMatch(path, routePatterns)
      if (match) {
        matched = {
          route: routePatterns[match[0]]!,
          params: match[1].params
        }
      } else {
        const defaultRoute = routes.find((r) => r.path === '__default__')
        if (defaultRoute) {
          matched = { route: defaultRoute, params: { path } }
        }
      }
    }

    if (matched) {
      const content = await this.resolveRouteContent(
        matched.route,
        path,
        matched.params
      )
      if (content) return content
    } else if (
      // Implicit default — no matching route, fetch the path via the layered
      // request → browse chain.
      this.hasBrowseLayer()
    ) {
      return normalizePage(
        await this.resolveFromConfig(
          this._configuration.browse,
          undefined,
          path,
          { path }
        )
      )
    }

    throw Object.assign(new Error('Content not found'), {
      code: 'content-not-found' satisfies NavigationErrorType
    })
  }

  /**
   * Queries tabs from the `__tabs__` route. Returns `[]` when the route has no
   * source, and `undefined` when querying fails so the caller keeps prior tabs
   * without setting a navigation error.
   */
  private async queryTabs(): Promise<Track[] | undefined> {
    const tabsRoute = this._configuration.routes?.find(
      (r) => r.path === '__tabs__'
    )
    if (!tabsRoute) {
      return []
    }

    try {
      const result = await this.resolveRouteContent(tabsRoute, '/', {})
      if (!result) {
        return []
      }
      // Tabs are a flat list, not a page — a sectioned tabs source flattens.
      const tabs = flattenSections(result.sections)

      // Transform artwork URLs on tabs via the async resolver so the shared
      // request layer (incl. its transform) applies, matching content/search.
      // Gated per track inside the resolver, as on Android — see
      // `transformArtworkForContent`.
      return await Promise.all(
        tabs.map(async (track) => {
          const artworkSource = await this.resolveArtworkSource(track)
          if (artworkSource && !track.artworkSource) {
            return { ...track, artworkSource }
          }
          return track
        })
      )
    } catch (error) {
      console.error('Failed to query tabs:', error)
      return undefined
    }
  }

  /**
   * Checks if the configuration has valid routes.
   */
  private hasValidConfiguration(): boolean {
    return (
      this._configuration.routes !== undefined &&
      this._configuration.routes.length > 0
    )
  }

  /**
   * Whether a request or browse layer, static or resolver, can fetch a path
   * that matches no route.
   */
  private hasBrowseLayer(): boolean {
    return Boolean(
      this._configuration.request ||
      this._configuration.requestResolver ||
      this._configuration.browse ||
      this._configuration.browseResolver
    )
  }

  /**
   * Expands a queue from a contextual URL.
   * Resolves the parent container to get all siblings.
   * Matches Android's BrowserManager.expandQueueFromContextualPath() behavior.
   *
   * A `'path'`-queued section's child that its linked page does not queue
   * queues its own section, on the page it was tapped on, which is then the
   * queue's `sourcePath`; one the page disables throws
   * `DisabledOnLinkedPageError` instead.
   *
   * @param contextualPath The contextual path (format: /path?__trackId=trackSrc)
   * @returns The tracks, selectedIndex and source page, or undefined if expansion fails
   */
  async expandQueueFromContextualPath(
    contextualPath: string
  ): Promise<
    { tracks: Track[]; selectedIndex: number; sourcePath: string } | undefined
  > {
    const linked = await this.expandScoped(contextualPath)
    if (linked) {
      return {
        ...linked,
        sourcePath: BrowserPathHelper.stripTrackId(contextualPath)
      }
    }
    const origin = BrowserPathHelper.extractOrigin(contextualPath)
    const fallback = origin && (await this.expandScoped(origin))
    return origin && fallback
      ? { ...fallback, sourcePath: BrowserPathHelper.stripTrackId(origin) }
      : undefined
  }

  private async expandScoped(
    contextualPath: string
  ): Promise<{ tracks: Track[]; selectedIndex: number } | undefined> {
    const trackId = BrowserPathHelper.extractTrackId(contextualPath)
    if (!trackId) return undefined

    try {
      // Resolve the parent container to get all siblings
      const parentPath = BrowserPathHelper.stripTrackId(contextualPath)
      const parentResolvedTrack = await this.resolveContent(parentPath)
      const rawSections = parentResolvedTrack.sections

      if (!rawSections || rawSections.every((s) => s.children.length === 0)) {
        console.warn('Parent has no children, cannot expand queue')
        return undefined
      }

      // Stamp contextual paths so queued tracks carry their own queue context
      // (navigate() stamps the displayed page the same way).
      const sections = this.addContextualPaths(parentPath, rawSections)

      // Queue scope is the tapped section, not the whole page (ADR 0006).
      // The stamped flat index pins which section (and which copy) was
      // tapped when the same identity appears more than once; a stale index
      // falls back to the first section holding an enabled copy. An identity
      // that no longer appears on the page aborts the expansion — the caller
      // falls back to the single track.
      const tappedIndex = BrowserPathHelper.extractIndex(contextualPath)
      const scoped = sectionContaining(sections, trackId, tappedIndex)
      if (!scoped) {
        console.warn(
          `Track with identity='${trackId}' not found on parent page`
        )
        return undefined
      }

      // Filter to only playable tracks (tracks with src). A disabled track is
      // unavailable — queue expansion excludes it, so auto-advance never
      // meets one (Track.disabled).
      const isQueueable = (track: Track) =>
        track.src != null && track.disabled !== true
      const playableTracks = scoped.tracks.filter(isQueueable)
      if (
        scoped.onlyDisabled &&
        BrowserPathHelper.extractOrigin(contextualPath)
      ) {
        throw new DisabledOnLinkedPageError(trackId)
      }

      if (playableTracks.length === 0) {
        console.warn('Section has no playable tracks, cannot expand queue')
        return undefined
      }

      // Selected position: the pinned copy when the stamp survived, else
      // the first enabled identity match.
      let selectedIndex = -1
      if (scoped.tappedOffset !== undefined) {
        const tapped = scoped.tracks[scoped.tappedOffset]
        if (tapped != null && isQueueable(tapped)) {
          selectedIndex =
            scoped.tracks.slice(0, scoped.tappedOffset + 1).filter(isQueueable)
              .length - 1
        }
      }
      if (selectedIndex < 0) {
        selectedIndex = playableTracks.findIndex(
          (track) => getTrackIdentity(track) === trackId
        )
      }

      if (selectedIndex < 0) {
        console.warn(
          `Track with identity='${trackId}' not found in playable children`
        )
        return undefined
      }

      // Check singleTrack setting - if true, return only the selected track
      if (this._configuration.singleTrack) {
        return {
          tracks: [assertedNotNullish(playableTracks[selectedIndex])],
          selectedIndex: 0
        }
      }
      return { tracks: playableTracks, selectedIndex }
    } catch (error) {
      if (error instanceof DisabledOnLinkedPageError) throw error
      console.error(
        `Error expanding queue from contextual path: ${contextualPath}`,
        error
      )
      return undefined
    }
  }

  /**
   * Resolves media items for playback with queue expansion support.
   * Handles search results, contextual URLs, and fallback to single track.
   * Matches Android's BrowserManager.resolveMediaItemsForPlayback() behavior.
   *
   * @param tracks The tracks to resolve
   * @param startIndex The starting index
   * @param startPositionMs The starting position in milliseconds
   * @param searchQuery Optional search query that generated these tracks
   * @returns Object with expanded tracks and starting index, and the parent
   *   path the queue was expanded from, which the caller records as
   *   {@link queueSourcePath} when it applies the queue
   */
  async resolveMediaItemsForPlayback(
    tracks: Track[],
    startIndex: number,
    startPositionMs: number,
    searchQuery?: string
  ): Promise<{
    tracks: Track[]
    startIndex: number
    startPositionMs: number
    sourcePath?: string
  }> {
    // Single track: check for search context or contextual path
    if (tracks.length === 1) {
      const track = assertedNotNullish(tracks[0])
      const trackPath = track.path

      // If search query present, expand search results
      if (searchQuery) {
        // Execute search (will hit cache if already performed). Disabled
        // tracks never play, so they never enter a search-built queue
        // (Track.disabled — mirrors both native platforms).
        const searchResults = await this.resolveSearchContent(
          BrowserPathHelper.createSearchPath(searchQuery)
        )
        const searchTracks = flattenSections(searchResults?.sections).filter(
          (t) => t.disabled !== true
        )

        if (searchTracks.length > 0) {
          // Find the selected track in search results by path or identity
          // (matches Android's three-way mediaId match)
          const identity = getTrackIdentity(track)
          const selectedIdx = searchTracks.findIndex(
            (t) =>
              t.path === trackPath ||
              (identity !== undefined && getTrackIdentity(t) === identity)
          )

          if (selectedIdx >= 0) {
            return {
              tracks: searchTracks,
              startIndex: selectedIdx,
              startPositionMs
            }
          }
        }
      }

      // Check if contextual path - expand from parent
      // Note: The queueSourcePath optimization is handled by the caller (NativeAudioBrowser.navigateTrackAsync)
      // which has access to the existing queue and can skip to the track directly.
      // This matches Android where MediaSessionCallback handles the optimization before calling
      // BrowserManager.resolveMediaItemsForPlayback.
      if (trackPath && BrowserPathHelper.isContextual(trackPath)) {
        const expanded = await this.expandQueueFromContextualPath(trackPath)

        if (expanded) {
          return {
            tracks: expanded.tracks,
            startIndex: expanded.selectedIndex,
            startPositionMs,
            sourcePath: expanded.sourcePath
          }
        }
      }
    }

    // No expansion - use tracks as-is
    return { tracks, startIndex, startPositionMs }
  }

  /**
   * Gets the default navigation path (first tab path or '/').
   */
  private getDefaultPath(): string {
    // Try to get first tab as default path
    if (this._tabs && this._tabs.length > 0) {
      const firstTab = this._tabs[0]
      return firstTab?.path ?? '/'
    }
    return '/'
  }
}
