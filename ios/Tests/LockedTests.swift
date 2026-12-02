import Testing

@testable import AudioBrowserTestable

@Suite("Locked")
struct LockedTests {
  @Test func concurrentReadsAndWritesDoNotLoseUpdates() async {
    let box = Locked(0)
    await withTaskGroup(of: Void.self) { group in
      for _ in 0 ..< 100 {
        group.addTask {
          box.write { $0 += 1 }
          _ = box.read { $0 }
        }
      }
    }
    #expect(box.read { $0 } == 100)
  }
}
