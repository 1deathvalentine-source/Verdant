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
    content: @Composable () -> Unit
) {
    val animDuration = if (animationsEnabled) 380 else 0
    val animSpec = tween<Color>(durationMillis = animDuration)

    val bg by animateColorAsState(config.background, animSpec, label = "bg")
    val secBg by animateColorAsState(config.secondaryBackground, animSpec, label = "secBg")
    val elevated by animateColorAsState(config.elevatedSurface, animSpec, label = "elevated")
    val accent by animateColorAsState(config.accent, animSpec, label = "accent")
    val secAccent by animateColorAsState(config.secondaryAccent, animSpec, label = "secAccent")
    val txtPrimary by animateColorAsState(config.textPrimary, animSpec, label = "txtPrimary")
    val txtSecondary by animateColorAsState(config.textSecondary, animSpec, label = "txtSecondary")
    val gradEnd by animateColorAsState(config.gradientEnd, animSpec, label = "gradEnd")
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
