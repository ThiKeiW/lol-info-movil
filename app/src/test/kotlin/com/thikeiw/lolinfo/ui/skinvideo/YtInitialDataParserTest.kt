package com.thikeiw.lolinfo.ui.skinvideo

import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Test

class YtInitialDataParserTest {

  private val json = Json {
    ignoreUnknownKeys = true
    isLenient = true
  }

  @Test
  fun `parses classic videoRenderer results`() {
    val html =
      """
      <html><script>var ytInitialData = {"contents":{"videoRenderer":{"videoId":"abc12345678","title":{"runs":[{"text":"Black Alistar Skin Spotlight"}]},"publishedTimeText":{"simpleText":"5mo ago"}}}};</script></html>
      """
        .trimIndent()
    val page = YtInitialDataParser.parse(html, json)
    assertEquals(1, page.videos.size)
    assertEquals("abc12345678", page.videos.first().videoId)
    assertEquals("Black Alistar Skin Spotlight", page.videos.first().title)
    assertEquals("5mo ago", page.videos.first().publishedText)
  }

  @Test
  fun `parses lockup playlists and videos`() {
    val html =
      """
      <script>var ytInitialData = {"a":{"lockupViewModel":{"contentId":"PL123","contentType":"LOCKUP_CONTENT_TYPE_PLAYLIST","metadata":{"lockupMetadataViewModel":{"title":{"content":"Anivia (2013 Texture Update) Skins"},"metadata":{"contentMetadataViewModel":{"metadataRows":[{"metadataParts":[{"text":{"content":"SkinSpotlights"}}]}]}}}}}},"b":{"lockupViewModel":{"contentId":"vid12345678","contentType":"LOCKUP_CONTENT_TYPE_VIDEO","metadata":{"lockupMetadataViewModel":{"title":{"content":"Blackfrost Anivia Skin Spotlight"}}}}}};</script>
      """
        .trimIndent()
    val page = YtInitialDataParser.parse(html, json)
    assertEquals(1, page.playlists.size)
    assertEquals("PL123", page.playlists.first().playlistId)
    assertEquals("SkinSpotlights", page.playlists.first().channel)
    assertEquals(1, page.videos.size)
    assertEquals("vid12345678", page.videos.first().videoId)
  }

  @Test
  fun `brace matching ignores braces inside strings`() {
    val html =
      """
      <script>var ytInitialData = {"videoRenderer":{"videoId":"abc12345678","title":{"simpleText":"Anivia {Braces} Skin Spotlight"},"publishedTimeText":{"simpleText":"1y ago"}}};</script>
      """
        .trimIndent()
    val page = YtInitialDataParser.parse(html, json)
    assertEquals("Anivia {Braces} Skin Spotlight", page.videos.first().title)
  }

  @Test
  fun `parses the javascript array from the web fallback`() {
    val raw =
      """[{"videoId":"abc12345678","title":"Black Alistar Skin Spotlight","published":"5mo ago"}]"""
    val videos = YtInitialDataParser.parseVideoArray(raw, json)
    assertEquals(1, videos.size)
    assertEquals("abc12345678", videos.first().videoId)
    assertEquals(VideoSource.INDIVIDUAL, videos.first().source)
  }
}
