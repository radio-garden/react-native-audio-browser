import Foundation
import MediaPlayer
#if canImport(NitroModules)
  import NitroModules
#endif
import os.log

@MainActor
protocol NowPlayingInfoPublishing: AnyObject {
  @discardableResult
  func set(_ fields: [String: Any?]) -> Bool
  func clear()
}

/// Owns the now-playing info: a track's static fields and artwork, and its title, artist and
/// album lines, each taken from a flash, else the formatter's result, else the override, else the
/// track.
@MainActor
final class NowPlayingUpdater {
  private let logger = Logger(subsystem: "com.audiobrowser", category: "NowPlayingUpdater")
  private let nowPlayingInfoController: any NowPlayingInfoPublishing
  private let artworkLoader: (Track) async -> MPMediaItemArtwork?

  weak var source: NowPlayingSource?
  /// Called whenever the published lines or their track change.
  var onChanged: ((NowPlayingMetadata) -> Void)?

  /// When false the override and formatter are ignored.
  private let enabled: Bool
  var formatter: ((_ params: FormatNowPlayingParams) -> Promise<NowPlayingUpdate>)?

  private weak var networkStatus: (any NetworkStatusProviding)?

  private var override: NowPlayingUpdate?
  private(set) var timedMetadata: TimedMetadata?
  /// Reverted by a native timer, not by JS: JS timers pause in the background.
  private var flash: NowPlayingUpdate?
  private var flashRevert: DispatchWorkItem?

  private var artworkLoadTask: Task<Void, Never>?

  /// Kept with its track so a new track with the same text still reports through `onChanged`.
  private var published: PublishedNowPlayingLines?

  func setOverride(_ update: NowPlayingUpdate?) {
    override = update
    render()
  }

  func flash(_ update: NowPlayingUpdate, durationMs: Double) {
    flashRevert?.cancel()
    flash = update
    let revert = DispatchWorkItem { [weak self] in
      self?.flash = nil
      self?.flashRevert = nil
      self?.render()
    }
    flashRevert = revert
    DispatchQueue.main.asyncAfter(deadline: .now() + durationMs / 1000, execute: revert)
    render()
  }

  func clearFlash() {
    guard flash != nil else { return }
    cancelFlash()
    render()
  }

  func receivedTimedMetadata(_ metadata: TimedMetadata) {
    timedMetadata = metadata
    render()
  }

  /// The caller renders.
  func clearTimedMetadata() {
    timedMetadata = nil
  }

  func trackChanged() {
    override = nil
    cancelFlash()
    timedMetadata = nil
  }

  /// The lines last published for the current track; before its first render, or while `enabled`
  /// is false, the flash, override or track's own lines.
  var nowPlaying: NowPlayingMetadata? {
    guard let track = source?.currentTrack else { return nil }
    let rendered = enabled ? published?.lines(for: track) : nil
    let lines = rendered ?? .resolve(track: track, flash: flash, override: override)
    return metadata(track: track, lines: lines)
  }

  /// Also drops any artwork fetch or formatter result in flight.
  func clearNowPlaying() {
    renderGeneration &+= 1
    artworkLoadTask?.cancel()
    artworkLoadTask = nil
    nowPlayingInfoController.clear()
    published = nil
    formattedTrackId = nil
  }

  /// A formatter result applies only if no later `render` has started.
  private var renderGeneration: UInt = 0

  /// The track whose formatter result is on screen; while it matches, `render` skips writing the
  /// unformatted lines.
  private var formattedTrackId: String?

  init(
    nowPlayingInfoController: any NowPlayingInfoPublishing,
    networkStatus: (any NetworkStatusProviding)?,
    enabled: Bool,
    artworkLoader: @escaping (Track) async -> MPMediaItemArtwork?,
    formatter: ((_ params: FormatNowPlayingParams) -> Promise<NowPlayingUpdate>)?,
  ) {
    self.nowPlayingInfoController = nowPlayingInfoController
    self.networkStatus = networkStatus
    self.enabled = enabled
    self.artworkLoader = artworkLoader
    self.formatter = formatter
  }

