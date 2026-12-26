package com.example.ui.screens

import android.graphics.Color as AndroidColor
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.i18n.VerdantStrings
import com.example.i18n.VerdantStringsCurrent
import com.example.ui.components.TextInputDialog
import com.example.ui.components.VerdantBrandMark
import com.example.ui.theme.TimecodeTextStyle
import com.example.ui.theme.VerdantPresets
import com.example.ui.theme.VerdantThemeConfig
import com.example.ui.theme.VerdantThemeTokens
import com.example.ui.theme.contrastingOnColor
import com.example.ui.theme.toHexString
import com.example.ui.theme.toUnsignedArgbLong

private enum class ThemeColorTarget {
    ACCENT,
    SECONDARY,
    BACKGROUND,
    SURFACE,
    GRADIENT;

    fun label(s: VerdantStrings): String = when (this) {
        ACCENT -> s.studioTargetAccent
        SECONDARY -> s.studioTargetSecondary
        BACKGROUND -> s.studioTargetBackground
        SURFACE -> s.studioTargetSurface
        GRADIENT -> s.studioTargetGradient
    }
}

private val QuickAccentSwatches = listOf(
    Color(0xFF20E879),
    Color(0xFF00E5B0),
    Color(0xFF3FA2FF),
    Color(0xFF7B6BFF),
    Color(0xFFB06BFF),
    Color(0xFFFF4567),
    Color(0xFFFF8A2B),
    Color(0xFFFFD147),
    Color(0xFFF4F6F5)
)

