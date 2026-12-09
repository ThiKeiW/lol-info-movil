package com.thikeiw.lolinfo.ui.skinvideo

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SpotlightMatchingTest {

  private val alistarSkins =
    listOf(
      "Black Alistar",
      "Black Alistar Modern",
      "Moo Cow Alistar",
      "Conqueror Alistar",
    )

  @Test
  fun `does not match the more specific Black Alistar Modern video`() {
    assertFalse(
      SpotlightMatching.matchesTargetSkin(
        "Black Alistar Modern Skin Spotlight",
        "Black Alistar",
        alistarSkins,
      )
    )
  }

  @Test
  fun `matches the Modern skin when requested`() {
    assertTrue(
      SpotlightMatching.matchesTargetSkin(
        "Black Alistar Modern Skin Spotlight",
        "Black Alistar Modern",
        alistarSkins,
      )
    )
  }

  @Test
  fun `accepts the exact Black Alistar spotlight with an update marker`() {
    assertTrue(
      SpotlightMatching.matchesTargetSkin(
        "Black Alistar (2015 Update) Skin Spotlight",
        "Black Alistar",
        alistarSkins,
      )
    )
  }

  @Test
  fun `rejects chroma variants named in parentheses`() {
    assertFalse(
      SpotlightMatching.matchesTargetSkin(
        "Moo Cow Alistar (Rose Quartz) Skin Spotlight",
        "Moo Cow Alistar",
        alistarSkins,
      )
    )
  }

  @Test
  fun `accepts an ASU year marker in parentheses`() {
    assertTrue(
      SpotlightMatching.matchesTargetSkin(
        "Resistance Caitlyn (2024 ASU) Skin Spotlight",
        "Resistance Caitlyn",
        listOf("Resistance Caitlyn", "Sheriff Caitlyn"),
      )
    )
  }

  @Test
  fun `rejects chibi and unbound TFT skins`() {
    assertTrue(SpotlightMatching.isTftVariant("Chibi Black Alistar Skin Spotlight"))
    assertTrue(SpotlightMatching.isTftVariant("Unbound Black Alistar Skin Spotlight"))
    assertFalse(
      SpotlightMatching.matchesTargetSkin(
        "Chibi Black Alistar Skin Spotlight",
        "Black Alistar",
        alistarSkins,
      )
    )
  }

  @Test
  fun `ignores a more recent TFT video`() {
    val tft =
      VideoCandidate(
        "chibi123456",
        "Chibi Black Alistar Skin Spotlight",
        "1mo ago",
        VideoSource.INDIVIDUAL,
      )
    val valid =
      VideoCandidate(
        "valid123456",
        "Black Alistar Skin Spotlight",
        "11y ago",
        VideoSource.INDIVIDUAL,
      )
    val best = SpotlightMatching.best(listOf(tft, valid), "Black Alistar", alistarSkins)
    assertEquals("valid123456", best?.videoId)
  }

  @Test
  fun `rejects compilation videos`() {
    assertTrue(SpotlightMatching.isCompilation("Alistar All Skins Comparison"))
    assertNull(
      SpotlightMatching.best(
        listOf(
          VideoCandidate(
            "aaaaaaaaaaa",
            "Blackfrost Anivia All Skins Comparison",
            null,
            VideoSource.INDIVIDUAL,
          )
        ),
        "Blackfrost Anivia",
        listOf("Blackfrost Anivia"),
      )
    )
  }

  @Test
  fun `matches KDA without the slash`() {
    assertTrue(
      SpotlightMatching.matchesTargetSkin(
        "KDA Akali Skin Spotlight",
        "K/DA Akali",
        listOf("K/DA Akali", "K/DA ALL OUT Akali"),
      )
    )
  }

  @Test
  fun `does not confuse KDA with KDA ALL OUT`() {
    assertFalse(
      SpotlightMatching.matchesTargetSkin(
        "KDA ALL OUT Akali Skin Spotlight",
        "K/DA Akali",
        listOf("K/DA Akali", "K/DA ALL OUT Akali"),
      )
    )
  }

  @Test
  fun `prefers the most recent valid video`() {
    val older =
      VideoCandidate(
        "aaaaaaaaaaa",
        "Blackfrost Anivia Skin Spotlight",
        "11y ago",
        VideoSource.PLAYLIST,
      )
    val newer =
      VideoCandidate(
        "bbbbbbbbbbb",
        "Blackfrost Anivia Skin Spotlight",
        "5mo ago",
        VideoSource.INDIVIDUAL,
      )
    val best =
      SpotlightMatching.best(
        listOf(older, newer),
        "Blackfrost Anivia",
        listOf("Blackfrost Anivia"),
      )
    assertEquals("bbbbbbbbbbb", best?.videoId)
  }

  @Test
  fun `prefers a year update playlist over a generic one`() {
    val generic = PlaylistCandidate("PLgeneric00", "Anivia Skins", "SkinSpotlights", 0)
    val updated =
      PlaylistCandidate("PLupdated00", "Anivia (2013 Texture Update) Skins", "SkinSpotlights", 1)
    val ranked = SpotlightMatching.rankPlaylists(listOf(generic, updated), "Anivia")
    assertEquals("PLupdated00", ranked?.playlistId)
  }

  @Test
  fun `prefers an ASU playlist over a generic one`() {
    val generic = PlaylistCandidate("PLgeneric00", "Caitlyn Skins", "SkinSpotlights", 0)
    val asu = PlaylistCandidate("PLasu000000", "Caitlyn (2024 ASU) Skins", "SkinSpotlights", 1)
    val ranked = SpotlightMatching.rankPlaylists(listOf(generic, asu), "Caitlyn")
    assertEquals("PLasu000000", ranked?.playlistId)
  }

  @Test
  fun `rejects chibi playlists`() {
    val chibi = PlaylistCandidate("PLchibi0000", "Chibi Ahri Skins", "SkinSpotlights", 0)
    assertNull(SpotlightMatching.rankPlaylists(listOf(chibi), "Ahri"))
  }

  @Test
  fun `filters wild rift playlists`() {
    val wildRift =
      PlaylistCandidate(
        "PLwild00000",
        "Anivia Skins | Wild Rift",
        "SkinSpotlights Wild Rift",
        0,
      )
    assertNull(SpotlightMatching.rankPlaylists(listOf(wildRift), "Anivia"))
  }
}
