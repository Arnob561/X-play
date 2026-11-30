package com.example.data.remote

import com.example.model.Track
import java.net.URLEncoder
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject

class YouTubeResolver(
  private val httpClient: OkHttpClient = OkHttpClient.Builder()
    .connectTimeout(12, TimeUnit.SECONDS)
    .readTimeout(15, TimeUnit.SECONDS)
    .build()
) {

  private val pipedInstances = listOf(
    "https://pipedapi.kavin.rocks",
    "https://pipedapi.adminforge.de",
    "https://api.piped.private.coffee",
  )

  private val invidiousInstances = listOf(
    "https://inv.nadeko.net",
    "https://invidious.nerdvpn.de",
  )

  fun extractVideoId(input: String): String? {
    val trimmed = input.trim()
    val patterns = listOf(
      Regex("""(?:youtube\.com/watch\?(?:.*&)?v=)([A-Za-z0-9_-]{11})"""),
      Regex("""(?:music\.youtube\.com/watch\?(?:.*&)?v=)([A-Za-z0-9_-]{11})"""),
      Regex("""(?:youtu\.be/)([A-Za-z0-9_-]{11})"""),
      Regex("""(?:youtube\.com/shorts/)([A-Za-z0-9_-]{11})"""),
      Regex("""(?:youtube\.com/live/)([A-Za-z0-9_-]{11})"""),
      Regex("""(?:youtube\.com/embed/)([A-Za-z0-9_-]{11})"""),
    )
    for (pattern in patterns) {
      val match = pattern.find(trimmed)
      if (match != null) return match.groupValues[1]
    }
    return null
  }

  fun isYouTubeUrl(input: String): Boolean = extractVideoId(input) != null

  suspend fun resolveFromUrl(url: String): Track? = withContext(Dispatchers.IO) {
    val videoId = extractVideoId(url) ?: return@withContext null

    // Fetch dependable title, author, thumbnail via oEmbed first
    val oembedMeta = fetchOEmbed(videoId)

    // 1. Try YouTube InnerTube player endpoint (fast, direct audio/mp4)
    val innerTubeTrack = resolveViaInnerTube(videoId, oembedMeta)
    if (innerTubeTrack != null && innerTubeTrack.streamUrl.isNotBlank()) {
      return@withContext innerTubeTrack
    }

    // 2. Try Piped instances
    for (host in pipedInstances) {
      val pipedTrack = resolveViaPiped(host, videoId, oembedMeta)
      if (pipedTrack != null && pipedTrack.streamUrl.isNotBlank()) {
        return@withContext pipedTrack
      }
    }

    // 3. Try Invidious instances
    for (host in invidiousInstances) {
      val invTrack = resolveViaInvidious(host, videoId, oembedMeta)
      if (invTrack != null && invTrack.streamUrl.isNotBlank()) {
        return@withContext invTrack
      }
    }

    null
  }

  suspend fun searchYouTubeMusic(query: String, limit: Int = 10): List<Track> = withContext(Dispatchers.IO) {
    val encoded = URLEncoder.encode(query.trim(), "UTF-8")
    for (host in pipedInstances) {
      val body = executeGet("$host/search?q=$encoded&filter=music_songs") ?: continue
      val parsed = runCatching {
        val root = JSONObject(body)
        val items = root.optJSONArray("items") ?: JSONArray()
        buildList {
          for (i in 0 until minOf(items.length(), limit)) {
            val obj = items.optJSONObject(i) ?: continue
            val itemUrl = obj.optString("url")
            val vid = extractVideoId("https://youtube.com$itemUrl") ?: continue
            val title = obj.optString("title").trim()
            val artist = obj.optString("uploaderName").trim().ifBlank { "YouTube Music" }
            val dur = obj.optLong("duration", 0L) * 1000L
            val thumb = obj.optString("thumbnail").ifBlank { "https://i.ytimg.com/vi/$vid/hqdefault.jpg" }
            if (title.isNotBlank()) {
              add(
                Track(
                  id = "yt_$vid",
                  title = title,
                  artist = artist,
                  durationMs = dur,
                  artworkUrl = thumb,
                  youtubeVideoId = vid,
                  sourceLabel = "YouTube Audio",
                )
              )
            }
          }
        }
      }.getOrNull()
      if (!parsed.isNullOrEmpty()) return@withContext parsed
    }
    emptyList()
  }

  private fun fetchOEmbed(videoId: String): Triple<String, String, String>? = runCatching {
    val target = URLEncoder.encode("https://www.youtube.com/watch?v=$videoId", "UTF-8")
    val body = executeGet("https://www.youtube.com/oembed?url=$target&format=json") ?: return@runCatching null
    val json = JSONObject(body)
    Triple(
      json.optString("title", "YouTube Track"),
      json.optString("author_name", "YouTube Artist").removeSuffix(" - Topic"),
      json.optString("thumbnail_url", "https://i.ytimg.com/vi/$videoId/hqdefault.jpg"),
    )
  }.getOrNull()

  private fun resolveViaInnerTube(
    videoId: String,
    oembed: Triple<String, String, String>?,
  ): Track? {
    val clients = listOf(
      Triple("ANDROID_VR", "1.60.19", "com.google.android.apps.youtube.vr.oculus/1.60.19 (Linux; U; Android 12; Quest 3 Build/SQ3A.220605.009.A1) gzip"),
      Triple("IOS", "19.29.1", "com.google.ios.youtube/19.29.1 (iPhone16,2; U; CPU iOS 17_5_1 like Mac OS X;)"),
    )
    for ((clientName, clientVersion, userAgent) in clients) {
      val payload = JSONObject().apply {
        put("videoId", videoId)
        put(
          "context",
          JSONObject().put(
            "client",
            JSONObject()
              .put("clientName", clientName)
              .put("clientVersion", clientVersion)
              .put("hl", "en")
              .put("gl", "US")
          )
        )
      }
      val req = Request.Builder()
        .url("https://www.youtube.com/youtubei/v1/player?prettyPrint=false")
        .post(payload.toString().toRequestBody("application/json; charset=utf-8".toMediaType()))
        .header("User-Agent", userAgent)
        .header("Content-Type", "application/json")
        .build()
      val body = runCatching {
        httpClient.newCall(req).execute().use { res ->
          if (res.isSuccessful) res.body?.string() else null
        }
      }.getOrNull() ?: continue

      val track = runCatching {
        val root = JSONObject(body)
        val streamingData = root.optJSONObject("streamingData") ?: return@runCatching null
        val adaptive = streamingData.optJSONArray("adaptiveFormats") ?: JSONArray()
        var bestAudioUrl = ""
        var bestBitrate = 0
        for (i in 0 until adaptive.length()) {
          val fmt = adaptive.optJSONObject(i) ?: continue
          val mime = fmt.optString("mimeType")
          val url = fmt.optString("url")
          if (mime.startsWith("audio/") && url.isNotBlank()) {
            val bitrate = fmt.optInt("bitrate", 0)
            val bonus = if (mime.contains("mp4")) 500_000 else 0
            if (bitrate + bonus > bestBitrate) {
              bestBitrate = bitrate + bonus
              bestAudioUrl = url
            }
          }
        }
        if (bestAudioUrl.isBlank()) return@runCatching null
        val details = root.optJSONObject("videoDetails")
        val title = details?.optString("title")?.takeIf { it.isNotBlank() }
          ?: oembed?.first ?: "YouTube Audio"
        val artist = details?.optString("author")?.removeSuffix(" - Topic")?.takeIf { it.isNotBlank() }
          ?: oembed?.second ?: "YouTube"
        val durationSec = details?.optString("lengthSeconds")?.toLongOrNull() ?: 0L
        val thumb = oembed?.third ?: "https://i.ytimg.com/vi/$videoId/hqdefault.jpg"
        Track(
          id = "yt_$videoId",
          title = title,
          artist = artist,
          durationMs = durationSec * 1000L,
          artworkUrl = thumb,
          streamUrl = bestAudioUrl,
          youtubeVideoId = videoId,
          sourceLabel = "YouTube Audio",
        )
      }.getOrNull()

      if (track != null) return track
    }
    return null
  }

  private fun resolveViaPiped(
    host: String,
    videoId: String,
    oembed: Triple<String, String, String>?,
  ): Track? = runCatching {
    val body = executeGet("$host/streams/$videoId") ?: return@runCatching null
    val root = JSONObject(body)
    val audioStreams = root.optJSONArray("audioStreams") ?: return@runCatching null
    var bestUrl = ""
    var bestScore = -1
    for (i in 0 until audioStreams.length()) {
      val s = audioStreams.optJSONObject(i) ?: continue
      val url = s.optString("url")
      val mime = s.optString("mimeType")
      val bitrate = s.optInt("bitrate", 0)
      if (url.isNotBlank()) {
        val score = bitrate + if (mime.contains("mp4") || mime.contains("m4a")) 500_000 else 0
        if (score > bestScore) {
          bestScore = score
          bestUrl = url
        }
      }
    }
    if (bestUrl.isBlank()) return@runCatching null
    Track(
      id = "yt_$videoId",
      title = root.optString("title").ifBlank { oembed?.first ?: "YouTube Audio" },
      artist = root.optString("uploader").removeSuffix(" - Topic").ifBlank { oembed?.second ?: "YouTube" },
      durationMs = root.optLong("duration", 0L) * 1000L,
      artworkUrl = root.optString("thumbnailUrl").ifBlank { oembed?.third ?: "https://i.ytimg.com/vi/$videoId/hqdefault.jpg" },
      streamUrl = bestUrl,
      youtubeVideoId = videoId,
      sourceLabel = "YouTube Audio",
    )
  }.getOrNull()

  private fun resolveViaInvidious(
    host: String,
    videoId: String,
    oembed: Triple<String, String, String>?,
  ): Track? = runCatching {
    val body = executeGet("$host/api/v1/videos/$videoId") ?: return@runCatching null
    val root = JSONObject(body)
    val formats = root.optJSONArray("adaptiveFormats") ?: return@runCatching null
    var bestUrl = ""
    var bestBitrate = -1
    for (i in 0 until formats.length()) {
      val fmt = formats.optJSONObject(i) ?: continue
      val type = fmt.optString("type")
      val url = fmt.optString("url")
      if (type.startsWith("audio/") && url.isNotBlank()) {
        val bitrate = fmt.optString("bitrate").toIntOrNull() ?: 0
        if (bitrate > bestBitrate) {
          bestBitrate = bitrate
          bestUrl = url
        }
      }
    }
    if (bestUrl.isBlank()) return@runCatching null
    Track(
      id = "yt_$videoId",
      title = root.optString("title").ifBlank { oembed?.first ?: "YouTube Audio" },
      artist = root.optString("author").removeSuffix(" - Topic").ifBlank { oembed?.second ?: "YouTube" },
      durationMs = root.optLong("lengthSeconds", 0L) * 1000L,
      artworkUrl = oembed?.third ?: "https://i.ytimg.com/vi/$videoId/hqdefault.jpg",
      streamUrl = bestUrl,
      youtubeVideoId = videoId,
      sourceLabel = "YouTube Audio",
    )
  }.getOrNull()

  private fun executeGet(url: String): String? = runCatching {
    val req = Request.Builder()
      .url(url)
      .header("User-Agent", "Mozilla/5.0 (Android 14; Mobile) AppleWebKit/537.36")
      .build()
    httpClient.newCall(req).execute().use { res ->
      if (res.isSuccessful) res.body?.string() else null
    }
  }.getOrNull()
}
