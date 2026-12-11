package com.thikeiw.lolinfo.util

import org.junit.Assert.assertEquals
import org.junit.Test

class SkinSpotlightTest {

  @Test
  fun `links to channel search with encoded skin name`() {
    assertEquals(
      "https://www.youtube.com/@SkinSpotlights/search?query=Dynasty+Ahri+-unbound+-chibi",
      skinSpotlightUrl("Ahri", "Dynasty Ahri"),
    )
  }

  @Test
  fun `keeps champion and skin separate when skin name does not include the champion`() {
    assertEquals(
      "https://www.youtube.com/@SkinSpotlights/search?query=Parche+Skin+-unbound+-chibi",
      skinSpotlightUrl("Parche", "Skin"),
    )
  }

  @Test
  fun `uses skin name only for base skins`() {
    assertEquals(
      "https://www.youtube.com/@SkinSpotlights/search?query=Nami+-unbound+-chibi",
      skinSpotlightUrl("Nami", "Nami"),
    )
  }

  @Test
  fun `can retry channel search without TFT exclusions`() {
    assertEquals(
      "https://www.youtube.com/@SkinSpotlights/search?query=Nightbringer+Yasuo",
      SpotlightUrls.searchUrl("Nightbringer Yasuo", excludeTft = false),
    )
  }

  @Test
  fun `builds the playlist search url filtered to playlists`() {
    assertEquals(
      "https://www.youtube.com/results?search_query=Alistar+SkinSpotlights+-unbound+-chibi&sp=EgIQAw%3D%3D",
      SpotlightUrls.playlistSearchUrl("Alistar"),
    )
  }

  @Test
  fun `uses Nunu for search when champion is Nunu and Willump`() {
    assertEquals(
      "https://www.youtube.com/@SkinSpotlights/search?query=Sasquatch+Nunu+-unbound+-chibi",
      skinSpotlightUrl("Nunu & Willump", "Sasquatch Nunu & Willump"),
    )
  }

  @Test
  fun `uses Nunu for playlist search when champion is Nunu and Willump`() {
    assertEquals(
      "https://www.youtube.com/results?search_query=Nunu+SkinSpotlights+-unbound+-chibi&sp=EgIQAw%3D%3D",
      SpotlightUrls.playlistSearchUrl("Nunu & Willump"),
    )
  }

  @Test
  fun `builds a playlist url`() {
    assertEquals(
      "https://www.youtube.com/playlist?list=PLrum9hQsVLkJ4gRM7sa1niA4KYIF0-WLC",
      SpotlightUrls.playlistUrl("PLrum9hQsVLkJ4gRM7sa1niA4KYIF0-WLC"),
    )
  }
}
