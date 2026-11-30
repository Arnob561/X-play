package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.FileOpen
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.model.Artist
import com.example.model.MusicCategory
import com.example.model.Track
import com.example.ui.HomeUiState
import com.example.ui.components.TrackRowItem
import com.example.ui.components.XplayLogoBadge
import com.example.ui.components.XplayPill
import com.example.ui.components.XplaySurfaceCard
import com.example.ui.theme.AccentHeart
import com.example.ui.theme.AccentYouTube
import com.example.ui.theme.CharcoalDeep
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SilverMist
import com.example.ui.theme.SlateElevated

@Composable
fun HomeScreen(
  state: HomeUiState,
  currentTrackId: String?,
  offlineMode: Boolean,
  downloadProgress: Map<String, Float>,
  onSelectCategory: (MusicCategory) -> Unit,
  onPlayTrack: (Track, List<Track>) -> Unit,
  onToggleStarTrack: (Track) -> Unit,
  onDownloadTrack: (Track) -> Unit,
  onDeleteDownload: (Track) -> Unit,
  onOpenArtist: (Artist) -> Unit,
  onToggleStarArtist: (Artist) -> Unit,
  onOpenYouTubeDialog: () -> Unit,
  onImportLocalAudio: () -> Unit,
  onDisableOfflineMode: () -> Unit,
  onRetryLoad: () -> Unit,
  bottomContentPadding: androidx.compose.ui.unit.Dp,
) {
  LazyColumn(
    modifier = Modifier
      .fillMaxSize()
      .statusBarsPadding(),
    contentPadding = PaddingValues(top = 12.dp, bottom = bottomContentPadding),
    verticalArrangement = Arrangement.spacedBy(18.dp),
  ) {
    // Top Header with Xplay Logo + Quick YouTube URL & Local Import pills
    item {
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          XplayLogoBadge(size = 36.dp)
          Column {
            Text(
              text = "Xplay",
              style = MaterialTheme.typography.headlineMedium,
              color = PureWhite,
            )
            Text(
              text = if (offlineMode) "Offline Mode" else "Full-Track Streaming",
              style = MaterialTheme.typography.labelSmall,
              color = SilverMist,
            )
          }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          XplayPill(
            text = "YT URL",
            onClick = onOpenYouTubeDialog,
            modifier = Modifier.testTag("home_youtube_button"),
            leadingIcon = {
              Icon(
                imageVector = Icons.Filled.Link,
                contentDescription = "YouTube URL",
                tint = AccentYouTube,
                modifier = Modifier.size(16.dp),
              )
            },
          )
          XplayPill(
            text = "Import",
            onClick = onImportLocalAudio,
            modifier = Modifier.testTag("home_import_button"),
            leadingIcon = {
              Icon(
                imageVector = Icons.Filled.FileOpen,
                contentDescription = "Import local audio",
                tint = PureWhite,
                modifier = Modifier.size(16.dp),
              )
            },
          )
        }
      }
    }

    // Offline Mode Banner
    if (offlineMode) {
      item {
        XplaySurfaceCard(
          modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
          onClick = onDisableOfflineMode,
        ) {
          Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            Icon(Icons.Filled.CloudOff, contentDescription = null, tint = PureWhite)
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = "Offline Mode Active",
                style = MaterialTheme.typography.titleSmall,
                color = PureWhite,
              )
              Text(
                text = "Playing downloaded & local files only. Tap to go online.",
                style = MaterialTheme.typography.bodySmall,
                color = SilverMist,
              )
            }
          }
        }
      }
    }

    // Language / Region Chips (All, Bangla, Bollywood, English, Punjabi)
    item {
      LazyRow(
        contentPadding = PaddingValues(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        items(MusicCategory.entries) { category ->
          XplayPill(
            text = category.label,
            selected = state.selectedCategory == category,
            filledWhite = state.selectedCategory == category,
            onClick = { onSelectCategory(category) },
            modifier = Modifier.testTag("category_${category.name.lowercase()}"),
          )
        }
      }
    }

    if (state.isLoading && state.topCharts.isEmpty()) {
      item {
        Box(
          modifier = Modifier
            .fillMaxWidth()
            .height(220.dp),
          contentAlignment = Alignment.Center,
        ) {
          CircularProgressIndicator(color = PureWhite)
        }
      }
    } else if (state.error != null && state.topCharts.isEmpty()) {
      item {
        XplaySurfaceCard(
          modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        ) {
          Column(
            modifier = Modifier.padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            Text(state.error, style = MaterialTheme.typography.bodyMedium, color = SilverMist)
            XplayPill(
              text = "Retry",
              filledWhite = true,
              onClick = onRetryLoad,
              leadingIcon = { Icon(Icons.Filled.Refresh, null, tint = ObsidianBlack, modifier = Modifier.size(16.dp)) },
            )
          }
        }
      }
    } else {
      // Charts Section (matching right phone of reference UI: numbered 1, 2, 3...)
      item {
        SectionHeader(
          title = if (offlineMode) "Offline Ready Tracks:" else "Charts & Top Tracks:",
          onClick = null,
        )
      }

      if (state.topCharts.isEmpty()) {
        item {
          XplaySurfaceCard(
            modifier = Modifier
              .fillMaxWidth()
              .padding(horizontal = 16.dp),
          ) {
            Column(
              modifier = Modifier.padding(20.dp),
              verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              Text(
                text = "No offline songs yet",
                style = MaterialTheme.typography.titleMedium,
                color = PureWhite,
              )
              Text(
                text = "Download songs while streaming or import local audio files from your phone to play offline anytime.",
                style = MaterialTheme.typography.bodySmall,
                color = SilverMist,
              )
            }
          }
        }
      } else {
        itemsIndexed(state.topCharts.take(6), key = { _, t -> "chart_${t.id}" }) { index, track ->
          TrackRowItem(
            track = track,
            rank = index + 1,
            isPlayingCurrent = track.id == currentTrackId,
            downloadProgress = downloadProgress[track.id],
            onPlayClick = { onPlayTrack(track, state.topCharts) },
            onToggleStar = { onToggleStarTrack(track) },
            onDownloadClick = { onDownloadTrack(track) },
            onDeleteDownloadClick = { onDeleteDownload(track) },
            onArtistClick = {
              onOpenArtist(
                Artist(
                  id = track.artistId,
                  name = track.artist.split(",").firstOrNull()?.trim().orEmpty(),
                  imageUrl = track.artworkUrl,
                )
              )
            },
            modifier = Modifier.padding(horizontal = 8.dp),
          )
        }
      }

      // New Releases Carousel (matching reference UI large square rounded cards with play circle)
      if (state.newReleases.isNotEmpty()) {
        item {
          SectionHeader(title = "New Releases:", onClick = null)
        }
        item {
          LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            items(state.newReleases, key = { "rel_${it.id}" }) { track ->
              NewReleaseCard(
                track = track,
                onClick = { onPlayTrack(track, state.newReleases) },
              )
            }
          }
        }
      }

      // Genres For You (matching reference UI: "Your set adapts to: > Bangla / Bollywood / English / Punjabi")
      item {
        SectionHeader(title = "Genres for you:", onClick = null)
      }
      item {
        LazyRow(
          contentPadding = PaddingValues(horizontal = 16.dp),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          items(
            listOf(
              MusicCategory.BANGLA,
              MusicCategory.BOLLYWOOD,
              MusicCategory.ENGLISH,
              MusicCategory.PUNJABI,
            )
          ) { cat ->
            XplaySurfaceCard(
              modifier = Modifier.width(172.dp),
              shape = RoundedCornerShape(16.dp),
              onClick = { onSelectCategory(cat) },
            ) {
              Column(modifier = Modifier.padding(14.dp)) {
                Text(
                  text = "Your mix adapts to:",
                  style = MaterialTheme.typography.bodySmall,
                  color = SilverMist,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                  Icon(
                    imageVector = Icons.Filled.PlayArrow,
                    contentDescription = null,
                    tint = PureWhite,
                    modifier = Modifier.size(16.dp),
                  )
                  Text(
                    text = cat.label,
                    style = MaterialTheme.typography.titleMedium,
                    color = PureWhite,
                  )
                }
              }
            }
          }
        }
      }

      // Featured Artists (tap to open Artist Detail screen matching left phone in reference!)
      if (state.featuredArtists.isNotEmpty()) {
        item {
          SectionHeader(title = "Featured Artists:", onClick = null)
        }
        item {
          LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            items(state.featuredArtists, key = { "art_${it.id}_${it.name}" }) { artist ->
              FeaturedArtistCard(
                artist = artist,
                onClick = { onOpenArtist(artist) },
                onToggleStar = { onToggleStarArtist(artist) },
              )
            }
          }
        }
      }
    }
  }
}

