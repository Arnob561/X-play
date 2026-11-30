package com.example.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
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
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.model.SurfaceStyle
import com.example.model.Track
import com.example.ui.theme.AccentDownloaded
import com.example.ui.theme.AccentHeart
import com.example.ui.theme.AccentYouTube
import com.example.ui.theme.CharcoalDeep
import com.example.ui.theme.CharcoalMid
import com.example.ui.theme.LocalSurfaceStyle
import com.example.ui.theme.MutedAsh
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SilverMist
import com.example.ui.theme.SlateBorder
import com.example.ui.theme.SlateElevated
import com.example.ui.theme.XplayBrushes

@Composable
fun XplaySurfaceCard(
  modifier: Modifier = Modifier,
  shape: Shape = RoundedCornerShape(18.dp),
  onClick: (() -> Unit)? = null,
  content: @Composable BoxScope.() -> Unit,
) {
  val surfaceStyle = LocalSurfaceStyle.current
  val fillBrush = when (surfaceStyle) {
    SurfaceStyle.LIQUID_GLASS -> XplayBrushes.liquidGlassFill
    SurfaceStyle.GRADIENT_DARK -> XplayBrushes.cardGradient
  }
  val borderBrush = when (surfaceStyle) {
    SurfaceStyle.LIQUID_GLASS -> XplayBrushes.liquidGlassBorder
    SurfaceStyle.GRADIENT_DARK -> Brush.linearGradient(listOf(SlateBorder, Color(0xFF1F2229)))
  }

  val baseMod = modifier
    .clip(shape)
    .background(fillBrush)
    .border(width = 1.dp, brush = borderBrush, shape = shape)
  val clickableMod = if (onClick != null) baseMod.clickable(onClick = onClick) else baseMod

  Box(modifier = clickableMod, content = content)
}

@Composable
fun XplayPill(
  text: String,
  selected: Boolean = false,
  filledWhite: Boolean = false,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
  leadingIcon: (@Composable () -> Unit)? = null,
) {
  val surfaceStyle = LocalSurfaceStyle.current
  val containerColor = when {
    filledWhite -> PureWhite
    selected -> Color.White.copy(alpha = 0.22f)
    surfaceStyle == SurfaceStyle.LIQUID_GLASS -> Color.White.copy(alpha = 0.09f)
    else -> SlateElevated
  }
  val textColor = if (filledWhite) ObsidianBlack else PureWhite
  val border = when {
    filledWhite -> null
    selected -> BorderStroke(1.dp, Color.White.copy(alpha = 0.45f))
    surfaceStyle == SurfaceStyle.LIQUID_GLASS -> BorderStroke(1.dp, Color.White.copy(alpha = 0.2f))
    else -> BorderStroke(1.dp, SlateBorder)
  }

  Surface(
    onClick = onClick,
    shape = CircleShape,
    color = containerColor,
    border = border,
    modifier = modifier.height(38.dp),
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 16.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
      if (leadingIcon != null) leadingIcon()
      Text(
        text = text,
        style = MaterialTheme.typography.labelLarge,
        color = textColor,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
    }
  }
}

@Composable
fun XplayLogoBadge(
  size: Dp = 32.dp,
  modifier: Modifier = Modifier,
) {
  Box(
    modifier = modifier
      .size(size)
      .clip(RoundedCornerShape(10.dp))
      .background(
        Brush.linearGradient(listOf(Color(0xFF282A30), Color(0xFF0E0F12)))
      )
      .border(1.dp, Color.White.copy(alpha = 0.2f), RoundedCornerShape(10.dp)),
    contentAlignment = Alignment.Center,
  ) {
    Image(
      painter = painterResource(id = R.drawable.xplay_logo_mark),
      contentDescription = "Xplay logo",
      modifier = Modifier
        .size(size * 0.72f),
      contentScale = ContentScale.Fit,
    )
  }
}

