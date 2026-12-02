import Foundation
import Testing

@testable import AudioBrowserTestable

/// Runs every case in spec/retry-cases.json through `RetryLoop` with `VirtualClock`, verifying
/// each reconnect's `startedAt`, `delivered`, `deadline`, and `wait` against the spec.
@MainActor
@Suite("RetryLoop against spec/retry-cases.json")
struct RetryLoopJsonCaseTests {
  /// @canon-cases spec/retry-cases.json
  @Test(arguments: (try? loadedCases.get()) ?? [])
  func runs(_ retryCase: RetryCase) async throws {
    let clock = VirtualClock()
    let loop = RetryLoop(online: true, clock: clock)
    loop.stallTimeout = .seconds(3_600_000)

    var lastStartAt: Int?
    var audioSinceStart = false
    var audible = false
    var engineIdle = false
    var gaveUp = false
    var intentUp = false
    var retrying = false

    func start() {
      engineIdle = false
      lastStartAt = clock.nowMs
      audioSinceStart = audible
      loop.connectionStarted()
    }

    let config = RetryConfig(
      maxRetries: retryCase.maxRetries.map(Double.init),
      maxRetryDurationMs: retryCase.recoveryMs.map(Double.init),
      firstConnectMaxRetryDurationMs: retryCase.firstConnectMs.map(Double.init),
    )
    loop.updatePolicy(from: .second(config))
    loop.onRetry = { _ in start() }
    loop.onError = { _ in
      gaveUp = true
      engineIdle = true
    }

    for step in retryCase.steps {
      await clock.run(until: step.at)
      switch step.event {
      case .load:
        gaveUp = false
        engineIdle = false
        lastStartAt = step.at
        audible = false
        audioSinceStart = false
        loop.loadStarted()
        loop.connectionStarted()
      case .intentUp, .intentDown:
        let up = step.event == .intentUp
        let changed = up != intentUp
        intentUp = up
        loop.playIntentChanged(up)
        if !up, retrying { engineIdle = true }
        if up, changed, engineIdle, !gaveUp { start() }
      case .audioStarts, .audioStops:
        audible = step.event == .audioStarts
        if audible {
          audioSinceStart = true
          retrying = false
          loop.playbackBecameAudible()
        } else {
          loop.playbackStoppedBeingAudible()
        }
      case .offline, .online:
        loop.onlineChanged(step.event == .online)
      case .ended:
        retrying = true
        if gaveUp, let deadline = step.deadline, deadline <= step.at { continue }
        #expect(lastStartAt == step.startedAt, "at \(step.at): the connection that ended started then")
        #expect(audioSinceStart == (step.delivered == .audio), "at \(step.at): what the connection delivered")
        engineIdle = true
        loop.handleFailure(.playback)
      }
      #expect(loop.deadlineMs == step.deadline, "deadline at \(step.at) (\(step.event))")
      if let wait = step.wait {
        switch wait {
        case .giveUp:
          await clock.run(until: step.at)
          #expect(gaveUp, "gave up at \(step.at)")
        case _ where step.deadline.map { $0 <= step.at } == true:
          await clock.run(until: step.at)
          #expect(gaveUp, "gave up at \(step.at), past the deadline")
        case .untilOnline:
          await clock.run(until: step.at)
          #expect(!gaveUp, "at \(step.at): gave up")
          #expect(loop.reconnectDueMs == nil, "at \(step.at): no reconnect is scheduled")
          if engineIdle { #expect(loop.pendingTask != nil, "at \(step.at): waits for the network") }
        case let .after(ms):
          await clock.run(until: step.at)
          #expect(!gaveUp, "at \(step.at): gave up")
          if engineIdle, ms > 0 {
            #expect(loop.reconnectDueMs == step.at + ms, "reconnect at \(step.at)")
          }
        }
      }
      await clock.run(until: step.at)
    }
  }
}
