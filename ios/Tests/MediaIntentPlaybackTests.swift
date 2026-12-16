@testable import AudioBrowserTestable
import Foundation
import Testing

@MainActor
@Suite("MediaIntentPlayback", .serialized)
struct MediaIntentPlaybackTests {
  private func track(_ id: String, path: String? = nil) -> Track {
    Track(id: id, path: path, src: "https://example.com/\(id).mp3", title: id)
  }

  private func resumeCriteria() -> MediaIntentCriteria {
    MediaIntentCriteria(
      mediaName: nil,
      genreNames: [],
      artistName: nil,
      albumName: nil,
      mediaTypeMode: nil,
      reference: .currentlyPlaying,
      hasMediaType: false,
      appName: nil,
    )
  }

  private func searchCriteria(_ query: String) -> MediaIntentCriteria {
    MediaIntentCriteria(
      mediaName: query,
      genreNames: [],
      artistName: nil,
      albumName: nil,
      mediaTypeMode: nil,
      reference: .unknown,
      hasMediaType: false,
      appName: nil,
    )
  }

  private func browseRoute(
    _ path: String,
    browse: @escaping (BrowserSourceCallbackParam) -> Promise<Variant_ResolvedTrack_BrowseError_Promise_BrowseResult_>,
  ) -> NativeRouteEntry {
    NativeRouteEntry(
      path: path,
      browseCallback: browse,
      browseConfig: nil,
      browseStatic: nil,
      searchCallback: nil,
      searchConfig: nil,
      media: nil,
      artwork: nil,
    )
  }

  private func searchRoute(
    _ search: @escaping (SearchParams) -> Promise<Promise<[Track]>>,
  ) -> NativeRouteEntry {
    NativeRouteEntry(
      path: SimpleRouter.searchRoutePath,
      browseCallback: nil,
      browseConfig: nil,
      browseStatic: nil,
      searchCallback: search,
      searchConfig: nil,
      media: nil,
      artwork: nil,
    )
  }

  private func freshDefaults(_ name: String) throws -> UserDefaults {
    let suite = "MediaIntentPlaybackTests.\(name)"
    let defaults = try #require(UserDefaults(suiteName: suite))
    defaults.removePersistentDomain(forName: suite)
    return defaults
  }

  private func resolvedGate(_ resolve: @escaping @MainActor (NativeGateRequest) async throws -> GateDecision) -> BrowseGate {
    let gate = BrowseGate()
    gate.set(chrome: Gate(title: "Premium", message: nil), resolves: [.browse, .search, .play])
    gate.resolve = resolve
    return gate
  }

  // MARK: - Warm resume

  @Test func warmResume_allowedPlaysAndShowsNowPlayingWithoutOnGate() async throws {
    let player = makePlayer()
    let current = track("a")
    try player.setQueue([current], initialIndex: 0, playWhenReady: false)
    var asked: [NativeGateRequest] = []
    var gateEvents: [GateEvent] = []
    var shownNowPlaying = 0
    let gate = resolvedGate { request in
      asked.append(request)
      return GateDecision(gated: false, gate: nil)
    }

    let ok = await MediaIntentPlayback.play(
      criteria: resumeCriteria(),
      player: player,
      browserManager: BrowserManager(),
      browseGate: gate,
      onGate: { gateEvents.append($0) },
      onShowNowPlaying: { shownNowPlaying += 1 },
    )

    #expect(ok)
    #expect(player.playWhenReady)
    #expect(asked.map(\.reason) == [.play])
    #expect(asked.first?.tracks?.map(\.id) == ["a"])
    #expect(gateEvents.isEmpty)
    #expect(shownNowPlaying == 1)
  }

  @Test func warmResume_refusedOrThrowingLeavesPlayerPausedWithoutOnGate() async throws {
    func assertBlocked(_ resolve: @escaping @MainActor (NativeGateRequest) async throws -> GateDecision) async throws {
      let player = makePlayer()
      try player.setQueue([track("a")], initialIndex: 0, playWhenReady: false)
      var gateEvents: [GateEvent] = []
      var shownNowPlaying = 0
      let gate = resolvedGate(resolve)

      let ok = await MediaIntentPlayback.play(
        criteria: resumeCriteria(),
        player: player,
        browserManager: BrowserManager(),
        browseGate: gate,
        onGate: { gateEvents.append($0) },
        onShowNowPlaying: { shownNowPlaying += 1 },
      )

      #expect(!ok)
      #expect(!player.playWhenReady)
      #expect(gateEvents.isEmpty)
      #expect(shownNowPlaying == 0)
    }

    try await assertBlocked { _ in GateDecision(gated: true, gate: nil) }
    try await assertBlocked { _ in throw CancellationError() }
  }

  @Test func warmResume_dropsPlayWhenAnotherTrackLoadedWhileResolverDecided() async throws {
    let player = makePlayer()
    try player.setQueue([track("a")], initialIndex: 0, playWhenReady: false)
    let gate = resolvedGate { _ in
      try player.setQueue([self.track("b")], initialIndex: 0, playWhenReady: false)
      return GateDecision(gated: false, gate: nil)
    }

    let ok = await MediaIntentPlayback.play(
      criteria: resumeCriteria(),
      player: player,
      browserManager: BrowserManager(),
      browseGate: gate,
    )

    #expect(!ok)
    #expect(player.currentTrack?.id == "b")
    #expect(!player.playWhenReady)
  }

