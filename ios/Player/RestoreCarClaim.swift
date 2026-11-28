/// Whether a paused restore is still to be put on a car's now-playing surfaces (docs/adr/0016):
/// from the restore until a play, a stop, another current track, or a claim that took. A claim in flight
/// that a refused activation or an interruption cuts short is left to the next connect.
struct RestoreCarClaim: Equatable {
  enum Event: Equatable, Sendable {
    case restored(paused: Bool)
    case played
    case stopped
    case currentTrackChanged
    /// The session's activation for the claim started.
    case began
    /// The burst played.
    case took
    case refused
    case interrupted
  }

  private(set) var pending = false
  private(set) var inFlight = false

  var claims: Bool { pending && !inFlight }

  mutating func step(_ event: Event) {
    switch event {
    case let .restored(paused):
      pending = paused
      inFlight = false
    case .played, .stopped, .currentTrackChanged, .took:
      pending = false
      inFlight = false
    case .began:
      inFlight = true
    case .refused, .interrupted:
      inFlight = false
    }
  }
}
