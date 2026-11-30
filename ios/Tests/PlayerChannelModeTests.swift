@testable import AudioBrowserTestable
import Foundation
import Testing

/// The Player owns the Channel Mode: what it reports, what it emits, and what keeps it.
@Suite("Player - channel mode")
struct PlayerChannelModeTests {
  @MainActor
  private func makeSubject(engine: MockPlayerEngine = MockPlayerEngine()) -> (Player, MockPlayerCallbacks) {
    let player = makePlayer(engine: engine)
    let callbacks = MockPlayerCallbacks()
    player.callbacks = callbacks
    return (player, callbacks)
  }

  private let a = Track(id: "a", src: "https://example.com/a.mp3", title: "A")
  private let b = Track(id: "b", src: "https://example.com/b.mp3", title: "B")

  /// @canon spec-the-mode-starts-stereo-and-reports-each-change-once
  @Test @MainActor
  func startsInStereo() {
    let (player, _) = makeSubject()
    #expect(player.channelMode == .stereo)
  }

  /// @canon spec-the-mode-starts-stereo-and-reports-each-change-once
  @Test @MainActor
  func reportsAndEmitsEachModeItIsSetTo() {
    let (player, callbacks) = makeSubject()

    player.channelMode = .left
    #expect(player.channelMode == .left)
    player.channelMode = .right
    player.channelMode = .stereo

    #expect(callbacks.channelModeChanges.map(\.mode) == [.left, .right, .stereo])
  }

  /// @canon spec-the-mode-starts-stereo-and-reports-each-change-once
  @Test @MainActor
  func doesNotEmitWhenTheModeDoesNotChange() {
    let (player, callbacks) = makeSubject()

    player.channelMode = .stereo
    player.channelMode = .left
    player.channelMode = .left

    #expect(callbacks.channelModeChanges.map(\.mode) == [.left])
  }

  /// @canon spec-the-mode-stays-through-track-queue-stop-and-reset
  @Test @MainActor
  func keepsTheModeThroughTrackAndQueueChangesStopAndReset() throws {
    let (player, callbacks) = makeSubject()
    player.channelMode = .right

    try player.setQueue([a, b])
    player.next()
    try player.setQueue([b])
    player.stop()
    player.clear()

    #expect(player.channelMode == .right)
    #expect(callbacks.channelModeChanges.map(\.mode) == [.right])
  }

  /// @canon spec-a-launch-restore-leaves-the-mode-alone
  @Test @MainActor
  func restoreLeavesTheModeAlone() throws {
    let (player, callbacks) = makeSubject()
    player.channelMode = .left
    let snapshot = PersistedPlaybackState(
      track: JsonTrack(from: a), positionMs: nil, repeatMode: "off", shuffleEnabled: false, playbackSpeed: 1,
      queueIndex: nil,
    )

    player.restore(snapshot, queue: nil, playWhenReady: false)

    #expect(player.channelMode == .left)
    #expect(callbacks.channelModeChanges.map(\.mode) == [.left])
  }

  /// @canon spec-left-and-right-play-one-channel-in-both-ears
  @Test @MainActor
  func handsEachChangeToTheEngine() {
    let engine = MockPlayerEngine()
    let (player, _) = makeSubject(engine: engine)

    player.channelMode = .left
    player.channelMode = .left
    player.channelMode = .right

    // The first is the starting mode, handed over at init.
    #expect(engine.channelModeCalls == [.stereo, .left, .right])
  }

  /// @canon spec-a-mode-set-before-setup-applies-from-setup
  @Test @MainActor
  func aPlayerMadeWithAModeHandsItToTheEngineWithoutAnEvent() throws {
    let engine = MockPlayerEngine()
    let player = makePlayer(engine: engine, channelMode: .right)
    let callbacks = MockPlayerCallbacks()
    player.callbacks = callbacks

    try player.setQueue([a])

    #expect(player.channelMode == .right)
    #expect(engine.loadChannelModes == [.right])
    #expect(callbacks.channelModeChanges.isEmpty)
  }

  /// @canon spec-the-mode-stays-through-track-queue-stop-and-reset
  @Test @MainActor
  func everyLoadPlaysTheCurrentMode() throws {
    let engine = MockPlayerEngine()
    let (player, _) = makeSubject(engine: engine)
    player.channelMode = .left

    try player.setQueue([a, b])
    player.next()
    player.channelMode = .right
    // A new AVPlayer, as after a media-services reset: its item still loads with the mode.
    player.mediaServicesWereReset()

    #expect(engine.recreateCount == 1)
    #expect(engine.resolveAndLoadCalls == [a.src, b.src, b.src])
    #expect(engine.loadChannelModes == [.left, .left, .right])
  }
}
