#if !canImport(NitroModules)
  import Foundation

  // Stand-ins for the NitroModules types, compiled only in SwiftPM test builds.
  //
  // They declare `Equatable` for tests; the generated types do not. Shared `ios/` sources
  // must not rely on a conformance that exists only here: `swift test` passes and the app
  // build breaks.
  //
  // src/nitro-stub-drift.test.ts (JS CI) checks property names and types against
  // nitrogen/generated/ios/swift. Declaring fewer properties than the real type is fine;
  // conformances and default values are not checked.

  struct ArtworkVariants: Equatable {
    var light: String
    var dark: String
  }

  @frozen enum Variant_String_ArtworkVariants {
    case first(String)
    case second(ArtworkVariants)
  }

  struct TrackRequest: Equatable {
    var userAgent: String?
    var headers: [String: String]?
    var query: [String: String]?
  }

  // Every property of the generated type, in its init's order, so the shared conversions in
  // JsonModels compile against both.
  struct Track: Equatable {
    var id: String?
    var path: String?
    var src: String?
    var artwork: Variant_String_ArtworkVariants?
    var artworkSource: ImageSource?
    var request: TrackRequest?
    var title: String = ""
    var subtitle: String?
    var artist: String?
    var albumPath: String?
    var album: String?
    var description: String?
    var genre: String?
    var duration: Double?
    var style: TrackStyle?
    var disabled: Bool?
    var favorited: Bool?
    var live: Bool?
    var icyCharset: String?
  }

  struct NowPlayingUpdate: Equatable {
    var title: String?
    var artist: String?
    var album: String?
  }

  enum StallReason: Equatable {
    case buffering
    case offline
  }

  struct FormatNowPlayingParams: Equatable {
    var track: Track
    var timedMetadata: TimedMetadata?
    var playWhenReady: Bool
    var state: PlaybackState
    var stalled: StallReason?
    var error: PlaybackError?
  }

  struct NowPlayingMetadata: Equatable {
    var elapsedTime: Double?
    var title: String?
    var album: String?
    var artist: String?
    var duration: Double?
    var artwork: String?
    var description: String?
    var mediaId: String?
    var genre: String?
  }

  struct PlayerCapabilities: Equatable {
    var play: Bool?
    var pause: Bool?
    var stop: Bool?
    var seekTo: Bool?
    var skipToNext: Bool?
    var skipToPrevious: Bool?
    var skipToQueueItem: Bool?
    var jumpForward: Bool?
    var jumpBackward: Bool?
    var favorite: Bool?
    var shuffleMode: Bool?
    var repeatMode: Bool?
    var playbackRate: Bool?
  }

  enum OutputType {
    case speaker, receiver, headphones, bluetooth, airplay, car, hdmi, usb, cast, sonos, remote, other
  }

  struct Output {
    var type: OutputType
    var name: String
    var external: Bool
  }

  struct TrackLoadEvent {
    var track: Track
    var queue: [Track]
    var startIndex: Double
    var startPosition: Double?
  }

  enum RepeatMode {
    case off
    case track
    case queue

    init?(fromString string: String) {
      switch string {
      case "off": self = .off
      case "track": self = .track
      case "queue": self = .queue
      default: return nil
      }
    }

    var stringValue: String {
      switch self {
      case .off: "off"
      case .track: "track"
      case .queue: "queue"
      }
    }
  }

  enum CarPlaySiriListButtonPosition {
    case top
    case bottom

    init?(fromString string: String) {
      switch string {
      case "top": self = .top
      case "bottom": self = .bottom
      default: return nil
      }
    }
  }

  enum CarPlayNowPlayingButton: Equatable {
    case favorite
    case shuffle
    case `repeat`
    case playbackRate

    init?(fromString string: String) {
      switch string {
      case "favorite": self = .favorite
      case "shuffle": self = .shuffle
      case "repeat": self = .repeat
      case "playback-rate": self = .playbackRate
      default: return nil
      }
    }

    var stringValue: String {
      switch self {
      case .favorite: "favorite"
      case .shuffle: "shuffle"
      case .repeat: "repeat"
      case .playbackRate: "playback-rate"
      }
    }
  }

  enum HttpMethod {
    case get
    case post
    case put
    case patch
    case delete
    case head
    case options

    var stringValue: String {
      switch self {
      case .get: "GET"
      case .post: "POST"
      case .put: "PUT"
      case .patch: "PATCH"
      case .delete: "DELETE"
      case .head: "HEAD"
      case .options: "OPTIONS"
      }
    }
  }

  enum NavigationErrorType {
    case contentNotFound
    case networkError
    case httpError
    case callbackError
    case unknownError
    case emptyContent
    case timeout
  }

  struct NavigationError: Equatable {
    var code: NavigationErrorType
    var message: String
    var statusCode: Double?
    var statusCodeSuccess: Bool?
  }

  struct FormattedNavigationError: Equatable {
    var title: String
    var message: String?
  }

  enum NavigationErrorKind {
    case browse
    case search
  }

  enum SearchMode {
    case any
    case song
    case playlist
    case station
    case podcast
    case audiobook
    case news
    case music
    case musicVideo
    case movie
    case tvShow
    case tvShowEpisode

    init?(fromString string: String) {
      switch string {
      case "any": self = .any
      case "song": self = .song
      case "playlist": self = .playlist
      case "station": self = .station
      case "podcast": self = .podcast
      case "audiobook": self = .audiobook
      case "news": self = .news
      case "music": self = .music
      case "music-video": self = .musicVideo
      case "movie": self = .movie
      case "tv-show": self = .tvShow
      case "tv-show-episode": self = .tvShowEpisode
      default: return nil
      }
    }

    var stringValue: String {
      switch self {
      case .any: "any"
      case .song: "song"
      case .playlist: "playlist"
      case .station: "station"
      case .podcast: "podcast"
      case .audiobook: "audiobook"
      case .news: "news"
      case .music: "music"
      case .musicVideo: "music-video"
      case .movie: "movie"
      case .tvShow: "tv-show"
      case .tvShowEpisode: "tv-show-episode"
      }
    }
  }

  enum MediaReference {
    case my
    case unknown

    var stringValue: String {
      switch self {
      case .my: "my"
      case .unknown: "unknown"
      }
    }
  }

  struct SearchParams {
    var mode: SearchMode?
    var query: String
    var genre: String?
    var artist: String?
    var album: String?
    var title: String?
    var playlist: String?
    var reference: MediaReference
  }

  enum GateReason {
    case browse
    case search
  }

  enum NativeGateReason {
    case browse
    case search
    case play
  }

  struct Gate {
    var title: String
    var message: String?
  }

  struct GateDecision {
    var gated: Bool
    var gate: Gate?
  }

  struct NativeGateRequest {
    var reason: NativeGateReason
    var path: String?
    var search: SearchParams?
    var tracks: [Track]?
  }

  struct GateEvent {
    var reason: GateReason
  }

  struct ImageContext {
    var width: Double?
    var height: Double?
  }

  struct ImageQueryParams {
    var width: String?
    var height: String?
  }

  struct ImageSource: Equatable {
    var uri: String
    var method: HttpMethod?
    var headers: [String: String]?
    var body: String?
  }

  enum StyleDisplay: Equatable {
    case list
    case grid

    init?(fromString string: String) {
      switch string {
      case "list": self = .list
      case "grid": self = .grid
      default: return nil
      }
    }
  }

  enum ArtworkRendering: Equatable {
    case original
    case stencil

    init?(fromString string: String) {
      switch string {
      case "original": self = .original
      case "stencil": self = .stencil
      default: return nil
      }
    }
  }

  enum ImageShape: Equatable {
    case circular
    case roundedRectangle

    init?(fromString string: String) {
      switch string {
      case "circular": self = .circular
      case "rounded-rectangle": self = .roundedRectangle
      default: return nil
      }
    }
  }

  enum GridTile: Equatable {
    case plain
    case image
    case card
    case condensed

    init?(fromString string: String) {
      switch string {
      case "plain": self = .plain
      case "image": self = .image
      case "card": self = .card
      case "condensed": self = .condensed
      default: return nil
      }
    }

    var stringValue: String {
      switch self {
      case .plain: "plain"
      case .image: "image"
      case .card: "card"
      case .condensed: "condensed"
      }
    }
  }

  enum CardImage: Equatable {
    case normal
    case background

    init?(fromString string: String) {
      switch string {
      case "normal": self = .normal
      case "background": self = .background
      default: return nil
      }
    }
  }

  struct TrackStyle: Equatable {
    var display: StyleDisplay?
    var artworkRendering: ArtworkRendering?
    var imageShape: ImageShape?
    var accessorySymbol: String?
    var cardTint: String?
    var cardImage: CardImage?
  }

  // Member order matches the generated init, own properties before inherited ones (Nitro
  // flattens `extends` own-props-first): a different order still passes `swift test` but
  // breaks the app build.
  struct SectionStyle: Equatable {
    var gridWrap: Bool?
    var gridTile: GridTile?
    var display: StyleDisplay?
    var artworkRendering: ArtworkRendering?
    var imageShape: ImageShape?
    var accessorySymbol: String?
    var cardTint: String?
    var cardImage: CardImage?
  }

  struct Section: Equatable {
    var title: String?
    var style: SectionStyle?
    var path: String?
    var queue: SectionQueue?
    var children: [Track]
  }

  enum SectionQueue: Equatable {
    case section
    case path

    init?(fromString string: String) {
      switch string {
      case "section": self = .section
      case "path": self = .path
      default: return nil
      }
    }
  }

  struct ResolvedTrack: Equatable {
    var path: String
    var style: SectionStyle?
    var sections: [Section]?
    var children: [Track]?
    var carPlaySiriListButton: CarPlaySiriListButtonPosition?
    var id: String?
    var src: String?
    var artwork: Variant_String_ArtworkVariants?
    var artworkSource: ImageSource?
    var request: TrackRequest?
    var title: String
    var subtitle: String?
    var artist: String?
    var albumPath: String?
    var album: String?
    var description: String?
    var genre: String?
    var duration: Double?
    var disabled: Bool?
    var favorited: Bool?
    var live: Bool?
    var icyCharset: String?
  }

  enum PlaybackState: Equatable {
    case none
    case ready
    case playing
    case paused
    case stopped
    case loading
    case buffering
    case error
    case ended

    var stringValue: String {
      switch self {
      case .none: "none"
      case .ready: "ready"
      case .playing: "playing"
      case .paused: "paused"
      case .stopped: "stopped"
      case .loading: "loading"
      case .buffering: "buffering"
      case .error: "error"
      case .ended: "ended"
      }
    }
  }

  struct TrackMetadata: Equatable {
    var title: String?
    var artist: String?
    var albumTitle: String?
    var subtitle: String?
    var description: String?
    var artworkUri: String?
    var trackNumber: String?
    var composer: String?
    var conductor: String?
    var genre: String?
    var compilation: String?
    var station: String?
    var mediaType: String?
    var creationDate: String?
    var creationYear: String?
    var url: String?

    init(
      title: String? = nil, artist: String? = nil, albumTitle: String? = nil,
      subtitle: String? = nil, description: String? = nil, artworkUri: String? = nil,
      trackNumber: String? = nil, composer: String? = nil, conductor: String? = nil,
      genre: String? = nil, compilation: String? = nil, station: String? = nil,
      mediaType: String? = nil, creationDate: String? = nil, creationYear: String? = nil,
      url: String? = nil,
    ) {
      self.title = title
      self.artist = artist
      self.albumTitle = albumTitle
      self.subtitle = subtitle
      self.description = description
      self.artworkUri = artworkUri
      self.trackNumber = trackNumber
      self.composer = composer
      self.conductor = conductor
      self.genre = genre
      self.compilation = compilation
      self.station = station
      self.mediaType = mediaType
      self.creationDate = creationDate
      self.creationYear = creationYear
      self.url = url
    }
  }

  struct TimedMetadata: Equatable {
    var title: String?
    var artist: String?
    var album: String?
    var date: String?
    var genre: String?

    init(
      title: String? = nil, artist: String? = nil, album: String? = nil,
      date: String? = nil, genre: String? = nil,
    ) {
      self.title = title
      self.artist = artist
      self.album = album
      self.date = date
      self.genre = genre
    }
  }

  struct ChapterMetadata: Equatable {
    var startTime: Double
    var endTime: Double
    var title: String?
    var url: String?

    init(startTime: Double, endTime: Double, title: String? = nil, url: String? = nil) {
      self.startTime = startTime
      self.endTime = endTime
      self.title = title
      self.url = url
    }
  }

  // MARK: - Playback Event Types (used by Player)

  // Public like the generated enum, which `TrackPlayerError` exposes from a public property.
  public enum PlaybackErrorKind {
    case offline
    case unreachable
    case notFound
    case rejected
    case serverError
    case unplayable
    case stalled
    case unknown
  }

  struct RetryConfig {
    var maxRetries: Double?
    var maxRetryDurationMs: Double?
    var firstConnectMaxRetryDurationMs: Double?
  }

  @frozen enum Variant_Bool_RetryConfig {
    case first(Bool)
    case second(RetryConfig)
  }

  struct PlaybackError: Equatable {
    var kind: PlaybackErrorKind
    var code: String
    var message: String
    var statusCode: Double?
    var retrying: Bool?
  }

  struct Playback: Equatable {
    var state: PlaybackState
    var error: PlaybackError?
  }

  struct PlaybackErrorEvent {
    var error: PlaybackError?
  }

  struct PlaybackActiveTrackChangedEvent {
    var lastIndex: Double?
    var lastTrack: Track?
    var lastPosition: Double
    var index: Double?
    var track: Track?
  }

  struct PlaybackProgressUpdatedEvent {
    var track: Double
    var position: Double
    var duration: Double
    var buffered: Double
  }

  struct PlayingState: Equatable {
    var playing: Bool
    var buffering: Bool
  }

  struct PlaybackQueueEndedEvent {
    var track: Double
    var position: Double
  }

  struct RepeatModeChangedEvent {
    var repeatMode: RepeatMode
  }

  // MARK: - Sleep Timer Variant Stubs

  enum NullType: Equatable {
    case null
  }

  struct SleepTimerTime: Equatable {
    var time: Double
  }

  struct SleepTimerEndOfTrack: Equatable {
    var sleepWhenPlayedToEnd: Bool
  }

  indirect enum SleepTimer: Equatable {
    case first(NullType)
    case second(SleepTimerTime)
    case third(SleepTimerEndOfTrack)
  }

  struct BrowseError {
    var error: String
  }

  struct BrowserSourceCallbackParam {
    var path: String
    var routeParams: [String: String]?
  }

  indirect enum BrowseResult {
    case first(ResolvedTrack)
    case second(BrowseError)
  }

  enum Variant_ResolvedTrack_BrowseError_Promise_BrowseResult_ {
    case first(ResolvedTrack)
    case second(BrowseError)
    case third(Promise<BrowseResult>)
  }

  /// Nitro's `Promise`, supporting both already-settled and manually-settled test cases.
  final class Promise<T>: @unchecked Sendable {
    private let lock = NSLock()
    private var result: Result<T, Error>?
    private var resolvedListeners: [(T) -> Void] = []
    private var rejectedListeners: [(Error) -> Void] = []

    init() {}

    private init(_ result: Result<T, Error>?) { self.result = result }

    static func resolved(withResult result: T) -> Promise { Promise(.success(result)) }
    static func rejected(withError error: Error) -> Promise { Promise(.failure(error)) }
    static func pending() -> Promise { Promise(nil) }

    func resolve(withResult value: T) {
      let listeners: [(T) -> Void] = lock.withLock {
        guard result == nil else { return [] }
        result = .success(value)
        let pending = resolvedListeners
        resolvedListeners = []
        rejectedListeners = []
        return pending
      }
      for listener in listeners {
        listener(value)
      }
    }

    func reject(withError error: Error) {
      let listeners: [(Error) -> Void] = lock.withLock {
        guard result == nil else { return [] }
        result = .failure(error)
        let pending = rejectedListeners
        resolvedListeners = []
        rejectedListeners = []
        return pending
      }
      for listener in listeners {
        listener(error)
      }
    }

    @discardableResult
    func then(_ onResolvedListener: @escaping (T) -> Void) -> Promise {
      let settled: Result<T, Error>? = lock.withLock {
        if let result { return result }
        resolvedListeners.append(onResolvedListener)
        return nil
      }
      if case let .success(value) = settled { onResolvedListener(value) }
      return self
    }

    @discardableResult
    func `catch`(_ onRejectedListener: @escaping (Error) -> Void) -> Promise {
      let settled: Result<T, Error>? = lock.withLock {
        if let result { return result }
        rejectedListeners.append(onRejectedListener)
        return nil
      }
      if case let .failure(error) = settled { onRejectedListener(error) }
      return self
    }
  }

  struct RequestConfig: Equatable {
    var method: HttpMethod?
    var path: String?
    var baseUrl: String?
    var headers: [String: String]?
    var query: [String: String]?
    var body: String?
    var contentType: String?
    var userAgent: String?
  }

  // Sendable as the generated C++-backed struct is, for GenerationMemo.
  struct TransformableRequestConfig: @unchecked Sendable {
    var transform: ((_ request: RequestConfig, _ routeParams: [String: String]?) -> Promise<Promise<RequestConfig>>)?
    var transformSync: ((_ request: RequestConfig, _ routeParams: [String: String]?) -> Promise<RequestConfig>)?
    var method: HttpMethod?
    var path: String?
    var baseUrl: String?
    var headers: [String: String]?
    var query: [String: String]?
    var body: String?
    var contentType: String?
    var userAgent: String?
  }

  struct MediaRequestConfig {
    var resolve: ((_ track: Track) -> Promise<Promise<RequestConfig>>)?
    var resolveSync: ((_ track: Track) -> Promise<RequestConfig>)?
    var transform: ((_ request: RequestConfig, _ routeParams: [String: String]?) -> Promise<Promise<RequestConfig>>)?
    var transformSync: ((_ request: RequestConfig, _ routeParams: [String: String]?) -> Promise<RequestConfig>)?
    var method: HttpMethod?
    var path: String?
    var baseUrl: String?
    var headers: [String: String]?
    var query: [String: String]?
    var body: String?
    var contentType: String?
    var userAgent: String?
  }

  struct MediaTransformParams {
    var request: RequestConfig
    var context: ImageContext?
  }

  struct ArtworkRequestConfig {
    var resolve: ((_ track: Track) -> Promise<Promise<RequestConfig>>)?
    var resolveSync: ((_ track: Track) -> Promise<RequestConfig>)?
    var transform: ((_ params: MediaTransformParams) -> Promise<Promise<RequestConfig>>)?
    var transformSync: ((_ params: MediaTransformParams) -> Promise<RequestConfig>)?
    var imageQueryParams: ImageQueryParams?
    var method: HttpMethod?
    var path: String?
    var baseUrl: String?
    var headers: [String: String]?
    var query: [String: String]?
    var body: String?
    var contentType: String?
    var userAgent: String?
  }

  struct NativeRouteEntry {
    var path: String
    var browseCallback: ((_ param: BrowserSourceCallbackParam) -> Promise<Variant_ResolvedTrack_BrowseError_Promise_BrowseResult_>)?
    var browseConfig: TransformableRequestConfig?
    var browseStatic: ResolvedTrack?
    var searchCallback: ((_ params: SearchParams) -> Promise<Promise<[Track]>>)?
    var searchConfig: TransformableRequestConfig?
    var media: MediaRequestConfig?
    var artwork: ArtworkRequestConfig?
  }

  struct FormatNavigationErrorParams {
    var error: NavigationError
    var defaultFormatted: FormattedNavigationError
    var path: String
    var kind: NavigationErrorKind
  }

#endif
