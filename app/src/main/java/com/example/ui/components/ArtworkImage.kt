package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import coil.compose.SubcomposeAsyncImage
import com.example.ui.theme.VerdantThemeTokens
import java.io.File

@Composable
fun ArtworkImage(
    artworkPath: String?,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(14.dp),
    showVinylFallback: Boolean = false
) {
    val palette = VerdantThemeTokens.palette
    val model = artworkPath?.takeIf { it.isNotBlank() }?.let { File(it) }?.takeIf { it.exists() }

    Box(
        modifier = modifier
            .clip(shape)
            .background(
                Brush.linearGradient(
                    colors = listOf(palette.elevatedSurface, palette.secondaryBackground)
                )
            ),
        contentAlignment = Alignment.Center
    ) {
        if (model != null) {
            SubcomposeAsyncImage(
                model = model,
                contentDescription = contentDescription,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
                loading = {
                    FallbackArtGlyph(showVinylFallback = showVinylFallback)
                },
                error = {
                    FallbackArtGlyph(showVinylFallback = showVinylFallback)
                }
            )
        } else {
            FallbackArtGlyph(showVinylFallback = showVinylFallback)
        }
    }
}

@Composable
private fun FallbackArtGlyph(showVinylFallback: Boolean) {
    val palette = VerdantThemeTokens.palette
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.radialGradient(
                    colors = listOf(
                        palette.accent.copy(alpha = 0.22f),
                        palette.elevatedSurface,
                        palette.background
                    )
                )
            ),
        contentAlignment = Alignment.Center
    ) {
        if (showVinylFallback) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val r = size.minDimension / 2f
                val center = Offset(size.width / 2f, size.height / 2f)
                drawCircle(
                    color = palette.accent.copy(alpha = 0.14f),
                    radius = r * 0.85f,
                    center = center,
                    style = Stroke(width = 1.5f)
                )
                drawCircle(
                    color = palette.accent.copy(alpha = 0.24f),
                    radius = r * 0.56f,
                    center = center,
                    style = Stroke(width = 1.5f)
                )
                drawCircle(
                    color = palette.accent.copy(alpha = 0.55f),
                    radius = r * 0.18f,
                    center = center
                )
                drawCircle(
                    color = Color(0xFF080A09),
                    radius = r * 0.06f,
                    center = center
                )
            }
        } else {
            Icon(
                imageVector = Icons.Rounded.Album,
                contentDescription = null,
                tint = palette.accent.copy(alpha = 0.72f),
                modifier = Modifier.fillMaxSize(0.46f)
            )
        }
    }
}
