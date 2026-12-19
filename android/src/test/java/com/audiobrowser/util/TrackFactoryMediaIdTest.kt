package com.audiobrowser.util

import com.audiobrowser.TestFixtures
import com.audiobrowser.browser.BrowseArtworkRegistry
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/**
 * Queue items carry the stable `id` (ADR 0008), while playable browse rows carry their contextual
 * path (ADR 0016) so a tap names the list it came from.
 */
@RunWith(RobolectricTestRunner::class)
class TrackFactoryMediaIdTest {

  @Test
  fun `playable track with id uses the stable id as mediaId`() {
    val track = TestFixtures.track(id = "abc123", src = "/listen/abc123/channel.mp3")
    assertEquals("abc123", TrackFactory.toMedia3(track).mediaId)
  }

  @Test
  fun `stable id wins over the contextual path for playable tracks`() {
    val track =
      TestFixtures.track(id = "abc123", src = "/listen/abc123/channel.mp3")
        .copy(path = "/home?__trackId=%2Flisten%2Fabc123%2Fchannel.mp3")
    assertEquals("abc123", TrackFactory.toMedia3(track).mediaId)
  }

  @Test
  fun `playable track without id falls back to path then src`() {
    val withPath = TestFixtures.track(src = "/a.mp3").copy(path = "/home?__trackId=%2Fa.mp3")
    assertEquals("/home?__trackId=%2Fa.mp3", TrackFactory.toMedia3(withPath).mediaId)

    val srcOnly = TestFixtures.track(src = "/a.mp3")
    assertEquals("/a.mp3", TrackFactory.toMedia3(srcOnly).mediaId)
  }

  @Test
  fun `browsable-only track keeps path as mediaId even with an id`() {
    // Navigation parentIds must stay resolvable paths.
    val track = TestFixtures.browseTrack(path = "/stations").copy(id = "abc123")
    assertEquals("/stations", TrackFactory.toMedia3(track).mediaId)
  }

  @Test
  fun `blank id is ignored`() {
    val track = TestFixtures.track(id = " ", src = "/a.mp3")
    assertEquals("/a.mp3", TrackFactory.toMedia3(track).mediaId)
  }

  @Test
  fun `playable uri rides in requestMetadata for replay after process death`() {
    val track = TestFixtures.track(id = "abc123", src = "https://s/a.mp3")
    assertEquals(
      "https://s/a.mp3",
      TrackFactory.toMedia3(track).requestMetadata.mediaUri.toString(),
    )
  }

  @Test
  fun `browse row with contextual path uses the contextual path as mediaId even with an id`() {
    val routes = ArtworkRoutes(BrowseArtworkRegistry(), "com.test")
    val track =
      TestFixtures.track(id = "abc123", src = "/listen/abc123/channel.mp3")
        .copy(path = "/recent?__trackId=abc123&__index=0")
    assertEquals(
      "/recent?__trackId=abc123&__index=0",
      TrackFactory.toBrowseMediaItem(track, routes).mediaId,
    )
  }

  @Test
  fun `browse row without a contextual path keeps the stable id as mediaId`() {
    val routes = ArtworkRoutes(BrowseArtworkRegistry(), "com.test")
    val searchHit = TestFixtures.track(id = "abc123", src = "/listen/abc123/channel.mp3")
    assertEquals("abc123", TrackFactory.toBrowseMediaItem(searchHit, routes).mediaId)

    val withPlainPath = searchHit.copy(path = "/stations/abc123")
    assertEquals("abc123", TrackFactory.toBrowseMediaItem(withPlainPath, routes).mediaId)
  }
}
