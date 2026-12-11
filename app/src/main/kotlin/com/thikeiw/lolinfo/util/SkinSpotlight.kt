package com.thikeiw.lolinfo.util

import java.io.UnsupportedEncodingException
import java.net.URLEncoder

object SpotlightUrls {
  const val DESKTOP_USER_AGENT =
    "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) " +
      "Chrome/126.0.0.0 Safari/537.36"

  private const val CHANNEL_SEARCH_PREFIX = "https://www.youtube.com/@SkinSpotlights/search?query="
  private const val YOUTUBE_SEARCH_PREFIX = "https://www.youtube.com/results?search_query="

  /** Filtro de YouTube que limita los resultados a playlists. */
  private const val PLAYLISTS_ONLY = "&sp=EgIQAw%3D%3D"

  /** Excluye skins de Teamfight Tactics (Chibi/Unbound) de las búsquedas. */
  private const val TFT_EXCLUSIONS = " -unbound -chibi"

  /** Nombres que SkinSpotlights abrevia en YouTube. */
  private val SEARCH_ALIASES = listOf("Nunu & Willump" to "Nunu")

  /** Construye la consulta de búsqueda para un skin, omitiendo el nombre del campeón si es redundante. */
  fun queryOf(championName: String, skinName: String): String {
    val champion = applySearchAliases(championName)
    val skin = applySearchAliases(skinName)
    return if (skin.contains(champion, ignoreCase = true)) skin else "$champion $skin"
  }

  /** URL de búsqueda dentro del canal de SkinSpotlights (solo se renderiza bien en escritorio). */
  fun searchUrl(query: String, excludeTft: Boolean = true): String =
    CHANNEL_SEARCH_PREFIX +
      encode(applySearchAliases(query) + if (excludeTft) TFT_EXCLUSIONS else "")

  /** Búsqueda global de YouTube filtrada a playlists (para descubrir la playlist del campeón). */
  fun playlistSearchUrl(championName: String): String =
    YOUTUBE_SEARCH_PREFIX +
      encode(applySearchAliases("$championName SkinSpotlights") + TFT_EXCLUSIONS) +
      PLAYLISTS_ONLY

  /** URL de una playlist concreta de YouTube. */
  fun playlistUrl(playlistId: String): String =
    "https://www.youtube.com/playlist?list=" + encode(playlistId)

  private fun applySearchAliases(value: String): String =
    SEARCH_ALIASES.fold(value) { result, (from, to) ->
      result.replace(from, to, ignoreCase = true)
    }

  private fun encode(value: String): String =
    try {
      URLEncoder.encode(value, "UTF-8")
    } catch (e: UnsupportedEncodingException) {
      value
    }
}

/**
 * SkinSpotlights no publica un índice de sus vídeos, así que enlazamos a la búsqueda dentro de su
 * canal (canal principal de LoL, no SkinSpotlights Wild Rift).
 */
fun skinSpotlightUrl(championName: String, skinName: String): String =
  SpotlightUrls.searchUrl(SpotlightUrls.queryOf(championName, skinName))

fun spotlightQuery(championName: String, skinName: String): String =
  SpotlightUrls.queryOf(championName, skinName)

fun embedVideoUrl(videoId: String): String =
  "https://www.youtube.com/embed/$videoId?autoplay=1&playsinline=1&rel=0"
