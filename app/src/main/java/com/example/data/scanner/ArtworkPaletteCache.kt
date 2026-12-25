package com.example.data.scanner

import android.graphics.BitmapFactory
import androidx.compose.ui.graphics.Color
import androidx.palette.graphics.Palette
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.util.concurrent.ConcurrentHashMap

object ArtworkPaletteCache {
    private val cache = ConcurrentHashMap<String, Color>()

    suspend fun getDominantColor(artworkPath: String?, fallback: Color): Color {
        if (artworkPath.isNullOrBlank()) return fallback
        cache[artworkPath]?.let { return it }

        return withContext(Dispatchers.IO) {
            try {
                val file = File(artworkPath)
                if (!file.exists()) return@withContext fallback
                val opts = BitmapFactory.Options().apply { inSampleSize = 4 }
                val bmp = BitmapFactory.decodeFile(file.absolutePath, opts) ?: return@withContext fallback
                val palette = Palette.from(bmp).maximumColorCount(12).generate()
                bmp.recycle()
                val argb = palette.getVibrantColor(
                    palette.getDarkVibrantColor(
                        palette.getMutedColor(
                            palette.getDominantColor(0)
                        )
                    )
                )
                if (argb == 0) fallback else Color(argb).also { cache[artworkPath] = it }
            } catch (_: Exception) {
                fallback
            }
        }
    }

    fun clear() {
        cache.clear()
    }
}
