package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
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

/**
 * Minimal, silky launch/resume transition:
 * the VERDANT icon softly fades in, then smoothly dissolves into transparency.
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
        val fadeInMs = if (isResumeTransition) 220 else 300
        val holdMs = if (isResumeTransition) 120L else 180L
        val fadeOutMs = if (isResumeTransition) 320 else 420

        onProgressChange(0f)

        // Phase 1: gentle fade-in of the icon alone
        val scaleJob = launch {
            iconScale.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = fadeInMs + 60, easing = FastOutSlowInEasing)
            )
        }
        iconAlpha.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = fadeInMs, easing = LinearOutSlowInEasing)
        )
        scaleJob.join()

        delay(holdMs)

        // Phase 2: icon and dark backdrop smoothly dissolve into transparency
        val backdropJob = launch {
            backdropAlpha.animateTo(
                targetValue = 0f,
                animationSpec = tween(durationMillis = fadeOutMs, easing = FastOutSlowInEasing)
            ) {
                onProgressChange((1f - value).coerceIn(0f, 1f))
            }
        }
        iconAlpha.animateTo(
            targetValue = 0f,
            animationSpec = tween(durationMillis = (fadeOutMs * 0.85f).toInt(), easing = FastOutSlowInEasing)
        )
        backdropJob.join()

        onProgressChange(1f)
        onFinished()
    }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        // Dark backdrop that smoothly fades out to reveal the main screen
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
                            radius = 620f
                        )
                    )
            )
        }

        // Just the icon itself — fades in softly, then dissolves out cleanly
        VerdantBrandMark(
            modifier = Modifier
                .size(if (isResumeTransition) 78.dp else 92.dp)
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
