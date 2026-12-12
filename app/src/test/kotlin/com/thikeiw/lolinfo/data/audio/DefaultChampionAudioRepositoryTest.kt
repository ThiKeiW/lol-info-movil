package com.thikeiw.lolinfo.data.audio

import com.thikeiw.lolinfo.data.remote.LolSoundAudioService
import com.thikeiw.lolinfo.data.remote.dto.LolSoundChampionDetailDto
import com.thikeiw.lolinfo.data.remote.dto.LolSoundChampionDto
import com.thikeiw.lolinfo.data.remote.dto.LolSoundLineDto
import com.thikeiw.lolinfo.data.remote.dto.LolSoundSkinDto
import com.thikeiw.lolinfo.domain.model.ChampionAudioCatalog
import com.thikeiw.lolinfo.domain.model.Skin
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DefaultChampionAudioRepositoryTest {
  @Test
  fun `loads base and selected skin separately`() = runTest {
    val service = FakeLolSoundService()
    val repo = repo(service)

    val result = repo.load("Akali", 61)

    assertTrue(result.isSuccess)
    val catalog = result.getOrThrow()
    assertEquals(setOf(0, 61), catalog.groups.keys)
    assertEquals("es_MX", service.lastLanguage)
    assertTrue(service.requestedSkins.contains("akali_base"))
    assertTrue(service.requestedSkins.contains("akali_skin61"))
  }

  @Test
  fun `skin without own lines does not fall back to base group`() = runTest {
    val service = FakeLolSoundService(skinLines = emptyList())
    val repo = repo(service, locale = "en_US")

    val catalog = repo.load("Akali", 61).getOrThrow()

    assertTrue(catalog.groups.containsKey(0))
    assertFalse(catalog.groups.containsKey(61))
  }

  @Test
  fun `localizes first encounter with full skin name in es_MX`() = runTest {
    val service = FakeLolSoundService(
      skinLines = listOf(
        LolSoundLineDto(
          id = 2,
          name = "s.m4a",
          label = "First Encounter Akali Skin61",
          category = "Interactions",
          url = "https://lolsound.com/s.m4a",
          referenceCode = "akali",
        ),
      ),
    )
    val repo = repo(service)

    val catalog = repo.load("Akali", 61).getOrThrow()

    assertEquals("Primer encuentro Star Guardian Akali", catalog.transcripts(61).single())
  }

  @Test
  fun `localizes kill label with full skin name in es_MX`() = runTest {
    val service = FakeLolSoundService(
      skinLines = listOf(
        LolSoundLineDto(
          id = 2,
          name = "s.m4a",
          label = "Kill Akali Skin61",
          category = "Kills and Objectives",
          url = "https://lolsound.com/s.m4a",
          referenceCode = "akali",
        ),
      ),
    )
    val repo = repo(service)

    val catalog = repo.load("Akali", 61).getOrThrow()

    assertEquals("Baja a Star Guardian Akali", catalog.transcripts(61).single())
  }

  @Test
  fun `translates generic event labels but keeps abilities untouched`() = runTest {
    val service = FakeLolSoundService(
      skinLines = listOf(
        LolSoundLineDto(2, "a.m4a", "Death", "Death / Respawn", "https://lolsound.com/a.m4a"),
        LolSoundLineDto(3, "b.m4a", "Attack General", "Attack", "https://lolsound.com/b.m4a"),
        LolSoundLineDto(4, "c.m4a", "Basic Attack2 cast", "Attack", "https://lolsound.com/c.m4a"),
        LolSoundLineDto(5, "d.m4a", "Kill W", "Kills and Objectives", "https://lolsound.com/d.m4a"),
        LolSoundLineDto(6, "e.m4a", "Akali QCast cast", "Abilities", "https://lolsound.com/e.m4a"),
      ),
    )
    val repo = repo(service)

    val catalog = repo.load("Akali", 61).getOrThrow()

    assertEquals(
      setOf("Muerte", "Ataque general", "Ataque básico 2", "Kill W", "Akali QCast cast"),
      catalog.transcripts(61).toSet(),
    )
  }

  @Test
  fun `resolves first movement ally skin in es_MX`() = runTest {
    val service = FakeLolSoundService(
      skinLines = listOf(
        LolSoundLineDto(
          id = 2,
          name = "s.m4a",
          label = "Move First Ally Akali Skin61",
          category = "Movement",
          url = "https://lolsound.com/s.m4a",
          referenceCode = "akali",
        ),
      ),
    )
    val repo = repo(service)

    val catalog = repo.load("Akali", 61).getOrThrow()

    assertEquals("Primer movimiento aliado Star Guardian Akali", catalog.transcripts(61).single())
  }

  @Test
  fun `resolves skin references in english but keeps event wording`() = runTest {
    val service = FakeLolSoundService(
      skinLines = listOf(
        LolSoundLineDto(
          id = 2,
          name = "s.m4a",
          label = "First Encounter Akali Skin61",
          category = "Interactions",
          url = "https://lolsound.com/s.m4a",
          referenceCode = "akali",
        ),
        LolSoundLineDto(
          id = 3,
          name = "m.m4a",
          label = "Move First Ally Akali Skin61",
          category = "Movement",
          url = "https://lolsound.com/m.m4a",
          referenceCode = "akali",
        ),
        LolSoundLineDto(4, "d.m4a", "Death", "Death / Respawn", "https://lolsound.com/d.m4a"),
      ),
    )
    val repo = repo(service, locale = "en_US")

    val catalog = repo.load("Akali", 61).getOrThrow()

    assertEquals(
      setOf("First Encounter Star Guardian Akali", "Move First Ally Star Guardian Akali", "Death"),
      catalog.transcripts(61).toSet(),
    )
  }

  @Test
  fun `resolves attack and assist skin references in es_MX`() = runTest {
    val service = FakeLolSoundService(
      skinLines = listOf(
        LolSoundLineDto(
          id = 2,
          name = "a.m4a",
          label = "Attack Akali Skin61",
          category = "Attack",
          url = "https://lolsound.com/a.m4a",
        ),
        LolSoundLineDto(
          id = 3,
          name = "b.m4a",
          label = "Assist Akali Skin61",
          category = "Other",
          url = "https://lolsound.com/b.m4a",
          referenceCode = "akali",
        ),
      ),
    )
    val repo = repo(service)

    val catalog = repo.load("Akali", 61).getOrThrow()

    assertEquals(
      setOf("Ataque a Star Guardian Akali", "Asistencia a Star Guardian Akali"),
      catalog.transcripts(61).toSet(),
    )
  }

  @Test
  fun `resolves attack and assist skin references in english`() = runTest {
    val service = FakeLolSoundService(
      skinLines = listOf(
        LolSoundLineDto(
          id = 2,
          name = "a.m4a",
          label = "Attack Akali Skin61",
          category = "Attack",
          url = "https://lolsound.com/a.m4a",
        ),
        LolSoundLineDto(
          id = 3,
          name = "b.m4a",
          label = "Assist Akali Skin61",
          category = "Other",
          url = "https://lolsound.com/b.m4a",
          referenceCode = "akali",
        ),
      ),
    )
    val repo = repo(service, locale = "en_US")

    val catalog = repo.load("Akali", 61).getOrThrow()

    assertEquals(
      setOf("Attack Star Guardian Akali", "Assist Star Guardian Akali"),
      catalog.transcripts(61).toSet(),
    )
  }

  @Test
  fun `resolves Miss Fortune references even without lolsound referenceCode in es_MX`() = runTest {
    val service = FakeLolSoundService(
      skinLines = listOf(
        LolSoundLineDto(2, "k.m4a", "Kill Miss Fortune Skin15", "Other", "https://lolsound.com/k.m4a"),
        LolSoundLineDto(3, "f.m4a", "First Encounter Miss Fortune Skin15", "Interactions", "https://lolsound.com/f.m4a"),
        LolSoundLineDto(4, "a.m4a", "Attack Miss Fortune", "Attack", "https://lolsound.com/a.m4a"),
        LolSoundLineDto(5, "q.m4a", "Q miss", "Abilities", "https://lolsound.com/q.m4a"),
        LolSoundLineDto(6, "w.m4a", "W hit", "Abilities", "https://lolsound.com/w.m4a"),
      ),
    )
    val repo = repo(service)

    val catalog = repo.load("Akali", 61).getOrThrow()

    assertEquals(
      setOf(
        "Baja a Star Guardian Miss Fortune",
        "Primer encuentro Star Guardian Miss Fortune",
        "Ataque a Miss Fortune",
        "Q miss",
        "W hit",
      ),
      catalog.transcripts(61).toSet(),
    )
  }

  @Test
  fun `resolves Miss Fortune references in english`() = runTest {
    val service = FakeLolSoundService(
      skinLines = listOf(
        LolSoundLineDto(2, "k.m4a", "Kill Miss Fortune Skin15", "Other", "https://lolsound.com/k.m4a"),
        LolSoundLineDto(3, "f.m4a", "First Encounter Miss Fortune Skin15", "Interactions", "https://lolsound.com/f.m4a"),
        LolSoundLineDto(4, "a.m4a", "Attack Miss Fortune", "Attack", "https://lolsound.com/a.m4a"),
      ),
    )
    val repo = repo(service, locale = "en_US")

    val catalog = repo.load("Akali", 61).getOrThrow()

    assertEquals(
      setOf(
        "Kill Star Guardian Miss Fortune",
        "First Encounter Star Guardian Miss Fortune",
        "Attack Miss Fortune",
      ),
      catalog.transcripts(61).toSet(),
    )
  }

  @Test
  fun `translates thematic first encounters in es_MX`() = runTest {
    val themes =
      listOf(
        "Academy",
        "Battle Academy",
        "Arcade",
        "Arclight",
        "Arctic Ops",
        "Battle Boss",
        "Battlecast",
        "Dark Star",
        "Debonair",
        "Project",
        "Star Guardian",
      )
    val service = FakeLolSoundService(
      skinLines = themes.mapIndexed { index, theme ->
        LolSoundLineDto(index + 2, "t$index.m4a", "First Encounter $theme", "Interactions", "https://lolsound.com/t$index.m4a")
      },
    )
    val repo = repo(service)

    val catalog = repo.load("Akali", 61).getOrThrow()

    assertEquals(
      setOf(
        "Primer encuentro Academia",
        "Primer encuentro Academia de Combate",
        "Primer encuentro Arcadia: Héroes",
        "Primer encuentro Arco de Luz",
        "Primer encuentro operación ártica",
        "Primer encuentro Arcadia: Subjefes",
        "Primer encuentro Blindaje Bélico",
        "Primer encuentro Estrella Oscura",
        "Primer encuentro Galante",
        "Primer encuentro PROYECTO",
        "Primer encuentro Guardianas Estelares temporada 1",
      ),
      catalog.transcripts(61).toSet(),
    )
  }

  @Test
  fun `translates themes across other interaction prefixes`() = runTest {
    val service = FakeLolSoundService(
      skinLines = listOf(
        LolSoundLineDto(2, "k.m4a", "Kill Arclight", "Other", "https://lolsound.com/k.m4a"),
        LolSoundLineDto(3, "a.m4a", "Attack Academy", "Attack", "https://lolsound.com/a.m4a"),
        LolSoundLineDto(4, "s.m4a", "Assist Star Guardian", "Other", "https://lolsound.com/s.m4a"),
        LolSoundLineDto(5, "m.m4a", "Move First Enemy Debonair", "Movement", "https://lolsound.com/m.m4a"),
      ),
    )
    val repo = repo(service)

    val catalog = repo.load("Akali", 61).getOrThrow()

    assertEquals(
      setOf(
        "Baja a Arco de Luz",
        "Ataque a Academia",
        "Asistencia a Guardianas Estelares temporada 1",
        "Primer movimiento enemigo Galante",
      ),
      catalog.transcripts(61).toSet(),
    )
  }

  @Test
  fun `keeps thematic first encounters in english`() = runTest {
    val service = FakeLolSoundService(
      skinLines = listOf(
        LolSoundLineDto(2, "a.m4a", "First Encounter Academy", "Interactions", "https://lolsound.com/a.m4a"),
        LolSoundLineDto(3, "b.m4a", "First Encounter Arclight", "Interactions", "https://lolsound.com/b.m4a"),
      ),
    )
    val repo = repo(service, locale = "en_US")

    val catalog = repo.load("Akali", 61).getOrThrow()

    assertEquals(
      setOf("First Encounter Academy", "First Encounter Arclight"),
      catalog.transcripts(61).toSet(),
    )
  }

  @Test
  fun `translates soul timer class interactions in es_MX`() = runTest {
    val classes = listOf("assassin", "fighter", "mage", "marksman", "support", "tank")
    val service = FakeLolSoundService(
      skinLines = classes.mapIndexed { index, championClass ->
        LolSoundLineDto(index + 2, "c$index.m4a", "P soul timer buffactivate $championClass", "Other", "https://lolsound.com/c$index.m4a")
      },
    )
    val repo = repo(service)

    val catalog = repo.load("Akali", 61).getOrThrow()

    assertEquals(
      setOf(
        "P temporizador de alma (mejora activa): Asesino",
        "P temporizador de alma (mejora activa): Luchador",
        "P temporizador de alma (mejora activa): Mago",
        "P temporizador de alma (mejora activa): Tirador",
        "P temporizador de alma (mejora activa): Soporte",
        "P temporizador de alma (mejora activa): Tanque",
      ),
      catalog.transcripts(61).toSet(),
    )
  }

  @Test
  fun `keeps soul timer class interactions in english`() = runTest {
    val service = FakeLolSoundService(
      skinLines = listOf(
        LolSoundLineDto(2, "a.m4a", "P soul timer buffactivate assassin", "Other", "https://lolsound.com/a.m4a"),
      ),
    )
    val repo = repo(service, locale = "en_US")

    val catalog = repo.load("Akali", 61).getOrThrow()

    assertEquals(
      setOf("P soul timer buffactivate assassin"),
      catalog.transcripts(61).toSet(),
    )
  }

  private fun repo(
    service: LolSoundAudioService,
    source: ChampionAudioChampionSource = FakeChampionSource(),
    locale: String = "es_MX",
    themeSource: ChampionAudioThemeSource = FakeThemeSource(),
  ): DefaultChampionAudioRepository =
    DefaultChampionAudioRepository(
      service,
      source,
      FakeLocaleSource(locale),
      LolSoundAudioCatalogBuilder(),
      AudioLabelLocalizer(source, themeSource),
    )

  private fun ChampionAudioCatalog.transcripts(skinNum: Int): List<String> =
    groups.getValue(skinNum).forms.flatMap { it.sections }.flatMap { it.lines }.mapNotNull { it.transcript }

  private class FakeLolSoundService(val skinLines: List<LolSoundLineDto> = listOf(LolSoundLineDto(2, "s.m4a", "Skin", "Attack", "https://lolsound.com/s.m4a"))) : LolSoundAudioService {
    val requestedSkins = mutableListOf<String>()
    var lastLanguage: String? = null
    override suspend fun champions(): List<LolSoundChampionDto> = listOf(LolSoundChampionDto(1, "akali", "Akali", "Akali"))
    override suspend fun champion(code: String): LolSoundChampionDetailDto = LolSoundChampionDetailDto(1, "akali", "Akali", "Akali", listOf(LolSoundSkinDto(10, "akali_base", "Akali", true, 0), LolSoundSkinDto(11, "akali_skin61", "Star Guardian Akali", false, 61)))
    override suspend fun sounds(code: String, skinCode: String, language: String): List<LolSoundLineDto> {
      requestedSkins += skinCode
      lastLanguage = language
      return if (skinCode == "akali_base") listOf(LolSoundLineDto(1, "b.m4a", "Base", "Attack", "https://lolsound.com/b.m4a")) else skinLines
    }
  }

  private class FakeChampionSource : ChampionAudioChampionSource {
    override suspend fun champion(id: String) =
      if (id.equals("MissFortune", ignoreCase = true)) ChampionAudioChampion("MissFortune", 21, "Miss Fortune", "15.1.1")
      else ChampionAudioChampion(id, 84, "Akali", "15.1.1")
    override suspend fun champions() =
      listOf(
        ChampionAudioChampion("Akali", 84, "Akali", "15.1.1"),
        ChampionAudioChampion("MissFortune", 21, "Miss Fortune", "15.1.1"),
      )
    override suspend fun skins(championId: String) =
      if (championId.equals("MissFortune", ignoreCase = true))
        listOf(
          Skin(id=21000, championId="MissFortune", num=0, name="Miss Fortune", rarity="kNoRarity", isLegacy=false, skinLines=emptyList(), splashUrl="", loadingUrl="", championName="Miss Fortune"),
          Skin(id=21015, championId="MissFortune", num=15, name="Star Guardian Miss Fortune", rarity="kEpic", isLegacy=false, skinLines=emptyList(), splashUrl="", loadingUrl="", championName="Miss Fortune"),
        )
      else
        listOf(Skin(id=84000, championId="Akali", num=0, name="Akali", rarity="kNoRarity", isLegacy=false, skinLines=emptyList(), splashUrl="", loadingUrl="", championName="Akali"), Skin(id=84061, championId="Akali", num=61, name="Star Guardian Akali", rarity="kEpic", isLegacy=false, skinLines=emptyList(), splashUrl="", loadingUrl="", championName="Akali"))
  }

  private class FakeLocaleSource(private val locale: String) : ChampionAudioLocaleSource {
    override suspend fun locale(): String = locale
  }

  private class FakeThemeSource(
    private val map: Map<String, String> = THEME_MAP,
  ) : ChampionAudioThemeSource {
    override suspend fun translations(locale: String): Map<String, String> = map

    companion object {
      val THEME_MAP: Map<String, String> =
        linkedMapOf(
          "Arcade: Heroes" to "Arcadia: Héroes",
          "Arcade: Battle Bosses" to "Arcadia: Subjefes",
          "PROJECT" to "PROYECTO",
          "Star Guardian Season 1" to "Guardianas Estelares temporada 1",
          "Star Guardian Season 2" to "Guardianas Estelares temporada 2",
          "Academy" to "Academia",
          "Debonair" to "Galante",
          "Arclight" to "Arco de Luz",
          "Battlecast" to "Blindaje Bélico",
          "Dark Star" to "Estrella Oscura",
          "arcticops" to "operación ártica",
          "Battle Academia" to "Academia de Combate",
        )
    }
  }
}
