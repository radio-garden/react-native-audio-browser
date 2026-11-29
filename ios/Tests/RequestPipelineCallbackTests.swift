@testable import AudioBrowserTestable
import Foundation
import Testing

@MainActor
@Suite("RequestPipeline's config callbacks")
struct RequestPipelineCallbackTests {
  private let pipeline = RequestPipeline(callbackTimeout: .milliseconds(50))

  init() {
    pipeline.config.request = TransformableRequestConfig(baseUrl: "https://api.example.com")
  }

  private func mediaUrl() async throws -> String {
    let pipeline = pipeline
    return try await withinTimeLimit { @MainActor in
      await pipeline.resolveMediaUrl("/stream/1", track: Track(src: "/stream/1", title: "One")).url
    }
  }

  // MARK: - Never settling

  /// @canon spec-a-transform-or-resolve-that-never-answers-falls-back-after-10-s
  @Test func aMediaTransformThatNeverSettlesFallsBackToTheRequestLayer() async throws {
    pipeline.config.media = MediaRequestConfig(transform: { _, _ in .resolved(withResult: .pending()) })

    #expect(try await mediaUrl() == "https://api.example.com/stream/1")
  }

  /// @canon spec-a-transform-or-resolve-that-never-answers-falls-back-after-10-s
  @Test func aSyncMediaTransformThatNeverSettlesFallsBackToTheRequestLayer() async throws {
    pipeline.config.media = MediaRequestConfig(transformSync: { _, _ in .pending() })

    #expect(try await mediaUrl() == "https://api.example.com/stream/1")
  }

  /// @canon spec-a-transform-or-resolve-that-never-answers-falls-back-after-10-s
  @Test func aMediaResolveThatNeverSettlesFallsBackToTheLayeredConfig() async throws {
    pipeline.config.media = MediaRequestConfig(resolve: { _ in .resolved(withResult: .pending()) })

    #expect(try await mediaUrl() == "https://api.example.com/stream/1")
  }

  /// @canon spec-a-transform-or-resolve-that-never-answers-falls-back-after-10-s
  @Test func aBrowseTransformThatNeverSettlesFailsTheBrowse() async throws {
    pipeline.config.browse = TransformableRequestConfig(transform: { _, _ in .resolved(withResult: .pending()) })
    let pipeline = pipeline

    let error = await #expect(throws: BrowserError.self) {
      try await withinTimeLimit { @MainActor in _ = try await pipeline.fetchPage(nil, path: "/a", params: [:]) }
    }

