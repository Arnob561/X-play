package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.model.Artist
import com.example.model.Track
import com.example.ui.SearchTab
import com.example.ui.SearchUiState
import com.example.ui.components.TrackRowItem
import com.example.ui.components.XplayPill
import com.example.ui.components.XplaySurfaceCard
import com.example.ui.theme.AccentYouTube
import com.example.ui.theme.MutedAsh
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SilverMist

@Composable
fun SearchScreen(
  state: SearchUiState,
  recentTracks: List<Track>,
  currentTrackId: String?,
  offlineMode: Boolean,
  downloadProgress: Map<String, Float>,
  onQueryChange: (String) -> Unit,
  onSubmitSearch: (String) -> Unit,
  onSelectTab: (SearchTab) -> Unit,
  onPresetQuery: (String) -> Unit,
  onResolveYouTubeUrl: (String) -> Unit,
  onOpenYouTubeDialog: () -> Unit,
  onPlayTrack: (Track, List<Track>) -> Unit,
  onToggleStarTrack: (Track) -> Unit,
  onDownloadTrack: (Track) -> Unit,
  onDeleteDownload: (Track) -> Unit,
  onOpenArtist: (Artist) -> Unit,
  bottomContentPadding: Dp,
) {
  val quickPresets = listOf(
    "Bangla Hits" to "bangla hit songs",
    "Bollywood" to "bollywood top songs",
    "English Pop" to "english pop hits",
    "Punjabi Beats" to "punjabi hit songs",
  )

  LazyColumn(
    modifier = Modifier
      .fillMaxSize()
      .statusBarsPadding(),
    contentPadding = PaddingValues(top = 12.dp, bottom = bottomContentPadding),
    verticalArrangement = Arrangement.spacedBy(14.dp),
  ) {
    // Search Bar matching Right Phone of Reference UI
    item {
      XplaySurfaceCard(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 16.dp)
          .height(52.dp),
        shape = RoundedCornerShape(26.dp),
      ) {
        Row(
          modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 14.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          Icon(
            imageVector = Icons.Filled.Search,
            contentDescription = "Search",
            tint = SilverMist,
            modifier = Modifier.size(20.dp),
          )
          Box(
            modifier = Modifier.weight(1f),
            contentAlignment = Alignment.CenterStart,
          ) {
            if (state.query.isEmpty()) {
              Text(
                text = if (offlineMode) "Search offline tracks..." else "Search Bangla, Bollywood, English, Punjabi or YouTube URL...",
                style = MaterialTheme.typography.bodyMedium,
                color = MutedAsh,
                maxLines = 1,
              )
            }
            BasicTextField(
              value = state.query,
              onValueChange = onQueryChange,
              singleLine = true,
              textStyle = MaterialTheme.typography.bodyLarge.copy(color = PureWhite),
              cursorBrush = SolidColor(PureWhite),
              keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
              keyboardActions = KeyboardActions(onSearch = { onSubmitSearch(state.query) }),
              modifier = Modifier
                .fillMaxWidth()
                .testTag("search_input"),
            )
          }
          if (state.query.isNotEmpty()) {
            IconButton(
              onClick = { onQueryChange("") },
              modifier = Modifier.size(32.dp),
            ) {
              Icon(Icons.Filled.Close, contentDescription = "Clear search", tint = SilverMist, modifier = Modifier.size(18.dp))
            }
          }
          IconButton(
            onClick = onOpenYouTubeDialog,
            modifier = Modifier.size(34.dp),
          ) {
            Icon(
              imageVector = Icons.Filled.Tune,
              contentDescription = "Paste YouTube URL",
              tint = SilverMist,
              modifier = Modifier.size(19.dp),
            )
          }
        }
      }
    }

    // Automatic YouTube URL Detector Banner
    if (state.detectedYouTubeUrl) {
      item {
        XplaySurfaceCard(
          modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
          onClick = { onResolveYouTubeUrl(state.query) },
        ) {
          Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            Box(
              modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
                .background(AccentYouTube.copy(alpha = 0.2f))
                .border(1.dp, AccentYouTube.copy(alpha = 0.6f), CircleShape),
              contentAlignment = Alignment.Center,
            ) {
              Icon(Icons.Filled.Link, contentDescription = null, tint = AccentYouTube)
            }
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = "YouTube Link Detected",
                style = MaterialTheme.typography.titleSmall,
                color = PureWhite,
              )
              Text(
                text = "Tap to extract and stream full-length audio",
                style = MaterialTheme.typography.bodySmall,
                color = SilverMist,
              )
            }
            Icon(Icons.Filled.PlayArrow, contentDescription = "Stream YouTube", tint = PureWhite)
          }
        }
      }
    }

    // Popular / My History Pills + Paste YouTube URL pill
    item {
      LazyRow(
        contentPadding = PaddingValues(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        items(SearchTab.entries) { tab ->
          XplayPill(
            text = tab.label,
            selected = state.activeTab == tab,
            filledWhite = state.activeTab == tab,
            onClick = { onSelectTab(tab) },
          )
        }
        item {
          XplayPill(
            text = "YouTube URL",
            onClick = onOpenYouTubeDialog,
            leadingIcon = {
              Icon(Icons.Filled.Link, contentDescription = null, tint = AccentYouTube, modifier = Modifier.size(16.dp))
            },
          )
        }
      }
    }

    // Language Quick Search Chips (Bangla, Bollywood, English, Punjabi)
    if (!offlineMode) {
      item {
        LazyRow(
          contentPadding = PaddingValues(horizontal = 16.dp),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          items(quickPresets) { (label, query) ->
            XplayPill(
              text = label,
              onClick = { onPresetQuery(query) },
            )
          }
        }
      }
    }

    if (state.isSearching) {
      item {
        Box(
          modifier = Modifier
            .fillMaxWidth()
            .height(160.dp),
          contentAlignment = Alignment.Center,
        ) {
          CircularProgressIndicator(color = PureWhite)
        }
      }
    } else if (state.error != null) {
      item {
        Text(
          text = state.error,
          style = MaterialTheme.typography.bodyMedium,
          color = SilverMist,
          modifier = Modifier.padding(horizontal = 16.dp),
        )
      }
    } else {
      val displayTracks = when {
        state.query.isNotBlank() -> state.results
        state.activeTab == SearchTab.HISTORY -> recentTracks
        else -> state.popularTracks
      }

      val heading = when {
        state.query.isNotBlank() -> "Search Results:"
        state.activeTab == SearchTab.HISTORY -> "Recently Played:"
        else -> "Popular Right Now:"
      }

      item {
        Text(
          text = heading,
          style = MaterialTheme.typography.titleLarge,
          color = PureWhite,
          modifier = Modifier.padding(horizontal = 16.dp),
        )
      }

      if (displayTracks.isEmpty()) {
        item {
          XplaySurfaceCard(
            modifier = Modifier
              .fillMaxWidth()
              .padding(horizontal = 16.dp),
          ) {
            Column(modifier = Modifier.padding(18.dp)) {
              Text(
                text = if (state.activeTab == SearchTab.HISTORY) "No listening history yet" else "Search any Bangla, Bollywood, English, or Punjabi song",
                style = MaterialTheme.typography.titleSmall,
                color = PureWhite,
              )
              Spacer(modifier = Modifier.height(4.dp))
              Text(
                text = "You can also paste a YouTube link directly into the search bar to listen and download.",
                style = MaterialTheme.typography.bodySmall,
                color = SilverMist,
              )
            }
          }
        }
      } else {
        itemsIndexed(displayTracks, key = { idx, t -> "search_${idx}_${t.id}" }) { idx, track ->
          TrackRowItem(
            track = track,
            rank = if (state.query.isBlank() && state.activeTab == SearchTab.POPULAR) idx + 1 else null,
            isPlayingCurrent = track.id == currentTrackId,
            downloadProgress = downloadProgress[track.id],
            onPlayClick = { onPlayTrack(track, displayTracks) },
            onToggleStar = { onToggleStarTrack(track) },
            onDownloadClick = { onDownloadTrack(track) },
            onDeleteDownloadClick = { onDeleteDownload(track) },
            onArtistClick = if (!track.isLocalImport) {
              {
                onOpenArtist(
                  Artist(
                    id = track.artistId,
                    name = track.artist.split(",").firstOrNull()?.trim().orEmpty(),
                    imageUrl = track.artworkUrl,
                  )
                )
              }
            } else null,
            modifier = Modifier.padding(horizontal = 8.dp),
          )
        }
      }
    }
  }
}
