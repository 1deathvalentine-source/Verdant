package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Sort
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import com.example.data.model.Album
import com.example.data.model.Artist
import com.example.data.model.LibrarySnapshot
import com.example.data.model.PlaylistSummary
import com.example.data.model.SortOrder
import com.example.data.model.Track
import com.example.i18n.VerdantStringsCurrent
import com.example.ui.components.ArtworkImage
import com.example.ui.components.TrackRow
import com.example.ui.theme.VerdantThemeTokens

@Composable
fun LibraryScreen(
    library: LibrarySnapshot,
    selectedTab: Int,
    onSelectTab: (Int) -> Unit,
    searchQuery: String,
    onSearchQueryChange: (String) -> Unit,
    sortOrder: SortOrder,
    onSortOrderChange: (SortOrder) -> Unit,
    currentTrackKey: String?,
    onPlayTracks: (List<Track>, Int, String) -> Unit,
    onToggleFavorite: (String) -> Unit,
    onPlayNext: (Track) -> Unit,
    onAddToQueue: (Track) -> Unit,
    onAddToPlaylist: (Track) -> Unit,
    onShowTrackInfo: (Track) -> Unit,
    onOpenAlbum: (Album) -> Unit,
    onOpenArtist: (Artist) -> Unit,
    onOpenPlaylist: (PlaylistSummary) -> Unit,
    onCreatePlaylistClick: () -> Unit,
    onRenamePlaylistClick: (PlaylistSummary) -> Unit,
    onDeletePlaylistClick: (PlaylistSummary) -> Unit,
    bottomPadding: PaddingValues,
    animationsEnabled: Boolean = true,
    searchFocusRequest: Int = 0,
    onSearchFocusConsumed: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val palette = VerdantThemeTokens.palette
    val s = VerdantStringsCurrent
    val libraryTabs = remember(s) {
        listOf(s.tabAllSongs, s.tabAlbums, s.tabArtists, s.tabPlaylists, s.tabFavorites, s.tabRecent)
    }
    var showSortMenu by remember { mutableStateOf(false) }
    val searchFocusRequester = remember { FocusRequester() }

    LaunchedEffect(searchFocusRequest) {
        if (searchFocusRequest > 0) {
            delay(if (animationsEnabled) 180L else 40L)
            runCatching { searchFocusRequester.requestFocus() }
            onSearchFocusConsumed()
        }
    }

    val q = remember(searchQuery) { searchQuery.trim().lowercase() }

    Box(modifier = modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 1080.dp)
                .align(Alignment.TopCenter)
        ) {
            // Header + Sort button
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 20.dp, end = 8.dp, top = 12.dp, bottom = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = s.navLibrary,
                    style = MaterialTheme.typography.displayMedium,
                    color = palette.textPrimary
                )
                Box {
                    IconButton(
                        onClick = { showSortMenu = true },
                        modifier = Modifier.testTag("library_sort_btn")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.Sort,
                            contentDescription = s.cdSort,
                            tint = palette.textPrimary
                        )
                    }
                    if (showSortMenu) {
                        DropdownMenu(
                            expanded = true,
                            onDismissRequest = { showSortMenu = false },
                            containerColor = palette.elevatedSurface
                        ) {
                            SortOrder.entries.forEach { order ->
                                val orderLabel = when (order) {
                                    SortOrder.TITLE -> s.sortTitle
                                    SortOrder.ARTIST -> s.sortArtist
                                    SortOrder.ALBUM -> s.sortAlbum
                                    SortOrder.RECENT -> s.sortRecent
                                }
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            text = orderLabel,
                                            color = if (order == sortOrder) palette.accent else palette.textPrimary,
                                            fontWeight = if (order == sortOrder) FontWeight.Bold else FontWeight.Normal
                                        )
                                    },
                                    onClick = {
                                        showSortMenu = false
                                        onSortOrderChange(order)
                                    }
                                )
                            }
                        }
                    }
                }
            }

            // Search bar
            OutlinedTextField(
                value = searchQuery,
                onValueChange = onSearchQueryChange,
                singleLine = true,
                placeholder = {
                    Text(
                        s.searchPlaceholder,
                        color = palette.textSecondary.copy(alpha = 0.7f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                leadingIcon = {
                    Icon(Icons.Rounded.Search, contentDescription = null, tint = palette.textSecondary)
                },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { onSearchQueryChange("") }) {
                            Icon(Icons.Rounded.Close, contentDescription = s.cdClear, tint = palette.textSecondary)
                        }
                    }
                },
                shape = RoundedCornerShape(16.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = palette.secondaryBackground,
                    unfocusedContainerColor = palette.secondaryBackground,
                    focusedBorderColor = palette.accent.copy(alpha = 0.65f),
                    unfocusedBorderColor = Color.Transparent,
                    focusedTextColor = palette.textPrimary,
                    unfocusedTextColor = palette.textPrimary,
                    cursorColor = palette.accent
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 6.dp)
                    .focusRequester(searchFocusRequester)
                    .testTag("library_search_input")
            )

            // Segmented filter chips
            LazyRow(
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                itemsIndexed(libraryTabs) { index, label ->
                    val selected = index == selectedTab
                    FilterChip(
                        selected = selected,
                        onClick = { onSelectTab(index) },
                        label = {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelMedium,
                                color = if (selected) palette.onAccent else palette.textPrimary
                            )
                        },
                        shape = RoundedCornerShape(50),
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = palette.accent,
                            containerColor = palette.secondaryBackground
                        ),
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = selected,
                            borderColor = palette.divider,
                            selectedBorderColor = palette.accent
                        ),
                        modifier = Modifier.testTag("library_tab_$index")
                    )
                }
            }

            // Tab Content with fast GPU directional slide + fade (no SizeTransform double layout)
            AnimatedContent(
                targetState = selectedTab,
                contentKey = { it },
                transitionSpec = {
                    val transform = if (!animationsEnabled) {
                        fadeIn(tween(0)).togetherWith(fadeOut(tween(0)))
                    } else {
                        val dir = if (targetState >= initialState) 1 else -1
                        (fadeIn(tween(180, easing = FastOutSlowInEasing)) +
                            slideInHorizontally(tween(200, easing = FastOutSlowInEasing)) { dir * (it / 12) })
                            .togetherWith(
                                fadeOut(tween(120, easing = FastOutSlowInEasing)) +
                                    slideOutHorizontally(tween(160, easing = FastOutSlowInEasing)) { -dir * (it / 16) }
                            )
                    }
                    transform.using(null)
                },
                label = "libraryTabTransition",
                modifier = Modifier.weight(1f)
            ) { tabIndex ->
                when (tabIndex) {
                0 -> {
                    val filteredTracks = remember(library.allTracks, q, sortOrder) {
                        val base = if (q.isEmpty()) library.allTracks else library.allTracks.filter {
                            it.title.contains(q, ignoreCase = true) ||
                                it.artist.contains(q, ignoreCase = true) ||
                                it.album.contains(q, ignoreCase = true)
                        }
                        when (sortOrder) {
                            SortOrder.TITLE -> base.sortedWith(compareBy<Track, String>(String.CASE_INSENSITIVE_ORDER) { it.title })
                            SortOrder.ARTIST -> base.sortedWith(
                                compareBy<Track, String>(String.CASE_INSENSITIVE_ORDER) { it.artist }
                                    .thenBy(String.CASE_INSENSITIVE_ORDER) { it.title }
                            )
                            SortOrder.ALBUM -> base.sortedWith(
                                compareBy<Track, String>(String.CASE_INSENSITIVE_ORDER) { it.album }
                                    .thenBy { it.trackNumber }
                            )
                            SortOrder.RECENT -> base.sortedByDescending { it.dateAddedMs }
                        }
                    }
                    TrackListContent(
                        tracks = filteredTracks,
                        emptyTitle = if (q.isEmpty()) s.emptyFolderTitle else s.emptySearchTitle,
                        emptySubtitle = if (q.isEmpty()) s.emptyFolderSubtitle else s.emptySearchSubtitle,
                        contextLabel = s.contextAllSongs,
                        currentTrackKey = currentTrackKey,
                        onPlayTracks = onPlayTracks,
                        onToggleFavorite = onToggleFavorite,
                        onPlayNext = onPlayNext,
                        onAddToQueue = onAddToQueue,
                        onAddToPlaylist = onAddToPlaylist,
                        onShowTrackInfo = onShowTrackInfo,
                        bottomPadding = bottomPadding
                    )
                }

                1 -> {
                    val filteredAlbums = remember(library.albums, q) {
                        if (q.isEmpty()) library.albums else library.albums.filter {
                            it.name.contains(q, ignoreCase = true) || it.artist.contains(q, ignoreCase = true)
                        }
                    }
                    if (filteredAlbums.isEmpty()) {
                        EmptyLibraryNotice(s.emptyAlbumsTitle, s.emptyAlbumsSubtitle)
                    } else {
                        LazyVerticalGrid(
                            columns = GridCells.Adaptive(minSize = 152.dp),
                            contentPadding = PaddingValues(
                                start = 20.dp,
                                end = 20.dp,
                                top = 8.dp,
                                bottom = bottomPadding.calculateBottomPadding() + 24.dp
                            ),
                            horizontalArrangement = Arrangement.spacedBy(14.dp),
                            verticalArrangement = Arrangement.spacedBy(18.dp)
                        ) {
                            items(
                                items = filteredAlbums,
                                key = { it.id },
                                contentType = { "album_card" }
                            ) { album ->
                                Column(
                                    modifier = Modifier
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
                                            text = s.albumMetaShort(album.artist, album.trackCount),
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

                2 -> {
                    val filteredArtists = remember(library.artists, q) {
                        if (q.isEmpty()) library.artists else library.artists.filter {
                            it.name.lowercase().contains(q)
                        }
                    }
                    if (filteredArtists.isEmpty()) {
                        EmptyLibraryNotice(s.emptyArtistsTitle, s.emptyArtistsSubtitle)
                    } else {
                        LazyColumn(
                            contentPadding = PaddingValues(
                                start = 12.dp,
                                end = 12.dp,
                                top = 8.dp,
                                bottom = bottomPadding.calculateBottomPadding() + 24.dp
                            ),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            items(
                                items = filteredArtists,
                                key = { it.id },
                                contentType = { "artist_row" }
                            ) { artist ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(14.dp))
                                        .clickable { onOpenArtist(artist) }
                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    if (!artist.artworkPath.isNullOrBlank()) {
                                        ArtworkImage(
                                            artworkPath = artist.artworkPath,
                                            contentDescription = artist.name,
                                            modifier = Modifier.size(52.dp),
                                            shape = CircleShape
                                        )
                                    } else {
                                        Box(
                                            modifier = Modifier
                                                .size(52.dp)
                                                .clip(CircleShape)
                                                .background(palette.elevatedSurface),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(Icons.Rounded.Person, contentDescription = null, tint = palette.accent)
                                        }
                                    }
                                    Spacer(modifier = Modifier.width(14.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = artist.name,
                                            style = MaterialTheme.typography.titleMedium,
                                            color = palette.textPrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = s.artistMeta(artist.albumCount, artist.trackCount),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = palette.textSecondary
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                3 -> {
                    val filteredPlaylists = remember(library.playlists, q) {
                        if (q.isEmpty()) library.playlists else library.playlists.filter {
                            it.name.lowercase().contains(q)
                        }
                    }
                    if (filteredPlaylists.isEmpty()) {
                        EmptyLibraryNotice(s.emptyPlaylistsTitle, s.emptyPlaylistsSubtitle)
                    } else {
                        LazyColumn(
                            contentPadding = PaddingValues(
                                start = 12.dp,
                                end = 12.dp,
                                top = 8.dp,
                                bottom = bottomPadding.calculateBottomPadding() + 88.dp
                            ),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            items(
                                items = filteredPlaylists,
                                key = { it.id },
                                contentType = { "playlist_row" }
                            ) { pl ->
                                var menuOpen by remember { mutableStateOf(false) }
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(16.dp))
                                        .background(palette.secondaryBackground.copy(alpha = 0.6f))
                                        .clickable { onOpenPlaylist(pl) }
                                        .padding(start = 12.dp, top = 10.dp, bottom = 10.dp, end = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    ArtworkImage(
                                        artworkPath = pl.artworkPath,
                                        contentDescription = pl.name,
                                        modifier = Modifier.size(56.dp),
                                        shape = RoundedCornerShape(12.dp)
                                    )
                                    Spacer(modifier = Modifier.width(14.dp))
                                    Column(modifier = Modifier.weight(1f)) {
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
                                    Box {
                                        IconButton(onClick = { menuOpen = true }) {
                                            Icon(Icons.Rounded.MoreVert, contentDescription = s.cdMore, tint = palette.textSecondary)
                                        }
                                        if (menuOpen) {
                                            DropdownMenu(
                                                expanded = true,
                                                onDismissRequest = { menuOpen = false },
                                                containerColor = palette.elevatedSurface
                                            ) {
                                                DropdownMenuItem(
                                                    text = { Text(s.rename, color = palette.textPrimary) },
                                                    onClick = {
                                                        menuOpen = false
                                                        onRenamePlaylistClick(pl)
                                                    }
                                                )
                                                DropdownMenuItem(
                                                    text = { Text(s.delete, color = MaterialTheme.colorScheme.error) },
                                                    onClick = {
                                                        menuOpen = false
                                                        onDeletePlaylistClick(pl)
                                                    }
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                4 -> {
                    val filteredFavorites = remember(library.favoriteTracks, q) {
                        if (q.isEmpty()) library.favoriteTracks else library.favoriteTracks.filter {
                            it.title.lowercase().contains(q) || it.artist.lowercase().contains(q) || it.album.lowercase().contains(q)
                        }
                    }
                    TrackListContent(
                        tracks = filteredFavorites,
                        emptyTitle = s.emptyFavoritesTitle,
                        emptySubtitle = s.emptyFavoritesSubtitle,
                        contextLabel = s.contextFavorites,
                        currentTrackKey = currentTrackKey,
                        onPlayTracks = onPlayTracks,
                        onToggleFavorite = onToggleFavorite,
                        onPlayNext = onPlayNext,
                        onAddToQueue = onAddToQueue,
                        onAddToPlaylist = onAddToPlaylist,
                        onShowTrackInfo = onShowTrackInfo,
                        bottomPadding = bottomPadding
                    )
                }

                5 -> {
                    val filteredRecent = remember(library.recentTracks, q) {
                        if (q.isEmpty()) library.recentTracks else library.recentTracks.filter {
                            it.title.lowercase().contains(q) || it.artist.lowercase().contains(q) || it.album.lowercase().contains(q)
                        }
                    }
                    TrackListContent(
                        tracks = filteredRecent,
                        emptyTitle = s.emptyRecentTitle,
                        emptySubtitle = s.emptyRecentSubtitle,
                        contextLabel = s.contextRecent,
                        currentTrackKey = currentTrackKey,
                        onPlayTracks = onPlayTracks,
                        onToggleFavorite = onToggleFavorite,
                        onPlayNext = onPlayNext,
                        onAddToQueue = onAddToQueue,
                        onAddToPlaylist = onAddToPlaylist,
                        onShowTrackInfo = onShowTrackInfo,
                        bottomPadding = bottomPadding
                    )
                }
                }
            }
        }

        AnimatedVisibility(
            visible = selectedTab == 3,
            enter = if (animationsEnabled) scaleIn(tween(200)) + fadeIn(tween(180)) else fadeIn(tween(0)),
            exit = if (animationsEnabled) scaleOut(tween(160)) + fadeOut(tween(140)) else fadeOut(tween(0)),
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 20.dp, bottom = bottomPadding.calculateBottomPadding() + 16.dp)
        ) {
            FloatingActionButton(
                onClick = onCreatePlaylistClick,
                containerColor = palette.accent,
                contentColor = palette.onAccent,
                modifier = Modifier.testTag("create_playlist_fab")
            ) {
                Icon(Icons.Rounded.Add, contentDescription = s.cdNewPlaylist)
            }
        }
    }
}

@Composable
private fun TrackListContent(
    tracks: List<Track>,
    emptyTitle: String,
    emptySubtitle: String,
    contextLabel: String,
    currentTrackKey: String?,
    onPlayTracks: (List<Track>, Int, String) -> Unit,
    onToggleFavorite: (String) -> Unit,
    onPlayNext: (Track) -> Unit,
    onAddToQueue: (Track) -> Unit,
    onAddToPlaylist: (Track) -> Unit,
    onShowTrackInfo: (Track) -> Unit,
    bottomPadding: PaddingValues
) {
    if (tracks.isEmpty()) {
        EmptyLibraryNotice(emptyTitle, emptySubtitle)
    } else {
        LazyColumn(
            contentPadding = PaddingValues(
                start = 8.dp,
                end = 8.dp,
                top = 4.dp,
                bottom = bottomPadding.calculateBottomPadding() + 24.dp
            ),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            itemsIndexed(
                items = tracks,
                key = { idx, t -> "${t.trackKey}_$idx" },
                contentType = { _, _ -> "track_row" }
            ) { index, track ->
                TrackRow(
                    track = track,
                    isCurrentTrack = track.trackKey == currentTrackKey,
                    onClick = { onPlayTracks(tracks, index, contextLabel) },
                    onToggleFavorite = { onToggleFavorite(track.trackKey) },
                    onPlayNext = { onPlayNext(track) },
                    onAddToQueue = { onAddToQueue(track) },
                    onAddToPlaylist = { onAddToPlaylist(track) },
                    onShowInfo = { onShowTrackInfo(track) }
                )
            }
        }
    }
}

@Composable
private fun EmptyLibraryNotice(title: String, subtitle: String) {
    val palette = VerdantThemeTokens.palette
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 32.dp, vertical = 56.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Box(
            modifier = Modifier
                .size(64.dp)
                .clip(CircleShape)
                .background(palette.accent.copy(alpha = 0.12f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(Icons.Rounded.MusicNote, contentDescription = null, tint = palette.accent, modifier = Modifier.size(30.dp))
        }
        Text(title, style = MaterialTheme.typography.titleLarge, color = palette.textPrimary)
        Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = palette.textSecondary)
    }
}
