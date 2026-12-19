import AVFoundation
import Testing

@testable import AudioBrowserTestable

// MARK: - Test Spy

@MainActor
private final class MediaLoaderSpy {
  var preparedItems: [AVPlayerItem] = []
  var unplayableCount = 0
  var retryableErrors: [Error] = []
  var playbackErrors: [TrackPlayerError.PlaybackError] = []

  func record(_ event: MediaLoader.Event) {
    switch event {
    case let .prepared(item): preparedItems.append(item)
    case .unplayable: unplayableCount += 1
    case let .failed(error): retryableErrors.append(error)
    case let .invalidSource(url): playbackErrors.append(.invalidSourceUrl(url))
    case .commonMetadata, .chapterMetadata, .timedMetadata: break
    }
  }
}

/// Returns once the resolved URL is handed to the asset load, not once the asset has loaded.
@MainActor
private func load(_ loader: MediaLoader, _ src: String) async {
  loader.resolveAndLoad(src: src)
  await loader.mediaResolverTask?.value
}

@MainActor
private func makeLoader(
  resolveUrl: @escaping (String, Track?) async -> MediaResolvedUrl = { src, _ in
    MediaResolvedUrl(url: src, headers: nil, userAgent: nil)
  },
) -> (MediaLoader, MediaLoaderSpy) {
  let loader = MediaLoader(resolveUrl: resolveUrl)
  let spy = MediaLoaderSpy()
  loader.onEvent = { spy.record($0) }
  return (loader, spy)
}

// MARK: - Initial State

@Suite("initial state")
@MainActor
struct MediaLoaderInitialStateTests {
  @Test func assetIsNil() {
    let (loader, _) = makeLoader()
    #expect(loader.asset == nil)
  }

  @Test func bufferDurationIsZero() {
    let (loader, _) = makeLoader()
    #expect(loader.bufferDurationMs == 0)
  }
}

// MARK: - resolveAndLoad

@Suite("resolveAndLoad")
@MainActor
struct ResolveAndLoadTests {
  @Test func invalidUrl_callsDelegateWithError() async {
    let (loader, spy) = makeLoader()
    await load(loader, "")
    #expect(spy.playbackErrors.count == 1)
    if case let .invalidSourceUrl(url) = spy.playbackErrors.first {
      #expect(url == "")
    } else {
      Issue.record("expected .invalidSourceUrl, got \(String(describing: spy.playbackErrors.first))")
    }
  }

  @Test func validHttpUrl_createsAsset() async {
    let (loader, _) = makeLoader()
    await load(loader, "https://example.com/audio.mp3")
    #expect(loader.asset != nil)
    #expect(loader.asset?.url.absoluteString == "https://example.com/audio.mp3")
  }

  @Test func fileUrl_convertsCorrectly() async {
    let (loader, _) = makeLoader()
    await load(loader, "file:///tmp/audio.mp3")
    #expect(loader.asset != nil)
    #expect(loader.asset?.url.isFileURL == true)
    #expect(loader.asset?.url.path == "/tmp/audio.mp3")
  }

  @Test func withResolver_callsResolver() async {
    var resolverCalled = false
    let (loader, _) = makeLoader { src, _ in
      resolverCalled = true
      return MediaResolvedUrl(url: src, headers: nil, userAgent: nil)
    }
    loader.resolveAndLoad(src: "https://example.com/audio.mp3")

    await loader.mediaResolverTask?.value

    #expect(resolverCalled == true)
  }

  @Test func withResolver_returningInvalidUrl_callsErrorDelegate() async {
    let (loader, spy) = makeLoader { _, _ in
      MediaResolvedUrl(url: "", headers: nil, userAgent: nil)
    }
    loader.resolveAndLoad(src: "https://example.com/audio.mp3")

    await loader.mediaResolverTask?.value

    #expect(spy.playbackErrors.count == 1)
    if case let .invalidSourceUrl(url) = spy.playbackErrors.first {
      #expect(url == "")
    } else {
      Issue.record("expected .invalidSourceUrl")
    }
  }

