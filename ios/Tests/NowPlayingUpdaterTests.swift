@testable import AudioBrowserTestable
import Foundation
import MediaPlayer
import Testing

@Suite("NowPlayingUpdater")
@MainActor
struct NowPlayingUpdaterTests {
  private final class FakeNowPlayingInfoController: NowPlayingInfoPublishing {
    var info: [String: Any] = [:]
    var writes: [[String: Any?]] = []

    private func valueUnchanged(_ key: String, _ newValue: Any?) -> Bool {
      switch (info[key], newValue) {
      case (nil, nil): true
      case let (a as String, b as String): a == b
      case let (a as Bool, b as Bool): a == b
      case let (a as NSNumber, b as NSNumber): a == b
      default: false
      }
    }

    @discardableResult
    func set(_ fields: [String: Any?]) -> Bool {
      var changed = false
      for (key, value) in fields where !valueUnchanged(key, value) {
        info[key] = value
        changed = true
      }
      if changed { writes.append(fields) }
      return changed
    }

    func clear() {
      info = [:]
    }
  }

  private final class FakeNowPlayingSource: NowPlayingSource {
    var currentTrack: Track?
    var currentTime: Double = 0
    var playWhenReady: Bool = true
    var state: PlaybackState = .playing
    var isStalled: Bool = false
    var nitroPlaybackError: PlaybackError?
  }

  private final class FakeNetworkStatus: NetworkStatusProviding, @unchecked Sendable {
    var isOnline: Bool = true
  }

  private struct FormatterFailure: LocalizedError {
    var errorDescription: String? { "boom" }
  }

  private func drainMainActor() async {
    for _ in 0 ..< 5 {
      await Task.yield()
    }
    await Task { @MainActor in }.value
  }

  /// @canon spec-the-formatter-receives-the-playback-state-with-stall-and-error
  @Test func formatterParamsCarryPlaybackStateStallAndErrorSnapshot() async {
    let info = FakeNowPlayingInfoController()
    let source = FakeNowPlayingSource()
    let network = FakeNetworkStatus()
    let error = PlaybackError(kind: .offline, code: "network", message: "offline", statusCode: nil, retrying: true)
    source.currentTrack = Track(title: "Station")
    source.state = .buffering
    source.playWhenReady = false
    source.isStalled = true
    source.nitroPlaybackError = error

    var seen: [FormatNowPlayingParams] = []
    var pending: [Promise<NowPlayingUpdate>] = []
    let updater = NowPlayingUpdater(
      nowPlayingInfoController: info,
      networkStatus: network,
      enabled: true,
      artworkLoader: { _ in nil },
    ) { params in
      seen.append(params)
      let promise = Promise<NowPlayingUpdate>()
      pending.append(promise)
      return promise
    }
    updater.source = source

    updater.render()
    source.state = .playing
    source.isStalled = false
    source.nitroPlaybackError = nil

    #expect(seen.count == 1)
    #expect(seen.first?.playWhenReady == false)
    #expect(seen.first?.state == .buffering)
    #expect(seen.first?.stalled == .buffering)
    #expect(seen.first?.error == error)

    pending[0].resolve(withResult: NowPlayingUpdate(title: nil, artist: "Reconnecting…", album: nil))
    await drainMainActor()
    #expect(info.info[MPMediaItemPropertyArtist] as? String == "Reconnecting…")

    source.state = .buffering
    source.isStalled = true
    network.isOnline = false
    updater.render()
    source.isStalled = false
    #expect(seen.last?.stalled == .offline)
    pending[1].resolve(withResult: NowPlayingUpdate(title: nil, artist: nil, album: nil))
    await drainMainActor()

    source.state = .playing
    source.isStalled = false
    updater.render()
    #expect(seen.last?.state == .playing)
    #expect(seen.last?.stalled == nil)
    pending[2].resolve(withResult: NowPlayingUpdate(title: nil, artist: nil, album: nil))
    await drainMainActor()
  }

