@testable import AudioBrowserTestable
import Testing

@Suite("NowPlayingButtonRules")
struct NowPlayingButtonRulesTests {
  @Test func buttons_dropRepeats_keepingFirstOrder() {
    #expect(NowPlayingButtonRules.buttons(["shuffle", "favorite", "shuffle", "repeat"]) == ["shuffle", "favorite", "repeat"])
  }

  @Test func buttons_capAtFive_afterDroppingRepeats() {
    let configured = ["a", "a", "b", "c", "d", "e", "f"]
    #expect(NowPlayingButtonRules.buttons(configured) == ["a", "b", "c", "d", "e"])
  }

  @Test func buttons_empty() {
    #expect(NowPlayingButtonRules.buttons([String]()).isEmpty)
  }

  @Test func repeatMode_cyclesOffTrackQueue() {
    #expect(NowPlayingButtonRules.repeatMode(after: .off) == .track)
    #expect(NowPlayingButtonRules.repeatMode(after: .track) == .queue)
    #expect(NowPlayingButtonRules.repeatMode(after: .queue) == .off)
  }

  @Test func rate_advancesFromAConfiguredRate_andWraps() {
    let rates = [0.5, 1, 1.5, 2]
    #expect(NowPlayingButtonRules.rate(after: 1, in: rates) == 1.5)
    #expect(NowPlayingButtonRules.rate(after: 2, in: rates) == 0.5)
  }

  @Test func rate_matchesAConfiguredRateWithinAHundredth() {
    #expect(NowPlayingButtonRules.rate(after: 1.005, in: [1, 1.5]) == 1.5)
  }

  @Test func rate_offTheList_takesTheFirstAboveIt_elseTheFirst() {
    #expect(NowPlayingButtonRules.rate(after: 1.2, in: [0.5, 1, 1.5]) == 1.5)
    #expect(NowPlayingButtonRules.rate(after: 3, in: [0.5, 1, 1.5]) == 0.5)
  }

  @Test func rate_noRates_isNil() {
    #expect(NowPlayingButtonRules.rate(after: 1, in: []) == nil)
  }

  @Test func queueItemPick_isAllowedUnlessTheCapabilityIsFalse() {
    #expect(NowPlayingButtonRules.queueItemPickAllowed(nil))
    #expect(NowPlayingButtonRules.queueItemPickAllowed(true))
    #expect(!NowPlayingButtonRules.queueItemPickAllowed(false))
  }

  /// @canon spec-a-pick-moves-to-the-item
  @Test func queueItemPick_skipsOnTheQueueTheRowWasBuiltFor() {
    #expect(NowPlayingButtonRules.queueItemPick(skipToQueueItem: nil, rowQueueVersion: 7, queueVersion: 7) == .skip)
    #expect(NowPlayingButtonRules.queueItemPick(skipToQueueItem: true, rowQueueVersion: 7, queueVersion: 7) == .skip)
  }

  @Test func queueItemPick_afterAQueueChange_rebuildsInsteadOfSkipping() {
    #expect(NowPlayingButtonRules.queueItemPick(skipToQueueItem: nil, rowQueueVersion: 7, queueVersion: 8) == .rebuild)
  }

  /// @canon spec-a-pick-is-refused-while-its-capability-is-off
  @Test func queueItemPick_refusedWithTheCapabilityOffOrNoPlayer() {
    #expect(NowPlayingButtonRules.queueItemPick(skipToQueueItem: false, rowQueueVersion: 7, queueVersion: 7) == .refuse)
    #expect(NowPlayingButtonRules.queueItemPick(skipToQueueItem: false, rowQueueVersion: 7, queueVersion: 8) == .refuse)
    #expect(NowPlayingButtonRules.queueItemPick(skipToQueueItem: nil, rowQueueVersion: 7, queueVersion: nil) == .refuse)
  }

