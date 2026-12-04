import Foundation
import MediaPlayer
import Testing

@testable import AudioBrowserTestable

/// Runs against the real `MPRemoteCommandCenter`: its `init()` is unavailable, so the process-wide
/// `shared()` singleton is the only center, hence `.serialized`.
@Suite("RemoteCommandController", .serialized)
@MainActor
struct RemoteCommandControllerTests {
  final class SpyCallbacks: RemoteCommandCallbacks {
    var events: [String] = []
    var remoteIsPlaying = false
    func remotePlay() { events.append("play") }
    func remotePause() { events.append("pause") }
    func remoteStop() { events.append("stop") }
    func remoteNext() { events.append("next") }
    func remotePrevious() { events.append("previous") }
    func remoteJumpForward(intervalSeconds: Double) { events.append("jumpForward:\(intervalSeconds)") }
    func remoteJumpBackward(intervalSeconds: Double) { events.append("jumpBackward:\(intervalSeconds)") }
    func remoteSeek(positionSeconds: Double) { events.append("seek:\(positionSeconds)") }
    func remoteChangeRepeatMode(mode: RepeatMode) { events.append("repeat:\(mode)") }
    func remoteChangeShuffleMode(enabled: Bool) { events.append("shuffle:\(enabled)") }
    func remoteChangePlaybackRate(rate: Float) { events.append("rate:\(rate)") }
  }

  /// Clears whatever an earlier test, of any suite, left on the shared center.
  private func makeController() -> (RemoteCommandController, SpyCallbacks) {
    let center = MPRemoteCommandCenter.shared()
    let commands: [MPRemoteCommand] = [
      center.playCommand, center.pauseCommand, center.togglePlayPauseCommand, center.stopCommand,
      center.nextTrackCommand, center.previousTrackCommand, center.changePlaybackPositionCommand,
      center.skipForwardCommand, center.skipBackwardCommand, center.changeRepeatModeCommand,
      center.changeShuffleModeCommand, center.changePlaybackRateCommand,
    ]
    for command in commands {
      command.isEnabled = false
      command.removeTarget(nil)
    }
    let spy = SpyCallbacks()
    return (RemoteCommandController(remoteCommandCenter: center, callbacks: spy), spy)
  }

  @Test func togglePlayPauseMapsToItsCommand() {
    let (controller, _) = makeController()
    let center = MPRemoteCommandCenter.shared()

    controller.enable(commands: [.togglePlayPause])

    #expect(center.togglePlayPauseCommand.isEnabled)
    #expect(!center.playCommand.isEnabled)
  }

  @Test func changedJumpIntervalKeepsCommandEnabled() {
    let (controller, _) = makeController()
    let center = MPRemoteCommandCenter.shared()

    controller.enable(commands: [.play, .skipForward, .skipBackward])
    #expect(center.skipForwardCommand.isEnabled)

    controller.enable(
      commands: [.play, .skipForward, .skipBackward], forwardJumpInterval: 30, backwardJumpInterval: 30,
    )

    #expect(center.skipForwardCommand.isEnabled)
    #expect(center.skipBackwardCommand.isEnabled)
    #expect(center.skipForwardCommand.preferredIntervals == [30])
    #expect(center.skipBackwardCommand.preferredIntervals == [30])
  }

  @Test func changedPlaybackRatesKeepCommandEnabled() {
    let (controller, _) = makeController()
    let center = MPRemoteCommandCenter.shared()

    controller.enable(commands: [.changePlaybackRate], playbackRates: [1.0])
    controller.enable(commands: [.changePlaybackRate], playbackRates: [1.0, 1.5, 2.0])

    #expect(center.changePlaybackRateCommand.isEnabled)
    #expect(center.changePlaybackRateCommand.supportedPlaybackRates == [1.0, 1.5, 2.0])
  }

