import type { NavigationError } from '../features/errors'
import type { ResolvedTrack, Track } from './browser-nodes.ts'

/**
 * Event fired when a playable track is about to load: a browse-row tap or a
 * `navigate(track)` call.
 */
export interface TrackLoadEvent {
  /** The track that will be loaded */
  track: Track
  /** The resolved queue of tracks */
  queue: Track[]
  /** The index of the track in the queue */
  startIndex: number
  /**
   * Where an Android media controller asked playback to start, in seconds: the
   * player's current position when it asked to keep it, absent when it asked to
   * reset or sent none.
   */
  startPosition?: number
}

/**
 * Callback for handling track load events.
 * When set on BrowserConfiguration, loading a playable track — a browse-row
 * tap or a `navigate(track)` call — invokes this handler instead of the
 * library auto-loading/playing it. The native side awaits the returned
 * promise before proceeding (e.g., showing Now Playing in CarPlay).
 */
export type HandleTrackLoadCallback = (event: TrackLoadEvent) => Promise<void>

/** What a browse callback receives: the path, and the params its route matched. */
export type BrowserSourceCallbackParam = {
  path: string
  routeParams?: Record<string, string>
}

/**
 * Return BrowseError from a browse callback to display an error to the user.
 * CarPlay and Android Auto show the error in place of the list: as the CarPlay
 * list's message, and as an error row in Android Auto. The title comes from
 * `formatNavigationError` (default "Error"), and your string is the message.
 *
 * On the app side, the error is surfaced as a `NavigationError` with
 * `code: 'callback-error'`. Use `useNavigationError()` to get the error details,
 * or `useFormattedNavigationError()` for a display-friendly version.
 *
 * @example
 * ```ts
 * routes: {
 *   '/premium': async ({ path }) => {
 *     if (!user.subscribed) {
 *       return { error: 'Please subscribe to access this content' }
 *     }
 *     return fetchContent(path)
 *   }
 * }
 * ```
 */
export type BrowseError = {
  error: string
}

/**
 * Result type for browse callbacks.
 * Can be either a ResolvedTrack (success) or BrowseError (failure).
 */
export type BrowseResult = ResolvedTrack | BrowseError

/** Browse callback: returns the page for a path, or a {@link BrowseError}. */
export type BrowserSourceCallback = (
  param: BrowserSourceCallbackParam
) => BrowseResult | Promise<BrowseResult>

/**
 * Search mode — the *container vertical*: what KIND of result the user asked
 * for. Orthogonal to the filter props (`genre`/`artist`/`album`/`title`/
 * `playlist`), which say *which* item. `mode` is optional: when absent, the
 * request is unstructured (text-search `query`) or unclassified.
 *
 * - `any`: play anything sensible — "play something" / smart shuffle (query
 *   empty). Android also maps its generic "play music" focus here, since it
 *   can't isolate the music vertical the way iOS can.
 * - `song`: an individual track
 * - `playlist`: a named playlist / mix
 * - `station`: a live radio station / channel
 * - `podcast`: a podcast (series, episode, or station)
 * - `audiobook`: an audiobook
 * - `news`: news content
 * - `music`: the music vertical, as opposed to talk/podcasts/audiobooks
 *   ("play music" on iOS, via the music media type)
 * - `music-video` / `movie` / `tv-show` / `tv-show-episode`: video kinds
 *   (an audio app cannot play these; surfaced so consumers may special-case —
 *   ignoring them degrades to an unstructured search)
 *
 * NOTE: there is intentionally no `genre`/`artist`/`album` member — those are
 * filters, not result shapes. Read them from `SearchParams.genre`/`.artist`/
 * `.album` directly.
 *
 * @see BrowserConfiguration.search
 * @see SearchParams
 */
export type SearchMode =
  | 'any'
  | 'song'
  | 'playlist'
  | 'station'
  | 'podcast'
  | 'audiobook'
  | 'news'
  | 'music'
  | 'music-video'
  | 'movie'
  | 'tv-show'
  | 'tv-show-episode'

/**
 * The media-reference axis from a voice intent.
 *
 * - `my`: the user's own collection ("play my favorites") — routed to the
 *   `search` source so the consumer resolves it against their library.
 * - `unknown`: no reference (the default; Android always emits this).
 *
 * NOTE: "currently playing" ("play this") is resolved natively (resume) and
 * never reaches the consumer, so it is not a value here.
 */
export type MediaReference = 'my' | 'unknown'

/**
 * Structured search parameters normalized from a voice/search intent — one
 * cross-platform shape (iOS SiriKit + Android MediaSession). `mode` is the
 * container vertical; the remaining fields are filters. Example mappings:
 * - "play something"              → mode='any', query="" (smart shuffle)
 * - "play music"                  → mode='music' (iOS) / 'any' (Android), query=""
 * - "play jazz"                   → genre="jazz", query="jazz" (mode undefined)
 * - "play the radishes"           → artist="the radishes", query="the radishes"
 * - "play greens by the radishes" → album="greens", artist="the radishes"
 * - "play sweet pea"              → mode='song', title="sweet pea", query="sweet pea"
 * - "play my favorites"           → reference='my', query=""
 * - "play a jazz podcast"         → mode='podcast', genre="jazz"
 */
