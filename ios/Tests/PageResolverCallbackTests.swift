@testable import AudioBrowserTestable
import Foundation
import Testing

@MainActor
@Suite("PageResolver's browse and search callbacks")
struct PageResolverCallbackTests {
  private let pipeline = RequestPipeline(callbackTimeout: .milliseconds(50))
  private let timeout: Duration = .milliseconds(50)

  private func route(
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

  /// @canon spec-a-browse-or-search-callback-that-never-answers-fails-after-10-s
  @Test func aBrowseCallbackWhoseJSPromiseNeverSettlesFailsWithCallbackError() async throws {
    pipeline.config.routes = [route("/a") { _ in .resolved(withResult: .third(.pending())) }]
    let resolver = PageResolver(requests: pipeline, callbackTimeout: timeout)

    let error = await #expect(throws: BrowserError.self) {
      try await withinTimeLimit { @MainActor in _ = try await resolver.resolve("/a") }
    }

    #expect(error?.localizedDescription == "JS callback outran 50ms")
    let navError = error.map { NavigationError.from($0) }
    #expect(navError?.code == .callbackError)
    #expect(navError?.message == "JS callback outran 50ms")
  }

  /// @canon spec-a-browse-or-search-callback-that-never-answers-fails-after-10-s
  @Test func aBrowseCallbackWhoseBridgePromiseNeverSettlesFailsWithCallbackError() async throws {
    pipeline.config.routes = [route("/a") { _ in .pending() }]
    let resolver = PageResolver(requests: pipeline, callbackTimeout: timeout)

    let error = await #expect(throws: BrowserError.self) {
      try await withinTimeLimit { @MainActor in _ = try await resolver.resolve("/a") }
    }

    #expect(error?.localizedDescription == "JS callback outran 50ms")
  }

  /// @canon spec-a-browse-or-search-callback-that-never-answers-fails-after-10-s
  @Test func aTabsBrowseCallbackThatNeverSettlesFailsWithCallbackError() async throws {
    pipeline.config.routes = [route(SimpleRouter.tabsRoutePath) { _ in .resolved(withResult: .third(.pending())) }]
    let resolver = PageResolver(requests: pipeline, callbackTimeout: timeout)

    let error = await #expect(throws: BrowserError.self) {
      try await withinTimeLimit { @MainActor in _ = try await resolver.tabs() }
    }

    #expect(error?.localizedDescription == "JS callback outran 50ms")
  }

  /// @canon spec-a-browse-or-search-callback-that-never-answers-fails-after-10-s
  @Test func aSearchCallbackThatNeverSettlesFailsWithCallbackError() async throws {
    pipeline.config.routes = [searchRoute { _ in .resolved(withResult: .pending()) }]
    let resolver = PageResolver(requests: pipeline, callbackTimeout: timeout)
    let params = SearchParams(query: "jazz", reference: .unknown)

    let error = await #expect(throws: BrowserError.self) {
      try await withinTimeLimit { @MainActor in _ = try await resolver.search(params) }
    }

    #expect(error?.localizedDescription == "JS callback outran 50ms")
    let navError = error.map { NavigationError.from($0) }
    #expect(navError?.code == .callbackError)
    #expect(navError?.message == "JS callback outran 50ms")
  }

  /// @canon spec-a-browse-or-search-callback-that-never-answers-fails-after-10-s
  @Test func aSearchCallbackWhoseBridgePromiseNeverSettlesFailsWithCallbackError() async throws {
    pipeline.config.routes = [searchRoute { _ in .pending() }]
    let resolver = PageResolver(requests: pipeline, callbackTimeout: timeout)
    let params = SearchParams(query: "jazz", reference: .unknown)

    let error = await #expect(throws: BrowserError.self) {
      try await withinTimeLimit { @MainActor in _ = try await resolver.search(params) }
    }

    #expect(error?.localizedDescription == "JS callback outran 50ms")
  }

  @Test func aLateBrowseCallbackAnswerAfterTimeoutIsDroppedAndNotCached() async throws {
    var calls = 0
    let stale = Promise<BrowseResult>()
    let manager = BrowserManager(callbackTimeout: timeout)
    manager.config.routes = [route("/a") { _ in
      calls += 1
      if calls == 1 { return .resolved(withResult: .third(stale)) }
      return .resolved(withResult: .third(.resolved(withResult: .first(ResolvedTrack(path: "/a", title: "Fresh")))))
    }]

    _ = await #expect(throws: BrowserError.self) {
      try await withinTimeLimit { @MainActor in _ = try await manager.resolve("/a") }
    }

    stale.resolve(withResult: .first(ResolvedTrack(path: "/a", title: "Stale")))
    try await Task.sleep(for: .milliseconds(20))

    let recovered = try await manager.resolve("/a")
    #expect(recovered.title == "Fresh")
    #expect(calls == 2)
  }

  @Test func aLateSearchCallbackAnswerAfterTimeoutIsDroppedAndNotCached() async throws {
    var calls = 0
    let stale = Promise<[Track]>()
    let manager = BrowserManager(callbackTimeout: timeout)
    manager.config.routes = [searchRoute { _ in
      calls += 1
      if calls == 1 { return .resolved(withResult: stale) }
      return .resolved(withResult: .resolved(withResult: [Track(src: "https://s/1.mp3", title: "Fresh")]))
    }]
    let params = SearchParams(query: "jazz", reference: .unknown)

    _ = await #expect(throws: BrowserError.self) {
      try await withinTimeLimit { @MainActor in _ = try await manager.search(params) }
    }

    stale.resolve(withResult: [Track(src: "https://s/stale.mp3", title: "Stale")])
    try await Task.sleep(for: .milliseconds(20))

    let recovered = try await manager.search(params)
    #expect(recovered.flattenedChildren?.map(\.title) == ["Fresh"])
    #expect(calls == 2)
  }

  /// @canon spec-siris-voice-search-callback-has-no-timeout-of-its-own
  @Test func sirisVoiceSearchCallbackDoesNotTimeOutBeforeItsIntentDeadline() async throws {
    let started = Flag()
    let manager = BrowserManager(callbackTimeout: timeout)
    manager.config.routes = [searchRoute { _ in
      started.set()
      return .resolved(withResult: .pending())
    }]
    let params = SearchParams(query: "jazz", reference: .unknown)

    let task = Task { @MainActor in
      try await manager.searchPlayable(params)
    }
    try await withinTimeLimit {
      while !started.isSet {
        await Task.yield()
      }
    }
    // Wait three times `callbackTimeout` (50 ms) to verify no callback timeout fires.
    try await Task.sleep(for: .milliseconds(150))
    task.cancel()

    await #expect(throws: CancellationError.self) {
      _ = try await withinTimeLimit { try await task.value }
    }
  }
}
