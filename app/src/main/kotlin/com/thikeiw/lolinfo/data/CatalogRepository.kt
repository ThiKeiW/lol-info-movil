package com.thikeiw.lolinfo.data

import com.thikeiw.lolinfo.data.auth.AuthRepository
import com.thikeiw.lolinfo.data.local.CatalogDao
import com.thikeiw.lolinfo.data.local.CatalogLocales
import com.thikeiw.lolinfo.data.local.CatalogPreferences
import com.thikeiw.lolinfo.data.local.DeviceIdProvider
import com.thikeiw.lolinfo.data.local.LEGACY_UID
import com.thikeiw.lolinfo.data.local.SkinFlagEntity
import com.thikeiw.lolinfo.data.local.SkinPriceCatalog
import com.thikeiw.lolinfo.data.mappers.buildSkinEntities
import com.thikeiw.lolinfo.data.mappers.toDomain
import com.thikeiw.lolinfo.data.mappers.toEntity
import com.thikeiw.lolinfo.data.remote.CommunityDragonService
import com.thikeiw.lolinfo.data.remote.DataDragonService
import com.thikeiw.lolinfo.data.sync.SkinFlagSyncRepository
import com.thikeiw.lolinfo.domain.model.Champion
import com.thikeiw.lolinfo.domain.model.Skin
import javax.inject.Inject
import javax.inject.Singleton
import java.util.concurrent.ConcurrentHashMap
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

/** Nombres en inglés necesarios para localizar el spotlight correcto de una skin. */
data class EnglishSkinInfo(
  val championName: String,
  val targetSkinName: String,
  val allSkinNames: List<String>,
  val totalSkins: Int,
)

interface CatalogRepository {
  fun observeChampions(): Flow<List<Champion>>

  fun observeChampion(id: String): Flow<Champion?>

  fun observeSkins(championId: String): Flow<List<Skin>>

  /** Todas las skins del catálogo con nombre de campeón y marcas del usuario resueltas. */
  fun observeAllSkins(): Flow<List<Skin>>

  /** Marca o desmarca una skin como favorita del usuario. */
  suspend fun setSkinFavorite(skinId: Int, favorite: Boolean)

  /** Marca o desmarca una skin como obtenida (en posesión del usuario). */
  suspend fun setSkinOwned(skinId: Int, owned: Boolean)

  fun observeCatalogVersion(): Flow<String?>

  /** Idioma elegido por el usuario para el contenido del catálogo. */
  fun observeLocale(): Flow<String>

  /**
   * `true` mientras el catálogo guardado pertenece a un idioma distinto del elegido (p. ej. justo
   * después de cambiar idioma, antes de terminar de descargar el catálogo nuevo).
   */
  fun observeCatalogLocalePending(): Flow<Boolean>

  suspend fun setLocale(locale: String)

  /**
   * Nombres en inglés (Data Dragon) de la skin y de todo el campeón para localizar su spotlight
   * en YouTube, donde el canal de SkinSpotlights nomina siempre en inglés. `allSkinNames` incluye
   * solo skins reales del catálogo (sin base ni cromas). Devuelve null si no se pudo obtener.
   */
  suspend fun englishSkinInfo(championId: String, skinNum: Int): EnglishSkinInfo?

  suspend fun refresh(force: Boolean = false): Result<Unit>

  /** Descarga el lore completo del campeón (Data Dragon) y lo guarda en Room. */
  suspend fun fetchChampionLore(championId: String): Result<String>
}