export interface SearchParams {
  /** Container vertical, or undefined for an unstructured / unclassified search. */
  mode?: SearchMode
  /**
   * The original search query string (always present, but may be empty string "").
   * With mode='any' and empty query, return any content the user would like
   * (e.g., recently played, favorites, or smart shuffle).
   */
  query: string
  /** Genre filter, when the intent named one. */
  genre?: string
  /** Artist filter (artist / album / song intents). */
  artist?: string
  /** Album filter. */
  album?: string
  /** Track title, for a song intent. */
  title?: string
  /** Playlist name, for a playlist intent. */
  playlist?: string
  /**
   * Media-reference axis. `'my'` = resolve against the user's own collection
   * ("play my favorites"); `'unknown'` = no reference (the default). Android
   * always emits `'unknown'`.
   *
   * Resolve it however your collection lives: a `SearchSourceCallback` can read
   * `params.reference` and return the matching tracks directly, or — when using
   * an HTTP `TransformableRequestConfig` — branch in `transform` on
   * `request.query.reference === 'my'` to rewrite the request toward a
   * favorites endpoint (e.g. injecting locally-stored identifiers into the body).
   */
  reference: MediaReference
}

/** Search callback: returns the result tracks for a search. */
export type SearchSourceCallback = (params: SearchParams) => Promise<Track[]>

// Sync and async transforms are SEPARATE fields (`transform` / `transformSync`),
// never a `T | Promise<T>` union. A union lowers to a Nitro `variant<Struct,
// Promise<Struct>>`, and an all-optional struct's `canConvert` also accepts a
// Promise — so the async case is silently misread as an empty config. Two
// single-typed fields keep both paths unambiguous, and the sync field allocates
// no Promise. When both are set they run as a pipeline: async first, then sync.
/**
 * Async `transform`: receives the merged request and the route's params, and
 * returns the request to send.
 */
export type RequestConfigTransformer = (
  request: RequestConfig,
  routeParams?: Record<string, string>
) => Promise<RequestConfig>
/** Sync `transformSync`: the {@link RequestConfigTransformer} without a Promise. */
export type RequestConfigTransformerSync = (
  request: RequestConfig,
  routeParams?: Record<string, string>
) => RequestConfig

/** HTTP method of a request. */
export type HttpMethod =
  | 'GET'
  | 'POST'
  | 'PUT'
  | 'DELETE'
  | 'PATCH'
  | 'HEAD'
  | 'OPTIONS'

/**
 * One HTTP request's fields. When configs layer, `headers` and `query` merge
 * by key, and every other set field overrides the one below it, unless the
 * layer has a transform, which replaces the config outright.
 */
export interface RequestConfig {
  /** HTTP method. Defaults to `'GET'`. */
  method?: HttpMethod
  /**
   * The request path.
   * - For browser requests, this is the track's `path`
   * - For media requests, this is the track's `src` value
   * - For artwork requests, this is the track's `artwork` URL
   *
   * A static value is ignored on `request`, `browse`, `media` and route
   * layers; change it in a `transform`.
   */
  path?: string
  /** URL that a relative `path` is appended to. */
  baseUrl?: string
  /** Request headers, merged by key with the layers below. */
  headers?: Record<string, string>
  /** Query parameters, merged by key with the layers below. */
  query?: Record<string, string>
  /**
   * Request body, sent for POST, PUT and PATCH (and DELETE when set) on iOS
   * and Android; not sent on web.
   */
  body?: string
  /**
   * Content type of the body on iOS and Android. Defaults to
   * `'application/json'`; not sent on web.
   */
  contentType?: string
  /**
   * Sent as `User-Agent` on iOS and Android (a `User-Agent` in `headers` wins
   * on iOS); ignored on web.
   */
  userAgent?: string
}

/**
 * Context for image loading requests.
 * Provides pixel dimensions from Android Auto/CarPlay.
 *
 * @example
 * ```typescript
 * // Use transform for custom URL manipulation
 * transform: async ({ request, context }) => ({
 *   ...request,
 *   query: {
 *     ...request.query,
 *     variant: context?.width && context.width < 200 ? 'thumb' : 'full'
 *   }
 * })
 *
 * // Or use imageQueryParams for simple declarative mapping
 * artwork: {
 *   imageQueryParams: { width: 'w', height: 'h' }
 * }
 * ```
 */
export interface ImageContext {
  /**
   * Requested image width in pixels.
   * Only provided when the display size is known (e.g., CarPlay, Android Auto, Now Playing).
   * Undefined at browse-time when display size is unknown.
   */
  width?: number
  /**
   * Requested image height in pixels.
   * Only provided when the display size is known (e.g., CarPlay, Android Auto, Now Playing).
   * Undefined at browse-time when display size is unknown.
   */
  height?: number
}

/**
 * Parameters for the media request transform callback.
 */
export interface MediaTransformParams {
  /** The merged request configuration to transform */
  request: RequestConfig
  /** Optional image context with size hints from Android Auto/CarPlay */
  context?: ImageContext
}

/**
 * Transform callback for media/artwork requests.
 * Unlike the route-based RequestConfigTransformer, this receives ImageContext
 * for size-aware transformations instead of route parameters.
 *
 * Use this when your CDN uses named variants or size presets. For simple
 * pixel-based query params, use `imageQueryParams` instead.
 *
 * @param params - The transform parameters containing request and optional context
 * @returns Modified request configuration
 *
 * @example
 * ```typescript
 * artwork: {
 *   transform: async ({ request, context }) => ({
 *     ...request,
 *     query: {
 *       ...request.query,
 *       // Use semantic size for CDN variant selection
 *       variant: context?.width && context.width < 200 ? 'thumb' : 'full',
 *       sig: await signUrl(request.path)
 *     }
 *   })
 * }
 * ```
 */
/** Async artwork `transform`: receives `{ request, context }`. */
export type MediaRequestConfigTransformer = (
  params: MediaTransformParams
) => Promise<RequestConfig>
/** Sync artwork `transformSync`: the {@link MediaRequestConfigTransformer} without a Promise. */
export type MediaRequestConfigTransformerSync = (
  params: MediaTransformParams
) => RequestConfig

