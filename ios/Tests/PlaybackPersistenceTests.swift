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

  @Test func roundTrip_preservesState() async {
    let persistence = PlaybackPersistence(defaults: freshDefaults()) { state() }
    persistence.save()
    let loaded = await persistence.load()
    #expect(loaded?.track.src == "/listen/abc/channel.mp3")
    #expect(loaded?.track.live == true)
    #expect(loaded?.positionMs == nil)
    #expect(loaded?.playbackSpeed == 1.0)
  }

  @Test func load_isNilBeforeAnySave() async {
    #expect(await PlaybackPersistence(defaults: freshDefaults()) { state() }.load() == nil)
  }

  @Test func nothingToResume_keepsThePreviousSave() async {
    let defaults = freshDefaults()
    var current: PersistedPlaybackState? = state(positionMs: 5000)
    let persistence = PlaybackPersistence(defaults: defaults) { current }
    persistence.save()
    current = nil
    persistence.save()
    #expect(await persistence.load()?.positionMs == 5000)
  }

  @Test func anActivePlayIntentSavesPeriodically_andOnceWhenItEnds() async throws {
    var positionMs = 0.0
    let persistence = PlaybackPersistence(defaults: freshDefaults(), saveInterval: .milliseconds(10)) {
      positionMs += 1000
      return state(positionMs: positionMs)
    }
    persistence.playIntentDidChange(active: true)
    try await Task.sleep(for: .milliseconds(100))
    #expect(await (persistence.load()?.positionMs ?? 0) >= 1000)

    persistence.playIntentDidChange(active: false)
    let stopped = try #require(await persistence.load()?.positionMs)
    try await Task.sleep(for: .milliseconds(50))
    #expect(await persistence.load()?.positionMs == stopped)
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

  @Test func aSaveFromBeforeTheQueueWasKeptStillLoads() async throws {
    let defaults = freshDefaults()
    var saved = try #require(JSONSerialization.jsonObject(with: JSONEncoder().encode(state())) as? [String: Any])
    saved["queueIndex"] = nil
    try defaults.set(JSONSerialization.data(withJSONObject: saved), forKey: "playbackState.v1")
    let loaded = try #require(await PlaybackPersistence(defaults: defaults) { nil }.load())
    #expect(loaded.track.id == "abc")
    #expect(loaded.storedQueue == nil)
  }

  @Test func theQueueIsWrittenOnlyWhenItChanges() async {
    let defaults = freshDefaults()
    let persistence = PlaybackPersistence(defaults: defaults) { state() }
    persistence.saveQueue([Track(id: "abc", src: "/listen/abc/channel.mp3")])
    _ = await persistence.load()
    let written = defaults.data(forKey: "playbackQueue.v1")

    persistence.save()
    persistence.save()

    #expect(written != nil)
    #expect(defaults.data(forKey: "playbackQueue.v1") == written)
    #expect(await persistence.load()?.queue?.map(\.id) == ["abc"])
  }

  @Test func anEmptyQueueKeepsTheLastSavedQueue() async {
    let defaults = freshDefaults()
    let persistence = PlaybackPersistence(defaults: defaults) { state() }
    persistence.save()
    persistence.saveQueue([Track(id: "abc", src: "/listen/abc/channel.mp3")])
    persistence.saveQueue([])
    #expect(await persistence.load()?.queue?.map(\.id) == ["abc"])
  }

  @Test func aMalformedQueueLoadsAsNoneAndKeepsTheTrack() async {
    let defaults = freshDefaults()
    let persistence = PlaybackPersistence(defaults: defaults) { state() }
    persistence.save()
    defaults.set(Data(#"[{"id": 7}]"#.utf8), forKey: "playbackQueue.v1")

    let loaded = await persistence.load()

    #expect(loaded?.track.id == "abc")
    #expect(loaded?.queue == nil)
  }

  @Test func aClearForgetsTheSessionAndItsQueue() async {
    let defaults = freshDefaults()
    let persistence = PlaybackPersistence(defaults: defaults) { state() }
    persistence.save()
    persistence.saveQueue([Track(id: "abc", src: "/listen/abc/channel.mp3")])

    PlaybackPersistence.clear(defaults: defaults)

    #expect(await persistence.load() == nil)
    #expect(defaults.data(forKey: "playbackQueue.v1") == nil)
  }

  @Test func aDisabledPersistedTrackIsNoSessionToRestore() async {
    let defaults = freshDefaults()
    var disabledTrack = sampleTrack()
    disabledTrack.disabled = true
    let disabled = PersistedPlaybackState(
      track: disabledTrack, positionMs: nil, repeatMode: "off", shuffleEnabled: false, playbackSpeed: 1.0,
      queueIndex: 0,
    )
    PlaybackPersistence(defaults: defaults) { disabled }.save()
    #expect(await PlaybackPersistence(defaults: defaults) { nil }.loadSession() == nil)

    PlaybackPersistence(defaults: defaults) { state() }.save()
    #expect(await PlaybackPersistence(defaults: defaults) { nil }.loadSession()?.track.id == "abc")
  }

  /// @canon spec-ios-artwork-and-persistence-yield-the-main-actor
  @Test func backgroundWritesKeepSnapshotsAndClearInCallOrder() async throws {
    let defaults = try #require(BackgroundDefaults(suiteName: UUID().uuidString))
    defer { defaults.writeGate.release() }
    var current = state(positionMs: 1000)
    let persistence = PlaybackPersistence(defaults: defaults) {
      MainActor.preconditionIsolated()
      return current
    }
    persistence.saveQueue([Track(id: "abc", src: "stream")])
    try await defaults.writeGate.waitUntilStarted()
    persistence.save()
    current = state(positionMs: 2000)
    persistence.save()
    defaults.writeGate.release()

    let loaded = try #require(await persistence.load())
    #expect(loaded.positionMs == 2000)
    #expect(loaded.queue?.map(\.id) == ["abc"])
    PlaybackPersistence.clear(defaults: defaults)
    #expect(await persistence.load() == nil)
    #expect(defaults.ranOnlyInBackground)
  }

  @Test func aClearBehindABlockedSaveCannotBeUndoneByThatSave() async throws {
    let defaults = try #require(BackgroundDefaults(suiteName: UUID().uuidString))
    defer { defaults.writeGate.release() }
    let persistence = PlaybackPersistence(defaults: defaults) { state() }
    persistence.save()
    try await defaults.writeGate.waitUntilStarted()
    let generation = PlaybackPersistence.clearGeneration
    PlaybackPersistence.clear(defaults: defaults)
    #expect(PlaybackPersistence.clearGeneration != generation)
    defaults.writeGate.release()
    #expect(await persistence.load() == nil)
    #expect(defaults.ranOnlyInBackground)
  }

  @Test(arguments: [true, false])
  func aSetterDuringTheSetupReadWins(intent: Bool) async throws {
    let defaults = try #require(BackgroundDefaults(suiteName: UUID().uuidString))
    defer { defaults.writeGate.release() }
    let persistence = PlaybackPersistence(defaults: defaults) { state() }
    persistence.save()
    try await defaults.writeGate.waitUntilStarted()
    let staged = StagedPlayerState(currentPlayer: { nil }, onRepeatModeChanged: { _ in }, onPlayWhenReadyChanged: { _ in })
    let preparation = PlaybackRestore.beginSetup(
      staged: staged, restore: true, repeatMode: nil, playWhenReady: !intent, persistence: persistence,
    )
    staged.setPlayWhenReady(intent)
    defaults.writeGate.release()
    await preparation.value
    #expect(staged.playWhenReady() == intent)
  }

  @Test func aClearThroughAnotherDefaultsInstanceInvalidatesTheRestore() async throws {
    let suite = UUID().uuidString
    let defaults = try #require(UserDefaults(suiteName: suite))
    let other = try #require(UserDefaults(suiteName: suite))
    let engine = MockPlayerEngine()
    let player = Player(engine: engine, audioSession: engine, persistenceDefaults: defaults)
    var track = sampleTrack()
    track.path = "/page"
    let saved = PersistedPlaybackState(track: track, positionMs: nil, repeatMode: "off", shuffleEnabled: false, playbackSpeed: 1, queueIndex: 0)
    let baseline = PlaybackRestore.Baseline.capture(from: player)
    await PlaybackRestore.run(player, session: saved, baseline: baseline, expand: { _, _, _ in
      PlaybackPersistence.clear(defaults: other)
      return .unavailable
    }, isCurrent: { true })
    #expect(player.tracks.isEmpty)
    #expect(await player.persistence.loadSession() == nil)
  }

  @Test func anOmittedOverlappingSetupIntentKeepsTheEarlierExplicitIntent() async throws {
    let persistence = PlaybackPersistence(defaults: freshDefaults()) { nil }
    let staged = StagedPlayerState(currentPlayer: { nil }, onRepeatModeChanged: { _ in }, onPlayWhenReadyChanged: { _ in })
    let first = PlaybackRestore.beginSetup(
      staged: staged, restore: true, repeatMode: nil, playWhenReady: true, persistence: persistence,
    )
    let second = PlaybackRestore.beginSetup(
      staged: staged, restore: true, repeatMode: nil, playWhenReady: nil, persistence: persistence,
    )
    await first.value
    await second.value
    #expect(staged.playWhenReady())
  }

  @Test func setupAppliesStagedOptionsWithoutWaitingForPersistence() async throws {
    let defaults = try #require(BackgroundDefaults(suiteName: UUID().uuidString))
    defer { defaults.writeGate.release() }
    let persistence = PlaybackPersistence(defaults: defaults) { state() }
    persistence.save()
    try await defaults.writeGate.waitUntilStarted()
    let engine = MockPlayerEngine()
    let player = Player(engine: engine, audioSession: engine, persistenceDefaults: defaults)
    let staged = StagedPlayerState(currentPlayer: { player }, onRepeatModeChanged: { _ in }, onPlayWhenReadyChanged: { _ in })
    staged.setupStarted(repeatMode: .track, playWhenReady: false)
    let restore = PlaybackRestore.finishSetup(staged: staged, player: player, restore: false,
                                              expand: { _, _, _ in .unavailable }, isCurrent: { true })
    #expect(restore == nil)
    #expect(player.repeatMode == .track)
    try player.setQueue([Track(id: "picked", src: "stream")], playWhenReady: true)
    #expect(player.playWhenReady)
    defaults.writeGate.release()
    #expect(await persistence.loadSession() != nil)
    #expect(player.playWhenReady)
  }
}
