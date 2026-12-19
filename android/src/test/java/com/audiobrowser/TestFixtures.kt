package com.audiobrowser

import com.audiobrowser.model.RetryPolicy
import com.audiobrowser.util.JsPromise
import com.audiobrowser.util.artworkOf
import com.margelo.nitro.audiobrowser.ArtworkRendering
import com.margelo.nitro.audiobrowser.ArtworkRequestConfig
import com.margelo.nitro.audiobrowser.CardImage
import com.margelo.nitro.audiobrowser.Func_std__shared_ptr_Promise_RequestConfig___RequestConfig_std__optional_std__unordered_map_std__string__std__string__
import com.margelo.nitro.audiobrowser.Func_std__shared_ptr_Promise_std__shared_ptr_Promise_RequestConfig_____RequestConfig_std__optional_std__unordered_map_std__string__std__string__
import com.margelo.nitro.audiobrowser.GridTile
import com.margelo.nitro.audiobrowser.ImageQueryParams
import com.margelo.nitro.audiobrowser.ImageShape
import com.margelo.nitro.audiobrowser.ImageSource
import com.margelo.nitro.audiobrowser.MediaRequestConfig
import com.margelo.nitro.audiobrowser.MediaTransformParams
import com.margelo.nitro.audiobrowser.NativeBrowserConfiguration
import com.margelo.nitro.audiobrowser.NativeRouteEntry
import com.margelo.nitro.audiobrowser.RequestConfig
import com.margelo.nitro.audiobrowser.ResolvedTrack
import com.margelo.nitro.audiobrowser.Section
import com.margelo.nitro.audiobrowser.SectionStyle
import com.margelo.nitro.audiobrowser.StyleDisplay
import com.margelo.nitro.audiobrowser.Track
import com.margelo.nitro.audiobrowser.TrackStyle
import com.margelo.nitro.audiobrowser.TransformableRequestConfig
import com.margelo.nitro.core.Promise
import java.time.Duration

/**
 * Shared test values, and builders for Nitro structs, whose generated constructors take every
 * field, so a new field breaks only this file instead of every test.
 */
object TestFixtures {

  /**
   * Retries with give-up budgets no test reaches. Waits that advance the clock while ExoPlayer's
   * real threads lag behind it would otherwise pass the default budgets and end a slow machine's
   * Load.
   */
  val endlessRetry = Duration.ofHours(1).toMillis().let { RetryPolicy.Infinite(it, it) }

  fun track(
    title: String = "T",
    id: String? = null,
    src: String? = "https://s/a.mp3",
    artwork: String? = null,
    artist: String? = null,
    album: String? = null,
    favorited: Boolean? = null,
    disabled: Boolean? = null,
    style: TrackStyle? = null,
    live: Boolean? = null,
  ) =
    Track(
      id = id,
      path = null,
      src = src,
      artwork = artworkOf(artwork),
      artworkSource = null,
      request = null,
      title = title,
      subtitle = null,
      artist = artist,
      albumPath = null,
      album = album,
      description = null,
      genre = null,
      duration = null,
      style = style,
      disabled = disabled,
      favorited = favorited,
      live = live,
      icyCharset = null,
    )

  fun section(
    children: Array<Track> = emptyArray(),
    title: String? = null,
    style: SectionStyle? = null,
    path: String? = null,
  ) = Section(title = title, style = style, path = path, queue = null, children = children)

  fun transformableConfig(
    baseUrl: String? = null,
    path: String? = null,
    query: Map<String, String>? = null,
    headers: Map<String, String>? = null,
  ) =
    TransformableRequestConfig(
      transform = null,
      transformSync = null,
      method = null,
      path = path,
      baseUrl = baseUrl,
      headers = headers,
      query = query,
      body = null,
      contentType = null,
      userAgent = null,
    )

  /** A resolved Nitro nested promise, matching an async JS callback's double-wrapped return. */
  fun <T> nested(value: T): Promise<Promise<T>> =
    JsPromise<Promise<T>>()
      .apply { resolve(JsPromise<T>().apply { resolve(value) }.promise) }
      .promise

  /**
   * A layer `transform` whose JS promise rejects with a [name] error of [message]: Nitro gives the
   * rejection as `name: message`.
   */
  fun throwingTransform(message: String, name: String = "Error") =
    Func_std__shared_ptr_Promise_std__shared_ptr_Promise_RequestConfig_____RequestConfig_std__optional_std__unordered_map_std__string__std__string__ {
      _,
      _ ->
      val js = JsPromise<RequestConfig>().apply { reject(Exception("$name: $message")) }
      JsPromise<Promise<RequestConfig>>().apply { resolve(js.promise) }.promise
    }

  fun throwingTransformSync(message: String) =
    Func_std__shared_ptr_Promise_RequestConfig___RequestConfig_std__optional_std__unordered_map_std__string__std__string__ {
      _,
      _ ->
      JsPromise<RequestConfig>().apply { reject(Exception(message)) }.promise
    }

