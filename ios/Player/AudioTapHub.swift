@preconcurrency import AVFoundation
import CoreMedia
import Foundation

/// Central single-engine registry and delivery coordinator isolating player tap hooks from subscriber lifetimes.
@available(macOS 15.0, iOS 18.0, visionOS 2.0, *)
final class AudioTapHub: @unchecked Sendable {
  static let shared = AudioTapHub(isSupported: AudioTapHub.defaultIsSupported)

  static let deliveryQueueLabel = "com.audiobrowser.audio-tap"

  static var defaultIsSupported: Bool { platformIsSupported }

  private static var platformIsSupported: Bool {
    #if os(iOS) && compiler(>=6.4)
      if #available(iOS 27.0, *) {
        return true
      }
    #endif
    return false
  }

  private struct ConsumerEntry {
    let id: UInt64
    weak var consumer: (any AudioTapConsumer)?
    var preparedSessionID: UInt64?
  }

  private struct EngineRegistration {
    let token: UInt64
    let onDemandChanged: @MainActor (Bool) -> Void
    var lastNotifiedDemand: Bool
  }

  private struct State {
    var nextID: UInt64 = 1
    var consumers: [ConsumerEntry] = []
    var engine: EngineRegistration?
    var activeSessionID: UInt64 = 0
    var activeEpoch: UInt64 = 0
    var preparedFormat: AVAudioFormat?
    var activeRing: AudioTapRingBuffer?
    var isTimerResumed = false
  }

  private struct PendingEngineNotification {
    let token: UInt64
    let onDemandChanged: @MainActor (Bool) -> Void
  }

  private struct DrainStep: @unchecked Sendable {
    let resetTargets: [any AudioTapConsumer]
    let prepareTargets: [any AudioTapConsumer]
    let prepareFormat: AVAudioFormat?
    let ring: AudioTapRingBuffer?
    let minimumEpoch: UInt64
    let sessionID: UInt64
  }

  private struct DeliveryTargets: @unchecked Sendable {
    let resetTargets: [any AudioTapConsumer]
    let prepareTargets: [any AudioTapConsumer]
    let prepareFormat: AVAudioFormat?
    let bufferTargets: [any AudioTapConsumer]
  }

  let isSupported: Bool

  private let lock = NSLock()
  private var state = State()
  private let deliveryQueue: DispatchQueue
  private let deliveryQueueKey = DispatchSpecificKey<Void>()
  private let drainTimer: DispatchSourceTimer

  init(isSupported: Bool) {
    self.isSupported = isSupported
    let queue = DispatchQueue(label: Self.deliveryQueueLabel, qos: .userInitiated)
    queue.setSpecific(key: deliveryQueueKey, value: ())
    deliveryQueue = queue

    let timer = DispatchSource.makeTimerSource(flags: [], queue: queue)
    timer.schedule(deadline: .now() + .milliseconds(10), repeating: .milliseconds(10), leeway: .milliseconds(2))
    drainTimer = timer
    timer.setEventHandler { [weak self] in
      self?.drain()
    }
  }

  deinit {
    lock.withLock {
      if !state.isTimerResumed {
        state.isTimerResumed = true
        drainTimer.resume()
      }
    }
    drainTimer.cancel()
  }

  var isOnDeliveryQueue: Bool {
    DispatchQueue.getSpecific(key: deliveryQueueKey) != nil
  }

  func subscribe(_ consumer: any AudioTapConsumer) -> AudioTapSubscription {
    guard isSupported else {
      return AudioTapSubscription {}
    }

    let (id, shouldDrain) = withStateSyncingDemand { state in
      let id = state.nextID
      state.nextID &+= 1
      state.consumers.append(ConsumerEntry(id: id, consumer: consumer))
      return (id, state.preparedFormat != nil)
    }

    if shouldDrain {
      triggerImmediateDrain()
    }

    return AudioTapSubscription { [weak self] in
      self?.unsubscribe(id: id)
    }
  }

  /// Registers the active tap engine. Refuses a second concurrent engine until the active one unregisters.
  func registerEngine(onDemandChanged: @escaping @MainActor (Bool) -> Void) -> (token: UInt64, hasConsumers: Bool)? {
    lock.withLock {
      guard state.engine == nil else { return nil }
      state.consumers.removeAll { $0.consumer == nil }
      let token = state.nextID
      state.nextID &+= 1
      let hasConsumers = isSupported && !state.consumers.isEmpty
      state.engine = EngineRegistration(
        token: token,
        onDemandChanged: onDemandChanged,
        lastNotifiedDemand: hasConsumers,
      )
      return (token, hasConsumers)
    }
  }

  func unregisterEngine(token: UInt64) {
    lock.withLock {
      if state.engine?.token == token {
        state.engine = nil
      }
    }
  }

  /// Starts a new tap session, invalidating any outgoing stream and queuing consumer resets if needed.
  func beginSession() -> UInt64 {
    let (sessionID, needsDrain) = withStateSyncingDemand { state in
      let needsReset = detachActiveSession(&state, invalidateRing: true)
      return (state.activeSessionID, needsReset)
    }
    if needsDrain {
      triggerImmediateDrain()
    }
    return sessionID
  }

  /// Allocates and activates a ring buffer for `sessionID` if current and demanded.
  func prepareSession(
    _ sessionID: UInt64,
    format: AVAudioFormat,
    maxFrames: AVAudioFrameCount,
    slotCount: Int = 32,
  ) -> AudioTapRingBuffer? {
    let shouldPrepare = withStateSyncingDemand { state in
      isSupported && state.activeSessionID == sessionID && !state.consumers.isEmpty
    }
    guard shouldPrepare else { return nil }

    let ring = AudioTapRingBuffer(format: format, maxFrames: maxFrames, slotCount: slotCount)
    guard ring.isValid else { return nil }

    let accepted = withStateSyncingDemand { state -> Bool in
      guard state.activeSessionID == sessionID, !state.consumers.isEmpty else { return false }
      state.preparedFormat = format
      state.activeRing = ring
      state.activeEpoch = ring.currentEpoch
      setTimerRunning(true, state: &state)
      return true
    }
    guard accepted else {
      ring.invalidate()
      return nil
    }
    triggerImmediateDrain()
    return ring
  }

  /// Ends `sessionID` and resets prepared consumers. Pass `invalidateRing: false` to keep the slab alive for `resumeSession`.
  func endSession(_ sessionID: UInt64, invalidateRing: Bool = true) {
    let needsDrain = withStateSyncingDemand { state -> Bool in
      guard state.activeSessionID == sessionID else { return false }
      return detachActiveSession(&state, invalidateRing: invalidateRing)
    }
    if needsDrain {
      triggerImmediateDrain()
    }
  }

  /// Starts a new session on the current ring (e.g. across seeks), skipping earlier-epoch slots.
  func restartSession(_ sessionID: UInt64) -> UInt64? {
    let restarted = withStateSyncingDemand { state -> UInt64? in
      guard isSupported, !state.consumers.isEmpty, state.activeSessionID == sessionID else { return nil }
      guard let ring = state.activeRing, state.preparedFormat != nil else { return nil }
      state.activeEpoch = ring.advanceEpoch()
      state.activeSessionID &+= 1
      return state.activeSessionID
    }
    if restarted != nil {
      triggerImmediateDrain()
    }
    return restarted
  }

  /// Starts a new session reusing an already-prepared ring buffer after a non-invalidating `endSession`.
  func resumeSession(ring: AudioTapRingBuffer, format: AVAudioFormat) -> UInt64? {
    let resumed = withStateSyncingDemand { state -> UInt64? in
      guard isSupported, !state.consumers.isEmpty, ring.isValid else { return nil }
      if state.activeRing !== ring {
        _ = detachActiveSession(&state, invalidateRing: true)
      }
      state.activeSessionID &+= 1
      state.activeRing = ring
      state.preparedFormat = format
      state.activeEpoch = ring.advanceEpoch()
      setTimerRunning(true, state: &state)
      return state.activeSessionID
    }
    if resumed != nil {
      triggerImmediateDrain()
    }
    return resumed
  }

  // MARK: - Private

  private func triggerImmediateDrain() {
    deliveryQueue.async { [weak self] in
      self?.drain()
    }
  }

  private func unsubscribe(id: UInt64) {
    withStateSyncingDemand { state in
      state.consumers.removeAll { $0.id == id }
    }
  }

  private func setTimerRunning(_ running: Bool, state: inout State) {
    if running, !state.isTimerResumed {
      state.isTimerResumed = true
      drainTimer.resume()
    } else if !running, state.isTimerResumed {
      state.isTimerResumed = false
      drainTimer.suspend()
    }
  }

  private func drain() {
    while true {
      let step = withStateSyncingDemand { state -> DrainStep in
        let (resetTargets, prepareTargets) = collectLifecycleTargets(&state)
        return DrainStep(
          resetTargets: resetTargets,
          prepareTargets: prepareTargets,
          prepareFormat: state.preparedFormat,
          ring: state.activeRing,
          minimumEpoch: state.activeEpoch,
          sessionID: state.activeSessionID,
        )
      }

      deliverLifecycle(resetTargets: step.resetTargets, prepareTargets: step.prepareTargets, format: step.prepareFormat)

      guard let ring = step.ring else { return }
      guard let (buffer, pts, droppedFrames) = ring.drainNext(minimumEpoch: step.minimumEpoch) else { return }

      let targets = withStateSyncingDemand { state -> DeliveryTargets? in
        guard state.activeSessionID == step.sessionID else { return nil }
        let (resetTargets, prepareTargets) = collectLifecycleTargets(&state)
        let bufferTargets = state.consumers.compactMap { entry -> (any AudioTapConsumer)? in
          guard entry.preparedSessionID == step.sessionID else { return nil }
          return entry.consumer
        }
        return DeliveryTargets(
          resetTargets: resetTargets,
          prepareTargets: prepareTargets,
          prepareFormat: state.preparedFormat,
          bufferTargets: bufferTargets,
        )
      }

      guard let targets else { return }
      deliverLifecycle(
        resetTargets: targets.resetTargets,
        prepareTargets: targets.prepareTargets,
        format: targets.prepareFormat,
      )
      for consumer in targets.bufferTargets {
        consumer.audioTapDidReceive(buffer: buffer, presentationTime: pts, droppedFrames: droppedFrames)
      }
    }
  }

  private func collectLifecycleTargets(
    _ state: inout State,
  ) -> (resetTargets: [any AudioTapConsumer], prepareTargets: [any AudioTapConsumer]) {
    var resetTargets: [any AudioTapConsumer] = []
    var prepareTargets: [any AudioTapConsumer] = []

    for index in state.consumers.indices {
      var entry = state.consumers[index]
      defer { state.consumers[index] = entry }
      guard let consumer = entry.consumer else { continue }

      if let previousSession = entry.preparedSessionID,
         previousSession != state.activeSessionID || state.preparedFormat == nil
      {
        entry.preparedSessionID = nil
        resetTargets.append(consumer)
      }
      if state.preparedFormat != nil, entry.preparedSessionID != state.activeSessionID {
        entry.preparedSessionID = state.activeSessionID
        prepareTargets.append(consumer)
      }
    }
    return (resetTargets, prepareTargets)
  }

  private func deliverLifecycle(
    resetTargets: [any AudioTapConsumer],
    prepareTargets: [any AudioTapConsumer],
    format: AVAudioFormat?,
  ) {
    for consumer in resetTargets {
      consumer.audioTapDidReset()
    }
    if let format {
      for consumer in prepareTargets {
        consumer.audioTapDidPrepare(format: format)
      }
    }
  }

  @discardableResult
  private func detachActiveSession(_ state: inout State, invalidateRing: Bool) -> Bool {
    let hadPreparedConsumers = state.consumers.contains { $0.preparedSessionID != nil && $0.consumer != nil }
    setTimerRunning(false, state: &state)
    if invalidateRing {
      state.activeRing?.invalidate()
    } else {
      _ = state.activeRing?.advanceEpoch()
    }
    state.activeRing = nil
    state.preparedFormat = nil
    state.activeEpoch = 0
    state.activeSessionID &+= 1
    return hadPreparedConsumers
  }

  private func withStateSyncingDemand<R>(_ body: (inout State) -> R) -> R {
    let (result, pending) = lock.withLock { () -> (R, PendingEngineNotification?) in
      let result = body(&state)
      state.consumers.removeAll { $0.consumer == nil }
      let desired = isSupported && !state.consumers.isEmpty
      let notification: PendingEngineNotification? =
        if let engine = state.engine, engine.lastNotifiedDemand != desired {
          PendingEngineNotification(token: engine.token, onDemandChanged: engine.onDemandChanged)
        } else {
          nil
        }
      return (result, notification)
    }

    if let pending {
      scheduleDemandNotification(token: pending.token, callback: pending.onDemandChanged)
    }
    return result
  }

  private func scheduleDemandNotification(
    token: UInt64,
    callback: @escaping @MainActor (Bool) -> Void,
  ) {
    Task { @MainActor [weak self] in
      guard let self else { return }
      guard let demand = self.takePendingDemandChange(forEngineToken: token) else { return }
      callback(demand)
    }
  }

  private func takePendingDemandChange(forEngineToken token: UInt64) -> Bool? {
    lock.withLock {
      state.consumers.removeAll { $0.consumer == nil }
      guard let engine = state.engine, engine.token == token else { return nil }
      let desired = isSupported && !state.consumers.isEmpty
      guard desired != engine.lastNotifiedDemand else { return nil }
      state.engine?.lastNotifiedDemand = desired
      return desired
    }
  }
}
