import os

/// Synchronizes reads and writes of a property across threads without requiring `Value: Sendable`.
@propertyWrapper
public struct Guarded<Value>: @unchecked Sendable {
  private let lock: OSAllocatedUnfairLock<Value>

  public init(wrappedValue: Value) {
    lock = OSAllocatedUnfairLock(uncheckedState: wrappedValue)
  }

  public init<Wrapped>() where Value == Wrapped? {
    self.init(wrappedValue: nil)
  }

  public var wrappedValue: Value {
    get { lock.withLockUnchecked { $0 } }
    nonmutating set { lock.withLockUnchecked { $0 = newValue } }
  }
}
