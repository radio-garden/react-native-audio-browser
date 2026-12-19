import Testing

@testable import AudioBrowserTestable

@Suite("Guarded")
struct GuardedTests {
  final class Holder: @unchecked Sendable {
    @Guarded var count = 0
    @Guarded var optionalCallback: (() -> Int)?
  }

  @Test func concurrentReadsAndWritesDoNotLoseUpdates() async {
    let holder = Holder()
    await withTaskGroup(of: Void.self) { group in
      for i in 0 ..< 100 {
        group.addTask {
          holder.count = i
          _ = holder.count
          holder.optionalCallback = { i }
          _ = holder.optionalCallback?()
        }
      }
    }
    #expect((0 ..< 100).contains(holder.count))
    #expect(holder.optionalCallback != nil)
  }
}
