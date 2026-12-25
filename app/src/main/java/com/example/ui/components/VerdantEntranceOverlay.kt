package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import com.example.ui.theme.VerdantThemeTokens
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private val SmoothEaseInOut = CubicBezierEasing(0.32f, 0.0f, 0.24f, 1.0f)
private val SoftEaseOut = CubicBezierEasing(0.16f, 1.0f, 0.30f, 1.0f)

/**
 * Unhurried, silky launch/resume transition:
 * the VERDANT icon gently appears, pauses calmly, and dissolves smoothly into transparency.
 */
@Composable
fun VerdantEntranceOverlay(
    triggerKey: Int,
    isResumeTransition: Boolean,
    onProgressChange: (Float) -> Unit,
    onFinished: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = VerdantThemeTokens.palette

    val iconAlpha = remember(triggerKey) { Animatable(0f) }
    val backdropAlpha = remember(triggerKey) { Animatable(1f) }
    val iconScale = remember(triggerKey) { Animatable(if (isResumeTransition) 0.95f else 0.92f) }

    LaunchedEffect(triggerKey) {
        val fadeInMs = if (isResumeTransition) 360 else 540
        val holdMs = if (isResumeTransition) 260L else 420L
        val fadeOutMs = if (isResumeTransition) 620 else 820

        onProgressChange(0f)

        // Phase 1: calm, smooth fade-in of the icon alone
        val scaleJob = launch {
            iconScale.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = fadeInMs + 140, easing = SoftEaseOut)
            )
        }
        iconAlpha.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = fadeInMs, easing = SoftEaseOut)
        )
        scaleJob.join()

        delay(holdMs)

        // Phase 2: long, silky transparency dissolve revealing the main screen
        val backdropJob = launch {
            backdropAlpha.animateTo(
                targetValue = 0f,
                animationSpec = tween(durationMillis = fadeOutMs, easing = SmoothEaseInOut)
            ) {
                onProgressChange((1f - value).coerceIn(0f, 1f))
            }
        }
        iconAlpha.animateTo(
            targetValue = 0f,
            animationSpec = tween(durationMillis = (fadeOutMs * 0.92f).toInt(), easing = SmoothEaseInOut)
        )
        backdropJob.join()

        onProgressChange(1f)
        onFinished()
    }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        // Dark backdrop smoothly fading out to reveal the main screen
        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer { alpha = backdropAlpha.value }
                .background(palette.background)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.radialGradient(
                            colors = listOf(
                                palette.accent.copy(alpha = 0.14f * iconAlpha.value),
                                Color.Transparent
                            ),
                            radius = 640f
                        )
                    )
            )
        }

        // Just the icon itself — calmly fades in, lingers briefly, then dissolves softly
        VerdantBrandMark(
            modifier = Modifier
                .size(if (isResumeTransition) 80.dp else 94.dp)
                .graphicsLayer {
                    alpha = iconAlpha.value
                    scaleX = iconScale.value
                    scaleY = iconScale.value
                },
            showBadgeBackground = true,
            cornerRadius = if (isResumeTransition) 22.dp else 26.dp
        )
    }
}
