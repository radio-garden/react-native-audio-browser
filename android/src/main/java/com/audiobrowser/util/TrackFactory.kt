package com.audiobrowser.util

import android.os.Bundle
import androidx.core.net.toUri
import androidx.media3.common.HeartRating
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import com.audiobrowser.R
import com.margelo.nitro.audiobrowser.Section
import com.margelo.nitro.audiobrowser.StyleDisplay
import com.margelo.nitro.audiobrowser.Track
import com.margelo.nitro.audiobrowser.TrackStyle

/**
 * The one Track → Media3 [MediaItem] conversion. A Track needs `path` or `src`; see the `src` vs
 * `path` note in GLOSSARY.md.
 */
object TrackFactory {
  @Volatile var artworkRoutes: ArtworkRoutes? = null

  /**
   * The artwork URI the session publishes for [url]: a `content://` URI from the provider for a
   * `data:` URL, which would otherwise send its bytes to every controller; on Android Automotive
   * OS, whose car media app loads artwork only from `content://`, `android.resource://` and
   * `file://` URIs, for any URL the provider serves; else [url] itself.
   */
  fun sessionArtworkUri(url: String, headers: Map<String, String>?, isSvg: Boolean): String {
    val provider = artworkRoutes ?: return url
    if (!Automotive.device && !BrowserPathHelper.isDataUrl(url)) return url
    return provider.route(url, headers, isSvg, pinned = true) ?: url
  }

  @Volatile var favoriteEnabled = false

  /**
   * Sets the heart user rating: [favorited], or unrated when that is unknown on a [playable] item,
   * so Android Automotive OS, which draws its own favorite control from it, always has one to draw.
   * None while [favoriteEnabled] is off.
   */
  fun MediaMetadata.Builder.setFavorite(
    favorited: Boolean?,
    playable: Boolean = true,
  ): MediaMetadata.Builder =
    setUserRating(
      when {
        !favoriteEnabled -> null
        favorited != null -> HeartRating(favorited)
        playable -> HeartRating()
        else -> null
      }
    )

  /** Throws unless [mediaItem] was built here, which tags it with its Track. */
  fun fromMedia3(mediaItem: MediaItem): Track {
    return mediaItem.localConfiguration!!.tag as Track
  }

  /**
   * A browsable Track for a section's "view more" row (ADR 0010). It carries the section's style,
   * `display` included: nothing else can declare the layout of the page it opens, and without it
   * Android Auto renders that page as a list. It is titled by the section, since car media apps
   * head the opened page with the tapped row's title, and subtitled by [viewMoreTitle], which a
   * section without a title takes as its title.
   */
  fun navigationTrack(section: Section, viewMoreTitle: String): Track {
    val sectionTitle = section.title?.takeIf { it.isNotBlank() }
    return Track(
      id = null,
      path = section.path,
      src = null,
      artwork = null,
      artworkSource = null,
      request = null,
      title = sectionTitle ?: viewMoreTitle,
      subtitle = viewMoreTitle.takeIf { sectionTitle != null },
      artist = null,
      albumPath = null,
      album = null,
      description = null,
      genre = null,
      duration = null,
      style =
        section.style?.let {
          TrackStyle(
            display = it.display,
            artworkRendering = it.artworkRendering,
            imageShape = it.imageShape,
            accessorySymbol = it.accessorySymbol,
            cardTint = it.cardTint,
            cardImage = it.cardImage,
          )
        },
      disabled = null,
      favorited = null,
      live = null,
      icyCharset = null,
    )
  }

  /**
   * A section's "view more" row (see [navigationTrack]). In a grid section it is a tile, which
   * Android Auto draws as a broken image when it has no artwork. It carries [artwork] when the
   * provider can serve it; else the library's arrow icon from the app's resources. Both go through
   * [routes], whose provider draws them at the car's size hint. Pinned, as a car may redraw a page
   * it cached after the registry is cleared.
   */
  fun toNavigationMediaItem(
    section: Section,
    viewMoreTitle: String,
    artwork: String?,
    routes: ArtworkRoutes,
  ): MediaItem {
    val track = navigationTrack(section, viewMoreTitle)
    val icon =
      if (section.style?.display == StyleDisplay.GRID) {
        artwork?.let { routes.route(it, null, SvgArtworkRenderer.isSvgUrl(it), pinned = true) }
          ?: routes.route(
            "android.resource://${routes.packageName}/${R.drawable.audio_browser_view_more}",
            null,
            isSvg = false,
            pinned = true,
          )
      } else {
        null
      }
    val metadata =
      metadataBuilder(track, MediaExtrasBuilder.buildNavigation(track, section))
        .setArtworkUri(icon?.toUri())
        .build()
    return buildMediaItem(track, metadata, queueMediaId(track))
  }

