#if canImport(NitroModules)
  import NitroModules
#endif

/// Awaits for JS callbacks in place of Nitro's `await()`, which ignores cancellation: see
/// `awaitCallback`. A rejection throws Nitro's `RuntimeError`; `awaitJSPromise`, and the inner promise
/// of the nested forms, throw a `JSPromiseRejection` instead. The nested forms are for a callback returning
/// a promise, which crosses the bridge as `Promise<Promise<U>>`.
extension Promise {
  func awaitCancellable() async throws -> T {
    try await awaitCallback(subscribe)
  }

  /// Throws `CallbackTimeoutError` after `timeout`.
  func awaitOrTimeout(_ timeout: Duration = callbackFallbackTimeout) async throws -> T {
    try await awaitCallback(timeout: timeout, subscribe)
  }

  /// `awaitCancellable` for a promise a JS callback returned.
  func awaitJSPromise() async throws -> T {
    try await awaitCallback(subscribeJS)
  }

  /// Awaits a nested bridge promise (`Promise<Promise<U>>`); when `timeout` is set, covers both
  /// promises and throws `CallbackTimeoutError` once it elapses.
  func awaitNested<U>(timeout: Duration? = nil) async throws -> U where T == Promise<U> {
    try await awaitCallback(timeout: timeout, subscribeNested)
  }

  /// Subscribes to a browse callback's `(ResolvedTrack | BrowseError) | Promise<BrowseResult>`
  /// variant, delivering `.callbackError` for `{ error }` and `JSPromiseRejection` on inner promise
  /// rejection.
  func subscribeBrowse(_ deliver: @escaping @Sendable (Result<ResolvedTrack, Error>) -> Void)
    where T == Variant_ResolvedTrack_BrowseError_Promise_BrowseResult_
  {
    then { variant in
      switch variant {
      case let .first(track):
        deliver(.success(track))
      case let .second(browseError):
        deliver(.failure(BrowserError.callbackError(browseError.error)))
      case let .third(promise):
        promise
          .then { result in
            switch result {
            case let .first(track):
              deliver(.success(track))
            case let .second(browseError):
              deliver(.failure(BrowserError.callbackError(browseError.error)))
            }
          }
          .catch { deliver(.failure(JSPromiseRejection($0))) }
      }
    }.catch { deliver(.failure($0)) }
  }

  private func subscribe(_ deliver: @escaping @Sendable (Result<T, Error>) -> Void) {
    then { deliver(.success($0)) }.catch { deliver(.failure($0)) }
  }

  private func subscribeJS(_ deliver: @escaping @Sendable (Result<T, Error>) -> Void) {
    then { deliver(.success($0)) }.catch { deliver(.failure(JSPromiseRejection($0))) }
  }

  private func subscribeNested<U>(_ deliver: @escaping @Sendable (Result<U, Error>) -> Void) where T == Promise<U> {
    then { $0.subscribeJS(deliver) }.catch { deliver(.failure($0)) }
  }
}