/**
 * Request configuration that supports async transformation.
 * Extends RequestConfig with a transform callback for dynamic request modification.
 *
 * The transform callback receives the merged request config and can modify it
 * before the request is made. This is useful for adding dynamic headers,
 * signing URLs, or other request-time modifications.
 *
 * Note: when a layer provides a transform, the layer's other static fields
 * are NOT merged — the transform receives the merged config from the layers
 * below it, and its return value replaces that config entirely. Spread the
 * incoming request (`{ ...request, ... }`) to keep its fields.
 *
 * An async `transform` that has not settled within 10 seconds fails as a
 * throw would.
 *
 * @example
 * ```typescript
 * const config: TransformableRequestConfig = {
 *   baseUrl: 'https://api.example.com',
 *   transform: async (request) => ({
 *     ...request,
 *     headers: {
 *       ...request.headers,
 *       'Authorization': `Bearer ${await getAccessToken()}`
 *     }
 *   })
 * }
 * ```
 */
export interface TransformableRequestConfig extends RequestConfig {
  /** Async per-request transform. When both are set, runs BEFORE `transformSync`. */
  transform?: RequestConfigTransformer
  /** Sync per-request transform (no Promise allocation). When both are set, runs AFTER `transform`. */
  transformSync?: RequestConfigTransformerSync
}

/**
 * Lazily builds the config for a `request` or `browse` layer. Reach for it when
 * the config depends on a value that changes now and then — a base URL, a
 * locale — but not on every request.
 *
 * How it differs from a `transform`: **a resolver runs once and its result is
 * cached**, then reused for every browse/search/media/artwork request — whereas a
 * `transform` runs on *every* request. The resolver re-runs only when you call
 * `invalidateAllContent()`, so call that after (say) an environment or locale
 * switch to pick up the new value.
 *
 * Return the config directly — no `async`/Promise needed in the common case — or
 * a `Promise` when you must await (e.g. fetching a token). The cached config
 * flows through the normal layering, so its `query` merges additively and its
 * `baseUrl` overrides, exactly like a static config; it may also include a
 * `transform` if you additionally need genuine per-request logic.
 *
 * @example
 * ```typescript
 * configureBrowser({
 *   // Read once and cached; re-read after the next invalidateAllContent().
 *   request: () => ({ baseUrl: currentBaseUrl() }),
 *   // Browse-only locale param, merged into every browse request's query.
 *   browse: () => ({ query: { hl: currentLocale() } }),
 * })
 *
 * // Async resolver (e.g. awaiting a token) — still runs once, then cached:
 * request: async () => ({ headers: { authorization: await freshToken() } })
 * ```
 */
export type RequestConfigResolver = () =>
  | TransformableRequestConfig
  | Promise<TransformableRequestConfig>

/**
 * Query parameter names for automatic context injection from CarPlay/Android Auto.
 * Maps ImageContext fields to query parameter names for your CDN.
 */
export interface ImageQueryParams {
  /** Query parameter name for width (e.g., 'w', 'width', 'size') */
  width?: string
  /** Query parameter name for height (e.g., 'h', 'height'). If omitted, only width is added. */
  height?: string
}

/**
 * Configuration for audio stream requests: `media` in BrowserConfiguration.
 * Extends TransformableRequestConfig with per-track resolution capabilities.
 * For `artwork`, see {@link ArtworkRequestConfig}.
 *
 * ### Configuration Hierarchy
 *
 * When a request is made, configs are merged in this order (later overrides earlier):
 * 1. `request` (base config) - shared settings like user agent, common headers
 * 2. `media`/`artwork` config - resource-specific settings
 * 3. the per-track callbacks, in an order that differs by kind:
 *    - `artwork`: `resolve(track)`, then `transform(request)` last
 *    - `media`: `transform(request)`, then **`resolve(track)` last** — the
 *      per-track resolver is the most specific layer and wins over the
 *      transform, on every platform
 *
 * So a `media.transform` cannot sign what `resolve` produced: sign inside
 * `resolve`, or sign in `transform` and drop `resolve`.
 *
 * ### Usage Patterns
 *
 * **Simple CDN configuration:**
 * ```typescript
 * media: {
 *   baseUrl: 'https://audio.cdn.example.com',
 *   headers: { 'X-API-Key': 'your-api-key' }
 * }
 * ```
 *
 * **Per-track URL resolution:**
 * ```typescript
 * media: {
 *   resolve: async (track) => ({
 *     baseUrl: 'https://audio.cdn.example.com',
 *     path: `/streams/${track.src}`,
 *     query: { token: await getSignedToken(track.src) }
 *   })
 * }
 * ```
 *
 * **Dynamic request signing:**
 * ```typescript
 * media: {
 *   transform: async (request) => ({
 *     ...request,
 *     baseUrl: 'https://audio.cdn.example.com',
 *     query: { ...request.query, sig: await signUrl(request.path) }
 *   })
 * }
 * ```
 *
 * @see BrowserConfiguration.media - Audio stream configuration
 * @see BrowserConfiguration.artwork - Image/artwork configuration
 */
export interface MediaRequestConfig extends TransformableRequestConfig {
  /**
   * Async per-track request resolution.
   *
   * Called for each track to generate the final request configuration.
   * Receives the full Track object, allowing URL generation based on
   * track metadata (id, artist, album, src, etc.).
   *
   * Runs **last** for media — after `transform`, and winning over it on every
   * field including `path`; artwork runs them the other way round (see
   * {@link MediaRequestConfig}). When `resolveSync` is also set, both run and
   * the `resolveSync` result merges over this one.
   *
   * One that has not settled within 10 seconds fails as a throw would.
   *
   * @param track - The track being requested
   *
   * @example
   * ```typescript
   * resolve: async (track) => ({
   *   path: `/audio/${track.artist}/${track.album}/${track.src}`,
   *   query: { quality: 'high' }
   * })
   * ```
   */
  resolve?: (track: Track) => Promise<RequestConfig>
  /** Sync per-track resolution (no Promise allocation). When both are set, runs (merged) AFTER `resolve`. */
  resolveSync?: (track: Track) => RequestConfig
}