  @Test func cancelsPreviousResolverTask() async {
    var callCount = 0
    let (loader, _) = makeLoader { src, _ in
      callCount += 1
      try? await Task.sleep(for: .milliseconds(100))
      return MediaResolvedUrl(url: src, headers: nil, userAgent: nil)
    }

    loader.resolveAndLoad(src: "https://example.com/first.mp3")
    loader.resolveAndLoad(src: "https://example.com/second.mp3")

    await loader.mediaResolverTask?.value

    // Both calls run before either task starts, so the first is cancelled before its resolver.
    #expect(callCount == 1)
    #expect(loader.asset?.url.absoluteString == "https://example.com/second.mp3")
  }
}

// MARK: - cancelAll

@Suite("cancelAll")
@MainActor
struct CancelAllTests {
  @Test func preventsDelegateCallbacksAfterResolveAndLoad() async {
    let (loader, spy) = makeLoader { src, _ in
      try? await Task.sleep(for: .milliseconds(50))
      return MediaResolvedUrl(url: src, headers: nil, userAgent: nil)
    }
    loader.resolveAndLoad(src: "https://example.com/audio.mp3")
    // cancelAll() drops the handle, so take it first to await where the callback would fire.
    let resolve = loader.mediaResolverTask
    loader.cancelAll()
    await resolve?.value

    #expect(spy.preparedItems.isEmpty)
    #expect(spy.playbackErrors.isEmpty)
  }
}

// MARK: - clearAsset

@Suite("clearAsset")
@MainActor
struct ClearAssetTests {
  @Test func nilsOutAsset() async {
    let (loader, _) = makeLoader()
    await load(loader, "https://example.com/audio.mp3")
    #expect(loader.asset != nil)
    loader.clearAsset()
    #expect(loader.asset == nil)
  }

  @Test func noopWhenAssetIsNil() {
    let (loader, _) = makeLoader()
    loader.clearAsset()
    #expect(loader.asset == nil)
  }
}

// MARK: - Async loading

@Suite("async loading")
@MainActor
struct AsyncLoadingTests {
  @Test func nonExistentLocalFile_eventuallyCallsRetryableError() async {
    let (loader, spy) = makeLoader()
    await load(loader, "file:///nonexistent/path.mp3")

    for _ in 0 ..< 50 {
      if !spy.retryableErrors.isEmpty || !spy.playbackErrors.isEmpty || !spy.preparedItems.isEmpty {
        break
      }
      try? await Task.sleep(for: .milliseconds(100))
    }

    let hasError = !spy.retryableErrors.isEmpty || spy.unplayableCount > 0
    #expect(hasError, "expected a retryable error or unplayable callback for non-existent file")
  }

  @Test(arguments: [(0.0, 0.0, 1.0), (500, 0.5, 0.5), (5000, 5, 1)])
  func aShortStartBufferIsOneSecond_orTheConfiguredOneWhenShorter(
    configuredMs: Double, expected: Double, expectedShort: Double,
  ) async throws {
    let url = try makeSilentAudioFile()
    defer { try? FileManager.default.removeItem(at: url) }
    var buffers: [Double] = []
    for shortStartBuffer in [false, true] {
      let (loader, spy) = makeLoader()
      loader.bufferDurationMs = configuredMs
      loader.resolveAndLoad(src: url.absoluteString, shortStartBuffer: shortStartBuffer)
      let deadline = ContinuousClock.now + .seconds(5)
      while spy.preparedItems.isEmpty, ContinuousClock.now < deadline {
        try await Task.sleep(for: .milliseconds(10))
      }
      let item = try #require(spy.preparedItems.first)
      buffers.append(item.preferredForwardBufferDuration)
    }
    #expect(buffers == [expected, expectedShort])
  }
}
