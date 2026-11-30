import Foundation
import NitroModules
import os.log

private let logger = Logger(subsystem: "com.audiobrowser", category: "MediaIntentPlayback")

/// Plays a Siri play-media intent through the single voice play funnel (ADR 0002): resume, or
/// search, queue and play, then ask for Now Playing.
enum MediaIntentPlayback {
  /// Siri gives the handle phase 10 s from its connection, and the app's launch counts against it
  /// (WWDC20, "Empower your intents").
  static let budget: Duration = .seconds(8)

  /// Callable before React Native has booted: waits, until `deadline`, for the player and a
  /// configured browser. Each action looks the player up again through `livePlayer(of:)`, so the
  /// intent fails once a reload has replaced the bridge or the deadline has cancelled it. Returns
  /// whether playback was requested; true does not mean audio has started, and a failed cold
  /// resume still returns true.
  @MainActor
  static func play(criteria: MediaIntentCriteria, deadline: ContinuousClock.Instant) async -> Bool {
    guard let (browser, player) = await playerAndConfiguredBrowser.wait(timeout: ContinuousClock.now.duration(to: deadline)) else {
      logger.error("browser/player not ready within budget")
      return false
    }
    // A resume plays what is already there, so the browse gate's chrome never blocks it, but a
    // gate resolver can still refuse the tracks it would play (`BrowseGate.allowsPlay`).
    if criteria.isResume {
      if let current = player.currentTrack {
        guard await browser.browseGate.allowsPlay([current]) else {
          logger.info("resume refused — the gate resolver withheld the current track")
          return false
        }
        // The resolver answered for this track; another one may have loaded while it decided.
        guard let player = livePlayer(of: browser), player.currentTrack?.identity == current.identity else {
          return false
        }
        logger.info("resume: warm — playing current track")
        player.play()
      } else {
        guard let session = player.persistence.loadSession() else { return false }
        // A resume plays the stored queue when the page now refuses the track, as Android's does.
        var expanded: (tracks: [Track], selectedIndex: Int, sourcePath: String)?
        if let path = session.track.path,
           case let .queue(tracks, selectedIndex, sourcePath) = await browser.browserManager.expandQueueForRestore(
             path, track: session.track.toNitro(), stored: session.storedQueue?.tracks ?? [],
           )
        {
          expanded = (tracks, selectedIndex, sourcePath)
        }
        // The tracks `restore` would queue.
        let queued = expanded?.tracks ?? session.storedQueue?.tracks ?? [session.track.toNitro()]
        guard await browser.browseGate.allowsPlay(queued) else {
          logger.info("resume refused — the gate resolver withheld the persisted queue")
          return false
        }
        guard let player = livePlayer(of: browser), player.currentTrack == nil else { return false }
        player.restore(session, queue: expanded, playWhenReady: true)
      }
      browser.showNowPlayingRequestedEmitter.emit(())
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
    guard await browser.browseGate.decide(
      NativeGateRequest(reason: .search, path: nil, search: params, tracks: nil),
      report: { browser.onGate($0) },
    ) == nil else {
      logger.info("search refused — gated")
      return false
    }
    do {
      guard let tracks = try await browser.browserManager.searchPlayable(params), !tracks.isEmpty else { return false }
      // Search results can be cached past the state that produced them (a sign-out, another
      // account), so the resolver decides the tracks themselves before they replace the queue.
      guard await browser.browseGate.allowsPlay(tracks) else {
        logger.info("search refused — the gate resolver withheld the results")
        return false
      }
      guard let player = livePlayer(of: browser) else { return false }
      try player.setQueue(tracks, initialIndex: 0, playWhenReady: true)
      browser.showNowPlayingRequestedEmitter.emit(())
      return true
    } catch is CancellationError {
      return false
    } catch {
      logger.error("search failed: \(error.localizedDescription)")
      return false
    }
  }

  /// `browser`'s player while `browser` is still the live bridge, as a replaced bridge keeps its
  /// destroyed player, and while the intent is not cancelled: once `withDeadline` has answered
  /// Siri, nothing plays.
  @MainActor
  private static func livePlayer(of browser: HybridAudioBrowser) -> Player? {
    guard !Task.isCancelled, HybridAudioBrowser.shared === browser else { return nil }
    return browser.player
  }
}
