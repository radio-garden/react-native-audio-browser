import Foundation

/// How long a JS callback may stay silent before it fails as a throw would.
let callbackFallbackTimeout: Duration = .seconds(10)

/// Thrown when a JS callback stays silent past its timeout. Not a `CancellationError`: the
/// caller is still running.
struct CallbackTimeoutError: LocalizedError {
  let timeout: Duration

  var errorDescription: String? {
    let (seconds, attoseconds) = timeout.components
    let amount = attoseconds == 0 ? "\(seconds)s" : "\(seconds * 1000 + attoseconds / 1_000_000_000_000_000)ms"
    return "JS callback outran \(amount)"
  }
}

/// Hands the subscriber the closure to call with the callback's result. Calls after the first,
/// and any after the wait has ended, are ignored.
typealias CallbackSubscription<T> = (_ deliver: @escaping @Sendable (Result<T, Error>) -> Void) -> Void

/// The result `subscribe` delivers. Unlike Nitro's `Promise.await`, a cancelled caller throws
/// `CancellationError` at once, and with a `timeout`, a silent callback throws
/// `CallbackTimeoutError` once it elapses. `subscribe` runs on the caller's actor.
func awaitCallback<T>(
  timeout: Duration? = nil,
  isolation: isolated (any Actor)? = #isolation,
  _ subscribe: CallbackSubscription<T>,
) async throws -> T {
  let once = ResumeOnce<T>()
  let timer = timeout.map { timeout in
    Task {
      try await Task.sleep(for: timeout)
      once.resume(.failure(CallbackTimeoutError(timeout: timeout)))
    }
  }
  defer { timer?.cancel() }
  return try await withTaskCancellationHandler(
    operation: {
      try await withCheckedThrowingContinuation(isolation: isolation) { continuation in
        once.start(continuation)
        subscribe { once.resume($0) }
      }
    },
    onCancel: { once.resume(.failure(CancellationError())) },
    isolation: isolation,
  )
}

/// Resumes its continuation with the first result only, whichever thread sends it and whether it
/// comes before or after the continuation exists. A result is handed over once and never read
/// again, hence `nonisolated(unsafe)`.
private final class ResumeOnce<T>: @unchecked Sendable {
  private enum State {
    case waiting
    case early(Result<T, Error>)
    case started(CheckedContinuation<T, Error>)
    case done
  }

  private let lock = NSLock()
  private var state = State.waiting

  func start(_ continuation: CheckedContinuation<T, Error>) {
    let early: Result<T, Error>? = lock.withLock {
      guard case let .early(result) = state else {
        state = .started(continuation)
        return nil
      }
      state = .done
      return result
    }
    guard let early else { return }
    nonisolated(unsafe) let result = early
    continuation.resume(with: result)
  }

  func resume(_ result: Result<T, Error>) {
    let continuation: CheckedContinuation<T, Error>? = lock.withLock {
      switch state {
      case .waiting:
        state = .early(result)
        return nil
      case let .started(continuation):
        state = .done
        return continuation
      case .early, .done:
        return nil
      }
    }
    nonisolated(unsafe) let result = result
    continuation?.resume(with: result)
  }
}
