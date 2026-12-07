package com.thikeiw.lolinfo.ui.stats

import com.thikeiw.lolinfo.domain.model.Champion
import com.thikeiw.lolinfo.domain.model.Skin
import org.junit.Assert.assertEquals
import org.junit.Test

class CollectionStatsTest {

  @Test
  fun `ignores base skins and aggregates the owned collection`() {
    val stats = computeCollectionStats(FAKE_SKINS, FAKE_CHAMPIONS)

    assertEquals(4, stats.totalSkins)
    assertEquals(3, stats.ownedSkins)
    assertEquals(2, stats.totalChampions)
    assertEquals(2, stats.ownedChampions)
    assertEquals(4145, stats.ownedRp)
    assertEquals(150, stats.ownedMe)
    assertEquals(75, stats.completionPercent)
    assertEquals(listOf("epic", "legendary"), stats.rarity.map { it.label })
    assertEquals(listOf(2, 1), stats.rarity.map { it.count })
    assertEquals(listOf("Ahri", "Aatrox"), stats.champions.map { it.name })
    assertEquals(listOf(2, 1), stats.champions.map { it.count })
    assertEquals(
      listOf("https://example.com/Ahri.png", "https://example.com/Aatrox.png"),
      stats.champions.map { it.imageUrl },
    )
    assertEquals(RoleCoverage(null, 2, 2), stats.roleCoverage.first())
    assertEquals(RoleCoverage("mage", 1, 1), stats.roleCoverage.first { it.role == "mage" })
    assertEquals(RoleCoverage("support", 0, 0), stats.roleCoverage.first { it.role == "support" })
  }

  @Test
  fun `returns an empty summary without catalog data`() {
    val stats = computeCollectionStats(emptyList(), emptyList())

    assertEquals(0, stats.totalSkins)
    assertEquals(0, stats.ownedSkins)
    assertEquals(0, stats.completionPercent)
    assertEquals(0f, stats.completionFraction)
    assertEquals(emptyList<StatBucket>(), stats.rarity)
    assertEquals(emptyList<ChampionBucket>(), stats.champions)
  }

  @Test
  fun `limits the top champions`() {
    val stats = computeCollectionStats(FAKE_SKINS, FAKE_CHAMPIONS, championLimit = 1)

    assertEquals(1, stats.champions.size)
    assertEquals("Ahri", stats.champions.single().name)
  }

  @Test
  fun `excludes skins without rarity from the rarity chart`() {
    val stats =
      computeCollectionStats(
        listOf(skin(id = 9, championId = "Ahri", championName = "Ahri", num = 1, isOwned = true)),
        FAKE_CHAMPIONS,
      )

    assertEquals(1, stats.ownedSkins)
    assertEquals(emptyList<StatBucket>(), stats.rarity)
  }

  @Test
  fun `keeps rare in rarity stats so the chart can filter it by icon availability`() {
    val stats =
      computeCollectionStats(
        listOf(
          skin(
            id = 10,
            championId = "Ahri",
            championName = "Ahri",
            num = 1,
            rarity = "kRare",
            isOwned = true,
          )
        ),
        FAKE_CHAMPIONS,
      )

    assertEquals(listOf("rare"), stats.rarity.map { it.label })
  }

  @Test
  fun `maps CommunityDragon rarity codes to chart categories`() {
    assertEquals("epic", normalizeRarity("kEpic"))
    assertEquals("legendary", normalizeRarity("kLegendary"))
    assertEquals("ultimate", normalizeRarity("kUltimate"))
    assertEquals(RARITY_NONE, normalizeRarity(null))
    assertEquals(RARITY_NONE, normalizeRarity("  "))
    assertEquals(RARITY_OTHER, normalizeRarity("NoRarity"))
  }
}

private fun skin(
  id: Int,
  championId: String,
  championName: String,
  num: Int,
  rarity: String? = null,
  skinLines: List<String> = emptyList(),
  priceRp: Int? = null,
  priceMe: Int? = null,
  isFavorite: Boolean = false,
  isOwned: Boolean = false,
) =
  Skin(
    id = id,
    championId = championId,
    num = num,
    name = "Skin $id",
    rarity = rarity,
    isLegacy = false,
    skinLines = skinLines,
    splashUrl = "",
    loadingUrl = "",
    priceRp = priceRp,
    priceMe = priceMe,
    championName = championName,
    isFavorite = isFavorite,
    isOwned = isOwned,
  )

private val FAKE_CHAMPIONS =
  listOf(
    champion("Ahri", "Ahri", listOf("Mage", "Assassin")),
    champion("Aatrox", "Aatrox", listOf("Fighter")),
  )

private fun champion(id: String, name: String, tags: List<String>) =
  Champion(
    id = id,
    key = 0,
    name = name,
    title = "",
    blurb = "",
    tags = tags,
    partype = "",
    attack = 0,
    defense = 0,
    magic = 0,
    difficulty = 0,
    imageUrl = "https://example.com/$id.png",
  )

private val FAKE_SKINS =
  listOf(
    skin(
      id = 1,
      championId = "Ahri",
      championName = "Ahri",
      num = 0,
      isFavorite = true,
      isOwned = true,
      priceRp = 0,
    ),
    skin(
      id = 2,
      championId = "Ahri",
      championName = "Ahri",
      num = 1,
      rarity = "kEpic",
      skinLines = listOf("Arcade"),
      priceRp = 1350,
      priceMe = 100,
      isFavorite = true,
      isOwned = true,
    ),
    skin(
      id = 3,
      championId = "Ahri",
      championName = "Ahri",
      num = 2,
      rarity = "kLegendary",
      skinLines = listOf("Star Guardian"),
      priceRp = 1820,
      isOwned = true,
    ),
    skin(
      id = 4,
      championId = "Aatrox",
      championName = "Aatrox",
      num = 1,
      skinLines = listOf("Mecha"),
      priceRp = 1350,
      isFavorite = true,
    ),
    skin(
      id = 5,
      championId = "Aatrox",
      championName = "Aatrox",
      num = 2,
      rarity = "kEpic",
      skinLines = listOf("Blood Moon", "Arcade"),
      priceRp = 975,
      priceMe = 50,
      isOwned = true,
    ),
  )
