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

  private val mundoSkins =
    listOf(
      "Toxic Dr. Mundo",
      "Mr. Mundoverse",
      "Corporate Mundo",
      "Mundo Mundo",
      "Executioner Mundo",
      "Rageborn Mundo",
      "TPA Mundo",
      "Pool Party Mundo",
      "El Macho Mundo",
      "Frozen Prince Mundo",
      "Street Demons Dr. Mundo",
    )

  private val dravenSkins =
    listOf(
      "Soul Reaver Draven",
      "Gladiator Draven",
      "Primetime Draven",
      "Pool Party Draven",
      "Beast Hunter Draven",
      "Draven Draven",
      "Santa Draven",
      "Mecha Kingdoms Draven",
      "Ruined Draven",
      "Debonair Draven",
      "Fright Night Draven",
      "La Ilusion Draven",
      "Grand Reckoning Draven",
      "Victorious Draven",
    )

  private val sktSkins =
    listOf(
      "SKT T1 Renekton",
      "SKT T1 Elise",
      "SKT T1 Ryze",
      "SKT T1 Azir",
      "SKT T1 Kalista",
      "SKT T1 Alistar",
      "SKT T1 Syndra",
      "SKT T1 Zed",
      "SKT T1 Ekko",
      "SKT T1 Zyra",
      "SKT T1 Nami",
      "SKT T1 Jhin",
      "SKT T1 Olaf",
      "SKT T1 Zac",
    )

  private val nunuSkins =
    listOf(
      "Sasquatch Nunu & Willump",
      "Workshop Nunu & Willump",
      "Grungy Nunu & Willump",
      "Nunu & Willump Bot",
      "Demolisher Nunu & Willump",
      "TPA Nunu & Willump",
      "Zombie Nunu & Willump",
      "Papercraft Nunu & Willump",
      "Space Groove Nunu & Willump",
      "Nunu & Beelump",
      "Cosmic Paladins Nunu & Willump",
      "Fright Night Nunu & Willump",
    )

  private val akaliSkins =
    listOf(
      "K/DA Akali",
      "Prestige K/DA Akali",
      "K/DA ALL OUT Akali",
      "K/DA FIRESTARTER Ignition Akali",
    )

  private val igSkins =
    listOf(
      "iG Fiora",
      "iG Camille",
      "iG Rakan",
      "iG Kai'Sa",
      "iG LeBlanc",
      "iG Irelia",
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
  fun `matches iG skins when YouTube spells Invictus Gaming`() {
    val cases =
      listOf(
        "iG Fiora" to "Invictus Gaming Fiora Skin Spotlight - League of Legends",
        "iG Camille" to "Invictus Gaming Camille Skin Spotlight - League of Legends",
        "iG Rakan" to "Invictus Gaming Rakan Skin Spotlight - League of Legends",
        "iG Kai'Sa" to "Invictus Gaming Kai'Sa Skin Spotlight - League of Legends",
        "iG LeBlanc" to "iG LeBlanc Skin Spotlight - League of Legends",
      )
    for ((target, title) in cases) {
      assertTrue(
        "$target should match $title",
        SpotlightMatching.matchesTargetSkin(title, target, igSkins),
      )
    }
  }

  @Test
  fun `does not match another iG skin`() {
    assertFalse(
      SpotlightMatching.matchesTargetSkin(
        "Invictus Gaming Camille Skin Spotlight - League of Legends",
        "iG Fiora",
        igSkins,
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

  @Test
  fun `matches a spotlight that omits the Arcane qualifier`() {
    assertTrue(
      SpotlightMatching.matchesTargetSkin(
        "Firelight Ekko Skin Spotlight - League of Legends",
        "Arcane Firelight Ekko",
        listOf("Arcane Firelight Ekko", "Arcane Last Stand Ekko", "Star Guardian Ekko"),
      )
    )
  }

  @Test
  fun `keeps the Arcane qualifier when it is the only distinctive token`() {
    assertFalse(
      SpotlightMatching.matchesTargetSkin(
        "Jayce Skin Spotlight - League of Legends",
        "Arcane Jayce",
        listOf("Arcane Jayce"),
      )
    )
    assertTrue(
      SpotlightMatching.matchesTargetSkin(
        "Arcane Jayce Skin Spotlight - League of Legends",
        "Arcane Jayce",
        listOf("Arcane Jayce"),
      )
    )
  }

  @Test
  fun `does not confuse Firelight Ekko with Arcane Last Stand Ekko`() {
    assertFalse(
      SpotlightMatching.matchesTargetSkin(
        "Arcane Last Stand Ekko Skin Spotlight - League of Legends",
        "Arcane Firelight Ekko",
        listOf("Arcane Firelight Ekko", "Arcane Last Stand Ekko"),
      )
    )
  }

  @Test
  fun `matches Dr Mundo skins when the title omits Dr`() {
    assertTrue(
      SpotlightMatching.matchesTargetSkin(
        "Toxic Mundo Skin Spotlight - League of Legends",
        "Toxic Dr. Mundo",
        mundoSkins,
      )
    )
    assertTrue(
      SpotlightMatching.matchesTargetSkin(
        "Street Demons Mundo Skin Spotlight - League of Legends",
        "Street Demons Dr. Mundo",
        mundoSkins,
      )
    )
  }

  @Test
  fun `requires every repeated token in Mundo Mundo`() {
    assertTrue(
      SpotlightMatching.matchesTargetSkin(
        "Mundo Mundo Skin Spotlight - League of Legends",
        "Mundo Mundo",
        mundoSkins,
      )
    )
    assertFalse(
      SpotlightMatching.matchesTargetSkin(
        "Street Demons Mundo Skin Spotlight - League of Legends",
        "Mundo Mundo",
        mundoSkins,
      )
    )
    assertFalse(
      SpotlightMatching.matchesTargetSkin(
        "Toxic Mundo Skin Spotlight - League of Legends",
        "Mundo Mundo",
        mundoSkins,
      )
    )
  }

  @Test
  fun `matches TPA Mundo and Santa Draven without repeated-token conflicts`() {
    assertTrue(
      SpotlightMatching.matchesTargetSkin(
        "TPA Mundo Skin Spotlight - League of Legends",
        "TPA Mundo",
        mundoSkins,
      )
    )
    assertTrue(
      SpotlightMatching.matchesTargetSkin(
        "Santa Draven Skin Spotlight - League of Legends",
        "Santa Draven",
        dravenSkins,
      )
    )
  }

  @Test
  fun `matches Draven Draven and rejects the all skins compilation`() {
    assertTrue(
      SpotlightMatching.matchesTargetSkin(
        "Draven Draven Skin Spotlight - League of Legends",
        "Draven Draven",
        dravenSkins,
      )
    )
    assertFalse(SpotlightMatching.isCompilation("Draven Draven Skin Spotlight - League of Legends"))
    assertTrue(SpotlightMatching.isCompilation("All Draven Skins 2025"))
  }

  @Test
  fun `rejects champion skin compilations and update videos`() {
    assertTrue(SpotlightMatching.isCompilation("All Corki Skins Spotlight 2025"))
    assertTrue(
      SpotlightMatching.isCompilation("Ekko Skins Spotlight 2026 | League of Legends")
    )
    assertTrue(
      SpotlightMatching.isCompilation(
        "Corki VFX Update - Classic, Urfrider and Dragonwing"
      )
    )
    assertFalse(
      SpotlightMatching.isCompilation(
        "Dragonwing Corki Skin Spotlight - 2015 Marksman Update - League of Legends"
      )
    )
    assertFalse(SpotlightMatching.isCompilation("KDA ALL OUT Akali Skin Spotlight"))
  }

  @Test
  fun `prefers a full Dragonwing Corki spotlight over update and preview videos`() {
    val compilation =
      VideoCandidate(
        "comp0000000",
        "All Corki Skins Spotlight 2025",
        "1y ago",
        VideoSource.INDIVIDUAL,
      )
    val vfx =
      VideoCandidate(
        "vfx00000000",
        "Corki VFX Update - Classic, Urfrider and Dragonwing",
        "11y ago",
        VideoSource.INDIVIDUAL,
      )
    val old =
      VideoCandidate(
        "old00000000",
        "(OLD) Dragonwing Corki Skin Spotlight (2015 Update) - League of Legends",
        "11y ago",
        VideoSource.INDIVIDUAL,
      )
    val preview =
      VideoCandidate(
        "pre00000000",
        "Pre-Release Teaser - Dragonwing Corki Skin - League of Legends",
        "13y ago",
        VideoSource.INDIVIDUAL,
      )
    val correct =
      VideoCandidate(
        "right000000",
        "Dragonwing Corki Skin Spotlight - 2015 Marksman Update - League of Legends",
        "11y ago",
        VideoSource.INDIVIDUAL,
      )
    val best =
      SpotlightMatching.best(
        listOf(compilation, vfx, old, preview, correct),
        "Dragonwing Corki",
        listOf("Dragonwing Corki", "Urfrider Corki", "Fnatic Corki"),
      )
    assertEquals("right000000", best?.videoId)
  }

  @Test
  fun `matches SKT T1 skins when YouTube omits T1`() {
    val cases =
      listOf(
        "SKT T1 Renekton" to "SKT Renekton Skin Spotlight - League of Legends",
        "SKT T1 Elise" to "SKT Elise Skin Spotlight - League of Legends",
        "SKT T1 Ryze" to "SKT Ryze Skin Spotlight - League of Legends",
        "SKT T1 Azir" to "SKT Azir Skin Spotlight - League of Legends",
        "SKT T1 Kalista" to "SKT Kalista Skin Spotlight - League of Legends",
        "SKT T1 Alistar" to "SKT Alistar Skin Spotlight - League of Legends",
        "SKT T1 Syndra" to "SKT T1 Syndra Skin Spotlight - League of Legends",
      )
    for ((target, title) in cases) {
      assertTrue(
        "$target should match $title",
        SpotlightMatching.matchesTargetSkin(title, target, sktSkins),
      )
    }
  }

  @Test
  fun `keeps T1 when the skin is not an SKT skin`() {
    assertFalse(
      SpotlightMatching.matchesTargetSkin(
        "Xin Zhao Skin Spotlight - League of Legends",
        "T1 Xin Zhao",
        listOf("T1 Xin Zhao"),
      )
    )
  }

  @Test
  fun `rejects Paragon chroma videos for SKT skins`() {
    assertTrue(
      SpotlightMatching.isChromaVariant(
        "Paragon Chroma SKT T1 Syndra Skin Spotlight - Pre-Release - PBE Preview - League of Legends"
      )
    )
    assertFalse(
      SpotlightMatching.matchesTargetSkin(
        "Paragon Chroma SKT T1 Syndra Skin Spotlight - Pre-Release - PBE Preview - League of Legends",
        "SKT T1 Syndra",
        sktSkins,
      )
    )
    assertFalse(
      SpotlightMatching.matchesTargetSkin(
        "Paragon Chroma SKT T1 Ryze Skin Spotlight - Pre-Release - PBE Preview - League of Legends",
        "SKT T1 Ryze",
        sktSkins,
      )
    )
  }

  @Test
  fun `prefers the original SKT spotlight over the Paragon chroma`() {
    val paragonSyndra =
      VideoCandidate(
        "paragon0000",
        "Paragon Chroma SKT T1 Syndra Skin Spotlight - Pre-Release - PBE Preview - League of Legends",
        "1mo ago",
        VideoSource.INDIVIDUAL,
      )
    val syndra =
      VideoCandidate(
        "syndra00000",
        "SKT T1 Syndra Skin Spotlight - League of Legends",
        "8y ago",
        VideoSource.INDIVIDUAL,
      )
    val paragonRyze =
      VideoCandidate(
        "paragon0001",
        "Paragon Chroma SKT T1 Ryze Skin Spotlight - Pre-Release - PBE Preview - League of Legends",
        "1mo ago",
        VideoSource.INDIVIDUAL,
      )
    val ryze =
      VideoCandidate(
        "ryze0000000",
        "SKT Ryze Skin Spotlight - League of Legends",
        "8y ago",
        VideoSource.INDIVIDUAL,
      )
    assertEquals(
      "syndra00000",
      SpotlightMatching.best(listOf(paragonSyndra, syndra), "SKT T1 Syndra", sktSkins)?.videoId,
    )
    assertEquals(
      "ryze0000000",
      SpotlightMatching.best(listOf(paragonRyze, ryze), "SKT T1 Ryze", sktSkins)?.videoId,
    )
  }

  @Test
  fun `matches Nunu skins when YouTube omits Willump`() {
    assertTrue(
      SpotlightMatching.matchesTargetSkin(
        "Sasquatch Nunu (2018) Skin Spotlight - League of Legends",
        "Sasquatch Nunu & Willump",
        nunuSkins,
      )
    )
    assertTrue(
      SpotlightMatching.matchesTargetSkin(
        "Nunu Bot (2018) Skin Spotlight - League of Legends",
        "Nunu & Willump Bot",
        nunuSkins,
      )
    )
    assertTrue(
      SpotlightMatching.matchesTargetSkin(
        "Space Groove Nunu Skin Spotlight - League of Legends",
        "Space Groove Nunu & Willump",
        nunuSkins,
      )
    )
    assertFalse(
      SpotlightMatching.matchesTargetSkin(
        "Sasquatch Nunu Skin Spotlight - League of Legends",
        "Workshop Nunu & Willump",
        nunuSkins,
      )
    )
  }

  @Test
  fun `matches Nunu and Beelump without treating it as Willump`() {
    assertTrue(
      SpotlightMatching.matchesTargetSkin(
        "Nunu & Beelump Skin Spotlight - League of Legends",
        "Nunu & Beelump",
        nunuSkins,
      )
    )
  }

  @Test
  fun `matches KDA Firestarter when YouTube omits Ignition`() {
    assertTrue(
      SpotlightMatching.matchesTargetSkin(
        "K/DA FIRESTARTER Akali Skin Spotlight - Pre-Release - PBE Preview - League of Legends",
        "K/DA FIRESTARTER Ignition Akali",
        akaliSkins,
      )
    )
  }

  @Test
  fun `does not show the Firestarter video for KDA Akali`() {
    assertFalse(
      SpotlightMatching.matchesTargetSkin(
        "K/DA FIRESTARTER Akali Skin Spotlight - Pre-Release - PBE Preview - League of Legends",
        "K/DA Akali",
        akaliSkins,
      )
    )
  }

  @Test
  fun `prefers the KDA Akali spotlight over the Firestarter video`() {
    val firestarter =
      VideoCandidate(
        "fire0000000",
        "K/DA FIRESTARTER Akali Skin Spotlight - Pre-Release - PBE Preview - League of Legends",
        "1mo ago",
        VideoSource.INDIVIDUAL,
      )
    val kda =
      VideoCandidate(
        "kda00000000",
        "K/DA Akali Skin Spotlight - League of Legends",
        "8y ago",
        VideoSource.INDIVIDUAL,
      )
    val best = SpotlightMatching.best(listOf(firestarter, kda), "K/DA Akali", akaliSkins)
    assertEquals("kda00000000", best?.videoId)
  }

  @Test
  fun `prefers the Firestarter spotlight over special interactions`() {
    val interactions =
      VideoCandidate(
        "int00000000",
        "K/DA FIRESTARTER Akali Special Interactions - Full Voice English",
        "1mo ago",
        VideoSource.INDIVIDUAL,
      )
    val spotlight =
      VideoCandidate(
        "spot0000000",
        "K/DA FIRESTARTER Akali Skin Spotlight - Pre-Release - PBE Preview - League of Legends",
        "1mo ago",
        VideoSource.INDIVIDUAL,
      )
    val best =
      SpotlightMatching.best(
        listOf(interactions, spotlight),
        "K/DA FIRESTARTER Ignition Akali",
        akaliSkins,
      )
    assertEquals("spot0000000", best?.videoId)
  }
}
