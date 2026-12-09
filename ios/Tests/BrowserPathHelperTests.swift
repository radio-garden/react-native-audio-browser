import Testing

@testable import AudioBrowserTestable

// MARK: - buildUrl

@Test func buildUrlCombinesBaseAndPath() {
  let result = BrowserPathHelper.buildUrl(baseUrl: "http://example.com", path: "api/test")
  #expect(result == "http://example.com/api/test")
}

@Test func buildUrlNormalizesSlashes() {
  let result = BrowserPathHelper.buildUrl(baseUrl: "http://example.com/", path: "/api/test")
  #expect(result == "http://example.com/api/test")
}

@Test func buildUrlReturnsPathWhenNoBaseUrl() {
  let result = BrowserPathHelper.buildUrl(baseUrl: nil, path: "/api/test")
  #expect(result == "/api/test")
}

@Test func buildUrlReturnsFullUrlPathAsIs() {
  let result = BrowserPathHelper.buildUrl(baseUrl: "http://example.com", path: "https://other.com/test")
  #expect(result == "https://other.com/test")
}

@Test func buildUrlStripsMultipleTrailingSlashesFromBase() {
  let result = BrowserPathHelper.buildUrl(baseUrl: "http://example.com///", path: "api")
  #expect(result == "http://example.com/api")
}

@Test func buildUrlEmptyPathReturnsBaseWithoutTrailingSlash() {
  // An endpoint whose baseUrl is already the whole URL (e.g. search) passes an empty path.
  let result = BrowserPathHelper.buildUrl(baseUrl: "http://example.com/api/search", path: "")
  #expect(result == "http://example.com/api/search")
}

@Test func buildUrlKeepsPathWithColonAfterFirstSlashRelative() {
  #expect(BrowserPathHelper.buildUrl(baseUrl: "https://api.example.com", path: "/shows/a:b")
    == "https://api.example.com/shows/a:b")
  #expect(BrowserPathHelper.buildUrl(baseUrl: "https://api.example.com", path: "shows/a:b")
    == "https://api.example.com/shows/a:b")
}

@Test(arguments: [
  "HTTPS://other.example.com/a.mp3",
  "content://media/external/audio/media/42",
  "file:///var/mobile/Containers/Data/Application/x/Documents/a.mp3",
  "android.resource://com.example.app/raw/chime",
  "data:image/png;base64,iVBORw0KGgo=",
  "blob:https://app.example.com/0b1c2d3e",
  "//cdn.example.com/a.mp3",
])
func buildUrlReturnsUrlWithSchemeWithoutBase(url: String) {
  #expect(BrowserPathHelper.buildUrl(baseUrl: "https://api.example.com", path: url) == url)
}

// MARK: - appendQuery

@Test func appendQueryAddsParamsWithQuestionMark() {
  let result = BrowserPathHelper.appendQuery(["q": "jazz"], to: "/search")
  #expect(result == "/search?q=jazz")
}

@Test func appendQueryAddsParamsWithAmpersand() {
  let result = BrowserPathHelper.appendQuery(["page": "2"], to: "/items?sort=new")
  #expect(result == "/items?sort=new&page=2")
}

@Test func appendQueryReturnsUrlUnchangedForEmptyDict() {
  let result = BrowserPathHelper.appendQuery([:], to: "/search")
  #expect(result == "/search")
}

@Test func appendQueryPercentEncodesValues() {
  let result = BrowserPathHelper.appendQuery(["q": "hello world"], to: "/search")
  #expect(result == "/search?q=hello%20world")
}

@Test func appendQueryEncodesAmpersandAndEqualsInValues() {
  let result = BrowserPathHelper.appendQuery(["filter": "a=1&b=2"], to: "/items")
  #expect(result == "/items?filter=a%3D1%26b%3D2")
}

@Test func appendQueryEncodesPlusInValues() {
  let result = BrowserPathHelper.appendQuery(["q": "c++"], to: "/search")
  #expect(result == "/search?q=c%2B%2B")
}

