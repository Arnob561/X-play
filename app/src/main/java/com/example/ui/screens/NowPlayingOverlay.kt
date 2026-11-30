package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.QueueMusic
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Lyrics
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.RepeatOne
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.model.LyricsState
import com.example.model.PlaybackUiState
import com.example.model.PlayerStyle
import com.example.model.RepeatModeChoice
import com.example.model.SurfaceStyle
import com.example.model.Track
import com.example.ui.components.TrackArtwork
import com.example.ui.components.TrackRowItem
import com.example.ui.components.XplayPill
import com.example.ui.components.XplaySurfaceCard
import com.example.ui.components.formatDuration
import com.example.ui.theme.AccentAndroidM3
import com.example.ui.theme.AccentDownloaded
import com.example.ui.theme.AccentHeart
import com.example.ui.theme.LocalSurfaceStyle
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SilverMist
import com.example.ui.theme.SlateElevated

@Composable
fun MiniPlayerBar(
  playbackState: PlaybackUiState,
  onExpand: () -> Unit,
  onTogglePlayPause: () -> Unit,
  onToggleStar: (Track) -> Unit,
  modifier: Modifier = Modifier,
) {
  val track = playbackState.currentTrack ?: return
  val progress = if (playbackState.durationMs > 0L) {
    (playbackState.currentPositionMs.toFloat() / playbackState.durationMs.toFloat()).coerceIn(0f, 1f)
  } else 0f

  XplaySurfaceCard(
    modifier = modifier
      .fillMaxWidth()
      .padding(horizontal = 12.dp)
      .testTag("mini_player_bar"),
    shape = RoundedCornerShape(18.dp),
    onClick = onExpand,
  ) {
    Column {
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        TrackArtwork(
          artworkUrl = track.artworkUrl,
          title = track.title,
          size = 44.dp,
          cornerRadius = 10.dp,
        )
        Spacer(modifier = Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = track.title,
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
            color = PureWhite,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
          Text(
            text = track.artist,
            style = MaterialTheme.typography.bodySmall,
            color = SilverMist,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }
        IconButton(
          onClick = { onToggleStar(track) },
          modifier = Modifier.size(40.dp),
        ) {
          Icon(
            imageVector = if (track.isStarred) Icons.Filled.Star else Icons.Outlined.StarBorder,
            contentDescription = "Star current track",
            tint = if (track.isStarred) AccentHeart else SilverMist,
            modifier = Modifier.size(20.dp),
          )
        }
        IconButton(
          onClick = onTogglePlayPause,
          modifier = Modifier
            .size(42.dp)
            .testTag("mini_player_play_pause"),
        ) {
          if (playbackState.isBuffering) {
            CircularProgressIndicator(
              modifier = Modifier.size(20.dp),
              color = PureWhite,
              strokeWidth = 2.dp,
            )
          } else {
            Icon(
              imageVector = if (playbackState.isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
              contentDescription = if (playbackState.isPlaying) "Pause" else "Play",
              tint = PureWhite,
              modifier = Modifier.size(26.dp),
            )
          }
        }
      }
      LinearProgressIndicator(
        progress = { progress },
        modifier = Modifier
          .fillMaxWidth()
          .height(2.5.dp),
        color = PureWhite.copy(alpha = 0.85f),
        trackColor = Color.White.copy(alpha = 0.12f),
      )
    }
  }
}

private enum class PlayerPanelMode {
  ARTWORK,
  LYRICS,
  QUEUE,
}

@Composable
fun FullScreenPlayer(
  playbackState: PlaybackUiState,
  lyricsState: LyricsState,
  playerStyle: PlayerStyle,
  downloadProgress: Map<String, Float>,
  onCollapse: () -> Unit,
  onTogglePlayPause: () -> Unit,
  onSeekTo: (Long) -> Unit,
  onSkipNext: () -> Unit,
  onSkipPrevious: () -> Unit,
  onToggleShuffle: () -> Unit,
  onCycleRepeat: () -> Unit,
  onToggleStar: (Track) -> Unit,
  onDownloadTrack: (Track) -> Unit,
  onSwitchPlayerStyle: (PlayerStyle) -> Unit,
  onPlayQueueTrack: (Track) -> Unit,
) {
  BackHandler(onBack = onCollapse)

  val track = playbackState.currentTrack ?: return
  var panelMode by remember { mutableStateOf(PlayerPanelMode.ARTWORK) }
  val surfaceStyle = LocalSurfaceStyle.current
  val dlProg = downloadProgress[track.id]

  // Background gradient responds to SurfaceStyle & PlayerStyle
  val backgroundBrush = when {
    playerStyle == PlayerStyle.APPLE_MUSIC && surfaceStyle == SurfaceStyle.LIQUID_GLASS ->
      Brush.verticalGradient(listOf(Color(0xFF2E323D), Color(0xFF17191F), Color(0xFF0A0B0D)))
    playerStyle == PlayerStyle.ANDROID_M3 ->
      Brush.verticalGradient(listOf(Color(0xFF1F242D), Color(0xFF121418), Color(0xFF08090B)))
    else ->
      Brush.verticalGradient(listOf(Color(0xFF252830), Color(0xFF131418), Color(0xFF07080A)))
  }

  Box(
    modifier = Modifier
      .fillMaxSize()
      .background(backgroundBrush)
      .statusBarsPadding()
      .navigationBarsPadding(),
  ) {
    // Subtle blurred background artwork glow when artwork exists
    if (track.artworkUrl.isNotBlank() && playerStyle == PlayerStyle.APPLE_MUSIC) {
      AsyncImage(
        model = track.artworkUrl,
        contentDescription = null,
        contentScale = ContentScale.Crop,
        alpha = 0.16f,
        modifier = Modifier.fillMaxSize(),
      )
      Box(
        modifier = Modifier
          .fillMaxSize()
          .background(
            Brush.verticalGradient(
              listOf(
                Color.Black.copy(alpha = 0.45f),
                Color(0xFF121316).copy(alpha = 0.85f),
                Color(0xFF08090B).copy(alpha = 0.96f),
              )
            )
          )
      )
    }

    Column(
      modifier = Modifier
        .fillMaxSize()
        .padding(horizontal = 20.dp, vertical = 10.dp),
    ) {
      // Top Bar: Collapse + Style Switcher + Download
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        IconButton(
          onClick = onCollapse,
          modifier = Modifier
            .size(44.dp)
            .testTag("player_collapse_button"),
        ) {
          Icon(
            imageVector = Icons.Filled.KeyboardArrowDown,
            contentDescription = "Minimize player",
            tint = PureWhite,
            modifier = Modifier.size(30.dp),
          )
        }

        // Quick toggle between Apple Music & Android M3 style right inside the player!
        XplayPill(
          text = if (playerStyle == PlayerStyle.APPLE_MUSIC) "Apple Music Style" else "Android M3 Style",
          onClick = {
            val next = if (playerStyle == PlayerStyle.APPLE_MUSIC) PlayerStyle.ANDROID_M3 else PlayerStyle.APPLE_MUSIC
            onSwitchPlayerStyle(next)
          },
          modifier = Modifier.testTag("player_style_switch_pill"),
        )

        if (dlProg != null) {
          Box(modifier = Modifier.size(44.dp), contentAlignment = Alignment.Center) {
            CircularProgressIndicator(
              progress = { dlProg },
              modifier = Modifier.size(22.dp),
              color = PureWhite,
              strokeWidth = 2.dp,
            )
          }
        } else {
          IconButton(
            onClick = { if (!track.isDownloaded) onDownloadTrack(track) },
            modifier = Modifier
              .size(44.dp)
              .testTag("player_download_button"),
          ) {
            Icon(
              imageVector = if (track.isDownloaded) Icons.Filled.CheckCircle else Icons.Filled.Download,
              contentDescription = if (track.isDownloaded) "Downloaded" else "Download song",
              tint = if (track.isDownloaded) AccentDownloaded else PureWhite,
            )
          }
        }
      }

      Spacer(modifier = Modifier.height(8.dp))

      // Middle Area: Artwork OR Live Synced Lyrics OR Queue
      Box(
        modifier = Modifier
          .weight(1f)
          .fillMaxWidth(),
        contentAlignment = Alignment.Center,
      ) {
        AnimatedContent(targetState = panelMode, label = "player_panel") { mode ->
          when (mode) {
            PlayerPanelMode.ARTWORK -> {
              if (playerStyle == PlayerStyle.APPLE_MUSIC) {
                AppleMusicArtworkHero(
                  track = track,
                  isPlaying = playbackState.isPlaying,
                )
              } else {
                AndroidM3ArtworkHero(track = track)
              }
            }
            PlayerPanelMode.LYRICS -> {
              LiveLyricsPanel(
                lyricsState = lyricsState,
                currentPositionMs = playbackState.currentPositionMs,
                isAppleStyle = playerStyle == PlayerStyle.APPLE_MUSIC,
                onSeekTo = onSeekTo,
              )
            }
            PlayerPanelMode.QUEUE -> {
              QueuePanel(
                queue = playbackState.queue,
                currentTrackId = track.id,
                onPlayTrack = onPlayQueueTrack,
              )
            }
          }
        }
      }

      Spacer(modifier = Modifier.height(12.dp))

      // Track Info + Star Button
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = track.title,
            style = MaterialTheme.typography.headlineMedium,
            color = PureWhite,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
          Spacer(modifier = Modifier.height(2.dp))
          Text(
            text = "${track.artist} • ${track.sourceLabel}",
            style = MaterialTheme.typography.bodyMedium,
            color = SilverMist,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }
        IconButton(
          onClick = { onToggleStar(track) },
          modifier = Modifier
            .size(48.dp)
            .testTag("player_star_button"),
        ) {
          Icon(
            imageVector = if (track.isStarred) Icons.Filled.Star else Icons.Outlined.StarBorder,
            contentDescription = if (track.isStarred) "Unstar" else "Star song",
            tint = if (track.isStarred) AccentHeart else PureWhite,
            modifier = Modifier.size(28.dp),
          )
        }
      }

      // Interactive Scrubber (Full Duration - Never 30s Preview!)
      TrackScrubber(
        currentMs = playbackState.currentPositionMs,
        durationMs = playbackState.durationMs.coerceAtLeast(track.durationMs),
        isAndroidStyle = playerStyle == PlayerStyle.ANDROID_M3,
        onSeekTo = onSeekTo,
      )

      Spacer(modifier = Modifier.height(6.dp))

      // Transport Controls (Apple Music vs Android M3 styles!)
      if (playerStyle == PlayerStyle.APPLE_MUSIC) {
        AppleMusicTransportControls(
          isPlaying = playbackState.isPlaying,
          isBuffering = playbackState.isBuffering,
          shuffleEnabled = playbackState.shuffleEnabled,
          repeatMode = playbackState.repeatMode,
          onTogglePlayPause = onTogglePlayPause,
          onSkipPrevious = onSkipPrevious,
          onSkipNext = onSkipNext,
          onToggleShuffle = onToggleShuffle,
          onCycleRepeat = onCycleRepeat,
        )
      } else {
        AndroidM3TransportControls(
          isPlaying = playbackState.isPlaying,
          isBuffering = playbackState.isBuffering,
          shuffleEnabled = playbackState.shuffleEnabled,
          repeatMode = playbackState.repeatMode,
          onTogglePlayPause = onTogglePlayPause,
          onSkipPrevious = onSkipPrevious,
          onSkipNext = onSkipNext,
          onToggleShuffle = onToggleShuffle,
          onCycleRepeat = onCycleRepeat,
        )
      }

      Spacer(modifier = Modifier.height(14.dp))

      // Bottom Toggle Pills: Artwork / Live Lyrics / Queue
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceEvenly,
      ) {
        XplayPill(
          text = if (panelMode == PlayerPanelMode.LYRICS) "Hide Lyrics" else "Live Lyrics",
          selected = panelMode == PlayerPanelMode.LYRICS,
          filledWhite = panelMode == PlayerPanelMode.LYRICS,
          onClick = {
            panelMode = if (panelMode == PlayerPanelMode.LYRICS) PlayerPanelMode.ARTWORK else PlayerPanelMode.LYRICS
          },
          modifier = Modifier.testTag("player_lyrics_toggle"),
          leadingIcon = {
            Icon(
              imageVector = Icons.Filled.Lyrics,
              contentDescription = null,
              tint = if (panelMode == PlayerPanelMode.LYRICS) ObsidianBlack else PureWhite,
              modifier = Modifier.size(16.dp),
            )
          },
        )

        XplayPill(
          text = "Queue (${playbackState.queue.size})",
          selected = panelMode == PlayerPanelMode.QUEUE,
          filledWhite = panelMode == PlayerPanelMode.QUEUE,
          onClick = {
            panelMode = if (panelMode == PlayerPanelMode.QUEUE) PlayerPanelMode.ARTWORK else PlayerPanelMode.QUEUE
          },
          modifier = Modifier.testTag("player_queue_toggle"),
          leadingIcon = {
            Icon(
              imageVector = Icons.AutoMirrored.Filled.QueueMusic,
              contentDescription = null,
              tint = if (panelMode == PlayerPanelMode.QUEUE) ObsidianBlack else PureWhite,
              modifier = Modifier.size(16.dp),
            )
          },
        )
      }
    }
  }
}

