@testable import AudioBrowserTestable
import AVFoundation
import Testing

/// What the tap does to Float32 non-interleaved audio, one buffer per channel, in each mode.
@Suite("ChannelModeTap - apply")
struct ChannelModeTapTests {
  /// Applies `mode` to two frames per channel and returns each channel's samples.
  private func apply(_ mode: ChannelMode, to channels: [[Float]]) -> [[Float]] {
    let list = AudioBufferList.allocate(maximumBuffers: channels.count)
    defer {
      for buffer in list {
        buffer.mData?.deallocate()
      }
      free(list.unsafeMutablePointer)
    }
    for (index, samples) in channels.enumerated() {
      let data = UnsafeMutablePointer<Float>.allocate(capacity: samples.count)
      data.initialize(from: samples, count: samples.count)
      list[index] = AudioBuffer(
        mNumberChannels: 1, mDataByteSize: UInt32(samples.count * MemoryLayout<Float>.size), mData: data,
      )
    }
    ChannelModeTap.apply(mode, to: list, frames: channels[0].count)
    return list.map { buffer in
      let data = buffer.mData!.assumingMemoryBound(to: Float.self)
      return Array(UnsafeBufferPointer(start: data, count: Int(buffer.mDataByteSize) / MemoryLayout<Float>.size))
    }
  }

  private let stereo: [[Float]] = [[0.1, 0.3], [-0.2, -0.4]]

  /// @canon spec-stereo-plays-the-source-unchanged
  @Test
  func stereoPlaysTheSourceUnchanged() {
    #expect(apply(.stereo, to: stereo) == stereo)
  }

  /// @canon spec-left-and-right-play-one-channel-in-both-ears
  @Test
  func leftAndRightPlayTheChosenChannelInBoth() {
    #expect(apply(.left, to: stereo) == [[0.1, 0.3], [0.1, 0.3]])
    #expect(apply(.right, to: stereo) == [[-0.2, -0.4], [-0.2, -0.4]])
  }

  /// @canon spec-a-wider-source-plays-its-first-two-channels
  @Test
  func aSourceWithMoreThanTwoChannelsPlaysOnlyTheChosenOneOfItsFirstTwo() {
    let quad: [[Float]] = [[1, 5], [2, 6], [3, 7], [4, 8]]

    #expect(apply(.right, to: quad) == [[2, 6], [2, 6], [0, 0], [0, 0]])
    #expect(apply(.stereo, to: quad) == quad)
  }

  /// @canon spec-a-mono-source-plays-the-same-in-every-mode
  @Test
  func aMonoSourcePlaysUnchanged() {
    #expect(apply(.right, to: [[0.5, 0.25]]) == [[0.5, 0.25]])
  }
}