@Composable
fun TrackArtwork(
  artworkUrl: String,
  title: String,
  size: Dp = 52.dp,
  cornerRadius: Dp = 10.dp,
  modifier: Modifier = Modifier,
) {
  Box(
    modifier = modifier
      .size(size)
      .clip(RoundedCornerShape(cornerRadius))
      .background(
        Brush.linearGradient(listOf(SlateElevated, CharcoalDeep))
      ),
    contentAlignment = Alignment.Center,
  ) {
    Icon(
      imageVector = Icons.Filled.MusicNote,
      contentDescription = null,
      tint = SilverMist.copy(alpha = 0.55f),
      modifier = Modifier.size(size * 0.45f),
    )
    if (artworkUrl.isNotBlank()) {
      AsyncImage(
        model = artworkUrl,
        contentDescription = "$title artwork",
        contentScale = ContentScale.Crop,
        modifier = Modifier.fillMaxSize(),
      )
    }
  }
}

@Composable
fun TrackRowItem(
  track: Track,
  rank: Int? = null,
  isPlayingCurrent: Boolean = false,
  downloadProgress: Float? = null,
  onPlayClick: () -> Unit,
  onToggleStar: () -> Unit,
  onDownloadClick: () -> Unit,
  onDeleteDownloadClick: () -> Unit = {},
  onArtistClick: (() -> Unit)? = null,
  modifier: Modifier = Modifier,
) {
  var menuExpanded by remember { mutableStateOf(false) }

  Row(
    modifier = modifier
      .fillMaxWidth()
      .clip(RoundedCornerShape(14.dp))
      .clickable(onClick = onPlayClick)
      .padding(horizontal = 10.dp, vertical = 8.dp),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    if (rank != null) {
      Text(
        text = rank.toString(),
        style = MaterialTheme.typography.titleMedium,
        color = if (isPlayingCurrent) PureWhite else SilverMist,
        modifier = Modifier.width(24.dp),
      )
    }

    Box(contentAlignment = Alignment.Center) {
      TrackArtwork(
        artworkUrl = track.artworkUrl,
        title = track.title,
        size = 52.dp,
        cornerRadius = 10.dp,
      )
      if (isPlayingCurrent) {
        Box(
          modifier = Modifier
            .size(52.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(Color.Black.copy(alpha = 0.52f)),
          contentAlignment = Alignment.Center,
        ) {
          Icon(
            imageVector = Icons.Filled.GraphicEq,
            contentDescription = "Now playing",
            tint = PureWhite,
            modifier = Modifier.size(22.dp),
          )
        }
      }
    }

    Spacer(modifier = Modifier.width(12.dp))

    Column(modifier = Modifier.weight(1f)) {
      Text(
        text = track.title,
        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
        color = if (isPlayingCurrent) PureWhite else PureWhite.copy(alpha = 0.94f),
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
      Spacer(modifier = Modifier.height(2.dp))
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        if (track.isDownloaded) {
          Icon(
            imageVector = Icons.Filled.CheckCircle,
            contentDescription = "Downloaded",
            tint = AccentDownloaded,
            modifier = Modifier.size(13.dp),
          )
        }
        val subtitle = buildString {
          append(track.artist)
          if (track.durationMs > 0L) {
            append(" • ")
            append(formatDuration(track.durationMs))
          }
        }
        Text(
          text = subtitle,
          style = MaterialTheme.typography.bodySmall,
          color = SilverMist,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }
    }

    IconButton(
      onClick = onToggleStar,
      modifier = Modifier.size(40.dp),
    ) {
      Icon(
        imageVector = if (track.isStarred) Icons.Filled.Star else Icons.Outlined.StarBorder,
        contentDescription = if (track.isStarred) "Remove star" else "Star song",
        tint = if (track.isStarred) AccentHeart else SilverMist,
        modifier = Modifier.size(20.dp),
      )
    }

    if (downloadProgress != null) {
      Box(
        modifier = Modifier.size(40.dp),
        contentAlignment = Alignment.Center,
      ) {
        val animProg by animateFloatAsState(targetValue = downloadProgress, label = "dl_prog")
        CircularProgressIndicator(
          progress = { animProg },
          modifier = Modifier.size(20.dp),
          color = PureWhite,
          strokeWidth = 2.dp,
        )
      }
    } else {
      Box {
        IconButton(
          onClick = { menuExpanded = true },
          modifier = Modifier.size(40.dp),
        ) {
          Icon(
            imageVector = Icons.Filled.MoreHoriz,
            contentDescription = "Track options",
            tint = SilverMist,
            modifier = Modifier.size(20.dp),
          )
        }
        DropdownMenu(
          expanded = menuExpanded,
          onDismissRequest = { menuExpanded = false },
          containerColor = CharcoalMid,
        ) {
          DropdownMenuItem(
            text = { Text("Play Full Track", color = PureWhite) },
            leadingIcon = { Icon(Icons.Filled.PlayArrow, null, tint = PureWhite) },
            onClick = {
              menuExpanded = false
              onPlayClick()
            },
          )
          DropdownMenuItem(
            text = {
              Text(
                if (track.isStarred) "Unstar Song" else "Star Song",
                color = PureWhite,
              )
            },
            leadingIcon = {
              Icon(
                if (track.isStarred) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                null,
                tint = AccentHeart,
              )
            },
            onClick = {
              menuExpanded = false
              onToggleStar()
            },
          )
          if (!track.isLocalImport) {
            if (track.isDownloaded) {
              DropdownMenuItem(
                text = { Text("Remove Download", color = PureWhite) },
                leadingIcon = { Icon(Icons.Filled.DeleteOutline, null, tint = SilverMist) },
                onClick = {
                  menuExpanded = false
                  onDeleteDownloadClick()
                },
              )
            } else {
              DropdownMenuItem(
                text = { Text("Download Offline", color = PureWhite) },
                leadingIcon = { Icon(Icons.Filled.Download, null, tint = AccentDownloaded) },
                onClick = {
                  menuExpanded = false
                  onDownloadClick()
                },
              )
            }
          }
          if (onArtistClick != null && track.artist.isNotBlank() && !track.isLocalImport) {
            DropdownMenuItem(
              text = { Text("View Artist", color = PureWhite) },
              leadingIcon = { Icon(Icons.Filled.Person, null, tint = SilverMist) },
              onClick = {
                menuExpanded = false
                onArtistClick()
              },
            )
          }
        }
      }
    }
  }
}

@Composable
fun YouTubeUrlDialog(
  onDismiss: () -> Unit,
  onConfirmUrl: (String) -> Unit,
) {
  var urlText by remember { mutableStateOf("") }

  AlertDialog(
    onDismissRequest = onDismiss,
    containerColor = CharcoalMid,
    titleContentColor = PureWhite,
    textContentColor = SilverMist,
    title = {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Box(
          modifier = Modifier
            .size(10.dp)
            .clip(CircleShape)
            .background(AccentYouTube),
        )
        Text("Play from YouTube URL", style = MaterialTheme.typography.titleLarge)
      }
    },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(
          "Paste any YouTube or YouTube Music link to stream the full song audio, view live lyrics, and download it offline.",
          style = MaterialTheme.typography.bodyMedium,
          color = SilverMist,
        )
        OutlinedTextField(
          value = urlText,
          onValueChange = { urlText = it },
          placeholder = { Text("https://youtu.be/... or youtube.com/watch?v=...", color = MutedAsh) },
          singleLine = true,
          colors = OutlinedTextFieldDefaults.colors(
            focusedTextColor = PureWhite,
            unfocusedTextColor = PureWhite,
            focusedBorderColor = PureWhite,
            unfocusedBorderColor = SlateBorder,
          ),
          modifier = Modifier
            .fillMaxWidth()
            .testTag("youtube_url_input"),
        )
      }
    },
    confirmButton = {
      Button(
        onClick = {
          if (urlText.isNotBlank()) {
            onConfirmUrl(urlText.trim())
            onDismiss()
          }
        },
        colors = ButtonDefaults.buttonColors(
          containerColor = PureWhite,
          contentColor = ObsidianBlack,
        ),
        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 10.dp),
        modifier = Modifier.testTag("youtube_play_confirm_button"),
      ) {
        Text("Stream Full Audio")
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) {
        Text("Cancel", color = SilverMist)
      }
    },
  )
}

fun formatDuration(ms: Long): String {
  val totalSeconds = (ms / 1000L).coerceAtLeast(0L)
  val hours = totalSeconds / 3600L
  val minutes = (totalSeconds % 3600L) / 60L
  val seconds = totalSeconds % 60L
  return if (hours > 0L) {
    String.format("%d:%02d:%02d", hours, minutes, seconds)
  } else {
    String.format("%d:%02d", minutes, seconds)
  }
}
