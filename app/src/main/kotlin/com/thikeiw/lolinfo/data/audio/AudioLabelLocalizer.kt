package com.thikeiw.lolinfo.data.audio

import com.thikeiw.lolinfo.data.remote.dto.LolSoundLineDto
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * Traduce las etiquetas de audio de lolsound al español latino y resuelve las referencias a
 * campeones/skins de las interacciones ("First Encounter ...", "Kill ... SkinNN").
 *
 * Las etiquetas de habilidades se dejan intactas: los nombres de habilidades se consideran
 * contenido propio del juego y no se traducen aquí.
 */
@Singleton
class AudioLabelLocalizer @Inject constructor(private val source: ChampionAudioChampionSource) {

  private val indexMutex = Mutex()

  @Volatile private var championIndex: Map<String, ChampionAudioChampion>? = null

  private val skinsCache = ConcurrentHashMap<String, Map<Int, String>>()
  private val skinNameCache = ConcurrentHashMap<Pair<String, Int>, String>()

  suspend fun localize(dto: LolSoundLineDto, label: String, locale: String): String {
    val spanish = locale.equals(ES_MX, ignoreCase = true)
    val trimmed = label.trim()
    if (trimmed.isBlank()) return label

    if (trimmed.startsWith(FIRST_ENCOUNTER, ignoreCase = true)) {
      return localizeFirstEncounter(dto, trimmed, spanish)
    }
    // Las referencias con skin (SkinNN) siempre son interacciones, nunca habilidades; se resuelven
    // antes del filtro de habilidades para no chocar con nombres de campeón (p. ej. "Miss Fortune").
    if (KILL_WITH_SKIN.matches(trimmed)) {
      return localizeKill(dto, trimmed, spanish)
    }
    ATTACK_SKIN_REF.matchEntire(trimmed)?.let { match ->
      return localizeSkinReference(dto, trimmed, spanish, match, "Ataque a", "Attack")
    }
    ASSIST_SKIN_REF.matchEntire(trimmed)?.let { match ->
      return localizeSkinReference(dto, trimmed, spanish, match, "Asistencia a", "Assist")
    }
    if (MOVE_FIRST_REFERENCE.matchEntire(trimmed)?.groupValues?.get(3)?.isNotBlank() == true) {
      return localizeMoveFirst(dto, trimmed, spanish)
    }
    if (isAbilityLabel(trimmed)) return label
    if (trimmed.startsWith(KILL_PREFIX, ignoreCase = true)) {
      return localizeKill(dto, trimmed, spanish)
    }
    if (trimmed.startsWith(MOVE_FIRST, ignoreCase = true)) {
      return localizeMoveFirst(dto, trimmed, spanish)
    }
    return if (spanish) translateEventLabel(trimmed) else label
  }

  fun clear() {
    championIndex = null
    skinsCache.clear()
    skinNameCache.clear()
  }

  private suspend fun localizeFirstEncounter(
    dto: LolSoundLineDto,
    label: String,
    spanish: Boolean,
  ): String {
    val withSkin = FIRST_ENCOUNTER_WITH_SKIN.matchEntire(label)
    val championName: String
    val skinNum: Int?
    if (withSkin != null) {
      championName = withSkin.groupValues[1].trim()
      skinNum = withSkin.groupValues[2].toIntOrNull()
    } else {
      val plain = FIRST_ENCOUNTER_PLAIN.matchEntire(label)
        ?: return if (spanish) translateEventLabel(label) else label
      championName = plain.groupValues[1].trim()
      skinNum = null
    }

    val champion = resolveChampion(dto.referenceCode, championName)
    val skinName = resolveSkinName(champion, skinNum)
    val display = skinName ?: champion?.name
    if (display == null) {
      return if (spanish) "Primer encuentro ${translateDescriptor(championName)}" else label
    }
    return if (spanish) "Primer encuentro $display" else "First Encounter $display"
  }

