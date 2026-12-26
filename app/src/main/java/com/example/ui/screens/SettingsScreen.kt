package com.example.ui.screens

import android.content.Intent
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.Equalizer
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.SurroundSound
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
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
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.net.toUri
import com.example.data.model.AppSettings
import com.example.data.model.FolderAccessStatus
import com.example.data.model.RepeatMode
import com.example.data.model.ScanState
import com.example.data.model.formatFileSize
import com.example.i18n.AppLanguage
import com.example.i18n.VerdantStringsCurrent
import com.example.i18n.presetThemeName
import com.example.i18n.resolveAppLanguage
import com.example.ui.components.VerdantBrandMark
import com.example.ui.theme.VerdantPresets
import com.example.ui.theme.VerdantThemeConfig
import com.example.ui.theme.VerdantThemeTokens

@Composable
fun SettingsScreen(
    settings: AppSettings,
    customThemes: List<VerdantThemeConfig>,
    folderAccessStatus: FolderAccessStatus,
    scanState: ScanState,
    trackCount: Int,
    cacheSizeBytes: Long,
    audioOutputLabel: String,
    sleepTimerRemainingSec: Int?,
    onChangeFolder: () -> Unit,
    onRescanMusic: () -> Unit,
    onSelectTheme: (String) -> Unit,
    onOpenThemeStudio: () -> Unit,
    onToggleAnimations: (Boolean) -> Unit,
    onToggleLaunchAnimation: (Boolean) -> Unit,
    onToggleArtworkGlow: (Boolean) -> Unit,
    onToggleGapless: (Boolean) -> Unit,
    onCrossfadeChange: (Int) -> Unit,
    onToggleShuffleDefault: () -> Unit,
    onCycleRepeatDefault: () -> Unit,
    onToggleAudioFocus: (Boolean) -> Unit,
    onOpenSleepTimer: () -> Unit,
    onOpenEqualizer: () -> Unit,
    onToggleNormalization: (Boolean) -> Unit,
    onClearCache: () -> Unit,
    onResetSettings: () -> Unit,
    onSelectLanguage: (AppLanguage) -> Unit = {},
    bottomPadding: PaddingValues,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val palette = VerdantThemeTokens.palette
    val s = VerdantStringsCurrent
    var showResetConfirm by remember { mutableStateOf(false) }
    var showAboutDialog by remember { mutableStateOf(false) }
    var showLanguageDialog by remember { mutableStateOf(false) }

    val allThemes = remember(customThemes) { VerdantPresets.all + customThemes }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
        contentPadding = PaddingValues(
            top = 12.dp,
            bottom = bottomPadding.calculateBottomPadding() + 28.dp
        ),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        item {
            Text(
                text = s.settingsTitle,
                style = MaterialTheme.typography.displayMedium,
                color = palette.textPrimary,
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 840.dp)
                    .padding(horizontal = 20.dp)
            )
        }

        // 1. Music Folder Section
        item {
            SettingsGroupCard(title = s.sectionLibrary) {
                val statusColor = when (folderAccessStatus) {
                    FolderAccessStatus.ACCESSIBLE -> palette.accent
                    FolderAccessStatus.LOST -> MaterialTheme.colorScheme.error
                    FolderAccessStatus.NONE -> palette.textSecondary
                }
                val statusText = when (folderAccessStatus) {
                    FolderAccessStatus.ACCESSIBLE -> s.folderStatusOk
                    FolderAccessStatus.LOST -> s.folderStatusLost
                    FolderAccessStatus.NONE -> s.folderStatusNone
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = settings.musicFolderName ?: s.folderNotSelected,
                                style = MaterialTheme.typography.titleMedium,
                                color = palette.textPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = settings.musicFolderDisplayPath ?: s.folderPickHint,
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.textSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(statusColor.copy(alpha = 0.16f))
                                .padding(horizontal = 10.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = statusText,
                                style = MaterialTheme.typography.labelSmall,
                                color = statusColor
                            )
                        }
                    }

                    Text(
                        text = s.tracksInLibrary(trackCount),
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.textSecondary
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = onChangeFolder,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = palette.accent,
                                contentColor = palette.onAccent
                            ),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("settings_change_folder_btn")
                        ) {
                            Icon(Icons.Rounded.FolderOpen, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(s.actionChange)
                        }
                        OutlinedButton(
                            onClick = onRescanMusic,
                            enabled = !scanState.isScanning && folderAccessStatus == FolderAccessStatus.ACCESSIBLE,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("settings_rescan_btn")
                        ) {
                            if (scanState.isScanning) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(16.dp),
                                    strokeWidth = 2.dp,
                                    color = palette.accent
                                )
                            } else {
                                Icon(Icons.Rounded.Refresh, contentDescription = null, tint = palette.textPrimary, modifier = Modifier.size(18.dp))
                            }
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (scanState.isScanning) "${scanState.scannedCount}" else s.actionUpdate,
                                color = palette.textPrimary
                            )
                        }
                    }
                }
            }
        }

        // 2. Appearance Section
        item {
            SettingsGroupCard(title = s.sectionAppearance) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    VerdantBrandMark(
                        modifier = Modifier.size(44.dp),
                        showBadgeBackground = true,
                        cornerRadius = 12.dp
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = s.themeAndIconTitle,
                            style = MaterialTheme.typography.titleMedium,
                            color = palette.textPrimary
                        )
                        Text(
                            text = s.themeAndIconDesc,
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.textSecondary
                        )
                    }
                }
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(allThemes, key = { it.id }) { theme ->
                        ThemePresetChip(
                            theme = theme,
                            displayName = presetThemeName(theme.id, theme.name, s),
                            selected = theme.id == settings.activeThemeId,
                            onClick = { onSelectTheme(theme.id) }
                        )
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))
                SettingsRowItem(
                    icon = Icons.Rounded.Palette,
                    title = s.themeStudioTitle,
                    subtitle = s.themeStudioDesc,
                    onClick = onOpenThemeStudio,
                    modifier = Modifier.testTag("settings_open_theme_studio")
                )
                HorizontalDivider(color = palette.divider, modifier = Modifier.padding(horizontal = 16.dp))
                SettingsSwitchItem(
                    icon = Icons.Rounded.AutoAwesome,
                    title = s.uiAnimationsTitle,
                    subtitle = s.uiAnimationsDesc,
                    checked = settings.animationsEnabled,
                    onCheckedChange = onToggleAnimations
                )
                HorizontalDivider(color = palette.divider, modifier = Modifier.padding(horizontal = 16.dp))
                SettingsSwitchItem(
                    icon = Icons.Rounded.AutoAwesome,
                    title = s.launchAnimTitle,
                    subtitle = s.launchAnimDesc,
                    checked = settings.launchAnimationEnabled,
                    onCheckedChange = onToggleLaunchAnimation
                )
                HorizontalDivider(color = palette.divider, modifier = Modifier.padding(horizontal = 16.dp))
                SettingsSwitchItem(
                    icon = Icons.Rounded.GraphicEq,
                    title = s.artworkGlowTitle,
                    subtitle = s.artworkGlowDesc,
                    checked = settings.artworkGlowEnabled,
                    onCheckedChange = onToggleArtworkGlow
                )
            }
        }

        // 3. Playback Section
        item {
            SettingsGroupCard(title = s.sectionPlayback) {
                SettingsSwitchItem(
                    icon = Icons.Rounded.GraphicEq,
                    title = s.gaplessTitle,
                    subtitle = s.gaplessDesc,
                    checked = settings.gaplessPlayback,
                    onCheckedChange = onToggleGapless
                )
                HorizontalDivider(color = palette.divider, modifier = Modifier.padding(horizontal = 16.dp))
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(s.crossfadeTitle, style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
                        Text(
                            text = if (settings.crossfadeSeconds == 0) s.off else s.secondsShort(settings.crossfadeSeconds),
                            style = MaterialTheme.typography.labelLarge,
                            color = palette.accent
                        )
                    }
                    Slider(
                        value = settings.crossfadeSeconds.toFloat(),
                        onValueChange = { onCrossfadeChange(it.toInt()) },
                        valueRange = 0f..8f,
                        steps = 7,
                        colors = SliderDefaults.colors(
                            thumbColor = palette.accent,
                            activeTrackColor = palette.accent,
                            inactiveTrackColor = palette.textPrimary.copy(alpha = 0.14f)
                        )
                    )
                }
                HorizontalDivider(color = palette.divider, modifier = Modifier.padding(horizontal = 16.dp))
                SettingsRowItem(
                    icon = Icons.Rounded.Refresh,
                    title = s.repeatDefaultTitle,
                    subtitle = when (settings.repeatMode) {
                        RepeatMode.OFF -> s.repeatOff
                        RepeatMode.ALL -> s.repeatAll
                        RepeatMode.ONE -> s.repeatOne
                    },
                    onClick = onCycleRepeatDefault
                )
                HorizontalDivider(color = palette.divider, modifier = Modifier.padding(horizontal = 16.dp))
                SettingsSwitchItem(
                    icon = Icons.Rounded.SurroundSound,
                    title = s.shuffleTitle,
                    subtitle = s.shuffleDesc,
                    checked = settings.shuffleEnabled,
                    onCheckedChange = { onToggleShuffleDefault() }
                )
                HorizontalDivider(color = palette.divider, modifier = Modifier.padding(horizontal = 16.dp))
                SettingsSwitchItem(
                    icon = Icons.Rounded.Headphones,
                    title = s.audioFocusTitle,
                    subtitle = s.audioFocusDesc,
                    checked = settings.audioFocusEnabled,
                    onCheckedChange = onToggleAudioFocus
                )
                HorizontalDivider(color = palette.divider, modifier = Modifier.padding(horizontal = 16.dp))
                SettingsRowItem(
                    icon = Icons.Rounded.Bedtime,
                    title = s.sleepTimerTitle,
                    subtitle = if (sleepTimerRemainingSec != null) {
                        s.sleepActive(String.format("%02d:%02d", sleepTimerRemainingSec / 60, sleepTimerRemainingSec % 60))
                    } else s.repeatOff,
                    onClick = onOpenSleepTimer
                )
            }
        }

        // 4. Audio Section
        item {
            SettingsGroupCard(title = s.sectionAudio) {
                SettingsRowItem(
                    icon = Icons.Rounded.Equalizer,
                    title = s.equalizerTitle,
                    subtitle = s.equalizerDesc,
                    onClick = onOpenEqualizer,
                    modifier = Modifier.testTag("settings_equalizer_btn")
                )
                HorizontalDivider(color = palette.divider, modifier = Modifier.padding(horizontal = 16.dp))
                SettingsRowItem(
                    icon = Icons.Rounded.Headphones,
                    title = s.audioOutputTitle,
                    subtitle = audioOutputLabel,
                    onClick = {}
                )
                HorizontalDivider(color = palette.divider, modifier = Modifier.padding(horizontal = 16.dp))
                SettingsSwitchItem(
                    icon = Icons.Rounded.SurroundSound,
                    title = s.loudnessTitle,
                    subtitle = s.loudnessDesc,
                    checked = settings.loudnessNormalizationEnabled,
                    onCheckedChange = onToggleNormalization
                )
            }
        }

        // 5. General Section
        item {
            val currentLangSubtitle = if (settings.appLanguage == AppLanguage.SYSTEM) {
                "${s.languageSystemOption} (${resolveAppLanguage(AppLanguage.SYSTEM).nativeName})"
            } else {
                settings.appLanguage.nativeName
            }
            SettingsGroupCard(title = s.sectionGeneral) {
                SettingsRowItem(
                    icon = Icons.Rounded.Language,
                    title = s.languageTitle,
                    subtitle = currentLangSubtitle,
                    onClick = { showLanguageDialog = true },
                    modifier = Modifier.testTag("settings_language_btn")
                )
                HorizontalDivider(color = palette.divider, modifier = Modifier.padding(horizontal = 16.dp))
                SettingsRowItem(
                    icon = Icons.Rounded.CleaningServices,
                    title = s.clearCacheTitle,
                    subtitle = s.cacheUsed(formatFileSize(cacheSizeBytes, s.mbUnit, s.gbUnit)),
                    onClick = onClearCache
                )
                HorizontalDivider(color = palette.divider, modifier = Modifier.padding(horizontal = 16.dp))
                SettingsRowItem(
                    icon = Icons.Rounded.RestartAlt,
                    title = s.resetSettingsTitle,
                    subtitle = s.resetSettingsDesc,
                    onClick = { showResetConfirm = true }
                )
                HorizontalDivider(color = palette.divider, modifier = Modifier.padding(horizontal = 16.dp))
                SettingsRowItem(
                    icon = Icons.Rounded.Info,
                    title = s.aboutTitle,
                    subtitle = s.aboutSubtitle,
                    onClick = { showAboutDialog = true }
                )
            }
        }

        // 6. Creator Telegram card button at bottom
        item {
            val tgSky = Color(0xFF2AABEE)
            val tgDeep = Color(0xFF1E88C8)
            val tgLight = Color(0xFF6DD5FA)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 840.dp)
                    .padding(horizontal = 20.dp)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(22.dp))
                        .background(
                            Brush.horizontalGradient(
                                colors = listOf(
                                    Color(0xFF0E2333),
                                    Color(0xFF112C40),
                                    palette.secondaryBackground
                                )
                            )
                        )
                        .border(
                            width = 1.25.dp,
                            brush = Brush.horizontalGradient(
                                colors = listOf(
                                    tgSky.copy(alpha = 0.75f),
                                    tgLight.copy(alpha = 0.35f),
                                    palette.accent.copy(alpha = 0.45f)
                                )
                            ),
                            shape = RoundedCornerShape(22.dp)
                        )
                        .clickable {
                            val tgIntent = Intent(Intent.ACTION_VIEW, "https://t.me/Xinyora".toUri()).apply {
                                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                            }
                            runCatching {
                                context.startActivity(tgIntent)
                            }.onFailure {
                                Toast.makeText(
                                    context,
                                    s.creatorTelegramError,
                                    Toast.LENGTH_SHORT
                                ).show()
                            }
                        }
                        .testTag("settings_creator_telegram_btn")
                        .padding(horizontal = 16.dp, vertical = 14.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        // Luminous Telegram paper-plane badge
                        Box(
                            modifier = Modifier
                                .size(50.dp)
                                .clip(CircleShape)
                                .background(tgSky.copy(alpha = 0.16f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(CircleShape)
                                    .background(
                                        Brush.linearGradient(
                                            colors = listOf(tgLight, tgSky, tgDeep)
                                        )
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.Send,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier
                                        .size(20.dp)
                                        .rotate(-22f)
                                )
                            }
                        }

                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = s.creatorTelegramTitle,
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 0.2.sp
                                ),
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = s.creatorTelegramSubtitle,
                                style = MaterialTheme.typography.bodySmall.copy(
                                    fontWeight = FontWeight.Medium
                                ),
                                color = tgLight,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(Color.White.copy(alpha = 0.08f))
                                .border(1.dp, tgSky.copy(alpha = 0.35f), CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                                contentDescription = s.creatorTelegramTitle,
                                tint = tgLight,
                                modifier = Modifier.size(17.dp)
                            )
                        }
                    }
                }
            }
        }
    }

    if (showResetConfirm) {
        AlertDialog(
            onDismissRequest = { showResetConfirm = false },
            containerColor = palette.elevatedSurface,
            title = { Text(s.resetConfirmTitle, color = palette.textPrimary) },
            text = {
                Text(
                    s.resetConfirmBody,
                    color = palette.textSecondary
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showResetConfirm = false
                        onResetSettings()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = palette.accent, contentColor = palette.onAccent)
                ) { Text(s.reset) }
            },
            dismissButton = {
                TextButton(onClick = { showResetConfirm = false }) {
                    Text(s.cancel, color = palette.textSecondary)
                }
            }
        )
    }

    if (showLanguageDialog) {
        AlertDialog(
            onDismissRequest = { showLanguageDialog = false },
            containerColor = palette.elevatedSurface,
            icon = {
                Icon(Icons.Rounded.Language, contentDescription = null, tint = palette.accent)
            },
            title = { Text(s.languageDialogTitle, color = palette.textPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    AppLanguage.entries.forEach { lang ->
                        val selected = lang == settings.appLanguage
                        val label = if (lang == AppLanguage.SYSTEM) {
                            "${s.languageSystemOption} (${resolveAppLanguage(AppLanguage.SYSTEM).nativeName})"
                        } else {
                            lang.nativeName
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (selected) palette.accent.copy(alpha = 0.14f) else Color.Transparent)
                                .clickable {
                                    onSelectLanguage(lang)
                                    showLanguageDialog = false
                                }
                                .padding(horizontal = 14.dp, vertical = 12.dp)
                                .testTag("lang_option_${lang.code}"),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal
                                ),
                                color = if (selected) palette.accent else palette.textPrimary
                            )
                            if (selected) {
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = null,
                                    tint = palette.accent,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showLanguageDialog = false }) {
                    Text(s.close, color = palette.textSecondary)
                }
            }
        )
    }

    if (showAboutDialog) {
        AlertDialog(
            onDismissRequest = { showAboutDialog = false },
            containerColor = palette.elevatedSurface,
            title = { Text("VERDANT", color = palette.accent, style = MaterialTheme.typography.headlineMedium) },
            text = {
                Text(
                    s.aboutBody,
                    color = palette.textPrimary
                )
            },
            confirmButton = {
                TextButton(onClick = { showAboutDialog = false }) {
                    Text(s.done, color = palette.accent)
                }
            }
        )
    }
}

