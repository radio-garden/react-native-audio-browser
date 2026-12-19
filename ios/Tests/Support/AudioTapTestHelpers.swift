@preconcurrency import AVFoundation
import CoreMedia
import Foundation
import Testing

@testable import AudioBrowserTestable

enum TapEvent: Equatable, Sendable {
  case prepare(sampleRate: Double, channels: AVAudioChannelCount, commonFormat: AVAudioCommonFormat, interleaved: Bool)
  case buffer(
    frameLength: AVAudioFrameCount,
    ptsValue: CMTimeValue,
    ptsTimescale: CMTimeScale,
    firstSampleL: Float,
    firstSampleR: Float,
    droppedFrames: AVAudioFrameCount = 0,
  )
  case reset
}

final class EventLog<Event: Sendable>: @unchecked Sendable {
  private let lock = NSLock()
  private var _entries: [Event] = []
  private var waiters: [(id: UUID, count: Int, continuation: CheckedContinuation<Void, Error>)] = []

  var entries: [Event] {
    lock.withLock { _entries }
  }

  func append(_ event: Event, onLockedAppend: (() -> Void)? = nil) {
    let ready: [CheckedContinuation<Void, Error>] = lock.withLock {
      _entries.append(event)
      onLockedAppend?()
      let count = _entries.count
      var toResume: [CheckedContinuation<Void, Error>] = []
      waiters.removeAll { waiter in
        if count >= waiter.count {
          toResume.append(waiter.continuation)
          return true
        }
        return false
      }
      return toResume
    }
    for continuation in ready {
      continuation.resume()
    }
  }

  func waitForCount(_ target: Int, sourceLocation: SourceLocation = #_sourceLocation) async throws {
    try await withinTimeLimit(.seconds(5), sourceLocation: sourceLocation) {
      if self.lock.withLock({ self._entries.count >= target }) { return }
      let waiterID = UUID()
      try await withTaskCancellationHandler(operation: {
        try await withCheckedThrowingContinuation { continuation in
          self.lock.withLock {
            if self._entries.count >= target {
              continuation.resume()
            } else if Task.isCancelled {
              continuation.resume(throwing: CancellationError())
            } else {
              self.waiters.append((waiterID, target, continuation))
            }
          }
        }
      }, onCancel: {
        let cancelled = self.lock.withLock { () -> CheckedContinuation<Void, Error>? in
          guard let idx = self.waiters.firstIndex(where: { $0.id == waiterID }) else { return nil }
          return self.waiters.remove(at: idx).continuation
        }
        cancelled?.resume(throwing: CancellationError())
      })
    }
  }
}

@available(macOS 15.0, iOS 18.0, *)
final class RecordingConsumer: AudioTapConsumer, @unchecked Sendable {
  private let log = EventLog<TapEvent>()
  private let flagLock = NSLock()
  private var _isMainThreadFlags: [Bool] = []
  private var _onDeliveryQueueFlags: [Bool] = []
  private var _onWriterQueueFlags: [Bool] = []
  private weak var expectedHub: AudioTapHub?
  private let forbiddenWriterQueueKey: DispatchSpecificKey<Void>?
  var onReceiveHook: (@Sendable () -> Void)?

  init(hub: AudioTapHub? = nil, forbiddenWriterQueueKey: DispatchSpecificKey<Void>? = nil) {
    expectedHub = hub
    self.forbiddenWriterQueueKey = forbiddenWriterQueueKey
  }

  var events: [TapEvent] {
    log.entries
  }

  var isMainThreadFlags: [Bool] {
    flagLock.withLock { _isMainThreadFlags }
  }

  var onDeliveryQueueFlags: [Bool] {
    flagLock.withLock { _onDeliveryQueueFlags }
  }

  var onWriterQueueFlags: [Bool] {
    flagLock.withLock { _onWriterQueueFlags }
  }

  func audioTapDidPrepare(format: AVAudioFormat) {
    record(
      .prepare(
        sampleRate: format.sampleRate,
        channels: format.channelCount,
        commonFormat: format.commonFormat,
        interleaved: format.isInterleaved,
      ),
    )
  }