  @Test func upNext_needsATrackAfterTheCurrentOne_withTheCapabilityUnsetOrOn() {
    #expect(NowPlayingButtonRules.upNextEnabled(option: true, skipToQueueItem: nil, upNextCount: 1))
    #expect(NowPlayingButtonRules.upNextEnabled(option: true, skipToQueueItem: true, upNextCount: 1))
    #expect(!NowPlayingButtonRules.upNextEnabled(option: true, skipToQueueItem: nil, upNextCount: 0))
  }

  @Test func upNext_isOffWithoutTheOption() {
    #expect(!NowPlayingButtonRules.upNextEnabled(option: false, skipToQueueItem: true, upNextCount: 1))
  }

  @Test func upNext_isOffWithoutTheCapability_whateverTheOption() {
    #expect(!NowPlayingButtonRules.upNextEnabled(option: true, skipToQueueItem: false, upNextCount: 1))
  }
}

private final class FakeNowPlayingButton {
  let type: CarPlayNowPlayingButton
  let favorited: Bool

  init(type: CarPlayNowPlayingButton, favorited: Bool) {
    self.type = type
    self.favorited = favorited
  }
}

@Suite("NowPlayingButtonRow")
struct NowPlayingButtonRowTests {
  /// @canon spec-shuffle-and-repeat-changes-do-not-rebuild-the-now-playing-row
  @Test func sync_returnsNilWhenButtonSetAndFavoriteAreUnchanged() {
    var row = NowPlayingButtonRow<FakeNowPlayingButton>()
    var buildCount = 0
    let make: (CarPlayNowPlayingButton, Bool) -> FakeNowPlayingButton = { type, favorited in
      buildCount += 1
      return FakeNowPlayingButton(type: type, favorited: favorited)
    }

    let initial = row.sync(types: [.shuffle, .repeat, .favorite], favorited: false, makeButton: make)
    #expect(initial?.map(\.type) == [.shuffle, .repeat, .favorite])
    #expect(buildCount == 3)

    let repeatSync = row.sync(types: [.shuffle, .repeat, .favorite], favorited: false, makeButton: make)
    #expect(repeatSync == nil)
    #expect(buildCount == 3)
    #expect(row.buttons[0] === initial?[0])
    #expect(row.buttons[1] === initial?[1])
    #expect(row.buttons[2] === initial?[2])
  }

  /// @canon spec-a-favorite-change-replaces-only-the-favorite-button
  @Test func sync_favoriteChangeReplacesOnlyFavoriteButton() {
    var row = NowPlayingButtonRow<FakeNowPlayingButton>()
    var buildCount = 0
    let make: (CarPlayNowPlayingButton, Bool) -> FakeNowPlayingButton = { type, favorited in
      buildCount += 1
      return FakeNowPlayingButton(type: type, favorited: favorited)
    }

    let initial = row.sync(types: [.shuffle, .favorite, .repeat], favorited: false, makeButton: make)
    #expect(initial?.count == 3)
    #expect(buildCount == 3)

    let favorited = row.sync(types: [.shuffle, .favorite, .repeat], favorited: true, makeButton: make)
    #expect(favorited?.count == 3)
    #expect(buildCount == 4)
    #expect(favorited?[0] === initial?[0])
    #expect(favorited?[1] !== initial?[1])
    #expect(favorited?[1].favorited == true)
    #expect(favorited?[2] === initial?[2])

    let unfavorited = row.sync(types: [.shuffle, .favorite, .repeat], favorited: false, makeButton: make)
    #expect(unfavorited?.count == 3)
    #expect(buildCount == 5)
    #expect(unfavorited?[0] === initial?[0])
    #expect(unfavorited?[1] !== favorited?[1])
    #expect(unfavorited?[1].favorited == false)
    #expect(unfavorited?[2] === initial?[2])

    let unchanged = row.sync(types: [.shuffle, .favorite, .repeat], favorited: false, makeButton: make)
    #expect(unchanged == nil)
    #expect(buildCount == 5)
  }