@Composable
private fun AppleMusicArtworkHero(
  track: Track,
  isPlaying: Boolean,
) {
  val artScale by animateFloatAsState(
    targetValue = if (isPlaying) 1f else 0.90f,
    animationSpec = spring(dampingRatio = 0.72f, stiffness = 260f),
    label = "apple_art_scale",
  )

  Box(
    modifier = Modifier
      .fillMaxWidth(0.86f)
      .aspectRatio(1f)
      .scale(artScale)
      .clip(RoundedCornerShape(22.dp))
      .border(1.dp, Color.White.copy(alpha = 0.2f), RoundedCornerShape(22.dp)),
    contentAlignment = Alignment.Center,
  ) {
    TrackArtwork(
      artworkUrl = track.artworkUrl,
      title = track.title,
      size = 340.dp,
      cornerRadius = 22.dp,
      modifier = Modifier.fillMaxSize(),
    )
  }
}

@Composable
private fun AndroidM3ArtworkHero(track: Track) {
  XplaySurfaceCard(
    modifier = Modifier
      .fillMaxWidth(0.88f)
      .aspectRatio(1f),
    shape = RoundedCornerShape(28.dp),
  ) {
    Box(
      modifier = Modifier
        .fillMaxSize()
        .padding(12.dp)
        .clip(RoundedCornerShape(20.dp)),
    ) {
      TrackArtwork(
        artworkUrl = track.artworkUrl,
        title = track.title,
        size = 340.dp,
        cornerRadius = 20.dp,
        modifier = Modifier.fillMaxSize(),
      )
      Box(
        modifier = Modifier
          .align(Alignment.TopStart)
          .padding(10.dp)
          .clip(CircleShape)
          .background(Color.Black.copy(alpha = 0.6f))
          .padding(horizontal = 10.dp, vertical = 4.dp),
      ) {
        Text(
          text = track.sourceLabel,
          style = MaterialTheme.typography.labelSmall,
          color = AccentAndroidM3,
        )
      }
    }
  }
}