/**
 * Configuration for artwork image requests: `artwork` and `nowPlayingArtwork`
 * in BrowserConfiguration.
 *
 * ### Configuration Hierarchy
 *
 * Configs merge in this order (later overrides earlier):
 * 1. `request` (base config) - shared settings like user agent, common headers
 * 2. `artwork` (or `nowPlayingArtwork`) config - resource-specific settings
 * 3. `resolve(track)` result - per-track overrides (if provided)
 * 4. `imageQueryParams` - automatic size query params (if configured)
 * 5. `transform({ request, context })` result - final changes (if provided)
 *
 * ### Usage Patterns
 *
 * **Size-aware transformation:**
 * ```typescript
 * artwork: {
 *   baseUrl: 'https://images.cdn.example.com',
 *   transform: async ({ request, context }) => ({
 *     ...request,
 *     query: {
 *       ...request.query,
 *       w: context?.width ? String(context.width) : '600',
 *       sig: await signUrl(request.path)
 *     }
 *   })
 * }
 * ```
 *
 * **Simple size params (declarative alternative):**
 * ```typescript
 * artwork: {
 *   baseUrl: 'https://images.cdn.example.com',
 *   imageQueryParams: { width: 'w', height: 'h' }
 * }
 * ```
 *
 * @see BrowserConfiguration.artwork - Image/artwork configuration
 * @see BrowserConfiguration.nowPlayingArtwork - Now-playing artwork
 */
export interface ArtworkRequestConfig extends RequestConfig {
  /**
   * Async per-track request resolution.
   *
   * Called for each track to generate the request configuration based on
   * track metadata (id, artist, album, src, etc.).
   *
   * The returned config is merged with base configs, then passed to
   * `transform` if provided. When `resolveSync` is also set, both run and the
   * `resolveSync` result merges over this one. One that has not settled within
   * 10 seconds fails as a throw would.
   *
   * @param track - The track being requested
   * @returns Request configuration for this specific track
   *
   * @example
   * ```typescript
   * artwork: {
   *   resolve: async (track) => ({
   *     path: `/covers/${track.artist}/${track.album}.jpg`,
   *     query: { quality: 'high' }
   *   })
   * }
   * ```
   */
  resolve?: (track: Track) => Promise<RequestConfig>
  /** Sync per-track resolution (no Promise allocation). When both are set, runs (merged) AFTER `resolve`. */
  resolveSync?: (track: Track) => RequestConfig

  /**
   * Async final transform for artwork requests.
   *
   * Called after `resolve` (if provided) with the merged request config.
   * Receives optional ImageContext with size hints from Android Auto/CarPlay.
   * When `transformSync` is also set, it runs after this one on its result.
   * One that has not settled within 10 seconds fails as a throw would.
   *
   * Use this for:
   * - Adding size query params dynamically
   * - URL signing
   * - Adding authentication tokens
   *
   * @param params - `{ request, context }`: the merged request configuration
   *   and the optional image context with size hints
   * @returns Modified request configuration
   *
   * @example
   * ```typescript
   * artwork: {
   *   transform: async ({ request, context }) => ({
   *     ...request,
   *     query: {
   *       ...request.query,
   *       w: context?.width ? String(context.width) : '600',
   *       sig: await signUrl(request.path)
   *     }
   *   })
   * }
   * ```
   */
  transform?: MediaRequestConfigTransformer
  /** Sync final transform (no Promise allocation). When both are set, runs AFTER `transform`. */
  transformSync?: MediaRequestConfigTransformerSync

  /**
   * Query parameter names for automatic context injection from CarPlay/Android Auto.
   *
   * When configured, the image width and height from CarPlay/Android Auto are
   * added as query parameters to artwork URLs, in whole pixels, when the
   * display size is known.
   *
   * This is a simpler alternative to using `transform` for context-aware URLs.
   *
   * @example
   * ```typescript
   * // CDN expects ?w=400&h=400
   * artwork: {
   *   baseUrl: 'https://images.cdn.com',
   *   imageQueryParams: { width: 'w', height: 'h' }
   * }
   *
   * // CDN expects single size param ?size=400
   * artwork: {
   *   baseUrl: 'https://images.cdn.com',
   *   imageQueryParams: { width: 'size' }
   * }
   * ```
   */
  imageQueryParams?: ImageQueryParams
}

/**
 * Source for a browse container's contents.
 *
 * **Response shape (HTTP / `TransformableRequestConfig`):** the endpoint must
 * return a single **page object** — a {@link ResolvedTrack}
 * (`{ title, path?, children: Track[] }`). The `children` array holds the rows
 * shown for the container; each child is a playable leaf (`src`) or a navigable
 * sub-container (`path`). A callback / static `ResolvedTrack` returns the same
 * page object directly.
 *
 * A {@link TabsSource} HTTP endpoint returns this same page shape, with the
 * tabs as its `children`. A {@link SearchSource} HTTP endpoint differs: it
 * returns a bare `Track[]`.
 */
export type BrowserSource =
  | ResolvedTrack
  | BrowserSourceCallback
  | TransformableRequestConfig

/**
 * A callback or an HTTP request config. A route's `browse` takes the wider
 * {@link BrowserSource}, which also accepts a static {@link ResolvedTrack}.
 */
