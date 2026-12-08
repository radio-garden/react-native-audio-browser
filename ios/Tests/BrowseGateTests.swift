import Testing

@testable import AudioBrowserTestable

@MainActor
@Suite("BrowseGate")
struct BrowseGateTests {
  private let request = NativeGateRequest(reason: .search, path: nil, search: nil, tracks: nil)

  private func resolvedGate(_ resolve: @escaping @MainActor (NativeGateRequest) async throws -> GateDecision) -> BrowseGate {
    let gate = BrowseGate()
    gate.set(chrome: nil, resolves: [.browse, .search, .play])
    gate.resolve = resolve
    return gate
  }

  @Test func reportsAGatedRequest() async {
    let gate = resolvedGate { _ in GateDecision(gated: true, gate: nil) }
    var reports: [GateReason] = []
    let chrome = await gate.decide(request) { reports.append($0.reason) }
    #expect(chrome?.title == BrowseGate.builtInChrome.title)
    #expect(reports == [.search])
  }

  @Test func reportsNothingForAnAllowedRequest() async {
    let gate = resolvedGate { _ in GateDecision(gated: false, gate: nil) }
    var reports = 0
    let chrome = await gate.decide(request) { _ in reports += 1 }
    #expect(chrome == nil)
    #expect(reports == 0)
  }

  @Test func aCancelledDecisionFailsClosedWithoutAReport() async {
    var resolving = false
    let gate = resolvedGate { _ in
      resolving = true
      return try await awaitCallback { (_: @escaping @Sendable (Result<GateDecision, Error>) -> Void) in }
    }
    var reports = 0
    let decision = Task { await gate.decide(request) { _ in reports += 1 } }
    for _ in 0 ..< 1000 where !resolving {
      await Task.yield()
    }
    #expect(resolving)
    decision.cancel()
    let chrome = await decision.value
    #expect(chrome?.title == BrowseGate.builtInChrome.title)
    #expect(reports == 0)
  }

  /// @canon spec-a-kind-the-resolver-does-not-resolve-never-reaches-it
  @Test func aKindTheResolverDoesNotListIsGatedWithTheDefaultWithoutAsking() async {
    let gate = BrowseGate()
    gate.set(chrome: Gate(title: "Premium", message: nil), resolves: [.search])
    var asked = 0
    gate.resolve = { _ in
      asked += 1
      return GateDecision(gated: false, gate: nil)
    }
    let browse = NativeGateRequest(reason: .browse, path: "/a", search: nil, tracks: nil)
    #expect(await gate.decide(browse)?.title == "Premium")
    #expect(asked == 0)
    #expect(await gate.decide(request) == nil)
    #expect(asked == 1)
  }

  // MARK: - allowsPlay

  private let track = Track(id: "a", src: "https://example.com/a.mp3", title: "A")

  /// @canon spec-only-a-resolver-refuses-a-play-request
  @Test func playIsAllowedWithoutAGate() async {
    #expect(await BrowseGate().allowsPlay([track]))
  }

  /// @canon spec-only-a-resolver-refuses-a-play-request
  @Test func aGateWithoutAResolverAllowsPlay() async {
    let gate = BrowseGate()
    gate.set(chrome: Gate(title: "Premium", message: nil), resolves: [])
    #expect(await gate.allowsPlay([track]))
  }

  /// @canon spec-only-a-resolver-refuses-a-play-request
  @Test func aResolverThatDoesNotListPlayAllowsItWithoutAsking() async {
    var asked = 0
    let gate = BrowseGate()
    gate.set(chrome: nil, resolves: [.browse, .search])
    gate.resolve = { _ in
      asked += 1
      return GateDecision(gated: true, gate: nil)
    }
    #expect(await gate.allowsPlay([track]))
    #expect(asked == 0)
  }

  /// @canon spec-the-resolver-sees-the-tracks-it-decides
  @Test func theResolverDecidesPlayAndSeesTheTracks() async {
    var asked: [NativeGateRequest] = []
    let gate = resolvedGate { request in
      asked.append(request)
      return GateDecision(gated: request.tracks?.first?.id == "a", gate: nil)
    }
    #expect(await gate.allowsPlay([track]) == false)
    #expect(await gate.allowsPlay([Track(id: "b", src: "https://example.com/b.mp3", title: "B")]))
    #expect(asked.map(\.reason) == [.play, .play])
    #expect(asked.first?.tracks?.first?.id == "a")
  }

  /// @canon spec-a-throwing-resolver-refuses-a-play-request
  @Test func aThrowingResolverRefusesPlay() async {
    let gate = resolvedGate { _ in throw CancellationError() }
    #expect(await gate.allowsPlay([track]) == false)
  }
}
