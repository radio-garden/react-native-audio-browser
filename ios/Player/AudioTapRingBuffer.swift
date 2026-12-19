@preconcurrency import AVFoundation
import CoreMedia
import Foundation
import Synchronization

/// Lock-free single-producer single-consumer ring buffer for uncompressed LPCM audio planes.
/// Writes copy samples and slot metadata into one pre-allocated slab without locking, allocating
/// or blocking; overflow frames drop and are reported on the next written buffer in the same epoch.
@available(macOS 15.0, iOS 18.0, visionOS 2.0, *)
final class AudioTapRingBuffer: @unchecked Sendable {
  private struct SlotMeta {
    var frameCount: AVAudioFrameCount
    var presentationTime: CMTime
    var droppedFrames: AVAudioFrameCount
    var sessionEpoch: UInt64
  }

  let format: AVAudioFormat
  let maxFrames: AVAudioFrameCount
  let slotCount: Int

  private let planeCount: Int
  private let bytesPerFramePerPlane: Int
  private let bytesPerPlaneSlot: Int
  private let slabRaw: UnsafeMutableRawPointer?
  private let slotMeta: UnsafeMutablePointer<SlotMeta>?
  private let sampleBytes: UnsafeMutableRawPointer?

  private let readIndex = Atomic<UInt64>(0)
  private let writeIndex = Atomic<UInt64>(0)
  private let invalidated: Atomic<Bool>
  private let capturing = Atomic<Bool>(true)
  private let sessionEpoch = Atomic<UInt64>(0)
  // Producer-only packed (UInt32 epoch << 32 | UInt32 pendingDrops), stored as let to avoid exclusivity checks.
  private let producerDropState = Atomic<UInt64>(0)
  private let totalDroppedFramesCount = Atomic<UInt64>(0)

  var isValid: Bool {
    slabRaw != nil
  }

  var totalDroppedFrames: UInt64 {
    totalDroppedFramesCount.load(ordering: .relaxed)
  }

  var currentEpoch: UInt64 {
    sessionEpoch.load(ordering: .acquiring)
  }

  init(
    format: AVAudioFormat,
    maxFrames: AVAudioFrameCount,
    slotCount: Int = 32,
  ) {
    self.format = format
    self.maxFrames = maxFrames
    self.slotCount = max(1, slotCount)

    let asbd = format.streamDescription.pointee
    let planes = format.isInterleaved ? 1 : Int(format.channelCount)
    let bytesPerFrame = Int(asbd.mBytesPerFrame)
    let perPlaneResult = Int(exactly: maxFrames)?.multipliedReportingOverflow(by: bytesPerFrame)
    let perPlaneSlot = perPlaneResult.flatMap { $0.overflow ? nil : $0.partialValue } ?? 0

    planeCount = planes
    bytesPerFramePerPlane = bytesPerFrame
    bytesPerPlaneSlot = perPlaneSlot

    let isLPCM = asbd.mFormatID == kAudioFormatLinearPCM && format.commonFormat != .otherFormat
    let validPlanes = isLPCM && planes > 0 && bytesPerFrame > 0 && maxFrames > 0 && perPlaneResult?.overflow == false
    let metaBytes = self.slotCount.multipliedReportingOverflow(by: MemoryLayout<SlotMeta>.stride)
    let metaAlignAdd = metaBytes.partialValue.addingReportingOverflow(15)
    let alignedMetaBytes = metaAlignAdd.partialValue & ~15
    let slotsTimesPlanes = self.slotCount.multipliedReportingOverflow(by: planes)
    let sampleByteCount = slotsTimesPlanes.partialValue.multipliedReportingOverflow(by: perPlaneSlot)
    let totalBytes = alignedMetaBytes.addingReportingOverflow(sampleByteCount.partialValue)

    let validGeometry = validPlanes
      && !metaBytes.overflow
      && !metaAlignAdd.overflow
      && !slotsTimesPlanes.overflow
      && !sampleByteCount.overflow
      && !totalBytes.overflow
      && totalBytes.partialValue > 0

    if validGeometry {
      let raw = UnsafeMutableRawPointer.allocate(byteCount: totalBytes.partialValue, alignment: 16)
      let boundMeta = raw.bindMemory(to: SlotMeta.self, capacity: self.slotCount)
      boundMeta.initialize(
        repeating: SlotMeta(frameCount: 0, presentationTime: .invalid, droppedFrames: 0, sessionEpoch: 0),
        count: self.slotCount,
      )
      slabRaw = raw
      slotMeta = boundMeta
      sampleBytes = raw.advanced(by: alignedMetaBytes)
    } else {
      slabRaw = nil
      slotMeta = nil
      sampleBytes = nil
    }
    invalidated = Atomic(!validGeometry)
  }

  deinit {
    slotMeta?.deinitialize(count: slotCount)
    slabRaw?.deallocate()
  }

