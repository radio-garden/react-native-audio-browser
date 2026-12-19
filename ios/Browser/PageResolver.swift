import Foundation
#if canImport(NitroModules)
  import NitroModules
#endif
import os.log

/// Turns a path into its page: matches the route, resolves its source, then stamps contextual
/// paths and browse-time artwork. Also resolves the tabs and search routes.
@MainActor
final class PageResolver {
  let logger = Logger(subsystem: "com.audiobrowser", category: "PageResolver")
  private let requests: RequestPipeline
  private let callbackTimeout: Duration

  private var config: BrowserConfig {
    requests.config
  }

  nonisolated init(requests: RequestPipeline, callbackTimeout: Duration = callbackFallbackTimeout) {
    self.requests = requests
    self.callbackTimeout = callbackTimeout
  }

  /// The page at `path`, uncached and without favorites hydrated, with the lifetime its HTTP
  /// response states (nil for a callback or static page). A path no route matches is fetched
  /// through the request and browse layers, and throws `contentNotFound` when they set no base
  /// URL. The page carries `sections`, never `children` (ADR 0010).
  func resolve(_ path: String) async throws -> Fetched<ResolvedTrack> {
    let routeEntry = config.routes.flatMap { SimpleRouter.browseRoute(for: path, in: $0) }

    let fetched = if let (entry, routeMatch) = routeEntry {
      try await resolveRouteEntry(entry, path: path, params: routeMatch.params)
    } else {
      try await requests.fetchPage(
        nil, path: path, params: ["path": path],
      )
    }

    let resolvedTrack = fetched.value
    if let sections = resolvedTrack.normalizedSections {
      // Before the sections transform, while each level is still attributable (ADR 0011).
      InertStyleDiagnostic.warn(path: path, pageStyle: resolvedTrack.style, sections: sections)
      let transformed = try await transformSections(
        sections, parentPath: path, routeEntry: routeEntry?.0,
      )
      return fetched.map { $0.copying(sections: transformed, children: .some(nil)) }
    }

    return fetched
  }

  /// The `__tabs__` route's page, flattened. Nil when there is no such route.
  func tabs() async throws -> [Track]? {
    guard let tabsEntry = config.routes?.first(where: { $0.path == SimpleRouter.tabsRoutePath }) else { return nil }
    let resolved = try await resolveRouteEntry(tabsEntry, path: SimpleRouter.tabsRoutePath, params: [:]).value
    return resolved.flattenedChildren ?? []
  }

  /// The `__search__` route's results for `params`, unhydrated. Throws `contentNotFound` when
  /// that route is missing or has neither a callback nor a config.
  func search(_ params: SearchParams) async throws -> [Track] {
    try await performSearch(params) { try await JSSources.nested(timeout: callbackTimeout, $0) }
  }

  /// Siri's voice search has no callback timeout of its own (ADR 0002): the intent's deadline
  /// bounds and cancels it instead.
  func searchWithoutCallbackTimeout(_ params: SearchParams) async throws -> [Track] {
    try await performSearch(params) { try await JSSources.nestedWithoutTimeout($0) }
  }

  private func performSearch(
    _ params: SearchParams,
    awaitCallback: nonisolated(nonsending)(() -> Promise<Promise<[Track]>>) async throws -> [Track],
  ) async throws -> [Track] {
    guard let searchEntry = config.routes?.first(where: { $0.path == SimpleRouter.searchRoutePath }) else {
      throw BrowserError.contentNotFound(path: SimpleRouter.searchRoutePath)
    }
    if let callback = searchEntry.searchCallback {
      return try await awaitCallback { callback(params) }
    }
    if let searchConfig = searchEntry.searchConfig {
      return try await requests.fetchSearch(searchConfig, params: params)
    }
    throw BrowserError.contentNotFound(path: SimpleRouter.searchRoutePath)
  }

  // MARK: - Route Resolution

  private func resolveRouteEntry(
    _ entry: NativeRouteEntry,
    path: String,
    params: [String: String],
  ) async throws -> Fetched<ResolvedTrack> {
    if let callback = entry.browseCallback {
      let callbackParam = BrowserSourceCallbackParam(path: path, routeParams: params)
      return try await Fetched(
        value: JSSources.browse(timeout: callbackTimeout, callback, callbackParam),
        lifetime: nil,
      )
    }

    if let browseConfig = entry.browseConfig {
      return try await requests.fetchPage(
        browseConfig, path: path, params: params,
      )
    }

    if let staticContent = entry.browseStatic {
      return Fetched(value: staticContent, lifetime: nil)
    }

    throw BrowserError.contentNotFound(path: path)
  }

  // MARK: - Stamping

  /// `sections` with contextual paths stamped and every track's browse-time artwork (no size
  /// context) resolved, all tracks at once.
  private func transformSections(
    _ sections: [Section],
    parentPath: String,
    routeEntry: NativeRouteEntry?,
  ) async throws -> [Section] {
    let stamped = try BrowserPathHelper.stampingContextualPaths(sections, parentPath: parentPath)
    let artworkConfig = routeEntry?.artwork
    let tracks = stamped.flatMap(\.children)
    let artwork = await Array(tracks.indices).concurrentMap { index in
      await self.requests.resolveArtworkUrl(track: tracks[index], perRouteConfig: artworkConfig)
    }
    // A cancelled resolve gives no artwork; that page must not reach the cache.
    try Task.checkCancellation()
    var next = 0
    return stamped.map { section in
      section.copying(children: section.children.map { track in
        defer { next += 1 }
        return artwork[next].map { track.copying(artworkSource: $0) } ?? track
      })
    }
  }
}
