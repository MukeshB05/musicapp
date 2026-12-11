package com.example

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.LibraryMusic
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.LibraryMusic
import androidx.compose.material.icons.outlined.PlayCircle
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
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
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.ui.LibraryTab
import com.example.ui.MusicPlayerViewModel
import com.example.ui.components.CollectionDetailSheet
import com.example.ui.components.MiniPlayerBar
import com.example.ui.components.QueueBottomSheet
import com.example.ui.screens.DiscoverScreen
import com.example.ui.screens.EqualizerScreen
import com.example.ui.screens.LibraryScreen
import com.example.ui.screens.NowPlayingScreen
import com.example.ui.theme.ObsidianBackground
import com.example.ui.theme.ResonanceTheme

const val ROUTE_DISCOVER = "discover"
const val ROUTE_PLAYER = "player"
const val ROUTE_EQUALIZER = "equalizer"
const val ROUTE_LIBRARY = "library"

private data class NavDestinationItem(
  val route: String,
  val labelRes: Int,
  val selectedIcon: ImageVector,
  val unselectedIcon: ImageVector,
  val testTag: String,
)

class MainActivity : ComponentActivity() {
  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge(
      statusBarStyle = SystemBarStyle.dark(ObsidianBackground.toArgb()),
      navigationBarStyle = SystemBarStyle.dark(ObsidianBackground.toArgb()),
    )
    setContent {
      ResonanceTheme(darkTheme = true) {
        ResonanceApp()
      }
    }
  }
}

