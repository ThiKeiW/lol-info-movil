package com.thikeiw.lolinfo.ui.skinvideo

import com.thikeiw.lolinfo.data.EnglishSkinInfo
import com.thikeiw.lolinfo.util.SpotlightUrls
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import okhttp3.OkHttpClient
import okhttp3.Request

sealed interface SkinVideoResolution {
  data class Found(val videoId: String) : SkinVideoResolution

  /** La descarga directa falló; el modal reintenta con el WebView oculto. */
  data class WebFallback(val searchUrl: String) : SkinVideoResolution

  data object NotFound : SkinVideoResolution
}

/**
 * Resuelve el spotlight de una skin con peticiones HTTP directas:
 * - campeones con pocas skins: solo la búsqueda individual del nombre inglés;
 * - el resto: playlist del campeón + búsqueda individual en paralelo, y se queda el video válido
 *   más reciente. La playlist se cachea 12 h por campeón.
 */
@Singleton
class SkinVideoResolver
@Inject
constructor(
  client: OkHttpClient,
  private val json: Json,
) {
  private val http =
    client.newBuilder()
      .connectTimeout(12, TimeUnit.SECONDS)
      .readTimeout(20, TimeUnit.SECONDS)
      .build()

  private data class CachedVideos(val videos: List<VideoCandidate>, val expiresAt: Long)

  private val playlistCache = ConcurrentHashMap<String, CachedVideos>()

  suspend fun resolve(info: EnglishSkinInfo): SkinVideoResolution =
    withContext(Dispatchers.IO) {
      try {
        if (info.totalSkins <= SMALL_SKIN_SET) {
          resolveWithIndividualOnly(info)
        } else {
          resolveWithPlaylistAndIndividual(info)
        }
      } catch (cancellation: CancellationException) {
        throw cancellation
      } catch (error: Exception) {
        SkinVideoResolution.WebFallback(SpotlightUrls.searchUrl(info.targetSkinName))
      }
    }

  private suspend fun resolveWithIndividualOnly(info: EnglishSkinInfo): SkinVideoResolution {
    val individual =
      attempt { searchIndividual(info.targetSkinName) }.getOrNull()
        ?: return SkinVideoResolution.WebFallback(SpotlightUrls.searchUrl(info.targetSkinName))
    findBest(info, individual)?.let { return SkinVideoResolution.Found(it.videoId) }

    // YouTube a veces omite el vídeo exacto al añadir "-unbound -chibi" a la consulta.
    val relaxed = attempt { searchIndividual(info.targetSkinName, excludeTft = false) }.getOrNull()
    val best = relaxed?.let { findBest(info, it) }
    return best?.let { SkinVideoResolution.Found(it.videoId) } ?: SkinVideoResolution.NotFound
  }

  private suspend fun resolveWithPlaylistAndIndividual(
    info: EnglishSkinInfo
  ): SkinVideoResolution =
    coroutineScope {
      val individualDeferred = async { attempt { searchIndividual(info.targetSkinName) } }
      val playlistDeferred = async { attempt { playlistVideos(info) } }
      val individual = individualDeferred.await().getOrNull()
      val playlist = playlistDeferred.await().getOrNull().orEmpty()

      findBest(info, individual.orEmpty() + playlist)?.let {
        return@coroutineScope SkinVideoResolution.Found(it.videoId)
      }

      val relaxed =
        attempt { searchIndividual(info.targetSkinName, excludeTft = false) }.getOrNull()
      val best = relaxed?.let { findBest(info, it + playlist) }
      best?.let { return@coroutineScope SkinVideoResolution.Found(it.videoId) }

      if (individual == null) {
        SkinVideoResolution.WebFallback(SpotlightUrls.searchUrl(info.targetSkinName))
      } else {
        SkinVideoResolution.NotFound
      }
    }

  private fun findBest(
    info: EnglishSkinInfo,
    candidates: List<VideoCandidate>,
  ): VideoCandidate? =
    SpotlightMatching.best(candidates, info.targetSkinName, info.allSkinNames)

  private suspend fun playlistVideos(info: EnglishSkinInfo): List<VideoCandidate> {
    val cached = playlistCache[info.championName]
    if (cached != null && cached.expiresAt > System.currentTimeMillis()) return cached.videos
    val playlist = discoverPlaylist(info.championName) ?: return emptyList()
    val videos = fetchPlaylist(playlist.playlistId)
    playlistCache[info.championName] =
      CachedVideos(videos, System.currentTimeMillis() + PLAYLIST_CACHE_TTL_MS)
    return videos
  }

  private fun discoverPlaylist(championName: String): PlaylistCandidate? {
    val html = fetch(SpotlightUrls.playlistSearchUrl(championName))
    val page = YtInitialDataParser.parse(html, json)
    return SpotlightMatching.rankPlaylists(page.playlists, championName)
  }

  private fun fetchPlaylist(playlistId: String): List<VideoCandidate> {
    val html = fetch(SpotlightUrls.playlistUrl(playlistId))
    val page = YtInitialDataParser.parse(html, json)
    return page.videos.map { it.copy(source = VideoSource.PLAYLIST) }
  }

  private fun searchIndividual(
    skinName: String,
    excludeTft: Boolean = true,
  ): List<VideoCandidate> {
    val html = fetch(SpotlightUrls.searchUrl(skinName, excludeTft))
    val page = YtInitialDataParser.parse(html, json)
    return page.videos.map { it.copy(source = VideoSource.INDIVIDUAL) }
  }

  private fun fetch(url: String): String {
    val request =
      Request.Builder()
        .url(url)
        .header("User-Agent", SpotlightUrls.DESKTOP_USER_AGENT)
        .header("Accept", "text/html,application/xhtml+xml,application/xml;q=0.9,*/*;q=0.8")
        .header("Accept-Language", "en-US,en;q=0.9")
        .header("Cookie", "SOCS=CAI; CONSENT=YES+cb.20210328-17-p0.en+FX+626")
        .build()
    http.newCall(request).execute().use { response ->
      if (!response.isSuccessful) error("YouTube respondió ${response.code} para $url")
      return response.body.string()
    }
  }

  private suspend fun <T> attempt(block: suspend () -> T): Result<T> =
    try {
      Result.success(block())
    } catch (cancellation: CancellationException) {
      throw cancellation
    } catch (error: Exception) {
      Result.failure(error)
    }

  private companion object {
    const val SMALL_SKIN_SET = 3
    const val PLAYLIST_CACHE_TTL_MS = 12L * 60L * 60L * 1000L
  }
}
