package com.example.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.res.ColorStateList
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.BitmapShader
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Shader
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.view.View
import android.widget.RemoteViews
import com.example.MainActivity
import com.example.R
import com.example.i18n.AppLanguage
import com.example.i18n.stringsFor
import com.example.playback.VerdantServiceBridge
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.io.File
import java.io.InputStream
import kotlin.math.roundToInt

const val ACTION_WIDGET_PLAY_PAUSE = "com.aistudio.verdantmusic.action.WIDGET_PLAY_PAUSE"
const val ACTION_WIDGET_NEXT = "com.aistudio.verdantmusic.action.WIDGET_NEXT"
const val ACTION_WIDGET_PREV = "com.aistudio.verdantmusic.action.WIDGET_PREV"

class VerdantCompactWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        VerdantWidgetUpdater.updateAllWidgets(context.applicationContext)
    }

    override fun onAppWidgetOptionsChanged(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetId: Int,
        newOptions: Bundle
    ) {
        VerdantWidgetUpdater.updateAllWidgets(context.applicationContext)
    }
}

class VerdantLargeWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        VerdantWidgetUpdater.updateAllWidgets(context.applicationContext)
    }

    override fun onAppWidgetOptionsChanged(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetId: Int,
        newOptions: Bundle
    ) {
        VerdantWidgetUpdater.updateAllWidgets(context.applicationContext)
    }
}

/**
 * Internal non-exported receiver handling widget transport buttons securely.
 */
class VerdantWidgetActionReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        when (intent.action) {
            ACTION_WIDGET_PLAY_PAUSE -> {
                if (!VerdantServiceBridge.togglePlayPause()) launchMainApp(context)
            }
            ACTION_WIDGET_NEXT -> {
                if (!VerdantServiceBridge.skipNext()) launchMainApp(context)
            }
            ACTION_WIDGET_PREV -> {
                if (!VerdantServiceBridge.skipPrevious()) launchMainApp(context)
            }
        }
    }

    private fun launchMainApp(context: Context) {
        val launch = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
        }
        runCatching { context.startActivity(launch) }
    }
}

object VerdantWidgetUpdater {

    private const val PREFS_NAME = "verdant_widget_prefs"
    private const val KEY_TITLE = "title"
    private const val KEY_ARTIST = "artist"
    private const val KEY_ARTWORK = "artwork"
    private const val KEY_PLAYING = "is_playing"
    private const val KEY_POS = "pos_ms"
    private const val KEY_DUR = "dur_ms"
    private const val KEY_ACCENT = "accent"
    private const val KEY_SECONDARY = "secondary"
    private const val KEY_BG = "bg"
    private const val KEY_IDLE_SUBTITLE = "idle_subtitle"
    private const val KEY_HAS_TRACK = "has_track"

    data class Snapshot(
        val title: String = "VERDANT",
        val artist: String = "",
        val artworkPath: String? = null,
        val isPlaying: Boolean = false,
        val positionMs: Long = 0L,
        val durationMs: Long = 0L,
        val accentColor: Int = Color.parseColor("#20E879"),
        val secondaryAccentColor: Int = Color.parseColor("#13B85C"),
        val bgColor: Int = Color.parseColor("#101410"),
        val idleSubtitle: String = "",
        val hasTrack: Boolean = false
    )

    private val widgetScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val updateMutex = Mutex()

    @Volatile
    private var loadedFromPrefs = false

    @Volatile
    private var lastSnapshot: Snapshot = Snapshot()

    // Cached rounded bitmaps so widget ticks never re-decode artwork on CPU
    @Volatile
    private var cachedArtKey: String? = null
    @Volatile
    private var cachedSmallArt: Bitmap? = null
    @Volatile
    private var cachedLargeArt: Bitmap? = null

