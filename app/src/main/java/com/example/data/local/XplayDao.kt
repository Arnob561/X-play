package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface XplayDao {
  @Query("SELECT * FROM tracks ORDER BY updatedAt DESC")
  fun observeAllTracks(): Flow<List<TrackEntity>>

  @Query("SELECT * FROM tracks WHERE isStarred = 1 ORDER BY updatedAt DESC")
  fun observeStarredTracks(): Flow<List<TrackEntity>>

  @Query("SELECT * FROM tracks WHERE isDownloaded = 1 AND localAudioPath IS NOT NULL ORDER BY updatedAt DESC")
  fun observeDownloadedTracks(): Flow<List<TrackEntity>>

  @Query("SELECT * FROM tracks WHERE isLocalImport = 1 ORDER BY updatedAt DESC")
  fun observeLocalImports(): Flow<List<TrackEntity>>

  @Query("SELECT * FROM tracks WHERE lastPlayedAt > 0 ORDER BY lastPlayedAt DESC LIMIT 30")
  fun observeRecentTracks(): Flow<List<TrackEntity>>

  @Query("SELECT * FROM tracks WHERE id = :id LIMIT 1")
  suspend fun getTrackById(id: String): TrackEntity?

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertTrack(track: TrackEntity)

  @Query("DELETE FROM tracks WHERE id = :id")
  suspend fun deleteTrackById(id: String)

  @Query("SELECT * FROM starred_artists ORDER BY starredAt DESC")
  fun observeStarredArtists(): Flow<List<StarredArtistEntity>>

  @Query("SELECT EXISTS(SELECT 1 FROM starred_artists WHERE id = :artistId OR LOWER(name) = LOWER(:artistName))")
  fun observeIsArtistStarred(artistId: String, artistName: String): Flow<Boolean>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertStarredArtist(artist: StarredArtistEntity)

  @Query("DELETE FROM starred_artists WHERE id = :artistId OR LOWER(name) = LOWER(:artistName)")
  suspend fun deleteStarredArtist(artistId: String, artistName: String)
}
