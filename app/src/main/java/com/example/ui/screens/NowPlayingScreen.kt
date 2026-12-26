package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Lyrics
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.RepeatMode
import com.example.data.model.Track
import com.example.data.model.formatDuration
import com.example.i18n.VerdantStringsCurrent
import com.example.playback.PlaybackProgress
import com.example.playback.PlaybackUiState
import com.example.ui.components.AnimatedVinylRecord
import com.example.ui.theme.TimecodeTextStyle
import com.example.ui.theme.VerdantThemeTokens
import kotlinx.coroutines.flow.StateFlow

@Composable
fun NowPlayingScreen(
    playbackState: PlaybackUiState,
    progressFlow: StateFlow<PlaybackProgress>,
    ambientArtworkColor: Color?,
    artworkGlowEnabled: Boolean,
    animationsEnabled: Boolean,
    onDismiss: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onNext: () -> Unit,
    onPrevious: () -> Unit,
    onSeekTo: (Long) -> Unit,
    onToggleShuffle: () -> Unit,
    onCycleRepeat: () -> Unit,
    onToggleFavorite: (String) -> Unit,
    onOpenQueue: () -> Unit,
    onOpenSleepTimer: () -> Unit,
    onOpenLyrics: () -> Unit,
    onOpenTrackInfo: (Track) -> Unit,
    onAddToPlaylist: (Track) -> Unit,
    onVolumeChange: (Float) -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onDismiss)

    val palette = VerdantThemeTokens.palette
    val s = VerdantStringsCurrent
    val track = playbackState.currentTrack
    var showMoreMenu by remember { mutableStateOf(false) }
    var showVolumeSlider by remember { mutableStateOf(false) }

    val targetGlow = if (artworkGlowEnabled && ambientArtworkColor != null) {
        ambientArtworkColor.copy(alpha = 0.36f)
    } else if (palette.gradientEnabled) {
        palette.accent.copy(alpha = 0.18f)
    } else {
        Color.Transparent
    }
    val glowColor by animateColorAsState(
        targetValue = targetGlow,
        animationSpec = tween(if (animationsEnabled) 700 else 0),
        label = "ambientArtworkGlow"
    )

    val playButtonScale by animateFloatAsState(
        targetValue = if (playbackState.isPlaying) 1.03f else 0.96f,
        animationSpec = spring(dampingRatio = 0.55f, stiffness = 360f),
        label = "playScale"
    )

    var dragAccum by remember { mutableFloatStateOf(0f) }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(palette.background)
            .pointerInput(Unit) {
                detectVerticalDragGestures(
                    onDragEnd = {
                        if (dragAccum > 180f) onDismiss()
                        dragAccum = 0f
                    },
                    onDragCancel = { dragAccum = 0f },
                    onVerticalDrag = { _, dragAmount ->
                        if (dragAmount > 0f) dragAccum += dragAmount
                    }
                )
            }
    ) {
        // Dynamic album artwork / theme radial ambient background
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.radialGradient(
                        colors = listOf(
                            glowColor,
                            palette.gradientEnd.copy(alpha = if (palette.gradientEnabled) 0.55f else 0f),
                            palette.background
                        ),
                        radius = 1200f
                    )
                )
        )

        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            val isWide = maxWidth >= 680.dp

            val topBar: @Composable () -> Unit = {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("player_dismiss_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.KeyboardArrowDown,
                            contentDescription = s.cdCollapsePlayer,
                            tint = palette.textPrimary,
                            modifier = Modifier.size(30.dp)
                        )
                    }

                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(
                            text = s.nowPlayingLabel,
                            style = MaterialTheme.typography.labelSmall.copy(color = palette.textSecondary)
                        )
                        Text(
                            text = playbackState.contextLabel,
                            style = MaterialTheme.typography.labelLarge,
                            color = palette.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = onOpenQueue,
                            modifier = Modifier.testTag("player_queue_btn")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.QueueMusic,
                                contentDescription = s.cdQueue,
                                tint = palette.textPrimary
                            )
                        }
                        Box {
                            IconButton(
                                onClick = { showMoreMenu = true },
                                modifier = Modifier.testTag("player_more_btn")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.MoreHoriz,
                                    contentDescription = s.cdMore,
                                    tint = palette.textPrimary
                                )
                            }
                            DropdownMenu(
                                expanded = showMoreMenu,
                                onDismissRequest = { showMoreMenu = false },
                                containerColor = palette.elevatedSurface
                            ) {
                                if (track != null) {
                                    DropdownMenuItem(
                                        text = { Text(s.addToPlaylist, color = palette.textPrimary) },
                                        onClick = {
                                            showMoreMenu = false
                                            onAddToPlaylist(track)
                                        }
                                    )
                                    DropdownMenuItem(
                                        text = { Text(s.fileInfo, color = palette.textPrimary) },
                                        onClick = {
                                            showMoreMenu = false
                                            onOpenTrackInfo(track)
                                        }
                                    )
                                }
                                DropdownMenuItem(
                                    text = { Text(s.sleepTimerTitle, color = palette.textPrimary) },
                                    onClick = {
                                        showMoreMenu = false
                                        onOpenSleepTimer()
                                    }
                                )
                            }
                        }
                    }
                }
            }

            val controlsSection: @Composable () -> Unit = {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(if (isWide) 16.dp else 12.dp)
                ) {
                    // Song metadata row + Favorite
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = track?.title ?: s.noActiveTrack,
                                style = if (isWide) MaterialTheme.typography.displaySmall else MaterialTheme.typography.headlineLarge,
                                color = palette.textPrimary,
                                maxLines = if (isWide) 2 else 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = track?.artist ?: s.chooseTrackPrompt,
                                style = MaterialTheme.typography.titleMedium,
                                color = palette.accent,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (track != null) {
                                Text(
                                    text = track.album,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = palette.textSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        if (track != null) {
                            IconButton(
                                onClick = { onToggleFavorite(track.trackKey) },
                                modifier = Modifier.testTag("player_favorite_btn")
                            ) {
                                Icon(
                                    imageVector = if (track.isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                                    contentDescription = s.cdFavorite,
                                    tint = if (track.isFavorite) palette.accent else palette.textSecondary,
                                    modifier = Modifier.size(28.dp)
                                )
                            }
                        }
                    }

                    // Seek bar + timecodes isolated in leaf composable
                    PlayerSeekSection(
                        progressFlow = progressFlow,
                        onSeekTo = onSeekTo
                    )

                    // Primary transport controls
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(
                            onClick = onToggleShuffle,
                            modifier = Modifier.testTag("player_shuffle_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Shuffle,
                                contentDescription = s.cdShuffle,
                                tint = if (playbackState.shuffleEnabled) palette.accent else palette.textSecondary,
                                modifier = Modifier.size(24.dp)
                            )
                        }

                        IconButton(
                            onClick = onPrevious,
                            modifier = Modifier.testTag("player_prev_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.SkipPrevious,
                                contentDescription = s.cdPrevious,
                                tint = palette.textPrimary,
                                modifier = Modifier.size(36.dp)
                            )
                        }

                        Box(
                            modifier = Modifier
                                .size(if (isWide) 78.dp else 72.dp)
                                .scale(playButtonScale)
                                .clip(CircleShape)
                                .background(
                                    Brush.linearGradient(
                                        colors = listOf(palette.accent, palette.secondaryAccent)
                                    )
                                )
                                .clickable(onClick = onTogglePlayPause)
                                .testTag("player_play_pause_btn"),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (playbackState.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                contentDescription = if (playbackState.isPlaying) s.cdPause else s.cdPlay,
                                tint = palette.onAccent,
                                modifier = Modifier.size(if (isWide) 40.dp else 36.dp)
                            )
                        }

                        IconButton(
                            onClick = onNext,
                            modifier = Modifier.testTag("player_next_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.SkipNext,
                                contentDescription = s.cdNext,
                                tint = palette.textPrimary,
                                modifier = Modifier.size(36.dp)
                            )
                        }

                        IconButton(
                            onClick = onCycleRepeat,
                            modifier = Modifier.testTag("player_repeat_btn")
                        ) {
                            Icon(
                                imageVector = if (playbackState.repeatMode == RepeatMode.ONE) {
                                    Icons.Rounded.RepeatOne
                                } else {
                                    Icons.Rounded.Repeat
                                },
                                contentDescription = s.cdRepeat,
                                tint = if (playbackState.repeatMode != RepeatMode.OFF) palette.accent else palette.textSecondary,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                    }

                    // Inline expandable volume control (always visible on wide screens)
                    AnimatedVisibility(
                        visible = showVolumeSlider || isWide,
                        enter = fadeIn() + expandVertically(),
                        exit = fadeOut() + shrinkVertically()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .background(palette.elevatedSurface.copy(alpha = 0.72f))
                                .padding(horizontal = 14.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.VolumeUp,
                                contentDescription = null,
                                tint = palette.accent,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Slider(
                                value = playbackState.mediaVolume,
                                onValueChange = onVolumeChange,
                                colors = SliderDefaults.colors(
                                    thumbColor = palette.accent,
                                    activeTrackColor = palette.accent,
                                    inactiveTrackColor = palette.textPrimary.copy(alpha = 0.14f)
                                ),
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    // Utility action strip
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 2.dp),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (!isWide) {
                            IconButton(
                                onClick = { showVolumeSlider = !showVolumeSlider },
                                modifier = Modifier.testTag("player_volume_toggle")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.VolumeUp,
                                    contentDescription = s.cdVolume,
                                    tint = if (showVolumeSlider) palette.accent else palette.textSecondary
                                )
                            }
                        }

                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .clickable(onClick = onOpenSleepTimer)
                                .padding(horizontal = 12.dp, vertical = 10.dp)
                                .testTag("player_sleep_timer_btn"),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            val timerSec = playbackState.sleepTimerRemainingSec
                            Icon(
                                imageVector = Icons.Rounded.Bedtime,
                                contentDescription = s.cdSleepTimer,
                                tint = if (timerSec != null) palette.accent else palette.textSecondary,
                                modifier = Modifier.size(22.dp)
                            )
                            if (timerSec != null) {
                                Text(
                                    text = String.format("%02d:%02d", timerSec / 60, timerSec % 60),
                                    style = TimecodeTextStyle.copy(fontWeight = FontWeight.SemiBold),
                                    color = palette.accent
                                )
                            }
                        }

                        IconButton(
                            onClick = onOpenLyrics,
                            modifier = Modifier.testTag("player_lyrics_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Lyrics,
                                contentDescription = s.cdLyrics,
                                tint = palette.textSecondary
                            )
                        }

                        IconButton(
                            onClick = { if (track != null) onOpenTrackInfo(track) },
                            enabled = track != null,
                            modifier = Modifier.testTag("player_info_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Info,
                                contentDescription = s.fileInfo,
                                tint = palette.textSecondary
                            )
                        }
                    }
                }
            }

            if (isWide) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 32.dp, vertical = 14.dp)
                        .widthIn(max = 1140.dp)
                        .align(Alignment.Center),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    topBar()
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(44.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .padding(vertical = 12.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            AnimatedVinylRecord(
                                trackKey = track?.trackKey,
                                artworkPath = track?.artworkPath,
                                isPlaying = playbackState.isPlaying,
                                animationsEnabled = animationsEnabled,
                                showTonearm = true,
                                modifier = Modifier
                                    .fillMaxWidth(0.92f)
                                    .widthIn(max = 420.dp)
                            )
                        }
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .widthIn(max = 460.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            controlsSection()
                        }
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                }
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 22.dp, vertical = 10.dp)
                        .widthIn(max = 540.dp)
                        .align(Alignment.Center),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    topBar()

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .padding(vertical = 8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        AnimatedVinylRecord(
                            trackKey = track?.trackKey,
                            artworkPath = track?.artworkPath,
                            isPlaying = playbackState.isPlaying,
                            animationsEnabled = animationsEnabled,
                            showTonearm = true,
                            modifier = Modifier
                                .fillMaxWidth(0.94f)
                                .widthIn(max = 350.dp)
                        )
                    }

                    controlsSection()
                }
            }
        }
    }
}