  private suspend fun localizeKill(
    dto: LolSoundLineDto,
    label: String,
    spanish: Boolean,
  ): String {
    val withSkin = KILL_WITH_SKIN.matchEntire(label)
    val championName: String
    val skinNum: Int?
    if (withSkin != null) {
      championName = withSkin.groupValues[1].trim()
      skinNum = withSkin.groupValues[2].toIntOrNull()
    } else {
      val plain = KILL_PLAIN.matchEntire(label)
        ?: return if (spanish) translateEventLabel(label) else label
      championName = plain.groupValues[1].trim()
      skinNum = null
      if (isGenericKill(championName)) {
        return if (spanish) translateEventLabel(label) else label
      }
    }

    val champion = resolveChampion(dto.referenceCode, championName)
    val skinName = resolveSkinName(champion, skinNum)
    val display = skinName ?: champion?.name
    if (display == null) {
      return if (spanish) "Baja a ${translateDescriptor(championName)}" else label
    }
    return if (spanish) "Baja a $display" else "Kill $display"
  }

  private suspend fun localizeMoveFirst(
    dto: LolSoundLineDto,
    label: String,
    spanish: Boolean,
  ): String {
    val match = MOVE_FIRST_REFERENCE.matchEntire(label)
      ?: return if (spanish) translateEventLabel(label) else label
    val side = match.groupValues[1].trim().lowercase(Locale.ROOT)
    val championName = match.groupValues[2].trim()
    val skinNum = match.groupValues[3].toIntOrNull()

    val champion = resolveChampion(dto.referenceCode, championName)
    val skinName = resolveSkinName(champion, skinNum)
    val display = skinName ?: champion?.name

    if (spanish) {
      val prefix =
        when (side) {
          "ally" -> "Primer movimiento aliado"
          "enemy" -> "Primer movimiento enemigo"
          else -> "Primer movimiento"
        }
      return "$prefix ${display ?: translateDescriptor(championName)}"
    }

    if (display == null) return label
    val prefix =
      when (side) {
        "ally" -> "Move First Ally"
        "enemy" -> "Move First Enemy"
        else -> "Move First"
      }
    return "$prefix $display"
  }

  private suspend fun localizeSkinReference(
    dto: LolSoundLineDto,
    label: String,
    spanish: Boolean,
    match: MatchResult,
    spanishPrefix: String,
    englishPrefix: String,
  ): String {
    val championName = match.groupValues[1].trim()
    val skinNum = match.groupValues[2].toIntOrNull()

    val champion = resolveChampion(dto.referenceCode, championName)
    val skinName = resolveSkinName(champion, skinNum)
    val display = skinName ?: champion?.name
    if (display == null) {
      return if (spanish) "$spanishPrefix ${translateDescriptor(championName)}" else label
    }
    return if (spanish) "$spanishPrefix $display" else "$englishPrefix $display"
  }

  private fun isGenericKill(suffix: String): Boolean =
    suffix.lowercase(Locale.ROOT) in GENERIC_KILL_SUFFIXES ||
      KILL_COUNT.matches("Kill $suffix")

  private suspend fun resolveChampion(
    referenceCode: String?,
    championName: String?,
  ): ChampionAudioChampion? {
    val index = ensureChampionIndex()
    val keys =
      buildList {
        referenceCode?.takeIf { it.isNotBlank() }?.let {
          add(normalizeChampionKey(it))
          add(it.trim().lowercase(Locale.ROOT))
        }
        championName?.takeIf { it.isNotBlank() }?.let {
          add(normalizeChampionKey(it))
          add(it.trim().lowercase(Locale.ROOT))
        }
      }
    return keys.firstNotNullOfOrNull { index[it] }
  }

  private suspend fun ensureChampionIndex(): Map<String, ChampionAudioChampion> {
    championIndex?.let { return it }
    return indexMutex.withLock {
      championIndex ?: buildChampionIndex().also { championIndex = it }
    }
  }

