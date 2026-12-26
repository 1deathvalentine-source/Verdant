package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.CreateNewFolder
import androidx.compose.material.icons.rounded.Equalizer
import androidx.compose.material.icons.rounded.Lyrics
import androidx.compose.material.icons.rounded.QueueMusic
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.data.model.PlaylistSummary
import com.example.data.model.Track
import com.example.data.model.formatDuration
import com.example.data.model.formatFileSize
import com.example.i18n.VerdantStringsCurrent
import com.example.playback.AudioEffectsState
import com.example.ui.theme.TimecodeTextStyle
import com.example.ui.theme.VerdantThemeTokens

@Composable
fun CreateFolderInstructionsDialog(
    onDismiss: () -> Unit,
    onPickFolderNow: () -> Unit
) {
    val palette = VerdantThemeTokens.palette
    val s = VerdantStringsCurrent
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = palette.elevatedSurface,
        icon = {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(palette.accent.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.CreateNewFolder,
                    contentDescription = null,
                    tint = palette.accent
                )
            }
        },
        title = {
            Text(
                text = s.createFolderTitle,
                color = palette.textPrimary,
                style = MaterialTheme.typography.headlineMedium
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = s.createFolderIntro,
                    color = palette.textSecondary,
                    style = MaterialTheme.typography.bodyMedium
                )
                listOf(
                    s.createFolderStep1,
                    s.createFolderStep2,
                    s.createFolderStep3,
                    s.createFolderStep4
                ).forEach { step ->
                    Text(
                        text = step,
                        color = palette.textPrimary,
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onDismiss()
                    onPickFolderNow()
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = palette.accent,
                    contentColor = palette.onAccent
                ),
                modifier = Modifier.testTag("dialog_pick_folder_now")
            ) {
                Text(s.createFolderPickNow)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(s.close, color = palette.textSecondary)
            }
        }
    )
}

@Composable
fun TextInputDialog(
    title: String,
    hint: String,
    initialValue: String = "",
    confirmText: String,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit
) {
    val palette = VerdantThemeTokens.palette
    var value by remember(initialValue) { mutableStateOf(initialValue) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = palette.elevatedSurface,
        title = { Text(title, color = palette.textPrimary) },
        text = {
            OutlinedTextField(
                value = value,
                onValueChange = { value = it },
                singleLine = true,
                placeholder = { Text(hint, color = palette.textSecondary.copy(alpha = 0.7f)) },
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = palette.accent,
                    unfocusedBorderColor = palette.divider,
                    focusedTextColor = palette.textPrimary,
                    unfocusedTextColor = palette.textPrimary,
                    cursorColor = palette.accent
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("dialog_text_input")
            )
        },
        confirmButton = {
            Button(
                onClick = {
                    if (value.isNotBlank()) {
                        onConfirm(value.trim())
                        onDismiss()
                    }
                },
                enabled = value.isNotBlank(),
                colors = ButtonDefaults.buttonColors(
                    containerColor = palette.accent,
                    contentColor = palette.onAccent
                ),
                modifier = Modifier.testTag("dialog_confirm_btn")
            ) {
                Text(confirmText)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(VerdantStringsCurrent.cancel, color = palette.textSecondary)
            }
        }
    )
}

