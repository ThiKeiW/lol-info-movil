package com.thikeiw.lolinfo.ui.skinvideo

import java.text.Normalizer
import java.time.Year
import java.util.Locale

enum class VideoSource { PLAYLIST, INDIVIDUAL }

data class VideoCandidate(
  val videoId: String,
  val title: String,
  val publishedText: String? = null,
  val source: VideoSource,
)

data class PlaylistCandidate(
  val playlistId: String,
  val title: String,
  val channel: String = "",
  val index: Int = 0,
)

/**
 * Reglas puras para elegir el spotlight correcto de una skin:
 * - el título debe contener el nombre de la skin (tokens o forma compacta, para K/DA ↔ KDA);
 * - se descartan compilaciones ("all skins", "comparison");
 * - se descartan variantes (cromas) por el contenido entre paréntesis;
 * - si otra skin real encaja mejor (p. ej. "Black Alistar Modern" frente a "Black Alistar"),
 *   el video se considera de esa otra skin;
 * - entre varios válidos gana el más reciente y, en empate, el resultado individual.
 */
object SpotlightMatching {
  private val combiningMarks = Regex("""\p{Mn}+""")
  private val nonAlphanumeric = Regex("[^a-z0-9]+")
  private val invictusGaming = Regex("""\binvictus\s*gaming\b""")
  private val yearRegex = Regex("""\b(19|20)\d{2}\b""")
  private val parentheticalRegex = Regex("""\(([^)]*)\)""")
  private val publishedRegex =
    Regex(
      """(\d+)\s*(years?|yrs?|y|months?|mos?|mo|weeks?|wks?|w|days?|d|hours?|hrs?|h|minutes?|mins?|m|seconds?|secs?|s)\s+ago"""
    )

  /** Palabras que pueden aparecer entre paréntesis sin identificar una variante de la skin. */
  private val commonParentheticalTokens =
    setOf(
      "update", "updates", "asu", "full", "skin", "skins", "spotlight", "spotlights",
      "preview", "previews", "new", "old", "league", "of", "legends", "the",
      "a", "an", "visual", "effects", "vfx", "sfx", "and", "texture", "textures",
      "rework", "reworked", "remake", "model", "models", "splash", "splashes",
      "art", "sound", "sounds", "audio", "ability", "abilities", "gameplay",
      "classic", "base", "champion",
    )

  /** Marcadores de contenido de Teamfight Tactics, que no son skins de LoL. */
  private val tftTokens = setOf("unbound", "chibi", "tft")

  /** Variantes de croma que el catálogo no ofrece como skins independientes. */
  private val chromaTokens = setOf("chroma", "chromas", "paragon")

  /** Cualificadores que SkinSpotlights suele omitir en el título del vídeo. */
  private val contextualIgnoredQualifiers =
    setOf("arcane", "dr", "doctor", "t1", "ignition")

  /** Parte del nombre que YouTube omite incluso en nombres cortos. */
  private val alwaysIgnoredQualifiers = setOf("willump")

  private val compilationPhrases =
    listOf(
      "all skins", "all skin", "every skin", "skins comparison",
      "skin comparison", "comparison", "skins spotlight",
    )

  private val allSkinsRegex = Regex("""\ball\b.*\bskins?\b""")
  private val updateRegex =
    Regex("""\b(vfx|visual\s+effects?|texture|gameplay|sfx|sound|audio)\s+update\b""")
  private val skinSpotlightPhrase = "skin spotlight"

  private val wildRiftPhrases = listOf("wild rift", "wildrift")

  fun normalize(value: String): String =
    Normalizer.normalize(value, Normalizer.Form.NFD)
      .replace(combiningMarks, "")
      .lowercase(Locale.ROOT)
      .replace(nonAlphanumeric, " ")
      .replace(invictusGaming, "ig")
      .trim()

  fun tokens(value: String): List<String> =
    normalize(value).split(' ').filter { it.isNotBlank() }

  fun compact(value: String): String = normalize(value).replace(" ", "")

  private fun requiredTokens(value: String): List<String> {
    val all = tokens(value)
    val optional = mutableSetOf<String>().apply { addAll(alwaysIgnoredQualifiers) }
    if (all.size > 2) {
      optional.addAll(contextualIgnoredQualifiers)
      if ("skt" !in all) optional.remove("t1")
      if ("firestarter" !in all) optional.remove("ignition")
    }
    return all.filterNot { it in optional }
  }

  fun isCompilation(title: String): Boolean {
    val norm = normalize(title)
    if (compilationPhrases.any { norm.contains(it) }) return true
    val hasSpotlight = norm.contains(skinSpotlightPhrase)
    if (!hasSpotlight && allSkinsRegex.containsMatchIn(norm)) return true
    if (!hasSpotlight && updateRegex.containsMatchIn(norm)) return true
    return false
  }

  /** Descarta "Chibi", "Unbound" y contenido TFT, que no corresponden a skins de LoL. */
  fun isTftVariant(title: String): Boolean = tokens(title).any { it in tftTokens }

  /** Descarta vídeos de cromas, incluidos los "Paragon Chroma" de las skins SKT. */
  fun isChromaVariant(title: String): Boolean = tokens(title).any { it in chromaTokens }

