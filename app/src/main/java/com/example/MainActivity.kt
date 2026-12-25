package com.example

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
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
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.LibraryMusic
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.model.Album
import com.example.data.model.Artist
import com.example.data.model.FolderAccessStatus
import com.example.data.model.PlaylistSummary
import com.example.data.model.Track
import com.example.ui.VerdantViewModel
import com.example.ui.components.AddToPlaylistDialog
import com.example.ui.components.EqualizerBottomSheet
import com.example.ui.components.LyricsBottomSheet
import com.example.ui.components.MiniPlayerBar
import com.example.ui.components.SleepTimerDialog
import com.example.ui.components.TextInputDialog
import com.example.ui.components.TrackInfoDialog
import com.example.ui.components.VerdantEntranceOverlay
import com.example.ui.screens.CollectionDetailScreen
import com.example.ui.screens.CustomThemeStudioScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.LibraryScreen
import com.example.ui.screens.NowPlayingScreen
import com.example.ui.screens.QueueBottomSheet
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.WelcomeScreen
import com.example.ui.theme.VerdantTheme
import com.example.ui.theme.VerdantThemeTokens

private enum class TopNavTab(
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    HOME("Главная", Icons.Rounded.Home, Icons.Outlined.Home),
    LIBRARY("Медиатека", Icons.Rounded.LibraryMusic, Icons.Outlined.LibraryMusic),
    SETTINGS("Настройки", Icons.Rounded.Settings, Icons.Outlined.Settings)
}

private sealed interface DetailOverlay {
    data class AlbumDetail(val album: Album) : DetailOverlay
    data class ArtistDetail(val artist: Artist) : DetailOverlay
    data class PlaylistDetail(val playlist: PlaylistSummary) : DetailOverlay
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val container = (application as VerdantApp).container

        setContent {
            val viewModel: VerdantViewModel = viewModel(factory = VerdantViewModel.Factory(container))
            VerdantRootApp(viewModel = viewModel)
        }
    }
}

