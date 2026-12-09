import Foundation
import Testing

@testable import AudioBrowserTestable

// Serialized: every test clears and writes the same UserDefaults suite.
@Suite("PlaybackPersistence", .serialized)
@MainActor
struct PlaybackPersistenceTests {
  private func freshDefaults() -> UserDefaults {
    let suite = "PlaybackPersistenceTests"
    let d = UserDefaults(suiteName: suite)!
    d.removePersistentDomain(forName: suite)
    return d
  }

  private func sampleTrack() -> JsonTrack {
    JsonTrack(
      id: "abc", path: nil, title: "Test FM", subtitle: nil, artwork: nil,
      artist: "City, Country", albumPath: nil, album: nil, description: nil,
      genre: nil, duration: nil, src: "/listen/abc/channel.mp3", request: nil,
      style: JsonStyle(display: "grid", artworkRendering: "stencil"),
      disabled: false, live: true, icyCharset: "windows-1251",
    )
  }

  private func state(positionMs: Double? = nil) -> PersistedPlaybackState {
    PersistedPlaybackState(
      track: sampleTrack(), positionMs: positionMs, repeatMode: "off", shuffleEnabled: false, playbackSpeed: 1.0,
      queueIndex: 0,
    )
  }

  @Test func roundTrip_preservesState() {
    let persistence = PlaybackPersistence(defaults: freshDefaults()) { state() }
    persistence.save()
    let loaded = persistence.load()
    #expect(loaded?.track.src == "/listen/abc/channel.mp3")
    #expect(loaded?.track.live == true)
    #expect(loaded?.positionMs == nil)
    #expect(loaded?.playbackSpeed == 1.0)
  }

  @Test func load_isNilBeforeAnySave() {
    #expect(PlaybackPersistence(defaults: freshDefaults()) { state() }.load() == nil)
  }

  @Test func nothingToResume_keepsThePreviousSave() {
    let defaults = freshDefaults()
    var current: PersistedPlaybackState? = state(positionMs: 5000)
    let persistence = PlaybackPersistence(defaults: defaults) { current }
    persistence.save()
    current = nil
    persistence.save()
    #expect(persistence.load()?.positionMs == 5000)
  }

  @Test func anActivePlayIntentSavesPeriodically_andOnceWhenItEnds() async throws {
    var positionMs = 0.0
    let persistence = PlaybackPersistence(defaults: freshDefaults(), saveInterval: .milliseconds(10)) {
      positionMs += 1000
      return state(positionMs: positionMs)
    }
    persistence.playIntentDidChange(active: true)
    try await Task.sleep(for: .milliseconds(100))
    #expect((persistence.load()?.positionMs ?? 0) >= 1000)

    persistence.playIntentDidChange(active: false)
    let stopped = try #require(persistence.load()?.positionMs)
    try await Task.sleep(for: .milliseconds(50))
    #expect(persistence.load()?.positionMs == stopped)
  }

  @Test func aSnapshotOfALiveStreamKeepsNoPosition() {
    let snapshot = PlaybackPersistence.snapshot(
      of: Track(src: "s", live: true), at: 0, state: .playing, position: 12,
      repeatMode: .off, shuffleEnabled: false, rate: 1,
    )
    #expect(snapshot.positionMs == nil)
  }

  @Test func aSnapshotOfAnEndedTrackResumesFromTheStart() {
    let ended = PlaybackPersistence.snapshot(
      of: Track(src: "s"), at: 0, state: .ended, position: 300, repeatMode: .off, shuffleEnabled: false, rate: 1,
    )
    let paused = PlaybackPersistence.snapshot(
      of: Track(src: "s"), at: 0, state: .paused, position: 12.5, repeatMode: .track, shuffleEnabled: true, rate: 1.5,
    )
    #expect(ended.positionMs == 0)
    #expect(paused.positionMs == 12500)
    #expect(paused.repeatMode == RepeatMode.track.stringValue)
    #expect(paused.shuffleEnabled)
    #expect(paused.playbackSpeed == 1.5)
  }

