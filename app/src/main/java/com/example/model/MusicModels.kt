package com.example.model

import com.example.ui.theme.AppFontChoice

enum class PlayerStyle(val id: String, val label: String, val description: String) {
  APPLE_MUSIC("apple_music", "Apple Music", "Ambient blur & centered karaoke lyrics"),
  ANDROID_M3("android_m3", "Android M3", "Expressive Material 3 cards & controls");

  companion object {
    fun fromId(id: String?): PlayerStyle =
      entries.firstOrNull { it.id == id } ?: APPLE_MUSIC
  }
}

enum class SurfaceStyle(val id: String, val label: String, val description: String) {
  LIQUID_GLASS("liquid_glass", "Liquid Glass", "Frosted specular translucent layers"),
  GRADIENT_DARK("gradient_dark", "Black & Grey", "Matte obsidian-charcoal gradients");

  companion object {
    fun fromId(id: String?): SurfaceStyle =
      entries.firstOrNull { it.id == id } ?: LIQUID_GLASS
  }
}

enum class MusicCategory(val label: String, val query: String) {
  ALL("All", "top hits"),
  BANGLA("Bangla", "bangla hit songs"),
  BOLLYWOOD("Bollywood", "bollywood hits"),
  ENGLISH("English", "english top hits"),
  PUNJABI("Punjabi", "punjabi hit songs"),
}

data class Track(
  val id: String,
  val title: String,
  val artist: String,
  val artistId: String = "",
  val album: String = "",
  val durationMs: Long = 0L,
  val artworkUrl: String = "",
  val streamUrl: String = "",
  val encryptedMediaUrl: String = "",
  val youtubeVideoId: String = "",
  val localAudioPath: String? = null,
  val isLocalImport: Boolean = false,
  val isDownloaded: Boolean = false,
  val isStarred: Boolean = false,
  val language: String = "",
  val sourceLabel: String = "Full Song",
  val lyricsRaw: String? = null,
) {
  val isOfflineAvailable: Boolean
    get() = !localAudioPath.isNullOrBlank()
}

data class Artist(
  val id: String,
  val name: String,
  val imageUrl: String = "",
  val monthlyListeners: String = "1.4M monthly listeners",
  val genre: String = "Music",
  val isStarred: Boolean = false,
  val tracks: List<Track> = emptyList(),
)

data class LyricLine(
  val timeMs: Long,
  val text: String,
)

data class LyricsState(
  val isLoading: Boolean = false,
  val isSynced: Boolean = false,
  val lines: List<LyricLine> = emptyList(),
  val source: String = "",
  val error: String? = null,
)

data class UserProfile(
  val displayName: String = "Xplay Listener",
  val avatarUri: String? = null,
  val coverUri: String? = null,
  val playerStyle: PlayerStyle = PlayerStyle.APPLE_MUSIC,
  val surfaceStyle: SurfaceStyle = SurfaceStyle.LIQUID_GLASS,
  val fontChoice: AppFontChoice = AppFontChoice.PLUS_JAKARTA,
  val offlineMode: Boolean = false,
)

enum class RepeatModeChoice {
  OFF,
  ALL,
  ONE,
}

data class PlaybackUiState(
  val currentTrack: Track? = null,
  val queue: List<Track> = emptyList(),
  val isPlaying: Boolean = false,
  val isBuffering: Boolean = false,
  val currentPositionMs: Long = 0L,
  val durationMs: Long = 0L,
  val shuffleEnabled: Boolean = false,
  val repeatMode: RepeatModeChoice = RepeatModeChoice.OFF,
  val errorMessage: String? = null,
)