    #expect(error?.localizedDescription == "JS callback outran 50ms")
  }

  /// @canon spec-a-throwing-browse-transform-fails-the-browse-with-callback-error
  @Test func aThrowingBrowseTransformFailsTheBrowse() async {
    struct Rejected: LocalizedError {
      var errorDescription: String? { "token expired" }
    }
    pipeline.config.browse = TransformableRequestConfig(transform: { _, _ in .resolved(withResult: .rejected(withError: Rejected())) })

    let error = await #expect(throws: BrowserError.self) {
      _ = try await pipeline.fetchPage(nil, path: "/a", params: [:])
    }

    #expect(error?.localizedDescription == "token expired")
  }

  /// @canon spec-a-transform-or-resolve-that-never-answers-falls-back-after-10-s
  @Test func aSearchTransformThatNeverSettlesFailsTheSearch() async throws {
    let pipeline = pipeline
    let search = TransformableRequestConfig(transform: { _, _ in .resolved(withResult: .pending()) }, path: "/search")

    let error = await #expect(throws: BrowserError.self) {
      try await withinTimeLimit { @MainActor in
        _ = try await pipeline.fetchSearch(search, params: SearchParams(query: "jazz", reference: .unknown))
      }
    }

    #expect(error?.localizedDescription == "JS callback outran 50ms")
  }

  /// @canon spec-a-transform-or-resolve-that-never-answers-falls-back-after-10-s
  @Test func anArtworkTransformThatNeverSettlesLeavesNoArtwork() async throws {
    let pipeline = pipeline
    pipeline.config.artwork = ArtworkRequestConfig(transform: { _ in .resolved(withResult: .pending()) })

    let uri = try await withinTimeLimit { @MainActor in
      await pipeline.resolveArtworkUrl(track: Track(artwork: .first("/art/1.png"), title: "One"), perRouteConfig: nil)?.uri
    }

    #expect(uri == nil)
  }

  /// @canon spec-a-layer-resolver-that-never-answers-fails-its-request-after-10-s
  @Test func aRequestResolverThatNeverSettlesFailsTheBrowse() async throws {
    pipeline.config.requestResolver = { .resolved(withResult: .pending()) }
    let pipeline = pipeline

    let error = await #expect(throws: BrowserError.self) {
      try await withinTimeLimit { @MainActor in _ = try await pipeline.fetchPage(nil, path: "/a", params: [:]) }
    }

    #expect(error?.localizedDescription == "JS callback outran 50ms")
  }

  /// @canon spec-a-layer-resolver-that-never-answers-fails-its-request-after-10-s
  @Test func aBrowseResolverThatNeverSettlesFailsTheBrowse() async throws {
    pipeline.config.browseResolver = { .resolved(withResult: .pending()) }
    let pipeline = pipeline

    let error = await #expect(throws: BrowserError.self) {
      try await withinTimeLimit { @MainActor in _ = try await pipeline.fetchPage(nil, path: "/a", params: [:]) }
    }

    #expect(error?.localizedDescription == "JS callback outran 50ms")
  }

  /// @canon spec-a-layer-resolver-that-never-answers-fails-its-request-after-10-s
  @Test func aRequestResolverThatNeverSettlesLeavesMediaToTheMediaLayer() async throws {
    let pipeline = pipeline
    pipeline.config.requestResolver = { .resolved(withResult: .pending()) }
    pipeline.config.media = MediaRequestConfig(headers: ["X-Media": "1"])

    let resolved = try await withinTimeLimit { @MainActor in
      await pipeline.resolveMediaUrl("/stream/1", track: Track(src: "/stream/1", title: "One"))
    }

    #expect(resolved.url == "/stream/1")
    #expect(resolved.headers == ["X-Media": "1"])
  }

  /// @canon spec-a-layer-resolver-that-never-answers-fails-its-request-after-10-s
  @Test func aTimedOutLayerResolverIsNotKeptSoTheNextRequestRetries() async throws {
    let pipeline = pipeline
    var calls = 0
    pipeline.config.requestResolver = {
      calls += 1
      if calls == 1 { return .resolved(withResult: .pending()) }
      return .resolved(withResult: .resolved(withResult: TransformableRequestConfig(baseUrl: "https://recovered.example.com")))
    }

    let error = await #expect(throws: BrowserError.self) {
      try await withinTimeLimit { @MainActor in _ = try await pipeline.resolvedRequestLayer() }
    }

    #expect(error?.localizedDescription == "JS callback outran 50ms")
    let recovered = try await pipeline.resolvedRequestLayer()
    #expect(recovered?.baseUrl == "https://recovered.example.com")
    #expect(calls == 2)
  }

  // MARK: - A failing request layer

  @Test func artworkKeepsTheArtworkConfigWhenTheRequestLayerThrows() async throws {
    struct Rejected: Error {}
    pipeline.config.request = TransformableRequestConfig(transform: { _, _ in .resolved(withResult: .rejected(withError: Rejected())) })
    pipeline.config.artwork = ArtworkRequestConfig(baseUrl: "https://img.example.com")

    let source = await pipeline.resolveArtworkUrl(track: Track(artwork: .first("/art/1.png"), title: "One"), perRouteConfig: nil)

    #expect(source?.uri == "https://img.example.com/art/1.png")
  }

  @Test func artworkKeepsTheArtworkConfigWhenTheRequestLayerNeverSettles() async throws {
    let pipeline = pipeline
    pipeline.config.request = TransformableRequestConfig(transform: { _, _ in .resolved(withResult: .pending()) })
    pipeline.config.artwork = ArtworkRequestConfig(baseUrl: "https://img.example.com")

    let uri = try await withinTimeLimit { @MainActor in
      await pipeline.resolveArtworkUrl(track: Track(artwork: .first("/art/1.png"), title: "One"), perRouteConfig: nil)?.uri
    }

    #expect(uri == "https://img.example.com/art/1.png")
  }

  /// @canon spec-a-throwing-request-layer-leaves-the-artwork-layer
  @Test func artworkKeepsTheArtworkConfigWhenTheRequestResolverThrows() async {
    struct Rejected: Error {}
    pipeline.config.requestResolver = { .resolved(withResult: .rejected(withError: Rejected())) }
    pipeline.config.artwork = ArtworkRequestConfig(baseUrl: "https://img.example.com")

    let source = await pipeline.resolveArtworkUrl(track: Track(artwork: .first("/art/1.png"), title: "One"), perRouteConfig: nil)

    #expect(source?.uri == "https://img.example.com/art/1.png")
  }

  // MARK: - Cancellation

  /// @canon spec-a-cancelled-media-resolve-stays-a-cancellation
  @Test func aLoadCancelledDuringMediaResolveSkipsTheLayers() async throws {
    let pipeline = RequestPipeline()
    pipeline.config.request = TransformableRequestConfig(baseUrl: "https://api.example.com")
    let resolving = Flag()
    pipeline.config.media = MediaRequestConfig(resolve: { _ in
      resolving.set()
      return .resolved(withResult: .pending())
    })
    let load = Task { await pipeline.resolveMediaUrl("/stream/1", track: Track(src: "/stream/1", title: "One")).url }
    try await withinTimeLimit {
      while !resolving.isSet {
        await Task.yield()
      }
    }

    load.cancel()

    #expect(try await withinTimeLimit { await load.value } == "/stream/1")
  }
}
