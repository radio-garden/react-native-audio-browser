import AVFoundation
import Foundation
@preconcurrency import MediaPlayer
import os.log

/// The part of `MPNowPlayingSession` that `NowPlayingInfoController` uses. macOS has no
/// `MPNowPlayingSession`, so tests give the controller a fake.
@MainActor
protocol NowPlayingSession: AnyObject {
  var remoteCommandCenter: MPRemoteCommandCenter { get }
  var nowPlayingInfoCenter: MPNowPlayingInfoCenter { get }
  var automaticallyPublishesNowPlayingInfo: Bool { get set }
  var isActive: Bool { get }
  var canBecomeActive: Bool { get }
  var players: [AVPlayer] { get }
  func becomeActiveIfPossible(completion: (@Sendable (Bool) -> Void)?)
  func addPlayer(_ player: AVPlayer)
  func removePlayer(_ player: AVPlayer)
}

#if !os(macOS)
  extension MPNowPlayingSession: NowPlayingSession {}

  extension NowPlayingInfoController {
    convenience init(player: AVPlayer) {
      self.init(player: player) { MPNowPlayingSession(players: [$0]) }
    }
  }
#endif

/// Publishes now-playing metadata through an auto-publishing `MPNowPlayingSession` bound to the
/// engine's AVPlayer. The session derives elapsed time, rate and duration from the player; this
/// supplies the rest (title, artist, artwork) on `AVPlayerItem.nowPlayingInfo`. There is no
/// `playbackState`: iOS drops it without a private entitlement (docs/adr/0005).
@MainActor
final class NowPlayingInfoController: NowPlayingInfoPublishing {
  private let logger = Logger(subsystem: "com.audiobrowser", category: "NowPlayingInfoController")

  private var _info: [String: Any] = [:]

  private let makeSession: (AVPlayer) -> any NowPlayingSession
  private var session: (any NowPlayingSession)?

  /// The center of the current session, which remote commands must be enabled on. It changes only
  /// with `replaceSession(with:)`.
  private(set) var remoteCommandCenter: MPRemoteCommandCenter

  /// Binds `player` to a new auto-publishing session.
  init(player: AVPlayer, makeSession: @escaping (AVPlayer) -> any NowPlayingSession) {
    self.makeSession = makeSession
    let session = makeSession(player)
    self.session = session
    remoteCommandCenter = session.remoteCommandCenter
    activate(session)
  }

  /// Moves the session from its player to `player`. The session and its command center stay: a
  /// remote command's handler on that center may be the caller. No-op after `destroySession()`.
  func swapPlayer(to player: AVPlayer) {
    guard let session else { return }
    logger.notice("Swapping the AVPlayer of the MPNowPlayingSession")
    let old = session.players
    // Added first, so the session is never left without a player.
    session.addPlayer(player)
    old.filter { $0 !== player }.forEach(session.removePlayer)
    reactivateSessionIfNeeded()
  }

  /// Binds `player` to a new session, and drops the current one with its command center: never
  /// from a remote command's handler, whose center that is. Only for a media-services reset, which
  /// may have invalidated the session. No-op after `destroySession()`.
  func replaceSession(with player: AVPlayer) {
    guard let old = session else { return }
    logger.notice("Replacing MPNowPlayingSession")
    old.automaticallyPublishesNowPlayingInfo = false
    let session = makeSession(player)
    self.session = session
    remoteCommandCenter = session.remoteCommandCenter
    activate(session)
  }

  private func activate(_ session: any NowPlayingSession) {
    session.automaticallyPublishesNowPlayingInfo = true
    session.becomeActiveIfPossible { [logger] success in
      logger.notice("MPNowPlayingSession becomeActiveIfPossible: \(success)")
    }
  }

  /// Re-requests activation of the session; no-op while it is active. Call whenever the audio
  /// session (re)activates: the session is built before it is active, the system can decline
  /// then, and if the first load fails no audio output ever elects the app instead.
  func reactivateSessionIfNeeded() {
    guard let session, !session.isActive else { return }
    logger.notice("MPNowPlayingSession inactive (canBecomeActive: \(session.canBecomeActive)) — re-requesting activation")
    session.becomeActiveIfPossible { [logger] success in
      logger.notice("MPNowPlayingSession re-activation: \(success)")
    }
  }

  /// Drops the session for good. Its command center lives on in `RemoteCommandController`, with
  /// every command disabled, until the engine goes. Remote commands never fall back to the shared
  /// center, whose targets belong to the host app.
  func destroySession() {
    logger.info("Destroying MPNowPlayingSession")
    session?.automaticallyPublishesNowPlayingInfo = false
    session = nil
  }

  // The session derives these from the player; setting them too would fight it.
  private static let autoPublishedKeys: Set<String> = [
    MPNowPlayingInfoPropertyElapsedPlaybackTime,
    MPMediaItemPropertyPlaybackDuration,
    MPNowPlayingInfoPropertyPlaybackRate,
  ]

  // Values of any other type (artwork) always count as changed.
  private func valueUnchanged(_ key: String, _ newValue: Any?) -> Bool {
    switch (_info[key], newValue) {
    case (nil, nil): true
    case let (a as String, b as String): a == b
    case let (a as Bool, b as Bool): a == b
    case let (a as NSNumber, b as NSNumber): a == b
    default: false
    }
  }

  /// Sets now-playing fields by their `MPMediaItemProperty*` / `MPNowPlayingInfoProperty*` keys
  /// (nil removes one) and publishes if any changed. Elapsed time, duration and rate are ignored:
  /// the session publishes those. Returns whether anything changed.
  @discardableResult
  func set(_ fields: [String: Any?]) -> Bool {
    var changed = false
    for (key, value) in fields where !Self.autoPublishedKeys.contains(key) && !valueUnchanged(key, value) {
      _info[key] = value
      changed = true
    }
    if changed { performUpdate() }
    return changed
  }

  // The item is the supported channel under automatic publishing. Before one exists (its URL
  // still resolving) the info goes to the session's center, so the surface isn't blank
  // meanwhile; `prepareItem` hands it to the item channel.
  private func performUpdate() {
    if let item = session?.players.first?.currentItem {
      item.setNowPlayingInfo(_info)
    } else {
      session?.nowPlayingInfoCenter.nowPlayingInfo = _info
    }
  }

  /// Copies the current info onto an item. Call before `replaceCurrentItem(with:)`, so the
  /// session has it from the item's first moment.
  func prepareItem(_ item: AVPlayerItem) {
    item.setNowPlayingInfo(_info)
  }

  func clear() {
    _info = [:]
    session?.players.first?.currentItem?.setNowPlayingInfo(nil)
    session?.nowPlayingInfoCenter.nowPlayingInfo = nil
  }
}

private extension AVPlayerItem {
  // macOS, where only the tests run, has no `nowPlayingInfo` on an item.
  func setNowPlayingInfo(_ info: [String: Any]?) {
    #if !os(macOS)
      nowPlayingInfo = info
    #endif
  }
}
