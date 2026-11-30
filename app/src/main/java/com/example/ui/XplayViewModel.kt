package com.example.ui

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.PreferencesRepository
import com.example.data.local.StarredArtistEntity
import com.example.data.local.TrackEntity
import com.example.data.local.XplayDatabase
import com.example.data.remote.DownloadAndImportManager
import com.example.data.remote.JioSaavnClient
import com.example.data.remote.LyricsClient
import com.example.data.remote.YouTubeResolver
import com.example.model.Artist
import com.example.model.LyricsState
import com.example.model.MusicCategory
import com.example.model.PlaybackUiState
import com.example.model.PlayerStyle
import com.example.model.SurfaceStyle
import com.example.model.Track
import com.example.model.UserProfile
import com.example.player.PlayerController
import com.example.ui.theme.AppFontChoice
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class HomeUiState(
  val selectedCategory: MusicCategory = MusicCategory.ALL,
  val isLoading: Boolean = true,
  val topCharts: List<Track> = emptyList(),
  val newReleases: List<Track> = emptyList(),
  val featuredArtists: List<Artist> = emptyList(),
  val error: String? = null,
)

data class SearchUiState(
  val query: String = "",
  val activeTab: SearchTab = SearchTab.POPULAR,
  val isSearching: Boolean = false,
  val results: List<Track> = emptyList(),
  val popularTracks: List<Track> = emptyList(),
  val detectedYouTubeUrl: Boolean = false,
  val error: String? = null,
)

enum class SearchTab(val label: String) {
  POPULAR("Popular"),
  HISTORY("My History"),
}

data class ArtistDetailUiState(
  val isLoading: Boolean = false,
  val artist: Artist? = null,
  val error: String? = null,
)

class XplayViewModel(application: Application) : AndroidViewModel(application) {

  private val db = XplayDatabase.getInstance(application)
  private val dao = db.xplayDao()
  private val prefs = PreferencesRepository(application)
  private val jioSaavnClient = JioSaavnClient()
  private val youTubeResolver = YouTubeResolver()
  private val lyricsClient = LyricsClient()
  private val downloadManager = DownloadAndImportManager(
    context = application,
    dao = dao,
    jioSaavnClient = jioSaavnClient,
    youTubeResolver = youTubeResolver,
    lyricsClient = lyricsClient,
  )
  val playerController = PlayerController(application, jioSaavnClient, youTubeResolver)

  val userProfile: StateFlow<UserProfile> = prefs.userProfileFlow
    .stateIn(viewModelScope, SharingStarted.Eagerly, UserProfile())

  val playbackState: StateFlow<PlaybackUiState> = playerController.state

  val downloadProgress: StateFlow<Map<String, Float>> = downloadManager.downloadProgress

  private val allStoredTracksMap: StateFlow<Map<String, TrackEntity>> = dao.observeAllTracks()
    .map { list -> list.associateBy { it.id } }
    .stateIn(viewModelScope, SharingStarted.Eagerly, emptyMap())

  val starredTracks: StateFlow<List<Track>> = dao.observeStarredTracks()
    .map { list -> list.map { it.toDomain() } }
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

  val downloadedTracks: StateFlow<List<Track>> = dao.observeDownloadedTracks()
    .map { list -> list.map { it.toDomain() } }
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

  val localImportTracks: StateFlow<List<Track>> = dao.observeLocalImports()
    .map { list -> list.map { it.toDomain() } }
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

  val recentTracks: StateFlow<List<Track>> = dao.observeRecentTracks()
    .map { list -> list.map { it.toDomain() } }
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

  val starredArtists: StateFlow<List<Artist>> = dao.observeStarredArtists()
    .map { list -> list.map { it.toDomain() } }
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

