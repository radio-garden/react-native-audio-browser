import type { NavigationErrorKind } from '../../types/browser'

const isAbsoluteUrl = (url: string): boolean =>
  /^([a-z][a-z\d+.-]*:|\/\/)/i.test(url)

const CONTEXTUAL_TRACK_PARAM = '__trackId'
const CONTEXTUAL_INDEX_PARAM = '__index'
const CONTEXTUAL_FROM_PARAM = '__from'
const CONTEXTUAL_FROM_INDEX_PARAM = '__fromIndex'

const CONTEXTUAL_PARAMS = [
  CONTEXTUAL_TRACK_PARAM,
  CONTEXTUAL_INDEX_PARAM,
  CONTEXTUAL_FROM_PARAM,
  CONTEXTUAL_FROM_INDEX_PARAM
] as const

function splitQuery(
  path: string
): { head: string; pairs: string[] } | undefined {
  const mark = path.indexOf('?')
  if (mark < 0) return undefined
  return {
    head: path.slice(0, mark),
    pairs: path.slice(mark + 1).split('&')
  }
}

/**
 * Utility for handling browser paths and contextual URLs in the media browser system.
 * Mirrors Android's BrowserPathHelper.kt
 *
 * Handles two types of special paths:
 * 1. System paths (prefixed with `/__`): Root, recent, and search paths
 * 2. Contextual URLs: Embed parent context in track identifiers for Media3 integration
 *
 * Contextual URL format: `{parentPath}?__trackId={trackIdentity}&__index={childIndex}`
 * Example: "/library/radio?__trackId=song.mp3&__index=2"
 *
 * `__trackId` is the identity check; `__index` (the child's position on the
 * page at stamp time) is only a tie-breaker between surfaces that carry the
 * same identity — a stale index never selects a different track.
 *
 * This allows:
 * - Media3 to reference playable-only tracks (tracks with `src` but no `url`)
 * - Cache lookup to work consistently
 * - Parent context to be preserved for queue restoration
 */
