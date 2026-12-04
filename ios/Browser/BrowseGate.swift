#if canImport(NitroModules)
  import NitroModules
#endif

/// The Browse Gate: the app's block on browsing and searching from external surfaces,
/// decided per request. It never blocks the Player, the Queue or Now Playing. A resolver can
/// also refuse the tracks a voice request is about to play (`allowsPlay(_:)`).
@MainActor
final class BrowseGate {
  enum Mode {
    case off
    /// JS decides each request of a kind in `resolves`, and `default` is the chrome when its
    /// decision names none. A browse or search of another kind is gated with `default` or the
    /// built-in chrome, and a play of another kind is allowed.
    case on(default: Gate?, resolves: Set<NativeGateReason>)
  }

  static let builtInChrome = Gate(title: "Unavailable", message: nil)

  private(set) var mode: Mode = .off

  /// Fires `isActive` on every `set`, even an unchanged one: chrome is per request, so
  /// surfaces re-render.
  let changed = Emitter<Bool>()

  /// Set by the bridge to call the JS resolver. The default throws, which gates every request.
  var resolve: @MainActor (NativeGateRequest) async throws -> GateDecision = { _ in throw CancellationError() }

  nonisolated init() {}

  var isActive: Bool {
    if case .off = mode { false } else { true }
  }

  func set(chrome: Gate?, resolves: [NativeGateReason]) {
    mode = .on(default: chrome, resolves: Set(resolves))
    changed.emit(true)
  }

  func clear() {
    guard isActive else { return }
    mode = .off
    changed.emit(false)
  }

  /// The chrome to show if `request` is gated; nil when it is allowed. A resolver that throws
  /// gates the request: serving on an error would leak what the gate withholds.
  func decide(_ request: NativeGateRequest) async -> Gate? {
    switch mode {
    case .off:
      return nil
    case let .on(defaultChrome, resolves):
      guard resolves.contains(request.reason) else { return defaultChrome ?? Self.builtInChrome }
      guard let decision = try? await resolve(request) else { return defaultChrome ?? Self.builtInChrome }
      guard decision.gated else { return nil }
      return decision.gate ?? defaultChrome ?? Self.builtInChrome
    }
  }

  /// Whether a voice request may play `tracks`: asked of a resolver that resolves `.play` only,
  /// so no gate and a gate that does not resolve `.play` allow it. A resolver that throws
  /// refuses: playing on an error would bypass what the resolver withholds. Never served as
  /// chrome and never reported, so a refusal opens no gate page.
  func allowsPlay(_ tracks: [Track]) async -> Bool {
    guard case let .on(_, resolves) = mode, resolves.contains(.play) else { return true }
    let request = NativeGateRequest(reason: .play, path: nil, search: nil, tracks: tracks)
    guard let decision = try? await resolve(request) else { return false }
    return !decision.gated
  }

  /// The chrome to show if `request` is gated, as `decide(_:)` answers, and the gate passed to
  /// `report`, unless the caller was cancelled: a cancelled decision fails closed, but the user
  /// never met this gate.
  func decide(_ request: NativeGateRequest, report: (GateEvent) -> Void) async -> Gate? {
    let chrome = await decide(request)
    if chrome != nil, !Task.isCancelled, let eventReason = GateReason(request.reason) {
      report(GateEvent(reason: eventReason))
    }
    return chrome
  }
}

extension NativeGateReason {
  init(_ reason: GateReason) {
    switch reason {
    case .browse: self = .browse
    case .search: self = .search
    }
  }
}

private extension GateReason {
  init?(_ reason: NativeGateReason) {
    switch reason {
    case .browse: self = .browse
    case .search: self = .search
    case .play: return nil
    }
  }
}
