package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FontDownload
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.model.Artist
import com.example.model.PlayerStyle
import com.example.model.SurfaceStyle
import com.example.model.Track
import com.example.model.UserProfile
import com.example.ui.components.TrackRowItem
import com.example.ui.components.XplayLogoBadge
import com.example.ui.components.XplayPill
import com.example.ui.components.XplaySurfaceCard
import com.example.ui.theme.AccentDownloaded
import com.example.ui.theme.AccentHeart
import com.example.ui.theme.AppFontChoice
import com.example.ui.theme.CharcoalDeep
import com.example.ui.theme.CharcoalMid
import com.example.ui.theme.MutedAsh
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SilverMist
import com.example.ui.theme.SlateBorder
import com.example.ui.theme.SlateElevated

@Composable
fun ProfileScreen(
  profile: UserProfile,
  starredTracks: List<Track>,
  starredArtists: List<Artist>,
  offlineCount: Int,
  currentTrackId: String?,
  downloadProgress: Map<String, Float>,
  onUpdateDisplayName: (String) -> Unit,
  onUpdateAvatar: (Uri) -> Unit,
  onUpdateCover: (Uri) -> Unit,
  onSelectPlayerStyle: (PlayerStyle) -> Unit,
  onSelectSurfaceStyle: (SurfaceStyle) -> Unit,
  onSelectFont: (AppFontChoice) -> Unit,
  onToggleOfflineMode: (Boolean) -> Unit,
  onPlayTrack: (Track, List<Track>) -> Unit,
  onToggleStarTrack: (Track) -> Unit,
  onDownloadTrack: (Track) -> Unit,
  onDeleteDownload: (Track) -> Unit,
  onOpenArtist: (Artist) -> Unit,
  onToggleStarArtist: (Artist) -> Unit,
  bottomContentPadding: Dp,
) {
  var showRenameDialog by remember { mutableStateOf(false) }

  val avatarPicker = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.PickVisualMedia(),
    onResult = { uri -> uri?.let(onUpdateAvatar) },
  )
  val coverPicker = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.PickVisualMedia(),
    onResult = { uri -> uri?.let(onUpdateCover) },
  )

  if (showRenameDialog) {
    RenameProfileDialog(
      currentName = profile.displayName,
      onDismiss = { showRenameDialog = false },
      onConfirm = { newName ->
        onUpdateDisplayName(newName)
        showRenameDialog = false
      },
    )
  }

  LazyColumn(
    modifier = Modifier.fillMaxSize(),
    contentPadding = PaddingValues(bottom = bottomContentPadding),
    verticalArrangement = Arrangement.spacedBy(16.dp),
  ) {
    // Cover Photo Hero + Overlapping Avatar + Rename (Req #3)
    item {
      Column {
        Box(
          modifier = Modifier
            .fillMaxWidth()
            .height(216.dp)
            .background(
              Brush.linearGradient(
                listOf(Color(0xFF2D313B), Color(0xFF16181D), Color(0xFF0B0C0F))
              )
            ),
        ) {
          if (!profile.coverUri.isNullOrBlank()) {
            AsyncImage(
              model = profile.coverUri,
              contentDescription = "Profile cover photo",
              contentScale = ContentScale.Crop,
              modifier = Modifier.fillMaxSize(),
            )
          }
          Box(
            modifier = Modifier
              .fillMaxSize()
              .background(
                Brush.verticalGradient(
                  listOf(Color.Black.copy(alpha = 0.2f), Color(0xFF14161A).copy(alpha = 0.9f))
                )
              )
          )

          Row(
            modifier = Modifier
              .fillMaxWidth()
              .statusBarsPadding()
              .padding(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              XplayLogoBadge(size = 28.dp)
              Text("Profile", style = MaterialTheme.typography.titleMedium, color = PureWhite)
            }
            XplayPill(
              text = "Cover Photo",
              onClick = {
                coverPicker.launch(
                  PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                )
              },
              modifier = Modifier.testTag("change_cover_button"),
              leadingIcon = {
                Icon(
                  imageVector = Icons.Filled.PhotoLibrary,
                  contentDescription = null,
                  tint = PureWhite,
                  modifier = Modifier.size(16.dp),
                )
              },
            )
          }
        }

        // Avatar overlapping bottom of cover photo
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .offset(y = (-42).dp),
          verticalAlignment = Alignment.Bottom,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Box(
            modifier = Modifier
              .size(92.dp)
              .clickable {
                avatarPicker.launch(
                  PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                )
              }
              .testTag("change_avatar_button"),
          ) {
            Box(
              modifier = Modifier
                .fillMaxSize()
                .clip(CircleShape)
                .background(SlateElevated)
                .border(3.dp, Color(0xFF14161A), CircleShape),
              contentAlignment = Alignment.Center,
            ) {
              if (!profile.avatarUri.isNullOrBlank()) {
                AsyncImage(
                  model = profile.avatarUri,
                  contentDescription = "Profile picture",
                  contentScale = ContentScale.Crop,
                  modifier = Modifier.fillMaxSize(),
                )
              } else {
                Icon(
                  imageVector = Icons.Filled.Person,
                  contentDescription = "Default profile picture",
                  tint = SilverMist,
                  modifier = Modifier.size(42.dp),
                )
              }
            }
            Box(
              modifier = Modifier
                .align(Alignment.BottomEnd)
                .size(28.dp)
                .clip(CircleShape)
                .background(PureWhite)
                .border(2.dp, ObsidianBlack, CircleShape),
              contentAlignment = Alignment.Center,
            ) {
              Icon(
                imageVector = Icons.Filled.CameraAlt,
                contentDescription = "Edit avatar",
                tint = ObsidianBlack,
                modifier = Modifier.size(14.dp),
              )
            }
          }

          XplayPill(
            text = "Rename",
            onClick = { showRenameDialog = true },
            modifier = Modifier.testTag("rename_profile_button"),
            leadingIcon = {
              Icon(
                imageVector = Icons.Filled.Edit,
                contentDescription = null,
                tint = PureWhite,
                modifier = Modifier.size(15.dp),
              )
            },
          )
        }

        // User Display Name & Stats
        Column(
          modifier = Modifier
            .padding(horizontal = 16.dp)
            .offset(y = (-24).dp),
        ) {
          Text(
            text = profile.displayName,
            style = MaterialTheme.typography.headlineLarge,
            color = PureWhite,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
          Spacer(modifier = Modifier.height(4.dp))
          Text(
            text = "${starredTracks.size} Starred Songs • ${starredArtists.size} Starred Artists • $offlineCount Offline",
            style = MaterialTheme.typography.bodySmall,
            color = SilverMist,
          )
        }
      }
    }

    // Appearance & Player Studio (Player Style, Liquid Glass vs Gradient, Font Choice, Offline Mode)
    item {
      XplaySurfaceCard(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 16.dp),
      ) {
        Column(
          modifier = Modifier.padding(16.dp),
          verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
          // 1. Player Style: Apple Music vs Android M3
          Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              Icon(Icons.Filled.PlayCircle, contentDescription = null, tint = PureWhite, modifier = Modifier.size(18.dp))
              Text("Now Playing Style", style = MaterialTheme.typography.titleMedium, color = PureWhite)
            }
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              PlayerStyle.entries.forEach { style ->
                val selected = profile.playerStyle == style
                XplaySurfaceCard(
                  modifier = Modifier
                    .weight(1f)
                    .testTag("player_style_${style.id}"),
                  shape = RoundedCornerShape(14.dp),
                  onClick = { onSelectPlayerStyle(style) },
                ) {
                  Column(
                    modifier = Modifier
                      .fillMaxWidth()
                      .background(
                        if (selected) Color.White.copy(alpha = 0.16f) else Color.Transparent
                      )
                      .padding(12.dp),
                  ) {
                    Text(
                      text = style.label,
                      style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                      color = PureWhite,
                    )
                    Text(
                      text = style.description,
                      style = MaterialTheme.typography.bodySmall,
                      color = if (selected) PureWhite.copy(alpha = 0.8f) else SilverMist,
                      maxLines = 2,
                    )
                  }
                }
              }
            }
          }

          // 2. Surface Mode: Liquid Glass vs Black & Grey Gradient
          Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              Icon(Icons.Filled.Palette, contentDescription = null, tint = PureWhite, modifier = Modifier.size(18.dp))
              Text("Visual Surface Mode", style = MaterialTheme.typography.titleMedium, color = PureWhite)
            }
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              SurfaceStyle.entries.forEach { surface ->
                val selected = profile.surfaceStyle == surface
                XplaySurfaceCard(
                  modifier = Modifier
                    .weight(1f)
                    .testTag("surface_style_${surface.id}"),
                  shape = RoundedCornerShape(14.dp),
                  onClick = { onSelectSurfaceStyle(surface) },
                ) {
                  Column(
                    modifier = Modifier
                      .fillMaxWidth()
                      .background(
                        if (selected) Color.White.copy(alpha = 0.16f) else Color.Transparent
                      )
                      .padding(12.dp),
                  ) {
                    Text(
                      text = surface.label,
                      style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                      color = PureWhite,
                    )
                    Text(
                      text = surface.description,
                      style = MaterialTheme.typography.bodySmall,
                      color = if (selected) PureWhite.copy(alpha = 0.8f) else SilverMist,
                      maxLines = 2,
                    )
                  }
                }
              }
            }
          }

          // 3. App Font Selector (Req #11)
          Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              Icon(Icons.Filled.FontDownload, contentDescription = null, tint = PureWhite, modifier = Modifier.size(18.dp))
              Text("App Typography & Font", style = MaterialTheme.typography.titleMedium, color = PureWhite)
            }
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
              items(AppFontChoice.entries) { font ->
                val selected = profile.fontChoice == font
                XplaySurfaceCard(
                  shape = RoundedCornerShape(14.dp),
                  onClick = { onSelectFont(font) },
                  modifier = Modifier.testTag("font_choice_${font.id}"),
                ) {
                  Column(
                    modifier = Modifier
                      .background(if (selected) PureWhite else Color.Transparent)
                      .padding(horizontal = 14.dp, vertical = 10.dp),
                  ) {
                    Text(
                      text = font.displayName,
                      fontFamily = font.fontFamily,
                      fontWeight = FontWeight.Bold,
                      color = if (selected) ObsidianBlack else PureWhite,
                      style = MaterialTheme.typography.titleSmall,
                    )
                    Text(
                      text = font.subtitle,
                      fontFamily = font.fontFamily,
                      color = if (selected) ObsidianBlack.copy(alpha = 0.7f) else SilverMist,
                      style = MaterialTheme.typography.labelSmall,
                    )
                  }
                }
              }
            }
          }

          // 4. Offline Mode Switch
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(10.dp),
              modifier = Modifier.weight(1f),
            ) {
              Icon(
                imageVector = Icons.Filled.CloudOff,
                contentDescription = null,
                tint = if (profile.offlineMode) AccentDownloaded else PureWhite,
              )
              Column {
                Text("Offline Mode", style = MaterialTheme.typography.titleSmall, color = PureWhite)
                Text(
                  "Play only downloaded & local audio files",
                  style = MaterialTheme.typography.bodySmall,
                  color = SilverMist,
                )
              }
            }
            Switch(
              checked = profile.offlineMode,
              onCheckedChange = onToggleOfflineMode,
              colors = SwitchDefaults.colors(
                checkedThumbColor = ObsidianBlack,
                checkedTrackColor = PureWhite,
                uncheckedThumbColor = SilverMist,
                uncheckedTrackColor = SlateElevated,
              ),
              modifier = Modifier.testTag("profile_offline_switch"),
            )
          }
        }
      }
    }

    // Starred Artists Section (Req #8)
    item {
      Text(
        text = "Starred Artists:",
        style = MaterialTheme.typography.titleLarge,
        color = PureWhite,
        modifier = Modifier.padding(horizontal = 16.dp),
      )
    }

    if (starredArtists.isEmpty()) {
      item {
        XplaySurfaceCard(
          modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        ) {
          Text(
            text = "Star your favorite artists on Home or Artist pages and they will appear here.",
            style = MaterialTheme.typography.bodySmall,
            color = SilverMist,
            modifier = Modifier.padding(16.dp),
          )
        }
      }
    } else {
      item {
        LazyRow(
          contentPadding = PaddingValues(horizontal = 16.dp),
          horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          items(starredArtists, key = { "prof_art_${it.id}" }) { artist ->
            XplaySurfaceCard(
              modifier = Modifier.width(126.dp),
              shape = RoundedCornerShape(16.dp),
              onClick = { onOpenArtist(artist) },
            ) {
              Column(
                modifier = Modifier.padding(10.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
              ) {
                Box(modifier = Modifier.size(78.dp)) {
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
                      Text(artist.name.take(1), style = MaterialTheme.typography.titleLarge, color = PureWhite)
                    }
                  }
                  IconButton(
                    onClick = { onToggleStarArtist(artist) },
                    modifier = Modifier
                      .align(Alignment.BottomEnd)
                      .size(26.dp)
                      .clip(CircleShape)
                      .background(Color.Black.copy(alpha = 0.7f)),
                  ) {
                    Icon(
                      imageVector = Icons.Filled.Star,
                      contentDescription = "Unstar ${artist.name}",
                      tint = AccentHeart,
                      modifier = Modifier.size(14.dp),
                    )
                  }
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                  text = artist.name,
                  style = MaterialTheme.typography.titleSmall,
                  color = PureWhite,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
              }
            }
          }
        }
      }
    }

    // Starred Songs Section (Req #8)
    item {
      Text(
        text = "Starred Songs:",
        style = MaterialTheme.typography.titleLarge,
        color = PureWhite,
        modifier = Modifier.padding(horizontal = 16.dp),
      )
    }

    if (starredTracks.isEmpty()) {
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
            Icon(Icons.Filled.MusicNote, contentDescription = null, tint = SilverMist)
            Text(
              text = "Tap the star icon on any song while browsing or playing to save it to your Profile.",
              style = MaterialTheme.typography.bodySmall,
              color = SilverMist,
            )
          }
        }
      }
    } else {
      items(starredTracks, key = { "prof_song_${it.id}" }) { track ->
        TrackRowItem(
          track = track,
          isPlayingCurrent = track.id == currentTrackId,
          downloadProgress = downloadProgress[track.id],
          onPlayClick = { onPlayTrack(track, starredTracks) },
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

@Composable
private fun RenameProfileDialog(
  currentName: String,
  onDismiss: () -> Unit,
  onConfirm: (String) -> Unit,
) {
  var text by remember(currentName) { mutableStateOf(currentName) }

  AlertDialog(
    onDismissRequest = onDismiss,
    containerColor = CharcoalMid,
    titleContentColor = PureWhite,
    title = { Text("Rename Profile", style = MaterialTheme.typography.titleLarge) },
    text = {
      OutlinedTextField(
        value = text,
        onValueChange = { text = it },
        singleLine = true,
        label = { Text("Display Name", color = SilverMist) },
        colors = OutlinedTextFieldDefaults.colors(
          focusedTextColor = PureWhite,
          unfocusedTextColor = PureWhite,
          focusedBorderColor = PureWhite,
          unfocusedBorderColor = SlateBorder,
        ),
        modifier = Modifier
          .fillMaxWidth()
          .testTag("rename_profile_input"),
      )
    },
    confirmButton = {
      Button(
        onClick = { if (text.isNotBlank()) onConfirm(text.trim()) },
        colors = ButtonDefaults.buttonColors(containerColor = PureWhite, contentColor = ObsidianBlack),
        modifier = Modifier.testTag("rename_profile_confirm"),
      ) {
        Text("Save")
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) {
        Text("Cancel", color = SilverMist)
      }
    },
  )
}