export type RouteSource = BrowserSourceCallback | TransformableRequestConfig

/**
 * Route configuration with per-route browse and artwork overrides.
 *
 * @example
 * ```typescript
 * routes: {
 *   '/premium': {
 *     browse: async () => fetchPremiumContent(),
 *     artwork: { baseUrl: 'https://premium-images.cdn.com' }
 *   }
 * }
 * ```
 */
export type RouteConfig = {
  /** Override browse config for this route. */
  browse?: BrowserSource
  /**
   * Not applied on any platform: media always resolves from the top-level
   * `media` config.
   */
  media?: MediaRequestConfig
  /** Override artwork config for this route. */
  artwork?: ArtworkRequestConfig
}

/** Tabs callback: returns the tab tracks. */
export type TabsSourceCallback = () => Track[] | Promise<Track[]>

/**
 * Tab source configuration for navigation tabs.
 *
 * When using API configuration (TransformableRequestConfig), the web requests
 * path '/', but iOS and Android request an internal placeholder path instead.
 * A static `path` is ignored, so set the path in a `transform` for the same
 * request on every platform. The endpoint must return a page object
 * `{ title?, children: Track[] }` whose `children` are the tabs — the same
 * shape a browse endpoint returns. Callback/static sources provide `Track[]`
 * directly.
 */
export type TabsSource =
  | Track[]
  | TabsSourceCallback
  | TransformableRequestConfig

/**
 * Search source configuration for handling search requests.
 *
 * **Response shape (HTTP / `TransformableRequestConfig`):** the endpoint must
 * return a bare `Track[]` of result rows, not the page object a browse
 * endpoint returns. (The web implementation also accepts a page object
 * `{ children: Track[] }`; iOS and Android do not.) Callback sources return
 * `Track[]` directly.
 *
 * @see BrowserConfiguration.search
 */
export type SearchSource = SearchSourceCallback | TransformableRequestConfig

/**
 * The browser's configuration: requests, routes, tabs, search and the car
 * surfaces. Pass it to `configureBrowser`.
 */