@Test func appendQuerySortsKeysDeterministically() {
  let result = BrowserPathHelper.appendQuery(["z": "3", "a": "1", "m": "2"], to: "/items")
  #expect(result == "/items?a=1&m=2&z=3")
}

// MARK: - build

@Test func buildAppendsTrackIdWithQuestionMark() {
  let result = BrowserPathHelper.build(parentPath: "/library", trackId: "song.mp3")
  #expect(result == "/library?__trackId=song.mp3")
}

@Test func buildAppendsTrackIdWithAmpersandWhenParentHasQuery() {
  let result = BrowserPathHelper.build(parentPath: "/search?q=jazz", trackId: "song.mp3")
  #expect(result == "/search?q=jazz&__trackId=song.mp3")
}

@Test func buildRoundTripsSrcWithQueryParams() {
  // An unescaped `&` in the src would split it into stray query params of the parent path.
  let src = "https://cdn.example.com/stream.mp3?token=abc&exp=1699999999"
  let url = BrowserPathHelper.build(parentPath: "/library", trackId: src)
  #expect(BrowserPathHelper.extractTrackId(url) == src)
  #expect(BrowserPathHelper.stripTrackId(url) == "/library")
}

@Test func buildRoundTripsSrcWithEqualsAndPlus() {
  let src = "https://cdn.example.com/a+b.mp3?sig=x=y"
  let url = BrowserPathHelper.build(parentPath: "/library", trackId: src)
  #expect(BrowserPathHelper.extractTrackId(url) == src)
  #expect(BrowserPathHelper.stripTrackId(url) == "/library")
}

@Test func buildStampsTheIndexAndRoundTripsIt() {
  let src = "https://cdn.example.com/stream.mp3?token=abc&exp=1"
  let url = BrowserPathHelper.build(parentPath: "/library", trackId: src, index: 3)
  #expect(BrowserPathHelper.extractTrackId(url) == src)
  #expect(BrowserPathHelper.extractIndex(url) == 3)
  #expect(BrowserPathHelper.stripTrackId(url) == "/library")
}

@Test(arguments: [
  "/genres/Hip Hop",
  "/genres/Électro",
  "/list?tag=c%2B%2B",
  "/list?sort=a%2Fb",
  "/list?ids=[1]",
  "/sale/50%",
  "/list?x=%E9",
  "/page#top",
])
func buildRoundTripsAParentThatIsNotACanonicalUrl(parent: String) {
  let identity = "id 1/é"
  let url = BrowserPathHelper.build(parentPath: parent, trackId: identity, index: 2)
  #expect(BrowserPathHelper.stripTrackId(url) == parent)
  #expect(BrowserPathHelper.extractTrackId(url) == identity)
  #expect(BrowserPathHelper.extractIndex(url) == 2)
}

// MARK: - extractIndex

@Test func extractIndexReturnsNilWithoutAStampedIndex() {
  let url = BrowserPathHelper.build(parentPath: "/library", trackId: "song.mp3")
  #expect(BrowserPathHelper.extractIndex(url) == nil)
}

@Test func extractIndexReturnsNilForNonContextualOrMalformedIndex() {
  #expect(BrowserPathHelper.extractIndex("/library") == nil)
  #expect(BrowserPathHelper.extractIndex("/library?__trackId=song.mp3&__index=x") == nil)
  #expect(BrowserPathHelper.extractIndex("/library?__trackId=song.mp3&__index=-1") == nil)
}

// MARK: - stripTrackId

@Test func stripTrackIdRemovesTrackParam() {
  let result = BrowserPathHelper.stripTrackId("/library/radio?__trackId=song.mp3")
  #expect(result == "/library/radio")
}

@Test func stripTrackIdPreservesOtherParams() {
  let result = BrowserPathHelper.stripTrackId("/search?q=jazz&__trackId=song.mp3")
  #expect(result == "/search?q=jazz")
}

