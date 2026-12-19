import Foundation

/// Keeps the resumable state in UserDefaults so a cold-start resume can restore the last session
/// without the JS runtime. Swift counterpart of Android's `PlaybackStateStore.kt`.
@MainActor
final class PlaybackPersistence {
  private let storage: Storage
  private nonisolated static let key = "playbackState.v1"
  private nonisolated static let queueKey = "playbackQueue.v1"
  private nonisolated static let clearGenerationKey = "playbackClearGeneration.v1"
  private let saveInterval: Duration
  private let snapshot: @MainActor () -> PersistedPlaybackState?
  private var periodicSave: Task<Void, Never>?

  /// - Parameter snapshot: The state to save; nil when there is nothing to resume.
  init(
    defaults: UserDefaults? = nil,
    saveInterval: Duration = .seconds(5),
    snapshot: @escaping @MainActor () -> PersistedPlaybackState?,
  ) {
    storage = Storage(defaults: defaults)
    self.saveInterval = saveInterval
    self.snapshot = snapshot
  }

  /// Writes the current snapshot; when `snapshot()` is nil, keeps the last saved state.
  func save() {
    guard let state = snapshot() else { return }
    storage.enqueue { defaults in
      guard let data = try? JSONEncoder().encode(state) else { return }
      defaults.set(data, forKey: Self.key)
    }
  }

  /// Writes the queue the snapshot's index points into; an empty queue keeps the last saved one.
  func saveQueue(_ tracks: [Track]) {
    guard !tracks.isEmpty else { return }
    let queue = tracks.map(JsonTrack.init(from:))
    storage.enqueue { defaults in
      guard let data = try? JSONEncoder().encode(queue) else { return }
      defaults.set(data, forKey: Self.queueKey)
    }
  }

  /// The saved session; a queue that won't decode loads as none, keeping the track.
  func load() async -> PersistedPlaybackState? {
    await withCheckedContinuation { continuation in
      storage.enqueue { defaults in
        guard let data = defaults.data(forKey: Self.key),
              var state = try? JSONDecoder().decode(PersistedPlaybackState.self, from: data)
        else {
          continuation.resume(returning: nil)
          return
        }
        state.queue = defaults.data(forKey: Self.queueKey).flatMap { try? JSONDecoder().decode([JsonTrack].self, from: $0) }
        continuation.resume(returning: state)
      }
    }
  }

  /// The saved session a restore or resume may load; nil when none is saved or its track is disabled.
  func loadSession() async -> PersistedPlaybackState? {
    guard let snapshot = await load(), snapshot.track.disabled != true else { return nil }
    return snapshot
  }

  var clearGeneration: Int {
    get async { await captureClearGeneration().value }
  }

  /// Claims the read's place among saves and clears before returning its result task.
  func captureClearGeneration() -> Task<Int, Never> {
    let (values, continuation) = AsyncStream<Int>.makeStream()
    storage.enqueue { defaults in
      continuation.yield(defaults.integer(forKey: Self.clearGenerationKey))
      continuation.finish()
    }
    return Task {
      var iterator = values.makeAsyncIterator()
      return await iterator.next()!
    }
  }

  func isCurrent(generation: Int) async -> Bool {
    while true {
      let epoch = Self.clearGeneration
      let current = await clearGeneration
      if epoch == Self.clearGeneration { return current == generation }
    }
  }

  private(set) static var clearGeneration = 0

  /// Enqueues deletion after prior saves; invalidates pending restores before returning.
  static func clear(defaults: UserDefaults? = nil) {
    clearGeneration += 1
    Storage(defaults: defaults).enqueue { defaults in
      defaults.set(defaults.integer(forKey: clearGenerationKey) + 1, forKey: clearGenerationKey)
      defaults.removeObject(forKey: key)
      defaults.removeObject(forKey: queueKey)
    }
  }

  private final class Storage: @unchecked Sendable {
    private static let queue = DispatchQueue(label: "com.audiobrowser.playback-persistence", qos: .utility)
    private static let standard = Storage(defaults: UserDefaults(suiteName: "com.audiobrowser.playback") ?? .standard)
    private let defaults: UserDefaults?

    init(defaults: UserDefaults?) { self.defaults = defaults }

    func enqueue(_ operation: @escaping @Sendable (UserDefaults) -> Void) {
      Self.queue.async { operation(self.defaults ?? Self.standard.defaults!) }
    }
  }

  /// Saves every `saveInterval` while `active`, and once when it turns false.
  func playIntentDidChange(active: Bool) {
    periodicSave?.cancel()
    periodicSave = nil
    guard active else {
      save()
      return
    }
    periodicSave = Task { [weak self, saveInterval] in
      while !Task.isCancelled {
        try? await Task.sleep(for: saveInterval)
        guard !Task.isCancelled else { return }
        self?.save()
      }
    }
  }

  /// The state a resume restores. A live stream keeps no position, and an ended track saves 0:
  /// at .ended the position is the duration, which would end again at once (Android:
  /// savePositionZero).
  static func snapshot(
    of track: Track,
    at index: Int,
    state: PlaybackState,
    position: TimeInterval,
    repeatMode: RepeatMode,
    shuffleEnabled: Bool,
    rate: Float,
  ) -> PersistedPlaybackState {
    PersistedPlaybackState(
      track: JsonTrack(from: track),
      positionMs: track.live == true ? nil : (state == .ended ? 0 : position * 1000),
      repeatMode: repeatMode.stringValue,
      shuffleEnabled: shuffleEnabled,
      playbackSpeed: rate,
      queueIndex: index,
    )
  }
}
