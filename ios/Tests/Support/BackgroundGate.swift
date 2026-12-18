import Foundation
import os
import Testing

final class BackgroundGate: Sendable {
  private let started = OSAllocatedUnfairLock(initialState: false)
  private let released = DispatchSemaphore(value: 0)

  func hold() {
    #expect(!Thread.isMainThread)
    started.withLock { $0 = true }
    #expect(released.wait(timeout: .now() + 3) == .success)
  }

  func release() { released.signal() }

  @MainActor
  func waitUntilStarted() async throws {
    let deadline = ContinuousClock.now + .seconds(2)
    while !started.withLock({ $0 }), ContinuousClock.now < deadline {
      try await Task.sleep(for: .milliseconds(5))
    }
    #expect(started.withLock { $0 })
  }
}

final class BackgroundDefaults: UserDefaults, @unchecked Sendable {
  let writeGate = BackgroundGate()
  private let holdNextWrite = OSAllocatedUnfairLock(initialState: true)
  private let observations = OSAllocatedUnfairLock(initialState: [Bool]())

  override func set(_ value: Any?, forKey key: String) {
    observations.withLock { $0.append(Thread.isMainThread) }
    if holdNextWrite.withLock({ let hold = $0; $0 = false; return hold }) { writeGate.hold() }
    super.set(value, forKey: key)
  }

  override func data(forKey key: String) -> Data? {
    observations.withLock { $0.append(Thread.isMainThread) }
    return super.data(forKey: key)
  }

  override func integer(forKey key: String) -> Int {
    observations.withLock { $0.append(Thread.isMainThread) }
    return super.integer(forKey: key)
  }

  override func removeObject(forKey key: String) {
    observations.withLock { $0.append(Thread.isMainThread) }
    super.removeObject(forKey: key)
  }

  var ranOnlyInBackground: Bool {
    observations.withLock { !$0.isEmpty && !$0.contains(true) }
  }
}