@Test func stripTrackIdReturnsNonContextualUrlUnchanged() {
  let result = BrowserPathHelper.stripTrackId("/library/radio")
  #expect(result == "/library/radio")
}

// MARK: - extractTrackId

@Test func extractTrackIdReturnsId() {
  let result = BrowserPathHelper.extractTrackId("/library/radio?__trackId=song.mp3")
  #expect(result == "song.mp3")
}

@Test func extractTrackIdReturnsNilForNonContextual() {
  let result = BrowserPathHelper.extractTrackId("/library/radio")
  #expect(result == nil)
}

// MARK: - isContextual

@Test func isContextualReturnsTrueForContextualUrl() {
  #expect(BrowserPathHelper.isContextual("/lib?__trackId=x") == true)
}

@Test func isContextualReturnsFalseForPlainUrl() {
  #expect(BrowserPathHelper.isContextual("/lib") == false)
}

@Test func isContextualReturnsTrueWithAmpersandSeparator() {
  #expect(BrowserPathHelper.isContextual("/lib?q=1&__trackId=x") == true)
}

// MARK: - isSearchPath

@Test func isSearchPathMatchesCreatedSearchPaths() {
  #expect(BrowserPathHelper.isSearchPath(BrowserPathHelper.createSearchPath("jazz")) == true)
}

@Test func isSearchPathRejectsBrowsePaths() {
  #expect(BrowserPathHelper.isSearchPath("/search?q=jazz") == false)
  #expect(BrowserPathHelper.isSearchPath("/__searchable") == false)
}

// MARK: - createSearchPath

@Test(arguments: [("rock & roll", "rock%20%26%20roll"), ("a=b", "a%3Db"), ("1+1", "1%2B1")])
func createSearchPathEscapesQuerySeparators(query: String, encoded: String) {
  #expect(BrowserPathHelper.createSearchPath(query) == "/__search?q=\(encoded)")
}

// MARK: - stampingContextualPaths

@Test func stampsPlayableOnlyTracksWithTheirFlatPagePosition() throws {
  // The index counts every track, the one with a path too; the trackId is the id, else the src.
  let sections = [
    Section(children: [Track(path: "/a", title: "A"), Track(src: "one.mp3", title: "One")]),
    Section(children: [Track(id: "two", src: "two.mp3", title: "Two")]),
  ]
  let stamped = try BrowserPathHelper.stampingContextualPaths(sections, parentPath: "/page")
  #expect(stamped.map { $0.children.map(\.path) } == [
    ["/a", "/page?__trackId=one.mp3&__index=1"],
    ["/page?__trackId=two&__index=2"],
  ])
}

@Test func keepsTheSectionsAndATrackThatHasAPath() throws {
  let track = Track(path: "/a", src: "a.mp3", title: "A")
  let sections = [Section(title: "Top", path: "/top", children: [track])]
  #expect(try BrowserPathHelper.stampingContextualPaths(sections, parentPath: "/page") == sections)
}

@Test func stampsBesideAnExistingQuery() throws {
  let sections = [Section(children: [Track(src: "s.mp3", title: "S")])]
  let stamped = try BrowserPathHelper.stampingContextualPaths(sections, parentPath: "/search?q=jazz")
  #expect(stamped[0].children[0].path == "/search?q=jazz&__trackId=s.mp3&__index=0")
}

@Test func stampsAPathQueuedPreviewAgainstItsLinkedPage() throws {
  // Identity alone: an index counted on this page would mean nothing on the linked one.
  let sections = [
    Section(children: [Track(src: "top.mp3", title: "Top")]),
    Section(path: "/recent", queue: .path, children: [Track(src: "a.mp3", title: "A")]),
  ]
  let stamped = try BrowserPathHelper.stampingContextualPaths(sections, parentPath: "/home")
  #expect(stamped.map { $0.children.map(\.path) } == [
    ["/home?__trackId=top.mp3&__index=0"],
    ["/recent?__trackId=a.mp3&__from=/home&__fromIndex=1"],
  ])
}

