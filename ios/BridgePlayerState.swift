import Foundation

#if canImport(NitroModules)
  import NitroModules
#endif

struct BridgePlayerSnapshot {
  var position = 0.0
  var duration = 0.0
  var buffered = 0.0
  var playback = Playback(state: .none, error: nil)
  var playing = PlayingState(playing: false, buffering: false)
  var playWhenReady = false
  var repeatMode = RepeatMode.off
  var shuffleEnabled = false
  var volume = 1.0
  var rate = 1.0
  var tracks: [Track] = []
  var queueVersion = -1
  var activeIndex: Double?
}

final class BridgePlayerState: @unchecked Sendable {
  @Guarded private(set) var snapshot = BridgePlayerSnapshot()
  private var timer: DispatchSourceTimer?

  @MainActor
  func startSampling(_ refresh: @escaping @MainActor @Sendable () -> Void) {
    stopSampling()
    refresh()
    let timer = DispatchSource.makeTimerSource(queue: .main)
    timer.schedule(deadline: .now() + .milliseconds(50), repeating: .milliseconds(50))
    timer.setEventHandler { MainActor.assumeIsolated { refresh() } }
    self.timer = timer
    timer.resume()
  }

  @MainActor
  func stopSampling() {
    timer?.cancel()
    timer = nil
  }

  deinit { timer?.cancel() }

  @MainActor
  func refresh(player: Player?, repeatMode: RepeatMode, playWhenReady: Bool, volume: Double) {
    var next = BridgePlayerSnapshot()
    next.repeatMode = repeatMode
    next.playWhenReady = playWhenReady
    next.volume = volume
    if let player {
      next.position = player.currentTime
      next.duration = player.duration
      next.buffered = player.bufferedPosition
      next.playback = player.getPlayback()
      next.playing = player.playingState
      next.shuffleEnabled = player.shuffleEnabled
      next.rate = Double(player.rate)
      next.queueVersion = player.queueVersion
      let previous = snapshot
      next.tracks = previous.queueVersion == next.queueVersion ? previous.tracks : player.tracks
      let index = player.queue.currentIndex
      next.activeIndex = index >= 0 ? Double(index) : nil
    }
    snapshot = next
  }

  func enqueue(_ work: @escaping @MainActor @Sendable () -> Void) {
    DispatchQueue.main.async { MainActor.assumeIsolated { work() } }
  }
}
