package com.example.data.remote

import android.util.Base64
import com.example.model.Artist
import com.example.model.MusicCategory
import com.example.model.Track
import java.net.URLEncoder
import java.util.concurrent.TimeUnit
import javax.crypto.Cipher
import javax.crypto.spec.SecretKeySpec
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject

data class HomeShowcaseData(
  val topCharts: List<Track>,
  val newReleases: List<Track>,
  val featuredArtists: List<Artist>,
)

class JioSaavnClient(
  private val httpClient: OkHttpClient = OkHttpClient.Builder()
    .connectTimeout(12, TimeUnit.SECONDS)
    .readTimeout(15, TimeUnit.SECONDS)
    .build()
) {
  private val baseUrl = "https://www.jiosaavn.com/api.php"

  suspend fun searchSongs(query: String, limit: Int = 25): List<Track> = withContext(Dispatchers.IO) {
    val trimmed = query.trim()
    if (trimmed.isEmpty()) return@withContext emptyList()
    val encoded = URLEncoder.encode(trimmed, "UTF-8")
    val url = "$baseUrl?__call=search.getResults&_format=json&_marker=0&cc=in&includeMetaTags=1&n=$limit&p=1&q=$encoded"
    val body = executeGet(url) ?: return@withContext emptyList()
    runCatching {
      val root = JSONObject(body)
      val results = root.optJSONArray("results") ?: return@withContext emptyList()
      parseSongArray(results)
    }.getOrDefault(emptyList())
  }

  suspend fun getSongStreamById(songId: String): String? = withContext(Dispatchers.IO) {
    val cleanId = songId.removePrefix("saavn_")
    val url = "$baseUrl?__call=song.getDetails&_format=json&_marker=0&pids=$cleanId"
    val body = executeGet(url) ?: return@withContext null
    runCatching {
      val root = JSONObject(body)
      val songs = root.optJSONArray("songs")
      val songObj = songs?.optJSONObject(0) ?: root.optJSONObject(cleanId) ?: return@withContext null
      extractStreamUrl(songObj)
    }.getOrNull()
  }

  suspend fun searchArtists(query: String): List<Artist> = withContext(Dispatchers.IO) {
    val trimmed = query.trim()
    if (trimmed.isEmpty()) return@withContext emptyList()
    val encoded = URLEncoder.encode(trimmed, "UTF-8")
    val url = "$baseUrl?__call=search.getArtistResults&_format=json&_marker=0&n=10&p=1&q=$encoded"
    val body = executeGet(url) ?: return@withContext emptyList()
    runCatching {
      val root = JSONObject(body)
      val results = root.optJSONArray("results") ?: return@withContext emptyList()
      buildList {
        for (i in 0 until results.length()) {
          val obj = results.optJSONObject(i) ?: continue
          val id = obj.optString("id")
          val name = cleanText(obj.optString("name"))
          if (name.isBlank()) continue
          val img = upgradeArtwork(obj.optString("image"))
          add(
            Artist(
              id = "artist_$id",
              name = name,
              imageUrl = img,
              monthlyListeners = formatFollowers(obj.optLong("follower_count", 420_000L)),
              genre = "Featured Artist",
            )
          )
        }
      }
    }.getOrDefault(emptyList())
  }

  suspend fun getHomeShowcase(category: MusicCategory): HomeShowcaseData = withContext(Dispatchers.IO) {
    val chartQuery = when (category) {
      MusicCategory.ALL -> "Arijit Singh Diljit Dosanjh Atif Aslam The Weeknd"
      MusicCategory.BANGLA -> "bangla hit songs"
      MusicCategory.BOLLYWOOD -> "bollywood romantic hits"
      MusicCategory.ENGLISH -> "english pop hits"
      MusicCategory.PUNJABI -> "punjabi top hits"
    }
    val releaseQuery = when (category) {
      MusicCategory.ALL -> "new releases 2025 hits"
      MusicCategory.BANGLA -> "new bangla song"
      MusicCategory.BOLLYWOOD -> "latest bollywood 2025"
      MusicCategory.ENGLISH -> "latest english songs"
      MusicCategory.PUNJABI -> "latest punjabi songs"
    }

    val charts = searchSongs(chartQuery, 15)
    val releases = searchSongs(releaseQuery, 12).ifEmpty { charts.reversed() }

    val artistSeedQueries = when (category) {
      MusicCategory.ALL -> listOf("Arijit Singh", "Diljit Dosanjh", "The Weeknd", "Tahsan", "Pritam", "AP Dhillon")
      MusicCategory.BANGLA -> listOf("Tahsan", "Arnob", "Habib Wahid", "Anupam Roy", "Arijit Singh")
      MusicCategory.BOLLYWOOD -> listOf("Arijit Singh", "Pritam", "Shreya Ghoshal", "Atif Aslam", "Jubin Nautiyal")
      MusicCategory.ENGLISH -> listOf("The Weeknd", "Taylor Swift", "Dua Lipa", "Ed Sheeran", "Billie Eilish")
      MusicCategory.PUNJABI -> listOf("Diljit Dosanjh", "AP Dhillon", "Karan Aujla", "Sidhu Moose Wala", "Shubh")
    }

    val artists = mutableListOf<Artist>()
    for (name in artistSeedQueries.take(5)) {
      val found = searchArtists(name).firstOrNull()
      if (found != null) {
        artists.add(found.copy(genre = category.label))
      } else {
        val fallbackTrack = charts.firstOrNull { it.artist.contains(name, ignoreCase = true) }
        artists.add(
          Artist(
            id = "artist_${name.lowercase().replace(" ", "_")}",
            name = name,
            imageUrl = fallbackTrack?.artworkUrl.orEmpty(),
            monthlyListeners = "2.8M monthly listeners",
            genre = category.label,
          )
        )
      }
    }

    HomeShowcaseData(
      topCharts = charts,
      newReleases = releases,
      featuredArtists = artists.distinctBy { it.name.lowercase() },
    )
  }

  suspend fun getArtistDetails(artistId: String, artistName: String): Artist = withContext(Dispatchers.IO) {
    val cleanName = artistName.split(",").firstOrNull()?.trim().orEmpty().ifBlank { artistName }
    val tracks = searchSongs(cleanName, 20)
    val artistMatch = searchArtists(cleanName).firstOrNull()
    val heroImage = artistMatch?.imageUrl?.takeIf { it.isNotBlank() }
      ?: tracks.firstOrNull()?.artworkUrl.orEmpty()

    Artist(
      id = artistId.ifBlank { artistMatch?.id ?: "artist_${cleanName.lowercase().replace(" ", "_")}" },
      name = cleanName,
      imageUrl = heroImage,
      monthlyListeners = artistMatch?.monthlyListeners ?: "3.4M monthly listeners",
      genre = tracks.firstOrNull()?.language?.replaceFirstChar { it.uppercase() } ?: "Music",
      tracks = tracks,
    )
  }

  private fun parseSongArray(array: JSONArray): List<Track> {
    val list = mutableListOf<Track>()
    for (i in 0 until array.length()) {
      val obj = array.optJSONObject(i) ?: continue
      val track = parseSongObject(obj)
      if (track != null) list.add(track)
    }
    return list
  }

  private fun parseSongObject(obj: JSONObject): Track? {
    val id = obj.optString("id")
    val title = cleanText(obj.optString("title").ifBlank { obj.optString("song") })
    if (id.isBlank() || title.isBlank()) return null

    val moreInfo = obj.optJSONObject("more_info")
    val durationSec = moreInfo?.optString("duration")?.toLongOrNull()
      ?: obj.optString("duration").toLongOrNull()
      ?: 0L

    val artistMap = moreInfo?.optJSONObject("artistMap")
    val primaryArtists = artistMap?.optJSONArray("primary_artists")
    val firstArtistId = primaryArtists?.optJSONObject(0)?.optString("id").orEmpty()
    val parsedArtists = buildString {
      if (primaryArtists != null && primaryArtists.length() > 0) {
        for (idx in 0 until minOf(primaryArtists.length(), 3)) {
          val n = cleanText(primaryArtists.optJSONObject(idx)?.optString("name").orEmpty())
          if (n.isNotBlank()) {
            if (isNotEmpty()) append(", ")
            append(n)
          }
        }
      }
    }.ifBlank {
      cleanText(
        moreInfo?.optString("music").orEmpty()
          .ifBlank { obj.optString("subtitle") }
          .ifBlank { obj.optString("primary_artists") }
          .ifBlank { "Unknown Artist" }
      )
    }

    val album = cleanText(
      moreInfo?.optString("album").orEmpty()
        .ifBlank { obj.optString("album") }
    )
    val language = moreInfo?.optString("language").orEmpty()
      .ifBlank { obj.optString("language") }
    val encryptedUrl = moreInfo?.optString("encrypted_media_url").orEmpty()
      .ifBlank { obj.optString("encrypted_media_url") }
    val streamUrl = extractStreamUrl(obj)
    val artworkUrl = upgradeArtwork(obj.optString("image"))

    if (streamUrl.isBlank() && encryptedUrl.isBlank()) return null

    return Track(
      id = "saavn_$id",
      title = title,
      artist = parsedArtists,
      artistId = if (firstArtistId.isNotBlank()) "artist_$firstArtistId" else "",
      album = album,
      durationMs = durationSec * 1000L,
      artworkUrl = artworkUrl,
      streamUrl = streamUrl,
      encryptedMediaUrl = encryptedUrl,
      language = language,
      sourceLabel = "Full Track • 320kbps",
    )
  }

  private fun extractStreamUrl(obj: JSONObject): String {
    val moreInfo = obj.optJSONObject("more_info")
    val encrypted = moreInfo?.optString("encrypted_media_url").orEmpty()
      .ifBlank { obj.optString("encrypted_media_url") }
    if (encrypted.isNotBlank()) {
      val decrypted = decryptMediaUrl(encrypted)
      if (!decrypted.isNullOrBlank()) {
        return decrypted
          .replace("_96.mp4", "_320.mp4")
          .replace("_160.mp4", "_320.mp4")
      }
    }
    val direct = obj.optString("media_preview_url")
    return if (direct.isNotBlank()) {
      direct.replace("preview.saavncdn.com", "aac.saavncdn.com")
        .replace("_96_p.mp4", "_320.mp4")
    } else ""
  }

  fun decryptMediaUrl(encrypted: String): String? = runCatching {
    val keySpec = SecretKeySpec("38346591".toByteArray(Charsets.UTF_8), "DES")
    val cipher = Cipher.getInstance("DES/ECB/PKCS5Padding")
    cipher.init(Cipher.DECRYPT_MODE, keySpec)
    val decodedBytes = Base64.decode(encrypted, Base64.DEFAULT)
    val decrypted = String(cipher.doFinal(decodedBytes), Charsets.UTF_8)
    decrypted.replace("http://", "https://")
  }.getOrNull()

  private fun executeGet(url: String): String? = runCatching {
    val request = Request.Builder()
      .url(url)
      .header("User-Agent", "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/124.0.0.0 Mobile Safari/537.36")
      .header("Accept", "application/json, text/plain, */*")
      .header("Referer", "https://www.jiosaavn.com/")
      .build()
    httpClient.newCall(request).execute().use { response ->
      if (!response.isSuccessful) return@use null
      response.body?.string()
    }
  }.getOrNull()

  private fun upgradeArtwork(url: String): String =
    url.replace("http://", "https://")
      .replace("150x150", "500x500")
      .replace("50x50", "500x500")

  private fun cleanText(raw: String): String =
    raw.replace("&amp;", "&")
      .replace("&quot;", "\"")
      .replace("&#039;", "'")
      .replace("&apos;", "'")
      .replace("&lt;", "<")
      .replace("&gt;", ">")
      .trim()

  private fun formatFollowers(count: Long): String = when {
    count >= 1_000_000L -> String.format("%.1fM monthly listeners", count / 1_000_000.0)
    count >= 1_000L -> String.format("%,d monthly listeners", count)
    else -> "850K monthly listeners"
  }
}