@Composable
private fun TrackScrubber(
  currentMs: Long,
  durationMs: Long,
  isAndroidStyle: Boolean,
  onSeekTo: (Long) -> Unit,
) {
  var isDragging by remember { mutableStateOf(false) }
  var dragPos by remember { mutableFloatStateOf(0f) }

  val safeDuration = durationMs.coerceAtLeast(1L)
  val currentFraction = if (isDragging) {
    dragPos
  } else {
    (currentMs.toFloat() / safeDuration.toFloat()).coerceIn(0f, 1f)
  }

  Column(modifier = Modifier.fillMaxWidth()) {
    Slider(
      value = currentFraction,
      onValueChange = {
        isDragging = true
        dragPos = it
      },
      onValueChangeFinished = {
        onSeekTo((dragPos * safeDuration).toLong())
        isDragging = false
      },
      colors = SliderDefaults.colors(
        thumbColor = if (isAndroidStyle) AccentAndroidM3 else PureWhite,
        activeTrackColor = if (isAndroidStyle) AccentAndroidM3 else PureWhite,
        inactiveTrackColor = Color.White.copy(alpha = 0.2f),
      ),
    )
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 4.dp),
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      val shownCurrent = if (isDragging) (dragPos * safeDuration).toLong() else currentMs
      Text(
        text = formatDuration(shownCurrent),
        style = MaterialTheme.typography.labelSmall,
        color = SilverMist,
      )
      Text(
        text = formatDuration(durationMs),
        style = MaterialTheme.typography.labelSmall,
        color = SilverMist,
      )
    }
  }
}

