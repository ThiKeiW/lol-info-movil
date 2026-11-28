package com.thikeiw.lolinfo.data.audio

/** Normaliza un nombre/código de campeón para comparaciones tolerantes. */
internal fun normalizeChampionKey(value: String): String =
  value.lowercase().replace(Regex("[^a-z0-9]"), "")

/**
 * Códigos con los que lolsound puede referirse a un campeón. Incluye el id de Riot, el nombre y
 * alias conocidos donde ambas fuentes difieren (p. ej. MonkeyKing/wukong).
 */
internal fun championCodeCandidates(championId: String, championName: String): List<String> =
  buildList {
    add(championId.lowercase())
    add(normalizeChampionKey(championName))
    when (championId) {
      "MonkeyKing" -> add("wukong")
      "Nunu" -> add("nunu")
      "Renata" -> add("renata")
      "DrMundo" -> add("drmundo")
      "JarvanIV" -> add("jarvaniv")
      "MasterYi" -> add("masteryi")
      "MissFortune" -> add("missfortune")
      "TahmKench" -> add("tahmkench")
      "TwistedFate" -> add("twistedfate")
      "XinZhao" -> add("xinzhao")
      "AurelionSol" -> add("aurelionsol")
      "LeeSin" -> add("leesin")
      "KSante" -> add("ksante")
      "Kaisa" -> add("kaisa")
      "Khazix" -> add("khazix")
      "Chogath" -> add("chogath")
      "KogMaw" -> add("kogmaw")
      "RekSai" -> add("reksai")
      "Velkoz" -> add("velkoz")
      "Belveth" -> add("belveth")
      "LeBlanc" -> add("leblanc")
    }
  }.map { it.trim().lowercase() }.filter { it.isNotBlank() }.distinct()
