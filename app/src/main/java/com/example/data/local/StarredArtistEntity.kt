package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.model.Artist

@Entity(tableName = "starred_artists")
data class StarredArtistEntity(
  @PrimaryKey val id: String,
  val name: String,
  val imageUrl: String,
  val monthlyListeners: String,
  val genre: String,
  val starredAt: Long = System.currentTimeMillis(),
) {
  fun toDomain(): Artist = Artist(
    id = id,
    name = name,
    imageUrl = imageUrl,
    monthlyListeners = monthlyListeners,
    genre = genre,
    isStarred = true,
  )

  companion object {
    fun fromDomain(artist: Artist): StarredArtistEntity = StarredArtistEntity(
      id = artist.id.ifBlank { artist.name.lowercase().replace(" ", "_") },
      name = artist.name,
      imageUrl = artist.imageUrl,
      monthlyListeners = artist.monthlyListeners,
      genre = artist.genre,
    )
  }
}
