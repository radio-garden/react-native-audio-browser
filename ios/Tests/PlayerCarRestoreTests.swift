@testable import AudioBrowserTestable
import Foundation
import Testing

@MainActor
private let station = Track(id: "a", src: "https://example.com/a.mp3", title: "a", live: true)

@MainActor
private let saved = PersistedPlaybackState(
  track: JsonTrack(from: station), positionMs: nil, repeatMode: "queue", shuffleEnabled: false, playbackSpeed: 1,
  queue: [JsonTrack(from: station)], queueIndex: 0,
)

@MainActor
private func pausedPlayer(otherAudioPlaying: Bool = false) -> (player: Player, engine: MockPlayerEngine) {
  let engine = MockPlayerEngine()
  engine.otherAudioPlaying = otherAudioPlaying
  let player = makePlayer(engine: engine)
  player.setPlayWhenReady(false)
  return (player, engine)
}

@MainActor
private func restore(_ player: Player) {
  player.restore(saved, queue: nil, playWhenReady: nil)
}

/// Runs what the activations asked to run once the session is active, as the system would.
@MainActor
private func activated(_ engine: MockPlayerEngine) {
  engine.activateThens.forEach { $0() }
}

@Suite("Player - a car connecting to a paused restore")
struct PlayerCarRestoreTests {
  @Test @MainActor
  func aCarConnectActivatesTheSessionAndPrimesTheNowPlayingSurfaces() {
    let (player, engine) = pausedPlayer()
    restore(player)

    player.carConnected = true
    activated(engine)

    #expect(engine.activateCount == 1)
    #expect(engine.primeCount == 1)
    #expect(engine.resolveAndLoadCalls.isEmpty)
    #expect(!player.playWhenReady)
  }

