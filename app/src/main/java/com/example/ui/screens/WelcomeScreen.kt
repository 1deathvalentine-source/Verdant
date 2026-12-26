package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CreateNewFolder
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import coil.size.Precision
import com.example.R
import com.example.data.model.FolderAccessStatus
import com.example.data.model.ScanState
import com.example.i18n.VerdantStringsCurrent
import com.example.ui.components.CreateFolderInstructionsDialog
import com.example.ui.components.VerdantBrandMark
import com.example.ui.theme.VerdantThemeTokens

@Composable
fun WelcomeScreen(
    folderAccessStatus: FolderAccessStatus,
    scanState: ScanState,
    onChooseExistingFolder: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = VerdantThemeTokens.palette
    val s = VerdantStringsCurrent
    var showCreateInstructions by remember { mutableStateOf(false) }

    val context = LocalContext.current
    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_welcome_hero_1798174865783)
    } else null
    val heroImageRequest = remember(context) {
        ImageRequest.Builder(context)
            .data(R.drawable.img_welcome_hero_1798174865783)
            .size(960, 720)
            .precision(Precision.INEXACT)
            .allowRgb565(true)
            .crossfade(false)
            .build()
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(palette.background)
    ) {
        // Editorial dark vinyl turntable hero image filling upper canvas
        AsyncImage(
            model = heroImageRequest,
            contentDescription = null,
            placeholder = previewPainter,
            error = previewPainter,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxWidth()
                .height(480.dp)
                .align(Alignment.TopCenter)
        )

        // Atmospheric obsidian gradient vignette dissolving artwork into bottom controls
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0.0f to Color.Black.copy(alpha = 0.25f),
                        0.32f to Color.Transparent,
                        0.55f to palette.background.copy(alpha = 0.86f),
                        0.76f to palette.background,
                        1.0f to palette.background
                    )
                )
        )

        // Subtle emerald glow halo
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.radialGradient(
                        colors = listOf(
                            palette.accent.copy(alpha = 0.14f),
                            Color.Transparent
                        ),
                        radius = 700f
                    )
                )
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 24.dp, vertical = 20.dp)
                .widthIn(max = 520.dp)
                .align(Alignment.Center),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Minimal brand mark at top
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                VerdantBrandMark(
                    modifier = Modifier.size(30.dp),
                    showBadgeBackground = true,
                    cornerRadius = 9.dp
                )
                Text(
                    text = "VERDANT",
                    style = MaterialTheme.typography.labelLarge.copy(
                        letterSpacing = 3.sp,
                        fontWeight = FontWeight.ExtraBold
                    ),
                    color = palette.textPrimary
                )
            }

            // Bottom action stack
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                val badgeText = if (folderAccessStatus == FolderAccessStatus.LOST) {
                    s.welcomeBadgeLost
                } else {
                    s.welcomeBadge
                }

                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(
                            if (folderAccessStatus == FolderAccessStatus.LOST) {
                                MaterialTheme.colorScheme.error.copy(alpha = 0.18f)
                            } else {
                                palette.accent.copy(alpha = 0.14f)
                            }
                        )
                        .border(
                            1.dp,
                            if (folderAccessStatus == FolderAccessStatus.LOST) {
                                MaterialTheme.colorScheme.error.copy(alpha = 0.45f)
                            } else {
                                palette.accent.copy(alpha = 0.32f)
                            },
                            RoundedCornerShape(50)
                        )
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = badgeText,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (folderAccessStatus == FolderAccessStatus.LOST) {
                            MaterialTheme.colorScheme.error
                        } else {
                            palette.accent
                        }
                    )
                }

                Text(
                    text = if (folderAccessStatus == FolderAccessStatus.LOST) {
                        s.welcomeTitleLost
                    } else {
                        s.welcomeTitle
                    },
                    style = MaterialTheme.typography.displayLarge,
                    color = palette.textPrimary
                )

                Text(
                    text = if (folderAccessStatus == FolderAccessStatus.LOST) {
                        s.welcomeDescLost
                    } else {
                        s.welcomeDesc
                    },
                    style = MaterialTheme.typography.bodyLarge,
                    color = palette.textSecondary
                )

                AnimatedVisibility(visible = scanState.isScanning) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(palette.elevatedSurface)
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            strokeWidth = 2.5.dp,
                            color = palette.accent
                        )
                        Text(
                            text = s.scanningFolder(scanState.scannedCount),
                            style = MaterialTheme.typography.bodyMedium,
                            color = palette.textPrimary
                        )
                    }
                }

                Spacer(modifier = Modifier.height(4.dp))

                Button(
                    onClick = onChooseExistingFolder,
                    enabled = !scanState.isScanning,
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = palette.accent,
                        contentColor = palette.onAccent
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp)
                        .testTag("welcome_choose_folder_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.FolderOpen,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = if (folderAccessStatus == FolderAccessStatus.LOST) {
                            s.welcomeChooseFolderAgain
                        } else {
                            s.welcomeChooseFolder
                        },
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                    )
                }

                OutlinedButton(
                    onClick = { showCreateInstructions = true },
                    enabled = !scanState.isScanning,
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = palette.textPrimary),
                    border = androidx.compose.foundation.BorderStroke(1.dp, palette.divider.copy(alpha = 0.22f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("welcome_create_folder_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CreateNewFolder,
                        contentDescription = null,
                        tint = palette.accent,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = s.welcomeCreateFolder,
                        style = MaterialTheme.typography.labelLarge
                    )
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.MusicNote,
                        contentDescription = null,
                        tint = palette.textSecondary.copy(alpha = 0.65f),
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = s.welcomeBottomNote,
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.textSecondary.copy(alpha = 0.65f)
                    )
                }
            }
        }
    }

    if (showCreateInstructions) {
        CreateFolderInstructionsDialog(
            onDismiss = { showCreateInstructions = false },
            onPickFolderNow = onChooseExistingFolder
        )
    }
}
