@testable import AudioBrowserTestable
import Foundation
import Testing

/// Answers every request with `[]`, recording its URL.
private final class RecordingProtocol: URLProtocol {
  nonisolated(unsafe) static var urls: [String] = []

  override class func canInit(with _: URLRequest) -> Bool {
    true
  }

  override class func canonicalRequest(for request: URLRequest) -> URLRequest {
    request
  }

  override func startLoading() {
    let url = request.url!
    Self.urls.append(url.absoluteString)
    let response = HTTPURLResponse(url: url, statusCode: 200, httpVersion: "HTTP/1.1", headerFields: nil)!
    client?.urlProtocol(self, didReceive: response, cacheStoragePolicy: .notAllowed)
    client?.urlProtocol(self, didLoad: Data("[]".utf8))
    client?.urlProtocolDidFinishLoading(self)
  }

  override func stopLoading() {}
}

@MainActor
@Suite("RequestPipeline's request and browse layers", .serialized)
struct RequestPipelineLayerTests {
  struct JSError: LocalizedError {
    let errorDescription: String?
    init(_ message: String) { errorDescription = message }
  }

  private static func resolving(_ layer: TransformableRequestConfig) -> () -> Promise<Promise<TransformableRequestConfig>> {
    { .resolved(withResult: .resolved(withResult: layer)) }
  }

  private static func rejecting(_ message: String) -> () -> Promise<Promise<TransformableRequestConfig>> {
    { .resolved(withResult: .rejected(withError: JSError(message))) }
  }

  private static func pending() -> () -> Promise<Promise<TransformableRequestConfig>> {
    { .resolved(withResult: .pending()) }
  }

  private let pipeline: RequestPipeline

  init() {
    let configuration = URLSessionConfiguration.ephemeral
    configuration.protocolClasses = [RecordingProtocol.self]
    RecordingProtocol.urls = []
    pipeline = RequestPipeline(httpClient: HttpClient(session: URLSession(configuration: configuration)))
    var config = BrowserConfig()
    config.requestResolver = Self.resolving(TransformableRequestConfig(baseUrl: "https://api.example.com"))
    config.browseResolver = Self.rejecting("browse failed")
    pipeline.config = config
  }

  private func callbackErrorMessage(_ body: () async throws -> some Any) async -> String? {
    do {
      _ = try await body()
      Issue.record("returned")
    } catch let BrowserError.callbackError(message) {
      return message
    } catch {
      Issue.record("threw \(error)")
    }
    return nil
  }

  /// @canon spec-a-throwing-browse-resolver-leaves-the-request-layer-to-media-and-search
  @Test func aThrowingBrowseResolverLeavesTheRequestLayerToARelativeMediaSrc() async {
    let resolved = await pipeline.resolveMediaUrl("/stream/1", track: Track(src: "/stream/1", title: "One"))

    #expect(resolved.url == "https://api.example.com/stream/1")
  }

  /// @canon spec-a-throwing-browse-resolver-leaves-the-request-layer-to-media-and-search
  @Test func aThrowingBrowseResolverLeavesTheRequestLayerToArtwork() async {
    pipeline.config.artwork = ArtworkRequestConfig()
    let track = Track(artwork: .first("/art/1.png"), title: "One")

    let source = await pipeline.resolveArtworkUrl(track: track, perRouteConfig: nil)

    #expect(source?.uri == "https://api.example.com/art/1.png")
  }

  /// @canon spec-a-throwing-browse-resolver-leaves-the-request-layer-to-media-and-search
  @Test func aThrowingBrowseResolverLeavesTheRequestLayerToSearch() async throws {
    let params = SearchParams(query: "jazz", reference: .unknown)

    _ = try await pipeline.fetchSearch(TransformableRequestConfig(path: "/search"), params: params)

    #expect(RecordingProtocol.urls.first?.hasPrefix("https://api.example.com/search") == true)
  }

  /// @canon spec-a-browse-resolver-that-never-answers-does-not-hold-media-and-search
  @Test func aSilentBrowseResolverDoesNotHoldARelativeMediaSrc() async throws {
    pipeline.config.browseResolver = Self.pending()
    let pipeline = pipeline

    let url = try await withinTimeLimit(.seconds(1)) { @MainActor in
      await pipeline.resolveMediaUrl("/stream/1", track: Track(src: "/stream/1", title: "One")).url
    }

    #expect(url == "https://api.example.com/stream/1")
  }

  /// @canon spec-a-browse-resolver-that-never-answers-does-not-hold-media-and-search
  @Test func aSilentBrowseResolverDoesNotHoldNowPlayingArtwork() async throws {
    pipeline.config.browseResolver = Self.pending()
    pipeline.config.nowPlayingArtwork = ArtworkRequestConfig()
    let pipeline = pipeline

    let uri = try await withinTimeLimit(.seconds(1)) { @MainActor in
      await pipeline.resolveNowPlayingArtwork(
        track: Track(artwork: .first("/art/1.png"), title: "One"),
        imageContext: nil,
      )?.uri
    }

    #expect(uri == "https://api.example.com/art/1.png")
  }

  /// @canon spec-a-browse-resolver-that-never-answers-does-not-hold-media-and-search
  @Test func aSilentBrowseResolverDoesNotHoldSearch() async throws {
    pipeline.config.browseResolver = Self.pending()
    let pipeline = pipeline

    try await withinTimeLimit(.seconds(1)) { @MainActor in
      _ = try await pipeline.fetchSearch(
        TransformableRequestConfig(path: "/search"),
        params: SearchParams(query: "jazz", reference: .unknown),
      )
    }

    #expect(RecordingProtocol.urls.first?.hasPrefix("https://api.example.com/search") == true)
  }

  /// @canon spec-a-throwing-layer-resolver-fails-the-browse-with-callback-error
  @Test func aThrowingBrowseResolverStillFailsABrowse() async {
    let message = await callbackErrorMessage { try await pipeline.fetchPage(nil, path: "/a", params: [:]) }

    #expect(message == "browse failed")
  }

  /// @canon spec-a-throwing-layer-resolver-fails-the-browse-with-callback-error
  @Test func theRequestResolversErrorWinsWhenBothFail() async {
    pipeline.config.requestResolver = Self.rejecting("request failed")

    let message = await callbackErrorMessage { try await pipeline.fetchPage(nil, path: "/a", params: [:]) }

    #expect(message == "request failed")
  }
}
