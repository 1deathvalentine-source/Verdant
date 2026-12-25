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
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import android.os.Build
import android.widget.RemoteViews
import com.example.MainActivity
import com.example.R
import com.example.playback.VerdantServiceBridge
import java.io.File

const val ACTION_WIDGET_PLAY_PAUSE = "com.aistudio.verdantmusic.action.WIDGET_PLAY_PAUSE"
const val ACTION_WIDGET_NEXT = "com.aistudio.verdantmusic.action.WIDGET_NEXT"
const val ACTION_WIDGET_PREV = "com.aistudio.verdantmusic.action.WIDGET_PREV"

class VerdantCompactWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        VerdantWidgetUpdater.updateAllWidgets(context)
    }
}

class VerdantLargeWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        VerdantWidgetUpdater.updateAllWidgets(context)
    }
}

/**
 * Internal non-exported receiver handling widget transport buttons securely.
 */
class VerdantWidgetActionReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        when (intent.action) {
            ACTION_WIDGET_PLAY_PAUSE -> {
                if (!VerdantServiceBridge.togglePlayPause()) {
                    launchMainApp(context)
                }
            }
            ACTION_WIDGET_NEXT -> {
                if (!VerdantServiceBridge.skipNext()) {
                    launchMainApp(context)
                }
            }
            ACTION_WIDGET_PREV -> {
                if (!VerdantServiceBridge.skipPrevious()) {
                    launchMainApp(context)
                }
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

    data class Snapshot(
        val title: String = "VERDANT",
        val artist: String = "Откройте приложение",
        val artworkPath: String? = null,
        val isPlaying: Boolean = false,
        val positionMs: Long = 0L,
        val durationMs: Long = 0L,
        val accentColor: Int = Color.parseColor("#20E879"),
        val bgColor: Int = Color.parseColor("#101410")
    )

    @Volatile
    private var lastSnapshot: Snapshot = Snapshot()

    fun updateState(
        context: Context,
        title: String? = null,
        artist: String? = null,
        artworkPath: String? = null,
        isPlaying: Boolean? = null,
        positionMs: Long? = null,
        durationMs: Long? = null,
        accentColor: Int? = null,
        bgColor: Int? = null
    ) {
        val current = lastSnapshot
        lastSnapshot = current.copy(
            title = title ?: current.title,
            artist = artist ?: current.artist,
            artworkPath = if (title != null) artworkPath else current.artworkPath,
            isPlaying = isPlaying ?: current.isPlaying,
            positionMs = positionMs ?: current.positionMs,
            durationMs = durationMs ?: current.durationMs,
            accentColor = accentColor ?: current.accentColor,
            bgColor = bgColor ?: current.bgColor
        )
        updateAllWidgets(context.applicationContext)
    }

    fun updateAllWidgets(context: Context) {
        val manager = AppWidgetManager.getInstance(context) ?: return
        val snapshot = lastSnapshot

        val compactIds = manager.getAppWidgetIds(ComponentName(context, VerdantCompactWidgetProvider::class.java))
        if (compactIds.isNotEmpty()) {
            val views = buildViews(context, R.layout.widget_verdant_compact, isLarge = false, snapshot = snapshot)
            compactIds.forEach { id -> runCatching { manager.updateAppWidget(id, views) } }
        }

        val largeIds = manager.getAppWidgetIds(ComponentName(context, VerdantLargeWidgetProvider::class.java))
        if (largeIds.isNotEmpty()) {
            val views = buildViews(context, R.layout.widget_verdant_large, isLarge = true, snapshot = snapshot)
            largeIds.forEach { id -> runCatching { manager.updateAppWidget(id, views) } }
        }
    }

    private fun buildViews(
        context: Context,
        layoutId: Int,
        isLarge: Boolean,
        snapshot: Snapshot
    ): RemoteViews {
        val views = RemoteViews(context.packageName, layoutId)
        views.setTextViewText(R.id.widget_title, snapshot.title)
        views.setTextViewText(R.id.widget_artist, snapshot.artist)
        views.setImageViewResource(
            R.id.widget_btn_play_pause,
            if (snapshot.isPlaying) R.drawable.ic_widget_pause else R.drawable.ic_widget_play
        )

        // Dynamic theme tinting on play button & brand text (API 31+ clean tinting)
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
        }

        val artBitmap = loadRoundedArtwork(snapshot.artworkPath, if (isLarge) 180 else 128)
        if (artBitmap != null) {
            views.setImageViewBitmap(R.id.widget_artwork, artBitmap)
        } else {
            views.setImageViewResource(R.id.widget_artwork, R.drawable.ic_verdant_logo_mask)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                views.setColorStateList(
                    R.id.widget_artwork,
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

        // Open MainActivity when tapping widget body or artwork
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

        // Transport button PendingIntents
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

    private fun loadRoundedArtwork(path: String?, sizePx: Int): Bitmap? {
        if (path.isNullOrBlank()) return null
        val file = File(path)
        if (!file.exists()) return null
        return runCatching {
            val raw = BitmapFactory.decodeFile(file.absolutePath) ?: return null
            val scaled = Bitmap.createScaledBitmap(raw, sizePx, sizePx, true)
            if (scaled != raw) raw.recycle()
            val output = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(output)
            val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = BitmapShader(scaled, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP)
            }
            val radius = sizePx * 0.22f
            canvas.drawRoundRect(RectF(0f, 0f, sizePx.toFloat(), sizePx.toFloat()), radius, radius, paint)
            scaled.recycle()
            output
        }.getOrNull()
    }

    private fun luminance(color: Int): Float {
        val r = Color.red(color) / 255f
        val g = Color.green(color) / 255f
        val b = Color.blue(color) / 255f
        return 0.2126f * r + 0.7152f * g + 0.0722f * b
    }
}
