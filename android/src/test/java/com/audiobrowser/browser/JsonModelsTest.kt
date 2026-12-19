package com.audiobrowser.browser

import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Test

class JsonModelsTest {
  private val json = Json { ignoreUnknownKeys = true }

  @Test
  fun `page without path defaults to requestedPath`() {
    val page = json.decodeFromString<JsonResolvedTrack>("""{"title":"Home"}""").toNitro("/home")
    assertEquals("/home", page.path)
    assertEquals("Home", page.title)
  }

  @Test
  fun `tabs page without title defaults to empty string`() {
    val page =
      json
        .decodeFromString<JsonResolvedTrack>("""{"path":"/__tabs__","children":[]}""")
        .toNitro("/__tabs__")
    assertEquals("/__tabs__", page.path)
    assertEquals("", page.title)
  }
}
