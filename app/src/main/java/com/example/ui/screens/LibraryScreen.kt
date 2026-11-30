package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.DownloadDone
import androidx.compose.material.icons.filled.FileOpen
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Link
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.model.Artist
import com.example.model.Track
import com.example.ui.components.TrackRowItem
import com.example.ui.components.XplayPill
import com.example.ui.components.XplaySurfaceCard
import com.example.ui.theme.AccentDownloaded
import com.example.ui.theme.AccentYouTube
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SilverMist
import com.example.ui.theme.SlateElevated

private enum class LibraryTab(val label: String) {
  DOWNLOADS("Downloads"),
  LOCAL("Local Files"),
  RECENT("History"),
}

@Composable
fun LibraryScreen(
  downloadedTracks: List<Track>,
  localImportTracks: List<Track>,
  recentTracks: List<Track>,
  currentTrackId: String?,
  offlineMode: Boolean,
  downloadProgress: Map<String, Float>,
  onToggleOfflineMode: (Boolean) -> Unit,
  onImportLocalAudio: () -> Unit,
  onOpenYouTubeDialog: () -> Unit,
  onPlayTrack: (Track, List<Track>) -> Unit,
  onToggleStarTrack: (Track) -> Unit,
  onDownloadTrack: (Track) -> Unit,
  onDeleteDownload: (Track) -> Unit,
  onOpenArtist: (Artist) -> Unit,
  bottomContentPadding: Dp,
) {
  var selectedTab by remember { mutableStateOf(LibraryTab.DOWNLOADS) }

  LazyColumn(
    modifier = Modifier
      .fillMaxSize()
      .statusBarsPadding(),
    contentPadding = PaddingValues(top = 12.dp, bottom = bottomContentPadding),
    verticalArrangement = Arrangement.spacedBy(14.dp),
  ) {
    item {
      Text(
        text = "Library & Offline",
        style = MaterialTheme.typography.headlineLarge,
        color = PureWhite,
        modifier = Modifier.padding(horizontal = 16.dp),
      )
    }

    // Offline Mode Toggle Card
    item {
      XplaySurfaceCard(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 16.dp),
      ) {
        Row(
          modifier = Modifier.padding(16.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          Icon(
            imageVector = Icons.Filled.CloudOff,
            contentDescription = null,
            tint = if (offlineMode) AccentDownloaded else PureWhite,
          )
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = "Offline Mode",
              style = MaterialTheme.typography.titleMedium,
              color = PureWhite,
            )
            Text(
              text = "${downloadedTracks.size} downloaded • ${localImportTracks.size} imported tracks ready",
              style = MaterialTheme.typography.bodySmall,
              color = SilverMist,
            )
          }
          Switch(
            checked = offlineMode,
            onCheckedChange = onToggleOfflineMode,
            colors = SwitchDefaults.colors(
              checkedThumbColor = ObsidianBlack,
              checkedTrackColor = PureWhite,
              uncheckedThumbColor = SilverMist,
              uncheckedTrackColor = SlateElevated,
            ),
            modifier = Modifier.testTag("library_offline_switch"),
          )
        }
      }
    }

    // Quick Action Cards: Import Local File & Stream YouTube URL
    item {
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        XplaySurfaceCard(
          modifier = Modifier
            .weight(1f)
            .testTag("library_import_card"),
          onClick = onImportLocalAudio,
        ) {
          Column(modifier = Modifier.padding(14.dp)) {
            Icon(Icons.Filled.FileOpen, contentDescription = null, tint = PureWhite)
            Spacer(modifier = Modifier.height(8.dp))
            Text("Import Audio", style = MaterialTheme.typography.titleSmall, color = PureWhite)
            Text("MP3, M4A, FLAC from phone", style = MaterialTheme.typography.bodySmall, color = SilverMist)
          }
        }
        XplaySurfaceCard(
          modifier = Modifier
            .weight(1f)
            .testTag("library_youtube_card"),
          onClick = onOpenYouTubeDialog,
        ) {
          Column(modifier = Modifier.padding(14.dp)) {
            Icon(Icons.Filled.Link, contentDescription = null, tint = AccentYouTube)
            Spacer(modifier = Modifier.height(8.dp))
            Text("YouTube URL", style = MaterialTheme.typography.titleSmall, color = PureWhite)
            Text("Stream & save full audio", style = MaterialTheme.typography.bodySmall, color = SilverMist)
          }
        }
      }
    }

    // Tabs: Downloads / Local Files / History
    item {
      Row(
        modifier = Modifier.padding(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        LibraryTab.entries.forEach { tab ->
          XplayPill(
            text = tab.label,
            selected = selectedTab == tab,
            filledWhite = selectedTab == tab,
            onClick = { selectedTab = tab },
          )
        }
      }
    }

    val activeList = when (selectedTab) {
      LibraryTab.DOWNLOADS -> downloadedTracks.filter { !it.isLocalImport }
      LibraryTab.LOCAL -> localImportTracks
      LibraryTab.RECENT -> recentTracks
    }

    if (activeList.isEmpty()) {
      item {
        XplaySurfaceCard(
          modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        ) {
          Column(
            modifier = Modifier.padding(22.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Icon(
              imageVector = when (selectedTab) {
                LibraryTab.DOWNLOADS -> Icons.Filled.DownloadDone
                LibraryTab.LOCAL -> Icons.Filled.FolderOpen
                LibraryTab.RECENT -> Icons.Filled.CloudOff
              },
              contentDescription = null,
              tint = SilverMist,
              modifier = Modifier.size(34.dp),
            )
            Text(
              text = when (selectedTab) {
                LibraryTab.DOWNLOADS -> "No downloaded songs yet"
                LibraryTab.LOCAL -> "No imported phone songs yet"
                LibraryTab.RECENT -> "No recent playback history"
              },
              style = MaterialTheme.typography.titleSmall,
              color = PureWhite,
            )
            Text(
              text = when (selectedTab) {
                LibraryTab.DOWNLOADS -> "Tap the menu or download icon on any song to save full tracks for Offline Mode."
                LibraryTab.LOCAL -> "Tap Import Audio above to pick MP3, M4A, WAV, or FLAC files directly from your phone."
                LibraryTab.RECENT -> "Tracks you play will automatically show up here."
              },
              style = MaterialTheme.typography.bodySmall,
              color = SilverMist,
            )
          }
        }
      }
    } else {
      items(activeList, key = { "${selectedTab.name}_${it.id}" }) { track ->
        TrackRowItem(
          track = track,
          isPlayingCurrent = track.id == currentTrackId,
          downloadProgress = downloadProgress[track.id],
          onPlayClick = { onPlayTrack(track, activeList) },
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
