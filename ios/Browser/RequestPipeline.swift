import Foundation
#if canImport(NitroModules)
  import NitroModules
#endif
import os.log

/// Builds and runs the browser's HTTP requests: the Request-Config Layers for browse, search,
/// media and artwork, and the API fetches.
@MainActor
final class RequestPipeline {
  let logger = Logger(subsystem: "com.audiobrowser", category: "RequestPipeline")
  private let httpClient: HttpClient
  private let callbackTimeout: Duration
  private let requestLayer = GenerationMemo<TransformableRequestConfig?>()
  private let browseLayer = GenerationMemo<TransformableRequestConfig?>()

  var config = BrowserConfig() {
    didSet { invalidateLayers() }
  }

  nonisolated init(httpClient: HttpClient = HttpClient(), callbackTimeout: Duration = callbackFallbackTimeout) {
    self.httpClient = httpClient
    self.callbackTimeout = callbackTimeout
  }

  /// Resolves the request and browse layers again on next use, as after a locale change.
  func invalidateLayers() {
    requestLayer.invalidate()
    browseLayer.invalidate()
  }

  /// The request layer: `requestResolver`'s result, else `request`.
  func resolvedRequestLayer() async throws -> TransformableRequestConfig? {
    try await resolve(requestLayer) { ($0.request, $0.requestResolver) }
  }

  /// The browse layer: `browseResolver`'s result, else `browse`.
  func resolvedBrowseLayer() async throws -> TransformableRequestConfig? {
    try await resolve(browseLayer) { ($0.browse, $0.browseResolver) }
  }

  /// One layer, kept apart from the other until the next invalidation, so a failing browse
  /// resolver leaves the request layer to media, artwork and search. A failed resolve runs
  /// again on next use.
  private func resolve(
    _ memo: GenerationMemo<TransformableRequestConfig?>,
    _ layer: @escaping (BrowserConfig) -> (
      TransformableRequestConfig?, (() -> Promise<Promise<TransformableRequestConfig>>)?,
    ),
  ) async throws -> TransformableRequestConfig? {
    try await memo.value { [weak self] in
      guard let self else { throw CancellationError() }
      // Read on every run: a retry after a config change must resolve the new config.
      let (value, resolver) = layer(config)
      guard let resolver else { return value }
      return try await JSSources.nested(timeout: callbackTimeout, resolver)
    }
  }

  /// `layer` onto `base`: its transforms (async, then sync) when it has any, else its static
  /// fields (`RequestLayer.apply`).
  func applyLayer(
    _ layer: (some TransformableLayer)?,
    to base: RequestConfig,
    params: [String: String]?,
  ) async throws -> RequestConfig {
    guard let layer else { return base }
    var transforms: [nonisolated(nonsending)(RequestConfig) async throws -> RequestConfig] = []
    if let transform = layer.transform {
      transforms.append { try await self.awaitAsyncConfig(transform($0, params)) }
    }
    if let transformSync = layer.transformSync {
      transforms.append { try await self.awaitSyncConfig(transformSync($0, params)) }
    }
    return try await RequestLayer.apply(RequestConfig(fieldsOf: layer), transforms: transforms, to: base)
  }

  /// The HTTP request for an API-backed route: the request layer, then the `kind` layer (nil
  /// for kinds with none, such as search), then `routeConfig` (nil for the implicit browse
  /// default).
  /// `initialQuery` goes onto the request after the request layer, so it reaches the URL even
  /// when a later layer's transforms replace that layer's static query. Throws
  /// `BrowserError.missingBaseUrl` when no layer sets a base URL.
  func buildApiRequest(
    kind: TransformableRequestConfig?,
    _ routeConfig: TransformableRequestConfig?,
    path: String,
    params: [String: String],
    initialQuery: [String: String]? = nil,
  ) async throws -> HttpClient.HttpRequest {
    var merged = RequestConfig.base(path: path)
    merged = try await applyLayer(resolvedRequestLayer(), to: merged, params: params)
    if let initialQuery, !initialQuery.isEmpty {
      merged = merged.copying(query: RequestLayer.mergeDicts(merged.query, initialQuery))
    }
    merged = try await applyLayer(kind, to: merged, params: params)
    merged = try await applyLayer(routeConfig, to: merged, params: params)

    guard merged.baseUrl != nil else {
      throw BrowserError.missingBaseUrl(path: path, routed: routeConfig != nil)
    }
    return HttpClient.HttpRequest(
      url: RequestLayer.buildUrl(merged, defaultPath: path),
      method: merged.method ?? .get,
      headers: merged.headers,
      body: merged.body,
      contentType: merged.contentType ?? HttpClient.defaultContentType,
      userAgent: merged.userAgent ?? HttpClient.defaultUserAgent,
    )
  }

