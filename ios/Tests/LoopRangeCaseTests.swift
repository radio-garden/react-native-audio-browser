@testable import AudioBrowserTestable
import Foundation
import Testing

private struct LoopRangeCase: Decodable {
  let name: String
  let platforms: [String]?
  let steps: [LoopRangeStep]
  let track: TrackSetup?
  let hasTrack: Bool
  let durationKnown: Bool
  struct TrackSetup: Decodable { let live: Bool? }
  enum CodingKeys: String, CodingKey { case name, platforms, steps, track, durationKnown }
  init(from decoder: Decoder) throws {
    let c = try decoder.container(keyedBy: CodingKeys.self)
    name = try c.decode(String.self, forKey: .name)
    platforms = try c.decodeIfPresent([String].self, forKey: .platforms)
    // A different platform may have actions this runner cannot decode.
    steps = platforms == nil || platforms!.contains("ios")
      ? try c.decode([LoopRangeStep].self, forKey: .steps) : []
    track = try c.decodeIfPresent(TrackSetup.self, forKey: .track)
    hasTrack = !c.contains(.track) || track != nil
    durationKnown = try c.decodeIfPresent(Bool.self, forKey: .durationKnown) ?? true
  }
}

private struct LoopRangeStep: Decodable {
  enum Action: String, Decodable { case set, clear, seek, seekBy, remoteSeek, play, advance, advanceToLoop, prepare, `repeat`, sleepAfter, sleepAtTrackEnd, advanceToPause, queue, next, previous, skip, loadTrack, endTrack, restore, favorite }
  struct Range: Decodable {
    let start: Double
    let end: Double
    var value: LoopRange { LoopRange(start: start, end: end) }
  }

  struct Expected: Decodable {
    let range: Range?
    let checksRange: Bool
    let position: Double?
    let positionAtLeast: Double?
    let positionAtMost: Double?
    let changes: Int?
    let cleared: Bool?
    let error: String?
    let activeTrack: String?
    let checksActiveTrack: Bool
    let playWhenReady: Bool?
    let sleepTimer: String?
    let checksSleepTimer: Bool
    let sleepChanges: Int?
    let repeatMode: String?

    enum CodingKeys: String, CodingKey { case range, position, positionAtLeast, positionAtMost, changes, cleared, error, activeTrack, playWhenReady, sleepTimer, sleepChanges, repeatMode }

    init(from decoder: Decoder) throws {
      try rejectUnknownKeys(decoder, allowed: ["range", "position", "positionAtLeast", "positionAtMost", "changes", "cleared", "error", "activeTrack", "playWhenReady", "sleepTimer", "sleepChanges", "repeatMode"])
      let c = try decoder.container(keyedBy: CodingKeys.self)
      repeatMode = try c.decodeIfPresent(String.self, forKey: .repeatMode)
      playWhenReady = try c.decodeIfPresent(Bool.self, forKey: .playWhenReady)
      checksSleepTimer = c.contains(.sleepTimer)
      sleepTimer = try c.decodeIfPresent(String.self, forKey: .sleepTimer)
      sleepChanges = try c.decodeIfPresent(Int.self, forKey: .sleepChanges)
      checksRange = c.contains(.range)
      range = try c.decodeIfPresent(Range.self, forKey: .range)
      position = try c.decodeIfPresent(Double.self, forKey: .position)
      positionAtLeast = try c.decodeIfPresent(Double.self, forKey: .positionAtLeast)
      positionAtMost = try c.decodeIfPresent(Double.self, forKey: .positionAtMost)
      changes = try c.decodeIfPresent(Int.self, forKey: .changes)
      cleared = try c.decodeIfPresent(Bool.self, forKey: .cleared)
      error = try c.decodeIfPresent(String.self, forKey: .error)
      checksActiveTrack = c.contains(.activeTrack)
      activeTrack = try c.decodeIfPresent(String.self, forKey: .activeTrack)
    }
  }

  let action: Action
  let range: Range?
  let position: Double?
  let offset: Double?
  let seconds: Double?
  let tracks: [String]?
  let index: Int?
  let trackId: String?
  let mode: String?
  let expect: Expected?

