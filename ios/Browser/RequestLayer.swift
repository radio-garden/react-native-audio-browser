import Foundation
#if canImport(NitroModules)
  import NitroModules
#endif

#if !compiler(>=6.3)
  #error("react-native-audio-browser needs Swift 6.3 or later (Xcode 26.4 or later): Swift 6.2 compiles this library's nonisolated(nonsending) closures into code that crashes on iOS below 18 (swiftlang/swift#86829)")
#endif

/// The fields every request config kind (request, browse, media, artwork) has.
protocol RequestFieldValues<Method> {
  associatedtype Method
  var method: Method? { get }
  var path: String? { get }
  var baseUrl: String? { get }
  var headers: [String: String]? { get }
  var query: [String: String]? { get }
  var body: String? { get }
  var contentType: String? { get }
  var userAgent: String? { get }
}

/// A request config the layers build: the Nitro `RequestConfig` in the app, a plain struct in tests.
protocol RequestFields: RequestFieldValues {
  init(
    method: Method?,
    path: String?,
    baseUrl: String?,
    headers: [String: String]?,
    query: [String: String]?,
    body: String?,
    contentType: String?,
    userAgent: String?,
  )
}

extension RequestFields {
  /// The config a layer stack starts from: only `path` set.
  static func base(path: String?) -> Self {
    Self(method: nil, path: path, baseUrl: nil, headers: nil, query: nil, body: nil, contentType: nil, userAgent: nil)
  }

  init(fieldsOf fields: some RequestFieldValues<Method>) {
    self.init(
      method: fields.method, path: fields.path, baseUrl: fields.baseUrl, headers: fields.headers,
      query: fields.query, body: fields.body, contentType: fields.contentType, userAgent: fields.userAgent,
    )
  }
}

/// How Request-Config Layers compose (GLOSSARY.md). Android and the web stub follow the same
/// rules.
enum RequestLayer {
  /// `override` over `base`, field by field; headers and query merge by key.
  static func merge<C: RequestFields>(_ base: C, _ override: C) -> C {
    C(
      method: override.method ?? base.method,
      path: override.path ?? base.path,
      baseUrl: override.baseUrl ?? base.baseUrl,
      headers: mergeHeaders(base.headers, override.headers),
      query: mergeDicts(base.query, override.query),
      body: override.body ?? base.body,
      contentType: override.contentType ?? base.contentType,
      userAgent: override.userAgent ?? base.userAgent,
    )
  }

  /// `layer`'s fields over `base`, except the path, which stays `base`'s: only a transform
  /// changes the path.
  static func applyStatic<C: RequestFields>(_ layer: C, to base: C) -> C {
    let merged = merge(base, layer)
    return C(
      method: merged.method, path: base.path, baseUrl: merged.baseUrl, headers: merged.headers,
      query: merged.query, body: merged.body, contentType: merged.contentType, userAgent: merged.userAgent,
    )
  }

  /// Applies one layer. With transforms, they replace its static fields entirely, each handed
  /// the one before's result; without, its static fields apply over `base`. A transform that
  /// throws anything but a cancellation throws `BrowserError.callbackError`.
  nonisolated(nonsending) static func apply<C: RequestFields>(
    _ layer: C,
    transforms: [nonisolated(nonsending)(C) async throws -> C],
    to base: C,
  ) async throws -> C {
    guard !transforms.isEmpty else { return applyStatic(layer, to: base) }
    var result = base
    for transform in transforms {
      result = try await BrowserError.fromCallback { try await transform(result) }
    }
    return result
  }

  /// The sync config over the async one; nil only when both are nil.
  static func mergeResolved<C: RequestFields>(async asyncResolved: C?, sync syncResolved: C?) -> C? {
    guard let asyncResolved else { return syncResolved }
    guard let syncResolved else { return asyncResolved }
    return merge(asyncResolved, syncResolved)
  }

  /// Base URL, then path (or `defaultPath` when it has none), then query.
  static func buildUrl(_ config: some RequestFields, defaultPath: String = "") -> String {
    let url = BrowserPathHelper.buildUrl(baseUrl: config.baseUrl, path: config.path ?? defaultPath)
    guard let query = config.query, !query.isEmpty else { return url }
    return BrowserPathHelper.appendQuery(query, to: url)
  }

  static func mergeDicts(_ base: [String: String]?, _ override: [String: String]?) -> [String: String]? {
    guard let base else { return override }
    guard let override else { return base }
    return base.merging(override) { _, new in new }
  }

  /// Merges HTTP headers case-insensitively: an override key replaces any base key matching
  /// without case, keeping the override's spelling and value.
  static func mergeHeaders(_ base: [String: String]?, _ override: [String: String]?) -> [String: String]? {
    guard let base else { return override }
    guard let override else { return base }
    var result = base
    for (key, value) in override {
      for existing in result.keys where existing.caseInsensitiveCompare(key) == .orderedSame {
        result.removeValue(forKey: existing)
      }
      result[key] = value
    }
    return result
  }

