package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.ui.theme.VerdantThemeTokens
import java.io.File
import kotlin.math.cos
import kotlin.math.sin

/**
 * High-precision animated vinyl record with:
 * - Zero jump/reset inertia-based continuous rotation synchronized to [isPlaying].
 * - Realistic concentric micro-grooves and outer bevel rim.
 * - Stationary anisotropic room-light specular reflections over spinning disc.
 * - Circular cropped embedded album artwork center label (or custom theme vinyl label).
 * - Smooth pivoting tonearm that lowers onto the groove during playback.
 */
@Composable
fun AnimatedVinylRecord(
    trackKey: String?,
    artworkPath: String?,
    isPlaying: Boolean,
    animationsEnabled: Boolean = true,
    showTonearm: Boolean = true,
    modifier: Modifier = Modifier
) {
    val palette = VerdantThemeTokens.palette

    // Persisted across recompositions and play/pause toggles — never resets!
    var rotationDegrees by remember { mutableFloatStateOf(0f) }
    var currentSpeedDegPerSec by remember { mutableFloatStateOf(if (isPlaying) 28f else 0f) }

    LaunchedEffect(isPlaying, animationsEnabled) {
        if (!animationsEnabled) {
            currentSpeedDegPerSec = 0f
            return@LaunchedEffect
        }
        val targetSpeed = if (isPlaying) 28f else 0f
        var lastFrameNanos = withFrameNanos { it }
        while (true) {
            val now = withFrameNanos { it }
            val dt = ((now - lastFrameNanos) / 1_000_000_000f).coerceIn(0f, 0.05f)
            lastFrameNanos = now

            // Smooth acceleration / coasting deceleration inertia
            val accel = if (isPlaying) 38f else 28f
            if (currentSpeedDegPerSec < targetSpeed) {
                currentSpeedDegPerSec = (currentSpeedDegPerSec + accel * dt).coerceAtMost(targetSpeed)
            } else if (currentSpeedDegPerSec > targetSpeed) {
                currentSpeedDegPerSec = (currentSpeedDegPerSec - accel * dt).coerceAtLeast(targetSpeed)
            }

            if (currentSpeedDegPerSec > 0.01f) {
                rotationDegrees = (rotationDegrees + currentSpeedDegPerSec * dt) % 360f
            } else if (!isPlaying) {
                break
            }
        }
    }

    val tonearmAngle by animateFloatAsState(
        targetValue = if (isPlaying) 22f else 0f,
        animationSpec = if (animationsEnabled) {
            spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessLow)
        } else {
            tween(0)
        },
        label = "tonearmAngle"
    )

    BoxWithConstraints(
        modifier = modifier
            .aspectRatio(1f)
            .semantics { contentDescription = "Анимированная виниловая пластинка" },
        contentAlignment = Alignment.Center
    ) {
        val discSize = maxWidth * (if (showTonearm) 0.90f else 1f)
        val labelSize = discSize * 0.39f
        val accentColor = palette.accent
        val secondaryAccent = palette.secondaryAccent

        // Soft ambient glow shadow under the platter
        Canvas(modifier = Modifier.fillMaxSize()) {
            val center = Offset(size.width / 2f, size.height / 2f)
            val radius = size.minDimension * 0.49f
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        accentColor.copy(alpha = if (isPlaying) 0.24f else 0.10f),
                        Color.Black.copy(alpha = 0.65f),
                        Color.Transparent
                    ),
                    center = center,
                    radius = radius * 1.05f
                ),
                radius = radius * 1.05f,
                center = center
            )
        }

        // Rotating vinyl record assembly
        Box(
            modifier = Modifier
                .size(discSize)
                .graphicsLayer {
                    rotationZ = rotationDegrees
                },
            contentAlignment = Alignment.Center
        ) {
            // Disc body + concentric grooves + subtle rotational index marks
            Canvas(modifier = Modifier.fillMaxSize()) {
                val center = Offset(size.width / 2f, size.height / 2f)
                val outerR = size.minDimension / 2f

                // Outer edge bevel
                drawCircle(
                    brush = Brush.sweepGradient(
                        colors = listOf(
                            Color(0xFF2B2F2D),
                            Color(0xFF0A0C0B),
                            Color(0xFF333835),
                            Color(0xFF090B0A),
                            Color(0xFF2B2F2D)
                        ),
                        center = center
                    ),
                    radius = outerR,
                    center = center
                )

                // Deep matte obsidian vinyl body
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color(0xFF171918),
                            Color(0xFF0C0E0D),
                            Color(0xFF141715),
                            Color(0xFF080A09)
                        ),
                        center = center,
                        radius = outerR * 0.985f
                    ),
                    radius = outerR * 0.982f,
                    center = center
                )

                // Concentric micro-grooves (cleanly balanced for 60fps smoothness & realism)
                val grooveStart = outerR * 0.43f
                val grooveEnd = outerR * 0.955f
                val grooveCount = 34
                val step = (grooveEnd - grooveStart) / grooveCount
                for (i in 0..grooveCount) {
                    val r = grooveStart + i * step
                    val isTrackGap = (i == 9 || i == 20 || i == 29)
                    val alpha = if (isTrackGap) 0.22f else if (i % 2 == 0) 0.11f else 0.05f
                    drawCircle(
                        color = if (isTrackGap) Color.Black.copy(alpha = 0.72f) else Color.White.copy(alpha = alpha),
                        radius = r,
                        center = center,
                        style = Stroke(width = if (isTrackGap) 2.2f else 1.0f)
                    )
                }

                // Subtle run-out lead-in glint dots so rotation feels tactile even without cover art
                val dotAngle1 = Math.toRadians(35.0)
                val dotAngle2 = Math.toRadians(215.0)
                val dotR = outerR * 0.46f
                drawCircle(
                    color = accentColor.copy(alpha = 0.22f),
                    radius = 2.5f,
                    center = Offset(
                        center.x + (cos(dotAngle1) * dotR).toFloat(),
                        center.y + (sin(dotAngle1) * dotR).toFloat()
                    )
                )
                drawCircle(
                    color = Color.White.copy(alpha = 0.14f),
                    radius = 2f,
                    center = Offset(
                        center.x + (cos(dotAngle2) * dotR).toFloat(),
                        center.y + (sin(dotAngle2) * dotR).toFloat()
                    )
                )

                // Outer edge rim highlight
                drawCircle(
                    color = Color.White.copy(alpha = 0.14f),
                    radius = outerR - 1.5f,
                    center = center,
                    style = Stroke(width = 1.6f)
                )
            }

            // Center label with embedded artwork OR custom theme geometric vinyl label
            AnimatedContent(
                targetState = Pair(trackKey, artworkPath),
                transitionSpec = {
                    (fadeIn(tween(340)) + scaleIn(tween(340), initialScale = 0.88f))
                        .togetherWith(fadeOut(tween(240)) + scaleOut(tween(240), targetScale = 0.92f))
                },
                label = "vinylLabelCrossfade"
            ) { (_, artPath) ->
                val artFile = artPath?.takeIf { it.isNotBlank() }?.let { File(it) }?.takeIf { it.exists() }
                Box(
                    modifier = Modifier
                        .size(labelSize)
                        .clip(CircleShape)
                        .border(2.5.dp, Color.Black.copy(alpha = 0.8f), CircleShape)
                        .border(1.dp, accentColor.copy(alpha = 0.35f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    if (artFile != null) {
                        AsyncImage(
                            model = artFile,
                            contentDescription = "Обложка альбома",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        // Custom theme-colored vinyl label when no embedded artwork is present
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val c = Offset(size.width / 2f, size.height / 2f)
                            val r = size.minDimension / 2f
                            drawCircle(
                                brush = Brush.sweepGradient(
                                    colors = listOf(accentColor, secondaryAccent, accentColor.copy(alpha = 0.78f), accentColor),
                                    center = c
                                ),
                                radius = r,
                                center = c
                            )
                            drawCircle(
                                color = Color(0xFF080A09).copy(alpha = 0.16f),
                                radius = r * 0.76f,
                                center = c,
                                style = Stroke(width = 2.5f)
                            )
                            drawArc(
                                color = Color(0xFF080A09).copy(alpha = 0.65f),
                                startAngle = -35f,
                                sweepAngle = 100f,
                                useCenter = false,
                                topLeft = Offset(c.x - r * 0.62f, c.y - r * 0.62f),
                                size = Size(r * 1.24f, r * 1.24f),
                                style = Stroke(width = 4.5f, cap = StrokeCap.Round)
                            )
                            drawArc(
                                color = Color.White.copy(alpha = 0.45f),
                                startAngle = 145f,
                                sweepAngle = 85f,
                                useCenter = false,
                                topLeft = Offset(c.x - r * 0.62f, c.y - r * 0.62f),
                                size = Size(r * 1.24f, r * 1.24f),
                                style = Stroke(width = 3f, cap = StrokeCap.Round)
                            )
                        }
                    }

                    // Center spindle hole with metallic rim
                    Box(
                        modifier = Modifier
                            .size(labelSize * 0.14f)
                            .clip(CircleShape)
                            .background(Color(0xFF080A09))
                            .border(1.5.dp, Color.White.copy(alpha = 0.35f), CircleShape)
                    )
                }
            }
        }

        // Stationary room-light specular reflections over the spinning vinyl (key to real disc illusion!)
        Canvas(modifier = Modifier.size(discSize)) {
            val center = Offset(size.width / 2f, size.height / 2f)
            val outerR = size.minDimension / 2f

            // Diagonal upper-left and lower-right anisotropic vinyl sheen wedges
            drawArc(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color.Transparent,
                        Color.White.copy(alpha = 0.11f),
                        Color.White.copy(alpha = 0.04f),
                        Color.Transparent
                    ),
                    center = center,
                    radius = outerR
                ),
                startAngle = -58f,
                sweepAngle = 42f,
                useCenter = true,
                size = size
            )
            drawArc(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color.Transparent,
                        Color.White.copy(alpha = 0.10f),
                        Color.White.copy(alpha = 0.03f),
                        Color.Transparent
                    ),
                    center = center,
                    radius = outerR
                ),
                startAngle = 122f,
                sweepAngle = 42f,
                useCenter = true,
                size = size
            )

            // Re-mask center label area cleanly
            drawCircle(
                color = Color.Transparent,
                radius = outerR * 0.40f,
                center = center
            )

            // Delicate top-edge glass gloss rim
            drawCircle(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        Color.White.copy(alpha = 0.18f),
                        Color.Transparent,
                        Color.White.copy(alpha = 0.06f)
                    )
                ),
                radius = outerR - 1f,
                center = center,
                style = Stroke(width = 1.5f)
            )
        }

        // Sleek turntable tonearm in top-right corner
        if (showTonearm) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val pivot = Offset(size.width * 0.90f, size.height * 0.11f)
                val baseRadius = size.minDimension * 0.065f

                // Pivot base shadow & metallic housing
                drawCircle(
                    color = Color.Black.copy(alpha = 0.7f),
                    radius = baseRadius * 1.18f,
                    center = Offset(pivot.x + 2f, pivot.y + 4f)
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color(0xFF3E4541), Color(0xFF141816)),
                        center = Offset(pivot.x - baseRadius * 0.25f, pivot.y - baseRadius * 0.25f),
                        radius = baseRadius * 1.3f
                    ),
                    radius = baseRadius,
                    center = pivot
                )

                rotate(degrees = tonearmAngle, pivot = pivot) {
                    val armLength = size.minDimension * 0.44f
                    val armEnd = Offset(pivot.x - armLength * 0.16f, pivot.y + armLength)

                    // Counterweight
                    drawRoundRect(
                        color = Color(0xFF2B312E),
                        topLeft = Offset(pivot.x - baseRadius * 0.45f, pivot.y - baseRadius * 1.25f),
                        size = Size(baseRadius * 0.9f, baseRadius * 0.85f),
                        cornerRadius = CornerRadius(6f, 6f)
                    )

                    // Arm shadow
                    drawLine(
                        color = Color.Black.copy(alpha = 0.45f),
                        start = Offset(pivot.x + 4f, pivot.y + 6f),
                        end = Offset(armEnd.x + 4f, armEnd.y + 6f),
                        strokeWidth = size.minDimension * 0.017f,
                        cap = StrokeCap.Round
                    )

                    // Brushed metallic arm tube
                    drawLine(
                        brush = Brush.linearGradient(
                            colors = listOf(Color(0xFFBDC5C0), Color(0xFF6B736E), Color(0xFF9EA6A1)),
                            start = pivot,
                            end = armEnd
                        ),
                        start = pivot,
                        end = armEnd,
                        strokeWidth = size.minDimension * 0.016f,
                        cap = StrokeCap.Round
                    )

                    // Cartridge headshell angled toward the groove
                    val headEnd = Offset(armEnd.x - size.minDimension * 0.075f, armEnd.y + size.minDimension * 0.055f)
                    drawLine(
                        color = Color(0xFF222724),
                        start = armEnd,
                        end = headEnd,
                        strokeWidth = size.minDimension * 0.036f,
                        cap = StrokeCap.Round
                    )
                    // Subtle accent LED dot on cartridge indicating live playback
                    drawCircle(
                        color = if (isPlaying) accentColor else Color(0xFF555E58),
                        radius = size.minDimension * 0.009f,
                        center = Offset((armEnd.x + headEnd.x) / 2f, (armEnd.y + headEnd.y) / 2f)
                    )
                }

                // Pivot cap ring
                drawCircle(
                    color = if (isPlaying) accentColor.copy(alpha = 0.85f) else Color.White.copy(alpha = 0.35f),
                    radius = baseRadius * 0.30f,
                    center = pivot
                )
            }
        }
    }
}
