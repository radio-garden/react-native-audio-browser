@preconcurrency import AVFoundation
import CoreMedia
import Foundation
import os

/// Subscription token returned across the Objective-C `RNABAudioTap` boundary.
@objc(RNABAudioTapSubscriptionBridge)
public final class RNABAudioTapSubscriptionBridge: NSObject, Sendable {
  private struct ActiveSubscription {
    let subscription: AudioTapSubscription
    let adapter: ObjCAudioTapAdapter
  }

  private let state: OSAllocatedUnfairLock<ActiveSubscription?>

  fileprivate init(subscription: AudioTapSubscription, adapter: ObjCAudioTapAdapter) {
    state = OSAllocatedUnfairLock(initialState: ActiveSubscription(subscription: subscription, adapter: adapter))
  }

  /// Detaches the underlying `AudioTap` subscription. Safe to call repeatedly.
  @objc public func cancel() {
    let active = state.withLock { current -> ActiveSubscription? in
      let existing = current
      current = nil
      return existing
    }
    active?.subscription.cancel()
  }

  deinit {
    cancel()
  }
}

/// Objective-C runtime bridge backing `RNABAudioTap.h`.
@objc(RNABAudioTapBridge)
public final class RNABAudioTapBridge: NSObject {
  @objc public static var isSupported: Bool {
    AudioTap.isSupported
  }

  /// Subscribes forwarding closures owned by the returned token.
  @objc(subscribeOnPrepare:onReceive:onReset:)
  public static func subscribe(
    onPrepare: @escaping @Sendable (AVAudioFormat) -> Void,
    onReceive: @escaping @Sendable (AVAudioPCMBuffer, CMTime, AVAudioFrameCount) -> Void,
    onReset: @escaping @Sendable () -> Void,
  ) -> RNABAudioTapSubscriptionBridge {
    let adapter = ObjCAudioTapAdapter(onPrepare: onPrepare, onReceive: onReceive, onReset: onReset)
    let subscription = AudioTap.subscribe(adapter)
    return RNABAudioTapSubscriptionBridge(subscription: subscription, adapter: adapter)
  }
}

private final class ObjCAudioTapAdapter: AudioTapConsumer {
  private let onPrepare: @Sendable (AVAudioFormat) -> Void
  private let onReceive: @Sendable (AVAudioPCMBuffer, CMTime, AVAudioFrameCount) -> Void
  private let onReset: @Sendable () -> Void

  init(
    onPrepare: @escaping @Sendable (AVAudioFormat) -> Void,
    onReceive: @escaping @Sendable (AVAudioPCMBuffer, CMTime, AVAudioFrameCount) -> Void,
    onReset: @escaping @Sendable () -> Void,
  ) {
    self.onPrepare = onPrepare
    self.onReceive = onReceive
    self.onReset = onReset
  }

  func audioTapDidPrepare(format: AVAudioFormat) {
    onPrepare(format)
  }

  func audioTapDidReceive(buffer: AVAudioPCMBuffer, presentationTime: CMTime, droppedFrames: AVAudioFrameCount) {
    onReceive(buffer, presentationTime, droppedFrames)
  }

  func audioTapDidReset() {
    onReset()
  }
}
