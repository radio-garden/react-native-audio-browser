@testable import AudioBrowserTestable
import Testing

@Suite("CarConnectionTracker")
struct CarConnectionTrackerTests {
  @Test @MainActor
  func theCarPlaySceneAloneConnectsThePlayer() {
    let tracker = CarConnectionTracker()
    let player = makePlayer()
    tracker.player = player
    tracker.output = .speaker

    tracker.scene = true

    #expect(player.carConnected)
  }

  @Test @MainActor
  func theCarsAudioOutputAloneConnectsThePlayer() {
    let tracker = CarConnectionTracker()
    let player = makePlayer()
    tracker.player = player

    tracker.output = .car

    #expect(player.carConnected)
  }

  @Test @MainActor
  func aRouteWithNoOutputIsNoCar() {
    let tracker = CarConnectionTracker()
    let player = makePlayer()
    tracker.player = player
    tracker.output = .car

    tracker.output = nil

    #expect(!player.carConnected)
  }

  @Test @MainActor
  func aBluetoothOutputIsNoCar() {
    let tracker = CarConnectionTracker()
    let player = makePlayer()
    tracker.player = player

    tracker.output = .bluetooth

    #expect(!player.carConnected)
  }

  @Test @MainActor
  func aNewPlayerStartsWithTheCarAsItIs() {
    let tracker = CarConnectionTracker()
    tracker.output = .car
    let player = makePlayer()

    tracker.player = player

    #expect(player.carConnected)
  }
}
