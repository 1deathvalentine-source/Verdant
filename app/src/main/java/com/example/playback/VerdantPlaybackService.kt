package com.example.playback

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Intent
import android.os.Build
import android.os.Handler
import android.os.Looper
import androidx.annotation.OptIn
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.session.DefaultMediaNotificationProvider
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService
import com.example.MainActivity
import com.example.R
import com.example.VerdantApp
import com.google.common.util.concurrent.Futures
import com.google.common.util.concurrent.ListenableFuture

class VerdantPlaybackService : MediaSessionService() {

    private var mediaSession: MediaSession? = null
    private var player: ExoPlayer? = null

    @OptIn(UnstableApi::class)
    override fun onCreate() {
        super.onCreate()
        createNotificationChannel()

        val audioAttributes = AudioAttributes.Builder()
            .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
            .setUsage(C.USAGE_MEDIA)
            .build()

        val exoPlayer = ExoPlayer.Builder(this)
            .setAudioAttributes(audioAttributes, true)
            .setHandleAudioBecomingNoisy(true)
            .setWakeMode(C.WAKE_MODE_LOCAL)
            .build()

        val effectsManager = (application as? VerdantApp)?.container?.audioEffectsManager
        effectsManager?.attachAudioSession(exoPlayer.audioSessionId)

        exoPlayer.addListener(object : Player.Listener {
            override fun onAudioSessionIdChanged(audioSessionId: Int) {
                effectsManager?.attachAudioSession(audioSessionId)
            }

            override fun onIsPlayingChanged(isPlaying: Boolean) {
                pushWidgetSnapshot(exoPlayer)
            }

            override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
                pushWidgetSnapshot(exoPlayer)
            }
        })

        player = exoPlayer
        VerdantServiceBridge.registerPlayer(exoPlayer)

        val sessionActivityIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            this,
            0,
            sessionActivityIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val sessionCallback = object : MediaSession.Callback {
            override fun onAddMediaItems(
                mediaSession: MediaSession,
                controller: MediaSession.ControllerInfo,
                mediaItems: MutableList<MediaItem>
            ): ListenableFuture<MutableList<MediaItem>> {
                val resolved = mediaItems.map { item ->
                    if (item.localConfiguration != null) item else item
                }.toMutableList()
                return Futures.immediateFuture(resolved)
            }
        }

        mediaSession = MediaSession.Builder(this, exoPlayer)
            .setSessionActivity(pendingIntent)
            .setCallback(sessionCallback)
            .build()

        val notificationProvider = DefaultMediaNotificationProvider.Builder(this)
            .setChannelId(CHANNEL_ID)
            .setChannelName(R.string.notification_channel_name)
            .build().apply {
                setSmallIcon(R.drawable.ic_notification_verdant)
            }
        setMediaNotificationProvider(notificationProvider)
    }

    private fun pushWidgetSnapshot(exoPlayer: ExoPlayer) {
        runCatching {
            val meta = exoPlayer.currentMediaItem?.mediaMetadata
            val hasTrack = exoPlayer.currentMediaItem != null
            val deviceSp = getSharedPreferences("device", MODE_PRIVATE)
            val lang = com.example.i18n.AppLanguage.fromCode(
                deviceSp.getString("app_language", com.example.i18n.AppLanguage.SYSTEM.code)
            )
            val strings = com.example.i18n.stringsFor(lang)
            val artRef = meta?.artworkUri?.toString()?.takeIf { it.isNotBlank() }
            com.example.widget.VerdantWidgetUpdater.updateState(
                context = this,
                title = if (hasTrack) meta?.title?.toString()?.takeIf { it.isNotBlank() } ?: strings.untitledTrack else "VERDANT",
                artist = if (hasTrack) meta?.artist?.toString()?.takeIf { it.isNotBlank() } ?: strings.unknownArtist else strings.widgetIdleSubtitle,
                artworkPath = artRef,
                updateArtwork = true,
                hasTrack = hasTrack,
                isPlaying = exoPlayer.isPlaying,
                positionMs = exoPlayer.currentPosition.coerceAtLeast(0L),
                durationMs = exoPlayer.duration.coerceAtLeast(0L),
                idleSubtitle = strings.widgetIdleSubtitle
            )
        }
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaSession? {
        return mediaSession
    }

    override fun onTaskRemoved(rootIntent: Intent?) {
        val currentPlayer = mediaSession?.player
        val keepPlaying = currentPlayer != null &&
            currentPlayer.playWhenReady &&
            currentPlayer.mediaItemCount > 0 &&
            currentPlayer.playbackState != Player.STATE_ENDED &&
            currentPlayer.playbackState != Player.STATE_IDLE
        if (!keepPlaying) {
            stopSelf()
        }
    }

    override fun onDestroy() {
        VerdantServiceBridge.unregisterPlayer()
        mediaSession?.run {
            player.release()
            release()
            mediaSession = null
        }
        player = null
        super.onDestroy()
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = getSystemService(NotificationManager::class.java) ?: return
            val channel = NotificationChannel(
                CHANNEL_ID,
                getString(R.string.notification_channel_name),
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = getString(R.string.notification_channel_desc)
                setShowBadge(false)
                lockscreenVisibility = android.app.Notification.VISIBILITY_PUBLIC
            }
            manager.createNotificationChannel(channel)
        }
    }

    companion object {
        const val CHANNEL_ID = "verdant_playback_channel"
    }
}

object VerdantServiceBridge {
    private val mainHandler = Handler(Looper.getMainLooper())

    @Volatile
    private var activePlayer: ExoPlayer? = null

    fun registerPlayer(player: ExoPlayer) {
        activePlayer = player
    }

    fun unregisterPlayer() {
        activePlayer = null
    }

    fun togglePlayPause(): Boolean {
        val p = activePlayer ?: return false
        mainHandler.post {
            if (p.isPlaying) {
                p.pause()
            } else if (p.mediaItemCount > 0) {
                if (p.playbackState == Player.STATE_ENDED) p.seekTo(0, 0L)
                p.prepare()
                p.play()
            }
        }
        return true
    }

    fun skipNext(): Boolean {
        val p = activePlayer ?: return false
        mainHandler.post {
            if (p.hasNextMediaItem()) {
                p.seekToNextMediaItem()
                p.play()
            } else if (p.mediaItemCount > 0) {
                p.seekTo(0, 0L)
                p.play()
            }
        }
        return true
    }

    fun skipPrevious(): Boolean {
        val p = activePlayer ?: return false
        mainHandler.post {
            if (p.currentPosition > 3500L) {
                p.seekTo(0L)
            } else if (p.hasPreviousMediaItem()) {
                p.seekToPreviousMediaItem()
                p.play()
            } else if (p.mediaItemCount > 0) {
                p.seekTo(0L)
            }
        }
        return true
    }

    fun setHandleAudioFocus(enabled: Boolean) {
        mainHandler.post {
            activePlayer?.let { p ->
                val attrs = AudioAttributes.Builder()
                    .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
                    .setUsage(C.USAGE_MEDIA)
                    .build()
                p.setAudioAttributes(attrs, enabled)
            }
        }
    }

    fun setPlayerVolume(volume: Float) {
        mainHandler.post {
            activePlayer?.volume = volume.coerceIn(0f, 1f)
        }
    }
}