  @Test func aSnapshotKeepsTheCurrentIndex() {
    let queue = [Track(id: "a", src: "a"), Track(id: "b", src: "b"), Track(id: "c", src: "c")]
    let snapshot = PlaybackPersistence.snapshot(
      of: queue[1], at: 1, state: .paused, position: 0, repeatMode: .queue, shuffleEnabled: false, rate: 1,
    )
    #expect(snapshot.queueIndex == 1)
  }

  @Test func aSaveFromBeforeTheQueueWasKeptStillLoads() throws {
    let defaults = freshDefaults()
    var saved = try #require(JSONSerialization.jsonObject(with: JSONEncoder().encode(state())) as? [String: Any])
    saved["queueIndex"] = nil
    try defaults.set(JSONSerialization.data(withJSONObject: saved), forKey: "playbackState.v1")
    let loaded = try #require(PlaybackPersistence(defaults: defaults) { nil }.load())
    #expect(loaded.track.id == "abc")
    #expect(loaded.storedQueue == nil)
  }

  @Test func theQueueIsWrittenOnlyWhenItChanges() {
    let defaults = freshDefaults()
    let persistence = PlaybackPersistence(defaults: defaults) { state() }
    persistence.saveQueue([Track(id: "abc", src: "/listen/abc/channel.mp3")])
    let written = defaults.data(forKey: "playbackQueue.v1")

    persistence.save()
    persistence.save()

    #expect(written != nil)
    #expect(defaults.data(forKey: "playbackQueue.v1") == written)
    #expect(persistence.load()?.queue?.map(\.id) == ["abc"])
  }

  @Test func anEmptyQueueKeepsTheLastSavedQueue() {
    let defaults = freshDefaults()
    let persistence = PlaybackPersistence(defaults: defaults) { state() }
    persistence.save()
    persistence.saveQueue([Track(id: "abc", src: "/listen/abc/channel.mp3")])
    persistence.saveQueue([])
    #expect(persistence.load()?.queue?.map(\.id) == ["abc"])
  }

  @Test func aMalformedQueueLoadsAsNoneAndKeepsTheTrack() {
    let defaults = freshDefaults()
    let persistence = PlaybackPersistence(defaults: defaults) { state() }
    persistence.save()
    defaults.set(Data(#"[{"id": 7}]"#.utf8), forKey: "playbackQueue.v1")

    let loaded = persistence.load()

    #expect(loaded?.track.id == "abc")
    #expect(loaded?.queue == nil)
  }

  @Test func aClearForgetsTheSessionAndItsQueue() {
    let defaults = freshDefaults()
    let persistence = PlaybackPersistence(defaults: defaults) { state() }
    persistence.save()
    persistence.saveQueue([Track(id: "abc", src: "/listen/abc/channel.mp3")])

    PlaybackPersistence.clear(defaults: defaults)

    #expect(persistence.load() == nil)
    #expect(defaults.data(forKey: "playbackQueue.v1") == nil)
  }

  @Test func aDisabledPersistedTrackIsNoSessionToRestore() {
    let defaults = freshDefaults()
    var disabledTrack = sampleTrack()
    disabledTrack.disabled = true
    let disabled = PersistedPlaybackState(
      track: disabledTrack, positionMs: nil, repeatMode: "off", shuffleEnabled: false, playbackSpeed: 1.0,
      queueIndex: 0,
    )
    PlaybackPersistence(defaults: defaults) { disabled }.save()
    #expect(PlaybackPersistence(defaults: defaults) { nil }.loadSession() == nil)

    PlaybackPersistence(defaults: defaults) { state() }.save()
    #expect(PlaybackPersistence(defaults: defaults) { nil }.loadSession()?.track.id == "abc")
  }
}
