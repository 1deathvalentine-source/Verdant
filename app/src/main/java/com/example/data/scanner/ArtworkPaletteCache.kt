package com.example.data.scanner

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.compose.ui.graphics.Color
import androidx.palette.graphics.Palette
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.util.concurrent.ConcurrentHashMap

object ArtworkPaletteCache {
    private const val MAX_CACHE_ENTRIES = 64
    private val cache = ConcurrentHashMap<String, Color>()

    suspend fun getDominantColor(artworkPath: String?, fallback: Color): Color {
        if (artworkPath.isNullOrBlank()) return fallback
        cache[artworkPath]?.let { return it }

        return withContext(Dispatchers.IO) {
            try {
                val file = File(artworkPath)
                if (!file.exists()) return@withContext fallback
                val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                BitmapFactory.decodeFile(file.absolutePath, bounds)
                if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return@withContext fallback

                var sample = 1
                val maxDim = maxOf(bounds.outWidth, bounds.outHeight)
                while (maxDim / sample > 96) sample *= 2

                val opts = BitmapFactory.Options().apply {
                    inSampleSize = sample
                    inPreferredConfig = Bitmap.Config.RGB_565
                }
                val bmp = BitmapFactory.decodeFile(file.absolutePath, opts) ?: return@withContext fallback
                val palette = try {
                    Palette.from(bmp).maximumColorCount(8).generate()
                } finally {
                    bmp.recycle()
                }
                val argb = palette.getVibrantColor(
                    palette.getDarkVibrantColor(
                        palette.getMutedColor(
                            palette.getDominantColor(0)
                        )
                    )
                )
                if (argb == 0) {
                    fallback
                } else {
                    if (cache.size >= MAX_CACHE_ENTRIES) cache.clear()
                    Color(argb).also { cache[artworkPath] = it }
                }
            } catch (_: Throwable) {
                fallback
            }
        }
    }

    fun clear() {
        cache.clear()
    }
}