@Composable
fun AddToPlaylistDialog(
    playlists: List<PlaylistSummary>,
    onDismiss: () -> Unit,
    onSelectPlaylist: (PlaylistSummary) -> Unit,
    onCreateNew: () -> Unit
) {
    val palette = VerdantThemeTokens.palette
    val s = VerdantStringsCurrent
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = palette.elevatedSurface,
        title = { Text(s.addToPlaylist, color = palette.textPrimary) },
        text = {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .clickable {
                            onDismiss()
                            onCreateNew()
                        }
                        .padding(vertical = 12.dp, horizontal = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(palette.accent.copy(alpha = 0.16f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, tint = palette.accent)
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(s.newPlaylistTitle, color = palette.accent, style = MaterialTheme.typography.titleMedium)
                }
                if (playlists.isNotEmpty()) {
                    HorizontalDivider(color = palette.divider, modifier = Modifier.padding(vertical = 6.dp))
                    LazyColumn(modifier = Modifier.fillMaxWidth().height((playlists.size * 58).coerceAtMost(260).dp)) {
                        items(playlists, key = { it.id }) { pl ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable {
                                        onSelectPlaylist(pl)
                                        onDismiss()
                                    }
                                    .padding(vertical = 10.dp, horizontal = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Rounded.QueueMusic, contentDescription = null, tint = palette.textSecondary)
                                Spacer(modifier = Modifier.width(12.dp))
                                Column {
                                    Text(pl.name, color = palette.textPrimary, style = MaterialTheme.typography.titleMedium)
                                    Text(
                                        s.tracksCountShort(pl.trackCount),
                                        color = palette.textSecondary,
                                        style = MaterialTheme.typography.bodySmall
                                    )
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(s.close, color = palette.textSecondary)
            }
        }
    )
}

@Composable
fun TrackInfoDialog(
    track: Track,
    onDismiss: () -> Unit
) {
    val palette = VerdantThemeTokens.palette
    val s = VerdantStringsCurrent
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = palette.elevatedSurface,
        title = { Text(s.infoTitle, color = palette.textPrimary) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                InfoRow(s.infoName, track.title)
                InfoRow(s.infoArtist, track.artist)
                InfoRow(s.infoAlbum, track.album)
                InfoRow(s.infoDuration, formatDuration(track.durationMs))
                InfoRow(s.infoFile, track.displayName)
                InfoRow(s.infoFormat, track.mimeType.substringAfter('/').uppercase())
                InfoRow(s.infoSize, formatFileSize(track.sizeBytes, s.mbUnit, s.gbUnit))
                if (track.bitrateKbps > 0) InfoRow(s.infoBitrate, "${track.bitrateKbps} ${s.kbpsUnit}")
                if (track.sampleRateHz > 0) InfoRow(s.infoSampleRate, "${track.sampleRateHz} ${s.hzUnit}")
                InfoRow(s.infoFolder, track.folderPath)
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(s.done, color = palette.accent)
            }
        }
    )
}

@Composable
private fun InfoRow(label: String, value: String) {
    val palette = VerdantThemeTokens.palette
    Column {
        Text(label, color = palette.textSecondary, style = MaterialTheme.typography.bodySmall)
        Text(value, color = palette.textPrimary, style = MaterialTheme.typography.bodyMedium)
    }
}

@Composable
fun SleepTimerDialog(
    remainingSeconds: Int?,
    onSelectMinutes: (Int?) -> Unit,
    onDismiss: () -> Unit
) {
    val palette = VerdantThemeTokens.palette
    val s = VerdantStringsCurrent
    val options = listOf(10, 15, 30, 45, 60, 90)
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = palette.elevatedSurface,
        icon = {
            Icon(Icons.Rounded.Bedtime, contentDescription = null, tint = palette.accent)
        },
        title = { Text(s.sleepTimerTitle, color = palette.textPrimary) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (remainingSeconds != null && remainingSeconds > 0) {
                    val m = remainingSeconds / 60
                    val sec = remainingSeconds % 60
                    Text(
                        text = s.sleepRemaining(String.format("%02d:%02d", m, sec)),
                        style = TimecodeTextStyle,
                        color = palette.accent,
                        modifier = Modifier.padding(bottom = 4.dp)
                    )
                }
                options.chunked(3).forEach { rowItems ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        rowItems.forEach { minutes ->
                            OutlinedButton(
                                onClick = {
                                    onSelectMinutes(minutes)
                                    onDismiss()
                                },
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Text(s.minUnit(minutes), color = palette.textPrimary, style = MaterialTheme.typography.labelMedium)
                            }
                        }
                    }
                }
                if (remainingSeconds != null) {
                    TextButton(
                        onClick = {
                            onSelectMinutes(null)
                            onDismiss()
                        },
                        modifier = Modifier.align(Alignment.CenterHorizontally)
                    ) {
                        Text(s.sleepDisable, color = MaterialTheme.colorScheme.error)
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(s.close, color = palette.textSecondary)
            }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LyricsBottomSheet(
    track: Track,
    onDismiss: () -> Unit
) {
    val palette = VerdantThemeTokens.palette
    val s = VerdantStringsCurrent
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = palette.secondaryBackground
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 28.dp, vertical = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(64.dp)
                    .clip(CircleShape)
                    .background(palette.accent.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Lyrics,
                    contentDescription = null,
                    tint = palette.accent,
                    modifier = Modifier.size(30.dp)
                )
            }
            Text(
                text = track.title,
                style = MaterialTheme.typography.titleLarge,
                color = palette.textPrimary,
                textAlign = TextAlign.Center
            )
            Text(
                text = track.artist,
                style = MaterialTheme.typography.bodyMedium,
                color = palette.textSecondary,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = s.lyricsUnavailableTitle,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                color = palette.textPrimary
            )
            Text(
                text = s.lyricsUnavailableBody,
                style = MaterialTheme.typography.bodyMedium,
                color = palette.textSecondary,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EqualizerBottomSheet(
    effectsState: AudioEffectsState,
    onToggleEnabled: (Boolean) -> Unit,
    onBandChange: (Short, Short) -> Unit,
    onReset: () -> Unit,
    onOpenSystemEq: (() -> Unit)?,
    onDismiss: () -> Unit
) {
    val palette = VerdantThemeTokens.palette
    val s = VerdantStringsCurrent
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = palette.secondaryBackground
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Equalizer, contentDescription = null, tint = palette.accent)
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(s.equalizerTitle, style = MaterialTheme.typography.headlineMedium, color = palette.textPrimary)
                }
                if (effectsState.eqAvailable) {
                    Switch(
                        checked = effectsState.eqEnabled,
                        onCheckedChange = onToggleEnabled,
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = palette.onAccent,
                            checkedTrackColor = palette.accent
                        )
                    )
                }
            }

            if (!effectsState.eqAvailable) {
                Text(
                    text = s.equalizerUnavailable,
                    style = MaterialTheme.typography.bodyMedium,
                    color = palette.textSecondary
                )
            } else {
                effectsState.bands.forEach { band ->
                    val db = band.levelMb / 100f
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            val bandLabel = if (band.centerFreqHz >= 1000) {
                                "${band.centerFreqHz / 1000} ${s.khzUnit}"
                            } else {
                                "${band.centerFreqHz} ${s.hzUnit}"
                            }
                            Text(bandLabel, color = palette.textPrimary, style = MaterialTheme.typography.labelLarge)
                            Text(
                                String.format("%+.1f %s", db, s.dbUnit),
                                color = palette.accent,
                                style = TimecodeTextStyle
                            )
                        }
                        if (band.maxMb > band.minMb) {
                            val minF = band.minMb.toFloat()
                            val maxF = band.maxMb.toFloat()
                            Slider(
                                value = band.levelMb.toFloat().coerceIn(minF, maxF),
                                onValueChange = { onBandChange(band.index, it.toInt().toShort()) },
                                valueRange = minF..maxF,
                                enabled = effectsState.eqEnabled,
                                colors = SliderDefaults.colors(
                                    thumbColor = palette.accent,
                                    activeTrackColor = palette.accent,
                                    inactiveTrackColor = palette.textPrimary.copy(alpha = 0.14f)
                                )
                            )
                        }
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onReset,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(s.reset, color = palette.textPrimary)
                    }
                    if (onOpenSystemEq != null) {
                        Button(
                            onClick = onOpenSystemEq,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = palette.accent,
                                contentColor = palette.onAccent
                            ),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(s.system)
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(18.dp))
        }
    }
}