export type BrowserConfiguration = {
  /**
   * Initial navigation path. Setting this triggers initial navigation to the
   * specified path. When unset, the first tab's path is used; when there are
   * no tabs either, `/`.
   */
  path?: string | undefined

  // ─── Request Defaults (applied to all requests) ────────────────────────────

  /**
   * Shared request settings applied to every HTTP request (browse, search,
   * media, artwork). Layered before the per-kind config and (for browse) the
   * route — so request → `<kind>` → route. Specific configs override these
   * defaults.
   *
   * Either a static {@link TransformableRequestConfig} (its optional `transform`
   * runs per request), or a {@link RequestConfigResolver} thunk whose answer is
   * kept per content generation and re-resolved on `invalidateAllContent()`.
   * Reach for the resolver when a value changes rarely (a base URL, an auth
   * host) so its answer is kept for the generation and merged natively —
   * rather than recomputed on every browse/search/media/artwork request via a
   * `transform`.
   *
   * The resolver can be called more than once at a time. On Android each
   * request that finds no kept answer calls it; on iOS and web concurrent
   * requests share the call already running. A call that has not settled
   * within 10 seconds fails as a throw would, nothing is kept, and the next
   * request calls it again.
   */
  request?: TransformableRequestConfig | RequestConfigResolver

  // ─── Per-kind request configuration ─────────────────────────────────────────

  /**
   * Request shaping applied to every browse request (all routes, including the
   * implicit default), layered between `request` and the matched route:
   * `request` → `browse` → route. This is the browse-kind analogue of `media`
   * and `artwork` — the place for browse-only concerns (e.g. a content-type
   * marker query, or a locale param) that should not leak onto media/artwork.
   *
   * A browse path with no matching `routes` entry is fetched using
   * `request` + `browse` applied to the path, so this also defines the default
   * browse behaviour. Register a `routes['*']` entry only to override that
   * default with a callback / static / bespoke config.
   *
   * Like `request`, this may be a static {@link TransformableRequestConfig} or a
   * {@link RequestConfigResolver} thunk (kept per content generation, and
   * called as `request`'s is) —
   * e.g. a locale query param that only changes when `invalidateAllContent()` is
   * called. A resolver's `query` is merged additively into each browse request's
   * query, exactly as a static `query` would be.
   */
  browse?: TransformableRequestConfig | RequestConfigResolver

  /**
   * Media/audio stream request configuration.
   *
   * Unlike `request`/`browse`, this does not accept a resolver thunk. For
   * values that change at runtime, use the shared `request` resolver (it
   * applies to media requests too), a per-track `resolve`, or a `transform`.
   */
  media?: MediaRequestConfig

  /**
   * Configuration for artwork/image requests.
   * Used to transform artwork URLs for CDNs that require different authentication tokens,
   * base URLs, or query parameters than audio requests.
   *
   * Artwork URLs are transformed when tracks are processed (before being passed to media controllers
   * like Android Auto). This is different from media requests which are transformed at playback time.
   *
   * Headers ARE applied to artwork requests: the library fetches CarPlay and
   * Android Auto images in-process, and in-app consumers receive them via
   * `artworkSource` (which carries the headers for React Native's `<Image>`).
   *
   * @example
   * ```typescript
   * // Different CDN for images with signed URL parameters
   * artwork: {
   *   baseUrl: 'https://images.cdn.example.com',
   *   query: { token: 'image-auth-token' }
   * }
   *
   * // Per-track artwork URL resolution using track metadata
   * artwork: {
   *   resolve: async (track) => ({
   *     baseUrl: 'https://images.cdn.example.com',
   *     path: `/covers/${track.artist}/${track.album}.jpg`,
   *     query: { token: await getSignedToken(track) }
   *   })
   * }
   * ```
   */
  artwork?: ArtworkRequestConfig

  /**
   * Artwork configuration for the NOW-PLAYING surface only (lock screen / CarPlay /
   * Android Auto now-playing) — distinct from `artwork`, which configures browse-list
   * thumbnails. When set, the now-playing artwork is resolved from THIS config instead of
   * `artwork`; browse lists never read it, so they're unaffected. When unset, now-playing
   * falls back to `artwork` / the track's own `artwork`.
   *
   * Being a full `RequestConfig`, it supports `path`, `query`, and `headers`. The token
   * `{id}` in any of those values is replaced with the track's `id` during resolution, and
   * the result flows through the shared `request` layer (so a relative path gets `baseUrl`
   * prepended). For logic that can't be expressed as a template, use `resolve(track)`.
   *
   * The same `{id}` templating applies to every artwork config (`artwork`,
   * a route's `artwork`, `nowPlayingArtwork`).
   *
   * @example
   * // 302-redirect endpoint keyed by the track id:
   * nowPlayingArtwork: { path: '/artwork/{id}' }
   */
  nowPlayingArtwork?: ArtworkRequestConfig

  // ─── Navigation ────────────────────────────────────────────────────────────

  /**
   * Configuration for search functionality.
   * Enables search capabilities in the media browser, typically accessed through voice commands or search UI.
   *
   * See the [Search guide](https://audiobrowser.dev/guide/search) for a walkthrough of
   * modes, filters, the `reference` axis, and mixed audio/video.
   *
   * Optional - if not provided, search functionality will be disabled.
   * Required for Android Auto/CarPlay voice search integration with support for structured voice commands.
   *
   * Search receives structured parameters from voice commands like:
   * - "play something"          → mode='any', query="" (smart shuffle)
   * - "play music"              → mode='music' (iOS) / 'any' (Android), query=""
   * - "play jazz"               → genre="jazz", query="jazz" (genre is a filter, no mode)
   * - "play the radishes"       → artist="the radishes", query="the radishes"
   * - "play sweet pea"          → mode='song', title="sweet pea", query="sweet pea"
   * - "play my favorites"       → reference='my', query=""
   *
   * Can be either:
   * - SearchSourceCallback: Receives SearchParams with query + reference, plus the
   *   optional container-vertical `mode` and the genre/artist/album/title/playlist filters
   * - TransformableRequestConfig: API endpoint where search parameters are automatically added to request.query:
   *   - q: search query string (always present)
   *   - mode: container vertical (any/song/playlist/station/podcast/audiobook/news/music/
   *     music-video/movie/tv-show/tv-show-episode) - omitted for unstructured search
   *   - reference: 'my' when the user asked for their own collection ("play my
   *     favorites"); omitted otherwise
   *   - artist, album, genre, title, playlist: filters, included when present
   *
   * These query-param keys are fixed (not configurable). If your endpoint
   * expects different names, rename them in `transform` — it receives the params
   * already on `request.query`, e.g. `query: { search: request.query?.q }`.
   *
   * Response shape: the endpoint must return a bare `Track[]` — see
   * {@link SearchSource}.
   *
   * @example
   * ```typescript
   * // Callback approach - direct access to structured parameters
   * search: async (params) => {
   *   // "play my favorites" → resolve against the user's own collection
   *   if (params.reference === 'my') return await getFavorites();
   *   // Filters are read directly from their props (not derived from `mode`)
   *   if (params.album && params.artist) {
   *     return await db.query(
   *       'SELECT * FROM tracks WHERE album = ? AND artist = ?',
   *       [params.album, params.artist]
   *     );
   *   }
   *   if (params.artist) {
   *     return await db.query('SELECT * FROM tracks WHERE artist = ?', [
   *       params.artist,
   *     ]);
   *   }
   *   // `mode` is the container vertical — narrow by it when present
   *   if (params.mode === 'podcast') return await searchPodcasts(params.query);
   *   // Fall back to full-text search
   *   return await searchByQuery(params.query);
   * }
   *
   * // API configuration - parameters automatically added to query string
   * search: {
   *   baseUrl: 'https://api.example.com/search',
   *   // GET /search?q=greens&album=greens&artist=the+radishes&limit=20
   *   transformSync(request) {
   *     return {
   *       ...request,
   *       query: { ...request.query, limit: '20' }
   *     };
   *   }
   * }
   * ```
   */
  search?: SearchSource

  /**
   * Configuration for navigation tabs in the media browser.
   * The first tab's path is automatically loaded when the browser starts.
   *
   * Optional - if not provided, no tab navigation will be available.
   * Car surfaces show only the first tabs: Android Auto shows 4, CarPlay
   * shows up to `CPTabBarTemplate.maximumTabCount`. `getTabs` and `useTabs`
   * still return every tab, and `configureBrowser` warns in development when
   * a static array has more than Android Auto shows. See
   * [Tabs and the initial path](/guide/browser#tabs-and-the-initial-path).
   *
   * Can provide static array of Track objects with paths as tabs, API configuration, or custom callback.
   */
  tabs?: TabsSource

  /**
   * Route-specific configurations. Maps path patterns to browse sources.
   *
   * ### Matching
   *
   * Patterns match on **exact segment count** — `/artists` does NOT match
   * `/artists/123`. Segments may be:
   * - a constant: `/favorites`
   * - a parameter: `/albums/{id}` — captured into `routeParams.id` and passed
   *   to callbacks and transforms
   * - a single-segment wildcard: `*`
   * - a tail wildcard: `/files/**` — matches any depth; the remainder is
   *   captured into `routeParams.tail`
   *
   * When several patterns match, the most specific wins
   * (constants > parameters > wildcards > tail wildcard).
   *
   * ### Defaults and reserved keys
   *
   * A path matching no route is fetched over HTTP via the `request` →
   * `browse` layers with the path applied — most APIs only need explicit
   * routes for exceptions. The special key `'*'` overrides that default with
   * its own source. Keys starting with `__` are reserved for internal use.
   *
   * Note: a static `path` on a route's request config does not rewrite the
   * request path (the navigated path is used); remap paths in a `transform`,
   * which receives `routeParams` as its second argument.
   *
   * Values can be a `BrowserSource` (callback, request config, or static page
   * object) or a `RouteConfig` with per-route `browse`/`artwork` overrides.
   *
   * @example
   * ```typescript
   * routes: {
   *   '/favorites': async () => getFavoritesPage(),
   *   '/albums/{id}': async ({ routeParams }) =>
   *     fetchAlbumPage(routeParams?.id),
   *   '/premium': {
   *     browse: { baseUrl: 'https://premium-api.example.com' },
   *     artwork: { baseUrl: 'https://premium-images.example.com' }
   *   },
   *   // Custom default for anything no other route matches:
   *   '*': { baseUrl: 'https://api.example.com' }
   * }
   * ```
   */
  routes?: Record<string, BrowserSource | RouteConfig>

  // ─── Behavior ──────────────────────────────────────────────────────────────

  /**
   * When true, only play the selected track without queuing siblings.
   * When false (default), replace queue with all tracks from parent context and start at selected track.
   *
   * @default false
   */
  singleTrack?: boolean

  /**
   * Custom handler for track load events.
   * When set, loading a playable track (a browse-row tap or a
   * `navigate(track)` call) invokes this handler instead of auto-loading and
   * playing the track.
   * Pass undefined to restore default behavior.
   *
   * @param event - The track load event containing the track, queue, and startIndex
   */
  handleTrackLoad?: HandleTrackLoadCallback

  /**
   * Show an offline error message in external controllers (Android Auto, Wear OS, Automotive)
   * when network connectivity is lost.
   *
   * When enabled, displays a standard offline error item in the media browser
   * instead of the normal content when the network is offline.
   *
   * Only applies to external Media3 controllers, not in-app browsing.
   *
   * @default true
   * @platform android
   */
  androidControllerOfflineError?: boolean

  /**
   * Subtitles the "view more" row Android Auto appends to a `Section` that
   * carries a `Section.path`, one string for every section. The row is titled
   * by the section, since the car heads the page it opens with the row's
   * title; an untitled section's row takes this as its title.
   *
   * It is re-resolved once per content generation, so
   * `invalidateAllContent()` after an in-app language switch picks up the new
   * copy without reconfiguring the browser.
   *
   * For wording that varies by section, leave `Section.path` unset and append
   * your own browsable {@link Track} to `children`; that Track shows on every
   * surface. See [Android Auto](https://audiobrowser.dev/guide/android-auto).
   *
   * @default 'View more'
   *
   * @example
   * ```typescript
   * viewMoreTitle: () => t('View more')
   * ```
   *
   * @platform android
   */
  viewMoreTitle?: ViewMoreTitleCallback

  /**
   * Artwork for the "view more" tile of a `grid` section: an `http(s)` URL or a
   * base64 `data:` URL, SVG included. The library's artwork provider serves it
   * to the car, fetched as given (the `artwork` request config does not apply).
   *
   * Unset, or any other URL, and the tile draws the library's white arrow icon
   * (`audio_browser_view_more`). The car tints neither. See
   * [Android Auto](https://audiobrowser.dev/guide/android-auto).
   *
   * @platform android
   */
  viewMoreArtwork?: string

  /**
   * Title shown (as the list's centered empty state) on CarPlay screens whose
   * content is still loading — browse destinations while they resolve, and the
   * startup screen while tabs load. Supply your app's localized "Loading…"
   * string. On iOS 18.4+ the system loading spinner is shown instead.
   *
   * When unset, loading screens are left blank (apart from the spinner on
   * iOS 18.4+) rather than showing un-localized copy.
   *
   * @example
   * ```typescript
   * carPlayLoadingTitle: t('loading')
   * ```
   *
   * @platform ios
   */
  carPlayLoadingTitle?: string

  /**
   * Called when the active track changes and it has no {@link Track.albumPath}.
   * Return a browse path to make the album line on the CarPlay Now Playing
   * screen tappable: a tap navigates the CarPlay browse stack there. Return
   * `undefined` to leave the album line untappable for this track.
   *
   * The library calls it ahead of any tap, so the album line is tappable only
   * when there is somewhere to go.
   *
   * @example
   * ```typescript
   * resolveAlbumPath: (track) =>
   *   track.album ? `/album/${slugify(track.album)}` : undefined
   * ```
   *
   * @platform ios
   */
  resolveAlbumPath?: ResolveAlbumPathCallback

  /**
   * Callback to customize error messages for navigation errors.
   * Used by CarPlay and Android Auto, and available via
   * `useFormattedNavigationError()` for app UI.
   *
   * If not provided or returns undefined, default English messages are used.
   *
   * @example
   * ```typescript
   * formatNavigationError: ({ error, defaultFormatted }) => {
   *   if (error.code === 'http-error') {
   *     return {
   *       title: t('error.serverError'),
   *       message: t('error.httpMessage', { status: error.statusCode })
   *     }
   *   }
   *   return defaultFormatted
   * }
   * ```
   */
  formatNavigationError?: FormatNavigationErrorCallback

  /**
   * Finds the playable track for an `id` the library has not browsed in this
   * process. A car plays a row's `id` after the app's process died, as when it
   * resumes the last track or acts on a voice pick; only browsing remembers
   * which track an `id` names, so without this such a play fails.
   *
   * Called for an `id` that is neither browsed, a path, nor an http(s) URL,
   * for a play and for an item lookup. Return a {@link Track} with a `src`, or
   * `undefined` when the `id` names nothing playable. The answer plays under
   * the `id` asked about, whatever `id` it carries, and is remembered for the
   * process. A track without `src`, a throw, or no answer within 10 seconds
   * fails the play, and the car is told. Once this is set, such an `id` is
   * never browsed as a path. A queue the app sets, loads, skips or clears
   * while this answers wins, and the car's play is dropped, so don't restore
   * a queue at startup while a car may be playing.
   *
   * The Gate doesn't apply: a play by `id` is hearing, not finding, so the
   * resolver isn't asked and `onGate` doesn't fire. To refuse one, return
   * `undefined`; the play fails as for an unknown `id`.
   *
   * @example
   * ```typescript
   * findTrack: async ({ id }) => {
   *   const item = await api.item(id)
   *   return item && { id, title: item.name, src: item.audioUrl }
   * }
   * ```
   *
   * @platform android
   */
  findTrack?: FindTrackCallback
}