  func fetchPage(
    _ routeConfig: TransformableRequestConfig?,
    path: String,
    params: [String: String],
  ) async throws -> Fetched<ResolvedTrack> {
    // The request layer first, as on Android and web: its resolver's error wins when both fail.
    _ = try await resolvedRequestLayer()
    let request = try await buildApiRequest(
      kind: resolvedBrowseLayer(), routeConfig, path: path, params: params,
    )

    logger.debug("Resolving content from API")
    logger.debug("  path: \(path)")
    logger.debug("  url: \(request.url)")

    let fetched = if path == SimpleRouter.tabsRoutePath {
      try await httpClient.requestJsonFetched(request, as: JsonResolvedTrack.self)
    } else {
      try await httpClient.requestJsonFetched(request, as: JsonBrowsePage.self).map(\.page)
    }
    let nitroResult = fetched.value.toNitro(requestedPath: path)

    logger.debug("Resolved: \(nitroResult.title)")
    if let sections = nitroResult.normalizedSections {
      logger.debug("  children: \(sections.reduce(0) { $0 + $1.children.count }) tracks")
    }

    return fetched.map { _ in nitroResult }
  }

  /// A search route's tracks, through the request layer and `searchConfig`. The search params
  /// go in as `initialQuery`; the config's path seeds the base, since a layer's static path
  /// never applies.
  func fetchSearch(_ searchConfig: TransformableRequestConfig, params: SearchParams) async throws -> [Track] {
    let request = try await buildApiRequest(
      kind: nil, searchConfig, path: searchConfig.path ?? "", params: ["q": params.query],
      initialQuery: params.queryParams,
    )
    logger.debug("Searching via API: \(request.url)")
    let jsonTracks: [JsonTrack] = try await httpClient.requestJson(request, as: [JsonTrack].self)
    return jsonTracks.map { $0.toNitro() }
  }

  // MARK: - Media URL Resolution

  /// The media request for `originalUrl`, as `RequestLayer.media` builds it. `track` only feeds
  /// `media.resolve`; its own `request` is not merged here. On cancellation, the URL as it is,
  /// with no headers.
  func resolveMediaUrl(_ originalUrl: String, track: Track? = nil) async -> MediaResolvedUrl {
    do {
      let merged = try await RequestLayer.media(
        over: .base(path: originalUrl),
        requestLayer: { try await self.applyLayer(self.resolvedRequestLayer(), to: $0, params: [:]) },
        resolve: { try await self.resolveMediaTrackConfig(track) },
        mediaLayer: { try await self.applyLayer(self.config.media, to: $0, params: nil) },
        onSkip: { layer, error in
          switch layer {
          case .request: self.logger.error("Media request layer failed: \(error.localizedDescription)")
          case .media: self.logger.error("Media layer failed: \(error.localizedDescription)")
          case .resolve: self.logger.error("Media resolve callback failed: \(error.localizedDescription)")
          }
        },
      )
      let finalUrl = RequestLayer.buildUrl(merged)
      logger.debug("Media URL resolved: \(originalUrl) -> \(finalUrl)")
      return MediaResolvedUrl(url: finalUrl, headers: merged.headers, userAgent: merged.userAgent)
    } catch {
      return MediaResolvedUrl(url: originalUrl, headers: nil, userAgent: nil)
    }
  }

  /// What the `media` config's `resolve` and `resolveSync` produce for `track`; nil without a
  /// track or a media config.
  func resolveMediaTrackConfig(_ track: Track?) async throws -> RequestConfig? {
    guard let track, let media = config.media else { return nil }
    return try await resolved(media.resolve, media.resolveSync, for: track)
  }

  private func resolved(
    _ resolve: ((Track) -> Promise<Promise<RequestConfig>>)?,
    _ resolveSync: ((Track) -> Promise<RequestConfig>)?,
    for track: Track,
  ) async throws -> RequestConfig? {
    var asyncResolved: RequestConfig?
    if let resolve { asyncResolved = try await awaitAsyncConfig(resolve(track)) }
    var syncResolved: RequestConfig?
    if let resolveSync { syncResolved = try await awaitSyncConfig(resolveSync(track)) }
    return RequestLayer.mergeResolved(async: asyncResolved, sync: syncResolved)
  }

  // MARK: - Artwork URL Resolution

