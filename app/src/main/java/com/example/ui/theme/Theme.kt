package com.example.ui.theme

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

@Immutable
data class VerdantPalette(
    val background: Color,
    val secondaryBackground: Color,
    val elevatedSurface: Color,
    val accent: Color,
    val onAccent: Color,
    val secondaryAccent: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val divider: Color,
    val gradientEnabled: Boolean,
    val gradientEnd: Color
)

val LocalVerdantPalette = staticCompositionLocalOf {
    VerdantPalette(
        background = VerdantObsidian,
        secondaryBackground = VerdantSurface,
        elevatedSurface = VerdantElevated,
        accent = VerdantEmerald,
        onAccent = Color(0xFF080A09),
        secondaryAccent = VerdantJade,
        textPrimary = VerdantTextPrimary,
        textSecondary = VerdantTextSecondary,
        divider = Color.White.copy(alpha = 0.08f),
        gradientEnabled = true,
        gradientEnd = Color(0xFF0D2115)
    )
}

object VerdantThemeTokens {
    val palette: VerdantPalette
        @Composable
        @ReadOnlyComposable
        get() = LocalVerdantPalette.current
}

private val VerdantShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

@Composable
fun VerdantTheme(
    config: VerdantThemeConfig = VerdantPresets.EmeraldBlack,
    animationsEnabled: Boolean = true,
    lowEndDevice: Boolean = false,
    content: @Composable () -> Unit
) {
    val shouldAnimate = animationsEnabled && !lowEndDevice
    val bg: Color
    val secBg: Color
    val elevated: Color
    val accent: Color
    val secAccent: Color
    val txtPrimary: Color
    val txtSecondary: Color
    val gradEnd: Color

    if (shouldAnimate) {
        val animSpec = tween<Color>(durationMillis = 200)
        bg = animateColorAsState(config.background, animSpec, label = "bg").value
        secBg = animateColorAsState(config.secondaryBackground, animSpec, label = "secBg").value
        elevated = animateColorAsState(config.elevatedSurface, animSpec, label = "elevated").value
        accent = animateColorAsState(config.accent, animSpec, label = "accent").value
        secAccent = animateColorAsState(config.secondaryAccent, animSpec, label = "secAccent").value
        txtPrimary = animateColorAsState(config.textPrimary, animSpec, label = "txtPrimary").value
        txtSecondary = animateColorAsState(config.textSecondary, animSpec, label = "txtSecondary").value
        gradEnd = animateColorAsState(config.gradientEnd, animSpec, label = "gradEnd").value
    } else {
        bg = config.background
        secBg = config.secondaryBackground
        elevated = config.elevatedSurface
        accent = config.accent
        secAccent = config.secondaryAccent
        txtPrimary = config.textPrimary
        txtSecondary = config.textSecondary
        gradEnd = config.gradientEnd
    }
    val onAccent = contrastingOnColor(accent)

    val palette = remember(
        bg, secBg, elevated, accent, onAccent, secAccent, txtPrimary, txtSecondary, config.gradientEnabled, gradEnd
    ) {
        VerdantPalette(
            background = bg,
            secondaryBackground = secBg,
            elevatedSurface = elevated,
            accent = accent,
            onAccent = onAccent,
            secondaryAccent = secAccent,
            textPrimary = txtPrimary,
            textSecondary = txtSecondary,
            divider = txtPrimary.copy(alpha = 0.08f),
            gradientEnabled = config.gradientEnabled,
            gradientEnd = gradEnd
        )
    }

    val colorScheme = remember(bg, secBg, elevated, accent, onAccent, secAccent, txtPrimary, txtSecondary) {
        darkColorScheme(
            primary = accent,
            onPrimary = onAccent,
            primaryContainer = secAccent.copy(alpha = 0.28f),
            onPrimaryContainer = txtPrimary,
            secondary = secAccent,
            onSecondary = contrastingOnColor(secAccent),
            secondaryContainer = elevated,
            onSecondaryContainer = txtPrimary,
            tertiary = accent,
            background = bg,
            onBackground = txtPrimary,
            surface = secBg,
            onSurface = txtPrimary,
            surfaceVariant = elevated,
            onSurfaceVariant = txtSecondary,
            outline = txtSecondary.copy(alpha = 0.25f),
            outlineVariant = txtPrimary.copy(alpha = 0.08f),
            error = VerdantDanger,
            onError = Color.White
        )
    }

    CompositionLocalProvider(LocalVerdantPalette provides palette) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = VerdantTypography,
            shapes = VerdantShapes,
            content = content
        )
    }
}
