package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.ui.theme.VerdantThemeTokens

/**
 * Displays the user's VERDANT headphones + play emblem dynamically tinted to match the active theme.
 */
@Composable
fun VerdantBrandMark(
    modifier: Modifier = Modifier,
    accentColor: Color = VerdantThemeTokens.palette.accent,
    backgroundColor: Color = VerdantThemeTokens.palette.background,
    showBadgeBackground: Boolean = false,
    cornerRadius: Dp = 8.dp
) {
    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(R.drawable.ic_verdant_logo_mask)
    } else null

    val containerModifier = if (showBadgeBackground) {
        modifier
            .clip(RoundedCornerShape(cornerRadius))
            .background(backgroundColor)
            .border(1.dp, accentColor.copy(alpha = 0.28f), RoundedCornerShape(cornerRadius))
            .padding(4.dp)
    } else {
        modifier
    }

    Box(modifier = containerModifier, contentAlignment = Alignment.Center) {
        AsyncImage(
            model = R.drawable.ic_verdant_logo_mask,
            contentDescription = "VERDANT",
            placeholder = previewPainter,
            error = previewPainter,
            colorFilter = ColorFilter.tint(accentColor),
            contentScale = ContentScale.Fit,
            modifier = Modifier.fillMaxSize()
        )
    }
}