  // MARK: - Media

  /// A layer of a media or artwork request that `RequestLayer.media` or `artwork` skipped.
  enum SkippedLayer { case request, media, resolve }

  /// A media request, built in order: `requestLayer` over `base`; `mediaLayer`; then what
  /// `resolve` produces over that. A layer that throws anything but a
  /// cancellation is skipped, leaving the config it was handed, and reported to `onSkip`.
  nonisolated(nonsending) static func media<C: RequestFields>(
    over base: C,
    requestLayer: nonisolated(nonsending)(C) async throws -> C,
    resolve: nonisolated(nonsending)() async throws -> C?,
    mediaLayer: nonisolated(nonsending)(C) async throws -> C,
    onSkip: (SkippedLayer, any Error) -> Void,
  ) async throws -> C {
    let request = try await skipping(.request, requestLayer, over: base, onSkip: onSkip)
    let merged = try await skipping(.media, mediaLayer, over: request, onSkip: onSkip)
    return try await skipping(.resolve, { layered in
      try await resolve().map { merge(layered, $0) } ?? layered
    }, over: merged, onSkip: onSkip)
  }

  private nonisolated(nonsending) static func skipping<C>(
    _ kind: SkippedLayer,
    _ layer: nonisolated(nonsending)(C) async throws -> C,
    over input: C,
    onSkip: (SkippedLayer, any Error) -> Void,
  ) async throws -> C {
    do {
      return try await layer(input)
    } catch where !(error is CancellationError) {
      onSkip(kind, error)
      return input
    }
  }

  // MARK: - Artwork

  /// An artwork request, built in order: `requestLayer` over `base`; `artwork` over that, path
  /// included; what `resolve` produces; `sizeQuery`; the transforms in turn; then `id` for `{id}`.
  /// A `requestLayer` that throws anything but a cancellation is skipped, as in `media`, and
  /// reported to `onSkip`. Nil when `resolve` produces nothing for a track without artwork, or
  /// when no path remains.
  nonisolated(nonsending) static func artwork<C: RequestFields>(
    _ artwork: C,
    over base: C,
    requestLayer: nonisolated(nonsending)(C) async throws -> C,
    resolve: (nonisolated(nonsending)() async throws -> C?)?,
    trackHasArtwork: Bool,
    sizeQuery: [String: String],
    transforms: [nonisolated(nonsending)(C) async throws -> C],
    id: String?,
    onSkip: (SkippedLayer, any Error) -> Void,
  ) async throws -> C? {
    var request = try await merge(skipping(.request, requestLayer, over: base, onSkip: onSkip), artwork)
    if let resolve {
      if let resolved = try await resolve() {
        request = merge(request, resolved)
      } else if !trackHasArtwork {
        return nil
      }
    }
    if !sizeQuery.isEmpty {
      request = merge(request, C(
        method: nil, path: nil, baseUrl: nil, headers: nil,
        query: sizeQuery, body: nil, contentType: nil, userAgent: nil,
      ))
    }
    for transform in transforms {
      request = try await transform(request)
    }
    request = C(
      method: request.method,
      path: TrackIdTemplate.substitute(request.path, id: id),
      baseUrl: request.baseUrl,
      headers: TrackIdTemplate.substitute(request.headers, id: id),
      query: TrackIdTemplate.substitute(request.query, id: id),
      body: request.body,
      contentType: request.contentType,
      userAgent: request.userAgent,
    )
    return request.path == nil ? nil : request
  }

  /// The query keys `params` names for `context`'s width and height, in whole pixels.
  static func sizeQuery(_ params: ImageQueryParams?, _ context: ImageContext?) -> [String: String] {
    guard let params, let context else { return [:] }
    var query: [String: String] = [:]
    if let key = params.width, let width = context.width { query[key] = String(Int(width)) }
    if let key = params.height, let height = context.height { query[key] = String(Int(height)) }
    return query
  }

  /// Whether `request` still carries an `{id}` token, which means the track had no id.
  static func hasUnfilledIdToken(_ request: some RequestFieldValues) -> Bool {
    TrackIdTemplate.containsToken(request.path)
      || TrackIdTemplate.containsToken(request.query)
      || TrackIdTemplate.containsToken(request.headers)
  }

  /// `request.headers` plus `userAgent` and `contentType` as headers, unless a header already
  /// sets them. Nil when there are none.
  static func imageHeaders(_ request: some RequestFieldValues) -> [String: String]? {
    var headers = request.headers ?? [:]
    if let userAgent = request.userAgent, !headers.hasHeader("User-Agent") {
      headers["User-Agent"] = userAgent
    }
    if let contentType = request.contentType, !headers.hasHeader("Content-Type") {
      headers["Content-Type"] = contentType
    }
    return headers.isEmpty ? nil : headers
  }
}