  func audioTapDidReceive(
    buffer: AVAudioPCMBuffer,
    presentationTime: CMTime,
    droppedFrames: AVAudioFrameCount,
  ) {
    onReceiveHook?()
    let (sampleL, sampleR) = readFirstFrame(buffer)
    record(
      .buffer(
        frameLength: buffer.frameLength,
        ptsValue: presentationTime.value,
        ptsTimescale: presentationTime.timescale,
        firstSampleL: sampleL,
        firstSampleR: sampleR,
        droppedFrames: droppedFrames,
      ),
    )
  }

  func audioTapDidReset() {
    record(.reset)
  }

  func waitForEventCount(_ target: Int, sourceLocation: SourceLocation = #_sourceLocation) async throws {
    try await log.waitForCount(target, sourceLocation: sourceLocation)
  }

  private func record(_ event: TapEvent) {
    let onMain = Thread.isMainThread
    let onDeliveryQueue = expectedHub?.isOnDeliveryQueue ?? false
    let onWriterQueue = forbiddenWriterQueueKey.map { DispatchQueue.getSpecific(key: $0) != nil } ?? false
    log.append(event) {
      self.flagLock.withLock {
        self._isMainThreadFlags.append(onMain)
        self._onDeliveryQueueFlags.append(onDeliveryQueue)
        self._onWriterQueueFlags.append(onWriterQueue)
      }
    }
  }

  private func readFirstFrame(_ buffer: AVAudioPCMBuffer) -> (Float, Float) {
    guard buffer.frameLength > 0 else { return (0, 0) }
    if let floatData = buffer.floatChannelData {
      if buffer.format.isInterleaved {
        let count = Int(buffer.format.channelCount)
        let l = floatData[0][0]
        let r = count > 1 ? floatData[0][1] : l
        return (l, r)
      } else {
        let l = floatData[0][0]
        let r = buffer.format.channelCount > 1 ? floatData[1][0] : l
        return (l, r)
      }
    }
    if let int16Data = buffer.int16ChannelData {
      if buffer.format.isInterleaved {
        let count = Int(buffer.format.channelCount)
        let l = Float(int16Data[0][0]) / 32768.0
        let r = count > 1 ? Float(int16Data[0][1]) / 32768.0 : l
        return (l, r)
      } else {
        let l = Float(int16Data[0][0]) / 32768.0
        let r = buffer.format.channelCount > 1 ? Float(int16Data[1][0]) / 32768.0 : l
        return (l, r)
      }
    }
    return (0, 0)
  }
}

final class DemandRecorder: @unchecked Sendable {
  private let log = EventLog<Bool>()

  var entries: [Bool] {
    log.entries
  }

  func record(_ value: Bool) {
    log.append(value)
  }

  func waitForCount(_ target: Int, sourceLocation: SourceLocation = #_sourceLocation) async throws {
    try await log.waitForCount(target, sourceLocation: sourceLocation)
  }
}

func makePCMBuffer(
  format: AVAudioFormat,
  frames: AVAudioFrameCount,
  leftValue: Float,
  rightValue: Float,
) -> AVAudioPCMBuffer {
  let buffer = AVAudioPCMBuffer(pcmFormat: format, frameCapacity: frames)!
  buffer.frameLength = frames
  if let floatData = buffer.floatChannelData {
    if format.isInterleaved {
      let channels = Int(format.channelCount)
      for i in 0 ..< Int(frames) {
        floatData[0][i * channels] = leftValue
        if channels > 1 {
          floatData[0][i * channels + 1] = rightValue
        }
      }
    } else {
      for i in 0 ..< Int(frames) {
        floatData[0][i] = leftValue
        if format.channelCount > 1 {
          floatData[1][i] = rightValue
        }
      }
    }
  } else if let int16Data = buffer.int16ChannelData {
    let l16 = Int16((leftValue * 32767.0).rounded())
    let r16 = Int16((rightValue * 32767.0).rounded())
    if format.isInterleaved {
      let channels = Int(format.channelCount)
      for i in 0 ..< Int(frames) {
        int16Data[0][i * channels] = l16
        if channels > 1 {
          int16Data[0][i * channels + 1] = r16
        }
      }
    } else {
      for i in 0 ..< Int(frames) {
        int16Data[0][i] = l16
        if format.channelCount > 1 {
          int16Data[1][i] = r16
        }
      }
    }
  }
  return buffer
}

func standardFloatFormat(sampleRate: Double = 48_000, channels: AVAudioChannelCount = 2) -> AVAudioFormat {
  AVAudioFormat(commonFormat: .pcmFormatFloat32, sampleRate: sampleRate, channels: channels, interleaved: false)!
}