@OptIn(ExperimentalCoroutinesApi::class)
@Singleton
class DefaultCatalogRepository
@Inject
constructor(
  private val dataDragon: DataDragonService,
  private val communityDragon: CommunityDragonService,
  private val dao: CatalogDao,
  private val preferences: CatalogPreferences,
  private val skinPrices: SkinPriceCatalog,
  private val authRepository: AuthRepository,
  private val syncRepository: SkinFlagSyncRepository,
  private val deviceIdProvider: DeviceIdProvider,
) : CatalogRepository {

  override fun observeChampions(): Flow<List<Champion>> =
    dao.observeChampions().map { champions -> champions.map { it.toDomain() } }

  override fun observeChampion(id: String): Flow<Champion?> =
    dao.observeChampion(id).map { it?.toDomain() }

  override fun observeSkins(championId: String): Flow<List<Skin>> =
    authRepository.currentUid.flatMapLatest { uid ->
      combine(dao.observeSkins(championId), dao.observeSkinFlags(uid ?: LEGACY_UID)) { skins, flags ->
        val flagsBySkin = flags.associateBy { it.skinId }
        val championName = dao.getChampion(championId)?.name.orEmpty()
        skins.map { entity ->
          val flag = flagsBySkin[entity.id]
          entity.toDomain(
            championName = championName,
            isFavorite = flag?.isFavorite ?: false,
            isOwned = flag?.isOwned ?: false,
          )
        }
      }
    }

  override fun observeAllSkins(): Flow<List<Skin>> =
    authRepository.currentUid.flatMapLatest { uid ->
      combine(
        dao.observeAllSkins(),
        dao.observeChampions(),
        dao.observeSkinFlags(uid ?: LEGACY_UID),
      ) { skins, champions, flags ->
        val names = champions.associate { it.id to it.name }
        val flagsBySkin = flags.associateBy { it.skinId }
        skins.map { entity ->
          val flag = flagsBySkin[entity.id]
          entity.toDomain(
            championName = names[entity.championId].orEmpty(),
            isFavorite = flag?.isFavorite ?: false,
            isOwned = flag?.isOwned ?: false,
          )
        }
      }
    }

  override suspend fun setSkinFavorite(skinId: Int, favorite: Boolean) =
    updateSkinFlag(skinId) { it.copy(isFavorite = favorite) }

  override suspend fun setSkinOwned(skinId: Int, owned: Boolean) =
    updateSkinFlag(skinId) { it.copy(isOwned = owned) }

  private suspend fun updateSkinFlag(skinId: Int, transform: (SkinFlagEntity) -> SkinFlagEntity) {
    // Sin sesión (p. ej. primer arranque offline) se guarda bajo el uid temporal "legacy";
    // al iniciar sesión se reclama para la cuenta (ver claimLegacyFlags).
    val uid = authRepository.ensureSignedIn().getOrNull() ?: LEGACY_UID
    val current = dao.getSkinFlag(uid, skinId) ?: SkinFlagEntity(uid = uid, skinId = skinId)
    val updated =
      transform(current).copy(
        uid = uid,
        revision = current.revision + 1,
        updatedBy = deviceIdProvider.deviceId,
        pendingSync = true,
      )
    dao.upsertSkinFlag(updated)
    if (uid != LEGACY_UID) {
      prefetchScope.launch { syncRepository.pushFlag(updated) }
    }
  }

  override fun observeCatalogVersion(): Flow<String?> = preferences.catalogVersion

  override fun observeLocale(): Flow<String> = preferences.catalogLocale

  override fun observeCatalogLocalePending(): Flow<Boolean> =
    combine(preferences.catalogLocale, preferences.catalogSyncedLocale) { locale, synced ->
      synced != null && synced != locale
    }

  override suspend fun setLocale(locale: String) = preferences.setLocale(locale)

  private data class EnglishChampionDetail(
    val name: String,
    val skinNames: Map<Int, String>,
  )

  private val englishDetailCache = ConcurrentHashMap<String, EnglishChampionDetail>()

  private val prefetchScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
  private var prefetchJob: Job? = null

  override suspend fun englishSkinInfo(championId: String, skinNum: Int): EnglishSkinInfo? =
    try {
      val detail = englishDetail(championId) ?: return null
      val realSkins = dao.getSkins(championId)
      val target =
        detail.skinNames[skinNum]?.takeIf { it.isNotBlank() }
          ?: realSkins.firstOrNull { it.num == skinNum }?.name?.takeIf { it.isNotBlank() }
          ?: return null
      EnglishSkinInfo(
        championName = detail.name,
        targetSkinName = target,
        allSkinNames =
          realSkins
            .map { skin -> detail.skinNames[skin.num] ?: skin.name }
            .filter { it.isNotBlank() },
        totalSkins = realSkins.size,
      )
    } catch (cancellation: CancellationException) {
      throw cancellation
    } catch (error: Exception) {
      null
    }

  private suspend fun englishDetail(championId: String): EnglishChampionDetail? =
    englishDetailCache.getOrPut(championId) {
      val version = dao.getChampion(championId)?.version ?: return null
      val detail =
        dataDragon
          .championDetail(version, CatalogLocales.EN_US.toDdragonLocale(), championId)
          .data
          .values
          .firstOrNull() ?: return null
      EnglishChampionDetail(
        name = detail.name,
        skinNames = detail.skins.associate { skin -> skin.num to skin.name },
      )
    }

  override suspend fun refresh(force: Boolean): Result<Unit> =
    try {
      val versions = dataDragon.versions()
      val latest = versions.firstOrNull() ?: error("Data Dragon no devolvió versiones")

      val locale = preferences.catalogLocale.first()
      val storedVersion = preferences.catalogVersion.first()
      val storedSchema = preferences.catalogSchema.first()
      val storedLocale = preferences.catalogSyncedLocale.first()
      val storedPricesHash = preferences.pricesHash.first()

      // Se descargan (o cachean) siempre: los precios pueden cambiar entre parches sin que lo haga
      // la versión de Data Dragon, y se detectan por firma para forzar la reconstrucción.
      val prices = skinPrices.prices()
      val pricesHash = skinPrices.signature(prices)

      val alreadySynced =
        storedVersion == latest &&
          storedSchema == CatalogPreferences.CATALOG_SCHEMA &&
          storedLocale == locale &&
          storedPricesHash == pricesHash &&
          dao.countChampions() > 0
      if (!force && alreadySynced) {
        Result.success(Unit)
      } else {
        val championDtos = dataDragon.champions(latest, locale.toDdragonLocale()).data.values
        val cdragonLocale =
          if (locale == CatalogLocales.EN_US) CatalogLocales.COMMUNITY_DRAGON_DEFAULT else locale
        val cdragonSkins = communityDragon.skins(cdragonLocale)
        val skinLineNames =
          runCatching { communityDragon.skinLines(cdragonLocale) }
            .getOrDefault(emptyList())
            .associate { it.id to it.name }

        val champions = championDtos.map { it.toEntity(latest) }
        val skins = buildSkinEntities(champions, cdragonSkins, skinLineNames, prices)

        dao.replaceCatalog(champions, skins)
        preferences.setCatalogVersion(latest, System.currentTimeMillis(), locale)
        preferences.setPricesHash(pricesHash)
        prefetchLore(latest, locale.toDdragonLocale())
        return Result.success(Unit)
      }
    } catch (cancellation: CancellationException) {
      throw cancellation
    } catch (error: Exception) {
      Result.failure(error)
    }

  override suspend fun fetchChampionLore(championId: String): Result<String> =
    try {
      val entity = dao.getChampion(championId) ?: error("Campeón no sincronizado: $championId")
      val detail =
        dataDragon.championDetail(entity.version, preferences.catalogLocale.first().toDdragonLocale(), entity.id)
      val lore = detail.data.values.firstOrNull()?.lore.orEmpty()
      if (lore.isNotBlank()) {
        dao.updateLore(entity.id, lore)
        Result.success(lore)
      } else {
        Result.failure(IllegalStateException("Data Dragon no devuelve lore para $championId"))
      }
    } catch (cancellation: CancellationException) {
      throw cancellation
    } catch (error: Exception) {
      Result.failure(error)
    }

  /**
   * Después de sincronizar, descarga el lore completo de todos los campeones en segundo plano
   * (Data Dragon por Campeón); el re-sincronizado borra el lore guardado, así que la descripción
   * en detalle usaba el blurb corto terminado en "…" hasta visitar cada campeón.
   */
  private fun prefetchLore(
    version: String,
    ddragonLocale: String,
  ) {
    if (prefetchJob?.isActive == true) return
    prefetchJob =
      prefetchScope.launch {
        val champions = dao.observeChampions().first()
        for (champion in champions) {
          if (champion.lore.isNotBlank()) continue
          try {
            val detail = dataDragon.championDetail(version, ddragonLocale, champion.id)
            val lore = detail.data.values.firstOrNull()?.lore.orEmpty()
            if (lore.isNotBlank()) dao.updateLore(champion.id, lore)
          } catch (cancellation: CancellationException) {
            throw cancellation
          } catch (error: Exception) {
            continue
          }
        }
      }
  }
}

/** es_mx/en_us → es_MX/en_US (formato de carpeta de Data Dragon). */
private fun String.toDdragonLocale(): String =
  split("_")
    .mapIndexed { index, part -> if (index == 0) part else part.uppercase() }
    .joinToString("_")
