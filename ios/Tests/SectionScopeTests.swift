@testable import AudioBrowserTestable
import Testing

struct SectionScopeTests {
  private func track(_ src: String, id: String? = nil) -> Track {
    Track(id: id ?? src, src: src)
  }

  private func section(_ title: String? = nil, _ tracks: [Track]) -> Section {
    Section(title: title, children: tracks)
  }

  private func srcs(_ scoped: SectionScope.Scoped?) -> [String?]? {
    scoped.map { $0.section.children.map(\.src) }
  }

  private var sections: [Section] {
    [
      section("First", [track("dup"), track("x")]),
      section("Second", [track("y"), track("dup"), track("z")]),
    ]
  }

  @Test func fallsBackToTheFirstSectionContainingTheIdentity() {
    let scoped = SectionScope.scoped(in: sections, containing: "dup")
    #expect(srcs(scoped) == ["dup", "x"])
    #expect(scoped?.tappedOffset == nil)
  }

  /// @canon spec-the-tapped-position-picks-the-copy-of-a-duplicate
  @Test func flatIndexPinsTheTappedSection() {
    // Flat index 3 is the second section's offset 1.
    let scoped = SectionScope.scoped(in: sections, containing: "dup", tappedIndex: 3)
    #expect(srcs(scoped) == ["y", "dup", "z"])
    #expect(scoped?.tappedOffset == 1)
  }

  @Test func flatIndexPinsTheExactCopyWithinASection() {
    let playlist = [section(nil, [track("a"), track("b"), track("a"), track("c")])]
    let scoped = SectionScope.scoped(in: playlist, containing: "a", tappedIndex: 2)
    #expect(scoped?.tappedOffset == 2)
  }

  /// @canon spec-a-stale-position-starts-at-the-first-copy
  @Test func staleIndexFallsBackToTheFirstIdentityMatch() {
    // Flat index 1 holds "x", not "dup".
    let scoped = SectionScope.scoped(in: sections, containing: "dup", tappedIndex: 1)
    #expect(srcs(scoped) == ["dup", "x"])
    #expect(scoped?.tappedOffset == nil)
  }

  @Test func outOfRangeIndexIsIgnored() {
    let scoped = SectionScope.scoped(in: sections, containing: "dup", tappedIndex: 99)
    #expect(srcs(scoped) == ["dup", "x"])
    #expect(scoped?.tappedOffset == nil)
  }

  @Test func vanishedIdentityReturnsNil() {
    #expect(SectionScope.scoped(in: sections, containing: "gone") == nil)
  }

  // MARK: - Identity (id when non-blank, else src)

  @Test func matchesChildByIdWhenSrcDiffers() {
    let children = [
      Track(id: "stable-a", src: "https://cdn.example/a?token=1"),
      Track(id: "stable-b", src: "https://cdn.example/b?token=2"),
    ]
    let scoped = SectionScope.scoped(in: [section(nil, children)], containing: "stable-b")
    #expect(srcs(scoped) == ["https://cdn.example/a?token=1", "https://cdn.example/b?token=2"])
  }

  @Test func blankIdFallsBackToSrc() {
    let children = [Track(id: "", src: "s1"), Track(id: "", src: "s2")]
    let scoped = SectionScope.scoped(in: [section(nil, children)], containing: "s2")
    #expect(srcs(scoped) == ["s1", "s2"])
  }

  // MARK: - Page shape helpers

  @Test func childrenSugarNormalizesToOneUntitledSection() {
    let page = ResolvedTrack(path: "/p", children: [track("a"), track("b")], title: "P")
    let sections = page.normalizedSections
    #expect(sections?.count == 1)
    #expect(sections?.first?.title == nil)
    #expect(sections?.first?.children.map(\.src) == ["a", "b"])
  }

  @Test func sectionsWinOverChildren() {
    let page = ResolvedTrack(
      path: "/p",
      sections: [section("S", [track("a")])],
      children: [track("zzz")],
      title: "P",
    )
    #expect(page.normalizedSections?.count == 1)
    #expect(page.normalizedSections?.first?.title == "S")
  }

  @Test func flattenedChildrenConcatenateInSectionOrder() {
    let page = ResolvedTrack(
      path: "/p",
      sections: [section("A", [track("a1"), track("a2")]), section(nil, [track("b1")])],
      title: "P",
    )
    #expect(page.flattenedChildren?.map(\.src) == ["a1", "a2", "b1"])
  }

  @Test func childlessPageHasNoSections() {
    #expect(ResolvedTrack(path: "/p", title: "P").normalizedSections == nil)
  }

  // MARK: - Restore

  private func restore(
    _ sections: [Section], _ path: String, _ restored: Track, stored: [Track] = [], insertGone: Bool = true,
  ) -> SectionScope.RestoreQueue {
    SectionScope.restoreQueue(
      in: sections, path: path, track: restored, stored: stored, insertGone: insertGone, singleTrack: false,
    )
  }

  /// The case a restore gives, by name: the type is not `Equatable`, since the Nitro `Track` is not.
  private func outcome(_ result: SectionScope.RestoreQueue) -> String {
    switch result {
    case .queue: "queue"
    case .refused: "refused"
    case .unavailable: "unavailable"
    }
  }

  private func restoreQueue(
    _ sections: [Section], _ path: String, _ restored: Track, stored: [Track] = [],
  ) -> ([String?], Int)? {
    guard case let .queue(tracks, selectedIndex) = restore(sections, path, restored, stored: stored) else { return nil }
    return (tracks.map(\.src), selectedIndex)
  }