  // MARK: - Cold resume

  @Test func coldResume_expandsQueueAsksResolverAndRestoresPlayingWhenAllowed() async throws {
    let defaults = try freshDefaults("coldAllow")
    let player = Player(engine: MockPlayerEngine(), audioSession: MockPlayerEngine(), persistenceDefaults: defaults)
    let savedTrack = track("b", path: "/page?__trackId=b")
    let stored = [track("a"), savedTrack]
    try player.setQueue(stored, initialIndex: 1, playWhenReady: false)
    player.persistence.save()
    player.persistence.saveQueue(stored)
    player.clear()

    let manager = BrowserManager()
    let expanded = [track("x"), track("b"), track("y")]
    manager.config.routes = [browseRoute("/page") { _ in
      .resolved(withResult: .third(.resolved(withResult: .first(ResolvedTrack(path: "/page", children: expanded, title: "Page")))))
    }]

    var asked: [NativeGateRequest] = []
    var shownNowPlaying = 0
    let gate = resolvedGate { request in
      asked.append(request)
      return GateDecision(gated: false, gate: nil)
    }

    let ok = await MediaIntentPlayback.play(
      criteria: resumeCriteria(),
      player: player,
      browserManager: manager,
      browseGate: gate,
      onShowNowPlaying: { shownNowPlaying += 1 },
    )

    #expect(ok)
    #expect(asked.map(\.reason) == [.play])
    #expect(asked.first?.tracks?.map(\.id) == ["x", "b", "y"])
    #expect(player.tracks.map(\.id) == ["x", "b", "y"])
    #expect(player.currentTrack?.id == "b")
    #expect(player.playWhenReady)
    #expect(shownNowPlaying == 1)
  }

  @Test func coldResume_refusedLeavesQueueEmpty() async throws {
    let defaults = try freshDefaults("coldRefuse")
    let player = Player(engine: MockPlayerEngine(), audioSession: MockPlayerEngine(), persistenceDefaults: defaults)
    let savedTrack = track("a")
    try player.setQueue([savedTrack], initialIndex: 0, playWhenReady: false)
    player.persistence.save()
    player.persistence.saveQueue([savedTrack])
    player.clear()

    let gate = resolvedGate { _ in GateDecision(gated: true, gate: nil) }
    var shownNowPlaying = 0

    let ok = await MediaIntentPlayback.play(
      criteria: resumeCriteria(),
      player: player,
      browserManager: BrowserManager(),
      browseGate: gate,
      onShowNowPlaying: { shownNowPlaying += 1 },
    )

    #expect(!ok)
    #expect(player.tracks.isEmpty)
    #expect(player.currentTrack == nil)
    #expect(!player.playWhenReady)
    #expect(shownNowPlaying == 0)
  }

  @Test func coldResume_playsSessionAlreadyRestoredPausedByLaunchRestore() async throws {
    let defaults = try freshDefaults("coldLaunchRestoreRace")
    let engine = MockPlayerEngine()
    let player = Player(engine: engine, audioSession: engine, persistenceDefaults: defaults)
    let savedTrack = track("b")
    let queue = [track("a"), savedTrack]
    try player.setQueue(queue, initialIndex: 1, playWhenReady: false)
    player.persistence.save()
    player.persistence.saveQueue(queue)
    player.clear()
    let saved = try #require(await player.persistence.loadSession())
    let baseline = PlaybackRestore.Baseline.capture(from: player)

    var shownNowPlaying = 0
    let gate = resolvedGate { _ in
      await PlaybackRestore.run(
        player,
        session: saved,
        baseline: baseline,
        expand: { _, _, _ in .unavailable },
        isCurrent: { true },
      )
      return GateDecision(gated: false, gate: nil)
    }

    let ok = await MediaIntentPlayback.play(
      criteria: resumeCriteria(),
      player: player,
      browserManager: BrowserManager(),
      browseGate: gate,
      onShowNowPlaying: { shownNowPlaying += 1 },
    )

    #expect(ok)
    #expect(player.currentTrack?.id == "b")
    #expect(player.tracks.map(\.id) == ["a", "b"])
    #expect(player.playWhenReady)
    #expect(shownNowPlaying == 1)
  }

  @Test func coldResume_failsWhenDifferentQueueOrPlayingTrackLoadedMeanwhile() async throws {
    let defaults = try freshDefaults("coldDifferentQueueRace")
    let player = Player(engine: MockPlayerEngine(), audioSession: MockPlayerEngine(), persistenceDefaults: defaults)
    let savedTrack = track("a")
    try player.setQueue([savedTrack], initialIndex: 0, playWhenReady: false)
    player.persistence.save()
    player.persistence.saveQueue([savedTrack])
    player.clear()

    let gate = resolvedGate { _ in
      try player.setQueue([self.track("other")], initialIndex: 0, playWhenReady: false)
      return GateDecision(gated: false, gate: nil)
    }

    let ok = await MediaIntentPlayback.play(
      criteria: resumeCriteria(),
      player: player,
      browserManager: BrowserManager(),
      browseGate: gate,
    )

    #expect(!ok)
    #expect(player.currentTrack?.id == "other")
    #expect(!player.playWhenReady)
  }

