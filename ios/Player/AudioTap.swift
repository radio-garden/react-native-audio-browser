@preconcurrency import AVFoundation
import CoreMedia
import Foundation
import os

/// Receives decoded PCM buffers and stream lifecycle events from the active player.
public protocol AudioTapConsumer: AnyObject, Sendable {
  /// Called on `com.audiobrowser.audio-tap` before any buffer for the active stream.
  func audioTapDidPrepare(format: AVAudioFormat)

  /// Called on `com.audiobrowser.audio-tap` with decoded LPCM samples for the active stream.
  /// - Parameters:
  ///   - buffer: Shared read-only buffer across all live consumers; do not mutate in place.
  ///   - presentationTime: Presentation timestamp of the first sample frame in `buffer`.
  ///   - droppedFrames: Frames dropped before `buffer` because a slow consumer filled the shared ring buffer.
  func audioTapDidReceive(
    buffer: AVAudioPCMBuffer,
    presentationTime: CMTime,
    droppedFrames: AVAudioFrameCount,
  )

  /// Called on `com.audiobrowser.audio-tap` when the tapped stream ends, seeks, changes or detaches.
  /// Pausing causes a gap in buffer delivery with no reset event.
  func audioTapDidReset()
}

/// Token keeping an `AudioTap` subscription alive until cancelled or released.
public final class AudioTapSubscription: Sendable {
  private let cancelHandler: OSAllocatedUnfairLock<(@Sendable () -> Void)?>

  init(onCancel: @escaping @Sendable () -> Void) {
    cancelHandler = OSAllocatedUnfairLock(initialState: onCancel)
  }

  /// Detaches the consumer. Safe to call more than once.
  public func cancel() {
    let handler = cancelHandler.withLock { handler -> (@Sendable () -> Void)? in
      let current = handler
      handler = nil
      return current
    }
    handler?()
  }

  deinit {
    cancel()
  }
}

/// Process-wide registry for native PCM audio tap consumers.
public enum AudioTap {
  /// True only when built with the iOS 27 SDK and running on iOS 27.0 or later.
  public static var isSupported: Bool {
    if #available(macOS 15.0, iOS 18.0, visionOS 2.0, *) {
      return AudioTapHub.shared.isSupported
    }
    return false
  }

  /// Subscribes `consumer` weakly. Retain both `consumer` and the returned token to keep receiving;
  /// below iOS 27 this returns an inert token and never touches playback.
  /// All consumers share one bounded ring and delivery queue, so one slow consumer can cause overflow
  /// drops for every subscriber.
  public static func subscribe(_ consumer: any AudioTapConsumer) -> AudioTapSubscription {
    if #available(macOS 15.0, iOS 18.0, visionOS 2.0, *) {
      return AudioTapHub.shared.subscribe(consumer)
    }
    return AudioTapSubscription {}
  }
}