@Composable
fun CustomThemeStudioScreen(
    currentTheme: VerdantThemeConfig,
    savedThemes: List<VerdantThemeConfig>,
    onBack: () -> Unit,
    onApplyTheme: (VerdantThemeConfig) -> Unit,
    onSaveTheme: (VerdantThemeConfig) -> Unit,
    onRenameTheme: (String, String) -> Unit,
    onDeleteTheme: (String) -> Unit,
    onSelectThemeId: (String) -> Unit,
    onRestoreDefault: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)
    val palette = VerdantThemeTokens.palette
    val s = VerdantStringsCurrent

    var draft by remember(currentTheme.id) { mutableStateOf(currentTheme) }
    var target by remember { mutableStateOf(ThemeColorTarget.ACCENT) }
    var showSaveDialog by remember { mutableStateOf(false) }
    var renamingTheme by remember { mutableStateOf<VerdantThemeConfig?>(null) }

    val activeColor = when (target) {
        ThemeColorTarget.ACCENT -> draft.accent
        ThemeColorTarget.SECONDARY -> draft.secondaryAccent
        ThemeColorTarget.BACKGROUND -> draft.background
        ThemeColorTarget.SURFACE -> draft.secondaryBackground
        ThemeColorTarget.GRADIENT -> draft.gradientEnd
    }

    var hue by remember(target) {
        val arr = FloatArray(3)
        AndroidColor.colorToHSV(activeColor.toArgb(), arr)
        mutableFloatStateOf(arr[0])
    }
    var sat by remember(target) {
        val arr = FloatArray(3)
        AndroidColor.colorToHSV(activeColor.toArgb(), arr)
        mutableFloatStateOf(arr[1])
    }
    var value by remember(target) {
        val arr = FloatArray(3)
        AndroidColor.colorToHSV(activeColor.toArgb(), arr)
        mutableFloatStateOf(arr[2])
    }

    fun updateDraftColor(color: Color) {
        val hex = color.toUnsignedArgbLong()
        draft = when (target) {
            ThemeColorTarget.ACCENT -> draft.copy(accentHex = hex)
            ThemeColorTarget.SECONDARY -> draft.copy(secondaryAccentHex = hex)
            ThemeColorTarget.BACKGROUND -> draft.copy(backgroundHex = hex)
            ThemeColorTarget.SURFACE -> draft.copy(
                secondaryBackgroundHex = hex,
                elevatedSurfaceHex = Color(
                    red = (color.red + 0.04f).coerceAtMost(1f),
                    green = (color.green + 0.04f).coerceAtMost(1f),
                    blue = (color.blue + 0.04f).coerceAtMost(1f)
                ).toUnsignedArgbLong()
            )
            ThemeColorTarget.GRADIENT -> draft.copy(gradientEndHex = hex)
        }
    }

    val previewCard: @Composable () -> Unit = {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(24.dp))
                .background(
                    if (draft.gradientEnabled) {
                        Brush.linearGradient(listOf(draft.background, draft.gradientEnd))
                    } else {
                        Brush.linearGradient(listOf(draft.background, draft.background))
                    }
                )
                .border(1.dp, draft.accent.copy(alpha = 0.35f), RoundedCornerShape(24.dp))
                .padding(18.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        VerdantBrandMark(
                            modifier = Modifier.size(32.dp),
                            accentColor = draft.accent,
                            backgroundColor = draft.background,
                            showBadgeBackground = true,
                            cornerRadius = 9.dp
                        )
                        Text(
                            text = s.studioPreview,
                            style = MaterialTheme.typography.labelSmall,
                            color = draft.accent
                        )
                    }
                    Text(
                        text = activeColor.toHexString(),
                        style = TimecodeTextStyle,
                        color = Color.White.copy(alpha = 0.8f)
                    )
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(draft.secondaryBackground)
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(Color(0xFF0A0C0B))
                            .border(1.5.dp, draft.accent.copy(alpha = 0.6f), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .size(20.dp)
                                .clip(CircleShape)
                                .background(draft.accent),
                            contentAlignment = Alignment.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(6.dp)
                                    .clip(CircleShape)
                                    .background(Color(0xFF080A09))
                            )
                        }
                    }

                    Column(modifier = Modifier.weight(1f)) {
                        Text(s.studioSampleTrack, color = Color.White, style = MaterialTheme.typography.titleMedium)
                        Text("VERDANT Studio", color = draft.textSecondary, style = MaterialTheme.typography.bodySmall)
                        Spacer(modifier = Modifier.height(6.dp))
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(4.dp)
                                .clip(RoundedCornerShape(50))
                                .background(Color.White.copy(alpha = 0.14f))
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(0.62f)
                                    .height(4.dp)
                                    .clip(RoundedCornerShape(50))
                                    .background(
                                        Brush.horizontalGradient(listOf(draft.secondaryAccent, draft.accent))
                                    )
                            )
                        }
                    }

                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(draft.accent),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.PlayArrow,
                            contentDescription = null,
                            tint = contrastingOnColor(draft.accent)
                        )
                    }
                }
            }
        }
    }

    val targetChips: @Composable () -> Unit = {
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(ThemeColorTarget.entries) { item ->
                val selected = item == target
                FilterChip(
                    selected = selected,
                    onClick = { target = item },
                    label = {
                        Text(
                            item.label(s),
                            color = if (selected) palette.onAccent else palette.textPrimary
                        )
                    },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = palette.accent,
                        containerColor = palette.secondaryBackground
                    )
                )
            }
        }
    }

    val colorPickerSection: @Composable (Boolean) -> Unit = { wide ->
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            val pureHueColor = Color.hsv(hue.coerceIn(0f, 360f), 1f, 1f)

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(if (wide) 220.dp else 176.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .pointerInput(target) {
                        detectTapGestures { offset ->
                            val newS = (offset.x / size.width).coerceIn(0f, 1f)
                            val newV = 1f - (offset.y / size.height).coerceIn(0f, 1f)
                            sat = newS
                            value = newV
                            updateDraftColor(Color.hsv(hue, newS, newV))
                        }
                    }
                    .pointerInput(target) {
                        detectDragGestures { change, _ ->
                            change.consume()
                            val newS = (change.position.x / size.width).coerceIn(0f, 1f)
                            val newV = 1f - (change.position.y / size.height).coerceIn(0f, 1f)
                            sat = newS
                            value = newV
                            updateDraftColor(Color.hsv(hue, newS, newV))
                        }
                    }
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    drawRect(brush = Brush.horizontalGradient(listOf(Color.White, pureHueColor)))
                    drawRect(brush = Brush.verticalGradient(listOf(Color.Transparent, Color.Black)))
                    val cx = sat * size.width
                    val cy = (1f - value) * size.height
                    drawCircle(
                        color = Color.White,
                        radius = 14f,
                        center = Offset(cx, cy),
                        style = Stroke(width = 3.5f)
                    )
                    drawCircle(
                        color = Color.Black.copy(alpha = 0.45f),
                        radius = 16.5f,
                        center = Offset(cx, cy),
                        style = Stroke(width = 1.5f)
                    )
                }
            }

            val hueColors = remember {
                listOf(Color.Red, Color.Yellow, Color.Green, Color.Cyan, Color.Blue, Color.Magenta, Color.Red)
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(34.dp)
                    .clip(RoundedCornerShape(50))
                    .pointerInput(target) {
                        detectTapGestures { offset ->
                            val newH = ((offset.x / size.width) * 360f).coerceIn(0f, 360f)
                            hue = newH
                            updateDraftColor(Color.hsv(newH, sat, value))
                        }
                    }
                    .pointerInput(target) {
                        detectDragGestures { change, _ ->
                            change.consume()
                            val newH = ((change.position.x / size.width) * 360f).coerceIn(0f, 360f)
                            hue = newH
                            updateDraftColor(Color.hsv(newH, sat, value))
                        }
                    }
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    drawRect(brush = Brush.horizontalGradient(hueColors))
                    val tx = (hue / 360f) * size.width
                    drawCircle(
                        color = Color.White,
                        radius = size.height * 0.42f,
                        center = Offset(tx.coerceIn(18f, size.width - 18f), size.height / 2f),
                        style = Stroke(width = 4f)
                    )
                }
            }

            LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                items(QuickAccentSwatches) { swatch ->
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(swatch)
                            .border(
                                width = if (swatch.toHexString() == activeColor.toHexString()) 2.5.dp else 1.dp,
                                color = Color.White.copy(alpha = 0.6f),
                                shape = CircleShape
                            )
                            .clickable {
                                val arr = FloatArray(3)
                                AndroidColor.colorToHSV(swatch.toArgb(), arr)
                                hue = arr[0]
                                sat = arr[1]
                                value = arr[2]
                                updateDraftColor(swatch)
                            }
                    )
                }
            }
        }
    }

    val gradientAndActions: @Composable () -> Unit = {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(palette.secondaryBackground)
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(s.studioGradientToggle, style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
                Switch(
                    checked = draft.gradientEnabled,
                    onCheckedChange = { draft = draft.copy(gradientEnabled = it) },
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = palette.onAccent,
                        checkedTrackColor = palette.accent
                    )
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = { onApplyTheme(draft) },
                    modifier = Modifier.weight(1f).height(50.dp),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Text(s.apply, color = palette.textPrimary)
                }
                Button(
                    onClick = { showSaveDialog = true },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = palette.accent,
                        contentColor = palette.onAccent
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp)
                        .testTag("studio_save_theme_btn"),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(Icons.Rounded.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(s.save)
                }
            }
        }
    }

    val savedThemesSection: @Composable () -> Unit = {
        if (savedThemes.isNotEmpty()) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = s.studioSavedThemes,
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = palette.accent
                )
                savedThemes.forEach { saved ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(palette.secondaryBackground)
                            .border(
                                1.dp,
                                if (saved.id == currentTheme.id) palette.accent else palette.divider,
                                RoundedCornerShape(16.dp)
                            )
                            .clickable {
                                draft = saved
                                onSelectThemeId(saved.id)
                            }
                            .padding(start = 14.dp, end = 4.dp, top = 8.dp, bottom = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(28.dp)
                                .clip(CircleShape)
                                .background(saved.accent)
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = saved.name,
                            style = MaterialTheme.typography.titleMedium,
                            color = palette.textPrimary,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(onClick = { renamingTheme = saved }) {
                            Icon(Icons.Rounded.Edit, contentDescription = s.rename, tint = palette.textSecondary, modifier = Modifier.size(20.dp))
                        }
                        IconButton(onClick = { onDeleteTheme(saved.id) }) {
                            Icon(Icons.Rounded.Delete, contentDescription = s.delete, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(20.dp))
                        }
                    }
                }
            }
        }
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(palette.background)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        val isWide = maxWidth >= 720.dp

        if (isWide) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 1120.dp)
                    .align(Alignment.TopCenter)
                    .padding(horizontal = 24.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(18.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = onBack) {
                            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = s.back, tint = palette.textPrimary)
                        }
                        Text(s.themeStudioTitle, style = MaterialTheme.typography.headlineLarge, color = palette.textPrimary)
                    }
                    IconButton(
                        onClick = {
                            draft = VerdantPresets.EmeraldBlack
                            onRestoreDefault()
                        }
                    ) {
                        Icon(Icons.Rounded.RestartAlt, contentDescription = s.studioRestoreDefault, tint = palette.accent)
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(24.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(18.dp)
                    ) {
                        previewCard()
                        gradientAndActions()
                        savedThemesSection()
                        Spacer(modifier = Modifier.height(16.dp))
                    }
                    Column(
                        modifier = Modifier
                            .weight(1.05f)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        targetChips()
                        colorPickerSection(true)
                        Spacer(modifier = Modifier.height(16.dp))
                    }
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(18.dp)
            ) {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(onClick = onBack) {
                                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = s.back, tint = palette.textPrimary)
                            }
                            Text(s.themeStudioTitle, style = MaterialTheme.typography.headlineLarge, color = palette.textPrimary)
                        }
                        IconButton(
                            onClick = {
                                draft = VerdantPresets.EmeraldBlack
                                onRestoreDefault()
                            }
                        ) {
                            Icon(Icons.Rounded.RestartAlt, contentDescription = s.studioRestoreDefault, tint = palette.accent)
                        }
                    }
                }
                item { previewCard() }
                item { targetChips() }
                item { colorPickerSection(false) }
                item { gradientAndActions() }
                if (savedThemes.isNotEmpty()) {
                    item { savedThemesSection() }
                }
            }
        }
    }

    if (showSaveDialog) {
        TextInputDialog(
            title = s.studioSaveTitle,
            hint = s.studioNameHint,
            initialValue = if (draft.isCustom) draft.name else s.studioDefaultName,
            confirmText = s.save,
            onDismiss = { showSaveDialog = false },
            onConfirm = { newName ->
                val newTheme = draft.copy(
                    id = "custom_${System.currentTimeMillis()}",
                    name = newName,
                    isCustom = true
                )
                draft = newTheme
                onSaveTheme(newTheme)
            }
        )
    }

    renamingTheme?.let { t ->
        TextInputDialog(
            title = s.studioRenameTitle,
            hint = s.newNameHint,
            initialValue = t.name,
            confirmText = s.save,
            onDismiss = { renamingTheme = null },
            onConfirm = { newName -> onRenameTheme(t.id, newName) }
        )
    }
}
