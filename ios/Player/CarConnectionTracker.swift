/// Sets `Player.carConnected`: the CarPlay scene, which connects only once the app is opened on
/// CarPlay, or the car's audio output, there from the car's connect. A Bluetooth stereo's output is
/// `.bluetooth`, and a route with no output is no car.
@MainActor
final class CarConnectionTracker {
  var scene = false { didSet { push() } }
  var output: OutputType? { didSet { push() } }
  weak var player: Player? { didSet { push() } }

  private func push() {
    player?.carConnected = scene || output == .car
  }
}
