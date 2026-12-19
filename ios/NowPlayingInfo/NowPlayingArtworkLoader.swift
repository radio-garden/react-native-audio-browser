import Foundation
import MediaPlayer
import NitroModules
import os.log
import UIKit

/// Fetches and sizes now-playing artwork for `NowPlayingUpdater` so UIKit/Kingfisher stay out of
/// the cross-platform `AudioBrowserTestable` target.
@MainActor
enum NowPlayingArtworkLoader {
  private static let logger = Logger(subsystem: "com.audiobrowser", category: "NowPlayingUpdater")

  /// With no foreground scene (headless CarPlay) the cap stands in: every current device exceeds
  /// it, and it only sizes the request.
  private static var artworkPixelWidth: CGFloat {
    guard let screen = UIApplication.shared.activeWindowScene?.screen else {
      return maxArtworkPixelWidth
    }
    return min(screen.bounds.width * screen.scale, maxArtworkPixelWidth)
  }

  /// Matches the Kotlin side's `artworkSizePx`.
  private static let maxArtworkPixelWidth: CGFloat = 1200

  static func load(
    for track: Track,
    resolveUrl: (Track, ImageContext?) async -> ImageSource?,
  ) async -> MPMediaItemArtwork? {
    // Now-playing has no appearance to key off, so a light/dark pair collapses to its dark URL
    // (see `Variant_String_ArtworkVariants.url`).
    let artworkUrl = track.artworkSource?.uri ?? track.artwork?.url
    logger.debug("loadArtwork: \(track.title), artworkUrl: \(artworkUrl ?? "nil")")

    let artworkSize = artworkPixelWidth
    let nowPlayingSize = ImageContext(width: artworkSize, height: artworkSize)
    let pixelSlot = (size: CGSize(width: artworkSize, height: artworkSize), scale: CGFloat(1))

    let image: UIImage?
    if let imageSource = await resolveUrl(track, nowPlayingSize) {
      guard !Task.isCancelled else { return nil }
      logger.debug("loadArtwork: using resolved URL: \(imageSource.uri)")
      image = await ArtworkImageFetcher.fetchImage(from: imageSource, slot: pixelSlot, onCanvas: false, waitsForConnectivity: true)
    } else {
      guard !Task.isCancelled else { return nil }
      if let source = track.artworkImageSource {
        image = await ArtworkImageFetcher.fetchImage(from: source, slot: pixelSlot, onCanvas: false, waitsForConnectivity: true)
      } else {
        image = nil
      }
    }

    guard !Task.isCancelled else { return nil }

    guard let image else {
      logger.debug("loadArtwork: no image loaded")
      return nil
    }
    logger.debug("loadArtwork: loaded image \(image.size.width)x\(image.size.height)")
    // MediaPlayer calls the handler on a background queue; `@Sendable` drops the inherited
    // @MainActor isolation.
    return MPMediaItemArtwork(boundsSize: image.size) { @Sendable _ in image }
  }
}
