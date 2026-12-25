package com.example

import android.app.Application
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

class VerdantApp : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}
