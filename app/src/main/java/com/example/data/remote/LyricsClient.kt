package com.example.data.remote

import com.example.model.LyricLine
import com.example.model.LyricsState
import com.example.model.Track
import java.net.URLEncoder
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject

class LyricsClient(
  private val httpClient: OkHttpClient = OkHttpClient.Builder()
    .connectTimeout(10, TimeUnit.SECONDS)
    .readTimeout(12, TimeUnit.SECONDS)
    .build()
) {
  private val lrcLineRegex = Regex("""\[(\d{1,2}):(\d{2})(?:\.(\d{1,3}))?]\s*(.*)""")

  suspend fun fetchLyrics(track: Track, offlineOnly: Boolean): LyricsState = withContext(Dispatchers.IO) {
    // 1. Check cached lyrics first (essential for Offline Mode)
    if (!track.lyricsRaw.isNullOrBlank()) {
      val parsed = parseLyricsPayload(track.lyricsRaw, track.durationMs)
      if (parsed.lines.isNotEmpty()) {
        return@withContext parsed.copy(source = "Saved Offline Lyrics")
      }
    }

    if (offlineOnly) {
      return@withContext LyricsState(
        isLoading = false,
        error = "No cached lyrics available in Offline Mode for this track.",
      )
    }

    val cleanTitle = track.title
      .replace(Regex("""\(.*?\)"""), "")
      .replace(Regex("""\[.*?]"""), "")
      .substringBefore(" - ")
      .trim()
      .ifBlank { track.title }
    val cleanArtist = track.artist.split(",").firstOrNull()?.trim().orEmpty()

    // 2. Try LRCLIB exact endpoint
    val durationSec = (track.durationMs / 1000L).coerceAtLeast(0L)
    val exactUrl = buildString {
      append("https://lrclib.net/api/get?track_name=")
      append(URLEncoder.encode(cleanTitle, "UTF-8"))
      if (cleanArtist.isNotBlank()) {
        append("&artist_name=").append(URLEncoder.encode(cleanArtist, "UTF-8"))
      }
      if (durationSec > 0) {
        append("&duration=").append(durationSec)
      }
    }

    executeGet(exactUrl)?.let { body ->
      runCatching {
        val obj = JSONObject(body)
        val state = extractFromJsonObject(obj, track.durationMs)
        if (state != null) return@withContext state
      }
    }

    // 3. Fallback to LRCLIB search endpoint
    val searchQ = URLEncoder.encode("$cleanTitle $cleanArtist".trim(), "UTF-8")
    executeGet("https://lrclib.net/api/search?q=$searchQ")?.let { body ->
      runCatching {
        val arr = JSONArray(body)
        for (i in 0 until arr.length()) {
          val obj = arr.optJSONObject(i) ?: continue
          val synced = obj.optString("syncedLyrics")
          if (synced.isNotBlank()) {
            val state = extractFromJsonObject(obj, track.durationMs)
            if (state != null) return@withContext state
          }
        }
        if (arr.length() > 0) {
          val first = arr.getJSONObject(0)
          val state = extractFromJsonObject(first, track.durationMs)
          if (state != null) return@withContext state
        }
      }
    }

    LyricsState(
      isLoading = false,
      error = "Live lyrics unavailable for \"${track.title}\".",
    )
  }

  private fun extractFromJsonObject(obj: JSONObject, durationMs: Long): LyricsState? {
    val synced = obj.optString("syncedLyrics").takeIf { it != "null" && it.isNotBlank() }
    val plain = obj.optString("plainLyrics").takeIf { it != "null" && it.isNotBlank() }
    val raw = synced ?: plain ?: return null
    val parsed = parseLyricsPayload(raw, durationMs)
    return if (parsed.lines.isNotEmpty()) {
      parsed.copy(source = if (parsed.isSynced) "LRCLIB Live Sync" else "LRCLIB Lyrics")
    } else null
  }

  fun parseLyricsPayload(raw: String, durationMs: Long): LyricsState {
    val syncedLines = mutableListOf<LyricLine>()
    for (rawLine in raw.lines()) {
      val match = lrcLineRegex.find(rawLine.trim())
      if (match != null) {
        val min = match.groupValues[1].toLongOrNull() ?: 0L
        val sec = match.groupValues[2].toLongOrNull() ?: 0L
        val fracStr = match.groupValues[3]
        val millis = when (fracStr.length) {
          1 -> (fracStr.toLongOrNull() ?: 0L) * 100L
          2 -> (fracStr.toLongOrNull() ?: 0L) * 10L
          3 -> fracStr.toLongOrNull() ?: 0L
          else -> 0L
        }
        val text = match.groupValues[4].trim()
        if (text.isNotBlank()) {
          syncedLines.add(LyricLine(timeMs = (min * 60_000L) + (sec * 1_000L) + millis, text = text))
        }
      }
    }

    if (syncedLines.isNotEmpty()) {
      return LyricsState(
        isLoading = false,
        isSynced = true,
        lines = syncedLines.sortedBy { it.timeMs },
      )
    }

    val plainLines = raw.lines().map { it.trim() }.filter { it.isNotBlank() }
    if (plainLines.isEmpty()) return LyricsState()

    val safeDuration = if (durationMs > 10_000L) durationMs else plainLines.size * 4_000L
    val step = safeDuration / plainLines.size.coerceAtLeast(1)
    val timedPlain = plainLines.mapIndexed { idx, line ->
      LyricLine(timeMs = idx * step, text = line)
    }
    return LyricsState(
      isLoading = false,
      isSynced = false,
      lines = timedPlain,
    )
  }

  fun serializeRawLyrics(lines: List<LyricLine>, isSynced: Boolean): String =
    if (isSynced) {
      lines.joinToString("\n") { line ->
        val totalSec = line.timeMs / 1000L
        val min = totalSec / 60L
        val sec = totalSec % 60L
        val cs = (line.timeMs % 1000L) / 10L
        String.format("[%02d:%02d.%02d] %s", min, sec, cs, line.text)
      }
    } else {
      lines.joinToString("\n") { it.text }
    }

  private fun executeGet(url: String): String? = runCatching {
    val req = Request.Builder()
      .url(url)
      .header("User-Agent", "XplayAndroid/1.0 (https://xplay.app)")
      .build()
    httpClient.newCall(req).execute().use { res ->
      if (res.isSuccessful) res.body?.string() else null
    }
  }.getOrNull()
}