@Composable
private fun PlayerSeekSection(
    progressFlow: StateFlow<PlaybackProgress>,
    onSeekTo: (Long) -> Unit
) {
    val palette = VerdantThemeTokens.palette
    val progressState by progressFlow.collectAsStateWithLifecycle()
    var isSeeking by remember { mutableStateOf(false) }
    var seekFraction by remember { mutableFloatStateOf(0f) }

    val durationMs = progressState.durationMs
    val positionMs = progressState.positionMs
    val progress = if (isSeeking) {
        seekFraction
    } else if (durationMs > 0L) {
        (positionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f)
    } else {
        0f
    }

    Column(modifier = Modifier.fillMaxWidth()) {
        Slider(
            value = progress,
            onValueChange = {
                isSeeking = true
                seekFraction = it
            },
            onValueChangeFinished = {
                val targetMs = (seekFraction * durationMs).toLong()
                isSeeking = false
                onSeekTo(targetMs)
            },
            colors = SliderDefaults.colors(
                thumbColor = palette.accent,
                activeTrackColor = palette.accent,
                inactiveTrackColor = palette.textPrimary.copy(alpha = 0.14f)
            ),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("player_seek_bar")
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            val shownPos = if (isSeeking) {
                (seekFraction * durationMs).toLong()
            } else positionMs
            Text(
                text = formatDuration(shownPos),
                style = TimecodeTextStyle,
                color = palette.textSecondary
            )
            Text(
                text = formatDuration(durationMs),
                style = TimecodeTextStyle,
                color = palette.textSecondary
            )
        }
    }
}