    // Cached theme glow backgrounds keyed by colors + dimensions (kept tiny for Binder IPC)
    private val bgCacheLock = Any()
    private val bgCache = object : LinkedHashMap<String, Bitmap>(4, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, Bitmap>?): Boolean {
            return size > 4
        }
    }

    @Synchronized
    private fun ensureLoaded(context: Context): Snapshot {
        if (!loadedFromPrefs) {
            val sp = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            val fallbackIdle = resolveFallbackIdleSubtitle(context)
            val defaultAccent = Color.parseColor("#20E879")
            val defaultSecondary = Color.parseColor("#13B85C")
            val defaultBg = Color.parseColor("#101410")
            lastSnapshot = Snapshot(
                title = sp.getString(KEY_TITLE, "VERDANT") ?: "VERDANT",
                artist = sp.getString(KEY_ARTIST, "") ?: "",
                artworkPath = sp.getString(KEY_ARTWORK, null)?.takeIf { it.isNotBlank() },
                isPlaying = sp.getBoolean(KEY_PLAYING, false),
                positionMs = sp.getLong(KEY_POS, 0L),
                durationMs = sp.getLong(KEY_DUR, 0L),
                accentColor = sp.getInt(KEY_ACCENT, defaultAccent),
                secondaryAccentColor = sp.getInt(KEY_SECONDARY, defaultSecondary),
                bgColor = sp.getInt(KEY_BG, defaultBg),
                idleSubtitle = sp.getString(KEY_IDLE_SUBTITLE, fallbackIdle) ?: fallbackIdle,
                hasTrack = sp.getBoolean(KEY_HAS_TRACK, false)
            )
            loadedFromPrefs = true
        }
        return lastSnapshot
    }

    private fun persistSnapshot(context: Context, snapshot: Snapshot) {
        val sp = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        sp.edit()
            .putString(KEY_TITLE, snapshot.title)
            .putString(KEY_ARTIST, snapshot.artist)
            .putString(KEY_ARTWORK, snapshot.artworkPath)
            .putBoolean(KEY_PLAYING, snapshot.isPlaying)
            .putLong(KEY_POS, snapshot.positionMs)
            .putLong(KEY_DUR, snapshot.durationMs)
            .putInt(KEY_ACCENT, snapshot.accentColor)
            .putInt(KEY_SECONDARY, snapshot.secondaryAccentColor)
            .putInt(KEY_BG, snapshot.bgColor)
            .putString(KEY_IDLE_SUBTITLE, snapshot.idleSubtitle)
            .putBoolean(KEY_HAS_TRACK, snapshot.hasTrack)
            .apply()
    }

    private fun resolveFallbackIdleSubtitle(context: Context): String {
        val deviceSp = context.applicationContext.getSharedPreferences("device", Context.MODE_PRIVATE)
        val lang = AppLanguage.fromCode(deviceSp.getString("app_language", AppLanguage.SYSTEM.code))
        return stringsFor(lang).widgetIdleSubtitle
    }

    fun updateState(
        context: Context,
        title: String? = null,
        artist: String? = null,
        artworkPath: String? = null,
        updateArtwork: Boolean = false,
        hasTrack: Boolean? = null,
        isPlaying: Boolean? = null,
        positionMs: Long? = null,
        durationMs: Long? = null,
        accentColor: Int? = null,
        secondaryAccentColor: Int? = null,
        bgColor: Int? = null,
        idleSubtitle: String? = null
    ) {
        val appCtx = context.applicationContext
        val current = ensureLoaded(appCtx)
        val resolvedIdle = idleSubtitle ?: current.idleSubtitle.ifBlank { resolveFallbackIdleSubtitle(appCtx) }
        val resolvedHasTrack = hasTrack ?: (if (title != null && title != "VERDANT") true else current.hasTrack)
        val nextArtwork = when {
            updateArtwork -> artworkPath?.takeIf { it.isNotBlank() }
            !artworkPath.isNullOrBlank() -> artworkPath
            hasTrack == false -> null
            else -> current.artworkPath
        }
        val next = current.copy(
            title = title ?: current.title,
            artist = artist ?: current.artist,
            artworkPath = nextArtwork,
            isPlaying = isPlaying ?: current.isPlaying,
            positionMs = positionMs ?: current.positionMs,
            durationMs = durationMs ?: current.durationMs,
            accentColor = accentColor ?: current.accentColor,
            secondaryAccentColor = secondaryAccentColor ?: current.secondaryAccentColor,
            bgColor = bgColor ?: current.bgColor,
            idleSubtitle = resolvedIdle,
            hasTrack = resolvedHasTrack
        )
        if (next == current && loadedFromPrefs) return
        lastSnapshot = next
        widgetScope.launch {
            updateMutex.withLock {
                runCatching { persistSnapshot(appCtx, next) }
                runCatching { updateAllWidgetsInternal(appCtx, next) }
            }
        }
    }

    fun updateAllWidgets(context: Context) {
        val appCtx = context.applicationContext
        val snapshot = ensureLoaded(appCtx)
        widgetScope.launch {
            updateMutex.withLock {
                runCatching { updateAllWidgetsInternal(appCtx, snapshot) }
            }
        }
    }

    private fun updateAllWidgetsInternal(context: Context, snapshot: Snapshot) {
        val manager = runCatching { AppWidgetManager.getInstance(context) }.getOrNull() ?: return

        val compactIds = runCatching {
            manager.getAppWidgetIds(ComponentName(context, VerdantCompactWidgetProvider::class.java))
        }.getOrDefault(IntArray(0))
        val largeIds = runCatching {
            manager.getAppWidgetIds(ComponentName(context, VerdantLargeWidgetProvider::class.java))
        }.getOrDefault(IntArray(0))
        if (compactIds.isEmpty() && largeIds.isEmpty()) return

        compactIds.forEach { id ->
            val opts = runCatching { manager.getAppWidgetOptions(id) }.getOrNull()
            val views = buildViews(
                context = context,
                layoutId = R.layout.widget_verdant_compact,
                isLarge = false,
                snapshot = snapshot,
                options = opts
            )
            runCatching { manager.updateAppWidget(id, views) }
        }

        largeIds.forEach { id ->
            val opts = runCatching { manager.getAppWidgetOptions(id) }.getOrNull()
            val views = buildViews(
                context = context,
                layoutId = R.layout.widget_verdant_large,
                isLarge = true,
                snapshot = snapshot,
                options = opts
            )
            runCatching { manager.updateAppWidget(id, views) }
        }
    }

    private fun buildViews(
        context: Context,
        layoutId: Int,
        isLarge: Boolean,
        snapshot: Snapshot,
        options: Bundle?
    ): RemoteViews {
        val views = RemoteViews(context.packageName, layoutId)
        val displayTitle = if (snapshot.hasTrack && snapshot.title.isNotBlank()) snapshot.title else "VERDANT"
        val displayArtist = if (snapshot.hasTrack && snapshot.artist.isNotBlank()) {
            snapshot.artist
        } else {
            snapshot.idleSubtitle.ifBlank { resolveFallbackIdleSubtitle(context) }
        }

        views.setTextViewText(R.id.widget_title, displayTitle)
        views.setTextViewText(R.id.widget_artist, displayArtist)

        // Dynamic theme glow background rendered per theme & widget aspect ratio
        val bgBitmap = getOrRenderBackground(context, snapshot, isLarge, options)
        views.setImageViewBitmap(R.id.widget_bg_glow, bgBitmap)

        views.setImageViewResource(
            R.id.widget_btn_play_pause,
            if (snapshot.isPlaying) R.drawable.ic_widget_pause else R.drawable.ic_widget_play
        )

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            views.setColorStateList(
                R.id.widget_btn_play_pause,
                "setBackgroundTintList",
                ColorStateList.valueOf(snapshot.accentColor)
            )
            val iconContrast = if (luminance(snapshot.accentColor) > 0.45f) Color.parseColor("#080A09") else Color.WHITE
            views.setColorStateList(
                R.id.widget_btn_play_pause,
                "setImageTintList",
                ColorStateList.valueOf(iconContrast)
            )
        } else {
            views.setImageViewBitmap(
                R.id.widget_btn_play_pause,
                renderPlayButtonLegacy(context, if (isLarge) 128 else 112, snapshot.accentColor, snapshot.isPlaying)
            )
        }

        // Separate artwork & placeholder views so real album covers are NEVER tinted
        val artBitmap = getCachedRoundedArtwork(context, snapshot.artworkPath, isLarge)
        if (artBitmap != null) {
            views.setImageViewBitmap(R.id.widget_artwork, artBitmap)
            views.setViewVisibility(R.id.widget_artwork, View.VISIBLE)
            views.setViewVisibility(R.id.widget_artwork_placeholder, View.GONE)
        } else {
            views.setViewVisibility(R.id.widget_artwork, View.GONE)
            views.setViewVisibility(R.id.widget_artwork_placeholder, View.VISIBLE)
            views.setImageViewResource(R.id.widget_artwork_placeholder, R.drawable.ic_verdant_logo_mask)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                views.setColorStateList(
                    R.id.widget_artwork_placeholder,
                    "setImageTintList",
                    ColorStateList.valueOf(snapshot.accentColor)
                )
            }
        }

        if (isLarge) {
            views.setTextColor(R.id.widget_brand, snapshot.accentColor)
            val progress = if (snapshot.durationMs > 0L) {
                ((snapshot.positionMs.toFloat() / snapshot.durationMs.toFloat()) * 1000f).toInt().coerceIn(0, 1000)
            } else 0
            views.setProgressBar(R.id.widget_progress, 1000, progress, false)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                views.setColorStateList(
                    R.id.widget_progress,
                    "setProgressTintList",
                    ColorStateList.valueOf(snapshot.accentColor)
                )
            }
        }

        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val openPending = PendingIntent.getActivity(
            context,
            100,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        views.setOnClickPendingIntent(R.id.widget_root, openPending)
        views.setOnClickPendingIntent(R.id.widget_artwork, openPending)
        views.setOnClickPendingIntent(R.id.widget_artwork_placeholder, openPending)

        views.setOnClickPendingIntent(
            R.id.widget_btn_play_pause,
            actionPendingIntent(context, ACTION_WIDGET_PLAY_PAUSE, 201)
        )
        views.setOnClickPendingIntent(
            R.id.widget_btn_next,
            actionPendingIntent(context, ACTION_WIDGET_NEXT, 202)
        )
        views.setOnClickPendingIntent(
            R.id.widget_btn_prev,
            actionPendingIntent(context, ACTION_WIDGET_PREV, 203)
        )

        return views
    }

    private fun actionPendingIntent(context: Context, action: String, reqCode: Int): PendingIntent {
        val intent = Intent(context, VerdantWidgetActionReceiver::class.java).apply {
            this.action = action
        }
        return PendingIntent.getBroadcast(
            context,
            reqCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun getOrRenderBackground(
        context: Context,
        snapshot: Snapshot,
        isLarge: Boolean,
        options: Bundle?
    ): Bitmap {
        // Render compact bitmap sized well below Android's 1 MB Binder IPC transaction limit
        val defaultWidthDp = 320
        val defaultHeightDp = if (isLarge) 148 else 72
        val widthDp = options?.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, defaultWidthDp)
            ?.takeIf { it > 0 } ?: defaultWidthDp
        val heightDp = options?.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, defaultHeightDp)
            ?.takeIf { it > 0 } ?: defaultHeightDp

        val aspect = (heightDp.toFloat() / widthDp.toFloat()).coerceIn(0.18f, 0.72f)
        val widthPx = 420
        val heightPx = (widthPx * aspect).roundToInt().coerceIn(84, 210)
        val scale = widthPx.toFloat() / widthDp.toFloat().coerceAtLeast(160f)
        val radiusPx = (22f * scale).coerceAtMost(heightPx * 0.42f)
        val density = scale.coerceIn(1.0f, 2.0f)

        val key = "${snapshot.bgColor}_${snapshot.accentColor}_${snapshot.secondaryAccentColor}_${widthPx}x${heightPx}"
        synchronized(bgCacheLock) {
            bgCache[key]?.let { if (!it.isRecycled) return it }
        }

        val bitmap = Bitmap.createBitmap(widthPx, heightPx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val inset = 2f
        val rect = RectF(inset, inset, widthPx - inset, heightPx - inset)

        // Base rounded card fill matched to active theme
        val basePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = withAlpha(snapshot.bgColor, 0xEE)
        }
        canvas.drawRoundRect(rect, radiusPx, radiusPx, basePaint)

        // Subtle horizontal wash tinted by theme accent / secondary accent
        val washPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f, 0f, widthPx.toFloat(), heightPx.toFloat(),
                intArrayOf(
                    withAlpha(snapshot.accentColor, 0x26),
                    withAlpha(snapshot.bgColor, 0x00),
                    withAlpha(snapshot.secondaryAccentColor, 0x22)
                ),
                floatArrayOf(0f, 0.5f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRoundRect(rect, radiusPx, radiusPx, washPaint)

        // Left side ambient glow
        val glowRadius = maxOf(heightPx * 1.15f, widthPx * 0.34f)
        val leftGlowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = RadialGradient(
                0f,
                heightPx * 0.5f,
                glowRadius,
                intArrayOf(
                    withAlpha(snapshot.accentColor, 0x58),
                    withAlpha(snapshot.accentColor, 0x1E),
                    Color.TRANSPARENT
                ),
                floatArrayOf(0f, 0.45f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRoundRect(rect, radiusPx, radiusPx, leftGlowPaint)

        // Right side ambient glow
        val rightGlowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = RadialGradient(
                widthPx.toFloat(),
                heightPx * 0.5f,
                glowRadius,
                intArrayOf(
                    withAlpha(snapshot.secondaryAccentColor, 0x52),
                    withAlpha(snapshot.accentColor, 0x1A),
                    Color.TRANSPARENT
                ),
                floatArrayOf(0f, 0.48f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRoundRect(rect, radiusPx, radiusPx, rightGlowPaint)

        // Crisp glowing side-to-side border stroke matching active theme
        val strokeWidth = (1.6f * density).coerceIn(2.5f, 5f)
        val strokeRect = RectF(
            strokeWidth * 0.5f,
            strokeWidth * 0.5f,
            widthPx - strokeWidth * 0.5f,
            heightPx - strokeWidth * 0.5f
        )
        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            this.strokeWidth = strokeWidth
            shader = LinearGradient(
                0f, 0f, widthPx.toFloat(), 0f,
                intArrayOf(
                    withAlpha(snapshot.accentColor, 0xA8),
                    withAlpha(snapshot.accentColor, 0x38),
                    withAlpha(snapshot.secondaryAccentColor, 0x38),
                    withAlpha(snapshot.secondaryAccentColor, 0x9C)
                ),
                floatArrayOf(0f, 0.35f, 0.65f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRoundRect(strokeRect, radiusPx, radiusPx, borderPaint)

        synchronized(bgCacheLock) {
            bgCache[key] = bitmap
        }
        return bitmap
    }

    private fun renderPlayCircle(sizePx: Int, accentColor: Int): Bitmap {
        val out = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        val c = Canvas(out)
        val p = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = accentColor }
        c.drawCircle(sizePx / 2f, sizePx / 2f, sizePx / 2f, p)
        return out
    }

    private fun renderPlayButtonLegacy(
        context: Context,
        sizePx: Int,
        accentColor: Int,
        isPlaying: Boolean
    ): Bitmap {
        val out = renderPlayCircle(sizePx, accentColor)
        val c = Canvas(out)
        val drawableRes = if (isPlaying) R.drawable.ic_widget_pause else R.drawable.ic_widget_play
        val d = context.getDrawable(drawableRes)?.mutate() ?: return out
        val iconContrast = if (luminance(accentColor) > 0.45f) Color.parseColor("#080A09") else Color.WHITE
        d.setTint(iconContrast)
        val pad = (sizePx * 0.25f).roundToInt()
        d.setBounds(pad, pad, sizePx - pad, sizePx - pad)
        d.draw(c)
        return out
    }

    @Synchronized
    private fun getCachedRoundedArtwork(context: Context, pathOrUri: String?, isLarge: Boolean): Bitmap? {
        if (pathOrUri.isNullOrBlank()) {
            cachedArtKey = null
            cachedSmallArt = null
            cachedLargeArt = null
            return null
        }
        if (cachedArtKey != pathOrUri || cachedSmallArt == null || cachedLargeArt == null) {
            val small = loadRoundedArtwork(context, pathOrUri, 128)
            val large = loadRoundedArtwork(context, pathOrUri, 168)
            cachedArtKey = pathOrUri
            cachedSmallArt = small
            cachedLargeArt = large
        }
        return if (isLarge) cachedLargeArt else cachedSmallArt
    }

    private fun loadRoundedArtwork(context: Context, pathOrUri: String, sizePx: Int): Bitmap? {
        return runCatching {
            val raw = decodeBitmapFromPathOrUri(context, pathOrUri, sizePx) ?: return null
            // Center-crop to a square so non-square covers never distort
            val side = minOf(raw.width, raw.height)
            val srcX = (raw.width - side) / 2
            val srcY = (raw.height - side) / 2
            val square = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
            val sqCanvas = Canvas(square)
            sqCanvas.drawBitmap(
                raw,
                Rect(srcX, srcY, srcX + side, srcY + side),
                Rect(0, 0, sizePx, sizePx),
                Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
            )
            if (raw != square) raw.recycle()

            val output = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(output)
            val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = BitmapShader(square, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP)
            }
            val radius = sizePx * 0.22f
            canvas.drawRoundRect(RectF(0f, 0f, sizePx.toFloat(), sizePx.toFloat()), radius, radius, paint)
            square.recycle()
            output
        }.getOrNull()
    }

    private fun decodeBitmapFromPathOrUri(context: Context, pathOrUri: String, targetPx: Int): Bitmap? {
        val openStream: () -> InputStream? = {
            when {
                pathOrUri.startsWith("content://") -> {
                    context.contentResolver.openInputStream(Uri.parse(pathOrUri))
                }
                pathOrUri.startsWith("file://") -> {
                    val filePath = Uri.parse(pathOrUri).path
                    if (filePath != null) File(filePath).takeIf { it.exists() }?.inputStream() else null
                }
                else -> {
                    File(pathOrUri).takeIf { it.exists() }?.inputStream()
                }
            }
        }

        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        openStream()?.use { BitmapFactory.decodeStream(it, null, bounds) } ?: return null
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null

        var sample = 1
        val maxDim = maxOf(bounds.outWidth, bounds.outHeight)
        while (maxDim / sample > targetPx * 2) sample *= 2

        val opts = BitmapFactory.Options().apply {
            inSampleSize = sample
            inPreferredConfig = Bitmap.Config.RGB_565
        }
        return openStream()?.use { BitmapFactory.decodeStream(it, null, opts) }
    }

    private fun withAlpha(color: Int, alpha: Int): Int {
        return Color.argb(
            alpha.coerceIn(0, 255),
            Color.red(color),
            Color.green(color),
            Color.blue(color)
        )
    }

    private fun luminance(color: Int): Float {
        val r = Color.red(color) / 255f
        val g = Color.green(color) / 255f
        val b = Color.blue(color) / 255f
        return 0.2126f * r + 0.7152f * g + 0.0722f * b
    }
}
