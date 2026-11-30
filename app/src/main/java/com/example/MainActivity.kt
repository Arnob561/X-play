package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.model.Artist
import com.example.model.SurfaceStyle
import com.example.ui.XplayViewModel
import com.example.ui.components.YouTubeUrlDialog
import com.example.ui.screens.ArtistDetailScreen
import com.example.ui.screens.FullScreenPlayer
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.LibraryScreen
import com.example.ui.screens.MiniPlayerBar
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.SearchScreen
import com.example.ui.theme.LocalSurfaceStyle
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SilverMist
import com.example.ui.theme.SlateBorder
import com.example.ui.theme.XplayBrushes
import com.example.ui.theme.XplayTheme

private const val ROUTE_HOME = "home"
private const val ROUTE_SEARCH = "search"
private const val ROUTE_LIBRARY = "library"
private const val ROUTE_PROFILE = "profile"
private const val ROUTE_ARTIST = "artist"

private data class BottomTab(
  val route: String,
  val label: String,
  val selectedIcon: ImageVector,
  val unselectedIcon: ImageVector,
)

class MainActivity : ComponentActivity() {
  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge()
    setContent {
      val viewModel: XplayViewModel = viewModel()
      XplayRootApp(viewModel = viewModel)
    }
  }
}

@Composable
fun XplayRootApp(viewModel: XplayViewModel) {
  val userProfile by viewModel.userProfile.collectAsStateWithLifecycle()
  val playbackState by viewModel.playbackState.collectAsStateWithLifecycle()
  val homeState by viewModel.homeState.collectAsStateWithLifecycle()
  val searchState by viewModel.searchState.collectAsStateWithLifecycle()
  val artistDetailState by viewModel.artistDetailState.collectAsStateWithLifecycle()
  val lyricsState by viewModel.lyricsState.collectAsStateWithLifecycle()
  val starredTracks by viewModel.starredTracks.collectAsStateWithLifecycle()
  val starredArtists by viewModel.starredArtists.collectAsStateWithLifecycle()
  val downloadedTracks by viewModel.downloadedTracks.collectAsStateWithLifecycle()
  val localImports by viewModel.localImportTracks.collectAsStateWithLifecycle()
  val recentTracks by viewModel.recentTracks.collectAsStateWithLifecycle()
  val downloadProgress by viewModel.downloadProgress.collectAsStateWithLifecycle()
  val statusMessage by viewModel.statusMessage.collectAsStateWithLifecycle()

  var isPlayerExpanded by rememberSaveable { mutableStateOf(false) }
  var showYouTubeDialog by remember { mutableStateOf(false) }
  val snackbarHostState = remember { SnackbarHostState() }

  val audioImporter = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.OpenDocument(),
    onResult = { uri -> uri?.let { viewModel.importLocalAudio(it) } },
  )

  LaunchedEffect(statusMessage) {
    statusMessage?.let { msg ->
      snackbarHostState.showSnackbar(msg)
      viewModel.clearStatusMessage()
    }
  }

  LaunchedEffect(playbackState.errorMessage) {
    playbackState.errorMessage?.let { err ->
      snackbarHostState.showSnackbar(err)
      viewModel.playerController.clearError()
    }
  }

  XplayTheme(
    fontChoice = userProfile.fontChoice,
    surfaceStyle = userProfile.surfaceStyle,
  ) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route ?: ROUTE_HOME

    val openArtistScreen: (Artist) -> Unit = { artist ->
      viewModel.openArtist(artist.id, artist.name, artist.imageUrl)
      navController.navigate(ROUTE_ARTIST) {
        launchSingleTop = true
      }
    }

    val bottomPadding = if (playbackState.currentTrack != null) 168.dp else 96.dp

    if (showYouTubeDialog) {
      YouTubeUrlDialog(
        onDismiss = { showYouTubeDialog = false },
        onConfirmUrl = { url -> viewModel.resolveAndPlayYouTubeUrl(url) },
      )
    }

    Box(
      modifier = Modifier
        .fillMaxSize()
        .background(XplayBrushes.appBackgroundGradient),
    ) {
      NavHost(
        navController = navController,
        startDestination = ROUTE_HOME,
        modifier = Modifier.fillMaxSize(),
      ) {
        composable(ROUTE_HOME) {
          HomeScreen(
            state = homeState,
            currentTrackId = playbackState.currentTrack?.id,
            offlineMode = userProfile.offlineMode,
            downloadProgress = downloadProgress,
            onSelectCategory = viewModel::selectHomeCategory,
            onPlayTrack = viewModel::playTrack,
            onToggleStarTrack = viewModel::toggleStarTrack,
            onDownloadTrack = viewModel::downloadTrack,
            onDeleteDownload = viewModel::deleteDownload,
            onOpenArtist = openArtistScreen,
            onToggleStarArtist = viewModel::toggleStarArtist,
            onOpenYouTubeDialog = { showYouTubeDialog = true },
            onImportLocalAudio = { audioImporter.launch(arrayOf("audio/*")) },
            onDisableOfflineMode = { viewModel.setOfflineMode(false) },
            onRetryLoad = { viewModel.loadHomeShowcase() },
            bottomContentPadding = bottomPadding,
          )
        }

        composable(ROUTE_SEARCH) {
          SearchScreen(
            state = searchState,
            recentTracks = recentTracks,
            currentTrackId = playbackState.currentTrack?.id,
            offlineMode = userProfile.offlineMode,
            downloadProgress = downloadProgress,
            onQueryChange = viewModel::updateSearchQuery,
            onSubmitSearch = viewModel::executeSearch,
            onSelectTab = viewModel::setSearchTab,
            onPresetQuery = viewModel::searchCategoryPreset,
            onResolveYouTubeUrl = { url -> viewModel.resolveAndPlayYouTubeUrl(url) },
            onOpenYouTubeDialog = { showYouTubeDialog = true },
            onPlayTrack = viewModel::playTrack,
            onToggleStarTrack = viewModel::toggleStarTrack,
            onDownloadTrack = viewModel::downloadTrack,
            onDeleteDownload = viewModel::deleteDownload,
            onOpenArtist = openArtistScreen,
            bottomContentPadding = bottomPadding,
          )
        }

        composable(ROUTE_LIBRARY) {
          LibraryScreen(
            downloadedTracks = downloadedTracks,
            localImportTracks = localImports,
            recentTracks = recentTracks,
            currentTrackId = playbackState.currentTrack?.id,
            offlineMode = userProfile.offlineMode,
            downloadProgress = downloadProgress,
            onToggleOfflineMode = viewModel::setOfflineMode,
            onImportLocalAudio = { audioImporter.launch(arrayOf("audio/*")) },
            onOpenYouTubeDialog = { showYouTubeDialog = true },
            onPlayTrack = viewModel::playTrack,
            onToggleStarTrack = viewModel::toggleStarTrack,
            onDownloadTrack = viewModel::downloadTrack,
            onDeleteDownload = viewModel::deleteDownload,
            onOpenArtist = openArtistScreen,
            bottomContentPadding = bottomPadding,
          )
        }

        composable(ROUTE_PROFILE) {
          ProfileScreen(
            profile = userProfile,
            starredTracks = starredTracks,
            starredArtists = starredArtists,
            offlineCount = downloadedTracks.size + localImports.size,
            currentTrackId = playbackState.currentTrack?.id,
            downloadProgress = downloadProgress,
            onUpdateDisplayName = viewModel::updateDisplayName,
            onUpdateAvatar = viewModel::updateAvatar,
            onUpdateCover = viewModel::updateCover,
            onSelectPlayerStyle = viewModel::setPlayerStyle,
            onSelectSurfaceStyle = viewModel::setSurfaceStyle,
            onSelectFont = viewModel::setFontChoice,
            onToggleOfflineMode = viewModel::setOfflineMode,
            onPlayTrack = viewModel::playTrack,
            onToggleStarTrack = viewModel::toggleStarTrack,
            onDownloadTrack = viewModel::downloadTrack,
            onDeleteDownload = viewModel::deleteDownload,
            onOpenArtist = openArtistScreen,
            onToggleStarArtist = viewModel::toggleStarArtist,
            bottomContentPadding = bottomPadding,
          )
        }

        composable(ROUTE_ARTIST) {
          ArtistDetailScreen(
            state = artistDetailState,
            currentTrackId = playbackState.currentTrack?.id,
            downloadProgress = downloadProgress,
            onBack = { navController.popBackStack() },
            onPlayTrack = viewModel::playTrack,
            onShufflePlay = { tracks ->
              if (tracks.isNotEmpty()) {
                val shuffled = tracks.shuffled()
                viewModel.playTrack(shuffled.first(), shuffled)
              }
            },
            onToggleStarArtist = viewModel::toggleStarArtist,
            onToggleStarTrack = viewModel::toggleStarTrack,
            onDownloadTrack = viewModel::downloadTrack,
            onDeleteDownload = viewModel::deleteDownload,
            bottomContentPadding = bottomPadding,
          )
        }
      }

      // Floating Bottom Chrome: Mini-Player + Bottom Navigation Bar
      Column(
        modifier = Modifier
          .align(Alignment.BottomCenter)
          .fillMaxWidth()
          .background(
            Brush.verticalGradient(
              colors = listOf(Color.Transparent, Color(0xCC09090B), Color(0xF508090B))
            )
          )
          .navigationBarsPadding(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        if (playbackState.currentTrack != null) {
          MiniPlayerBar(
            playbackState = playbackState,
            onExpand = { isPlayerExpanded = true },
            onTogglePlayPause = viewModel::togglePlayPause,
            onToggleStar = viewModel::toggleStarTrack,
          )
        }

        XplayBottomNavBar(
          currentRoute = currentRoute,
          onSelectRoute = { route ->
            navController.navigate(route) {
              popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
              }
              launchSingleTop = true
              restoreState = true
            }
          },
        )
      }

      SnackbarHost(
        hostState = snackbarHostState,
        modifier = Modifier
          .align(Alignment.BottomCenter)
          .navigationBarsPadding()
          .padding(bottom = if (playbackState.currentTrack != null) 144.dp else 76.dp),
      )

      // Full Screen Player Overlay (Apple Music or Android M3 style)
      AnimatedVisibility(
        visible = isPlayerExpanded && playbackState.currentTrack != null,
        enter = slideInVertically(initialOffsetY = { it }) + fadeIn(),
        exit = slideOutVertically(targetOffsetY = { it }) + fadeOut(),
      ) {
        FullScreenPlayer(
          playbackState = playbackState,
          lyricsState = lyricsState,
          playerStyle = userProfile.playerStyle,
          downloadProgress = downloadProgress,
          onCollapse = { isPlayerExpanded = false },
          onTogglePlayPause = viewModel::togglePlayPause,
          onSeekTo = viewModel::seekTo,
          onSkipNext = viewModel::skipNext,
          onSkipPrevious = viewModel::skipPrevious,
          onToggleShuffle = viewModel::toggleShuffle,
          onCycleRepeat = viewModel::cycleRepeatMode,
          onToggleStar = viewModel::toggleStarTrack,
          onDownloadTrack = viewModel::downloadTrack,
          onSwitchPlayerStyle = viewModel::setPlayerStyle,
          onPlayQueueTrack = { track -> viewModel.playTrack(track, playbackState.queue) },
        )
      }
    }
  }
}