@Composable
fun SectionHeader(
  title: String,
  onClick: (() -> Unit)?,
) {
  Row(
    modifier = Modifier
      .fillMaxWidth()
      .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
      .padding(horizontal = 16.dp),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.SpaceBetween,
  ) {
    Text(
      text = title,
      style = MaterialTheme.typography.titleLarge,
      color = PureWhite,
    )
    if (onClick != null) {
      Icon(
        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
        contentDescription = null,
        tint = SilverMist,
      )
    }
  }
}

@Composable
private fun NewReleaseCard(
  track: Track,
  onClick: () -> Unit,
) {
  Box(
    modifier = Modifier
      .size(162.dp)
      .clip(RoundedCornerShape(18.dp))
      .background(SlateElevated)
      .border(1.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(18.dp))
      .clickable(onClick = onClick),
  ) {
    Icon(
      imageVector = Icons.Filled.MusicNote,
      contentDescription = null,
      tint = SilverMist.copy(alpha = 0.4f),
      modifier = Modifier
        .size(48.dp)
        .align(Alignment.Center),
    )
    if (track.artworkUrl.isNotBlank()) {
      AsyncImage(
        model = track.artworkUrl,
        contentDescription = track.title,
        contentScale = ContentScale.Crop,
        modifier = Modifier.fillMaxSize(),
      )
    }
    Box(
      modifier = Modifier
        .fillMaxSize()
        .background(
          Brush.verticalGradient(
            colors = listOf(Color.Transparent, Color.Black.copy(alpha = 0.25f), Color.Black.copy(alpha = 0.85f))
          )
        )
    )
    Row(
      modifier = Modifier
        .align(Alignment.BottomStart)
        .fillMaxWidth()
        .padding(12.dp),
      verticalAlignment = Alignment.Bottom,
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = track.title,
          style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
          color = PureWhite,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        Text(
          text = track.artist,
          style = MaterialTheme.typography.bodySmall,
          color = PureWhite.copy(alpha = 0.78f),
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }
      Spacer(modifier = Modifier.width(6.dp))
      Box(
        modifier = Modifier
          .size(32.dp)
          .clip(CircleShape)
          .background(Color.White.copy(alpha = 0.2f))
          .border(1.dp, Color.White.copy(alpha = 0.4f), CircleShape),
        contentAlignment = Alignment.Center,
      ) {
        Icon(
          imageVector = Icons.Filled.PlayArrow,
          contentDescription = "Play ${track.title}",
          tint = PureWhite,
          modifier = Modifier.size(18.dp),
        )
      }
    }
  }
}

