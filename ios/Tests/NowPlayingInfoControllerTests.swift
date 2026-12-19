import AVFoundation
import MediaPlayer
import Testing

@testable import AudioBrowserTestable

@Suite("NowPlayingInfoController")
@MainActor
struct NowPlayingInfoControllerTests {
  final class FakeSession: NowPlayingSession {
    private(set) var players: [AVPlayer]
    private(set) var activationRequests = 0
    var automaticallyPublishesNowPlayingInfo = false
    var isActive = false
    var canBecomeActive = true
    // MPRemoteCommandCenter has no public init, so every fake shares the one center: no test here
    // can tell one session's center from another's, and none may add targets to it.
    var remoteCommandCenter: MPRemoteCommandCenter { .shared() }
    var nowPlayingInfoCenter: MPNowPlayingInfoCenter { .default() }

    init(players: [AVPlayer]) { self.players = players }

    func becomeActiveIfPossible(completion _: (@Sendable (Bool) -> Void)?) { activationRequests += 1 }
    func addPlayer(_ player: AVPlayer) { players.append(player) }
    func removePlayer(_ player: AVPlayer) {
      #expect(players.count > 1, "a session is never left without a player")
      players.removeAll { $0 === player }
    }
  }

  private final class Sessions {
    var made: [FakeSession] = []
  }

  private func makeController() -> (NowPlayingInfoController, Sessions) {
    let sessions = Sessions()
    let controller = NowPlayingInfoController(player: AVPlayer()) { player in
      let session = FakeSession(players: [player])
      sessions.made.append(session)
      return session
    }
    return (controller, sessions)
  }

  /// @canon spec-a-reload-keeps-the-now-playing-session
  @Test func eachSwapKeepsTheSessionWithOnlyTheNewPlayer() {
    let (controller, sessions) = makeController()
    let second = AVPlayer()
    let third = AVPlayer()

    controller.swapPlayer(to: second)
    controller.swapPlayer(to: third)

    #expect(sessions.made.count == 1)
    #expect(sessions.made.first?.players == [third])
    #expect(sessions.made.first?.automaticallyPublishesNowPlayingInfo == true)
  }

  @Test func aSwapReRequestsActivationOnlyOfAnInactiveSession() {
    let (controller, sessions) = makeController()
    let session = sessions.made[0]
    let atLink = session.activationRequests

    controller.swapPlayer(to: AVPlayer())
    #expect(session.activationRequests == atLink + 1)

    session.isActive = true
    controller.swapPlayer(to: AVPlayer())
    #expect(session.activationRequests == atLink + 1)
  }

  @Test func replacingTheSessionStopsTheOldOnePublishing() {
    let (controller, sessions) = makeController()

    controller.replaceSession(with: AVPlayer())

    #expect(sessions.made.count == 2)
    #expect(sessions.made[0].automaticallyPublishesNowPlayingInfo == false)
    #expect(sessions.made[1].automaticallyPublishesNowPlayingInfo == true)
  }

  @Test func destroyingTheSessionStopsItPublishing() {
    let (controller, sessions) = makeController()

    controller.destroySession()

    #expect(sessions.made[0].automaticallyPublishesNowPlayingInfo == false)
  }

  @Test func destroyingTheSessionReleasesIt() {
    let (controller, sessions) = makeController()
    weak let session = sessions.made.first
    sessions.made = []
    #expect(session != nil)

    controller.destroySession()

    #expect(session == nil)
  }
}