  @Test @MainActor
  func theSessionIsReleasedAfterThePrime() {
    let (player, engine) = pausedPlayer()
    restore(player)
    var calls: [String] = []
    engine.onSeamCall = { calls.append($0) }

    player.carConnected = true
    activated(engine)

    #expect(
      calls.filter { $0 != "renderNowPlaying" }
        == ["activate", "reactivateNowPlayingSession", "primeNowPlaying", "scheduleRelease"],
    )
  }

  @Test @MainActor
  func aPlayWhileTheSessionActivatesPlaysNoSilence() {
    let (player, engine) = pausedPlayer()
    restore(player)
    player.carConnected = true

    player.setPlayWhenReady(true)
    let releases = engine.scheduleReleaseCount
    activated(engine)

    #expect(engine.primeCount == 0)
    #expect(engine.scheduleReleaseCount == releases)
  }

  @Test @MainActor
  func aFavoritesPassThatChangesNoTrackKeepsTheRestoreEligible() {
    let (player, engine) = pausedPlayer()
    restore(player)

    player.replaceEach { _ in nil }
    player.carConnected = true

    #expect(engine.activateCount == 1)
  }

  @Test @MainActor
  func aRestoreLandingWhileACarIsConnectedPrimes() {
    let (player, engine) = pausedPlayer()
    player.carConnected = true

    restore(player)
    activated(engine)

    #expect(engine.activateCount == 1)
    #expect(engine.primeCount == 1)
  }

  @Test @MainActor
  func otherAudioPlayingLeavesTheSessionAlone() {
    let (player, engine) = pausedPlayer(otherAudioPlaying: true)
    restore(player)

    player.carConnected = true

    #expect(engine.activateCount == 0)
    #expect(engine.primeCount == 0)
  }

  @Test @MainActor
  func noCarLeavesThePausedRestoreAlone() {
    let (player, engine) = pausedPlayer()

    restore(player)

    #expect(engine.activateCount == 0)
  }

  @Test @MainActor
  func aCarConnectingToAPausedQueueThatWasNotRestoredLeavesItAlone() throws {
    let (player, engine) = pausedPlayer()
    try player.setQueue([station], initialIndex: 0, playWhenReady: false)

    player.carConnected = true

    #expect(engine.activateCount == 0)
  }

  @Test @MainActor
  func aCarConnectingAfterTheRestoredQueueWasReplacedLeavesItAlone() throws {
    let (player, engine) = pausedPlayer()
    restore(player)
    try player.setQueue([station], initialIndex: 0, playWhenReady: false)

    player.carConnected = true

    #expect(engine.activateCount == 0)
  }

  @Test @MainActor
  func aCarConnectingAfterARestoredPlayLeavesTheSessionToPlayback() {
    let (player, engine) = pausedPlayer()
    restore(player)
    player.setPlayWhenReady(true)
    let activations = engine.activateCount

    player.carConnected = true

    #expect(engine.activateCount == activations)
    #expect(engine.primeCount == 0)
  }

  @Test @MainActor
  func aReconnectWhileTheRestoreIsStillPausedPrimesNoMore() {
    let (player, engine) = pausedPlayer()
    restore(player)
    player.carConnected = true
    activated(engine)

    player.carConnected = false
    player.carConnected = true

    #expect(engine.activateCount == 1)
  }

  @Test @MainActor
  func aConnectThatOtherAudioSkippedLeavesTheNextConnectToPrime() {
    let (player, engine) = pausedPlayer(otherAudioPlaying: true)
    restore(player)
    player.carConnected = true
    engine.otherAudioPlaying = false

    player.carConnected = false
    player.carConnected = true
    activated(engine)

    #expect(engine.activateCount == 1)
    #expect(engine.primeCount == 1)
  }

  @Test @MainActor
  func aStoppedRestoreClaimsNothingWhenACarConnects() {
    let (player, engine) = pausedPlayer()
    restore(player)

    player.stop()
    player.carConnected = true

    #expect(engine.activateCount == 0)
  }

  @Test @MainActor
  func aRefusedActivationLeavesTheNextConnectToClaim() {
    let (player, engine) = pausedPlayer()
    restore(player)
    player.carConnected = true

    player.handleAudioSessionActivationFailed()
    player.carConnected = false
    player.carConnected = true

    #expect(engine.activateCount == 2)
  }

  @Test @MainActor
  func aSkipWhileTheSessionActivatesReleasesItWithoutSilence() throws {
    let (player, engine) = pausedPlayer()
    restore(player)
    player.carConnected = true
    try player.add([Track(id: "b", src: "https://example.com/b.mp3", title: "b", live: true)])

    try player.skipTo(1)
    let releases = engine.scheduleReleaseCount
    activated(engine)

    #expect(engine.primeCount == 0)
    #expect(engine.scheduleReleaseCount == releases + 1)
  }

  @Test @MainActor
  func anInterruptionWhileTheSessionActivatesPlaysNoSilence() {
    let (player, engine) = pausedPlayer()
    restore(player)
    player.carConnected = true

    player.handleInterruptionBegan()
    activated(engine)

    #expect(engine.primeCount == 0)
  }

  @Test @MainActor
  func anAppendedTrackKeepsTheRestoreClaimable() throws {
    let (player, engine) = pausedPlayer()
    restore(player)

    try player.add([Track(id: "b", src: "https://example.com/b.mp3", title: "b", live: true)])
    player.carConnected = true

    #expect(engine.activateCount == 1)
  }

  @Test @MainActor
  func aFavoriteFlipOnTheRestoredTrackKeepsItClaimable() {
    let (player, engine) = pausedPlayer()
    restore(player)

    player.replaceEach { track in
      var flipped = track
      flipped.favorited = true
      return flipped
    }
    player.carConnected = true

    #expect(engine.activateCount == 1)
  }

  @Test @MainActor
  func aSkipToAnotherTrackEndsTheClaim() throws {
    let (player, engine) = pausedPlayer()
    player.restore(
      PersistedPlaybackState(
        track: JsonTrack(from: station), positionMs: nil, repeatMode: "queue", shuffleEnabled: false,
        playbackSpeed: 1,
        queue: [JsonTrack(from: station), JsonTrack(from: Track(id: "b", src: "https://example.com/b.mp3", title: "b", live: true))],
        queueIndex: 0,
      ),
      queue: nil, playWhenReady: nil,
    )

    try player.skipTo(1)
    player.carConnected = true

    #expect(engine.activateCount == 0)
  }
}
