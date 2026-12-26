package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.Track
import com.example.data.model.formatDuration
import com.example.i18n.VerdantStringsCurrent
import com.example.ui.components.ArtworkImage
import com.example.ui.components.TrackRow
import com.example.ui.theme.VerdantThemeTokens

@Composable
fun CollectionDetailScreen(
    title: String,
    subtitle: String,
    artworkPath: String?,
    tracks: List<Track>,
    currentTrackKey: String?,
    showPlaylistActions: Boolean = false,
    onBack: () -> Unit,
    onPlayTracks: (List<Track>, Int, String, Boolean) -> Unit,
    onToggleFavorite: (String) -> Unit,
    onPlayNext: (Track) -> Unit,
    onAddToQueue: (Track) -> Unit,
    onAddToPlaylist: (Track) -> Unit,
    onShowTrackInfo: (Track) -> Unit,
    onRenamePlaylist: (() -> Unit)? = null,
    onDeletePlaylist: (() -> Unit)? = null,
    onRemoveFromPlaylist: ((Track) -> Unit)? = null,
    bottomPadding: PaddingValues,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)
    val palette = VerdantThemeTokens.palette
    val s = VerdantStringsCurrent
    val totalDur = tracks.sumOf { it.durationMs }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(palette.background),
        horizontalAlignment = Alignment.CenterHorizontally,
        contentPadding = PaddingValues(bottom = bottomPadding.calculateBottomPadding() + 28.dp)
    ) {
        item {
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                palette.accent.copy(alpha = 0.22f),
                                palette.background
                            )
                        )
                    )
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                contentAlignment = Alignment.Center
            ) {
                val isWide = maxWidth >= 640.dp
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 960.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        IconButton(onClick = onBack) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = s.back,
                                tint = palette.textPrimary
                            )
                        }
                        if (showPlaylistActions) {
                            Row {
                                if (onRenamePlaylist != null) {
                                    IconButton(onClick = onRenamePlaylist) {
                                        Icon(Icons.Rounded.Edit, contentDescription = s.rename, tint = palette.textPrimary)
                                    }
                                }
                                if (onDeletePlaylist != null) {
                                    IconButton(onClick = onDeletePlaylist) {
                                        Icon(Icons.Rounded.Delete, contentDescription = s.delete, tint = MaterialTheme.colorScheme.error)
                                    }
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    if (isWide) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(28.dp)
                        ) {
                            ArtworkImage(
                                artworkPath = artworkPath,
                                contentDescription = title,
                                modifier = Modifier.size(210.dp),
                                shape = RoundedCornerShape(26.dp),
                                showVinylFallback = true
                            )
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = title,
                                    style = MaterialTheme.typography.displaySmall,
                                    color = palette.textPrimary,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = s.detailMeta(subtitle, tracks.size) + if (totalDur > 0L) " · ${formatDuration(totalDur)}" else "",
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = palette.textSecondary
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                if (tracks.isNotEmpty()) {
                                    Row(
                                        modifier = Modifier.widthIn(max = 380.dp),
                                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        Button(
                                            onClick = { onPlayTracks(tracks, 0, title, false) },
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = palette.accent,
                                                contentColor = palette.onAccent
                                            ),
                                            shape = RoundedCornerShape(50),
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(48.dp)
                                        ) {
                                            Icon(Icons.Rounded.PlayArrow, contentDescription = null)
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text(s.actionListen)
                                        }

                                        OutlinedButton(
                                            onClick = { onPlayTracks(tracks, 0, title, true) },
                                            shape = RoundedCornerShape(50),
                                            border = androidx.compose.foundation.BorderStroke(1.dp, palette.textPrimary.copy(alpha = 0.25f)),
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(48.dp)
                                        ) {
                                            Icon(Icons.Rounded.Shuffle, contentDescription = null, tint = palette.textPrimary)
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text(s.actionMix, color = palette.textPrimary)
                                        }
                                    }
                                }
                            }
                        }
                    } else {
                        ArtworkImage(
                            artworkPath = artworkPath,
                            contentDescription = title,
                            modifier = Modifier.size(196.dp),
                            shape = RoundedCornerShape(24.dp),
                            showVinylFallback = true
                        )

                        Spacer(modifier = Modifier.height(16.dp))

                        Text(
                            text = title,
                            style = MaterialTheme.typography.headlineLarge,
                            color = palette.textPrimary,
                            textAlign = TextAlign.Center,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = s.detailMeta(subtitle, tracks.size) + if (totalDur > 0L) " · ${formatDuration(totalDur)}" else "",
                            style = MaterialTheme.typography.bodyMedium,
                            color = palette.textSecondary,
                            textAlign = TextAlign.Center
                        )

                        Spacer(modifier = Modifier.height(18.dp))

                        if (tracks.isNotEmpty()) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 8.dp),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Button(
                                    onClick = { onPlayTracks(tracks, 0, title, false) },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = palette.accent,
                                        contentColor = palette.onAccent
                                    ),
                                    shape = RoundedCornerShape(50),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                ) {
                                    Icon(Icons.Rounded.PlayArrow, contentDescription = null)
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(s.actionListen)
                                }

                                OutlinedButton(
                                    onClick = { onPlayTracks(tracks, 0, title, true) },
                                    shape = RoundedCornerShape(50),
                                    border = androidx.compose.foundation.BorderStroke(1.dp, palette.textPrimary.copy(alpha = 0.25f)),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                ) {
                                    Icon(Icons.Rounded.Shuffle, contentDescription = null, tint = palette.textPrimary)
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(s.actionMix, color = palette.textPrimary)
                                }
                            }
                        }
                    }
                }
            }
        }

        if (tracks.isEmpty()) {
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(32.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = s.detailEmptyCollection,
                        style = MaterialTheme.typography.bodyLarge,
                        color = palette.textSecondary
                    )
                }
            }
        } else {
            itemsIndexed(tracks, key = { idx, t -> "${t.trackKey}_$idx" }) { index, track ->
                TrackRow(
                    track = track,
                    isCurrentTrack = track.trackKey == currentTrackKey,
                    onClick = { onPlayTracks(tracks, index, title, false) },
                    onToggleFavorite = { onToggleFavorite(track.trackKey) },
                    onPlayNext = { onPlayNext(track) },
                    onAddToQueue = { onAddToQueue(track) },
                    onAddToPlaylist = { onAddToPlaylist(track) },
                    onShowInfo = { onShowTrackInfo(track) },
                    onRemoveFromPlaylist = onRemoveFromPlaylist?.let { cb -> { cb(track) } },
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 960.dp)
                        .padding(horizontal = 8.dp)
                )
            }
        }
    }
}