  /// @canon spec-a-favorite-change-replaces-only-the-favorite-button
  @Test func sync_favoriteChangeWithoutFavoriteButtonDoesNothing() {
    var row = NowPlayingButtonRow<FakeNowPlayingButton>()
    var buildCount = 0
    let make: (CarPlayNowPlayingButton, Bool) -> FakeNowPlayingButton = { type, favorited in
      buildCount += 1
      return FakeNowPlayingButton(type: type, favorited: favorited)
    }

    let initial = row.sync(types: [.shuffle, .repeat], favorited: false, makeButton: make)
    #expect(initial?.count == 2)
    #expect(buildCount == 2)

    let afterFavorite = row.sync(types: [.shuffle, .repeat], favorited: true, makeButton: make)
    #expect(afterFavorite == nil)
    #expect(buildCount == 2)
  }

  /// @canon spec-a-button-set-change-rebuilds-the-now-playing-row
  @Test func sync_rebuildsWhenButtonSetChangesOrReorders() {
    var row = NowPlayingButtonRow<FakeNowPlayingButton>()
    let make: (CarPlayNowPlayingButton, Bool) -> FakeNowPlayingButton = { type, favorited in
      FakeNowPlayingButton(type: type, favorited: favorited)
    }

    let first = row.sync(types: [.shuffle, .favorite, .shuffle], favorited: true, makeButton: make)
    #expect(first?.map(\.type) == [.shuffle, .favorite])
    #expect(first?[1].favorited == true)

    let reordered = row.sync(types: [.favorite, .shuffle], favorited: true, makeButton: make)
    #expect(reordered?.map(\.type) == [.favorite, .shuffle])
    #expect(reordered?[0].favorited == true)
    #expect(reordered?[1] !== first?[0])

    let expanded = row.sync(types: [.favorite, .shuffle, .repeat], favorited: true, makeButton: make)
    #expect(expanded?.map(\.type) == [.favorite, .shuffle, .repeat])
    #expect(expanded?[0].favorited == true)
  }

  /// @canon spec-a-button-set-change-rebuilds-the-now-playing-row
  @Test func sync_gateHideClearsOnceAndRestoreRebuildsWithCurrentFavorite() {
    var row = NowPlayingButtonRow<FakeNowPlayingButton>()
    let make: (CarPlayNowPlayingButton, Bool) -> FakeNowPlayingButton = { type, favorited in
      FakeNowPlayingButton(type: type, favorited: favorited)
    }

    let initial = row.sync(types: [.shuffle, .favorite], favorited: false, makeButton: make)
    #expect(initial?.count == 2)

    let gated = row.sync(types: [], favorited: false, makeButton: make)
    #expect(gated?.isEmpty == true)

    let gatedOnFavoriteChange = row.sync(types: [], favorited: true, makeButton: make)
    #expect(gatedOnFavoriteChange == nil)

    let restored = row.sync(types: [.shuffle, .favorite], favorited: true, makeButton: make)
    #expect(restored?.map(\.type) == [.shuffle, .favorite])
    #expect(restored?[0] !== initial?[0])
    #expect(restored?[1].favorited == true)
  }

  /// @canon spec-a-button-set-change-rebuilds-the-now-playing-row
  @Test func reset_forcesNextSyncToRebuild() {
    var row = NowPlayingButtonRow<FakeNowPlayingButton>()
    let make: (CarPlayNowPlayingButton, Bool) -> FakeNowPlayingButton = { type, favorited in
      FakeNowPlayingButton(type: type, favorited: favorited)
    }

    let first = row.sync(types: [.shuffle, .repeat], favorited: false, makeButton: make)
    row.reset()
    let afterReset = row.sync(types: [.shuffle, .repeat], favorited: false, makeButton: make)
    #expect(afterReset?.map(\.type) == [.shuffle, .repeat])
    #expect(afterReset?[0] !== first?[0])
    #expect(afterReset?[1] !== first?[1])
  }
}