/**
 * Custom button types for CarPlay Now Playing screen.
 *
 * - `'shuffle'`: Shuffle button that toggles shuffle mode on/off
 * - `'repeat'`: Repeat button that cycles through off → track → queue → off
 * - `'favorite'`: Heart button to toggle favorite state of current track
 * - `'playback-rate'`: Playback speed button that cycles through rate options
 *
 * @platform ios
 */
export type CarPlayNowPlayingButton =
  | 'shuffle'
  | 'repeat'
  | 'favorite'
  | 'playback-rate'

/**
 * Where the now-playing indicator draws on a CarPlay list row.
 *
 * - `'leading'`: in the artwork slot, replacing the row's artwork while it
 *   plays (the system default, as Apple Music does)
 * - `'trailing'`: at the end of the row, keeping the artwork visible
 *
 * @platform ios
 */
export type CarPlayPlayingIndicatorLocation = 'leading' | 'trailing'

/**
 * Position of the "Ask Siri to Play Audio" assistant cell on a CarPlay list template.
 *
 * @platform ios
 */
export type CarPlaySiriListButtonPosition = 'top' | 'bottom'

/**
 * Formatted navigation error for display in UI.
 * Used by CarPlay/Android Auto and available via `useFormattedNavigationError()` for app UI.
 */