  @Test func coldResume_failsWhenSessionClearedWhileResolverDecided() async throws {
    let defaults = try freshDefaults("coldClearRace")
    let player = Player(engine: MockPlayerEngine(), audioSession: MockPlayerEngine(), persistenceDefaults: defaults)
    let savedTrack = track("a")
    try player.setQueue([savedTrack], initialIndex: 0, playWhenReady: false)
    player.persistence.save()
    player.persistence.saveQueue([savedTrack])
    player.clear()

    let gate = resolvedGate { _ in
      PlaybackPersistence.clear(defaults: defaults)
      return GateDecision(gated: false, gate: nil)
    }

    let ok = await MediaIntentPlayback.play(
      criteria: resumeCriteria(),
      player: player,
      browserManager: BrowserManager(),
      browseGate: gate,
    )

    #expect(!ok)
    #expect(player.tracks.isEmpty)
    #expect(!player.playWhenReady)
  }

  // MARK: - Voice search

  @Test func search_gatedAtSearchSkipsSearchAndFiresOnGate() async throws {
    let player = makePlayer()
    var searchCalls = 0
    let manager = BrowserManager()
    manager.config.routes = [searchRoute { _ in
      searchCalls += 1
      return .resolved(withResult: .resolved(withResult: [self.track("hit")]))
    }]
    let gate = resolvedGate { request in
      GateDecision(gated: request.reason == .search, gate: nil)
    }
    var gateEvents: [GateEvent] = []
    var shownNowPlaying = 0

    let ok = await MediaIntentPlayback.play(
      criteria: searchCriteria("jazz"),
      player: player,
      browserManager: manager,
      browseGate: gate,
      onGate: { gateEvents.append($0) },
      onShowNowPlaying: { shownNowPlaying += 1 },
    )

    #expect(!ok)
    #expect(searchCalls == 0)
    #expect(gateEvents.map(\.reason) == [.search])
    #expect(shownNowPlaying == 0)
  }

  @Test func search_playRefusalLeavesExistingQueueUntouchedWithoutOnGate() async throws {
    let player = makePlayer()
    try player.setQueue([track("existing")], initialIndex: 0, playWhenReady: false)
    let manager = BrowserManager()
    manager.config.routes = [searchRoute { _ in
      .resolved(withResult: .resolved(withResult: [self.track("hit")]))
    }]
    var asked: [NativeGateRequest] = []
    var gateEvents: [GateEvent] = []
    var shownNowPlaying = 0
    let gate = resolvedGate { request in
      asked.append(request)
      return GateDecision(gated: request.reason == .play, gate: nil)
    }

    let ok = await MediaIntentPlayback.play(
      criteria: searchCriteria("jazz"),
      player: player,
      browserManager: manager,
      browseGate: gate,
      onGate: { gateEvents.append($0) },
      onShowNowPlaying: { shownNowPlaying += 1 },
    )

    #expect(!ok)
    #expect(asked.map(\.reason) == [.search, .play])
    #expect(asked.last?.tracks?.map(\.id) == ["hit"])
    #expect(player.tracks.map(\.id) == ["existing"])
    #expect(!player.playWhenReady)
    #expect(gateEvents.isEmpty)
    #expect(shownNowPlaying == 0)
  }

  @Test func search_allowedPlaysResultsAndShowsNowPlaying() async throws {
    let player = makePlayer()
    let manager = BrowserManager()
    manager.config.routes = [searchRoute { _ in
      .resolved(withResult: .resolved(withResult: [self.track("hit")]))
    }]
    let gate = resolvedGate { _ in GateDecision(gated: false, gate: nil) }
    var shownNowPlaying = 0

    let ok = await MediaIntentPlayback.play(
      criteria: searchCriteria("jazz"),
      player: player,
      browserManager: manager,
      browseGate: gate,
      onShowNowPlaying: { shownNowPlaying += 1 },
    )

    #expect(ok)
    #expect(player.tracks.map(\.id) == ["hit"])
    #expect(player.playWhenReady)
    #expect(shownNowPlaying == 1)
  }

  // MARK: - Liveness

  @Test func play_returnsFalseWhenBridgeBecomesStaleDuringGateCheck() async throws {
    let player = makePlayer()
    try player.setQueue([track("a")], initialIndex: 0, playWhenReady: false)
    var live = true
    let gate = resolvedGate { _ in
      live = false
      return GateDecision(gated: false, gate: nil)
    }

    let ok = await MediaIntentPlayback.play(
      criteria: resumeCriteria(),
      player: player,
      browserManager: BrowserManager(),
      browseGate: gate,
      isLive: { live },
    )

    #expect(!ok)
    #expect(!player.playWhenReady)
  }
}
