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
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import coil.size.Precision
import com.example.ui.theme.VerdantThemeTokens
import java.io.File

/**
 * Lightweight, zero-subcomposition album artwork component tuned for 90/120 Hz scrolling.
 * Fallback glyph renders directly behind AsyncImage with no File.exists() main-thread stat call.
 */
@Composable
fun ArtworkImage(
    artworkPath: String?,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(14.dp),
    showVinylFallback: Boolean = false,
    decodeSizePx: Int = 256
) {
    val palette = VerdantThemeTokens.palette
    val context = LocalContext.current
    val validPath = artworkPath?.takeIf { it.isNotBlank() }

    val request = remember(validPath, context, decodeSizePx) {
        validPath?.let { path ->
            ImageRequest.Builder(context)
                .data(File(path))
                .size(decodeSizePx)
                .precision(Precision.INEXACT)
                .allowRgb565(true)
                .memoryCacheKey("${path}@$decodeSizePx")
                .diskCacheKey(path)
                .crossfade(false)
                .build()
        }
    }

    Box(
        modifier = modifier
            .clip(shape)
            .background(palette.elevatedSurface),
        contentAlignment = Alignment.Center
    ) {
        FallbackArtGlyph(showVinylFallback = showVinylFallback)
        if (request != null) {
            AsyncImage(
                model = request,
                contentDescription = contentDescription,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        }
    }
}

@Composable
private fun FallbackArtGlyph(showVinylFallback: Boolean) {
    val palette = VerdantThemeTokens.palette
    val accent = palette.accent
    val bg = palette.background
    val surface = palette.elevatedSurface

    val radialBrush = remember(accent, bg, surface) {
        Brush.radialGradient(
            colors = listOf(accent.copy(alpha = 0.22f), surface, bg)
        )
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(radialBrush),
        contentAlignment = Alignment.Center
    ) {
        if (showVinylFallback) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val r = size.minDimension / 2f
                val center = Offset(size.width / 2f, size.height / 2f)
                drawCircle(
                    color = accent.copy(alpha = 0.14f),
                    radius = r * 0.85f,
                    center = center,
                    style = Stroke(width = 1.5f)
                )
                drawCircle(
                    color = accent.copy(alpha = 0.24f),
                    radius = r * 0.56f,
                    center = center,
                    style = Stroke(width = 1.5f)
                )
                drawCircle(
                    color = accent.copy(alpha = 0.55f),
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
                tint = accent.copy(alpha = 0.72f),
                modifier = Modifier.fillMaxSize(0.46f)
            )
        }
    }
}