@Test(arguments: [nil, ""])
func stampsAPathQueuedSectionWithoutAPathAgainstThePage(path: String?) throws {
  let sections = [Section(path: path, queue: .path, children: [Track(src: "a.mp3", title: "A")])]
  let stamped = try BrowserPathHelper.stampingContextualPaths(sections, parentPath: "/home")
  #expect(stamped[0].children[0].path == "/home?__trackId=a.mp3&__index=0")
}

@Test func aPathQueuedPreviewQueuesTheWholeLinkedPageFromTheTappedTrack() throws {
  let preview = [Section(path: "/recent", queue: .path, children: [
    Track(src: "a.mp3", title: "A"), Track(src: "b.mp3", title: "B"),
  ])]
  let tapped = try BrowserPathHelper.stampingContextualPaths(preview, parentPath: "/home")[0].children[1]
  let linked = try BrowserPathHelper.stampingContextualPaths(
    [Section(children: ["a", "b", "c"].map { Track(src: "\($0).mp3", title: $0) })],
    parentPath: "/recent",
  )
  let tappedPath = try #require(tapped.path)
  let queue = try #require(try SectionScope.queue(in: linked, path: tappedPath, singleTrack: false))
  #expect(queue.tracks.map(\.src) == ["a.mp3", "b.mp3", "c.mp3"])
  #expect(queue.selectedIndex == 1)
  // The same source as a tap on the linked page itself, so a tap there skips in place.
  let linkedPath = try #require(linked[0].children[1].path)
  #expect(BrowserPathHelper.stripTrackId(tappedPath) == BrowserPathHelper.stripTrackId(linkedPath))
}

@Test func aLinkedPageThatDisablesTheTappedTrackRefusesIt() {
  let tapped = BrowserPathHelper.buildLinked(linkedPath: "/recent", trackId: "b.mp3", originPath: "/home", originIndex: 1)
  let linked = [Section(children: [Track(src: "a.mp3", title: "A"), Track(src: "b.mp3", title: "B", disabled: true)])]
  #expect(throws: SectionScope.DisabledOnLinkedPage.self) {
    try SectionScope.queue(in: linked, path: tapped, singleTrack: false)
  }
}

@Test func aLinkedPageQueuesTheSectionHoldingTheTrackEnabled() throws {
  let tapped = BrowserPathHelper.buildLinked(linkedPath: "/recent", trackId: "b.mp3", originPath: "/home", originIndex: 1)
  let linked = [
    Section(children: [Track(src: "b.mp3", title: "B", disabled: true)]),
    Section(children: [Track(src: "b.mp3", title: "B"), Track(src: "c.mp3", title: "C")]),
  ]
  let queue = try #require(try SectionScope.queue(in: linked, path: tapped, singleTrack: false))
  #expect(queue.tracks.map(\.src) == ["b.mp3", "c.mp3"])
  #expect(queue.selectedIndex == 0)
}

@Test func aLinkedPathStripsToItsLinkedPageAndNamesItsOrigin() {
  let linked = BrowserPathHelper.buildLinked(linkedPath: "/recent", trackId: "a b", originPath: "/home?x=1", originIndex: 2)
  #expect(BrowserPathHelper.stripTrackId(linked) == "/recent")
  #expect(BrowserPathHelper.extractTrackId(linked) == "a b")
  #expect(BrowserPathHelper.extractIndex(linked) == nil)
  #expect(BrowserPathHelper.extractOrigin(linked) == BrowserPathHelper.build(parentPath: "/home?x=1", trackId: "a b", index: 2))
  #expect(BrowserPathHelper.extractOrigin(BrowserPathHelper.build(parentPath: "/home", trackId: "a", index: 2)) == nil)
}

@Test func rejectsATrackWithNeitherPathNorSrc() {
  let sections = [Section(children: [Track(id: "only-id", title: "Nowhere")])]
  #expect(throws: BrowserError.self) {
    try BrowserPathHelper.stampingContextualPaths(sections, parentPath: "/page")
  }
}
