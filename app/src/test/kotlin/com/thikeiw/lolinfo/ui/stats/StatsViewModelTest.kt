package com.thikeiw.lolinfo.ui.stats

import com.thikeiw.lolinfo.data.CatalogRepository
import com.thikeiw.lolinfo.data.EnglishSkinInfo
import com.thikeiw.lolinfo.domain.model.Champion
import com.thikeiw.lolinfo.domain.model.Skin
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class StatsViewModelTest {

  private val dispatcher = UnconfinedTestDispatcher()

  @Before
  fun setUp() {
    Dispatchers.setMain(dispatcher)
  }

  @After
  fun tearDown() {
    Dispatchers.resetMain()
  }

  @Test
  fun `exposes collection stats from the stored skins`() = runTest(dispatcher) {
    val viewModel = StatsViewModel(FakeStatsRepository(FAKE_SKINS))
    backgroundScope.launch(dispatcher) { viewModel.uiState.collect { } }
    advanceUntilIdle()

    val state = viewModel.uiState.value
    assertTrue(state.hasCatalog)
    assertEquals(2, state.stats.totalSkins)
    assertEquals(1, state.stats.ownedSkins)
    assertEquals(2, state.stats.totalChampions)
    assertEquals(1, state.stats.ownedChampions)
    assertEquals(1350, state.stats.ownedRp)
    assertEquals(50, state.stats.completionPercent)
    assertEquals("epic", state.stats.rarity.single().label)
    assertEquals(RoleCoverage(null, 1, 2), state.stats.roleCoverage.first())
  }

  @Test
  fun `flags an empty catalog`() = runTest(dispatcher) {
    val viewModel = StatsViewModel(FakeStatsRepository(emptyList(), emptyList()))
    backgroundScope.launch(dispatcher) { viewModel.uiState.collect { } }
    advanceUntilIdle()

    assertFalse(viewModel.uiState.value.hasCatalog)
    assertEquals(0, viewModel.uiState.value.stats.totalSkins)
  }
}

private class FakeStatsRepository(
  initialSkins: List<Skin>,
  initialChampions: List<Champion> = FAKE_CHAMPIONS,
) : CatalogRepository {
  private val skinsFlow = MutableStateFlow(initialSkins)
  private val championsFlow = MutableStateFlow(initialChampions)

  override fun observeChampions(): Flow<List<Champion>> = championsFlow

  override fun observeChampion(id: String): Flow<Champion?> = flowOf(null)

  override fun observeSkins(championId: String): Flow<List<Skin>> = flowOf(emptyList())

  override fun observeAllSkins(): Flow<List<Skin>> = skinsFlow

  override suspend fun setSkinFavorite(skinId: Int, favorite: Boolean) {}

  override suspend fun setSkinOwned(skinId: Int, owned: Boolean) {}

  override fun observeCatalogVersion(): Flow<String?> = flowOf("16.21.1")

  override fun observeLocale(): Flow<String> = flowOf("es_mx")

  override fun observeCatalogLocalePending(): Flow<Boolean> = flowOf(false)

  override suspend fun setLocale(locale: String) {}

  override suspend fun englishSkinInfo(championId: String, skinNum: Int): EnglishSkinInfo? = null

  override suspend fun refresh(force: Boolean): Result<Unit> = Result.success(Unit)

  override suspend fun fetchChampionLore(championId: String): Result<String> = Result.success("")
}

private val FAKE_CHAMPIONS =
  listOf(
    champion("Ahri", listOf("Mage", "Assassin")),
    champion("Aatrox", listOf("Fighter")),
  )

private fun champion(id: String, tags: List<String>) =
  Champion(
    id = id,
    key = 0,
    name = id,
    title = "",
    blurb = "",
    tags = tags,
    partype = "",
    attack = 0,
    defense = 0,
    magic = 0,
    difficulty = 0,
    imageUrl = "",
  )

private val FAKE_SKINS =
  listOf(
    Skin(
      id = 1,
      championId = "Ahri",
      num = 0,
      name = "Ahri",
      rarity = null,
      isLegacy = false,
      skinLines = emptyList(),
      splashUrl = "",
      loadingUrl = "",
      isOwned = true,
    ),
    Skin(
      id = 2,
      championId = "Ahri",
      num = 1,
      name = "Arcade Ahri",
      rarity = "kEpic",
      isLegacy = false,
      skinLines = listOf("Arcade"),
      splashUrl = "",
      loadingUrl = "",
      priceRp = 1350,
      championName = "Ahri",
      isOwned = true,
    ),
    Skin(
      id = 3,
      championId = "Aatrox",
      num = 1,
      name = "Mecha Aatrox",
      rarity = "Epic",
      isLegacy = false,
      skinLines = listOf("Mecha"),
      splashUrl = "",
      loadingUrl = "",
      priceRp = 1350,
      championName = "Aatrox",
    ),
  )
