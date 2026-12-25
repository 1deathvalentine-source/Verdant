package com.example.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance

val VerdantObsidian = Color(0xFF080A09)
val VerdantSurface = Color(0xFF101410)
val VerdantElevated = Color(0xFF171E18)
val VerdantEmerald = Color(0xFF20E879)
val VerdantJade = Color(0xFF13B85C)
val VerdantTextPrimary = Color(0xFFFFFFFF)
val VerdantTextSecondary = Color(0xFFA0AAA3)
val VerdantDanger = Color(0xFFFF5A5F)

fun contrastingOnColor(background: Color): Color {
    return if (background.luminance() > 0.45f) Color(0xFF080A09) else Color(0xFFFFFFFF)
}