  /// @canon spec-an-empty-formatter-result-restores-the-tracks-own-lines
  @Test func emptyFormatterResultRestoresTrackAndOverrideLines() async {
    let info = FakeNowPlayingInfoController()
    let source = FakeNowPlayingSource()
    source.currentTrack = Track(src: "https://s/a.mp3", title: "Station", artist: "Place")

    var next = NowPlayingUpdate(title: nil, artist: "Song - Artist", album: nil)
    let updater = NowPlayingUpdater(
      nowPlayingInfoController: info,
      networkStatus: nil,
      enabled: true,
      artworkLoader: { _ in nil },
    ) { _ in
      .resolved(withResult: next)
    }
    updater.source = source

    var emitted: [String?] = []
    updater.onChanged = { emitted.append($0.artist) }

    updater.render()
    await drainMainActor()
    #expect(info.info[MPMediaItemPropertyArtist] as? String == "Song - Artist")
    #expect(updater.nowPlaying?.artist == "Song - Artist")

    next = NowPlayingUpdate(title: nil, artist: nil, album: nil)
    updater.render()
    await drainMainActor()

    #expect(info.info[MPMediaItemPropertyArtist] as? String == "Place")
    #expect(updater.nowPlaying?.artist == "Place")
    #expect(emitted.last == "Place")

    updater.setOverride(NowPlayingUpdate(title: nil, artist: "Show", album: nil))
    await drainMainActor()
    #expect(info.info[MPMediaItemPropertyArtist] as? String == "Show")
    #expect(updater.nowPlaying?.artist == "Show")
  }

  /// @canon spec-a-throwing-formatter-restores-the-tracks-own-lines
  @Test func rejectedFormatterPromiseRestoresDefaultLines() async {
    let info = FakeNowPlayingInfoController()
    let source = FakeNowPlayingSource()
    source.currentTrack = Track(src: "https://s/a.mp3", title: "Station", artist: "Place")

    var fail = false
    let updater = NowPlayingUpdater(
      nowPlayingInfoController: info,
      networkStatus: nil,
      enabled: true,
      artworkLoader: { _ in nil },
    ) { _ in
      if fail {
        return .rejected(withError: FormatterFailure())
      }
      return .resolved(withResult: NowPlayingUpdate(title: nil, artist: "Song - Artist", album: nil))
    }
    updater.source = source

    var emitted: [String?] = []
    updater.onChanged = { emitted.append($0.artist) }

    updater.render()
    await drainMainActor()
    #expect(info.info[MPMediaItemPropertyArtist] as? String == "Song - Artist")

    fail = true
    updater.render()
    await drainMainActor()

    #expect(info.info[MPMediaItemPropertyArtist] as? String == "Place")
    #expect(updater.nowPlaying?.artist == "Place")
    #expect(emitted.last == "Place")

    updater.setOverride(NowPlayingUpdate(title: nil, artist: "Show", album: nil))
    await drainMainActor()
    #expect(info.info[MPMediaItemPropertyArtist] as? String == "Show")
    #expect(updater.nowPlaying?.artist == "Show")
  }

  @Test func staleFormatterResultIsDroppedAfterANewerRender() async {
    let info = FakeNowPlayingInfoController()
    let source = FakeNowPlayingSource()
    source.currentTrack = Track(src: "https://s/a.mp3", title: "Station", artist: "Place")

    var invocations = 0
    let pending = Promise<NowPlayingUpdate>()
    let updater = NowPlayingUpdater(
      nowPlayingInfoController: info,
      networkStatus: nil,
      enabled: true,
      artworkLoader: { _ in nil },
    ) { _ in
      invocations += 1
      return pending
    }
    updater.source = source

    updater.render()
    updater.flash(NowPlayingUpdate(title: "Flash!", artist: nil, album: nil), durationMs: 60_000)
    pending.resolve(withResult: NowPlayingUpdate(title: "Stale", artist: nil, album: nil))
    await drainMainActor()

    #expect(info.info[MPMediaItemPropertyTitle] as? String == "Flash!")
    #expect(updater.nowPlaying?.title == "Flash!")

    updater.render()
    await drainMainActor()
    #expect(invocations == 1)
  }
}