  @Test func aRestoreInsertsAGoneTrackIntoTheSectionSharingMostOfItsStoredQueue() {
    // Tapped as [A: a0 a1 gone] [B: b0 b1]: its stamped index 2 is b0's on the page without it.
    let page = [section("A", [track("a0"), track("a1")]), section("B", [track("b0"), track("b1")])]
    let path = BrowserPathHelper.build(parentPath: "/p", trackId: "gone", index: 2)
    let stored = [track("a0"), track("a1"), track("gone")]
    #expect(restoreQueue(page, path, track("gone"), stored: stored)?.0 == ["gone", "a0", "a1"])
  }

  @Test func aRestoreOfAGoneTrackThatWasLastOnThePageUsesTheLastSection() {
    let page = [section("A", [track("a0")]), section("B", [track("b0"), track("b1")])]
    let path = BrowserPathHelper.build(parentPath: "/p", trackId: "gone", index: 3)
    #expect(restoreQueue(page, path, track("gone"))?.0 == ["gone", "b0", "b1"])
  }

  @Test func aRestoreOfATrackThePageNowDisablesIsRefused() {
    let page = [section("First", [track("a"), Track(id: "off", src: "off", disabled: true)])]
    let path = BrowserPathHelper.build(parentPath: "/p", trackId: "off", index: 1)
    #expect(outcome(restore(page, path, track("off", id: "off"))) == "refused")
  }

  @Test func aRestoreOfATrackThePageHoldsEnabledButUnplayableFallsBack() {
    let page = [section("First", [track("a"), Track(id: "nosrc", path: "/nosrc")])]
    let path = BrowserPathHelper.build(parentPath: "/p", trackId: "nosrc", index: 1)
    #expect(outcome(restore(page, path, track("nosrc", id: "nosrc"))) == "unavailable")
  }

  @Test func aLinkedPageWithoutTheTrackLeavesItToTheOrigin() {
    let page = [section("A", [track("a0")])]
    let path = BrowserPathHelper.build(parentPath: "/linked", trackId: "gone", index: 0)
    #expect(outcome(restore(page, path, track("gone"), insertGone: false)) == "unavailable")
  }

  @Test func aRestoreOfATrackStillOnThePageQueuesItAsATapWould() {
    let path = BrowserPathHelper.build(parentPath: "/p", trackId: "x", index: 1)
    let restored = restoreQueue(sections, path, track("x"))
    #expect(restored?.0 == ["dup", "x"])
    #expect(restored?.1 == 1)
  }

  @Test func withoutAStoredQueueARestoreInsertsAGoneTrackIntoTheSectionItsIndexFallsIn() {
    let path = BrowserPathHelper.build(parentPath: "/p", trackId: "gone", index: 3)
    let restored = restoreQueue(sections, path, track("gone"))
    #expect(restored?.0 == ["gone", "y", "dup", "z"])
    #expect(restored?.1 == 0)
  }

  // MARK: - Queue

  private func queue(_ sections: [Section], _ path: String, singleTrack: Bool = false) -> ([String?], Int)? {
    (try? SectionScope.queue(in: sections, path: path, singleTrack: singleTrack))?.map { ($0.tracks.map(\.src), $0.selectedIndex) }
  }

  /// @canon spec-a-tap-queues-the-playable-tracks-of-its-section
  @Test func queuesThePlayableTracksOfTheTappedSection() {
    let page = [
      section("First", [track("a"), Track(id: "off", src: "off", disabled: true), Track(path: "/browse"), track("b")]),
      section("Second", [track("c")]),
    ]
    // The flat index counts the unplayable children too.
    let result = queue(page, "/p?__trackId=b&__index=3")
    #expect(result?.0 == ["a", "b"])
    #expect(result?.1 == 1)
  }

  @Test func aStaleStampQueuesTheSectionHoldingTheTrackEnabled() {
    let page = [section(nil, [Track(src: "x", disabled: true)]), section(nil, [track("x"), track("y")])]
    let result = queue(page, "/p?__trackId=x&__index=2")
    #expect(result?.0 == ["x", "y"])
    #expect(result?.1 == 0)
  }

  /// @canon spec-the-tapped-position-picks-the-copy-of-a-duplicate
  @Test func thePinnedCopyIsTheSelectedOne() {
    let page = [section(nil, [track("a"), track("b"), track("a")])]
    #expect(queue(page, "/p?__trackId=a&__index=2")?.1 == 2)
    #expect(queue(page, "/p?__trackId=a")?.1 == 0)
  }

  @Test func aStaleIndexSelectsTheFirstIdentityMatch() {
    let page = [section(nil, [track("x"), track("a"), track("a")])]
    #expect(queue(page, "/p?__trackId=a&__index=0")?.1 == 1)
  }

  @Test func singleTrackQueuesOnlyTheTappedTrack() {
    let page = [section(nil, [track("a"), track("b"), track("c")])]
    let result = queue(page, "/p?__trackId=b&__index=1", singleTrack: true)
    #expect(result?.0 == ["b"])
    #expect(result?.1 == 0)
  }

  @Test func aDisabledTappedTrackQueuesNothing() {
    let page = [section(nil, [track("a"), Track(id: "off", src: "off", disabled: true)])]
    #expect(queue(page, "/p?__trackId=off&__index=1") == nil)
    #expect(queue(page, "/p?__trackId=off") == nil)
  }

  @Test func aVanishedIdentityOrAPlainPathQueuesNothing() {
    let page = [section(nil, [track("a")])]
    #expect(queue(page, "/p?__trackId=gone") == nil)
    #expect(queue(page, "/p") == nil)
  }

  @Test func isPlayableNeedsASrcAndNoDisabled() {
    #expect(Track(src: "s").isPlayable)
    #expect(Track(src: "s", disabled: false).isPlayable)
    #expect(!Track(src: "s", disabled: true).isPlayable)
    #expect(!Track(path: "/p").isPlayable)
  }
}