@Composable
private fun XplayBottomNavBar(
  currentRoute: String,
  onSelectRoute: (String) -> Unit,
) {
  val tabs = listOf(
    BottomTab(ROUTE_HOME, "Home", Icons.Filled.Home, Icons.Outlined.Home),
    BottomTab(ROUTE_SEARCH, "Search", Icons.Filled.Search, Icons.Outlined.Search),
    BottomTab(ROUTE_LIBRARY, "Library", Icons.Filled.GridView, Icons.Outlined.GridView),
    BottomTab(ROUTE_PROFILE, "Profile", Icons.Filled.Person, Icons.Outlined.Person),
  )

  val surfaceStyle = LocalSurfaceStyle.current
  val barFill = if (surfaceStyle == SurfaceStyle.LIQUID_GLASS) {
    Brush.linearGradient(listOf(Color(0x28FFFFFF), Color(0x12FFFFFF)))
  } else {
    Brush.linearGradient(listOf(Color(0xFF1E2026), Color(0xFF111216)))
  }
  val barBorder = if (surfaceStyle == SurfaceStyle.LIQUID_GLASS) {
    XplayBrushes.liquidGlassBorder
  } else {
    Brush.linearGradient(listOf(SlateBorder, Color(0xFF1D2026)))
  }

  Row(
    modifier = Modifier
      .fillMaxWidth()
      .padding(horizontal = 12.dp, vertical = 6.dp)
      .clip(RoundedCornerShape(24.dp))
      .background(barFill)
      .border(1.dp, barBorder, RoundedCornerShape(24.dp))
      .padding(vertical = 8.dp),
    horizontalArrangement = Arrangement.SpaceEvenly,
    verticalAlignment = Alignment.CenterVertically,
  ) {
    tabs.forEach { tab ->
      val selected = currentRoute == tab.route ||
        (tab.route == ROUTE_HOME && currentRoute == ROUTE_ARTIST)
      val interactionSource = remember { MutableInteractionSource() }
      Column(
        modifier = Modifier
          .weight(1f)
          .clickable(
            interactionSource = interactionSource,
            indication = null,
            onClick = { onSelectRoute(tab.route) },
          )
          .padding(vertical = 4.dp)
          .testTag("nav_tab_${tab.route}"),
        horizontalAlignment = Alignment.CenterHorizontally,
      ) {
        Icon(
          imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
          contentDescription = tab.label,
          tint = if (selected) PureWhite else SilverMist,
          modifier = Modifier.size(23.dp),
        )
        Spacer(modifier = Modifier.height(3.dp))
        Text(
          text = tab.label,
          style = MaterialTheme.typography.labelSmall,
          color = if (selected) PureWhite else SilverMist,
        )
      }
    }
  }
}