  enum CodingKeys: String, CodingKey { case action, range, position, offset, seconds, expect, tracks, index, trackId, mode }

  init(from decoder: Decoder) throws {
    try rejectUnknownKeys(decoder, allowed: ["action", "range", "position", "offset", "seconds", "expect", "tracks", "index", "trackId", "mode"])
    let c = try decoder.container(keyedBy: CodingKeys.self)
    action = try c.decode(Action.self, forKey: .action)
    range = try c.decodeIfPresent(Range.self, forKey: .range)
    position = try c.decodeIfPresent(Double.self, forKey: .position)
    offset = try c.decodeIfPresent(Double.self, forKey: .offset)
    seconds = try c.decodeIfPresent(Double.self, forKey: .seconds)
    tracks = try c.decodeIfPresent([String].self, forKey: .tracks)
    index = try c.decodeIfPresent(Int.self, forKey: .index)
    mode = try c.decodeIfPresent(String.self, forKey: .mode)
    trackId = try c.decodeIfPresent(String.self, forKey: .trackId)
    expect = try c.decodeIfPresent(Expected.self, forKey: .expect)
  }
}

private struct LoopRangeKey: CodingKey {
  let stringValue: String
  let intValue: Int? = nil
  init(stringValue: String) { self.stringValue = stringValue }
  init?(intValue _: Int) { nil }
}

private func rejectUnknownKeys(_ decoder: Decoder, allowed: Set<String>) throws {
  let c = try decoder.container(keyedBy: LoopRangeKey.self)
  for key in c.allKeys where !allowed.contains(key.stringValue) {
    throw DecodingError.dataCorruptedError(forKey: key, in: c, debugDescription: "Unknown Loop Range case field")
  }
}