  private suspend fun buildChampionIndex(): Map<String, ChampionAudioChampion> {
    val champions = source.champions()
    val index = mutableMapOf<String, ChampionAudioChampion>()
    champions.forEach { champion ->
      index[normalizeChampionKey(champion.id)] = champion
      index[normalizeChampionKey(champion.name)] = champion
      index[champion.id.lowercase(Locale.ROOT)] = champion
      index[champion.name.lowercase(Locale.ROOT)] = champion
      championCodeCandidates(champion.id, champion.name).forEach { index[it] = champion }
    }
    return index
  }

  private suspend fun resolveSkinName(champion: ChampionAudioChampion?, skinNum: Int?): String? {
    if (champion == null || skinNum == null) return null
    val key = champion.id to skinNum
    skinNameCache[key]?.let { return it }
    val skins =
      skinsCache[champion.id]
        ?: source.skins(champion.id).associate { it.num to it.name }.also { skinsCache[champion.id] = it }
    val name = skins[skinNum]
    if (name != null) skinNameCache[key] = name
    return name
  }

  private fun isAbilityLabel(label: String): Boolean {
    if (GENERIC_ATTACK_PHRASE.containsMatchIn(label)) return false
    return ABILITY_TOKEN.containsMatchIn(label) ||
      SPELL_WORD.containsMatchIn(label) ||
      ULTIMATE_WORD.containsMatchIn(label) ||
      HIT_MISS_WORD.containsMatchIn(label) ||
      CAST_WORD.containsMatchIn(label)
  }

  private fun translateEventLabel(label: String): String {
    val trimmed = label.trim()
    val key = trimmed.lowercase(Locale.ROOT)
    EXACT_EVENT_LABELS[key]?.let { return it }

    BASIC_ATTACK_PASSIVE.matchEntire(trimmed)?.let { match ->
      val number = match.groupValues[1]
      val melee = match.groupValues[2].isNotBlank()
      return buildString {
        append("Ataque básico (pasiva")
        if (melee) append(" cuerpo a cuerpo")
        append(")")
        appendNumberSuffix(number)
      }
    }
    BASIC_ATTACK_CAST.matchEntire(trimmed)?.let { match ->
      return "Ataque básico" + numberSuffix(match.groupValues[1])
    }
    CRIT_ATTACK_CAST.matchEntire(trimmed)?.let { match ->
      return "Ataque crítico" + numberSuffix(match.groupValues[1])
    }
    PREFIXED_BASIC_ATTACK_CAST.matchEntire(trimmed)?.let { match ->
      return "Ataque básico de ${match.groupValues[1].trim()}" + numberSuffix(match.groupValues[2])
    }
    PREFIXED_CRIT_ATTACK_CAST.matchEntire(trimmed)?.let { match ->
      return "Ataque crítico de ${match.groupValues[1].trim()}" + numberSuffix(match.groupValues[2])
    }
    KILL_COUNT.matchEntire(trimmed)?.let { match ->
      return "Baja n.º ${match.groupValues[1].toIntOrNull() ?: match.groupValues[1]}"
    }

    ATTACK_TARGET.matchEntire(trimmed)?.let {
      return "Ataque a ${translateDescriptor(it.groupValues[1].trim())}"
    }
    ASSIST_TARGET.matchEntire(trimmed)?.let {
      return "Asistencia a ${translateDescriptor(it.groupValues[1].trim())}"
    }
    RECALL_TARGET.matchEntire(trimmed)?.let {
      return "Retirada ${translateDescriptor(it.groupValues[1].trim())}"
    }
    RESPAWN_TARGET.matchEntire(trimmed)?.let {
      return "Reaparición ${translateDescriptor(it.groupValues[1].trim())}"
    }
    RECEIVE_TARGET.matchEntire(trimmed)?.let {
      return "Recibir ${translateDescriptor(it.groupValues[1].trim())}"
    }
    USE_ITEM_TARGET.matchEntire(trimmed)?.let {
      return "Usar objeto: ${translateDescriptor(it.groupValues[1].trim())}"
    }
    ANIM_TARGET.matchEntire(trimmed)?.let {
      return "Animación: ${translateDescriptor(it.groupValues[1].trim())}"
    }

    return label
  }