export type FormattedNavigationError = {
  /**
   * Title of the error.
   *
   * Default values:
   * - `'content-not-found'`: "Content Not Found" (English)
   * - `'network-error'`: "Network Error" (English)
   * - `'http-error'`: the status text, system-localized on iOS (e.g. "Not
   *   Found", "Service Unavailable"); on Android an English name for common
   *   codes. "Server Error" when there is no status code, for a 2xx (a
   *   response that did not parse), for codes Android does not name, and
   *   always on web
   * - `'callback-error'`: "Error" (English)
   * - `'empty-content'`: "Nothing here" (English)
   * - `'timeout'`: "Couldn't load" (English)
   * - `'unknown-error'`: "Error" (English)
   */
  title: string
  /**
   * Optional second line — the subtitle in the browse error/empty view. Omit it
   * to show a title only.
   *
   * Default value: `error.message` (omitted when that is empty).
   */
  message?: string
}

/** What was being requested when a navigation error occurred. */
export type NavigationErrorKind = 'browse' | 'search'

/**
 * Parameters passed to the formatNavigationError callback.
 */
export type FormatNavigationErrorParams = {
  /** The navigation error that occurred */
  error: NavigationError
  /** The default formatted error (useful for selective overrides) */
  defaultFormatted: FormattedNavigationError
  /** The path that was being navigated to when the error occurred */
  path: string
  /** Whether the failed request was a browse or a search */
  kind: NavigationErrorKind
}

/**
 * Callback to customize navigation error display.
 * Return localized title and message for error presentation.
 *
 * @param params - Object containing error details and context
 * @returns Display information for the error, or undefined to use defaults
 *
 * @example
 * ```typescript
 * // Override only specific error types or routes
 * formatNavigationError: ({ error, defaultFormatted, path, kind }) => {
 *   if (error.code === 'empty-content' && kind === 'search') {
 *     return { title: 'No results found' }
 *   }
 *   // Custom message for local server routes
 *   if (error.code === 'network-error' && path.startsWith('/errors')) {
 *     return {
 *       title: 'Server Not Running',
 *       message: 'Start the local server with: yarn server'
 *     }
 *   }
 *   // Use default for other errors
 *   return defaultFormatted
 * }
 * ```
 */
export type FormatNavigationErrorCallback = (
  params: FormatNavigationErrorParams
) => FormattedNavigationError | undefined

/**
 * Maps the active track to a browse path for the CarPlay album line, or
 * `undefined` to leave the line untappable. See {@link BrowserConfiguration.resolveAlbumPath | resolveAlbumPath}.
 */
export type ResolveAlbumPathCallback = (track: Track) => string | undefined

/** The id a {@link FindTrackCallback} is asked about. */
export interface FindTrackParams {
  /** The `id` of the row the car plays. */
  id: string
}

/**
 * Finds the playable track for an id the library has not browsed. See
 * {@link BrowserConfiguration.findTrack | findTrack}.
 */
export type FindTrackCallback = (
  params: FindTrackParams
) => Promise<Track | undefined>

/** Supplies the subtitle of the appended "view more" row. See `viewMoreTitle`. */
export type ViewMoreTitleCallback = () => string
