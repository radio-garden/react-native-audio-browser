import Testing

@testable import AudioBrowserTestable

private func criteria(
  mediaName: String? = nil,
  genreNames: [String] = [],
  artistName: String? = nil,
  albumName: String? = nil,
  mediaTypeMode: String? = nil,
  reference: MediaIntentCriteria.Reference = .unknown,
  hasMediaType: Bool = false,
  // A query names the app when all its words are words of the app name, so "Acme" matches.
  appName: String? = "Acme Radio",
) -> MediaIntentCriteria {
  MediaIntentCriteria(
    mediaName: mediaName, genreNames: genreNames, artistName: artistName,
    albumName: albumName, mediaTypeMode: mediaTypeMode,
    reference: reference, hasMediaType: hasMediaType, appName: appName,
  )
}

@Suite("MediaIntentCriteria")
struct MediaIntentCriteriaTests {
  @Test func emptyEverything_isResume() {
    #expect(criteria().isResume)
  }

  @Test func whitespaceQuery_isResume() {
    let c = criteria(mediaName: "   ")
    #expect(c.query == "")
    #expect(c.isResume)
  }

  @Test func currentlyPlaying_isResume() {
    #expect(criteria(reference: .currentlyPlaying).isResume)
    // A query and filters that would otherwise search do not override it.
    #expect(criteria(mediaName: "jazz", genreNames: ["jazz"], reference: .currentlyPlaying, hasMediaType: true).isResume)
  }

  @Test func my_isNotResume() {
    #expect(!criteria(reference: .my).isResume)
    let namesApp = criteria(mediaName: "Acme", reference: .my)
    #expect(namesApp.matchesAppName)
    #expect(!namesApp.isResume)
  }

  @Test func anyCriteria_isNotResume() {
    #expect(!criteria(mediaName: "kcrw").isResume)
    #expect(!criteria(genreNames: ["jazz"]).isResume)
    #expect(!criteria(hasMediaType: true).isResume)
  }

  @Test func queryNamesApp_isResume() {
    let c = criteria(mediaName: "Acme", hasMediaType: true)
    #expect(c.matchesAppName)
    #expect(c.isResume)
  }

  @Test func queryNamesApp_withGenre_isNotResume() {
    let c = criteria(mediaName: "Acme", genreNames: ["jazz"])
    #expect(c.matchesAppName)
    #expect(!c.isResume)
  }

  @Test func queryNotApp_isNotResume() {
    #expect(!criteria(mediaName: "jazz").isResume)
  }

  @Test func queryHoldingTheAppNameAndMore_isNotResume() {
    let c = criteria(mediaName: "Acme Radio Northside", hasMediaType: true)
    #expect(!c.matchesAppName)
    #expect(!c.isResume)

    let oneWordApp = criteria(mediaName: "Acme Northside", hasMediaType: true, appName: "Acme")
    #expect(!oneWordApp.matchesAppName)
    #expect(!oneWordApp.isResume)
  }

  @Test func emptyGenreName_isStillAGenreFilter() {
    let c = criteria(genreNames: [""])
    #expect(c.genre == "")
    #expect(!c.isResume)
  }
}

@Suite("MediaIntentCriteria from intent fields")
struct MediaIntentCriteriaFromTests {
  // MARK: resume vs search

  @Test func playAppName_resumes() {
    let c = criteria(mediaName: "Acme", hasMediaType: true)
    #expect(c.query == "Acme")
    #expect(c.matchesAppName)
    #expect(c.isResume)
  }

  @Test func emptyIntent_resumes() {
    let c = criteria()
    #expect(c.query == "")
    #expect(c.isResume)
  }

  @Test func playMyFavorites_searches() {
    let c = criteria(reference: .my)
    #expect(!c.isResume)
    #expect(c.reference == .my)
  }

  @Test func stationName_searches() {
    let c = criteria(mediaName: "KCRW")
    #expect(c.query == "KCRW")
    #expect(!c.matchesAppName)
    #expect(!c.isResume)
    #expect(c.searchMode == nil)
  }

  // MARK: mode comes ONLY from mediaTypeMode (no field-derivation)

  @Test func genre_isFilterNotMode() {
    let c = criteria(genreNames: ["jazz"], hasMediaType: true)
    #expect(c.query == "jazz")
    #expect(c.searchMode == nil)
    #expect(c.genre == "jazz")
    #expect(!c.isResume)
  }

