package com.thikeiw.lolinfo.ui.skinvideo

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull

internal data class ParsedYtPage(
  val playlists: List<PlaylistCandidate> = emptyList(),
  val videos: List<VideoCandidate> = emptyList(),
)

/**
 * Extrae playlists y videos del `ytInitialData` que YouTube incrusta en el HTML. Soporta tanto
 * la estructura nueva (`lockupViewModel`) como la clásica (`videoRenderer`/`playlistRenderer`).
 */
internal object YtInitialDataParser {
  private val initialDataRegex = Regex("""(?:var\s+)?ytInitialData\s*=\s*""")

  fun parse(html: String, json: Json): ParsedYtPage {
    val root = extractInitialData(html, json) ?: return ParsedYtPage()
    val playlists = mutableListOf<PlaylistCandidate>()
    val videos = mutableListOf<VideoCandidate>()
    walk(root, playlists, videos)
    return ParsedYtPage(
      playlists = playlists.distinctBy { it.playlistId },
      videos = videos.distinctBy { it.videoId },
    )
  }

  /** Convierte el array JSON que devuelve el JavaScript de respaldo del WebView. */
  fun parseVideoArray(raw: String, json: Json): List<VideoCandidate> {
    if (raw.isBlank() || raw == "null") return emptyList()
    val element =
      runCatching { json.parseToJsonElement(raw) }.getOrNull() as? JsonArray ?: return emptyList()
    return element.mapNotNull { item ->
      val obj = item as? JsonObject ?: return@mapNotNull null
      val id = obj.string("videoId") ?: return@mapNotNull null
      val title = obj.string("title") ?: return@mapNotNull null
      VideoCandidate(
        videoId = id,
        title = title,
        publishedText = obj.string("published"),
        source = VideoSource.INDIVIDUAL,
      )
    }
  }

  private fun extractInitialData(html: String, json: Json): JsonObject? {
    val marker = initialDataRegex.find(html) ?: return null
    var start = marker.range.last + 1
    while (start < html.length && html[start].isWhitespace()) start++
    if (start >= html.length || html[start] != '{') return null
    val end = findMatchingBrace(html, start) ?: return null
    return runCatching {
      json.parseToJsonElement(html.substring(start, end + 1)) as? JsonObject
    }.getOrNull()
  }

  private fun findMatchingBrace(text: String, start: Int): Int? {
    var depth = 0
    var inString = false
    var escaped = false
    for (index in start until text.length) {
      val char = text[index]
      if (inString) {
        when {
          escaped -> escaped = false
          char == '\\' -> escaped = true
          char == '"' -> inString = false
        }
      } else {
        when (char) {
          '"' -> inString = true
          '{' -> depth++
          '}' -> {
            depth--
            if (depth == 0) return index
          }
        }
      }
    }
    return null
  }

  private fun walk(
    element: JsonElement,
    playlists: MutableList<PlaylistCandidate>,
    videos: MutableList<VideoCandidate>,
  ) {
    when (element) {
      is JsonObject -> {
        (element["lockupViewModel"] as? JsonObject)?.let { readLockup(it, playlists, videos) }
        (element["playlistRenderer"] as? JsonObject)?.let { readPlaylistRenderer(it, playlists) }
        (element["videoRenderer"] as? JsonObject)?.let { readVideoRenderer(it, videos) }
        element.values.forEach { walk(it, playlists, videos) }
      }
      is JsonArray -> element.forEach { walk(it, playlists, videos) }
      else -> Unit
    }
  }

  private fun readLockup(
    viewModel: JsonObject,
    playlists: MutableList<PlaylistCandidate>,
    videos: MutableList<VideoCandidate>,
  ) {
    val contentId = viewModel.string("contentId") ?: return
    val contentType = viewModel.string("contentType").orEmpty()
    val lockupMetadata = viewModel.obj("metadata")?.obj("lockupMetadataViewModel")
    val title =
      lockupMetadata?.obj("title")?.string("content")
        ?: viewModel.obj("rendererContext")?.obj("accessibilityContext")?.string("label")
        ?: return
    val channel =
      lockupMetadata
        ?.obj("metadata")
        ?.obj("contentMetadataViewModel")
        ?.array("metadataRows")
        ?.firstOrNull()
        ?.let { row -> (row as? JsonObject)?.array("metadataParts")?.firstOrNull() }
        ?.let { part -> (part as? JsonObject)?.obj("text")?.string("content") }
        .orEmpty()

    when {
      contentType.contains("PLAYLIST") || contentId.startsWith("PL") ->
        playlists +=
          PlaylistCandidate(
            playlistId = contentId,
            title = title,
            channel = channel,
            index = playlists.size,
          )
      contentType.contains("VIDEO") || contentId.length == 11 ->
        videos +=
          VideoCandidate(
            videoId = contentId,
            title = title,
            publishedText = null,
            source = VideoSource.INDIVIDUAL,
          )
    }
  }

  private fun readPlaylistRenderer(
    renderer: JsonObject,
    playlists: MutableList<PlaylistCandidate>,
  ) {
    val id = renderer.string("playlistId") ?: return
    val title = renderer.text("title") ?: return
    val channel = renderer.obj("shortBylineText")?.runsText("runs").orEmpty()
    playlists +=
      PlaylistCandidate(
        playlistId = id,
        title = title,
        channel = channel,
        index = playlists.size,
      )
  }

  private fun readVideoRenderer(
    renderer: JsonObject,
    videos: MutableList<VideoCandidate>,
  ) {
    val id = renderer.string("videoId") ?: return
    val title = renderer.text("title") ?: return
    val published = renderer.obj("publishedTimeText")?.string("simpleText")
    videos +=
      VideoCandidate(
        videoId = id,
        title = title,
        publishedText = published,
        source = VideoSource.INDIVIDUAL,
      )
  }

  private fun JsonObject.string(key: String): String? =
    (this[key] as? JsonPrimitive)?.contentOrNull?.takeIf { it.isNotBlank() }

  private fun JsonObject.obj(key: String): JsonObject? = this[key] as? JsonObject

  private fun JsonObject.array(key: String): JsonArray? = this[key] as? JsonArray

  private fun JsonObject.runsText(key: String): String? =
    array(key)
      ?.joinToString("") { run -> (run as? JsonObject)?.string("text").orEmpty() }
      ?.takeIf { it.isNotBlank() }

  private fun JsonObject.text(key: String): String? {
    val value = this[key] ?: return null
    if (value is JsonPrimitive) return value.contentOrNull?.takeIf { it.isNotBlank() }
    val obj = value as? JsonObject ?: return null
    obj.string("simpleText")?.let { return it }
    return obj.runsText("runs")
  }
}