@Composable
private fun FeaturedArtistCard(
  artist: Artist,
  onClick: () -> Unit,
  onToggleStar: () -> Unit,
) {
  XplaySurfaceCard(
    modifier = Modifier.width(134.dp),
    shape = RoundedCornerShape(18.dp),
    onClick = onClick,
  ) {
    Column(
      modifier = Modifier.padding(10.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      Box(modifier = Modifier.size(88.dp)) {
        Box(
          modifier = Modifier
            .fillMaxSize()
            .clip(CircleShape)
            .background(CharcoalDeep),
          contentAlignment = Alignment.Center,
        ) {
          if (artist.imageUrl.isNotBlank()) {
            AsyncImage(
              model = artist.imageUrl,
              contentDescription = artist.name,
              contentScale = ContentScale.Crop,
              modifier = Modifier.fillMaxSize(),
            )
          } else {
            Text(
              text = artist.name.take(1).uppercase(),
              style = MaterialTheme.typography.headlineMedium,
              color = PureWhite,
            )
          }
        }
        IconButton(
          onClick = onToggleStar,
          modifier = Modifier
            .align(Alignment.BottomEnd)
            .size(28.dp)
            .clip(CircleShape)
            .background(Color.Black.copy(alpha = 0.65f)),
        ) {
          Icon(
            imageVector = if (artist.isStarred) Icons.Filled.Star else Icons.Outlined.StarBorder,
            contentDescription = "Star ${artist.name}",
            tint = if (artist.isStarred) AccentHeart else PureWhite,
            modifier = Modifier.size(16.dp),
          )
        }
      }
      Spacer(modifier = Modifier.height(8.dp))
      Text(
        text = artist.name,
        style = MaterialTheme.typography.titleSmall,
        color = PureWhite,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
      Text(
        text = artist.genre,
        style = MaterialTheme.typography.bodySmall,
        color = SilverMist,
        maxLines = 1,
      )
    }
  }
}