  @Test func multiWordGenre_joined_noMode() {
    let c = criteria(mediaName: "   ", genreNames: ["classic", "rock"])
    #expect(c.query == "classic rock")
    #expect(c.genre == "classic rock")
    #expect(c.searchMode == nil)
  }

  @Test func artist_isFilterNotMode() {
    let c = criteria(artistName: "Michael Jackson")
    #expect(c.query == "Michael Jackson")
    #expect(c.searchMode == nil)
    #expect(c.artist == "Michael Jackson")
    #expect(!c.isResume)
  }

  @Test func albumAndArtist_areFiltersNotMode() {
    let c = criteria(mediaName: "Thriller", artistName: "Michael Jackson", albumName: "Thriller")
    #expect(c.searchMode == nil)
    #expect(c.album == "Thriller")
    #expect(c.artist == "Michael Jackson")
    #expect(!c.query.isEmpty)
  }

  @Test func song_viaMediaTypeMode_setsTitle() {
    let c = criteria(mediaName: "Billie Jean", mediaTypeMode: "song")
    #expect(c.query == "Billie Jean")
    #expect(c.searchMode == "song")
    #expect(c.title == "Billie Jean")
    #expect(c.playlist == nil)
  }

  @Test func playlist_viaMediaTypeMode_setsPlaylist() {
    let c = criteria(mediaName: "Workout", mediaTypeMode: "playlist")
    #expect(c.query == "Workout")
    #expect(c.searchMode == "playlist")
    #expect(c.playlist == "Workout")
    #expect(c.title == nil)
  }

  @Test func station_withGenreFilter() {
    let c = criteria(genreNames: ["jazz"], mediaTypeMode: "station", hasMediaType: true)
    #expect(c.searchMode == "station")
    #expect(c.genre == "jazz")
  }

  @Test func podcast_setsMode() {
    let c = criteria(mediaName: "Serial", mediaTypeMode: "podcast", hasMediaType: true)
    #expect(c.searchMode == "podcast")
    #expect(c.query == "Serial")
  }

  @Test func plainName_hasNoStructuredFields() {
    let c = criteria(mediaName: "KCRW")
    #expect(c.searchMode == nil)
    #expect(c.genre == nil)
    #expect(c.artist == nil)
    #expect(c.album == nil)
  }
}

@Suite("MediaIntentCriteria resolved item")
struct MediaIntentCriteriaResolvedItemTests {
  @Test func resumes_resolveToNil() {
    #expect(criteria().resolvedItem == nil)
    #expect(criteria(mediaName: "Acme", hasMediaType: true).resolvedItem == nil)
    #expect(
      criteria(mediaName: "jazz", genreNames: ["jazz"], reference: .currentlyPlaying, hasMediaType: true)
        .resolvedItem == nil,
    )
  }

  @Test func emptyQueries_resolveToNil() {
    #expect(criteria(reference: .my).resolvedItem == nil)
    #expect(criteria(mediaTypeMode: "station", hasMediaType: true).resolvedItem == nil)
  }

  @Test func genreOnlyQueries_resolveWithQueryTitle() {
    #expect(criteria(genreNames: ["jazz"], hasMediaType: true).resolvedItem == .init(title: "jazz"))
    #expect(
      criteria(mediaName: "   ", genreNames: ["classic", "rock"]).resolvedItem == .init(title: "classic rock"),
    )
  }

  @Test func artistAndAlbumQueries_preserveArtist() {
    #expect(criteria(artistName: "Bach").resolvedItem == .init(title: "Bach", artist: "Bach"))
    #expect(criteria(albumName: "Thriller").resolvedItem == .init(title: "Thriller"))
    #expect(
      criteria(artistName: "Michael Jackson", albumName: "Thriller")
        .resolvedItem == .init(title: "Michael Jackson", artist: "Michael Jackson"),
    )
    #expect(
      criteria(mediaName: "Thriller", artistName: "Michael Jackson", albumName: "Thriller")
        .resolvedItem == .init(title: "Thriller", artist: "Michael Jackson"),
    )
  }

  @Test func namedAndAppFilteredQueries_resolveWithQuery() {
    #expect(criteria(mediaName: "KCRW").resolvedItem == .init(title: "KCRW"))
    #expect(criteria(mediaName: "Acme", genreNames: ["jazz"]).resolvedItem == .init(title: "Acme"))
  }
}