@Composable
private fun VerdantRootApp(viewModel: VerdantViewModel) {
    val context = LocalContext.current
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val library by viewModel.library.collectAsStateWithLifecycle()
    val activeTheme by viewModel.activeTheme.collectAsStateWithLifecycle()
    val customThemes by viewModel.customThemes.collectAsStateWithLifecycle()
    val folderStatus by viewModel.folderAccessStatus.collectAsStateWithLifecycle()
    val folderChecked by viewModel.folderChecked.collectAsStateWithLifecycle()
    val scanState by viewModel.scanState.collectAsStateWithLifecycle()
    val playbackState by viewModel.playbackState.collectAsStateWithLifecycle()
    val audioEffectsState by viewModel.audioEffectsState.collectAsStateWithLifecycle()
    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val ambientArtworkColor by viewModel.artworkAmbientColor.collectAsStateWithLifecycle()
    val cacheSizeBytes by viewModel.cacheSizeBytes.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(Unit) {
        viewModel.messages.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    // Brief launch / resume transition state
    var entranceTrigger by remember { mutableIntStateOf(1) }
    var showEntranceOverlay by remember { mutableStateOf(true) }
    var isResumeTransition by remember { mutableStateOf(false) }
    var entranceRevealProgress by remember { mutableFloatStateOf(0f) }
    var wentToBackground by remember { mutableStateOf(false) }

    val currentAnimationsEnabled by rememberUpdatedState(settings.animationsEnabled)

    val lifecycleOwner = LocalLifecycleOwner.current
    androidx.compose.runtime.DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_STOP -> {
                    wentToBackground = true
                }
                Lifecycle.Event.ON_START -> {
                    if (wentToBackground) {
                        wentToBackground = false
                        if (currentAnimationsEnabled) {
                            isResumeTransition = true
                            entranceRevealProgress = 0f
                            showEntranceOverlay = true
                            entranceTrigger += 1
                        }
                    }
                }
                Lifecycle.Event.ON_RESUME -> {
                    viewModel.refreshFolderAccess()
                    viewModel.refreshVolume()
                }
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    // SAF folder picker launcher (ACTION_OPEN_DOCUMENT_TREE)
    val folderPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree()
    ) { treeUri ->
        if (treeUri != null) {
            viewModel.onFolderSelected(treeUri)
        }
    }

    // Android 13+ notification permission for media controls
    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { }

    LaunchedEffect(playbackState.isPlaying) {
        if (playbackState.isPlaying && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) {
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }

    // App-level navigation & modal states
    var selectedNavTab by remember { mutableStateOf(TopNavTab.HOME) }
    var selectedLibraryTab by remember { mutableIntStateOf(0) }
    var detailOverlay by remember { mutableStateOf<DetailOverlay?>(null) }
    var showNowPlaying by remember { mutableStateOf(false) }
    var showQueueSheet by remember { mutableStateOf(false) }
    var showThemeStudio by remember { mutableStateOf(false) }
    var showSleepTimer by remember { mutableStateOf(false) }
    var showLyricsSheet by remember { mutableStateOf(false) }
    var showEqualizerSheet by remember { mutableStateOf(false) }
    var infoTrack by remember { mutableStateOf<Track?>(null) }
    var trackForPlaylist by remember { mutableStateOf<Track?>(null) }
    var showCreatePlaylistDialog by remember { mutableStateOf(false) }
    var renamingPlaylist by remember { mutableStateOf<PlaylistSummary?>(null) }
    var deletingPlaylist by remember { mutableStateOf<PlaylistSummary?>(null) }

    VerdantTheme(
        config = activeTheme,
        animationsEnabled = settings.animationsEnabled
    ) {
        val palette = VerdantThemeTokens.palette

        val openFolderPicker = {
            folderPickerLauncher.launch(null)
        }

        // Skip entrance animation instantly if user disabled animations
        LaunchedEffect(settings.animationsEnabled) {
            if (!settings.animationsEnabled && showEntranceOverlay) {
                entranceRevealProgress = 1f
                showEntranceOverlay = false
            }
        }

        val contentRevealAlpha = if (showEntranceOverlay && settings.animationsEnabled) {
            (0.25f + (0.75f * entranceRevealProgress)).coerceIn(0f, 1f)
        } else 1f

        Box(modifier = Modifier.fillMaxSize().background(palette.background)) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        alpha = contentRevealAlpha
                    }
            ) {
                if (!folderChecked) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(palette.background)
                    )
                } else if (folderStatus != FolderAccessStatus.ACCESSIBLE) {
                    WelcomeScreen(
                        folderAccessStatus = folderStatus,
                        scanState = scanState,
                        onChooseExistingFolder = openFolderPicker
                    )
                } else {
                    BoxWithConstraints(
                        modifier = Modifier
                            .fillMaxSize()
                    .background(
                        if (palette.gradientEnabled) {
                            Brush.verticalGradient(
                                colors = listOf(palette.gradientEnd.copy(alpha = 0.6f), palette.background, palette.background)
                            )
                        } else {
                            Brush.verticalGradient(listOf(palette.background, palette.background))
                        }
                    )
            ) {
                val isExpanded = maxWidth >= 600.dp

                Row(modifier = Modifier.fillMaxSize()) {
                    if (isExpanded) {
                        NavigationRail(
                            containerColor = palette.secondaryBackground,
                            contentColor = palette.textPrimary,
                            modifier = Modifier.fillMaxHeight()
                        ) {
                            TopNavTab.entries.forEach { tab ->
                                val selected = tab == selectedNavTab && detailOverlay == null
                                NavigationRailItem(
                                    selected = selected,
                                    onClick = {
                                        selectedNavTab = tab
                                        detailOverlay = null
                                    },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                            contentDescription = tab.label
                                        )
                                    },
                                    label = { Text(tab.label) },
                                    colors = NavigationRailItemDefaults.colors(
                                        selectedIconColor = palette.onAccent,
                                        selectedTextColor = palette.accent,
                                        indicatorColor = palette.accent,
                                        unselectedIconColor = palette.textSecondary,
                                        unselectedTextColor = palette.textSecondary
                                    )
                                )
                            }
                        }
                    }

                    Scaffold(
                        modifier = Modifier.weight(1f),
                        containerColor = Color.Transparent,
                        snackbarHost = {
                            SnackbarHost(snackbarHostState) { data ->
                                Snackbar(
                                    snackbarData = data,
                                    containerColor = palette.elevatedSurface,
                                    contentColor = palette.textPrimary,
                                    actionColor = palette.accent
                                )
                            }
                        },
                        bottomBar = {
                            Column(modifier = Modifier.fillMaxWidth()) {
                                AnimatedVisibility(
                                    visible = playbackState.currentTrack != null && !showNowPlaying,
                                    enter = slideInVertically { it } + fadeIn(),
                                    exit = slideOutVertically { it } + fadeOut()
                                ) {
                                    playbackState.currentTrack?.let { current ->
                                        MiniPlayerBar(
                                            track = current,
                                            isPlaying = playbackState.isPlaying,
                                            positionMs = playbackState.positionMs,
                                            durationMs = playbackState.durationMs,
                                            onExpand = {
                                                viewModel.refreshVolume()
                                                showNowPlaying = true
                                            },
                                            onTogglePlayPause = viewModel::togglePlayPause,
                                            onNext = viewModel::nextTrack
                                        )
                                    }
                                }
                                if (!isExpanded) {
                                    NavigationBar(
                                        containerColor = palette.secondaryBackground.copy(alpha = 0.96f),
                                        contentColor = palette.textPrimary,
                                        tonalElevation = 0.dp
                                    ) {
                                        TopNavTab.entries.forEach { tab ->
                                            val selected = tab == selectedNavTab && detailOverlay == null
                                            NavigationBarItem(
                                                selected = selected,
                                                onClick = {
                                                    selectedNavTab = tab
                                                    detailOverlay = null
                                                },
                                                icon = {
                                                    Icon(
                                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                                        contentDescription = tab.label
                                                    )
                                                },
                                                label = { Text(tab.label, style = MaterialTheme.typography.labelMedium) },
                                                colors = NavigationBarItemDefaults.colors(
                                                    selectedIconColor = palette.onAccent,
                                                    selectedTextColor = palette.accent,
                                                    indicatorColor = palette.accent,
                                                    unselectedIconColor = palette.textSecondary,
                                                    unselectedTextColor = palette.textSecondary
                                                ),
                                                modifier = Modifier.testTag("nav_${tab.name.lowercase()}")
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    ) { innerPadding ->
                        val contentModifier = Modifier
                            .fillMaxSize()
                            .statusBarsPadding()
                        val bottomOnlyPadding = PaddingValues(bottom = innerPadding.calculateBottomPadding())

                        val currentDetail = detailOverlay
                        if (currentDetail != null) {
                            when (currentDetail) {
                                is DetailOverlay.AlbumDetail -> {
                                    val freshAlbum = library.albums.find { it.id == currentDetail.album.id } ?: currentDetail.album
                                    CollectionDetailScreen(
                                        title = freshAlbum.name,
                                        subtitle = freshAlbum.artist,
                                        artworkPath = freshAlbum.artworkPath,
                                        tracks = freshAlbum.tracks,
                                        currentTrackKey = playbackState.currentTrack?.trackKey,
                                        onBack = { detailOverlay = null },
                                        onPlayTracks = { list, idx, ctx, shuf ->
                                            viewModel.playTracks(list, idx, ctx, shuf)
                                        },
                                        onToggleFavorite = viewModel::toggleFavorite,
                                        onPlayNext = viewModel::playNext,
                                        onAddToQueue = viewModel::addToQueue,
                                        onAddToPlaylist = { trackForPlaylist = it },
                                        onShowTrackInfo = { infoTrack = it },
                                        bottomPadding = bottomOnlyPadding,
                                        modifier = contentModifier
                                    )
                                }

                                is DetailOverlay.ArtistDetail -> {
                                    val freshArtist = library.artists.find { it.id == currentDetail.artist.id } ?: currentDetail.artist
                                    CollectionDetailScreen(
                                        title = freshArtist.name,
                                        subtitle = "Альбомов: ${freshArtist.albumCount}",
                                        artworkPath = freshArtist.artworkPath,
                                        tracks = freshArtist.tracks,
                                        currentTrackKey = playbackState.currentTrack?.trackKey,
                                        onBack = { detailOverlay = null },
                                        onPlayTracks = { list, idx, ctx, shuf ->
                                            viewModel.playTracks(list, idx, ctx, shuf)
                                        },
                                        onToggleFavorite = viewModel::toggleFavorite,
                                        onPlayNext = viewModel::playNext,
                                        onAddToQueue = viewModel::addToQueue,
                                        onAddToPlaylist = { trackForPlaylist = it },
                                        onShowTrackInfo = { infoTrack = it },
                                        bottomPadding = bottomOnlyPadding,
                                        modifier = contentModifier
                                    )
                                }

                                is DetailOverlay.PlaylistDetail -> {
                                    val pl = library.playlists.find { it.id == currentDetail.playlist.id } ?: currentDetail.playlist
                                    val plTracks by remember(pl.id) {
                                        viewModel.observePlaylistTracks(pl.id)
                                    }.collectAsStateWithLifecycle(initialValue = emptyList())
                                    CollectionDetailScreen(
                                        title = pl.name,
                                        subtitle = "Плейлист",
                                        artworkPath = pl.artworkPath,
                                        tracks = plTracks,
                                        currentTrackKey = playbackState.currentTrack?.trackKey,
                                        showPlaylistActions = true,
                                        onBack = { detailOverlay = null },
                                        onPlayTracks = { list, idx, ctx, shuf ->
                                            viewModel.playTracks(list, idx, ctx, shuf)
                                        },
                                        onToggleFavorite = viewModel::toggleFavorite,
                                        onPlayNext = viewModel::playNext,
                                        onAddToQueue = viewModel::addToQueue,
                                        onAddToPlaylist = { trackForPlaylist = it },
                                        onShowTrackInfo = { infoTrack = it },
                                        onRenamePlaylist = { renamingPlaylist = pl },
                                        onDeletePlaylist = { deletingPlaylist = pl },
                                        onRemoveFromPlaylist = { track ->
                                            viewModel.removeTrackFromPlaylist(pl.id, track.trackKey)
                                        },
                                        bottomPadding = bottomOnlyPadding,
                                        modifier = contentModifier
                                    )
                                }
                            }
                        } else {
                            when (selectedNavTab) {
                                TopNavTab.HOME -> HomeScreen(
                                    library = library,
                                    currentTrackKey = playbackState.currentTrack?.trackKey,
                                    folderName = settings.musicFolderName,
                                    scanState = scanState,
                                    onPlayTracks = { tracks, idx, ctx, shuffled ->
                                        viewModel.playTracks(tracks, idx, ctx, shuffled)
                                    },
                                    onOpenAlbum = { detailOverlay = DetailOverlay.AlbumDetail(it) },
                                    onOpenPlaylist = { detailOverlay = DetailOverlay.PlaylistDetail(it) },
                                    onOpenLibraryTab = { tab ->
                                        selectedLibraryTab = tab
                                        selectedNavTab = TopNavTab.LIBRARY
                                    },
                                    onOpenSearch = {
                                        selectedLibraryTab = 0
                                        selectedNavTab = TopNavTab.LIBRARY
                                    },
                                    onOpenSettings = { selectedNavTab = TopNavTab.SETTINGS },
                                    onRescan = { viewModel.rescanCurrentFolder() },
                                    onChangeFolder = openFolderPicker,
                                    bottomPadding = bottomOnlyPadding,
                                    modifier = contentModifier
                                )

                                TopNavTab.LIBRARY -> LibraryScreen(
                                    library = library,
                                    selectedTab = selectedLibraryTab,
                                    onSelectTab = { selectedLibraryTab = it },
                                    searchQuery = searchQuery,
                                    onSearchQueryChange = viewModel::updateSearchQuery,
                                    sortOrder = settings.sortOrder,
                                    onSortOrderChange = viewModel::setSortOrder,
                                    currentTrackKey = playbackState.currentTrack?.trackKey,
                                    onPlayTracks = { tracks, idx, ctx ->
                                        viewModel.playTracks(tracks, idx, ctx, false)
                                    },
                                    onToggleFavorite = viewModel::toggleFavorite,
                                    onPlayNext = viewModel::playNext,
                                    onAddToQueue = viewModel::addToQueue,
                                    onAddToPlaylist = { trackForPlaylist = it },
                                    onShowTrackInfo = { infoTrack = it },
                                    onOpenAlbum = { detailOverlay = DetailOverlay.AlbumDetail(it) },
                                    onOpenArtist = { detailOverlay = DetailOverlay.ArtistDetail(it) },
                                    onOpenPlaylist = { detailOverlay = DetailOverlay.PlaylistDetail(it) },
                                    onCreatePlaylistClick = { showCreatePlaylistDialog = true },
                                    onRenamePlaylistClick = { renamingPlaylist = it },
                                    onDeletePlaylistClick = { deletingPlaylist = it },
                                    bottomPadding = bottomOnlyPadding,
                                    modifier = contentModifier
                                )

                                TopNavTab.SETTINGS -> SettingsScreen(
                                    settings = settings,
                                    customThemes = customThemes,
                                    folderAccessStatus = folderStatus,
                                    scanState = scanState,
                                    trackCount = library.allTracks.size,
                                    cacheSizeBytes = cacheSizeBytes,
                                    audioOutputLabel = viewModel.getActiveOutputDeviceLabel(),
                                    sleepTimerRemainingSec = playbackState.sleepTimerRemainingSec,
                                    onChangeFolder = openFolderPicker,
                                    onRescanMusic = { viewModel.rescanCurrentFolder() },
                                    onSelectTheme = viewModel::selectTheme,
                                    onOpenThemeStudio = { showThemeStudio = true },
                                    onToggleAnimations = viewModel::setAnimationsEnabled,
                                    onToggleArtworkGlow = viewModel::setArtworkGlowEnabled,
                                    onToggleGapless = viewModel::setGaplessPlayback,
                                    onCrossfadeChange = viewModel::setCrossfadeSeconds,
                                    onToggleShuffleDefault = viewModel::toggleShuffle,
                                    onCycleRepeatDefault = viewModel::cycleRepeatMode,
                                    onToggleAudioFocus = viewModel::setAudioFocusEnabled,
                                    onOpenSleepTimer = { showSleepTimer = true },
                                    onOpenEqualizer = { showEqualizerSheet = true },
                                    onToggleNormalization = viewModel::setLoudnessNormalization,
                                    onClearCache = viewModel::clearArtworkCache,
                                    onResetSettings = viewModel::resetSettings,
                                    bottomPadding = bottomOnlyPadding,
                                    modifier = contentModifier
                                )
                            }
                        }
                    }
                }

                // Full-screen animated Custom Theme Studio overlay
                AnimatedVisibility(
                    visible = showThemeStudio,
                    enter = slideInVertically { it } + fadeIn(),
                    exit = slideOutVertically { it } + fadeOut()
                ) {
                    CustomThemeStudioScreen(
                        currentTheme = activeTheme,
                        savedThemes = customThemes,
                        onBack = { showThemeStudio = false },
                        onApplyTheme = { viewModel.saveCustomTheme(it, applyImmediately = true) },
                        onSaveTheme = { viewModel.saveCustomTheme(it, applyImmediately = true) },
                        onRenameTheme = viewModel::renameCustomTheme,
                        onDeleteTheme = viewModel::deleteCustomTheme,
                        onSelectThemeId = viewModel::selectTheme,
                        onRestoreDefault = viewModel::restoreDefaultTheme
                    )
                }

                // Full-screen animated Now Playing overlay expanding smoothly from MiniPlayer
                AnimatedVisibility(
                    visible = showNowPlaying,
                    enter = slideInVertically(initialOffsetY = { it / 2 }) + fadeIn(),
                    exit = slideOutVertically(targetOffsetY = { it }) + fadeOut()
                ) {
                    NowPlayingScreen(
                        playbackState = playbackState,
                        ambientArtworkColor = ambientArtworkColor,
                        artworkGlowEnabled = settings.artworkGlowEnabled,
                        animationsEnabled = settings.animationsEnabled,
                        onDismiss = { showNowPlaying = false },
                        onTogglePlayPause = viewModel::togglePlayPause,
                        onNext = viewModel::nextTrack,
                        onPrevious = viewModel::previousTrack,
                        onSeekTo = viewModel::seekTo,
                        onToggleShuffle = viewModel::toggleShuffle,
                        onCycleRepeat = viewModel::cycleRepeatMode,
                        onToggleFavorite = viewModel::toggleFavorite,
                        onOpenQueue = { showQueueSheet = true },
                        onOpenSleepTimer = { showSleepTimer = true },
                        onOpenLyrics = { showLyricsSheet = true },
                        onOpenTrackInfo = { infoTrack = it },
                        onAddToPlaylist = { trackForPlaylist = it },
                        onVolumeChange = viewModel::setVolume
                    )
                }
            }
        }

        // Modals & Bottom Sheets
        if (showQueueSheet) {
            QueueBottomSheet(
                queue = playbackState.queue,
                currentIndex = playbackState.currentIndex,
                onPlayIndex = viewModel::playQueueIndex,
                onMoveItem = viewModel::moveQueueItem,
                onRemoveItem = viewModel::removeFromQueue,
                onClearQueue = viewModel::clearQueue,
                onDismiss = { showQueueSheet = false }
            )
        }

        if (showSleepTimer) {
            SleepTimerDialog(
                remainingSeconds = playbackState.sleepTimerRemainingSec,
                onSelectMinutes = viewModel::setSleepTimer,
                onDismiss = { showSleepTimer = false }
            )
        }

        if (showLyricsSheet) {
            playbackState.currentTrack?.let { current ->
                LyricsBottomSheet(
                    track = current,
                    onDismiss = { showLyricsSheet = false }
                )
            }
        }

        if (showEqualizerSheet) {
            val sysIntent = remember(audioEffectsState.audioSessionId) {
                viewModel.getSystemEqualizerIntent()
            }
            EqualizerBottomSheet(
                effectsState = audioEffectsState,
                onToggleEnabled = viewModel::setEqualizerEnabled,
                onBandChange = viewModel::setEqualizerBand,
                onReset = viewModel::resetEqualizerBands,
                onOpenSystemEq = sysIntent?.let { intent ->
                    {
                        runCatching { context.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
                    }
                },
                onDismiss = { showEqualizerSheet = false }
            )
        }

        infoTrack?.let { t ->
            TrackInfoDialog(
                track = t,
                onDismiss = { infoTrack = null }
            )
        }

        trackForPlaylist?.let { t ->
            AddToPlaylistDialog(
                playlists = library.playlists,
                onDismiss = { trackForPlaylist = null },
                onSelectPlaylist = { pl ->
                    viewModel.addTrackToPlaylist(pl.id, pl.name, t.trackKey)
                },
                onCreateNew = { showCreatePlaylistDialog = true }
            )
        }

        if (showCreatePlaylistDialog) {
            TextInputDialog(
                title = "Новый плейлист",
                hint = "Название плейлиста",
                confirmText = "Создать",
                onDismiss = { showCreatePlaylistDialog = false },
                onConfirm = viewModel::createPlaylist
            )
        }

        renamingPlaylist?.let { pl ->
            TextInputDialog(
                title = "Переименовать плейлист",
                hint = "Новое название",
                initialValue = pl.name,
                confirmText = "Сохранить",
                onDismiss = { renamingPlaylist = null },
                onConfirm = { newName -> viewModel.renamePlaylist(pl.id, newName) }
            )
        }

        deletingPlaylist?.let { pl ->
            AlertDialog(
                onDismissRequest = { deletingPlaylist = null },
                containerColor = palette.elevatedSurface,
                title = { Text("Удалить плейлист?", color = palette.textPrimary) },
                text = {
                    Text(
                        "Удалить плейлист «${pl.name}»? Файлы на устройстве затронуты не будут.",
                        color = palette.textSecondary
                    )
                },
                confirmButton = {
                    Button(
                        onClick = {
                            viewModel.deletePlaylist(pl.id)
                            if (detailOverlay is DetailOverlay.PlaylistDetail &&
                                (detailOverlay as DetailOverlay.PlaylistDetail).playlist.id == pl.id
                            ) {
                                detailOverlay = null
                            }
                            deletingPlaylist = null
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.error,
                            contentColor = Color.White
                        )
                    ) { Text("Удалить") }
                },
                dismissButton = {
                    TextButton(onClick = { deletingPlaylist = null }) {
                        Text("Отмена", color = palette.textSecondary)
                    }
                }
            )
        }
            } // end animated content container

            if (showEntranceOverlay && settings.animationsEnabled) {
                VerdantEntranceOverlay(
                    triggerKey = entranceTrigger,
                    isResumeTransition = isResumeTransition,
                    onProgressChange = { entranceRevealProgress = it },
                    onFinished = { showEntranceOverlay = false }
                )
            }
        } // end root Box
    }
}