  /** A sync transform whose promise never settles, as from JS that never answers. */
  fun silentTransformSync() =
    Func_std__shared_ptr_Promise_RequestConfig___RequestConfig_std__optional_std__unordered_map_std__string__std__string__ {
      _,
      _ ->
      JsPromise<RequestConfig>().promise
    }

  fun mediaConfig(
    baseUrl: String? = null,
    path: String? = null,
    query: Map<String, String>? = null,
    headers: Map<String, String>? = null,
    resolveSync: ((Track) -> Promise<RequestConfig>)? = null,
    transformSync: ((RequestConfig, Map<String, String>?) -> Promise<RequestConfig>)? = null,
  ) =
    MediaRequestConfig(
      resolve = null,
      resolveSync = resolveSync,
      transform = null,
      transformSync = transformSync,
      method = null,
      path = path,
      baseUrl = baseUrl,
      headers = headers,
      query = query,
      body = null,
      contentType = null,
      userAgent = null,
    )

  fun browseTrack(
    title: String = "T",
    path: String = "https://api.example.com/channel/abc",
    artwork: String? = null,
    artworkSource: ImageSource? = null,
    style: TrackStyle? = null,
  ) =
    Track(
      id = null,
      path = path,
      src = null,
      artwork = artworkOf(artwork),
      artworkSource = artworkSource,
      request = null,
      title = title,
      subtitle = null,
      artist = null,
      albumPath = null,
      album = null,
      description = null,
      genre = null,
      duration = null,
      style = style,
      disabled = null,
      favorited = null,
      live = null,
      icyCharset = null,
    )

  fun resolvedTrack(
    path: String = "/container",
    title: String = "Container",
    children: Array<Track>? = null,
    sections: Array<Section>? = null,
    style: SectionStyle? = null,
  ) =
    ResolvedTrack(
      path = path,
      style = style,
      sections = sections,
      children = children,
      carPlaySiriListButton = null,
      id = null,
      src = null,
      artwork = null,
      artworkSource = null,
      request = null,
      title = title,
      subtitle = null,
      artist = null,
      albumPath = null,
      album = null,
      description = null,
      genre = null,
      duration = null,
      disabled = null,
      favorited = null,
      live = null,
      icyCharset = null,
    )

  fun browserConfiguration() =
    NativeBrowserConfiguration(
      path = null,
      request = null,
      requestResolver = null,
      browse = null,
      browseResolver = null,
      media = null,
      artwork = null,
      nowPlayingArtwork = null,
      routes = null,
      singleTrack = null,
      handleTrackLoad = null,
      androidControllerOfflineError = null,
      viewMoreTitle = null,
      viewMoreArtwork = null,
      carPlayLoadingTitle = null,
      resolveAlbumPath = null,
      formatNavigationError = null,
      findTrack = null,
    )

  /**
   * A route serving [browseStatic] verbatim: the one browse arm that needs neither the JNI bridge
   * nor HTTP.
   */
  fun staticRoute(path: String, browseStatic: ResolvedTrack) =
    NativeRouteEntry(
      path = path,
      browseCallback = null,
      browseConfig = null,
      browseStatic = browseStatic,
      searchCallback = null,
      searchConfig = null,
      media = null,
      artwork = null,
    )

  fun artworkConfig(
    path: String? = null,
    query: Map<String, String>? = null,
    headers: Map<String, String>? = null,
    imageQueryParams: ImageQueryParams? = null,
    resolveSync: ((Track) -> Promise<RequestConfig>)? = null,
    baseUrl: String? = null,
    transformSync: ((MediaTransformParams) -> Promise<RequestConfig>)? = null,
  ) =
    ArtworkRequestConfig(
      resolve = null,
      resolveSync = resolveSync,
      transform = null,
      transformSync = transformSync,
      imageQueryParams = imageQueryParams,
      method = null,
      path = path,
      baseUrl = baseUrl,
      headers = headers,
      query = query,
      body = null,
      contentType = null,
      userAgent = null,
    )

  fun trackStyle(
    display: StyleDisplay? = null,
    artworkRendering: ArtworkRendering? = null,
    imageShape: ImageShape? = null,
    accessorySymbol: String? = null,
    cardTint: String? = null,
    cardImage: CardImage? = null,
  ) =
    TrackStyle(
      display = display,
      artworkRendering = artworkRendering,
      imageShape = imageShape,
      accessorySymbol = accessorySymbol,
      cardTint = cardTint,
      cardImage = cardImage,
    )

  fun sectionStyle(
    display: StyleDisplay? = null,
    artworkRendering: ArtworkRendering? = null,
    imageShape: ImageShape? = null,
    accessorySymbol: String? = null,
    cardTint: String? = null,
    cardImage: CardImage? = null,
    gridWrap: Boolean? = null,
    gridTile: GridTile? = null,
  ) =
    SectionStyle(
      gridWrap = gridWrap,
      gridTile = gridTile,
      display = display,
      artworkRendering = artworkRendering,
      imageShape = imageShape,
      accessorySymbol = accessorySymbol,
      cardTint = cardTint,
      cardImage = cardImage,
    )
}