private func loopRangeCases() throws -> [LoopRangeCase] {
  struct File: Decodable { let cases: [LoopRangeCase] }
  let root = URL(fileURLWithPath: #filePath).deletingLastPathComponent().deletingLastPathComponent()
    .deletingLastPathComponent()
  let data = try Data(contentsOf: root.appendingPathComponent("spec/loop-range-cases.json"))
  return try JSONDecoder().decode(File.self, from: data).cases.filter {
    $0.platforms == nil || $0.platforms!.contains("ios")
  }
}

@Suite("Player - Loop Range conformance")
@MainActor
struct LoopRangeCaseTests {
  /// @canon-cases spec/loop-range-cases.json
  @Test func sharedPlayerCases() throws {
    for testCase in try loopRangeCases() {
      let engine = MockPlayerEngine()
      engine.onSeek = { [weak engine] in engine?.currentTime = $0 }
      let player = makePlayer(engine: engine)
      let callbacks = MockPlayerCallbacks()
      player.callbacks = callbacks
      if testCase.hasTrack {
        try player.setQueue([Track(id: "a", src: "https://example.com/a.mp3", live: testCase.track?.live)], playWhenReady: false)
      }
      engine.duration = testCase.durationKnown ? 30 : 0
      engine.emit(.itemPrepared(likelyToKeepUp: true))
      func track(_ id: String) -> Track { Track(id: id, src: "https://example.com/\(id).mp3") }
      for step in testCase.steps {
        var cleared: Bool?
        var caughtError: Error?
        do {
          switch step.action {
          case .sleepAfter: try player.sleepTimerManager.set(seconds: #require(step.seconds))
          case .repeat:
            let mode = try #require(step.mode)
            player.repeatMode = try #require(RepeatMode(fromString: mode))
          case .sleepAtTrackEnd: player.sleepTimerManager.setToEndOfTrack()
          case .queue: try player.setQueue(#require(step.tracks).map(track), initialIndex: step.index ?? 0)
          case .next: player.next()
          case .previous: player.previous()
          case .skip: try player.skipTo(#require(step.index))
          case .loadTrack: try player.load(track(#require(step.trackId)))
          case .endTrack: engine.emitPlayedToEnd()
          case .restore:
            let current = try #require(player.currentTrack)
            player.restore(PersistedPlaybackState(
              track: JsonTrack(from: current), positionMs: nil, repeatMode: "off", shuffleEnabled: false,
              playbackSpeed: 1, queue: player.tracks.map(JsonTrack.init(from:)), queueIndex: player.currentIndex,
            ), queue: nil, playWhenReady: nil)
          case .favorite: player.replaceEach { $0.copying(favorited: true) }
          case .set: try player.setLoopRange(#require(step.range).value)
          case .clear: cleared = player.clearLoopRange()
          case .seek: try player.seek(to: #require(step.position))
          case .seekBy: try player.seek(by: #require(step.offset))
          case .remoteSeek:
            // HybridAudioBrowser.remoteSeek uses this same Player entry point.
            try player.seek(to: #require(step.position))
          case .play:
            player.play()
            player.transition(.avPlayerPlaying)
          case .prepare:
            engine.duration = 30
            engine.emit(.durationChanged)
          case .advance, .advanceToLoop, .advanceToPause:
            var remaining = try #require(step.seconds)
            var crossings = 0
            var looped = false
            while remaining > 0, player.playWhenReady {
              if let boundary = engine.playbackBoundary,
                 boundary.seconds > engine.currentTime,
                 boundary.seconds <= engine.currentTime + remaining,
                 engine.duration <= 0 || boundary.seconds <= engine.duration
              {
                remaining -= boundary.seconds - engine.currentTime
                engine.currentTime = boundary.seconds
                engine.reachPlaybackBoundary()
                if engine.currentTime < boundary.seconds { looped = true }
                if step.action == .advanceToLoop, looped { break }
                crossings += 1
                try #require(crossings < 1000, "Boundary must make progress")
              } else if engine.duration > 0, engine.currentTime < engine.duration,
                        engine.duration <= engine.currentTime + remaining
              {
                remaining -= engine.duration - engine.currentTime
                engine.currentTime = engine.duration
                engine.emitPlayedToEnd()
                if engine.currentTime < engine.duration { looped = true }
                if step.action == .advanceToLoop, looped { break }
                if engine.currentTime >= engine.duration { remaining = 0 }
                crossings += 1
                try #require(crossings < 1000, "Track end must make progress")
              } else {
                engine.currentTime += remaining
                remaining = 0
              }
            }
            if step.action == .advanceToLoop { #expect(looped) }
            if step.action == .advanceToPause { #expect(!player.playWhenReady) }
          }
        } catch { caughtError = error }
        if let expectedError = step.expect?.error {
          #expect(caughtError?.localizedDescription.contains(expectedError) == true)
        } else {
          #expect(caughtError == nil)
        }
        if [.queue, .next, .previous, .skip, .loadTrack, .endTrack].contains(step.action), player.currentTrack != nil {
          engine.duration = 30
          engine.emit(.itemPrepared(likelyToKeepUp: true))
        }
        guard let expected = step.expect else { continue }
        let context = Comment(rawValue: testCase.name)
        if let mode = expected.repeatMode { #expect(player.repeatMode == RepeatMode(fromString: mode), context) }
        if let intent = expected.playWhenReady { #expect(player.playWhenReady == intent, context) }
        if let count = expected.sleepChanges { #expect(callbacks.sleepTimerChanges.count == count, context) }
        if expected.checksSleepTimer {
          if expected.sleepTimer == "end" { #expect(player.sleepTimerManager.willSleepWhenCurrentItemReachesEnd, context) }
          else if expected.sleepTimer == "time" { #expect(player.sleepTimerManager.get() != nil && !player.sleepTimerManager.willSleepWhenCurrentItemReachesEnd, context) }
          else { #expect(player.sleepTimerManager.get() == nil, context) }
        }
        if expected.checksRange {
          #expect(player.loopRange?.start == expected.range?.start, context)
          #expect(player.loopRange?.end == expected.range?.end, context)
        }
        if expected.checksActiveTrack { #expect(player.currentTrack?.id == expected.activeTrack, context) }
        if let position = expected.position { #expect(abs(player.currentTime - position) <= 0.25, context) }
        if let lower = expected.positionAtLeast { #expect(player.currentTime >= lower, context) }
        if let upper = expected.positionAtMost { #expect(player.currentTime <= upper, context) }
        if let changes = expected.changes { #expect(callbacks.loopRangeChanges.count == changes, context) }
        if let value = expected.cleared { #expect(cleared == value, context) }
      }
    }
  }

  @Test func boundariesFromReplacedAndClearedRangesDoNotSeek() throws {
    let engine = MockPlayerEngine()
    let player = makePlayer(engine: engine)
    try player.setQueue([Track(id: "a", src: "https://example.com/a.mp3")], playWhenReady: true)
    engine.emit(.itemPrepared(likelyToKeepUp: true))
    try player.setLoopRange(LoopRange(start: 1, end: 2))
    let oldBoundary = try #require(engine.playbackBoundary).identifier
    try player.setLoopRange(LoopRange(start: 3, end: 4))
    engine.emit(.playbackBoundaryReached(oldBoundary))
    #expect(engine.seekCalls.isEmpty)
    let replacementBoundary = try #require(engine.playbackBoundary).identifier
    player.clearLoopRange()
    engine.emit(.playbackBoundaryReached(replacementBoundary))
    #expect(engine.seekCalls.isEmpty)
    #expect(player.loopRange == nil)
  }

  @Test(arguments: [false, true])
  func lateTrackEndAfterLoopBoundaryDoesNotAdvanceQueue(asynchronousSeek: Bool) throws {
    let engine = MockPlayerEngine()
    let player = makePlayer(engine: engine)
    try player.setQueue([
      Track(id: "a", src: "https://example.com/a.mp3"),
      Track(id: "b", src: "https://example.com/b.mp3"),
    ], playWhenReady: true)
    engine.duration = 30
    engine.emit(.itemPrepared(likelyToKeepUp: true))
    try player.setLoopRange(LoopRange(start: 20, end: 40))
    engine.seekResult = asynchronousSeek ? nil : true
    engine.onSeek = { [weak engine] in
      if !asynchronousSeek { engine?.currentTime = $0 }
    }
    engine.currentTime = 30

    engine.reachPlaybackBoundary()
    engine.emitPlayedToEnd(at: 30)

    #expect(player.currentTrack?.id == "a")
    #expect(engine.seekCalls == [20])
    #expect(player.playWhenReady)
    #expect(player.loopRange?.start == 20)
    if asynchronousSeek {
      engine.currentTime = 20
      engine.completeOldestSeek(true)
      engine.emitPlayedToEnd(at: 30)
      #expect(player.currentTrack?.id == "a")
      #expect(engine.seekCalls == [20])
    }
  }

  @Test(arguments: [0.0, 30.0])
  func actualTrackEndStillLoopsWithUnknownOrOverestimatedDuration(duration: Double) throws {
    let engine = MockPlayerEngine()
    engine.onSeek = { [weak engine] in engine?.currentTime = $0 }
    let player = makePlayer(engine: engine)
    try player.setQueue([Track(id: "a", src: "https://example.com/a.mp3")], playWhenReady: true)
    engine.duration = duration
    engine.emit(.itemPrepared(likelyToKeepUp: true))
    try player.setLoopRange(LoopRange(start: 20, end: 40))
    engine.currentTime = 25
    engine.isPlaying = false
    let playbackStarts = engine.startPlaybackCallCount

    engine.emitPlayedToEnd()

    #expect(engine.seekCalls == [20])
    #expect(engine.currentTime == 20)
    #expect(player.playWhenReady)
    #expect(engine.startPlaybackCallCount == playbackStarts + 1)
    #expect(player.loopRange?.end == 40)
  }

  @Test func seekingExactlyToTrackEndDoesNotLoopFromTheEndNotification() throws {
    let engine = MockPlayerEngine()
    engine.onSeek = { [weak engine] in engine?.currentTime = $0 }
    let player = makePlayer(engine: engine)
    try player.setQueue([Track(id: "a", src: "https://example.com/a.mp3")], playWhenReady: true)
    engine.duration = 30
    engine.emit(.itemPrepared(likelyToKeepUp: true))
    try player.setLoopRange(LoopRange(start: 20, end: 40))

    player.seek(to: 30)
    engine.emitPlayedToEnd()

    #expect(engine.seekCalls == [30])
    #expect(engine.currentTime == 30)
    #expect(player.loopRange?.start == 20)
    #expect(player.loopRange?.end == 40)
  }

  @Test func endOfTrackSleepWinsWhenItemEndArrivesBeforeBoundary() throws {
    let engine = MockPlayerEngine()
    engine.onSeek = { [weak engine] in engine?.currentTime = $0 }
    let player = makePlayer(engine: engine)
    try player.setQueue([Track(id: "a", src: "https://example.com/a.mp3")], playWhenReady: true)
    engine.duration = 30
    engine.emit(.itemPrepared(likelyToKeepUp: true))
    try player.setLoopRange(LoopRange(start: 20, end: 40))
    player.sleepTimerManager.setToEndOfTrack()
    engine.currentTime = 30

    engine.emitPlayedToEnd()

    #expect(!player.playWhenReady)
    #expect(engine.currentTime == 30)
    #expect(player.sleepTimerManager.get() == nil)
    #expect(player.loopRange?.start == 20)
  }

  @Test func durationChangesCannotOverrideAnInFlightUserSeek() throws {
    let engine = MockPlayerEngine()
    let player = makePlayer(engine: engine)
    try player.setQueue([Track(id: "a", src: "https://example.com/a.mp3")], playWhenReady: true)
    engine.duration = 30
    engine.emit(.itemPrepared(likelyToKeepUp: true))
    engine.currentTime = 1.5
    try player.setLoopRange(LoopRange(start: 1, end: 2))
    engine.seekResult = nil

    player.seek(to: 3)
    engine.emit(.durationChanged)
    engine.currentTime = 2
    engine.reachPlaybackBoundary()

    #expect(engine.seekCalls == [3])
    #expect(player.loopRange?.start == 1)
    engine.currentTime = 3
    engine.completeOldestSeek(true)
    engine.reachPlaybackBoundary()
    #expect(engine.seekCalls == [3])
  }

  @Test func lateTrackEndAfterBoundarySleepDoesNotAdvanceQueue() throws {
    let engine = MockPlayerEngine()
    let player = makePlayer(engine: engine)
    try player.setQueue([
      Track(id: "a", src: "https://example.com/a.mp3"),
      Track(id: "b", src: "https://example.com/b.mp3"),
    ], playWhenReady: true)
    engine.duration = 30
    engine.emit(.itemPrepared(likelyToKeepUp: true))
    player.repeatMode = .queue
    try player.setLoopRange(LoopRange(start: 20, end: 40))
    player.sleepTimerManager.setToEndOfTrack()
    engine.currentTime = 30

    engine.reachPlaybackBoundary()
    engine.emitPlayedToEnd(at: 30)

    #expect(!player.playWhenReady)
    #expect(player.currentTrack?.id == "a")
    #expect(player.loopRange?.start == 20)
    #expect(engine.currentTime == 30)
    #expect(player.sleepTimerManager.get() == nil)
  }

  @Test func seekingOutsideIgnoresOldBoundaryWhileTheSeekIsInFlight() throws {
    let engine = MockPlayerEngine()
    let player = makePlayer(engine: engine)
    try player.setQueue([Track(id: "a", src: "https://example.com/a.mp3")], playWhenReady: true)
    engine.emit(.itemPrepared(likelyToKeepUp: true))
    engine.currentTime = 1.5
    try player.setLoopRange(LoopRange(start: 1, end: 2))
    let oldBoundary = try #require(engine.playbackBoundary).identifier
    engine.seekResult = nil

    player.seek(to: 3)
    engine.emit(.playbackBoundaryReached(oldBoundary))

    #expect(engine.seekCalls == [3])
    #expect(player.loopRange?.start == 1)
    #expect(player.loopRange?.end == 2)
    engine.currentTime = 3
    engine.completeOldestSeek(true)
    engine.emit(.playbackBoundaryReached(oldBoundary))
    #expect(engine.seekCalls == [3])

    player.seek(to: 1.5)
    engine.currentTime = 1.5
    engine.completeOldestSeek(true)
    engine.currentTime = 2
    engine.reachPlaybackBoundary()
    #expect(engine.seekCalls == [3, 1.5, 1])
  }
}
