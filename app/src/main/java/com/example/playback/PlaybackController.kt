package com.example.playback

import android.content.ComponentName
import android.content.Context
import android.media.AudioManager
import android.net.Uri
import androidx.compose.runtime.Immutable
import androidx.core.content.ContextCompat
import androidx.core.net.toUri
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.example.data.model.RepeatMode
import com.example.data.model.Track
import com.google.common.util.concurrent.ListenableFuture
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.File

@Immutable
data class PlaybackProgress(
    val positionMs: Long = 0L,
    val durationMs: Long = 0L
)

@Immutable
data class PlaybackUiState(
    val currentTrack: Track? = null,
    val queue: List<Track> = emptyList(),
    val currentIndex: Int = -1,
    val isPlaying: Boolean = false,
    val isBuffering: Boolean = false,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val shuffleEnabled: Boolean = false,
    val repeatMode: RepeatMode = RepeatMode.OFF,
    val contextLabel: String = "Медиатека",
    val mediaVolume: Float = 0.7f,
    val sleepTimerRemainingSec: Int? = null,
    val crossfadeSeconds: Int = 0
)

class PlaybackController(
    private val context: Context,
    private val onTrackStarted: (String) -> Unit,
    private val onPlaybackError: (String) -> Unit = {}
) {
    private data class PendingPlayRequest(
        val tracks: List<Track>,
        val startIndex: Int,
        val contextLabel: String,
        val startShuffled: Boolean
    )

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var controllerFuture: ListenableFuture<MediaController>? = null
    private var controller: MediaController? = null
    private var pendingPlayRequest: PendingPlayRequest? = null
    private var pendingShuffle: Boolean? = null
    private var pendingRepeat: RepeatMode? = null
    private var progressJob: Job? = null
    private var sleepTimerJob: Job? = null
    private var crossfadeJob: Job? = null
    private var lastReportedTrackKey: String? = null
    private var trackCatalogMap: Map<String, Track> = emptyMap()

    private val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager

    private val _state = MutableStateFlow(PlaybackUiState(mediaVolume = readSystemMediaVolume()))
    val state: StateFlow<PlaybackUiState> = _state.asStateFlow()

    private val _progress = MutableStateFlow(PlaybackProgress())
    val progress: StateFlow<PlaybackProgress> = _progress.asStateFlow()

    private val playerListener = object : Player.Listener {
        override fun onIsPlayingChanged(isPlaying: Boolean) {
            _state.update { it.copy(isPlaying = isPlaying) }
            if (isPlaying) startProgressLoop() else stopProgressLoop()
        }

        override fun onPlaybackStateChanged(playbackState: Int) {
            _state.update { it.copy(isBuffering = playbackState == Player.STATE_BUFFERING) }
            syncFromPlayer()
        }

        override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
            syncFromPlayer()
            val key = mediaItem?.mediaId
            if (!key.isNullOrBlank() && key != lastReportedTrackKey) {
                lastReportedTrackKey = key
                onTrackStarted(key)
                if (_state.value.crossfadeSeconds > 0 && reason == Player.MEDIA_ITEM_TRANSITION_REASON_AUTO) {
                    runFadeIn(_state.value.crossfadeSeconds)
                }
            }
        }

        override fun onShuffleModeEnabledChanged(shuffleModeEnabled: Boolean) {
            _state.update { it.copy(shuffleEnabled = shuffleModeEnabled) }
        }

        override fun onRepeatModeChanged(repeatMode: Int) {
            _state.update { it.copy(repeatMode = fromMedia3Repeat(repeatMode)) }
        }

        override fun onTimelineChanged(timeline: androidx.media3.common.Timeline, reason: Int) {
            syncFromPlayer()
        }

        override fun onPlayerError(error: PlaybackException) {
            val failedTitle = _state.value.currentTrack?.title ?: "audio"
            onPlaybackError(failedTitle)
            runCatching {
                controller?.let { mc ->
                    if (mc.hasNextMediaItem()) {
                        mc.seekToNextMediaItem()
                        mc.prepare()
                        mc.play()
                    } else {
                        _state.update { it.copy(isPlaying = false, isBuffering = false) }
                    }
                }
            }
        }
    }

    fun connect() {
        if (controllerFuture != null) return
        val token = SessionToken(context, ComponentName(context, VerdantPlaybackService::class.java))
        val future = MediaController.Builder(context, token).buildAsync()
        controllerFuture = future
        future.addListener({
            val mc = runCatching { future.get() }.getOrNull() ?: run {
                controllerFuture = null
                return@addListener
            }
            controller = mc
            mc.addListener(playerListener)

            pendingShuffle?.let {
                mc.shuffleModeEnabled = it
                pendingShuffle = null
            }
            pendingRepeat?.let {
                mc.repeatMode = toMedia3Repeat(it)
                pendingRepeat = null
            }

            val pending = pendingPlayRequest
            if (pending != null) {
                pendingPlayRequest = null
                executePlayRequest(mc, pending)
            } else {
                syncFromPlayer()
            }
            if (mc.isPlaying) startProgressLoop()
        }, ContextCompat.getMainExecutor(context))
    }

    fun updateTrackCatalog(tracks: List<Track>) {
        trackCatalogMap = tracks.associateBy { it.trackKey }
        _state.update { current ->
            val updatedQueue = current.queue.map { trackCatalogMap[it.trackKey] ?: it }
            val updatedCurrent = current.currentTrack?.let { trackCatalogMap[it.trackKey] ?: it }
            current.copy(queue = updatedQueue, currentTrack = updatedCurrent)
        }
    }

    fun applyPlaybackSettings(shuffle: Boolean, repeatMode: RepeatMode, crossfadeSeconds: Int) {
        _state.update { it.copy(crossfadeSeconds = crossfadeSeconds) }
        val mc = controller
        if (mc == null) {
            pendingShuffle = shuffle
            pendingRepeat = repeatMode
            return
        }
        mc.shuffleModeEnabled = shuffle
        mc.repeatMode = toMedia3Repeat(repeatMode)
    }

    fun playTracks(
        tracks: List<Track>,
        startIndex: Int = 0,
        contextLabel: String = "Медиатека",
        startShuffled: Boolean = false
    ) {
        if (tracks.isEmpty()) return
        val safeIndex = startIndex.coerceIn(0, tracks.lastIndex)
        val request = PendingPlayRequest(tracks, safeIndex, contextLabel, startShuffled)
        _progress.value = PlaybackProgress(0L, tracks[safeIndex].durationMs)
        _state.update {
            it.copy(
                queue = tracks,
                currentIndex = safeIndex,
                currentTrack = tracks[safeIndex],
                contextLabel = contextLabel,
                shuffleEnabled = startShuffled,
                positionMs = 0L,
                durationMs = tracks[safeIndex].durationMs
            )
        }
        val mc = controller
        if (mc == null) {
            pendingPlayRequest = request
            connect()
            return
        }
        executePlayRequest(mc, request)
    }

    private fun executePlayRequest(mc: MediaController, request: PendingPlayRequest) {
        val mediaItems = request.tracks.map { it.toMediaItem() }
        VerdantServiceBridge.setPlayerVolume(1f)
        mc.shuffleModeEnabled = request.startShuffled
        mc.setMediaItems(mediaItems, request.startIndex, 0L)
        mc.prepare()
        mc.play()
        val startedKey = request.tracks[request.startIndex].trackKey
        lastReportedTrackKey = startedKey
        onTrackStarted(startedKey)
    }

    fun togglePlayPause() {
        val mc = controller ?: run {
            connect()
            return
        }
        if (mc.isPlaying) {
            mc.pause()
        } else {
            if (mc.playbackState == Player.STATE_IDLE && _state.value.queue.isNotEmpty()) {
                val idx = _state.value.currentIndex.coerceIn(0, _state.value.queue.lastIndex)
                mc.setMediaItems(_state.value.queue.map { it.toMediaItem() }, idx, _state.value.positionMs)
                mc.prepare()
            } else if (mc.playbackState == Player.STATE_ENDED && mc.mediaItemCount > 0) {
                mc.seekTo(0, 0L)
            }
            mc.play()
        }
    }

    fun next() {
        controller?.let { mc ->
            if (mc.hasNextMediaItem()) {
                mc.seekToNextMediaItem()
                mc.play()
            } else if (mc.mediaItemCount > 0) {
                mc.seekTo(0, 0L)
                mc.play()
            }
        }
    }

    fun previous() {
        controller?.let { mc ->
            if (mc.currentPosition > 3500L) {
                mc.seekTo(0L)
            } else if (mc.hasPreviousMediaItem()) {
                mc.seekToPreviousMediaItem()
                mc.play()
            } else if (mc.mediaItemCount > 0 && _state.value.repeatMode == RepeatMode.ALL) {
                mc.seekTo(mc.mediaItemCount - 1, 0L)
                mc.play()
            } else if (mc.mediaItemCount > 0) {
                mc.seekTo(0L)
            }
        }
    }

    fun seekTo(positionMs: Long) {
        val clamped = positionMs.coerceAtLeast(0L)
        _progress.update { it.copy(positionMs = clamped) }
        controller?.seekTo(clamped)
    }

    fun toggleShuffle(): Boolean {
        val next = !(_state.value.shuffleEnabled)
        controller?.shuffleModeEnabled = next
        _state.update { it.copy(shuffleEnabled = next) }
        return next
    }

    fun cycleRepeatMode(): RepeatMode {
        val next = when (_state.value.repeatMode) {
            RepeatMode.OFF -> RepeatMode.ALL
            RepeatMode.ALL -> RepeatMode.ONE
            RepeatMode.ONE -> RepeatMode.OFF
        }
        controller?.repeatMode = toMedia3Repeat(next)
        _state.update { it.copy(repeatMode = next) }
        return next
    }

    fun playNext(track: Track) {
        val mc = controller ?: run {
            playTracks(listOf(track), 0, track.album)
            return
        }
        if (mc.mediaItemCount == 0) {
            playTracks(listOf(track), 0, track.album)
            return
        }
        val insertIdx = (mc.currentMediaItemIndex + 1).coerceAtMost(mc.mediaItemCount)
        mc.addMediaItem(insertIdx, track.toMediaItem())
        syncFromPlayer()
    }

    fun addToQueue(track: Track) {
        val mc = controller ?: run {
            playTracks(listOf(track), 0, track.album)
            return
        }
        if (mc.mediaItemCount == 0) {
            playTracks(listOf(track), 0, track.album)
            return
        }
        mc.addMediaItem(track.toMediaItem())
        syncFromPlayer()
    }

    fun removeFromQueue(index: Int) {
        val mc = controller ?: return
        if (index !in 0 until mc.mediaItemCount) return
        mc.removeMediaItem(index)
        syncFromPlayer()
    }

    fun moveQueueItem(fromIndex: Int, toIndex: Int) {
        val mc = controller ?: return
        if (fromIndex == toIndex) return
        if (fromIndex !in 0 until mc.mediaItemCount || toIndex !in 0 until mc.mediaItemCount) return
        mc.moveMediaItem(fromIndex, toIndex)
        syncFromPlayer()
    }

    fun playQueueIndex(index: Int) {
        val mc = controller ?: return
        if (index !in 0 until mc.mediaItemCount) return
        mc.seekTo(index, 0L)
        mc.play()
        syncFromPlayer()
    }

    fun clearQueue() {
        val mc = controller ?: return
        mc.stop()
        mc.clearMediaItems()
        lastReportedTrackKey = null
        _progress.value = PlaybackProgress(0L, 0L)
        _state.update {
            it.copy(
                queue = emptyList(),
                currentTrack = null,
                currentIndex = -1,
                isPlaying = false,
                positionMs = 0L,
                durationMs = 0L
            )
        }
        com.example.widget.VerdantWidgetUpdater.updateState(
            context = context,
            title = "VERDANT",
            artist = "",
            artworkPath = null,
            updateArtwork = true,
            hasTrack = false,
            isPlaying = false,
            positionMs = 0L,
            durationMs = 0L
        )
    }

    fun setMediaVolume(volume: Float) {
        val clamped = volume.coerceIn(0f, 1f)
        _state.update { it.copy(mediaVolume = clamped) }
        val am = audioManager ?: return
        val max = am.getStreamMaxVolume(AudioManager.STREAM_MUSIC)
        if (max > 0) {
            val target = (clamped * max).toInt().coerceIn(0, max)
            runCatching { am.setStreamVolume(AudioManager.STREAM_MUSIC, target, 0) }
        }
    }

    fun refreshVolume() {
        _state.update { it.copy(mediaVolume = readSystemMediaVolume()) }
    }

    fun setSleepTimer(minutes: Int?) {
        sleepTimerJob?.cancel()
        if (minutes == null || minutes <= 0) {
            VerdantServiceBridge.setPlayerVolume(1f)
            _state.update { it.copy(sleepTimerRemainingSec = null) }
            return
        }
        val totalSec = minutes * 60
        _state.update { it.copy(sleepTimerRemainingSec = totalSec) }
        sleepTimerJob = scope.launch {
            var remaining = totalSec
            while (remaining > 0) {
                delay(1000L)
                remaining -= 1
                _state.update { it.copy(sleepTimerRemainingSec = remaining) }
                if (remaining in 1..4) {
                    crossfadeJob?.cancel()
                    VerdantServiceBridge.setPlayerVolume(remaining / 4f)
                }
            }
            controller?.pause()
            VerdantServiceBridge.setPlayerVolume(1f)
            _state.update { it.copy(sleepTimerRemainingSec = null) }
        }
    }

    private fun runFadeIn(seconds: Int) {
        crossfadeJob?.cancel()
        crossfadeJob = scope.launch {
            val steps = (seconds * 5).coerceIn(4, 30)
            for (i in 1..steps) {
                VerdantServiceBridge.setPlayerVolume(i.toFloat() / steps.toFloat())
                delay(200L)
            }
            VerdantServiceBridge.setPlayerVolume(1f)
        }
    }

    private fun startProgressLoop() {
        if (progressJob?.isActive == true) return
        progressJob = scope.launch {
            var tick = 0
            while (true) {
                controller?.let { mc ->
                    val dur = if (mc.duration > 0L) mc.duration else _state.value.currentTrack?.durationMs ?: 0L
                    val pos = mc.currentPosition.coerceAtLeast(0L)
                    // Update ONLY _progress so root app & list screens never recompose!
                    _progress.value = PlaybackProgress(positionMs = pos, durationMs = dur)
                    if (tick % 20 == 0) {
                        val cur = _state.value.currentTrack
                        val artRef = cur?.artworkPath?.takeIf { it.isNotBlank() }
                            ?: mc.currentMediaItem?.mediaMetadata?.artworkUri?.toString()?.takeIf { it.isNotBlank() }
                        com.example.widget.VerdantWidgetUpdater.updateState(
                            context = context,
                            title = cur?.title,
                            artist = cur?.artist,
                            artworkPath = artRef,
                            updateArtwork = cur != null,
                            hasTrack = cur != null,
                            isPlaying = mc.isPlaying,
                            positionMs = pos,
                            durationMs = dur
                        )
                    }
                    tick++
                }
                delay(250L)
            }
        }
    }

    private fun stopProgressLoop() {
        progressJob?.cancel()
        progressJob = null
    }

    private fun syncFromPlayer() {
        val mc = controller ?: return
        val count = mc.mediaItemCount
        val queue = buildList {
            for (i in 0 until count) {
                val item = mc.getMediaItemAt(i)
                val track = trackCatalogMap[item.mediaId] ?: Track(
                    trackKey = item.mediaId,
                    uriString = item.localConfiguration?.uri?.toString() ?: "",
                    title = item.mediaMetadata.title?.toString() ?: "Untitled",
                    artist = item.mediaMetadata.artist?.toString() ?: "Unknown artist",
                    album = item.mediaMetadata.albumTitle?.toString() ?: "Unknown album",
                    durationMs = 0L,
                    dateAddedMs = 0L,
                    sizeBytes = 0L,
                    mimeType = "audio/*",
                    displayName = "",
                    folderPath = "",
                    artworkPath = item.mediaMetadata.artworkUri?.let { uri ->
                        if (uri.scheme == "content") uri.toString() else uri.path
                    },
                    bitrateKbps = 0,
                    sampleRateHz = 0,
                    trackNumber = 0
                )
                add(track)
            }
        }
        val idx = if (count > 0) mc.currentMediaItemIndex.coerceIn(0, count - 1) else -1
        val current = if (idx in queue.indices) queue[idx] else null
        val pos = mc.currentPosition.coerceAtLeast(0L)
        val dur = if (mc.duration > 0L) mc.duration else current?.durationMs ?: 0L
        _progress.value = PlaybackProgress(positionMs = pos, durationMs = dur)
        _state.update {
            it.copy(
                queue = queue,
                currentIndex = idx,
                currentTrack = current,
                isPlaying = mc.isPlaying,
                positionMs = pos,
                durationMs = dur,
                shuffleEnabled = mc.shuffleModeEnabled,
                repeatMode = fromMedia3Repeat(mc.repeatMode)
            )
        }
    }

    private fun readSystemMediaVolume(): Float {
        val am = audioManager ?: return 0.7f
        val max = am.getStreamMaxVolume(AudioManager.STREAM_MUSIC)
        if (max <= 0) return 0.7f
        return am.getStreamVolume(AudioManager.STREAM_MUSIC).toFloat() / max.toFloat()
    }

    private fun Track.toMediaItem(): MediaItem {
        val artworkUri = artworkPath?.takeIf { it.isNotBlank() }?.let { path ->
            if (path.startsWith("content://") || path.startsWith("file://")) {
                path.toUri()
            } else {
                Uri.fromFile(File(path))
            }
        }
        val meta = MediaMetadata.Builder()
            .setTitle(title)
            .setArtist(artist)
            .setAlbumTitle(album)
            .apply {
                if (artworkUri != null) setArtworkUri(artworkUri)
            }
            .build()
        return MediaItem.Builder()
            .setMediaId(trackKey)
            .setUri(uriString.toUri())
            .setMediaMetadata(meta)
            .build()
    }

    private fun toMedia3Repeat(mode: RepeatMode): Int = when (mode) {
        RepeatMode.OFF -> Player.REPEAT_MODE_OFF
        RepeatMode.ALL -> Player.REPEAT_MODE_ALL
        RepeatMode.ONE -> Player.REPEAT_MODE_ONE
    }

    private fun fromMedia3Repeat(mode: Int): RepeatMode = when (mode) {
        Player.REPEAT_MODE_ALL -> RepeatMode.ALL
        Player.REPEAT_MODE_ONE -> RepeatMode.ONE
        else -> RepeatMode.OFF
    }

    fun release() {
        stopProgressLoop()
        sleepTimerJob?.cancel()
        crossfadeJob?.cancel()
        controllerFuture?.let { MediaController.releaseFuture(it) }
        controllerFuture = null
        controller = null
    }
}
