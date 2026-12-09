import Foundation
import MediaPlayer
import os.log

extension RepeatMode {
  var mpRepeatType: MPRepeatType {
    switch self {
    case .off: .off
    case .track: .one
    case .queue: .all
    }
  }

  init(from mpRepeatType: MPRepeatType) {
    switch mpRepeatType {
    case .off: self = .off
    case .one: self = .track
    case .all: self = .queue
    @unknown default: self = .off
    }
  }
}

extension Bool {
  var mpShuffleType: MPShuffleType {
    self ? .items : .off
  }
}

extension RemoteCommand {
  func mpCommand(in center: MPRemoteCommandCenter) -> MPRemoteCommand {
    switch self {
    case .play: center.playCommand
    case .pause: center.pauseCommand
    case .togglePlayPause: center.togglePlayPauseCommand
    case .stop: center.stopCommand
    case .next: center.nextTrackCommand
    case .previous: center.previousTrackCommand
    case .changePlaybackPosition: center.changePlaybackPositionCommand
    case .skipForward: center.skipForwardCommand
    case .skipBackward: center.skipBackwardCommand
    case .changeRepeatMode: center.changeRepeatModeCommand
    case .changeShuffleMode: center.changeShuffleModeCommand
    case .changePlaybackRate: center.changePlaybackRateCommand
    }
  }
}

/// Enables the remote commands (lock screen, Control Center, CarPlay, headset) and routes
/// each event to `RemoteCommandCallbacks`. A command gets one target the first time it is enabled
/// on a center, and keeps it: MediaPlayer may be dispatching an event to a target on its own
/// queue, so disabling only sets `isEnabled`.
@MainActor
final class RemoteCommandController {
  private let logger = Logger(subsystem: "com.audiobrowser", category: "RemoteCommandController")
  private var center: MPRemoteCommandCenter

  weak var callbacks: RemoteCommandCallbacks?

  private(set) var isHandlingEvent = false

  private var enabledCommands: Set<RemoteCommand> = []
  private var targetedCommands: Set<RemoteCommand> = []
  private var forwardJumpInterval: Double = 15
  private var backwardJumpInterval: Double = 15
  private var playbackRates: [Double] = []

  /// Whether the queue has a next / previous track; read whenever those commands are enabled
  /// and by `refreshSkipAvailability`.
  var skipAvailability: @MainActor () -> (canNext: Bool, canPrevious: Bool) = { (true, true) }

  // Kept to restore on a new command center, which starts with shuffle and repeat off.
  private var shuffleEnabled = false
  private var repeatMode: RepeatMode = .off

  /// - Parameter remoteCommandCenter: A linked `MPNowPlayingSession`'s center, never the shared
  ///   one, whose targets belong to the host app.
  init(remoteCommandCenter: MPRemoteCommandCenter, callbacks: RemoteCommandCallbacks?) {
    center = remoteCommandCenter
    self.callbacks = callbacks
  }

  /// Moves the enabled commands and shuffle/repeat state to `newCenter`, the center of a newly
  /// linked `MPNowPlayingSession`. The old center's commands are disabled.
  func switchCommandCenter(_ newCenter: MPRemoteCommandCenter) {
    guard newCenter !== center else { return }
    let commands = enabledCommands
    commands.forEach(disable)
    center = newCenter
    targetedCommands = []
    commands.forEach(enable)
    center.changeShuffleModeCommand.currentShuffleType = shuffleEnabled.mpShuffleType
    center.changeRepeatModeCommand.currentRepeatType = repeatMode.mpRepeatType
    logger.info("Switched command center, re-enabled \(commands.count) commands")
  }

  /// Enables exactly `commands`, disabling any enabled command not among them. Intervals are
  /// in seconds.
  func enable(
    commands: Set<RemoteCommand>,
    forwardJumpInterval: Double = 15,
    backwardJumpInterval: Double = 15,
    playbackRates: [Double] = [],
  ) {
    enabledCommands.subtracting(commands).forEach(disable)
    enabledCommands = commands
    self.forwardJumpInterval = forwardJumpInterval
    self.backwardJumpInterval = backwardJumpInterval
    self.playbackRates = playbackRates
    commands.forEach(enable)
  }

  func disableAll() {
    enabledCommands.forEach(disable)
    enabledCommands = []
  }