export const BrowserPathHelper = {
  /** Search path prefix (full path is /__search?q=query) */
  SEARCH_PATH_PREFIX: '/__search',

  /** Query parameter name for contextual track identifiers */
  CONTEXTUAL_TRACK_PARAM,

  /** Query parameter name for the tapped child's page position (tie-breaker) */
  CONTEXTUAL_INDEX_PARAM,

  /** Query parameters naming the page a `'path'`-queued child was tapped on, and its position there */
  CONTEXTUAL_FROM_PARAM,
  CONTEXTUAL_FROM_INDEX_PARAM,

  /**
   * Whether a navigation error on this path came from a browse or a search
   */
  navigationErrorKind(path: string): NavigationErrorKind {
    return path.startsWith(`${this.SEARCH_PATH_PREFIX}?`) ? 'search' : 'browse'
  },

  /**
   * Create a search path for a given query
   */
  createSearchPath(query: string): string {
    const encodedQuery = encodeURIComponent(query)
    return `${this.SEARCH_PATH_PREFIX}?q=${encodedQuery}`
  },

  /**
   * Checks if a path contains a contextual track identifier.
   *
   * @param path The URL path to check
   * @returns true if the path contains the contextual track parameter
   */
  isContextual(path: string): boolean {
    return (
      path.includes(`?${this.CONTEXTUAL_TRACK_PARAM}=`) ||
      path.includes(`&${this.CONTEXTUAL_TRACK_PARAM}=`)
    )
  },

  /**
   * Strips the contextual parameters (__trackId and __index) from a contextual
   * URL to get the parent path. If the URL is not contextual, returns it unchanged.
   *
   * @param url The URL to process
   * @returns The URL without the contextual parameters
   *
   * Example: "/library/radio?__trackId=song.mp3&__index=2" → "/library/radio"
   * Example: "/search?q=jazz&__trackId=song.mp3" → "/search?q=jazz"
   */
  stripTrackId(url: string): string {
    if (!this.isContextual(url)) {
      return url
    }

    const split = splitQuery(url)
    if (!split) return url

    const kept = split.pairs.filter(
      (pair) => !CONTEXTUAL_PARAMS.some((param) => pair.startsWith(`${param}=`))
    )
    return kept.length > 0 ? `${split.head}?${kept.join('&')}` : split.head
  },

  /**
   * Builds a contextual URL by appending a track identifier — and optionally
   * the tapped child's page position — to a parent path.
   *
   * @param trackId The track identity (`id` when non-empty, else `src`)
   * @param index The child's position on the page at stamp time (tie-breaker)
   *
   * Example: build("/library", "song.mp3", 2) → "/library?__trackId=song.mp3&__index=2"
   */
  build(parentPath: string, trackId: string, index?: number): string {
    const separator = parentPath.includes('?') ? '&' : '?'
    const indexParam =
      index === undefined ? '' : `&${this.CONTEXTUAL_INDEX_PARAM}=${index}`
    return `${parentPath}${separator}${this.CONTEXTUAL_TRACK_PARAM}=${encodeURIComponent(trackId)}${indexParam}`
  },

  /**
   * The contextual path of a `'path'`-queued section's child: against the
   * `linkedPath` page, by identity alone, carrying the `originPath` page it
   * sits on and its `originIndex` there.
   */
  buildLinked(
    linkedPath: string,
    trackId: string,
    originPath: string,
    originIndex: number
  ): string {
    return `${this.build(linkedPath, trackId)}&${this.CONTEXTUAL_FROM_PARAM}=${encodeURIComponent(originPath)}&${this.CONTEXTUAL_FROM_INDEX_PARAM}=${originIndex}`
  },

  /**
   * The contextual path `path`'s track has on the page it was tapped on, or
   * undefined when `path` was not built by `buildLinked`.
   */
  extractOrigin(path: string): string | undefined {
    const trackId = this.extractTrackId(path)
    const origin =
      trackId && this.extractParam(path, this.CONTEXTUAL_FROM_PARAM)
    if (!trackId || !origin) return undefined
    const raw = this.extractParam(path, this.CONTEXTUAL_FROM_INDEX_PARAM)
    const index =
      raw !== undefined && /^\d+$/.test(raw)
        ? Number.parseInt(raw, 10)
        : undefined
    return this.build(origin, trackId, index)
  },

  /**
   * Extracts the track ID from a contextual URL.
   * Returns undefined if the URL is not contextual or doesn't contain the track ID parameter.
   *
   * @param path The contextual URL to parse
   * @returns The extracted track ID, or undefined if not found
   *
   * Example: "/library/radio?__trackId=song.mp3" → "song.mp3"
   */
  extractTrackId(path: string): string | undefined {
    if (!this.isContextual(path)) {
      return undefined
    }
    return this.extractParam(path, this.CONTEXTUAL_TRACK_PARAM)
  },

  /**
   * Extracts the stamped page index from a contextual URL, or undefined when
   * the URL is not contextual or carries no (valid, non-negative) index.
   *
   * Example: "/library/radio?__trackId=song.mp3&__index=2" → 2
   */
  extractIndex(path: string): number | undefined {
    if (!this.isContextual(path)) {
      return undefined
    }

    const raw = this.extractParam(path, this.CONTEXTUAL_INDEX_PARAM)
    if (raw === undefined || !/^\d+$/.test(raw)) {
      return undefined
    }
    return Number.parseInt(raw, 10)
  },

  /**
   * Extracts a single query parameter from a contextual path without
   * interpreting `#` as a URL fragment, so parent paths with `#` survive.
   */
  extractParam(path: string, param: string): string | undefined {
    const split = splitQuery(path)
    if (!split) return undefined
    const prefix = `${param}=`
    const pair = split.pairs.find((entry) => entry.startsWith(prefix))
    if (!pair) return undefined
    const raw = pair.slice(prefix.length)
    try {
      return decodeURIComponent(raw)
    } catch {
      return raw
    }
  },

  /**
   * Combines a base URL with a path, ensuring proper slash handling.
   *
   * @param baseUrl The base URL (can be undefined)
   * @param path The path to append
   * @returns The combined URL with proper slash handling
   *
   * Examples:
   * - buildUrl("http://example.com", "api/test") → "http://example.com/api/test"
   * - buildUrl("http://example.com/", "/api/test") → "http://example.com/api/test"
   * - buildUrl(undefined, "/api/test") → "/api/test"
   * - buildUrl(undefined, "http://full.url") → "http://full.url"
   * - buildUrl("http://example.com", "blob:http://app/id") → "blob:http://app/id"
   * - buildUrl("http://example.com", "//cdn.example.com/a") → "//cdn.example.com/a"
   */
  buildUrl(baseUrl: string | undefined, path: string): string {
    if (!baseUrl || isAbsoluteUrl(path)) {
      return path
    }

    // Ensure baseUrl ends with / and path doesn't start with /
    const normalizedBase = baseUrl.replace(/\/+$/, '') + '/'
    const normalizedPath = path.replace(/^\/+/, '')
    return `${normalizedBase}${normalizedPath}`
  }
} as const