  /// Copies `frameCount` frames from `bufferList` into the next free slot. Drops without locking,
  /// allocating or blocking when full, invalidated, capture-paused, malformed, or outside `1...maxFrames`.
  @discardableResult
  func write(
    bufferList: UnsafePointer<AudioBufferList>,
    frameCount: AVAudioFrameCount,
    presentationTime: CMTime,
  ) -> Bool {
    guard frameCount > 0, frameCount <= maxFrames else { return false }
    guard let slotMeta, let sampleBytes, !invalidated.load(ordering: .acquiring) else { return false }
    guard capturing.load(ordering: .acquiring) else { return false }

    let srcList = UnsafeMutableAudioBufferListPointer(UnsafeMutablePointer(mutating: bufferList))
    guard srcList.count == planeCount else { return false }

    let bytesToCopy = Int(frameCount) * bytesPerFramePerPlane
    for plane in 0 ..< planeCount {
      guard srcList[plane].mData != nil, Int(srcList[plane].mDataByteSize) >= bytesToCopy else {
        return false
      }
    }

    let epoch = sessionEpoch.load(ordering: .acquiring)
    let epochTag = UInt64(UInt32(truncatingIfNeeded: epoch)) << 32
    let rawDropState = producerDropState.load(ordering: .relaxed)
    let currentDrops: UInt64 = (rawDropState & 0xFFFF_FFFF_0000_0000) == epochTag ? (rawDropState & 0xFFFF_FFFF) : 0

    let w = writeIndex.load(ordering: .relaxed)
    let r = readIndex.load(ordering: .acquiring)
    if w &- r >= UInt64(slotCount) {
      let nextDrops = min(currentDrops + UInt64(frameCount), UInt64(AVAudioFrameCount.max))
      producerDropState.store(epochTag | nextDrops, ordering: .relaxed)
      totalDroppedFramesCount.wrappingAdd(UInt64(frameCount), ordering: .relaxed)
      return false
    }

    let slotIndex = Int(w % UInt64(slotCount))
    let baseSampleOffset = slotIndex * planeCount * bytesPerPlaneSlot
    for plane in 0 ..< planeCount {
      let srcData = srcList[plane].mData!
      let dstPtr = sampleBytes.advanced(by: baseSampleOffset + plane * bytesPerPlaneSlot)
      memcpy(dstPtr, srcData, bytesToCopy)
    }

    producerDropState.store(epochTag, ordering: .relaxed)
    let slotDropped = AVAudioFrameCount(clamping: currentDrops)

    slotMeta.advanced(by: slotIndex).pointee = SlotMeta(
      frameCount: frameCount,
      presentationTime: presentationTime,
      droppedFrames: slotDropped,
      sessionEpoch: epoch,
    )

    writeIndex.store(w &+ 1, ordering: .releasing)
    return true
  }

  /// Drains the next slot at or after `minimumEpoch` into a newly allocated `AVAudioPCMBuffer`.
  func drainNext(minimumEpoch: UInt64 = 0) -> (buffer: AVAudioPCMBuffer, presentationTime: CMTime, droppedFrames: AVAudioFrameCount)? {
    guard let slotMeta, let sampleBytes, !invalidated.load(ordering: .acquiring) else { return nil }

    var r = readIndex.load(ordering: .relaxed)
    let w = writeIndex.load(ordering: .acquiring)
    while w &- r > 0 {
      let slotIndex = Int(r % UInt64(slotCount))
      let meta = slotMeta.advanced(by: slotIndex).pointee
      if meta.sessionEpoch < minimumEpoch {
        r &+= 1
        readIndex.store(r, ordering: .releasing)
        continue
      }

      guard let pcmBuffer = AVAudioPCMBuffer(pcmFormat: format, frameCapacity: meta.frameCount) else {
        return nil
      }
      pcmBuffer.frameLength = meta.frameCount

      let dstList = UnsafeMutableAudioBufferListPointer(pcmBuffer.mutableAudioBufferList)
      let bytesToCopy = Int(meta.frameCount) * bytesPerFramePerPlane
      let baseSampleOffset = slotIndex * planeCount * bytesPerPlaneSlot
      let copyPlanes = min(planeCount, dstList.count)
      for plane in 0 ..< copyPlanes {
        guard let dstData = dstList[plane].mData else { continue }
        let byteCount = min(bytesToCopy, Int(dstList[plane].mDataByteSize))
        let srcPtr = sampleBytes.advanced(by: baseSampleOffset + plane * bytesPerPlaneSlot)
        memcpy(dstData, srcPtr, byteCount)
        dstList[plane].mDataByteSize = UInt32(byteCount)
      }

      readIndex.store(r &+ 1, ordering: .releasing)

      guard !invalidated.load(ordering: .acquiring) else { return nil }
      return (pcmBuffer, meta.presentationTime, meta.droppedFrames)
    }
    return nil
  }

  func setCapturing(_ enabled: Bool) {
    capturing.store(enabled, ordering: .releasing)
  }

  @discardableResult
  func advanceEpoch() -> UInt64 {
    sessionEpoch.wrappingAdd(1, ordering: .releasing).newValue
  }

  func invalidate() {
    invalidated.store(true, ordering: .releasing)
  }
}
