@testable import AudioBrowserTestable
import Testing

@Suite("RestoreCarClaim")
struct RestoreCarClaimTests {
  struct Case: CustomTestStringConvertible, Sendable {
    let name: String
    let events: [RestoreCarClaim.Event]
    let claims: Bool
    var testDescription: String { name }
  }

  @Test(arguments: [
    Case(name: "a paused restore claims", events: [.restored(paused: true)], claims: true),
    Case(name: "a restore that plays claims nothing", events: [.restored(paused: false)], claims: false),
    Case(name: "a play ends the claim", events: [.restored(paused: true), .played], claims: false),
    Case(name: "a stop ends the claim", events: [.restored(paused: true), .stopped], claims: false),
    Case(
      name: "another current track ends the claim",
      events: [.restored(paused: true), .currentTrackChanged], claims: false,
    ),
    Case(name: "a claim in flight claims no more", events: [.restored(paused: true), .began], claims: false),
    Case(name: "a claim that took claims no more", events: [.restored(paused: true), .began, .took], claims: false),
    Case(
      name: "a refused activation leaves the claim to the next connect",
      events: [.restored(paused: true), .began, .refused], claims: true,
    ),
    Case(
      name: "an interruption leaves the claim to the next connect",
      events: [.restored(paused: true), .began, .interrupted], claims: true,
    ),
    Case(
      name: "a new restore claims again",
      events: [.restored(paused: true), .began, .took, .restored(paused: true)], claims: true,
    ),
  ])
  func claims(_ example: Case) {
    var claim = RestoreCarClaim()
    example.events.forEach { claim.step($0) }
    #expect(claim.claims == example.claims)
  }

  @Test(arguments: [RestoreCarClaim.Event.played, .stopped, .currentTrackChanged, .interrupted, .refused])
  func anEventWhileAClaimIsInFlightCancelsIt(_ event: RestoreCarClaim.Event) {
    var claim = RestoreCarClaim()
    claim.step(.restored(paused: true))
    claim.step(.began)

    claim.step(event)

    #expect(!claim.inFlight)
  }
}