  func updateRepeatMode(_ mode: RepeatMode) {
    repeatMode = mode
    if center.changeRepeatModeCommand.currentRepeatType != mode.mpRepeatType {
      center.changeRepeatModeCommand.currentRepeatType = mode.mpRepeatType
    }
  }

  func updateShuffleMode(_ enabled: Bool) {
    shuffleEnabled = enabled
    if center.changeShuffleModeCommand.currentShuffleType != enabled.mpShuffleType {
      center.changeShuffleModeCommand.currentShuffleType = enabled.mpShuffleType
    }
  }

  /// Re-reads `skipAvailability`; call it when the queue changes.
  func refreshSkipAvailability() {
    let (canNext, canPrevious) = skipAvailability()
    if enabledCommands.contains(.next), center.nextTrackCommand.isEnabled != canNext {
      center.nextTrackCommand.isEnabled = canNext
    }
    if enabledCommands.contains(.previous), center.previousTrackCommand.isEnabled != canPrevious {
      center.previousTrackCommand.isEnabled = canPrevious
    }
  }

  // MARK: - Private

  private func mpCommand(for command: RemoteCommand) -> MPRemoteCommand {
    command.mpCommand(in: center)
  }

  private func enable(_ command: RemoteCommand) {
    switch command {
    case .skipForward: center.skipForwardCommand.preferredIntervals = [NSNumber(value: forwardJumpInterval)]
    case .skipBackward: center.skipBackwardCommand.preferredIntervals = [NSNumber(value: backwardJumpInterval)]
    case .changePlaybackRate:
      center.changePlaybackRateCommand.supportedPlaybackRates = playbackRates.map { NSNumber(value: $0) }
    default: break
    }
    let mpCommand = mpCommand(for: command)
    if targetedCommands.insert(command).inserted {
      mpCommand.addTarget { [weak self] event in
        self?.handle(event, for: command) ?? .commandFailed
      }
    }
    let mpEnabled = switch command {
    case .next: skipAvailability().canNext
    case .previous: skipAvailability().canPrevious
    default: true
    }
    if mpCommand.isEnabled != mpEnabled {
      mpCommand.isEnabled = mpEnabled
    }
  }

  private func disable(_ command: RemoteCommand) {
    mpCommand(for: command).isEnabled = false
  }

  private func handle(_ event: MPRemoteCommandEvent, for command: RemoteCommand) -> MPRemoteCommandHandlerStatus {
    let wasHandlingEvent = isHandlingEvent
    isHandlingEvent = true
    defer { isHandlingEvent = wasHandlingEvent }
    // Drops events for commands the app has turned off, which keep their targets. A press on a
    // center the commands moved off still reaches the app.
    guard enabledCommands.contains(command) else { return .commandFailed }
    switch command {
    case .play: callbacks?.remotePlay()
    case .pause: callbacks?.remotePause()
    case .togglePlayPause: callbacks?.remoteTogglePlayPause()
    case .stop: callbacks?.remoteStop()
    case .next: callbacks?.remoteNext()
    case .previous: callbacks?.remotePrevious()
    case .skipForward, .skipBackward:
      guard let interval = (event.command as? MPSkipIntervalCommand)?.preferredIntervals.first else {
        return .commandFailed
      }
      if command == .skipForward {
        callbacks?.remoteJumpForward(intervalSeconds: interval.doubleValue)
      } else {
        callbacks?.remoteJumpBackward(intervalSeconds: interval.doubleValue)
      }
    case .changePlaybackPosition:
      guard let event = event as? MPChangePlaybackPositionCommandEvent else { return .commandFailed }
      callbacks?.remoteSeek(positionSeconds: event.positionTime)
    case .changeRepeatMode:
      guard let event = event as? MPChangeRepeatModeCommandEvent else { return .commandFailed }
      callbacks?.remoteChangeRepeatMode(mode: RepeatMode(from: event.repeatType))
    case .changeShuffleMode:
      guard let event = event as? MPChangeShuffleModeCommandEvent else { return .commandFailed }
      callbacks?.remoteChangeShuffleMode(enabled: event.shuffleType != .off)
    case .changePlaybackRate:
      guard let event = event as? MPChangePlaybackRateCommandEvent else { return .commandFailed }
      callbacks?.remoteChangePlaybackRate(rate: event.playbackRate)
    }
    return .success
  }
}