  /// Publishes the track's static fields, artwork and its own lines, without the override or
  /// formatter (`render` applies those). The lines go through `apply` so later renders dedupe
  /// against them.
  func loadMetaValues(for track: Track) {
    nowPlayingInfoController.set([MPNowPlayingInfoPropertyIsLiveStream: track.live])
    apply(.resolve(track: track), for: track)
    loadArtwork(for: track)
  }

  /// Runs on every playback transition; publishes only lines that changed. While a flash is up,
  /// the formatter is not called, so its result cannot land over the flash.
  func render() {
    guard let source, let track = source.currentTrack else { return }
    let override = enabled ? self.override : nil
    let formatter = enabled ? self.formatter : nil
    renderGeneration &+= 1
    let generation = renderGeneration

    let trackId = track.identity ?? track.path

    if let flash {
      apply(.resolve(track: track, flash: flash, override: override), for: track)
      // Once the flash reverts, the next render must publish the unformatted lines at once rather
      // than leave the flash text up until the formatter answers.
      formattedTrackId = nil
      return
    }

    // Writing the unformatted lines on every render would flash the track title over the
    // formatter's line until its result lands; on a live stream the two always differ.
    if formatter == nil || formattedTrackId != trackId {
      apply(.resolve(track: track, override: override), for: track)
    }

    guard let formatter else { return }
    let params = FormatNowPlayingParams(
      track: track,
      timedMetadata: timedMetadata,
      playWhenReady: source.playWhenReady,
      state: source.state,
      stalled: source.isStalled ? ((networkStatus?.isOnline ?? true) ? .buffering : .offline) : nil,
      error: source.nitroPlaybackError,
    )
    // Nitro resolves the promise on the JS thread, and a main-isolated closure run off-main traps
    // in `_swift_task_checkIsolated`; `@Sendable` drops the inherited isolation, then the Task hops
    // back to the main actor.
    formatter(params)
      .then { @Sendable [weak self] formatted in
        guard let self else { return }
        Task { @MainActor in
          guard self.renderGeneration == generation else { return }
          self.apply(.resolve(track: track, formatted: formatted, override: override), for: track)
          self.formattedTrackId = trackId
        }
      }
      .catch { @Sendable [weak self] error in
        let message = error.localizedDescription
        Task { @MainActor in
          guard let self else { return }
          self.logger.error("nowPlayingMetadataFormatter failed: \(message)")
          guard self.renderGeneration == generation else { return }
          self.apply(.resolve(track: track, override: override), for: track)
          self.formattedTrackId = nil
        }
      }
  }

  // MARK: - Private

  /// Calls `onChanged` only when the text or the track changed.
  private func apply(_ lines: NowPlayingLines, for track: Track) {
    let textChanged = nowPlayingInfoController.set([
      MPMediaItemPropertyTitle: lines.title,
      MPMediaItemPropertyArtist: lines.artist,
      MPMediaItemPropertyAlbumTitle: lines.album,
    ])
    guard textChanged || published?.lines(for: track) == nil else { return }
    published = PublishedNowPlayingLines(lines, for: track)
    onChanged?(metadata(track: track, lines: lines))
  }

  private func cancelFlash() {
    flashRevert?.cancel()
    flashRevert = nil
    flash = nil
  }

  private func metadata(track: Track, lines: NowPlayingLines) -> NowPlayingMetadata {
    NowPlayingMetadata(
      elapsedTime: source?.currentTime,
      title: lines.title,
      album: lines.album,
      artist: lines.artist,
      duration: track.duration,
      artwork: Self.jsArtwork(for: track),
      description: track.description,
      mediaId: track.src ?? track.path,
      genre: track.genre,
    )
  }

  /// `artworkSource` (a rendered SF Symbol's `file://` included), else the raw artwork unless it
  /// is local artwork (`sf:`, `asset:`), which JS cannot load.
  private static func jsArtwork(for track: Track) -> String? {
    if let uri = track.artworkSource?.uri { return uri }
    guard let artwork = track.artwork?.url else { return nil }
    return LocalArtwork(artwork) == nil ? artwork : nil
  }

  private func loadArtwork(for track: Track) {
    artworkLoadTask?.cancel()
    artworkLoadTask = Task {
      let artwork = await artworkLoader(track)
      guard !Task.isCancelled else { return }
      nowPlayingInfoController.set([MPMediaItemPropertyArtwork: artwork])
    }
  }
}
