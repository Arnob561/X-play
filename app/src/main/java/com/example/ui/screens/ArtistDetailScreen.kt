package com.example.ui.screens

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Headphones
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Shuffle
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.model.Artist
import com.example.model.Track
import com.example.ui.ArtistDetailUiState
import com.example.ui.components.TrackArtwork
import com.example.ui.components.TrackRowItem
import com.example.ui.components.XplayPill
import com.example.ui.components.XplaySurfaceCard
import com.example.ui.theme.AccentHeart
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SilverMist
import com.example.ui.theme.SlateElevated

@Composable
fun ArtistDetailScreen(
  state: ArtistDetailUiState,
  currentTrackId: String?,
  downloadProgress: Map<String, Float>,
  onBack: () -> Unit,
  onPlayTrack: (Track, List<Track>) -> Unit,
  onShufflePlay: (List<Track>) -> Unit,
  onToggleStarArtist: (Artist) -> Unit,
  onToggleStarTrack: (Track) -> Unit,
  onDownloadTrack: (Track) -> Unit,
  onDeleteDownload: (Track) -> Unit,
  bottomContentPadding: Dp,
) {
  BackHandler(onBack = onBack)

  val artist = state.artist

  LazyColumn(
    modifier = Modifier.fillMaxSize(),
    contentPadding = PaddingValues(bottom = bottomContentPadding),
  ) {
    // Full-bleed Hero Header matching Left Phone in Reference UI
    item {
      Box(
        modifier = Modifier
          .fillMaxWidth()
          .height(310.dp)
          .background(SlateElevated),
      ) {
        if (!artist?.imageUrl.isNullOrBlank()) {
          AsyncImage(
            model = artist?.imageUrl,
            contentDescription = artist?.name,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
          )
        }
        Box(
          modifier = Modifier
            .fillMaxSize()
            .background(
              Brush.verticalGradient(
                colors = listOf(
                  Color.Black.copy(alpha = 0.35f),
                  Color.Black.copy(alpha = 0.25f),
                  Color(0xFF14161A).copy(alpha = 0.92f),
                  Color(0xFF14161A),
                )
              )
            )
        )

        // Top Floating Navigation Buttons
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(horizontal = 16.dp, vertical = 10.dp),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          IconButton(
            onClick = onBack,
            modifier = Modifier
              .size(44.dp)
              .clip(CircleShape)
              .background(Color.Black.copy(alpha = 0.45f))
              .border(1.dp, Color.White.copy(alpha = 0.22f), CircleShape),
          ) {
            Icon(
              imageVector = Icons.AutoMirrored.Filled.ArrowBack,
              contentDescription = "Back",
              tint = PureWhite,
            )
          }

          if (artist != null) {
            IconButton(
              onClick = { onToggleStarArtist(artist) },
              modifier = Modifier
                .size(44.dp)
                .clip(CircleShape)
                .background(Color.Black.copy(alpha = 0.45f))
                .border(1.dp, Color.White.copy(alpha = 0.22f), CircleShape),
            ) {
              Icon(
                imageVector = if (artist.isStarred) Icons.Filled.Star else Icons.Outlined.StarBorder,
                contentDescription = "Star Artist",
                tint = if (artist.isStarred) AccentHeart else PureWhite,
              )
            }
          }
        }

        // Artist Name & Action Pills pinned at Hero Bottom
        if (artist != null) {
          Column(
            modifier = Modifier
              .align(Alignment.BottomStart)
              .fillMaxWidth()
              .padding(horizontal = 16.dp, vertical = 14.dp),
          ) {
            Text(
              text = artist.name,
              style = MaterialTheme.typography.displayLarge,
              color = PureWhite,
              maxLines = 2,
              overflow = TextOverflow.Ellipsis,
            )
            Spacer(modifier = Modifier.height(6.dp))
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              Text(
                text = artist.monthlyListeners,
                style = MaterialTheme.typography.bodyMedium,
                color = SilverMist,
              )
              Icon(
                imageVector = Icons.Filled.Headphones,
                contentDescription = null,
                tint = SilverMist,
                modifier = Modifier.size(16.dp),
              )
            }
            Spacer(modifier = Modifier.height(14.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
              XplayPill(
                text = "Listen",
                filledWhite = true,
                onClick = {
                  artist.tracks.firstOrNull()?.let { first ->
                    onPlayTrack(first, artist.tracks)
                  }
                },
                leadingIcon = {
                  Icon(
                    imageVector = Icons.Filled.PlayArrow,
                    contentDescription = null,
                    tint = ObsidianBlack,
                    modifier = Modifier.size(18.dp),
                  )
                },
              )
              XplayPill(
                text = if (artist.isStarred) "Starred" else "Star Artist",
                selected = artist.isStarred,
                onClick = { onToggleStarArtist(artist) },
                leadingIcon = {
                  Icon(
                    imageVector = if (artist.isStarred) Icons.Filled.Star else Icons.Outlined.StarBorder,
                    contentDescription = null,
                    tint = if (artist.isStarred) AccentHeart else PureWhite,
                    modifier = Modifier.size(18.dp),
                  )
                },
              )
              XplayPill(
                text = "Shuffle",
                onClick = { onShufflePlay(artist.tracks) },
                leadingIcon = {
                  Icon(
                    imageVector = Icons.Filled.Shuffle,
                    contentDescription = null,
                    tint = PureWhite,
                    modifier = Modifier.size(16.dp),
                  )
                },
              )
            }
          }
        }
      }
    }

    if (state.isLoading) {
      item {
        Box(
          modifier = Modifier
            .fillMaxWidth()
            .height(180.dp),
          contentAlignment = Alignment.Center,
        ) {
          CircularProgressIndicator(color = PureWhite)
        }
      }
    } else if (artist != null) {
      // "New Release:" Horizontal Card matching reference UI
      artist.tracks.firstOrNull()?.let { newest ->
        item {
          Spacer(modifier = Modifier.height(8.dp))
          Text(
            text = "New release:",
            style = MaterialTheme.typography.titleLarge,
            color = PureWhite,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
          )
          XplaySurfaceCard(
            modifier = Modifier
              .fillMaxWidth()
              .padding(horizontal = 16.dp),
            shape = RoundedCornerShape(16.dp),
            onClick = { onPlayTrack(newest, artist.tracks) },
          ) {
            Row(
              modifier = Modifier.padding(12.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              TrackArtwork(
                artworkUrl = newest.artworkUrl,
                title = newest.title,
                size = 54.dp,
                cornerRadius = 10.dp,
              )
              Spacer(modifier = Modifier.width(12.dp))
              Column(modifier = Modifier.weight(1f)) {
                Text(
                  text = newest.title,
                  style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                  color = PureWhite,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
                Text(
                  text = newest.artist,
                  style = MaterialTheme.typography.bodySmall,
                  color = SilverMist,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
              }
              Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = null,
                tint = SilverMist,
              )
            }
          }
        }
      }

      item {
        Spacer(modifier = Modifier.height(16.dp))
        Text(
          text = "All tracks:",
          style = MaterialTheme.typography.titleLarge,
          color = PureWhite,
          modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
        )
      }

      items(artist.tracks, key = { "artist_track_${it.id}" }) { track ->
        TrackRowItem(
          track = track,
          isPlayingCurrent = track.id == currentTrackId,
          downloadProgress = downloadProgress[track.id],
          onPlayClick = { onPlayTrack(track, artist.tracks) },
          onToggleStar = { onToggleStarTrack(track) },
          onDownloadClick = { onDownloadTrack(track) },
          onDeleteDownloadClick = { onDeleteDownload(track) },
          modifier = Modifier.padding(horizontal = 8.dp),
        )
      }
    }
  }
}
