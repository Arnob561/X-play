package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.model.Track

@Entity(tableName = "tracks")
data class TrackEntity(
  @PrimaryKey val id: String,
  val title: String,
  val artist: String,
  val artistId: String,
  val album: String,
  val durationMs: Long,
  val artworkUrl: String,
  val streamUrl: String,
  val encryptedMediaUrl: String,
  val youtubeVideoId: String,
  val localAudioPath: String?,
  val isLocalImport: Boolean,
  val isDownloaded: Boolean,
  val isStarred: Boolean,
  val language: String,
  val sourceLabel: String,
  val lyricsRaw: String?,
  val lastPlayedAt: Long = 0L,
  val updatedAt: Long = System.currentTimeMillis(),
) {
  fun toDomain(): Track = Track(
    id = id,
    title = title,
    artist = artist,
    artistId = artistId,
    album = album,
    durationMs = durationMs,
    artworkUrl = artworkUrl,
    streamUrl = streamUrl,
    encryptedMediaUrl = encryptedMediaUrl,
    youtubeVideoId = youtubeVideoId,
    localAudioPath = localAudioPath,
    isLocalImport = isLocalImport,
    isDownloaded = isDownloaded,
    isStarred = isStarred,
    language = language,
    sourceLabel = sourceLabel,
    lyricsRaw = lyricsRaw,
  )

  companion object {
    fun fromDomain(
      track: Track,
      lastPlayedAt: Long = 0L,
    ): TrackEntity = TrackEntity(
      id = track.id,
      title = track.title,
      artist = track.artist,
      artistId = track.artistId,
      album = track.album,
      durationMs = track.durationMs,
      artworkUrl = track.artworkUrl,
      streamUrl = track.streamUrl,
      encryptedMediaUrl = track.encryptedMediaUrl,
      youtubeVideoId = track.youtubeVideoId,
      localAudioPath = track.localAudioPath,
      isLocalImport = track.isLocalImport,
      isDownloaded = track.isDownloaded,
      isStarred = track.isStarred,
      language = track.language,
      sourceLabel = track.sourceLabel,
      lyricsRaw = track.lyricsRaw,
      lastPlayedAt = lastPlayedAt,
      updatedAt = System.currentTimeMillis(),
    )
  }
}