  fun toMedia3(tracks: Array<Track>): List<MediaItem> {
    return tracks.map { toMedia3(it) }
  }

  fun toMedia3(track: Track): MediaItem {
    val artwork =
      artworkUri(track)?.let { sessionArtworkUri(it, track.artworkSource?.headers, isSvg(track)) }
    val metadata =
      metadataBuilder(track, MediaExtrasBuilder.build(track))
        .setArtworkUri(artwork?.toUri())
        .build()
    return buildMediaItem(track, metadata, queueMediaId(track))
  }

  /**
   * Routes [ArtworkUris.isServable] artwork through the `content://` provider of [routes], so
   * headers and SVG rendering apply in this process and no bytes cross the Binder. Other artwork
   * (another package's resources, resources by name, `file://`) passes through unchanged.
   */
  fun toBrowseMediaItem(
    track: Track,
    routes: ArtworkRoutes,
    section: Section? = null,
    mediaId: String = browseMediaId(track),
  ): MediaItem {
    val artwork =
      artworkUri(track)?.let {
        routes.route(it, track.artworkSource?.headers, isSvg(track), pinned = false) ?: it
      }
    val metadata =
      metadataBuilder(track, MediaExtrasBuilder.build(track, section))
        .setArtworkUri(artwork?.toUri())
        .build()
    return buildMediaItem(track, metadata, mediaId)
  }

  // Queue items keep the stable `id` (ADR 0008); browsable tracks keep `path` so parentIds stay
  // resolvable.
  private fun queueMediaId(track: Track): String {
    val stableId = if (track.src != null) track.id?.takeUnless { it.isBlank() } else null
    return stableId
      ?: track.path
      ?: track.src
      ?: throw IllegalArgumentException(
        "Track must have either path or src defined. Track: title='${track.title}', artist='${track.artist}'"
      )
  }

  // Playable browse rows carry their contextual `path` (ADR 0016) so a tap names the list it came
  // from even when a controller opens a subscribed level without onGetChildren.
  private fun browseMediaId(track: Track): String {
    val contextualPath =
      if (track.src != null) track.path?.takeIf(BrowserPathHelper::isContextual) else null
    return contextualPath ?: queueMediaId(track)
  }

  private fun isSvg(track: Track): Boolean =
    SvgArtworkRenderer.isSvgUrl(artworkUri(track)) ||
      SvgArtworkRenderer.isSvgUrl(track.artwork?.url)

  private fun artworkUri(track: Track): String? = track.artworkSource?.uri ?: track.artwork?.url

  private fun metadataBuilder(track: Track, extras: Bundle): MediaMetadata.Builder =
    MediaMetadata.Builder()
      .setTitle(track.title)
      // The list line shows `subtitle`; the now-playing pipeline re-stamps it from `artist`.
      .setArtist(track.subtitle)
      .setAlbumTitle(track.album)
      .setDescription(track.description)
      .setGenre(track.genre)
      .setIsBrowsable(track.src == null)
      .setIsPlayable(track.src != null)
      .setExtras(extras)
      .setFavorite(track.favorited, playable = track.src != null)

  private fun buildMediaItem(track: Track, metadata: MediaMetadata, mediaId: String): MediaItem {
    return MediaItem.Builder()
      .setMediaId(mediaId)
      .setUri(track.src)
      // A controller replaying this item after process death sends back only mediaId and
      // requestMetadata, and an id mediaId cannot be played on its own: resolveMediaItemToTrack
      // rebuilds the track from this.
      .setRequestMetadata(
        MediaItem.RequestMetadata.Builder().setMediaUri(track.src?.toUri()).build()
      )
      .setMediaMetadata(metadata)
      .setTag(track)
      .build()
  }
}
