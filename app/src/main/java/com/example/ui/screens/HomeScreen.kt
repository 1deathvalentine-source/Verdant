package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import coil.compose.AsyncImage
import coil.request.ImageRequest
import coil.size.Precision
import kotlinx.coroutines.delay
import com.example.R
import com.example.data.model.Album
import com.example.data.model.LibrarySnapshot
import com.example.data.model.PlaylistSummary
import com.example.data.model.ScanState
import com.example.data.model.Track
import com.example.i18n.VerdantStringsCurrent
import com.example.ui.components.ArtworkImage
import com.example.ui.components.VerdantBrandMark
import com.example.ui.theme.VerdantThemeTokens
import java.util.Calendar

@Composable
fun HomeScreen(
    library: LibrarySnapshot,
    currentTrackKey: String?,
    folderName: String?,
    scanState: ScanState,
    onPlayTracks: (List<Track>, Int, String, Boolean) -> Unit,
    onOpenAlbum: (Album) -> Unit,
    onOpenPlaylist: (PlaylistSummary) -> Unit,
    onOpenLibraryTab: (Int) -> Unit,
    onOpenSearch: () -> Unit,
    onOpenSettings: () -> Unit,
    onRescan: () -> Unit,
    onChangeFolder: () -> Unit,
    bottomPadding: PaddingValues,
    animationsEnabled: Boolean = true,
    modifier: Modifier = Modifier
) {
    val palette = VerdantThemeTokens.palette
    val s = VerdantStringsCurrent
    var currentHour by remember { mutableIntStateOf(Calendar.getInstance().get(Calendar.HOUR_OF_DAY)) }
    val lifecycleOwner = LocalLifecycleOwner.current

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                currentHour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(Unit) {
        while (true) {
            currentHour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
            delay(30_000L)
        }
    }

    val greeting = when (currentHour) {
        in 5..11 -> s.greetingMorning
        in 12..16 -> s.greetingDay
        in 17..22 -> s.greetingEvening
        else -> s.greetingNight
    }

    val context = LocalContext.current
    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_home_atmosphere_1798174865404)
    } else null
    val heroImageRequest = remember(context) {
        ImageRequest.Builder(context)
            .data(R.drawable.img_home_atmosphere_1798174865404)
            .size(960, 480)
            .precision(Precision.INEXACT)
            .allowRgb565(true)
            .crossfade(false)
            .build()
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
        contentPadding = PaddingValues(
            top = 12.dp,
            bottom = bottomPadding.calculateBottomPadding() + 24.dp
        ),
        verticalArrangement = Arrangement.spacedBy(22.dp)
    ) {
        // Welcome Header
        item(key = "header", contentType = "header") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 1040.dp)
                    .padding(horizontal = 20.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        VerdantBrandMark(
                            modifier = Modifier.size(20.dp),
                            showBadgeBackground = true,
                            cornerRadius = 6.dp
                        )
                        Text(
                            text = "VERDANT",
                            style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 2.4.sp),
                            color = palette.accent
                        )
                    }
                    AnimatedContent(
                        targetState = greeting,
                        transitionSpec = {
                            if (animationsEnabled) {
                                (fadeIn(tween(durationMillis = 520)) + slideInVertically(tween(durationMillis = 520)) { it / 3 })
                                    .togetherWith(
                                        fadeOut(tween(durationMillis = 360)) + slideOutVertically(tween(durationMillis = 360)) { -it / 3 }
                                    )
                            } else {
                                fadeIn(tween(0)).togetherWith(fadeOut(tween(0)))
                            }
                        },
                        label = "homeGreetingTransition"
                    ) { text ->
                        Text(
                            text = text,
                            style = MaterialTheme.typography.displayMedium,
                            color = palette.textPrimary
                        )
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = onOpenSearch,
                        modifier = Modifier.testTag("home_search_btn")
                    ) {
                        Icon(Icons.Rounded.Search, contentDescription = s.searchPlaceholder, tint = palette.textPrimary)
                    }
                    IconButton(
                        onClick = onOpenSettings,
                        modifier = Modifier.testTag("home_settings_btn")
                    ) {
                        Icon(Icons.Rounded.Settings, contentDescription = s.navSettings, tint = palette.textPrimary)
                    }
                }
            }
        }

        // Atmospheric Hero Card
        item(key = "hero", contentType = "hero") {
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 1040.dp)
                    .padding(horizontal = 20.dp)
            ) {
                val heroHeight = if (maxWidth >= 640.dp) 182.dp else 152.dp
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(heroHeight)
                        .clip(RoundedCornerShape(24.dp))
                        .border(1.dp, palette.accent.copy(alpha = 0.20f), RoundedCornerShape(24.dp))
                        .background(palette.elevatedSurface)
                ) {
                AsyncImage(
                    model = heroImageRequest,
                    contentDescription = null,
                    placeholder = previewPainter,
                    error = previewPainter,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                    alpha = 0.65f
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.horizontalGradient(
                                colors = listOf(
                                    palette.background.copy(alpha = 0.90f),
                                    palette.background.copy(alpha = 0.42f)
                                )
                            )
                        )
                )

                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(20.dp),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = folderName ?: s.localLibraryFallback,
                            style = MaterialTheme.typography.labelMedium,
                            color = palette.accent,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = if (scanState.isScanning) {
                                s.scanningFolder(scanState.scannedCount)
                            } else {
                                s.heroCount(library.allTracks.size, library.albums.size)
                            },
                            style = MaterialTheme.typography.headlineMedium,
                            color = palette.textPrimary
                        )
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Button(
                            onClick = {
                                if (library.allTracks.isNotEmpty()) {
                                    onPlayTracks(library.allTracks, 0, s.contextAllSongs, false)
                                } else onRescan()
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = palette.accent,
                                contentColor = palette.onAccent
                            ),
                            shape = RoundedCornerShape(50),
                            contentPadding = PaddingValues(horizontal = 18.dp, vertical = 10.dp),
                            modifier = Modifier.testTag("home_play_all_btn")
                        ) {
                            Icon(
                                imageVector = if (library.allTracks.isNotEmpty()) Icons.Rounded.PlayArrow else Icons.Rounded.Refresh,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(if (library.allTracks.isNotEmpty()) s.actionListen else s.actionRefresh)
                        }

                        if (library.allTracks.isNotEmpty()) {
                            OutlinedButton(
                                onClick = {
                                    onPlayTracks(library.allTracks, 0, s.contextShuffled, true)
                                },
                                shape = RoundedCornerShape(50),
                                border = androidx.compose.foundation.BorderStroke(
                                    1.dp,
                                    palette.textPrimary.copy(alpha = 0.28f)
                                ),
                                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                                modifier = Modifier.testTag("home_shuffle_btn")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Shuffle,
                                    contentDescription = null,
                                    tint = palette.textPrimary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(s.actionMix, color = palette.textPrimary)
                            }
                        }
                    }
                }
                }
            }
        }

        // Quick Library Shortcuts (2x2 on phone, 4-column row on tablet)
        item(key = "shortcuts", contentType = "shortcuts") {
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 1040.dp)
                    .padding(horizontal = 20.dp)
            ) {
                if (maxWidth >= 620.dp) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        ShortcutTile(
                            title = s.tabAllSongs,
                            subtitle = "${library.allTracks.size}",
                            icon = Icons.Rounded.LibraryMusic,
                            onClick = { onOpenLibraryTab(0) },
                            modifier = Modifier.weight(1f)
                        )
                        ShortcutTile(
                            title = s.tabFavorites,
                            subtitle = "${library.favoriteTracks.size}",
                            icon = Icons.Rounded.Favorite,
                            onClick = { onOpenLibraryTab(4) },
                            modifier = Modifier.weight(1f)
                        )
                        ShortcutTile(
                            title = s.tabPlaylists,
                            subtitle = "${library.playlists.size}",
                            icon = Icons.Rounded.QueueMusic,
                            onClick = { onOpenLibraryTab(3) },
                            modifier = Modifier.weight(1f)
                        )
                        ShortcutTile(
                            title = s.tabRecent,
                            subtitle = "${library.recentTracks.size}",
                            icon = Icons.Rounded.History,
                            onClick = { onOpenLibraryTab(5) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                } else {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            ShortcutTile(
                                title = s.tabAllSongs,
                                subtitle = "${library.allTracks.size}",
                                icon = Icons.Rounded.LibraryMusic,
                                onClick = { onOpenLibraryTab(0) },
                                modifier = Modifier.weight(1f)
                            )
                            ShortcutTile(
                                title = s.tabFavorites,
                                subtitle = "${library.favoriteTracks.size}",
                                icon = Icons.Rounded.Favorite,
                                onClick = { onOpenLibraryTab(4) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            ShortcutTile(
                                title = s.tabPlaylists,
                                subtitle = "${library.playlists.size}",
                                icon = Icons.Rounded.QueueMusic,
                                onClick = { onOpenLibraryTab(3) },
                                modifier = Modifier.weight(1f)
                            )
                            ShortcutTile(
                                title = s.tabRecent,
                                subtitle = "${library.recentTracks.size}",
                                icon = Icons.Rounded.History,
                                onClick = { onOpenLibraryTab(5) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }
        }

        // Empty folder state
        if (library.allTracks.isEmpty()) {
            item(key = "empty_folder", contentType = "empty") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 1040.dp)
                        .padding(horizontal = 20.dp)
                        .clip(RoundedCornerShape(22.dp))
                        .background(palette.secondaryBackground)
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (scanState.isScanning) {
                        CircularProgressIndicator(color = palette.accent, modifier = Modifier.size(32.dp))
                    } else {
                        Box(
                            modifier = Modifier
                                .size(56.dp)
                                .clip(CircleShape)
                                .background(palette.accent.copy(alpha = 0.14f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Rounded.Album, contentDescription = null, tint = palette.accent, modifier = Modifier.size(28.dp))
                        }
                    }
                    Text(
                        text = if (scanState.isScanning) s.scanningFolder(scanState.scannedCount) else s.emptyFolderTitle,
                        style = MaterialTheme.typography.titleLarge,
                        color = palette.textPrimary
                    )
                    Text(
                        text = s.emptyFolderSubtitle,
                        style = MaterialTheme.typography.bodyMedium,
                        color = palette.textSecondary
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Button(
                            onClick = onRescan,
                            enabled = !scanState.isScanning,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = palette.accent,
                                contentColor = palette.onAccent
                            )
                        ) {
                            Text(s.actionRescan)
                        }
                        OutlinedButton(onClick = onChangeFolder) {
                            Text(s.actionChangeFolder, color = palette.textPrimary)
                        }
                    }
                }
            }
        }

        // Recently Played
        if (library.recentTracks.isNotEmpty()) {
            item(key = "recent_carousel", contentType = "carousel") {
                TrackCarouselSection(
                    title = s.sectionRecentlyPlayed,
                    tracks = library.recentTracks.take(12),
                    currentTrackKey = currentTrackKey,
                    onSeeAll = { onOpenLibraryTab(5) },
                    onTrackClick = { idx ->
                        onPlayTracks(library.recentTracks, idx, s.contextRecent, false)
                    }
                )
            }
        }

        // Favorites
        if (library.favoriteTracks.isNotEmpty()) {
            item(key = "favorites_carousel", contentType = "carousel") {
                TrackCarouselSection(
                    title = s.sectionFavoriteTracks,
                    tracks = library.favoriteTracks.take(12),
                    currentTrackKey = currentTrackKey,
                    onSeeAll = { onOpenLibraryTab(4) },
                    onTrackClick = { idx ->
                        onPlayTracks(library.favoriteTracks, idx, s.contextFavorites, false)
                    }
                )
            }
        }

        // Recently Added
        if (library.recentlyAddedTracks.isNotEmpty()) {
            item(key = "added_carousel", contentType = "carousel") {
                TrackCarouselSection(
                    title = s.sectionRecentlyAdded,
                    tracks = library.recentlyAddedTracks.take(12),
                    currentTrackKey = currentTrackKey,
                    onSeeAll = { onOpenLibraryTab(0) },
                    onTrackClick = { idx ->
                        onPlayTracks(library.recentlyAddedTracks, idx, s.contextAdded, false)
                    }
                )
            }
        }

        // Albums
        if (library.albums.isNotEmpty()) {
            item(key = "albums_carousel", contentType = "carousel") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 1040.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    SectionHeader(
                        title = s.tabAlbums,
                        onSeeAll = { onOpenLibraryTab(1) }
                    )
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 20.dp),
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        items(
                            items = library.albums.take(12),
                            key = { it.id },
                            contentType = { "album_card" }
                        ) { album ->
                            Column(
                                modifier = Modifier
                                    .width(148.dp)
                                    .clip(RoundedCornerShape(16.dp))
                                    .clickable { onOpenAlbum(album) },
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                ArtworkImage(
                                    artworkPath = album.artworkPath,
                                    contentDescription = album.name,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .aspectRatio(1f),
                                    shape = RoundedCornerShape(18.dp),
                                    showVinylFallback = true
                                )
                                Column {
                                    Text(
                                        text = album.name,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = palette.textPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = album.artist,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = palette.textSecondary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Playlists
        if (library.playlists.isNotEmpty()) {
            item(key = "playlists_carousel", contentType = "carousel") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 1040.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    SectionHeader(
                        title = s.tabPlaylists,
                        onSeeAll = { onOpenLibraryTab(3) }
                    )
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 20.dp),
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        items(
                            items = library.playlists,
                            key = { it.id },
                            contentType = { "playlist_card" }
                        ) { pl ->
                            Column(
                                modifier = Modifier
                                    .width(140.dp)
                                    .clip(RoundedCornerShape(16.dp))
                                    .clickable { onOpenPlaylist(pl) },
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                ArtworkImage(
                                    artworkPath = pl.artworkPath,
                                    contentDescription = pl.name,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .aspectRatio(1f),
                                    shape = RoundedCornerShape(18.dp)
                                )
                                Column {
                                    Text(
                                        text = pl.name,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = palette.textPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = s.tracksCountShort(pl.trackCount),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = palette.textSecondary
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ShortcutTile(
    title: String,
    subtitle: String,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = VerdantThemeTokens.palette
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(palette.secondaryBackground)
            .border(1.dp, palette.divider, RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(palette.accent.copy(alpha = 0.14f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = palette.accent,
                modifier = Modifier.size(19.dp)
            )
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                color = palette.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = palette.textSecondary
            )
        }
    }
}

@Composable
private fun SectionHeader(
    title: String,
    onSeeAll: () -> Unit
) {
    val palette = VerdantThemeTokens.palette
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            color = palette.textPrimary
        )
        Text(
            text = VerdantStringsCurrent.actionSeeAll,
            style = MaterialTheme.typography.labelLarge,
            color = palette.accent,
            modifier = Modifier
                .clip(RoundedCornerShape(8.dp))
                .clickable(onClick = onSeeAll)
                .padding(horizontal = 8.dp, vertical = 4.dp)
        )
    }
}

@Composable
private fun TrackCarouselSection(
    title: String,
    tracks: List<Track>,
    currentTrackKey: String?,
    onSeeAll: () -> Unit,
    onTrackClick: (Int) -> Unit
) {
    val palette = VerdantThemeTokens.palette
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .widthIn(max = 1040.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        SectionHeader(title = title, onSeeAll = onSeeAll)
        LazyRow(
            contentPadding = PaddingValues(horizontal = 20.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            items(
                count = tracks.size,
                key = { idx -> "${tracks[idx].trackKey}_$idx" },
                contentType = { "track_card" }
            ) { index ->
                val track = tracks[index]
                val isCurrent = track.trackKey == currentTrackKey
                Column(
                    modifier = Modifier
                        .width(136.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .clickable { onTrackClick(index) },
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ArtworkImage(
                        artworkPath = track.artworkPath,
                        contentDescription = track.title,
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(1f)
                            .border(
                                width = if (isCurrent) 2.dp else 0.dp,
                                color = if (isCurrent) palette.accent else Color.Transparent,
                                shape = RoundedCornerShape(16.dp)
                            ),
                        shape = RoundedCornerShape(16.dp)
                    )
                    Column {
                        Text(
                            text = track.title,
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = if (isCurrent) palette.accent else palette.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = track.artist,
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.textSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}
