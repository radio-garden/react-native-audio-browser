import Foundation

/// What a restore's expansion of a persisted track's contextual path gives.
enum RestoreExpansion {
  /// A fresh queue, and the page it came from.
  case queue(tracks: [Track], selectedIndex: Int, sourcePath: String)
  /// The page now holds the track only disabled: it never plays.
  case refused
  /// No fresh queue (no page, a failed page): the stored queue loads instead.
  case unavailable
}

/// Loads the persisted session as the queue at setup, paused (`SetupPlayerOptions.restore`).
enum PlaybackRestore {
  /// What a launch restore captures before setup applies staged options so it won't undo a later
  /// write or restore a cleared session.
  struct Baseline {
    let queueVersion: Int
    let clearGeneration: Task<Int, Never>
    let repeatModeVersion: Int
    let shuffleVersion: Int

    @MainActor
    static func capture(from player: Player) -> Baseline {
      Baseline(
        queueVersion: player.queueVersion,
        clearGeneration: player.persistence.captureClearGeneration(),
        repeatModeVersion: player.repeatModeVersion,
        shuffleVersion: player.shuffleVersion,
      )
    }
  }

  /// The intent a setup applies: paused when it restores `session`, whatever it asked for, so a
  /// play arriving after setup is the one the restored queue keeps.
  static func setupIntent(requested: Bool?, session: PersistedPlaybackState?) -> Bool? {
    session == nil ? requested : false
  }

  /// Stages setup options on `staged`, lowering `playWhenReady` when `restore` finds a resumable
  /// persisted session.
  @MainActor
  @discardableResult
  static func beginSetup(
    staged: StagedPlayerState,
    restore: Bool,
    repeatMode: RepeatMode?,
    playWhenReady: Bool?,
    persistence: PlaybackPersistence = PlaybackPersistence(snapshot: { nil }),
  ) -> Task<Void, Never> {
    staged.setupStarted(repeatMode: repeatMode, playWhenReady: restore ? nil : playWhenReady)
    return staged.prepareSetupIntent {
      guard restore else { return nil }
      let generation = await persistence.clearGeneration
      let session = await persistence.loadSession()
      return await setupIntent(
        requested: playWhenReady,
        session: persistence.isCurrent(generation: generation) ? session : nil,
      )
    }
  }

  /// Closes `staged`'s setup window, capturing `player`'s baseline before staged options apply, and
  /// starts the restore when this closed the last queued setup and `restore` finds a session.
  @MainActor
  @discardableResult
  static func finishSetup(
    staged: StagedPlayerState,
    player: Player?,
    restore shouldRestore: Bool,
    expand: @escaping @MainActor (_ path: String, _ track: Track, _ stored: [Track]) async -> RestoreExpansion,
    isCurrent: @escaping @MainActor () -> Bool,
  ) -> Task<Void, Never>? {
    let baseline = player.map { Baseline.capture(from: $0) }
    let closed = staged.setupFinished(player: player)
    guard closed, let player, let baseline, shouldRestore else { return nil }
    return Task { @MainActor in
      guard let session = await player.persistence.loadSession() else { return }
      await run(player, session: session, baseline: baseline, expand: expand, isCurrent: isCurrent)
    }
  }

  /// Restores `session` into `player`, keeping the play intent and any repeat-mode or shuffle
  /// write since `baseline`, so a play, pause, repeat or shuffle sent while `expand` runs is the
  /// one the queue keeps. A queue set since `baseline`, a player no longer `isCurrent`, a session
  /// cleared since `baseline`, or a track its page refuses, is left alone.
  @MainActor
  static func run(
    _ player: Player,
    session: PersistedPlaybackState,
    baseline: Baseline,
    expand: @MainActor (_ path: String, _ track: Track, _ stored: [Track]) async -> RestoreExpansion,
    isCurrent: @MainActor () -> Bool,
  ) async {
    let sessionIsCurrent = await player.persistence.isCurrent(generation: baseline.clearGeneration.value)
    guard sessionIsCurrent, isCurrent(), player.currentTrack == nil,
          player.queueVersion == baseline.queueVersion
    else { return }
    let track = session.track.toNitro()
    player.previewNowPlaying(track)
    var expanded: (tracks: [Track], selectedIndex: Int, sourcePath: String)?
    if let path = track.path {
      switch await expand(path, track, session.storedQueue?.tracks ?? []) {
      case let .queue(tracks, selectedIndex, sourcePath): expanded = (tracks, selectedIndex, sourcePath)
      case .refused:
        if isCurrent(), player.queueVersion == baseline.queueVersion { player.endNowPlayingPreview() }
        return
      case .unavailable: break
      }
    }
    let stillCurrent = await player.persistence.isCurrent(generation: baseline.clearGeneration.value)
    guard isCurrent(), player.queueVersion == baseline.queueVersion else { return }
    guard stillCurrent else {
      player.endNowPlayingPreview()
      return
    }
    player.restore(
      session,
      queue: expanded,
      playWhenReady: nil,
      restoreRepeatMode: player.repeatModeVersion == baseline.repeatModeVersion,
      restoreShuffle: player.shuffleVersion == baseline.shuffleVersion,
    )
  }
}