  /// The image source for `track`'s artwork: an SF Symbol rendered to a file; none for an
  /// `asset:` image, which only CarPlay tabs draw; the artwork URL
  /// as is when no artwork config applies; else the request layer and the artwork config, in
  /// `RequestLayer.artwork`'s order. `perRouteConfig` replaces the global artwork config;
  /// `imageContext` is the display size, nil at browse time. Nil when there is no artwork or an
  /// artwork callback fails.
  func resolveArtworkUrl(track: Track, perRouteConfig: ArtworkRequestConfig?, imageContext: ImageContext? = nil) async -> ImageSource? {
    let artworkUrl = track.artwork?.url
    if let artworkUrl, let local = LocalArtwork(artworkUrl) {
      guard local == .sfSymbol else { return nil }
      #if canImport(NitroModules)
        let canvasSize: CGSize = if let w = imageContext?.width, let h = imageContext?.height {
          CGSize(width: w, height: h)
        } else {
          SFSymbolRenderer.defaultCanvasSize
        }
        return SFSymbolRenderer.shared.render(artworkUrl, canvasSize: canvasSize)
          .map { ImageSource(uri: $0, method: nil, headers: nil, body: nil) }
      #else
        // SwiftPM tests build without the renderer.
        return nil
      #endif
    }

    guard let artworkConfig = perRouteConfig ?? config.artwork else {
      return artworkUrl.map { ImageSource(uri: $0, method: nil, headers: nil, body: nil) }
    }

    do {
      let resolve: (nonisolated(nonsending)() async throws -> RequestConfig?)? =
        if artworkConfig.resolve != nil || artworkConfig.resolveSync != nil {
          { try await self.resolved(artworkConfig.resolve, artworkConfig.resolveSync, for: track) }
        } else {
          nil
        }
      var transforms: [nonisolated(nonsending)(RequestConfig) async throws -> RequestConfig] = []
      if let transform = artworkConfig.transform {
        transforms.append { try await self.awaitAsyncConfig(transform(MediaTransformParams(request: $0, context: imageContext))) }
      }
      if let transformSync = artworkConfig.transformSync {
        transforms.append { try await self.awaitSyncConfig(transformSync(MediaTransformParams(request: $0, context: imageContext))) }
      }
      guard let request = try await RequestLayer.artwork(
        RequestConfig(fieldsOf: artworkConfig),
        over: .base(path: artworkUrl),
        requestLayer: { try await self.applyLayer(self.resolvedRequestLayer(), to: $0, params: [:]) },
        resolve: resolve,
        trackHasArtwork: track.artwork != nil,
        sizeQuery: RequestLayer.sizeQuery(artworkConfig.imageQueryParams, imageContext),
        transforms: transforms,
        id: track.id,
        onSkip: { _, error in self.logger.error("Artwork request layer failed: \(error.localizedDescription)") },
      ) else { return nil }

      let uri = RequestLayer.buildUrl(request)
      // The unfilled `{id}` stays in the URL, so the request fails visibly.
      if RequestLayer.hasUnfilledIdToken(request) {
        logger.warning("nowPlayingArtwork: track has no id — '{id}' left unfilled in \(uri)")
      }
      logger.debug("Artwork URL transformed: \(artworkUrl ?? "nil") -> \(uri)")
      return ImageSource(
        uri: uri,
        method: request.method,
        headers: RequestLayer.imageHeaders(request),
        body: request.body,
      )
    } catch is CancellationError {
      return nil
    } catch {
      logger.error("Failed to transform artwork URL for track: \(track.title), error: \(error.localizedDescription)")
      return nil
    }
  }

  // MARK: - Config Utilities

  /// Awaits an async config callback, which crosses the bridge as `Promise<Promise<…>>` (the
  /// bridge hop, then the JS promise): a single await hands a `Promise` downstream. Copies the
  /// result out. Throws `CallbackTimeoutError` after `callbackTimeout`.
  func awaitAsyncConfig(_ promise: Promise<Promise<RequestConfig>>) async throws -> RequestConfig {
    try await extractConfig(promise.awaitNested(timeout: callbackTimeout))
  }

  /// Awaits a sync config callback (one bridge await) and copies the result out, timing out as
  /// `awaitAsyncConfig` does.
  func awaitSyncConfig(_ promise: Promise<RequestConfig>) async throws -> RequestConfig {
    try await extractConfig(promise.awaitOrTimeout(callbackTimeout))
  }

  /// A copy of `config`, so nothing reads the Nitro bridge's value after its Promise is gone.
  func extractConfig(_ config: RequestConfig) -> RequestConfig {
    RequestConfig(fieldsOf: config)
  }
}

extension RequestConfig: RequestFields {}
extension ArtworkRequestConfig: RequestFieldValues {}

/// A Request-Config Layer with transforms: the request, browse, media and route configs.
protocol TransformableLayer: RequestFieldValues where Method == HttpMethod {
  var transform: ((RequestConfig, [String: String]?) -> Promise<Promise<RequestConfig>>)? { get }
  var transformSync: ((RequestConfig, [String: String]?) -> Promise<RequestConfig>)? { get }
}

extension TransformableRequestConfig: TransformableLayer {}
extension MediaRequestConfig: TransformableLayer {}

extension RequestPipeline: MediaResolving {
  /// Runs for every playing track, id or not: an id-less track leaves `{id}` unfilled, so the
  /// request fails visibly rather than being skipped.
  func resolveNowPlayingArtwork(track: Track, imageContext: ImageContext?) async -> ImageSource? {
    await resolveArtworkUrl(track: track, perRouteConfig: config.nowPlayingArtwork, imageContext: imageContext)
  }
}
