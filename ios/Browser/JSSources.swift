#if canImport(NitroModules)
  import NitroModules
#endif

/// Calls into the app's JS browse and search sources and layer resolvers. Each fails with
/// `BrowserError.callbackError` for what the source throws or rejects with
/// (`BrowserError.fromCallback`).
enum JSSources {
  /// A browse callback's page; its `{ error }` result throws `.callbackError` with that message.
  /// Covers both the bridge promise and the JS promise it returns.
  nonisolated(nonsending) static func browse(
    timeout: Duration = callbackFallbackTimeout,
    _ callback: (BrowserSourceCallbackParam) -> Promise<Variant_ResolvedTrack_BrowseError_Promise_BrowseResult_>,
    _ param: BrowserSourceCallbackParam,
  ) async throws -> ResolvedTrack {
    let promise = callback(param)
    return try await BrowserError.fromCallback {
      try await awaitCallback(timeout: timeout, promise.subscribeBrowse)
    }
  }

  /// A source that returns a JS promise behind Nitro's: a search callback, or a layer resolver,
  /// whose sync-or-async thunk the TS side wraps in a promise.
  nonisolated(nonsending) static func nested<T>(
    timeout: Duration = callbackFallbackTimeout,
    _ call: () -> Promise<Promise<T>>,
  ) async throws -> T {
    try await BrowserError.fromCallback { try await call().awaitNested(timeout: timeout) }
  }

  /// `nested` without a timeout, for callers bounded by an outer deadline (ADR 0002).
  nonisolated(nonsending) static func nestedWithoutTimeout<T>(
    _ call: () -> Promise<Promise<T>>,
  ) async throws -> T {
    try await BrowserError.fromCallback { try await call().awaitNested(timeout: nil) }
  }
}
