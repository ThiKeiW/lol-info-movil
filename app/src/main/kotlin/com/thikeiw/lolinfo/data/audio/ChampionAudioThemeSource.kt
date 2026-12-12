package com.thikeiw.lolinfo.data.audio

import com.thikeiw.lolinfo.data.local.CatalogLocales
import com.thikeiw.lolinfo.data.remote.CommunityDragonService
import java.util.concurrent.ConcurrentHashMap
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CancellationException

/**
 * Traduce los nombres de las temáticas de skins (skinlines de Community Dragon) del inglés al
 * idioma del catálogo, reutilizando exactamente las mismas traducciones que muestran las tarjetas
 * de skin. Cubre todas las temáticas disponibles, no solo las de un campeón concreto.
 */
interface ChampionAudioThemeSource {
  /** Mapa "nombre en inglés" -> "nombre localizado". Vacío si no se pudo resolver. */
  suspend fun translations(locale: String): Map<String, String>
}

@Singleton
class CommunityDragonChampionAudioThemeSource @Inject constructor(
  private val communityDragon: CommunityDragonService,
) : ChampionAudioThemeSource {

  private val cache = ConcurrentHashMap<String, Map<String, String>>()

  override suspend fun translations(locale: String): Map<String, String> {
    cache[locale]?.let { return it }
    val localizedFolder =
      if (locale.equals(CatalogLocales.EN_US, ignoreCase = true)) {
        CatalogLocales.COMMUNITY_DRAGON_DEFAULT
      } else {
        CatalogLocales.ES_MX
      }
    val result =
      try {
        val english =
          communityDragon.skinLines(CatalogLocales.COMMUNITY_DRAGON_DEFAULT).associate { it.id to it.name }
        val localized = communityDragon.skinLines(localizedFolder).associate { it.id to it.name }
        english.mapNotNull { (id, englishName) ->
          val localizedName = localized[id]
          if (englishName.isBlank() || localizedName.isNullOrBlank()) null
          else englishName to localizedName
        }.toMap()
      } catch (error: CancellationException) {
        throw error
      } catch (_: Exception) {
        emptyMap()
      }
    cache[locale] = result
    return result
  }
}
