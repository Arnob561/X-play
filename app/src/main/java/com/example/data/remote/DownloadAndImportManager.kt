package com.example.data.remote

import android.content.Context
import android.content.Intent
import android.media.MediaMetadataRetriever
import android.net.Uri
import com.example.data.local.TrackEntity
import com.example.data.local.XplayDao
import com.example.model.Track
import java.io.File
import java.util.UUID
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request

class DownloadAndImportManager(
  private val context: Context,
  private val dao: XplayDao,
  private val jioSaavnClient: JioSaavnClient,
  private val youTubeResolver: YouTubeResolver,
  private val lyricsClient: LyricsClient,
) {
  private val httpClient = OkHttpClient.Builder()
    .connectTimeout(20, TimeUnit.SECONDS)
    .readTimeout(60, TimeUnit.SECONDS)
    .build()

  private val _downloadProgress = MutableStateFlow<Map<String, Float>>(emptyMap())
  val downloadProgress: StateFlow<Map<String, Float>> = _downloadProgress.asStateFlow()

  suspend fun downloadTrack(track: Track): Result<Track> = withContext(Dispatchers.IO) {
    runCatching {
      _downloadProgress.update { it + (track.id to 0.05f) }

      val resolvedStream = resolvePlayableRemoteUrl(track)
        ?: throw IllegalStateException("Could not resolve downloadable audio stream.")

      val downloadDir = File(context.filesDir, "xplay_downloads").apply { mkdirs() }
      val safeName = track.id.replace(Regex("[^A-Za-z0-9_-]"), "_")
      val outFile = File(downloadDir, "$safeName.m4a")

      val request = Request.Builder()
        .url(resolvedStream)
        .header("User-Agent", "Mozilla/5.0 (Android 14; Mobile) AppleWebKit/537.36")
        .build()

      httpClient.newCall(request).execute().use { response ->
        if (!response.isSuccessful) {
          throw IllegalStateException("Download failed with HTTP ${response.code}")
        }
        val body = response.body ?: throw IllegalStateException("Empty audio response")
        val contentLength = body.contentLength()
        var bytesCopied = 0L
        body.byteStream().use { input ->
          outFile.outputStream().use { output ->
            val buffer = ByteArray(16 * 1024)
            var read: Int
            while (input.read(buffer).also { read = it } != -1) {
              output.write(buffer, 0, read)
              bytesCopied += read
              if (contentLength > 0) {
                val pct = (bytesCopied.toFloat() / contentLength.toFloat()).coerceIn(0.05f, 0.98f)
                _downloadProgress.update { it + (track.id to pct) }
              }
            }
          }
        }
      }

      // Also cache lyrics for offline playback
      val lyricsState = lyricsClient.fetchLyrics(track, offlineOnly = false)
      val rawLyrics = if (lyricsState.lines.isNotEmpty()) {
        lyricsClient.serializeRawLyrics(lyricsState.lines, lyricsState.isSynced)
      } else track.lyricsRaw

      val existing = dao.getTrackById(track.id)
      val updatedTrack = track.copy(
        streamUrl = resolvedStream,
        localAudioPath = outFile.absolutePath,
        isDownloaded = true,
        isStarred = existing?.isStarred ?: track.isStarred,
        sourceLabel = "Downloaded • Offline Ready",
        lyricsRaw = rawLyrics,
      )
      dao.upsertTrack(TrackEntity.fromDomain(updatedTrack, lastPlayedAt = existing?.lastPlayedAt ?: 0L))
      _downloadProgress.update { it - track.id }
      updatedTrack
    }.onFailure {
      _downloadProgress.update { map -> map - track.id }
    }
  }

  suspend fun deleteDownload(track: Track) = withContext(Dispatchers.IO) {
    track.localAudioPath?.let { path ->
      if (!path.startsWith("content://")) {
        runCatching { File(path).delete() }
      }
    }
    val existing = dao.getTrackById(track.id)
    if (existing != null) {
      if (existing.isStarred && !existing.isLocalImport) {
        dao.upsertTrack(
          existing.copy(
            isDownloaded = false,
            localAudioPath = null,
            sourceLabel = "Full Track",
          )
        )
      } else {
        dao.deleteTrackById(track.id)
      }
    }
  }

  suspend fun importLocalAudio(uri: Uri): Result<Track> = withContext(Dispatchers.IO) {
    runCatching {
      runCatching {
        context.contentResolver.takePersistableUriPermission(
          uri,
          Intent.FLAG_GRANT_READ_URI_PERMISSION,
        )
      }

      val id = "local_${UUID.randomUUID().toString().take(8)}"
      val audioDir = File(context.filesDir, "xplay_local_imports").apply { mkdirs() }
      val importedFile = File(audioDir, "$id.audio")

      // Copy into app-private storage so playback & offline mode always stay rock-solid
      context.contentResolver.openInputStream(uri)?.use { input ->
        importedFile.outputStream().use { output -> input.copyTo(output) }
      } ?: throw IllegalStateException("Cannot read selected audio file.")

      var title = ""
      var artist = ""
      var album = ""
      var durationMs = 0L
      var artUri = ""

      val retriever = MediaMetadataRetriever()
      runCatching {
        retriever.setDataSource(importedFile.absolutePath)
        title = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_TITLE).orEmpty()
        artist = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ARTIST).orEmpty()
        album = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ALBUM).orEmpty()
        durationMs = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
          ?.toLongOrNull() ?: 0L
        val embeddedArt = retriever.embeddedPicture
        if (embeddedArt != null && embeddedArt.isNotEmpty()) {
          val artDir = File(context.filesDir, "xplay_imported_art").apply { mkdirs() }
          val artFile = File(artDir, "$id.jpg")
          artFile.writeBytes(embeddedArt)
          artUri = Uri.fromFile(artFile).toString()
        }
      }
      runCatching { retriever.release() }

      val fallbackName = queryDisplayName(uri)
        ?.substringBeforeLast(".")
        ?.ifBlank { "Local Audio" }
        ?: "Imported Track"

      val track = Track(
        id = id,
        title = title.ifBlank { fallbackName },
        artist = artist.ifBlank { "Local Device Audio" },
        album = album.ifBlank { "Phone Storage" },
        durationMs = durationMs,
        artworkUrl = artUri,
        localAudioPath = importedFile.absolutePath,
        isLocalImport = true,
        isDownloaded = true,
        isStarred = false,
        sourceLabel = "Imported Local File",
      )
      dao.upsertTrack(TrackEntity.fromDomain(track))
      track
    }
  }

  private suspend fun resolvePlayableRemoteUrl(track: Track): String? {
    if (track.streamUrl.isNotBlank()) return track.streamUrl
    if (track.encryptedMediaUrl.isNotBlank()) {
      jioSaavnClient.decryptMediaUrl(track.encryptedMediaUrl)?.let {
        return it.replace("_96.mp4", "_320.mp4").replace("_160.mp4", "_320.mp4")
      }
    }
    if (track.id.startsWith("saavn_")) {
      jioSaavnClient.getSongStreamById(track.id)?.let { return it }
    }
    if (track.youtubeVideoId.isNotBlank()) {
      youTubeResolver.resolveFromUrl("https://www.youtube.com/watch?v=${track.youtubeVideoId}")?.let {
        return it.streamUrl
      }
    }
    return null
  }

  private fun queryDisplayName(uri: Uri): String? = runCatching {
    context.contentResolver.query(
      uri,
      arrayOf(android.provider.OpenableColumns.DISPLAY_NAME),
      null,
      null,
      null,
    )?.use { cursor ->
      if (cursor.moveToFirst()) cursor.getString(0) else null
    }
  }.getOrNull()
}
