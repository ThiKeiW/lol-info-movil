package com.thikeiw.lolinfo.data.local

import android.content.Context
import com.thikeiw.lolinfo.BuildConfig
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.File
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.decodeFromJsonElement
import okhttp3.OkHttpClient
import okhttp3.Request

@Serializable data class SkinPrice(val rp: Int? = null, val me: Int? = null, val be: Int? = null)

/**
 * Precios de skins (RP / Esencia Mítica / Esencia Azul).
 *
 * Se descargan del JSON publicado en el repositorio (GitHub raw) para que se actualicen entre
 * parches sin publicar una nueva versión de la app. Para evitar que un remoto antiguo sobrescriba
 * datos más nuevos, el JSON lleva un `version`; se elige la fuente con mayor versión entre remoto,
 * caché local y asset empaquetado en el APK.
 */
@Singleton
class SkinPriceCatalog
@Inject
constructor(
  @ApplicationContext private val context: Context,
  private val client: OkHttpClient,
  private val json: Json,
) {
  private val cacheFile = File(context.filesDir, CACHE_NAME)
  private val etagFile = File(context.filesDir, ETAG_NAME)

  suspend fun prices(): Map<Int, SkinPrice> = withContext(Dispatchers.IO) {
    listOfNotNull(fetchRemote(), readCached(), readAsset())
      .maxByOrNull { it.version }
      ?.prices
      .orEmpty()
  }

  /** Firma estable para detectar cambios de precios aunque la versión de Data Dragon no cambie. */
  fun signature(prices: Map<Int, SkinPrice>): Int =
    prices.entries
      .sortedBy { it.key }
      .joinToString(separator = ";") { (id, price) -> "$id:${price.rp},${price.me},${price.be}" }
      .hashCode()

  private fun fetchRemote(): SkinPrices? =
    runCatching {
        val request =
          Request.Builder()
            .url(BuildConfig.SKIN_PRICES_URL)
            .apply { etagFile.takeIf { it.exists() }?.readText()?.let { header("If-None-Match", it) } }
            .build()
        client.newCall(request).execute().use { response ->
          when {
            response.code == 304 -> readCached()
            response.isSuccessful -> {
              val body = response.body.string()
              val parsed = parse(body)
              if (parsed != null) {
                cacheFile.writeText(body)
                response.header("ETag")?.let { etagFile.writeText(it) }
              }
              parsed
            }
            else -> null
          }
        }
      }
      .getOrNull()

  private fun readCached(): SkinPrices? =
    runCatching { cacheFile.takeIf { it.exists() }?.readText()?.let(::parse) }.getOrNull()

  private fun readAsset(): SkinPrices? =
    runCatching {
        context.assets.open(ASSET_NAME).bufferedReader().use { parse(it.readText()) }
      }
      .getOrNull()

  private fun parse(raw: String): SkinPrices? =
    runCatching {
        val element = json.parseToJsonElement(raw)
        val document =
          if (element is JsonObject && element["prices"] is JsonObject) {
            json.decodeFromJsonElement<SkinPricesDocument>(element)
          } else {
            SkinPricesDocument(prices = json.decodeFromJsonElement<Map<String, SkinPrice>>(element))
          }
        val prices =
          document.prices
            .mapNotNull { (key, price) -> key.toIntOrNull()?.let { it to price } }
            .toMap()
        if (prices.isEmpty()) null else SkinPrices(document.version, prices)
      }
      .getOrNull()

  private data class SkinPrices(val version: Long, val prices: Map<Int, SkinPrice>)

  @Serializable
  private data class SkinPricesDocument(
    val version: Long = 0,
    val prices: Map<String, SkinPrice> = emptyMap(),
  )

  private companion object {
    const val ASSET_NAME = "skin_prices.json"
    const val CACHE_NAME = "skin_prices_remote.json"
    const val ETAG_NAME = "skin_prices_remote.etag"
  }
}