@Composable
private fun AppleMusicTransportControls(
  isPlaying: Boolean,
  isBuffering: Boolean,
  shuffleEnabled: Boolean,
  repeatMode: RepeatModeChoice,
  onTogglePlayPause: () -> Unit,
  onSkipPrevious: () -> Unit,
  onSkipNext: () -> Unit,
  onToggleShuffle: () -> Unit,
  onCycleRepeat: () -> Unit,
) {
  Row(
    modifier = Modifier.fillMaxWidth(),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.SpaceEvenly,
  ) {
    IconButton(onClick = onToggleShuffle, modifier = Modifier.size(48.dp)) {
      Icon(
        imageVector = Icons.Filled.Shuffle,
        contentDescription = "Shuffle",
        tint = if (shuffleEnabled) PureWhite else SilverMist.copy(alpha = 0.55f),
        modifier = Modifier.size(22.dp),
      )
    }
    IconButton(onClick = onSkipPrevious, modifier = Modifier.size(56.dp)) {
      Icon(
        imageVector = Icons.Filled.SkipPrevious,
        contentDescription = "Previous",
        tint = PureWhite,
        modifier = Modifier.size(38.dp),
      )
    }
    IconButton(
      onClick = onTogglePlayPause,
      modifier = Modifier
        .size(72.dp)
        .testTag("full_player_play_pause"),
    ) {
      if (isBuffering) {
        CircularProgressIndicator(color = PureWhite, modifier = Modifier.size(32.dp))
      } else {
        Icon(
          imageVector = if (isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
          contentDescription = if (isPlaying) "Pause" else "Play",
          tint = PureWhite,
          modifier = Modifier.size(48.dp),
        )
      }
    }
    IconButton(onClick = onSkipNext, modifier = Modifier.size(56.dp)) {
      Icon(
        imageVector = Icons.Filled.SkipNext,
        contentDescription = "Next",
        tint = PureWhite,
        modifier = Modifier.size(38.dp),
      )
    }
    IconButton(onClick = onCycleRepeat, modifier = Modifier.size(48.dp)) {
      Icon(
        imageVector = if (repeatMode == RepeatModeChoice.ONE) Icons.Filled.RepeatOne else Icons.Filled.Repeat,
        contentDescription = "Repeat",
        tint = if (repeatMode != RepeatModeChoice.OFF) PureWhite else SilverMist.copy(alpha = 0.55f),
        modifier = Modifier.size(22.dp),
      )
    }
  }
}

@Composable
private fun AndroidM3TransportControls(
  isPlaying: Boolean,
  isBuffering: Boolean,
  shuffleEnabled: Boolean,
  repeatMode: RepeatModeChoice,
  onTogglePlayPause: () -> Unit,
  onSkipPrevious: () -> Unit,
  onSkipNext: () -> Unit,
  onToggleShuffle: () -> Unit,
  onCycleRepeat: () -> Unit,
) {
  val fabCorner by animateDpAsState(
    targetValue = if (isPlaying) 22.dp else 36.dp,
    label = "m3_fab_corner",
  )

  Row(
    modifier = Modifier.fillMaxWidth(),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.SpaceEvenly,
  ) {
    IconButton(onClick = onToggleShuffle, modifier = Modifier.size(48.dp)) {
      Icon(
        imageVector = Icons.Filled.Shuffle,
        contentDescription = "Shuffle",
        tint = if (shuffleEnabled) AccentAndroidM3 else SilverMist,
      )
    }
    Box(
      modifier = Modifier
        .size(52.dp)
        .clip(CircleShape)
        .background(SlateElevated)
        .clickable(onClick = onSkipPrevious),
      contentAlignment = Alignment.Center,
    ) {
      Icon(Icons.Filled.SkipPrevious, contentDescription = "Previous", tint = PureWhite, modifier = Modifier.size(28.dp))
    }
    Box(
      modifier = Modifier
        .size(72.dp)
        .clip(RoundedCornerShape(fabCorner))
        .background(PureWhite)
        .clickable(onClick = onTogglePlayPause)
        .testTag("full_player_play_pause"),
      contentAlignment = Alignment.Center,
    ) {
      if (isBuffering) {
        CircularProgressIndicator(color = ObsidianBlack, modifier = Modifier.size(28.dp))
      } else {
        Icon(
          imageVector = if (isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
          contentDescription = if (isPlaying) "Pause" else "Play",
          tint = ObsidianBlack,
          modifier = Modifier.size(34.dp),
        )
      }
    }
    Box(
      modifier = Modifier
        .size(52.dp)
        .clip(CircleShape)
        .background(SlateElevated)
        .clickable(onClick = onSkipNext),
      contentAlignment = Alignment.Center,
    ) {
      Icon(Icons.Filled.SkipNext, contentDescription = "Next", tint = PureWhite, modifier = Modifier.size(28.dp))
    }
    IconButton(onClick = onCycleRepeat, modifier = Modifier.size(48.dp)) {
      Icon(
        imageVector = if (repeatMode == RepeatModeChoice.ONE) Icons.Filled.RepeatOne else Icons.Filled.Repeat,
        contentDescription = "Repeat",
        tint = if (repeatMode != RepeatModeChoice.OFF) AccentAndroidM3 else SilverMist,
      )
    }
  }
}

@Composable
private fun LiveLyricsPanel(
  lyricsState: LyricsState,
  currentPositionMs: Long,
  isAppleStyle: Boolean,
  onSeekTo: (Long) -> Unit,
) {
  val listState = rememberLazyListState()

  val activeIndex = remember(lyricsState.lines, currentPositionMs) {
    if (lyricsState.lines.isEmpty()) -1
    else {
      var idx = 0
      for (i in lyricsState.lines.indices) {
        if (lyricsState.lines[i].timeMs <= currentPositionMs + 250L) {
          idx = i
        } else break
      }
      idx
    }
  }

  LaunchedEffect(activeIndex) {
    if (activeIndex >= 0 && lyricsState.lines.isNotEmpty()) {
      runCatching {
        listState.animateScrollToItem((activeIndex - 2).coerceAtLeast(0))
      }
    }
  }

  XplaySurfaceCard(
    modifier = Modifier.fillMaxSize(),
    shape = RoundedCornerShape(24.dp),
  ) {
    when {
      lyricsState.isLoading -> {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
          Column(horizontalAlignment = Alignment.CenterHorizontally) {
            CircularProgressIndicator(color = PureWhite)
            Spacer(modifier = Modifier.height(10.dp))
            Text("Fetching live lyrics...", style = MaterialTheme.typography.bodyMedium, color = SilverMist)
          }
        }
      }
      lyricsState.lines.isEmpty() -> {
        Box(
          modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
          contentAlignment = Alignment.Center,
        ) {
          Text(
            text = lyricsState.error ?: "Lyrics not available for this track.",
            style = MaterialTheme.typography.bodyLarge,
            color = SilverMist,
            textAlign = TextAlign.Center,
          )
        }
      }
      else -> {
        Column(modifier = Modifier.fillMaxSize()) {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .padding(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text(
              text = if (lyricsState.isSynced) "LIVE SYNCED LYRICS" else "LYRICS",
              style = MaterialTheme.typography.labelSmall,
              color = if (lyricsState.isSynced) AccentDownloaded else SilverMist,
            )
            Text(
              text = lyricsState.source,
              style = MaterialTheme.typography.labelSmall,
              color = SilverMist,
            )
          }
          LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 18.dp, vertical = 20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
          ) {
            itemsIndexed(lyricsState.lines) { idx, line ->
              val isActive = idx == activeIndex
              Text(
                text = line.text,
                style = if (isActive) {
                  MaterialTheme.typography.headlineMedium.copy(
                    fontSize = if (isAppleStyle) 23.sp else 20.sp,
                    fontWeight = FontWeight.Bold,
                  )
                } else {
                  MaterialTheme.typography.titleMedium.copy(
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Medium,
                  )
                },
                color = if (isActive) PureWhite else SilverMist.copy(alpha = 0.42f),
                textAlign = if (isAppleStyle) TextAlign.Start else TextAlign.Center,
                modifier = Modifier
                  .fillMaxWidth()
                  .clip(RoundedCornerShape(10.dp))
                  .clickable { onSeekTo(line.timeMs) }
                  .padding(vertical = 4.dp),
              )
            }
          }
        }
      }
    }
  }
}

@Composable
private fun QueuePanel(
  queue: List<Track>,
  currentTrackId: String,
  onPlayTrack: (Track) -> Unit,
) {
  XplaySurfaceCard(
    modifier = Modifier.fillMaxSize(),
    shape = RoundedCornerShape(24.dp),
  ) {
    LazyColumn(
      modifier = Modifier.fillMaxSize(),
      contentPadding = PaddingValues(12.dp),
    ) {
      item {
        Text(
          text = "Up Next (${queue.size})",
          style = MaterialTheme.typography.titleMedium,
          color = PureWhite,
          modifier = Modifier.padding(8.dp),
        )
      }
      items(queue, key = { "q_${it.id}" }) { track ->
        TrackRowItem(
          track = track,
          isPlayingCurrent = track.id == currentTrackId,
          onPlayClick = { onPlayTrack(track) },
          onToggleStar = {},
          onDownloadClick = {},
        )
      }
    }
  }
}