  private fun translateDescriptor(value: String): String =
    DESCRIPTOR_TRANSLATIONS[value.trim().lowercase(Locale.ROOT)] ?: value.trim()

  private fun numberSuffix(number: String): String =
    if (number.isBlank() || number == "1") "" else " $number"

  private fun StringBuilder.appendNumberSuffix(number: String) {
    val suffix = numberSuffix(number)
    if (suffix.isNotEmpty()) append(suffix)
  }

  private companion object {
    const val ES_MX = "es_MX"
    const val FIRST_ENCOUNTER = "First Encounter"
    const val KILL_PREFIX = "Kill "
    const val MOVE_FIRST = "Move First"

    val FIRST_ENCOUNTER_WITH_SKIN =
      Regex("^first encounter\\s+(.+?)\\s+skin[\\s_]?(\\d+)\\s*$", RegexOption.IGNORE_CASE)
    val FIRST_ENCOUNTER_PLAIN = Regex("^first encounter\\s+(.+?)\\s*$", RegexOption.IGNORE_CASE)
    val KILL_WITH_SKIN = Regex("^kill\\s+(.+?)\\s+skin[\\s_]?(\\d+)\\s*$", RegexOption.IGNORE_CASE)
    val KILL_PLAIN = Regex("^kill\\s+(.+?)\\s*$", RegexOption.IGNORE_CASE)
    val KILL_COUNT = Regex("^kill count(\\d+)$", RegexOption.IGNORE_CASE)

    val GENERIC_KILL_SUFFIXES =
      setOf("general", "first", "double", "penta", "assist", "turret")

    val GENERIC_ATTACK_PHRASE = Regex("(^|\\s)(Basic|Crit)\\s+Attack", RegexOption.IGNORE_CASE)
    val ABILITY_TOKEN =
      Regex(
        "\\b(Q|W|E|R|P|Q1|Q2|Q3|R2|Rb|QCast|WCast|ECast|RCast|PAttack|EAttack|EMissile)\\b",
        RegexOption.IGNORE_CASE,
      )
    val SPELL_WORD = Regex("\\bSpell\\b", RegexOption.IGNORE_CASE)
    val ULTIMATE_WORD = Regex("\\bUltimate\\b", RegexOption.IGNORE_CASE)
    val HIT_MISS_WORD = Regex("\\b(hit|missile)\\b", RegexOption.IGNORE_CASE)
    val CAST_WORD = Regex("\\bcast\\b", RegexOption.IGNORE_CASE)

    val BASIC_ATTACK_PASSIVE =
      Regex("^basic attack(\\d*)\\s+passive(\\s+melee)?\\s+cast$", RegexOption.IGNORE_CASE)
    val BASIC_ATTACK_CAST = Regex("^basic attack(\\d*)\\s+cast$", RegexOption.IGNORE_CASE)
    val CRIT_ATTACK_CAST = Regex("^crit attack(\\d*)\\s+cast$", RegexOption.IGNORE_CASE)
    val PREFIXED_BASIC_ATTACK_CAST =
      Regex("^(.+?)\\s+basic attack(\\d*)\\s+cast$", RegexOption.IGNORE_CASE)
    val PREFIXED_CRIT_ATTACK_CAST =
      Regex("^(.+?)\\s+crit attack(\\d*)\\s+cast$", RegexOption.IGNORE_CASE)

    val MOVE_FIRST_REFERENCE =
      Regex(
        "^move first(?:\\s+(ally|enemy))?\\s+(.+?)(?:\\s+skin[\\s_]?(\\d+))?\\s*$",
        RegexOption.IGNORE_CASE,
      )
    val ATTACK_TARGET = Regex("^attack\\s+(.+)$", RegexOption.IGNORE_CASE)
    val ASSIST_TARGET = Regex("^assist\\s+(.+)$", RegexOption.IGNORE_CASE)
    val ATTACK_SKIN_REF =
      Regex("^attack\\s+(.+?)\\s+skin[\\s_]?(\\d+)\\s*$", RegexOption.IGNORE_CASE)
    val ASSIST_SKIN_REF =
      Regex("^assist\\s+(.+?)\\s+skin[\\s_]?(\\d+)\\s*$", RegexOption.IGNORE_CASE)
    val RECALL_TARGET = Regex("^recall\\s+(.+)$", RegexOption.IGNORE_CASE)
    val RESPAWN_TARGET = Regex("^respawn\\s+(.+)$", RegexOption.IGNORE_CASE)
    val RECEIVE_TARGET = Regex("^receive\\s+(.+)$", RegexOption.IGNORE_CASE)
    val USE_ITEM_TARGET = Regex("^use item\\s+(.+)$", RegexOption.IGNORE_CASE)
    val ANIM_TARGET = Regex("^anim\\s+(.+)$", RegexOption.IGNORE_CASE)

    val EXACT_EVENT_LABELS =
      mapOf(
        "death" to "Muerte",
        "attack general" to "Ataque general",
        "move first" to "Primer movimiento",
        "move long" to "Movimiento largo",
        "move standard" to "Movimiento estándar",
        "move rally" to "Movimiento de reagrupación",
        "dance general" to "Baile general",
        "dance response general" to "Respuesta de baile",
        "joke end" to "Fin de broma",
        "joke general" to "Broma general",
        "joke response general" to "Respuesta a broma",
        "laugh general" to "Risa general",
        "laugh in" to "Risa (inicio)",
        "laugh loop" to "Risa (bucle)",
        "taunt end" to "Fin de provocación",
        "taunt general" to "Provocación general",
        "taunt response general" to "Respuesta a provocación",
        "recall end" to "Fin de retirada",
        "recall general" to "Retirada general",
        "recall support" to "Retirada de apoyo",
        "respawn general" to "Reaparición general",
        "low health general" to "Vida baja",
        "receive heal" to "Recibir curación",
        "receive heal honeyfruit" to "Recibir curación (fruta de miel)",
        "receive shield" to "Recibir escudo",
        "receive buff" to "Recibir mejora",
        "use item ward" to "Usar objeto: centinela",
        "anim drink poison" to "Animación: beber veneno",
        "anim drink poison end" to "Animación: fin de beber veneno",
        "ping assist me" to "Señal: ayúdame",
        "ping danger" to "Señal: peligro",
        "ping enemy missing" to "Señal: enemigo desaparecido",
        "ping on my way" to "Señal: voy en camino",
        "kill general" to "Baja general",
        "kill first" to "Primera baja",
        "kill double" to "Doble baja",
        "kill penta" to "Baja quíntuple",
        "kill assist" to "Asistencia",
        "kill turret" to "Baja de torreta",
      )

    val DESCRIPTOR_TRANSLATIONS =
      mapOf(
        "general" to "general",
        "aspect" to "Aspecto",
        "devout" to "Devoto",
        "foreign demacian" to "Demaciano extranjero",
        "gun wielder" to "Portador de armas",
        "lunari" to "Lunari",
        "prisoners" to "Prisioneros",
        "shadow isles" to "Islas de la Sombra",
        "solari" to "Solari",
        "vastaya" to "Vastaya",
        "baron" to "Barón",
        "void" to "Vacío",
        "heal" to "curación",
        "heal honeyfruit" to "curación (fruta de miel)",
        "shield" to "escudo",
        "buff" to "mejora",
        "ward" to "centinela",
      )
  }
}
