import Foundation
#if canImport(NitroModules)
  import NitroModules
#endif
import os.log

private let logger = Logger(subsystem: "com.audiobrowser", category: "MediaIntentPlayback")

/// Plays a Siri play-media intent through the single voice play funnel (ADR 0002): resume, or
/// search, queue and play, then ask for Now Playing.
enum MediaIntentPlayback {
  /// Siri gives the handle phase 10 s from its connection, and the app's launch counts against it
  /// (WWDC20, "Empower your intents").
  static let budget: Duration = .seconds(8)

  #if canImport(NitroModules)
    /// Callable before React Native has booted: waits, until `deadline`, for the player and a
    /// configured browser. Each action checks liveness again through `isLive`, so the intent fails
    /// once a reload has replaced the bridge or the deadline has cancelled it. Returns whether
    /// playback was requested; true does not mean audio has started.
    @MainActor
    static func play(criteria: MediaIntentCriteria, deadline: ContinuousClock.Instant) async -> Bool {
      guard let (browser, player) = await playerAndConfiguredBrowser.wait(timeout: ContinuousClock.now.duration(to: deadline)) else {
        logger.error("browser/player not ready within budget")
        return false
      }
      return await play(
        criteria: criteria,
        player: player,
        browserManager: browser.browserManager,
        browseGate: browser.browseGate,
        isLive: { HybridAudioBrowser.shared === browser && browser.player === player },
        onGate: { browser.onGate($0) },
        onShowNowPlaying: { browser.showNowPlayingRequestedEmitter.emit(()) },
      )
    }
  #endif

  @MainActor
  static func play(
    criteria: MediaIntentCriteria,
    player: Player,
    browserManager: BrowserManager,
    browseGate: BrowseGate,
    isLive: @MainActor () -> Bool = { true },
    onGate: @MainActor (GateEvent) -> Void = { _ in },
    onShowNowPlaying: @MainActor () -> Void = {},
  ) async -> Bool {
    // A resume plays what is already there, so the browse gate's chrome never blocks it, but a
    // gate resolver can still refuse the tracks it would play (`BrowseGate.allowsPlay`).
    if criteria.isResume {
      if let current = player.currentTrack {
        guard await browseGate.allowsPlay([current]) else {
          logger.info("resume refused — the gate resolver withheld the current track")
          return false
        }
        // The resolver answered for this track; another one may have loaded while it decided.
        guard !Task.isCancelled, isLive(), let now = player.currentTrack?.identity, now == current.identity else {
          return false
        }
        logger.info("resume: warm — playing current track")
        player.play()
      } else {
        let clearGeneration = await player.persistence.clearGeneration
        guard let session = await player.persistence.loadSession() else { return false }
        let track = session.track.toNitro()
        // A resume plays the stored queue when the page now refuses the track, as Android's does.
        var expanded: (tracks: [Track], selectedIndex: Int, sourcePath: String)?
        if let path = session.track.path,
           case let .queue(tracks, selectedIndex, sourcePath) = await browserManager.expandQueueForRestore(
             path, track: track, stored: session.storedQueue?.tracks ?? [],
           )
        {
          expanded = (tracks, selectedIndex, sourcePath)
        }
        // The tracks `restore` would queue.
        let queued = expanded?.tracks ?? session.storedQueue?.tracks ?? [track]
        guard await browseGate.allowsPlay(queued) else {
          logger.info("resume refused — the gate resolver withheld the persisted queue")
          return false
        }
        let sessionIsCurrent = await player.persistence.isCurrent(generation: clearGeneration)
        guard sessionIsCurrent, !Task.isCancelled, isLive() else { return false }
        if player.currentTrack == nil {
          player.restore(session, queue: expanded, playWhenReady: true)
        } else if !player.playWhenReady,
                  let restored = track.identity,
                  player.currentTrack?.identity == restored,
                  player.tracks.map(\.identity) == queued.map(\.identity)
        {
          // Launch restore (`setupPlayer({ restore: true })`) has no gate hop and can load the same
          // session paused while `expandQueueForRestore` or `allowsPlay` awaits.
          player.play()
        } else {
          return false
        }
      }
      onShowNowPlaying()
      return true
    }

    // The search API still text-searches `q` only; the structured fields are forward-compatible,
    // as on Android.
    let params = SearchParams(
      mode: criteria.searchMode.flatMap { SearchMode(fromString: $0) },
      query: criteria.query,
      genre: criteria.genre,
      artist: criteria.artist,
      album: criteria.album,
      title: criteria.title,
      playlist: criteria.playlist,
      reference: criteria.reference == .my ? .my : .unknown,
    )
    guard await browseGate.decide(
      NativeGateRequest(reason: .search, path: nil, search: params, tracks: nil),
      report: onGate,
    ) == nil else {
      logger.info("search refused — gated")
      return false
    }
    do {
      guard let tracks = try await browserManager.searchPlayable(params) else { return false }
      // Search results can be cached past the state that produced them (a sign-out, another
      // account), so the resolver decides the tracks themselves before they replace the queue.
      guard await browseGate.allowsPlay(tracks) else {
        logger.info("search refused — the gate resolver withheld the results")
        return false
      }
      guard !Task.isCancelled, isLive() else { return false }
      try player.setQueue(tracks, initialIndex: 0, playWhenReady: true)
      onShowNowPlaying()
      return true
    } catch is CancellationError {
      return false
    } catch {
      logger.error("search failed: \(error.localizedDescription)")
      return false
    }
  }
}
