import Foundation
import Testing

@testable import AudioBrowserTestable

@Suite("Native bridge snapshots")
struct BridgePlayerStateTests {
  /// @canon spec-native-bridge-reads-do-not-wait-for-main
  @Test @MainActor
  func readsAndCommandsReturnWhileMainIsBusy() async {
    let state = BridgePlayerState()
    let finished = DispatchSemaphore(value: 0)
    let observed = BridgePlayerState()
    DispatchQueue.global().async {
      let volume = state.snapshot.volume
      state.enqueue {
        state.refresh(player: nil, repeatMode: .off, playWhenReady: false, volume: 0.25)
      }
      state.enqueue {
        observed.refresh(player: nil, repeatMode: .off, playWhenReady: false, volume: state.snapshot.volume)
      }
      #expect(volume == 1)
      finished.signal()
    }
    #expect(waitWhileMainIsBusy(finished) == .success)
    #expect(state.snapshot.volume == 1)
    await withCheckedContinuation { continuation in
      DispatchQueue.main.async { continuation.resume() }
    }
    #expect(observed.snapshot.volume == 0.25)
  }

  /// @canon spec-native-bridge-reads-do-not-wait-for-main
  @Test @MainActor
  func samplesProgressWithoutProgressEvents() async throws {
    let state = BridgePlayerState()
    let engine = MockPlayerEngine()
    let player = makePlayer(engine: engine)
    try player.setQueue([Track(id: "first", src: "https://example.com/a.mp3")])
    engine.emit(.itemPrepared(likelyToKeepUp: true))
    engine.currentTime = 3
    engine.duration = 90
    engine.bufferedPosition = 12
    state.startSampling {
      state.refresh(player: player, repeatMode: .off, playWhenReady: false, volume: Double(engine.volume))
    }
    defer { state.stopSampling() }
    #expect(state.snapshot.position == 3)
    engine.currentTime = 8
    engine.bufferedPosition = 18
    engine.volume = 0.3
    try await withinTimeLimit {
      while state.snapshot.position != 8 {
        try await Task.sleep(for: .milliseconds(10))
      }
    }
    #expect(state.snapshot.duration == 90)
    #expect(state.snapshot.buffered == 18)
    #expect(abs(state.snapshot.volume - 0.3) < 0.0001)
    state.stopSampling()
    engine.currentTime = 20
    try await Task.sleep(for: .milliseconds(120))
    #expect(state.snapshot.position == 8)
  }

  /// @canon spec-native-bridge-reads-do-not-wait-for-main
  @Test @MainActor
  func refreshIncludesNativeQueueAndTransportChanges() throws {
    let state = BridgePlayerState()
    let player = makePlayer()
    try player.setQueue([Track(id: "first", src: "https://example.com/a.mp3")])
    player.rate = 1.5
    player.shuffleEnabled = true
    state.refresh(player: player, repeatMode: .track, playWhenReady: true, volume: 0.4)
    let first = state.snapshot
    #expect(first.tracks.map(\.id) == ["first"])
    #expect(first.activeIndex == 0)
    #expect(first.rate == 1.5)
    #expect(first.shuffleEnabled)
    #expect(first.repeatMode == .track)
    #expect(first.playWhenReady)
    #expect(first.volume == 0.4)
    try player.setQueue([Track(id: "second", src: "https://example.com/b.mp3")])
    state.refresh(player: player, repeatMode: .off, playWhenReady: false, volume: 1)
    #expect(state.snapshot.tracks.map(\.id) == ["second"])
    #expect(state.snapshot.queueVersion != first.queueVersion)
    #expect(first.tracks.map(\.id) == ["first"])
    state.refresh(player: nil, repeatMode: .off, playWhenReady: false, volume: 1)
    #expect(state.snapshot.tracks.isEmpty)
    #expect(state.snapshot.playback.state == .none)
  }
}

private func waitWhileMainIsBusy(_ semaphore: DispatchSemaphore) -> DispatchTimeoutResult {
  semaphore.wait(timeout: .now() + 1)
}