  /// MediaPlayer's own list of `command`'s targets, the `handlers=[…]` its description prints.
  private func handlers(of command: MPRemoteCommand) -> Substring? {
    command.description.firstRange(of: /handlers=\[[^\]]*\]/).map { command.description[$0] }
  }

  /// @canon spec-an-options-update-keeps-the-handler-of-each-command-it-keeps
  @Test func reEnablingKeepsEachTarget() throws {
    let (controller, _) = makeController()
    let center = MPRemoteCommandCenter.shared()
    let commands: [MPRemoteCommand] = [center.pauseCommand, center.skipForwardCommand, center.changePlaybackRateCommand]

    controller.enable(commands: [.pause, .skipForward, .changePlaybackRate], playbackRates: [1.0])
    let before = try commands.map { try #require(handlers(of: $0)) }
    #expect(before.allSatisfy { !$0.contains(",") && $0 != "handlers=[]" })

    controller.enable(
      commands: [.play, .pause, .skipForward, .changePlaybackRate], forwardJumpInterval: 30, playbackRates: [1.0, 2.0],
    )

    #expect(commands.map(handlers) == before)
    #expect(center.skipForwardCommand.preferredIntervals == [30])
  }

  @Test func removedCommandIsDisabledAndUntargeted() {
    let (controller, _) = makeController()
    let center = MPRemoteCommandCenter.shared()

    controller.enable(commands: [.play, .pause, .next])
    #expect(center.nextTrackCommand.isEnabled)

    controller.enable(commands: [.play, .pause])

    #expect(!center.nextTrackCommand.isEnabled)
    #expect(handlers(of: center.nextTrackCommand) == "handlers=[]")
    #expect(center.playCommand.isEnabled)
  }

  @Test func retainedCommandStaysEnabledWhenOthersAreAdded() {
    let (controller, _) = makeController()
    let center = MPRemoteCommandCenter.shared()

    controller.enable(commands: [.play, .pause])
    controller.enable(commands: [.play, .pause, .stop])

    #expect(center.playCommand.isEnabled)
    #expect(center.pauseCommand.isEnabled)
    #expect(center.stopCommand.isEnabled)
  }

  @Test func droppedJumpCommandIsDisabled() {
    let (controller, _) = makeController()
    let center = MPRemoteCommandCenter.shared()

    controller.enable(commands: [.play, .skipForward])
    controller.enable(commands: [.play])

    #expect(!center.skipForwardCommand.isEnabled)
    #expect(center.playCommand.isEnabled)
  }

  @Test func enablingNoCommandsDisablesEveryOne() {
    let (controller, _) = makeController()
    let center = MPRemoteCommandCenter.shared()

    controller.enable(commands: Set(RemoteCommand.allCases))
    controller.enable(commands: [])

    #expect(!center.playCommand.isEnabled)
    #expect(!center.skipBackwardCommand.isEnabled)
    #expect(!center.changePlaybackRateCommand.isEnabled)
  }

  @Test func disableAllClearsEveryTarget() {
    let (controller, _) = makeController()
    let center = MPRemoteCommandCenter.shared()

    controller.enable(commands: [.play, .pause, .skipForward])
    controller.disableAll()

    #expect(!center.playCommand.isEnabled)
    #expect(!center.pauseCommand.isEnabled)
    #expect(!center.skipForwardCommand.isEnabled)
  }

  @Test func skipAvailabilityAppliesOnRefreshAndEnable() {
    let (controller, _) = makeController()
    let center = MPRemoteCommandCenter.shared()
    var availability = (canNext: true, canPrevious: true)
    controller.skipAvailability = { availability }

    controller.enable(commands: [.next, .previous])
    #expect(center.nextTrackCommand.isEnabled)

    availability = (false, true)
    controller.refreshSkipAvailability()
    #expect(!center.nextTrackCommand.isEnabled)
    #expect(center.previousTrackCommand.isEnabled)

    controller.enable(commands: [.next, .previous, .play])

    #expect(!center.nextTrackCommand.isEnabled)
    #expect(center.previousTrackCommand.isEnabled)
  }

  /// Handlers capturing the controller strongly would leak one per player instance across JS reloads.
  @Test func doesNotRetainItselfThroughHandlers() {
    weak var weakController: RemoteCommandController?
    autoreleasepool {
      let (controller, _) = makeController()
      controller.enable(commands: Set(RemoteCommand.allCases))
      controller.disableAll()
      weakController = controller
    }
    #expect(weakController == nil)
  }

  @Test func shuffleAndRepeatStateSurviveCommandCenterSwitch() {
    let (controller, _) = makeController()
    let center = MPRemoteCommandCenter.shared()

    controller.enable(commands: [.changeShuffleMode, .changeRepeatMode])
    controller.updateShuffleMode(true)
    controller.updateRepeatMode(.queue)

    // The same center makes this a no-op; the expectations hold from the calls above.
    controller.switchCommandCenter(center)

    #expect(center.changeShuffleModeCommand.currentShuffleType == .items)
    #expect(center.changeRepeatModeCommand.currentRepeatType == .all)
    #expect(center.changeShuffleModeCommand.isEnabled)
  }

  /// @canon spec-shuffle-and-repeat-changes-do-not-rebuild-the-now-playing-row
  @Test func updateShuffleAndRepeatModesPushToCommandCenter() {
    let (controller, _) = makeController()
    let center = MPRemoteCommandCenter.shared()

    controller.updateShuffleMode(true)
    #expect(center.changeShuffleModeCommand.currentShuffleType == .items)

    controller.updateShuffleMode(false)
    #expect(center.changeShuffleModeCommand.currentShuffleType == .off)

    controller.updateRepeatMode(.track)
    #expect(center.changeRepeatModeCommand.currentRepeatType == .one)

    controller.updateRepeatMode(.queue)
    #expect(center.changeRepeatModeCommand.currentRepeatType == .all)

    controller.updateRepeatMode(.off)
    #expect(center.changeRepeatModeCommand.currentRepeatType == .off)
  }
}

/// The toggle's decision, apart from the command center, so not serialized with it.
@Suite("RemoteCommandCallbacks.remoteTogglePlayPause")
@MainActor
struct RemoteTogglePlayPauseTests {
  @Test func togglePausesWhenPlaying() {
    let spy = RemoteCommandControllerTests.SpyCallbacks()
    spy.remoteIsPlaying = true
    spy.remoteTogglePlayPause()
    #expect(spy.events == ["pause"])
  }

  @Test func togglePlaysWhenNotPlaying() {
    let spy = RemoteCommandControllerTests.SpyCallbacks()
    spy.remoteTogglePlayPause()
    #expect(spy.events == ["play"])
  }

  /// After a terminal error the play intent stays raised, but the Player is not playing: a click
  /// must reload, not pause.
  @Test func togglePlaysAfterATerminalError() {
    let player = makePlayer()
    player.setPlayWhenReady(true)
    player.transition(.avPlayerPlaying)
    #expect(player.remoteIsPlaying)
    player.transition(.errorOccurred(.playbackFailed))
    #expect(player.playWhenReady)

    let spy = RemoteCommandControllerTests.SpyCallbacks()
    spy.remoteIsPlaying = player.remoteIsPlaying
    spy.remoteTogglePlayPause()

    #expect(spy.events == ["play"])
  }
}
