package com.thikeiw.lolinfo.ui.stats

import com.thikeiw.lolinfo.domain.model.Champion
import com.thikeiw.lolinfo.domain.model.Skin
import kotlin.math.roundToInt

data class StatBucket(val label: String, val count: Int)

data class ChampionBucket(
  val championId: String,
  val name: String,
  val count: Int,
  val imageUrl: String,
)

data class RoleCoverage(val role: String?, val owned: Int, val total: Int) {
  val missing: Int
    get() = (total - owned).coerceAtLeast(0)
}

data class CollectionStats(
  val totalSkins: Int = 0,
  val ownedSkins: Int = 0,
  val totalChampions: Int = 0,
  val ownedChampions: Int = 0,
  val ownedRp: Int = 0,
  val ownedMe: Int = 0,
  val rarity: List<StatBucket> = emptyList(),
  val champions: List<ChampionBucket> = emptyList(),
  val roleCoverage: List<RoleCoverage> = emptyList(),
) {
  val completionFraction: Float
    get() = if (totalSkins == 0) 0f else ownedSkins.toFloat() / totalSkins

  val completionPercent: Int
    get() = (completionFraction * 100).roundToInt().coerceIn(0, 100)
}

/** Resumen local de la colección; excluye las skins base del catálogo. */
fun computeCollectionStats(
  skins: List<Skin>,
  champions: List<Champion>,
  championLimit: Int = 5,
): CollectionStats {
  val collection = skins.filterNot { it.isBase }
  val owned = collection.filter { it.isOwned }
  val ownedChampionIds = owned.map { it.championId }.toSet()
  val championsById = champions.associateBy { it.id }

  val rarity =
    owned
      .groupingBy { normalizeRarity(it.rarity) }
      .eachCount()
      .map { (key, count) -> StatBucket(key, count) }
      .filterNot { it.label == RARITY_NONE }
      .sortedWith(compareByDescending<StatBucket> { it.count }.thenBy { rarityRank(it.label) })

  val topChampions =
    owned
      .groupBy { it.championId }
      .map { (championId, skinsOfChampion) ->
        val champion = championsById[championId]
        val name =
          champion?.name
            ?: skinsOfChampion.firstOrNull { it.championName.isNotBlank() }?.championName
            ?: championId
        ChampionBucket(
          championId = championId,
          name = name,
          count = skinsOfChampion.size,
          imageUrl = champion?.imageUrl.orEmpty(),
        )
      }
      .sortedWith(compareByDescending<ChampionBucket> { it.count }.thenBy { it.name })
      .take(championLimit)

  return CollectionStats(
    totalSkins = collection.size,
    ownedSkins = owned.size,
    totalChampions = champions.size,
    ownedChampions = champions.count { it.id in ownedChampionIds },
    ownedRp = owned.sumOf { it.priceRp ?: 0 },
    ownedMe = owned.sumOf { it.priceMe ?: 0 },
    rarity = rarity,
    champions = topChampions,
    roleCoverage = computeRoleCoverage(ownedChampionIds, champions),
  )
}

private fun computeRoleCoverage(
  ownedChampionIds: Set<String>,
  champions: List<Champion>,
): List<RoleCoverage> {
  val all = RoleCoverage(null, champions.count { it.id in ownedChampionIds }, champions.size)
  val roles =
    CHAMPION_ROLES.map { role ->
      val championsOfRole =
        champions.filter { champion -> champion.tags.any { it.equals(role, ignoreCase = true) } }
      RoleCoverage(
        role = role,
        owned = championsOfRole.count { it.id in ownedChampionIds },
        total = championsOfRole.size,
      )
    }
  return listOf(all) + roles
}

internal fun normalizeRarity(rarity: String?): String {
  val raw = rarity?.trim().orEmpty()
  if (raw.isEmpty()) return RARITY_NONE
  val key = raw.lowercase().removePrefix("k")
  return if (key in KNOWN_RARITIES) key else RARITY_OTHER
}

private val CHAMPION_ROLES = listOf("fighter", "tank", "mage", "marksman", "assassin", "support")

private val KNOWN_RARITIES =
  setOf("legendary", "mythic", "epic", "rare", "transcendent", "ultimate", "exalted")

private val RARITY_ORDER =
  listOf(
    "legendary",
    "mythic",
    "epic",
    "rare",
    "transcendent",
    "ultimate",
    "exalted",
    RARITY_NONE,
    RARITY_OTHER,
  )

private fun rarityRank(key: String): Int = RARITY_ORDER.indexOf(key).takeIf { it >= 0 } ?: Int.MAX_VALUE

const val RARITY_NONE = "none"
const val RARITY_OTHER = "other"