  private val _rawHomeState = MutableStateFlow(HomeUiState())
  val homeState: StateFlow<HomeUiState> = combine(
    _rawHomeState,
    allStoredTracksMap,
    starredArtists,
    userProfile,
  ) { home, stored, favArtists, profile ->
    if (profile.offlineMode) {
      val offlineList = stored.values
        .filter { !it.localAudioPath.isNullOrBlank() }
        .map { it.toDomain() }
      home.copy(
        isLoading = false,
        topCharts = offlineList,
        newReleases = offlineList.take(8),
        featuredArtists = favArtists,
        error = null,
      )
    } else {
      val starredIds = favArtists.map { it.id.lowercase() }.toSet()
      val starredNames = favArtists.map { it.name.lowercase() }.toSet()
      home.copy(
        topCharts = enrichTracks(home.topCharts, stored),
        newReleases = enrichTracks(home.newReleases, stored),
        featuredArtists = home.featuredArtists.map { artist ->
          artist.copy(
            isStarred = artist.id.lowercase() in starredIds ||
              artist.name.lowercase() in starredNames
          )
        },
      )
    }
  }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), HomeUiState())

  private val _rawSearchState = MutableStateFlow(SearchUiState())
  val searchState: StateFlow<SearchUiState> = combine(
    _rawSearchState,
    allStoredTracksMap,
    userProfile,
  ) { search, stored, profile ->
    if (profile.offlineMode) {
      val q = search.query.trim()
      val offlineMatches = stored.values
        .filter { !it.localAudioPath.isNullOrBlank() }
        .map { it.toDomain() }
        .filter {
          q.isEmpty() ||
            it.title.contains(q, ignoreCase = true) ||
            it.artist.contains(q, ignoreCase = true)
        }
      search.copy(
        results = offlineMatches,
        popularTracks = offlineMatches,
      )
    } else {
      search.copy(
        results = enrichTracks(search.results, stored),
        popularTracks = enrichTracks(search.popularTracks, stored),
      )
    }
  }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), SearchUiState())

  private val _rawArtistDetail = MutableStateFlow(ArtistDetailUiState())
  val artistDetailState: StateFlow<ArtistDetailUiState> = combine(
    _rawArtistDetail,
    allStoredTracksMap,
    starredArtists,
  ) { detail, stored, favArtists ->
    val artist = detail.artist ?: return@combine detail
    val isStarred = favArtists.any {
      it.id.equals(artist.id, ignoreCase = true) ||
        it.name.equals(artist.name, ignoreCase = true)
    }
    detail.copy(
      artist = artist.copy(
        isStarred = isStarred,
        tracks = enrichTracks(artist.tracks, stored),
      )
    )
  }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), ArtistDetailUiState())

  private val _lyricsState = MutableStateFlow(LyricsState())
  val lyricsState: StateFlow<LyricsState> = _lyricsState.asStateFlow()

  private val _statusMessage = MutableStateFlow<String?>(null)
  val statusMessage: StateFlow<String?> = _statusMessage.asStateFlow()

  private var searchJob: Job? = null
  private var lyricsJob: Job? = null

  init {
    playerController.connect { startedTrack ->
      viewModelScope.launch {
        val existing = dao.getTrackById(startedTrack.id)
        val merged = existing?.copy(lastPlayedAt = System.currentTimeMillis())
          ?: TrackEntity.fromDomain(startedTrack, lastPlayedAt = System.currentTimeMillis())
        dao.upsertTrack(merged)
      }
    }

    // Observe current track to automatically load Live Synced Lyrics
    viewModelScope.launch {
      playbackState
        .map { it.currentTrack }
        .distinctUntilChanged { old, new -> old?.id == new?.id }
        .collect { track ->
          if (track != null) {
            loadLyricsForTrack(track)
          } else {
            _lyricsState.value = LyricsState()
          }
        }
    }

    // Keep currentTrack enriched with local star/download status
    viewModelScope.launch {
      allStoredTracksMap.collect { stored ->
        val cur = playerController.state.value.currentTrack ?: return@collect
        val entity = stored[cur.id]
        if (entity != null) {
          playerController.updateCurrentTrackMetadata(
            cur.copy(
              isStarred = entity.isStarred,
              isDownloaded = entity.isDownloaded,
              localAudioPath = entity.localAudioPath,
              lyricsRaw = entity.lyricsRaw ?: cur.lyricsRaw,
            )
          )
        }
      }
    }

    loadHomeShowcase(MusicCategory.ALL)
  }

  fun selectHomeCategory(category: MusicCategory) {
    loadHomeShowcase(category)
  }

  fun loadHomeShowcase(category: MusicCategory = _rawHomeState.value.selectedCategory) {
    viewModelScope.launch {
      _rawHomeState.update { it.copy(selectedCategory = category, isLoading = true, error = null) }
      if (userProfile.value.offlineMode) {
        _rawHomeState.update { it.copy(isLoading = false) }
        return@launch
      }
      runCatching {
        jioSaavnClient.getHomeShowcase(category)
      }.onSuccess { showcase ->
        _rawHomeState.update {
          it.copy(
            isLoading = false,
            topCharts = showcase.topCharts,
            newReleases = showcase.newReleases,
            featuredArtists = showcase.featuredArtists,
          )
        }
        _rawSearchState.update {
          if (it.popularTracks.isEmpty()) it.copy(popularTracks = showcase.topCharts) else it
        }
      }.onFailure { err ->
        _rawHomeState.update {
          it.copy(
            isLoading = false,
            error = "Could not load online charts (${err.localizedMessage ?: "Network error"}). Check Offline Mode or YouTube URL.",
          )
        }
      }
    }
  }

  fun updateSearchQuery(query: String) {
    val isYt = youTubeResolver.isYouTubeUrl(query)
    _rawSearchState.update { it.copy(query = query, detectedYouTubeUrl = isYt, error = null) }
    if (query.isBlank()) {
      searchJob?.cancel()
      _rawSearchState.update { it.copy(isSearching = false, results = emptyList()) }
      return
    }
    if (isYt || userProfile.value.offlineMode) return

    searchJob?.cancel()
    searchJob = viewModelScope.launch {
      kotlinx.coroutines.delay(350L)
      executeSearch(query)
    }
  }

  fun setSearchTab(tab: SearchTab) {
    _rawSearchState.update { it.copy(activeTab = tab) }
  }

  fun executeSearch(query: String = _rawSearchState.value.query) {
    val trimmed = query.trim()
    if (trimmed.isEmpty()) return

    if (youTubeResolver.isYouTubeUrl(trimmed)) {
      resolveAndPlayYouTubeUrl(trimmed)
      return
    }
    if (userProfile.value.offlineMode) return

    viewModelScope.launch {
      _rawSearchState.update { it.copy(isSearching = true, error = null) }
      val saavnResults = runCatching { jioSaavnClient.searchSongs(trimmed, 25) }.getOrDefault(emptyList())
      val finalResults = if (saavnResults.isNotEmpty()) {
        saavnResults
      } else {
        runCatching { youTubeResolver.searchYouTubeMusic(trimmed, 12) }.getOrDefault(emptyList())
      }
      _rawSearchState.update {
        it.copy(
          isSearching = false,
          results = finalResults,
          error = if (finalResults.isEmpty()) "No songs found for \"$trimmed\". Try pasting a YouTube URL!" else null,
        )
      }
    }
  }

  fun searchCategoryPreset(query: String) {
    _rawSearchState.update { it.copy(query = query, detectedYouTubeUrl = false) }
    executeSearch(query)
  }

  fun resolveAndPlayYouTubeUrl(url: String, autoPlay: Boolean = true) {
    if (userProfile.value.offlineMode) {
      showMessage("Turn off Offline Mode to stream a new YouTube URL.")
      return
    }
    viewModelScope.launch {
      _rawSearchState.update { it.copy(isSearching = true, error = null) }
      val track = youTubeResolver.resolveFromUrl(url)
      if (track != null) {
        _rawSearchState.update {
          it.copy(
            isSearching = false,
            results = listOf(track) + it.results.filterNot { r -> r.id == track.id },
          )
        }
        if (autoPlay) {
          playTrack(track, listOf(track))
          showMessage("Playing full audio: ${track.title}")
        }
      } else {
        _rawSearchState.update {
          it.copy(
            isSearching = false,
            error = "Could not extract audio stream from that YouTube URL. Check link & try again.",
          )
        }
        showMessage("Unable to resolve YouTube audio stream.")
      }
    }
  }

  fun openArtist(artistId: String, artistName: String, seedImageUrl: String = "") {
    viewModelScope.launch {
      _rawArtistDetail.value = ArtistDetailUiState(
        isLoading = true,
        artist = Artist(
          id = artistId.ifBlank { "artist_${artistName.lowercase().replace(" ", "_")}" },
          name = artistName,
          imageUrl = seedImageUrl,
        ),
      )
      if (userProfile.value.offlineMode) {
        val localSongs = allStoredTracksMap.value.values
          .filter { !it.localAudioPath.isNullOrBlank() && it.artist.contains(artistName, ignoreCase = true) }
          .map { it.toDomain() }
        _rawArtistDetail.update {
          it.copy(
            isLoading = false,
            artist = it.artist?.copy(tracks = localSongs),
          )
        }
        return@launch
      }
      runCatching {
        jioSaavnClient.getArtistDetails(artistId, artistName)
      }.onSuccess { loaded ->
        _rawArtistDetail.value = ArtistDetailUiState(
          isLoading = false,
          artist = loaded.copy(
            imageUrl = loaded.imageUrl.ifBlank { seedImageUrl }
          ),
        )
      }.onFailure { err ->
        _rawArtistDetail.update {
          it.copy(isLoading = false, error = err.localizedMessage)
        }
      }
    }
  }

  fun playTrack(track: Track, queue: List<Track> = listOf(track)) {
    val enriched = enrichTracks(listOf(track), allStoredTracksMap.value).first()
    val enrichedQueue = enrichTracks(queue, allStoredTracksMap.value)
    playerController.playTrack(enriched, enrichedQueue, offlineOnly = userProfile.value.offlineMode)
  }

  fun togglePlayPause() = playerController.togglePlayPause()

  fun seekTo(ms: Long) = playerController.seekTo(ms)

  fun skipNext() = playerController.skipNext(userProfile.value.offlineMode)

  fun skipPrevious() = playerController.skipPrevious(userProfile.value.offlineMode)

  fun toggleShuffle() = playerController.toggleShuffle()

  fun cycleRepeatMode() = playerController.cycleRepeatMode()

  fun toggleStarTrack(track: Track) {
    viewModelScope.launch {
      val existing = dao.getTrackById(track.id)
      val newStarred = !(existing?.isStarred ?: track.isStarred)
      val entity = (existing ?: TrackEntity.fromDomain(track)).copy(
        isStarred = newStarred,
        updatedAt = System.currentTimeMillis(),
      )
      dao.upsertTrack(entity)
      showMessage(if (newStarred) "Starred \"${track.title}\"" else "Removed star from \"${track.title}\"")
    }
  }

  fun toggleStarArtist(artist: Artist) {
    viewModelScope.launch {
      val currentlyStarred = starredArtists.value.any {
        it.id.equals(artist.id, ignoreCase = true) ||
          it.name.equals(artist.name, ignoreCase = true)
      }
      if (currentlyStarred) {
        dao.deleteStarredArtist(artist.id, artist.name)
        showMessage("Unstarred ${artist.name}")
      } else {
        dao.insertStarredArtist(StarredArtistEntity.fromDomain(artist))
        showMessage("Starred ${artist.name} — added to Profile")
      }
    }
  }

  fun downloadTrack(track: Track) {
    if (userProfile.value.offlineMode) {
      showMessage("Disable Offline Mode to download new songs.")
      return
    }
    viewModelScope.launch {
      showMessage("Downloading \"${track.title}\"...")
      downloadManager.downloadTrack(track)
        .onSuccess {
          showMessage("Downloaded \"${track.title}\" for Offline Mode")
        }
        .onFailure { err ->
          showMessage("Download failed: ${err.localizedMessage ?: "Unknown error"}")
        }
    }
  }

  fun deleteDownload(track: Track) {
    viewModelScope.launch {
      downloadManager.deleteDownload(track)
      showMessage("Removed download for \"${track.title}\"")
    }
  }

  fun importLocalAudio(uri: Uri) {
    viewModelScope.launch {
      downloadManager.importLocalAudio(uri)
        .onSuccess { imported ->
          showMessage("Imported \"${imported.title}\"")
          playTrack(imported, listOf(imported) + localImportTracks.value)
        }
        .onFailure { err ->
          showMessage("Could not import file: ${err.localizedMessage ?: "Unsupported audio"}")
        }
    }
  }

  fun loadLyricsForTrack(track: Track) {
    lyricsJob?.cancel()
    lyricsJob = viewModelScope.launch {
      _lyricsState.value = LyricsState(isLoading = true)
      val entity = dao.getTrackById(track.id)
      val trackWithCachedLyrics = track.copy(lyricsRaw = entity?.lyricsRaw ?: track.lyricsRaw)
      val state = lyricsClient.fetchLyrics(trackWithCachedLyrics, offlineOnly = userProfile.value.offlineMode)
      _lyricsState.value = state
      // Persist lyrics to Room if this track is already stored locally
      if (entity != null && state.lines.isNotEmpty() && entity.lyricsRaw.isNullOrBlank()) {
        val serialized = lyricsClient.serializeRawLyrics(state.lines, state.isSynced)
        dao.upsertTrack(entity.copy(lyricsRaw = serialized))
      }
    }
  }

  fun updateDisplayName(name: String) {
    viewModelScope.launch {
      prefs.updateDisplayName(name)
      showMessage("Profile name updated")
    }
  }

  fun updateAvatar(uri: Uri) {
    viewModelScope.launch {
      prefs.saveAvatarFromUri(uri)
      showMessage("Profile picture updated")
    }
  }

  fun updateCover(uri: Uri) {
    viewModelScope.launch {
      prefs.saveCoverFromUri(uri)
      showMessage("Cover photo updated")
    }
  }

  fun setPlayerStyle(style: PlayerStyle) {
    viewModelScope.launch { prefs.updatePlayerStyle(style) }
  }

  fun setSurfaceStyle(style: SurfaceStyle) {
    viewModelScope.launch { prefs.updateSurfaceStyle(style) }
  }

  fun setFontChoice(font: AppFontChoice) {
    viewModelScope.launch { prefs.updateFontChoice(font) }
  }

  fun setOfflineMode(enabled: Boolean) {
    viewModelScope.launch {
      prefs.updateOfflineMode(enabled)
      if (!enabled && _rawHomeState.value.topCharts.isEmpty()) {
        loadHomeShowcase(_rawHomeState.value.selectedCategory)
      }
      showMessage(if (enabled) "Offline Mode enabled" else "Online streaming restored")
    }
  }

  fun clearStatusMessage() {
    _statusMessage.value = null
  }

  fun showMessage(msg: String) {
    _statusMessage.value = msg
  }

  private fun enrichTracks(tracks: List<Track>, stored: Map<String, TrackEntity>): List<Track> =
    tracks.map { track ->
      val entity = stored[track.id]
      if (entity != null) {
        track.copy(
          isStarred = entity.isStarred,
          isDownloaded = entity.isDownloaded,
          localAudioPath = entity.localAudioPath,
          lyricsRaw = entity.lyricsRaw ?: track.lyricsRaw,
          sourceLabel = if (entity.isLocalImport) "Imported Local File"
          else if (entity.isDownloaded) "Downloaded • Offline Ready"
          else track.sourceLabel,
        )
      } else track
    }

  override fun onCleared() {
    playerController.disconnect()
    super.onCleared()
  }
}