@Composable
private fun ThemePresetChip(
    theme: VerdantThemeConfig,
    displayName: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    val palette = VerdantThemeTokens.palette
    Column(
        modifier = Modifier
            .width(108.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(theme.secondaryBackground)
            .border(
                width = if (selected) 2.dp else 1.dp,
                color = if (selected) palette.accent else palette.divider,
                shape = RoundedCornerShape(16.dp)
            )
            .clickable(onClick = onClick)
            .padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(38.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(
                    Brush.linearGradient(
                        colors = listOf(theme.background, theme.gradientEnd)
                    )
                ),
            contentAlignment = Alignment.Center
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(18.dp)
                        .clip(CircleShape)
                        .background(theme.accent)
                )
                Box(
                    modifier = Modifier
                        .size(12.dp)
                        .clip(CircleShape)
                        .background(theme.secondaryAccent)
                )
            }
            if (selected) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(4.dp)
                        .size(16.dp)
                        .clip(CircleShape)
                        .background(palette.accent),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Check,
                        contentDescription = null,
                        tint = palette.onAccent,
                        modifier = Modifier.size(11.dp)
                    )
                }
            }
        }
        Text(
            text = displayName,
            style = MaterialTheme.typography.labelMedium,
            color = if (selected) palette.accent else Color.White,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun SettingsGroupCard(
    title: String,
    content: @Composable () -> Unit
) {
    val palette = VerdantThemeTokens.palette
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .widthIn(max = 840.dp)
            .padding(horizontal = 20.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = title.uppercase(),
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
            color = palette.accent,
            modifier = Modifier.padding(start = 4.dp)
        )
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(20.dp))
                .background(palette.secondaryBackground)
                .border(1.dp, palette.divider, RoundedCornerShape(20.dp))
        ) {
            content()
        }
    }
}

@Composable
private fun SettingsRowItem(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = VerdantThemeTokens.palette
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Icon(icon, contentDescription = null, tint = palette.accent, modifier = Modifier.size(22.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = palette.textSecondary)
        }
    }
}

@Composable
private fun SettingsSwitchItem(
    icon: ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    val palette = VerdantThemeTokens.palette
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Icon(icon, contentDescription = null, tint = palette.accent, modifier = Modifier.size(22.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = palette.textSecondary)
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = palette.onAccent,
                checkedTrackColor = palette.accent
            )
        )
    }
}