@Composable
fun ResonanceApp(
  viewModel: MusicPlayerViewModel = viewModel(),
) {
  val context = LocalContext.current
  val navController = rememberNavController()
  val backStackEntry by navController.currentBackStackEntryAsState()
  val currentRoute = backStackEntry?.destination?.route ?: ROUTE_DISCOVER

  val discoverState by viewModel.discoverState.collectAsStateWithLifecycle()
  val playbackState by viewModel.playbackState.collectAsStateWithLifecycle()
  val equalizerState by viewModel.equalizerState.collectAsStateWithLifecycle()
  val lyricsState by viewModel.lyricsState.collectAsStateWithLifecycle()
  val collectionDetail by viewModel.collectionDetail.collectAsStateWithLifecycle()
  val isCollectionLoading by viewModel.isCollectionLoading.collectAsStateWithLifecycle()
  val downloadProgress by viewModel.downloadProgress.collectAsStateWithLifecycle()
  val statusBanner by viewModel.statusBanner.collectAsStateWithLifecycle()

  val recentlyPlayed by viewModel.recentlyPlayed.collectAsStateWithLifecycle()
  val favoriteTracks by viewModel.favoriteTracks.collectAsStateWithLifecycle()
  val favoriteIds by viewModel.favoriteIds.collectAsStateWithLifecycle()
  val downloadedTracks by viewModel.downloadedTracks.collectAsStateWithLifecycle()
  val downloadedIds by viewModel.downloadedIds.collectAsStateWithLifecycle()
  val studioAndLocalTracks by viewModel.studioAndLocalTracks.collectAsStateWithLifecycle()

  var selectedLibraryTab by rememberSaveable { mutableStateOf(LibraryTab.RECENT) }
  var showQueueSheet by remember { mutableStateOf(false) }

  val snackbarHostState = remember { SnackbarHostState() }

  val notificationLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.RequestPermission(),
    onResult = { },
  )

  LaunchedEffect(playbackState.isPlaying) {
    if (playbackState.isPlaying && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
      val granted = ContextCompat.checkSelfPermission(
        context,
        Manifest.permission.POST_NOTIFICATIONS,
      ) == PackageManager.PERMISSION_GRANTED
      if (!granted) {
        notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
      }
    }
  }

  LaunchedEffect(statusBanner) {
    val msg = statusBanner
    if (msg != null) {
      snackbarHostState.showSnackbar(msg)
      viewModel.dismissStatusBanner()
    }
  }

  val importAudioLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.OpenMultipleDocuments(),
    onResult = { uris ->
      if (uris.isNotEmpty()) {
        viewModel.importAudioFiles(uris)
      }
    },
  )

  val destinations = remember {
    listOf(
      NavDestinationItem(ROUTE_DISCOVER, R.string.nav_discover, Icons.Filled.Explore, Icons.Outlined.Explore, "nav_discover"),
      NavDestinationItem(ROUTE_PLAYER, R.string.nav_player, Icons.Filled.PlayCircle, Icons.Outlined.PlayCircle, "nav_player"),
      NavDestinationItem(ROUTE_EQUALIZER, R.string.nav_equalizer, Icons.Rounded.GraphicEq, Icons.Rounded.GraphicEq, "nav_equalizer"),
      NavDestinationItem(ROUTE_LIBRARY, R.string.nav_library, Icons.Filled.LibraryMusic, Icons.Outlined.LibraryMusic, "nav_library"),
    )
  }

  fun navigateTo(route: String) {
    navController.navigate(route) {
      popUpTo(navController.graph.findStartDestination().id) {
        saveState = true
      }
      launchSingleTop = true
      restoreState = true
    }
  }

  BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
    val useRail = maxWidth >= 600.dp

    Scaffold(
      containerColor = MaterialTheme.colorScheme.background,
      contentWindowInsets = WindowInsets.safeDrawing,
      snackbarHost = { SnackbarHost(snackbarHostState) },
      bottomBar = {
        if (!useRail) {
          Column(modifier = Modifier.navigationBarsPadding()) {
            val activeTrack = playbackState.currentTrack
            if (activeTrack != null && currentRoute != ROUTE_PLAYER) {
              val dur = playbackState.durationMs.coerceAtLeast(1L)
              val progress = playbackState.currentPositionMs.toFloat() / dur.toFloat()
              MiniPlayerBar(
                track = activeTrack,
                isPlaying = playbackState.isPlaying,
                progress = progress,
                onClick = { navigateTo(ROUTE_PLAYER) },
                onPlayPause = viewModel::togglePlayPause,
                onNext = viewModel::skipToNext,
                onOpenEqualizer = { navigateTo(ROUTE_EQUALIZER) },
              )
            }
            NavigationBar(
              containerColor = MaterialTheme.colorScheme.surface,
              tonalElevation = 8.dp,
            ) {
              destinations.forEach { dest ->
                val selected = currentRoute == dest.route
                val label = stringResource(dest.labelRes)
                NavigationBarItem(
                  selected = selected,
                  onClick = { navigateTo(dest.route) },
                  icon = {
                    Icon(
                      imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                      contentDescription = label,
                    )
                  },
                  label = { Text(label) },
                  colors = NavigationBarItemDefaults.colors(
                    selectedIconColor = MaterialTheme.colorScheme.onPrimary,
                    selectedTextColor = MaterialTheme.colorScheme.primary,
                    indicatorColor = MaterialTheme.colorScheme.primary,
                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                  ),
                  modifier = Modifier.testTag(dest.testTag),
                )
              }
            }
          }
        }
      },
    ) { innerPadding ->
      Row(
        modifier = Modifier
          .fillMaxSize()
          .padding(innerPadding),
      ) {
        if (useRail) {
          NavigationRail(
            containerColor = MaterialTheme.colorScheme.surface,
          ) {
            destinations.forEach { dest ->
              val selected = currentRoute == dest.route
              val label = stringResource(dest.labelRes)
              NavigationRailItem(
                selected = selected,
                onClick = { navigateTo(dest.route) },
                icon = {
                  Icon(
                    imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                    contentDescription = label,
                  )
                },
                label = { Text(label) },
                colors = NavigationRailItemDefaults.colors(
                  selectedIconColor = MaterialTheme.colorScheme.onPrimary,
                  selectedTextColor = MaterialTheme.colorScheme.primary,
                  indicatorColor = MaterialTheme.colorScheme.primary,
                  unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                  unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                ),
                modifier = Modifier.testTag(dest.testTag),
              )
            }
          }
        }

        Box(modifier = Modifier.weight(1f)) {
          NavHost(
            navController = navController,
            startDestination = ROUTE_DISCOVER,
          ) {
            composable(ROUTE_DISCOVER) {
              DiscoverScreen(
                state = discoverState,
                recentlyPlayed = recentlyPlayed,
                currentTrackId = playbackState.currentTrack?.id,
                isPlaying = playbackState.isPlaying,
                favoriteIds = favoriteIds,
                downloadedIds = downloadedIds,
                downloadProgress = downloadProgress,
                onSelectLanguage = viewModel::selectLanguage,
                onSelectCategory = viewModel::selectCategory,
                onSearchQueryChange = viewModel::updateSearchQuery,
                onSubmitSearch = viewModel::submitSearch,
                onPlayTrack = { track, queue ->
                  viewModel.playTrack(track, queue)
                },
                onToggleFavorite = viewModel::toggleFavorite,
                onDownloadTrack = viewModel::downloadTrack,
                onOpenPlaylist = viewModel::openPlaylist,
                onOpenAlbum = viewModel::openAlbum,
                onOpenArtist = viewModel::openArtist,
                onImportAudioClick = { importAudioLauncher.launch(arrayOf("audio/*")) },
                onOpenLibraryRecent = {
                  selectedLibraryTab = LibraryTab.RECENT
                  navigateTo(ROUTE_LIBRARY)
                },
                onOpenStudioOffline = {
                  selectedLibraryTab = LibraryTab.STUDIO
                  navigateTo(ROUTE_LIBRARY)
                },
              )
            }

            composable(ROUTE_PLAYER) {
              val currentTrack = playbackState.currentTrack
              NowPlayingScreen(
                playbackState = playbackState,
                lyricsState = lyricsState,
                activePreset = equalizerState.preset,
                isFavorite = currentTrack != null && favoriteIds.contains(currentTrack.id),
                isDownloaded = currentTrack != null && downloadedIds.contains(currentTrack.id),
                downloadProgress = currentTrack?.let { downloadProgress[it.id] },
                onTogglePlayPause = viewModel::togglePlayPause,
                onSeekTo = viewModel::seekTo,
                onNext = viewModel::skipToNext,
                onPrevious = viewModel::skipToPrevious,
                onToggleShuffle = viewModel::toggleShuffle,
                onCycleRepeat = viewModel::cycleRepeatMode,
                onCycleSpeed = viewModel::cyclePlaybackSpeed,
                onSelectSleepTimer = viewModel::setSleepTimer,
                onToggleFavorite = { currentTrack?.let { viewModel.toggleFavorite(it) } },
                onDownloadCurrent = { currentTrack?.let { viewModel.downloadTrack(it) } },
                onOpenEqualizer = { navigateTo(ROUTE_EQUALIZER) },
                onOpenQueue = { showQueueSheet = true },
              )
            }

            composable(ROUTE_EQUALIZER) {
              EqualizerScreen(
                state = equalizerState,
                onToggleEnabled = viewModel::setEqualizerEnabled,
                onSelectPreset = viewModel::selectEqualizerPreset,
                onUpdateBand = viewModel::updateEqualizerBand,
                onUpdateBassBoost = viewModel::updateBassBoost,
                onUpdateVirtualizer = viewModel::updateVirtualizer,
                onReset = viewModel::resetEqualizer,
              )
            }

            composable(ROUTE_LIBRARY) {
              LibraryScreen(
                selectedTab = selectedLibraryTab,
                recentlyPlayed = recentlyPlayed,
                favoriteTracks = favoriteTracks,
                downloadedTracks = downloadedTracks,
                studioAndLocalTracks = studioAndLocalTracks,
                currentTrackId = playbackState.currentTrack?.id,
                isPlaying = playbackState.isPlaying,
                favoriteIds = favoriteIds,
                downloadedIds = downloadedIds,
                downloadProgress = downloadProgress,
                onSelectTab = { selectedLibraryTab = it },
                onPlayTrack = { track, queue ->
                  viewModel.playTrack(track, queue)
                },
                onToggleFavorite = viewModel::toggleFavorite,
                onDownloadTrack = viewModel::downloadTrack,
                onDeleteDownload = viewModel::deleteDownload,
                onClearRecent = viewModel::clearRecentlyPlayed,
                onImportAudioClick = { importAudioLauncher.launch(arrayOf("audio/*")) },
              )
            }
          }

          if (useRail && playbackState.currentTrack != null && currentRoute != ROUTE_PLAYER) {
            val activeTrack = playbackState.currentTrack!!
            val dur = playbackState.durationMs.coerceAtLeast(1L)
            val progress = playbackState.currentPositionMs.toFloat() / dur.toFloat()
            Box(
              modifier = Modifier
                .align(androidx.compose.ui.Alignment.BottomCenter),
            ) {
              MiniPlayerBar(
                track = activeTrack,
                isPlaying = playbackState.isPlaying,
                progress = progress,
                onClick = { navigateTo(ROUTE_PLAYER) },
                onPlayPause = viewModel::togglePlayPause,
                onNext = viewModel::skipToNext,
                onOpenEqualizer = { navigateTo(ROUTE_EQUALIZER) },
              )
            }
          }
        }
      }
    }

    val activeDetail = collectionDetail
    if (activeDetail != null) {
      CollectionDetailSheet(
        detail = activeDetail,
        isLoading = isCollectionLoading,
        currentTrackId = playbackState.currentTrack?.id,
        isPlaying = playbackState.isPlaying,
        favoriteIds = favoriteIds,
        downloadedIds = downloadedIds,
        downloadProgress = downloadProgress,
        onDismiss = viewModel::closeCollectionDetail,
        onPlayTrack = { track, list ->
          viewModel.playTrack(track, list)
        },
        onPlayAll = { list ->
          viewModel.playQueue(list, 0)
          viewModel.closeCollectionDetail()
          navigateTo(ROUTE_PLAYER)
        },
        onDownloadAll = viewModel::downloadAll,
        onDownloadTrack = viewModel::downloadTrack,
        onToggleFavorite = viewModel::toggleFavorite,
      )
    }

    if (showQueueSheet) {
      QueueBottomSheet(
        queue = playbackState.queue,
        currentIndex = playbackState.currentIndex,
        isPlaying = playbackState.isPlaying,
        onDismiss = { showQueueSheet = false },
        onSelectIndex = { idx ->
          viewModel.jumpToQueueIndex(idx)
          showQueueSheet = false
        },
      )
    }
  }
}
