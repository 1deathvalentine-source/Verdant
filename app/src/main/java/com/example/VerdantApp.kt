package com.example

import android.app.ActivityManager
import android.app.Application
import coil.ImageLoader
import coil.ImageLoaderFactory
import coil.disk.DiskCache
import coil.memory.MemoryCache
import com.example.data.db.VerdantDatabase
import com.example.data.prefs.VerdantPreferences
import com.example.data.repository.MusicRepository
import com.example.data.scanner.SafMusicScanner
import com.example.playback.AudioEffectsManager
import com.example.playback.PlaybackController
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class AppContainer(app: Application) {
    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    val appContext = app.applicationContext
    val isLowEndDevice: Boolean = runCatching {
        val am = app.getSystemService(ActivityManager::class.java)
        val lowRam = am?.isLowRamDevice == true
        val memClass = am?.memoryClass ?: 256
        val cores = Runtime.getRuntime().availableProcessors()
        lowRam || memClass <= 192 || cores <= 4
    }.getOrDefault(false)

    val database: VerdantDatabase = VerdantDatabase.getInstance(app)
    val preferences: VerdantPreferences = VerdantPreferences(app)
    val scanner: SafMusicScanner = SafMusicScanner(app)
    val repository: MusicRepository = MusicRepository(
        context = app,
        dao = database.verdantDao(),
        prefs = preferences,
        scanner = scanner
    )
    val audioEffectsManager: AudioEffectsManager = AudioEffectsManager(app)
    val playbackController: PlaybackController = PlaybackController(
        context = app,
        onTrackStarted = { trackKey ->
            appScope.launch { repository.recordTrackPlayed(trackKey) }
        },
        onPlaybackError = { message ->
            android.os.Handler(android.os.Looper.getMainLooper()).post {
                android.widget.Toast.makeText(app, message, android.widget.Toast.LENGTH_SHORT).show()
            }
        }
    )
}

class VerdantApp : Application(), ImageLoaderFactory {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }

    override fun newImageLoader(): ImageLoader {
        val lowEnd = if (::container.isInitialized) container.isLowEndDevice else false
        return ImageLoader.Builder(this)
            .memoryCache {
                MemoryCache.Builder(this)
                    .maxSizePercent(if (lowEnd) 0.12 else 0.18)
                    .build()
            }
            .diskCache {
                DiskCache.Builder()
                    .directory(cacheDir.resolve("coil_art_cache"))
                    .maxSizeBytes(if (lowEnd) 24L * 1024L * 1024L else 48L * 1024L * 1024L)
                    .build()
            }
            .allowRgb565(true)
            .allowHardware(true)
            .crossfade(false)
            .respectCacheHeaders(false)
            .build()
    }
}