  fun matchesTargetSkin(
    title: String,
    targetSkinName: String,
    allSkinNames: List<String>,
  ): Boolean {
    if (isTftVariant(title) || isChromaVariant(title)) return false
    val titleNorm = normalize(title)
    if (titleNorm.isBlank()) return false
    val targetTokens = tokens(targetSkinName)
    val targetRequired = requiredTokens(targetSkinName)
    if (targetRequired.isEmpty()) return false

    val targetCompact = targetRequired.joinToString("")
    val targetCounts = targetRequired.groupingBy { it }.eachCount()
    val titleCounts = tokens(title).groupingBy { it }.eachCount()
    val titleCompact = titleNorm.replace(" ", "")
    val tokenMatch = targetCounts.all { (token, count) -> (titleCounts[token] ?: 0) >= count }
    val compactMatch = titleCompact.contains(targetCompact)
    if (!tokenMatch && !compactMatch) return false
    if (hasForeignParenthetical(title, targetTokens)) return false

    // Si otra skin real encaja y es más específica, el video pertenece a esa skin.
    for (other in allSkinNames) {
      val otherRequired = requiredTokens(other)
      if (otherRequired.isEmpty() || otherRequired.sorted() == targetRequired.sorted()) continue
      val otherCompact = otherRequired.joinToString("")
      val otherCounts = otherRequired.groupingBy { it }.eachCount()
      val otherMatches =
        otherCounts.all { (token, count) -> (titleCounts[token] ?: 0) >= count } ||
          titleCompact.contains(otherCompact)
      if (!otherMatches) continue
      if (otherRequired.size > targetRequired.size || otherCompact.length > targetCompact.length) {
        return false
      }
    }
    return true
  }

  fun best(
    candidates: List<VideoCandidate>,
    targetSkinName: String,
    allSkinNames: List<String>,
  ): VideoCandidate? =
    candidates
      .asSequence()
      .filter { it.videoId.isNotBlank() }
      .filterNot { isCompilation(it.title) }
      .filter { matchesTargetSkin(it.title, targetSkinName, allSkinNames) }
      .distinctBy { it.videoId }
      .sortedWith(
        compareBy<VideoCandidate> { if (isSpotlight(it)) 0 else 1 }
          .thenBy { ageInMonths(it) }
          .thenBy { qualityPenalty(it) }
          .thenBy { if (it.source == VideoSource.INDIVIDUAL) 0 else 1 }
      )
      .firstOrNull()

  fun rankPlaylists(
    candidates: List<PlaylistCandidate>,
    championName: String,
  ): PlaylistCandidate? {
    val championTokens = tokens(championName)
    val championCompact = compact(championName)
    if (championCompact.isBlank()) return null
    return candidates
      .filter { candidate ->
        val norm = normalize(candidate.title)
        val candidateTokens = norm.split(' ').toSet()
        val hasChampion =
          championTokens.all { it in candidateTokens } ||
            norm.replace(" ", "").contains(championCompact)
        val hasSkinWord = norm.contains("skin") || norm.contains("spotlight")
        val isWildRift =
          wildRiftPhrases.any { phrase ->
            norm.contains(phrase) || normalize(candidate.channel).contains(phrase)
          }
        hasChampion && hasSkinWord && !isWildRift && !isTftVariant(candidate.title)
      }
      .sortedWith(
        compareByDescending<PlaylistCandidate> { playlistWeight(it) }
          .thenBy { it.index }
      )
      .firstOrNull()
  }

  private fun playlistWeight(candidate: PlaylistCandidate): Int {
    val norm = normalize(candidate.title)
    val year = yearOf(candidate.title)
    val hasUpdate = norm.contains("update") || norm.contains("asu")
    var weight = 0
    if (year != null || hasUpdate) weight += 1000
    if (year != null) weight += year - 2000
    if (normalize(candidate.channel) == "skinspotlights") weight += 100
    return weight
  }

  private fun hasForeignParenthetical(title: String, targetTokens: List<String>): Boolean {
    val target = targetTokens.toSet()
    for (match in parentheticalRegex.findAll(title)) {
      val extra =
        tokens(match.groupValues[1]).filter { token ->
          token !in target &&
            token !in commonParentheticalTokens &&
            !token.all { it.isDigit() }
        }
      if (extra.isNotEmpty()) return true
    }
    return false
  }

  private fun isSpotlight(candidate: VideoCandidate): Boolean =
    normalize(candidate.title).contains("spotlight")

  private fun qualityPenalty(candidate: VideoCandidate): Int {
    val titleTokens = tokens(candidate.title).toSet()
    val isPreview =
      "old" in titleTokens ||
        "teaser" in titleTokens ||
        "pbe" in titleTokens ||
        ("pre" in titleTokens && "release" in titleTokens)
    return if (isPreview) 1 else 0
  }

  private fun ageInMonths(candidate: VideoCandidate): Int {
    publishedMonths(candidate.publishedText)?.let { return it }
    yearOf(candidate.title)?.let { return (Year.now().value - it).coerceAtLeast(0) * 12 }
    return Int.MAX_VALUE
  }

  private fun publishedMonths(text: String?): Int? {
    val norm = normalize(text ?: return null)
    val match = publishedRegex.find(norm) ?: return null
    val amount = match.groupValues[1].toIntOrNull() ?: return null
    return when (match.groupValues[2]) {
      "years", "year", "yrs", "yr", "y" -> amount * 12
      "months", "month", "mos", "mo" -> amount
      else -> 0
    }
  }

  private fun yearOf(title: String): Int? = yearRegex.find(title)?.value?.toIntOrNull()
}
