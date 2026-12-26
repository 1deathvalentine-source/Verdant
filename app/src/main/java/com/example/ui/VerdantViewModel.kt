package com.example.ui

import android.net.Uri
import androidx.compose.ui.graphics.Color
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.AppContainer
import com.example.data.model.AppSettings
import com.example.data.model.FolderAccessStatus
import com.example.data.model.LibrarySnapshot
import com.example.data.model.RepeatMode
import com.example.data.model.ScanState
import com.example.data.model.SortOrder
import com.example.data.model.Track
import com.example.data.scanner.ArtworkPaletteCache
import com.example.i18n.AppLanguage
import com.example.i18n.VerdantStrings
import com.example.i18n.stringsFor
import com.example.playback.AudioEffectsState
import com.example.playback.PlaybackProgress
import com.example.playback.PlaybackUiState
import com.example.playback.VerdantServiceBridge
import com.example.ui.theme.AppIconSwitcher
import com.example.ui.theme.VerdantPresets
import com.example.ui.theme.VerdantThemeConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class VerdantViewModel(private val container: AppContainer) : ViewModel() {

    private val repo = container.repository
    private val playback = container.playbackController
    private val effects = container.audioEffectsManager

    val isLowEndDevice: Boolean = container.isLowEndDevice
    val initialLaunchAnimationEnabled: Boolean = repo.isLaunchAnimationEnabledSync()
    private val initialLanguage: AppLanguage = repo.getAppLanguageSync()

    val settings: StateFlow<AppSettings> = repo.settingsFlow
        .stateIn(
            viewModelScope,
            SharingStarted.Eagerly,
            AppSettings(
                launchAnimationEnabled = initialLaunchAnimationEnabled,
                appLanguage = initialLanguage
            )
        )

    val appLanguage: StateFlow<AppLanguage> = settings
        .map { it.appLanguage }
        .distinctUntilChanged()
        .stateIn(viewModelScope, SharingStarted.Eagerly, initialLanguage)

    val strings: StateFlow<VerdantStrings> = appLanguage
        .map { stringsFor(it) }
        .stateIn(viewModelScope, SharingStarted.Eagerly, stringsFor(initialLanguage))

    val library: StateFlow<LibrarySnapshot> = repo.librarySnapshotFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, LibrarySnapshot())

    val playbackState: StateFlow<PlaybackUiState> = playback.state
    val playbackProgress: StateFlow<PlaybackProgress> = playback.progress
    val audioEffectsState: StateFlow<AudioEffectsState> = effects.state

    private val _audioOutputLabel = MutableStateFlow(stringsFor(initialLanguage).outputSpeaker)
    val audioOutputLabel: StateFlow<String> = _audioOutputLabel.asStateFlow()

    val customThemes: StateFlow<List<VerdantThemeConfig>> = settings
        .map { it.customThemesJson }
        .distinctUntilChanged()
        .map { VerdantThemeConfig.listFromJsonString(it) }
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val activeTheme: StateFlow<VerdantThemeConfig> = combine(settings, customThemes) { s, custom ->
        VerdantPresets.byId(s.activeThemeId, custom)
    }.distinctUntilChanged().stateIn(viewModelScope, SharingStarted.Eagerly, VerdantPresets.EmeraldBlack)

    private val _folderAccessStatus = MutableStateFlow(FolderAccessStatus.NONE)
    val folderAccessStatus: StateFlow<FolderAccessStatus> = _folderAccessStatus.asStateFlow()

    private val _folderChecked = MutableStateFlow(false)
    val folderChecked: StateFlow<Boolean> = _folderChecked.asStateFlow()

    private val _scanState = MutableStateFlow(ScanState())
    val scanState: StateFlow<ScanState> = _scanState.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _artworkAmbientColor = MutableStateFlow<Color?>(null)
    val artworkAmbientColor: StateFlow<Color?> = _artworkAmbientColor.asStateFlow()

    private val _cacheSizeBytes = MutableStateFlow(0L)
    val cacheSizeBytes: StateFlow<Long> = _cacheSizeBytes.asStateFlow()

    private val _messages = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val messages: SharedFlow<String> = _messages.asSharedFlow()

    private var hasSyncedInitialSettings = false

    init {
        playback.connect()
        refreshCacheSize()
        refreshAudioOutputLabel()

        viewModelScope.launch {
            library.collect { snapshot ->
                playback.updateTrackCatalog(snapshot.allTracks)
            }
        }

        viewModelScope.launch {
            repo.settingsFlow.map { it.musicFolderUri }.distinctUntilChanged().collect { uri ->
                val status = withContext(Dispatchers.IO) { repo.checkFolderAccess(uri) }
                _folderAccessStatus.value = status
                _folderChecked.value = true
                if (status == FolderAccessStatus.ACCESSIBLE && !uri.isNullOrBlank() && library.value.allTracks.isEmpty()) {
                    rescanCurrentFolder(silentIfEmpty = true)
                }
            }
        }

        viewModelScope.launch {
            settings.collect { s ->
                withContext(Dispatchers.IO) {
                    effects.applyPersistedPreferences(
                        eqEnabled = s.eqEnabled,
                        eqJson = s.eqBandLevelsJson,
                        loudnessEnabled = s.loudnessNormalizationEnabled
                    )
                }
                VerdantServiceBridge.setHandleAudioFocus(s.audioFocusEnabled)
                if (!hasSyncedInitialSettings) {
                    hasSyncedInitialSettings = true
                    playback.applyPlaybackSettings(s.shuffleEnabled, s.repeatMode, s.crossfadeSeconds)
                }
            }
        }

        viewModelScope.launch {
            playbackState
                .map { it.currentTrack?.artworkPath }
                .distinctUntilChanged()
                .collect { path ->
                    if (path.isNullOrBlank()) {
                        _artworkAmbientColor.value = null
                    } else {
                        val color = ArtworkPaletteCache.getDominantColor(path, activeTheme.value.accent)
                        _artworkAmbientColor.value = color
                    }
                }
        }

        viewModelScope.launch(Dispatchers.IO) {
            activeTheme
                .distinctUntilChanged { old, new ->
                    old.id == new.id &&
                        old.accentHex == new.accentHex &&
                        old.secondaryAccentHex == new.secondaryAccentHex &&
                        old.backgroundHex == new.backgroundHex &&
                        old.secondaryBackgroundHex == new.secondaryBackgroundHex &&
                        old.gradientEndHex == new.gradientEndHex
                }
                .collect { theme ->
                    runCatching { AppIconSwitcher.syncForTheme(container.appContext, theme) }
                    com.example.widget.VerdantWidgetUpdater.updateState(
                        context = container.appContext,
                        accentColor = theme.accentHex.toInt(),
                        secondaryAccentColor = theme.secondaryAccentHex.toInt(),
                        bgColor = theme.secondaryBackgroundHex.toInt(),
                        idleSubtitle = strings.value.widgetIdleSubtitle
                    )
                }
        }

        viewModelScope.launch(Dispatchers.IO) {
            strings.collect { s ->
                _audioOutputLabel.value = effects.getActiveOutputDeviceLabel(s)
                com.example.widget.VerdantWidgetUpdater.updateState(
                    context = container.appContext,
                    idleSubtitle = s.widgetIdleSubtitle
                )
            }
        }
    }

    fun refreshFolderAccess() {
        viewModelScope.launch(Dispatchers.IO) {
            val status = repo.checkFolderAccess(settings.value.musicFolderUri)
            _folderAccessStatus.value = status
        }
    }

    fun refreshAudioOutputLabel() {
        viewModelScope.launch(Dispatchers.IO) {
            _audioOutputLabel.value = effects.getActiveOutputDeviceLabel(strings.value)
        }
    }

    fun setAppLanguage(language: AppLanguage) {
        viewModelScope.launch {
            repo.setAppLanguage(language)
        }
    }

    fun onFolderSelected(treeUri: Uri) {
        viewModelScope.launch {
            _scanState.value = ScanState(isScanning = true, scannedCount = 0)
            try {
                val count = repo.selectAndScanFolder(treeUri) { progress ->
                    _scanState.update { it.copy(scannedCount = progress) }
                }
                _folderAccessStatus.value = FolderAccessStatus.ACCESSIBLE
                _scanState.value = ScanState(isScanning = false, lastScanResultCount = count)
                refreshCacheSize()
                _messages.tryEmit(strings.value.toastFoundTracks(count))
            } catch (e: Exception) {
                _scanState.value = ScanState(
                    isScanning = false,
                    errorMessage = strings.value.toastFolderReadError
                )
                _messages.tryEmit(strings.value.toastScanError)
            }
        }
    }

    fun rescanCurrentFolder(silentIfEmpty: Boolean = false) {
        val uri = settings.value.musicFolderUri ?: return
        if (_scanState.value.isScanning) return
        viewModelScope.launch {
            val status = withContext(Dispatchers.IO) { repo.checkFolderAccess(uri) }
            _folderAccessStatus.value = status
            if (status != FolderAccessStatus.ACCESSIBLE) {
                if (!silentIfEmpty) _messages.tryEmit(strings.value.toastFolderLost)
                return@launch
            }
            _scanState.value = ScanState(isScanning = true, scannedCount = 0)
            try {
                val count = repo.rescanFolder(uri) { progress ->
                    _scanState.update { it.copy(scannedCount = progress) }
                }
                _scanState.value = ScanState(isScanning = false, lastScanResultCount = count)
                refreshCacheSize()
                if (!silentIfEmpty || count > 0) {
                    _messages.tryEmit(strings.value.toastFoundTracks(count))
                }
            } catch (_: Throwable) {
                _scanState.value = ScanState(isScanning = false, errorMessage = strings.value.toastScanError)
                _messages.tryEmit(strings.value.toastRefreshError)
            }
        }
    }

    fun updateSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun setSortOrder(order: SortOrder) {
        viewModelScope.launch { repo.setSortOrder(order) }
    }

    // Playback actions
    fun playTracks(
        tracks: List<Track>,
        startIndex: Int = 0,
        contextLabel: String = strings.value.contextLibrary,
        startShuffled: Boolean = false
    ) {
        playback.playTracks(tracks, startIndex, contextLabel, startShuffled)
    }

    fun togglePlayPause() = playback.togglePlayPause()
    fun nextTrack() = playback.next()
    fun previousTrack() = playback.previous()
    fun seekTo(ms: Long) = playback.seekTo(ms)

    fun toggleShuffle() {
        val next = playback.toggleShuffle()
        viewModelScope.launch { repo.setShuffleEnabled(next) }
    }

    fun cycleRepeatMode() {
        val next = playback.cycleRepeatMode()
        viewModelScope.launch { repo.setRepeatMode(next) }
    }

    fun playNext(track: Track) {
        playback.playNext(track)
        _messages.tryEmit(strings.value.toastWillPlayNext)
    }

    fun addToQueue(track: Track) {
        playback.addToQueue(track)
        _messages.tryEmit(strings.value.toastAddedToQueue)
    }

    fun removeFromQueue(index: Int) = playback.removeFromQueue(index)
    fun moveQueueItem(from: Int, to: Int) = playback.moveQueueItem(from, to)
    fun playQueueIndex(index: Int) = playback.playQueueIndex(index)
    fun clearQueue() = playback.clearQueue()

    fun setVolume(volume: Float) = playback.setMediaVolume(volume)
    fun refreshVolume() = playback.refreshVolume()

    fun setSleepTimer(minutes: Int?) {
        playback.setSleepTimer(minutes)
        if (minutes == null || minutes <= 0) {
            _messages.tryEmit(strings.value.toastSleepOff)
        } else {
            _messages.tryEmit(strings.value.toastSleepSet(minutes))
        }
    }

    // Library mutations
    fun toggleFavorite(trackKey: String) {
        viewModelScope.launch { repo.toggleFavorite(trackKey) }
    }

    fun createPlaylist(name: String) {
        if (name.isBlank()) return
        viewModelScope.launch {
            repo.createPlaylist(name)
            _messages.tryEmit(strings.value.toastPlaylistCreated(name.trim()))
        }
    }

    fun renamePlaylist(playlistId: Long, newName: String) {
        if (newName.isBlank()) return
        viewModelScope.launch {
            repo.renamePlaylist(playlistId, newName)
            _messages.tryEmit(strings.value.toastPlaylistRenamed)
        }
    }

    fun deletePlaylist(playlistId: Long) {
        viewModelScope.launch {
            repo.deletePlaylist(playlistId)
            _messages.tryEmit(strings.value.toastPlaylistDeleted)
        }
    }

    fun addTrackToPlaylist(playlistId: Long, playlistName: String, trackKey: String) {
        viewModelScope.launch {
            repo.addTrackToPlaylist(playlistId, trackKey)
            _messages.tryEmit(strings.value.toastAddedToPlaylist(playlistName))
        }
    }

    fun removeTrackFromPlaylist(playlistId: Long, trackKey: String) {
        viewModelScope.launch {
            repo.removeTrackFromPlaylist(playlistId, trackKey)
        }
    }

    fun observePlaylistTracks(playlistId: Long): Flow<List<Track>> {
        return repo.observePlaylistTracks(playlistId)
    }

    // Themes
    fun selectTheme(themeId: String) {
        viewModelScope.launch { repo.setActiveThemeId(themeId) }
    }

    fun saveCustomTheme(theme: VerdantThemeConfig, applyImmediately: Boolean = true) {
        viewModelScope.launch {
            val current = customThemes.value.toMutableList()
            val idx = current.indexOfFirst { it.id == theme.id }
            val normalized = theme.copy(isCustom = true)
            if (idx >= 0) current[idx] = normalized else current.add(0, normalized)
            repo.setCustomThemesJson(VerdantThemeConfig.listToJsonString(current))
            if (applyImmediately) repo.setActiveThemeId(normalized.id)
            _messages.tryEmit(strings.value.toastThemeSaved(normalized.name))
        }
    }

    fun renameCustomTheme(themeId: String, newName: String) {
        if (newName.isBlank()) return
        viewModelScope.launch {
            val updated = customThemes.value.map {
                if (it.id == themeId) it.copy(name = newName.trim()) else it
            }
            repo.setCustomThemesJson(VerdantThemeConfig.listToJsonString(updated))
            _messages.tryEmit(strings.value.toastThemeRenamed)
        }
    }

    fun deleteCustomTheme(themeId: String) {
        viewModelScope.launch {
            val updated = customThemes.value.filterNot { it.id == themeId }
            repo.setCustomThemesJson(VerdantThemeConfig.listToJsonString(updated))
            if (settings.value.activeThemeId == themeId) {
                repo.setActiveThemeId(VerdantPresets.EmeraldBlack.id)
            }
            _messages.tryEmit(strings.value.toastThemeDeleted)
        }
    }

    fun restoreDefaultTheme() {
        viewModelScope.launch {
            repo.setActiveThemeId(VerdantPresets.EmeraldBlack.id)
            _messages.tryEmit(strings.value.toastThemeRestored)
        }
    }

    // Settings
    fun setAnimationsEnabled(enabled: Boolean) {
        viewModelScope.launch { repo.setAnimationsEnabled(enabled) }
    }

    fun setLaunchAnimationEnabled(enabled: Boolean) {
        viewModelScope.launch { repo.setLaunchAnimationEnabled(enabled) }
    }

    fun setArtworkGlowEnabled(enabled: Boolean) {
        viewModelScope.launch { repo.setArtworkGlowEnabled(enabled) }
    }

    fun setGaplessPlayback(enabled: Boolean) {
        viewModelScope.launch { repo.setGaplessPlayback(enabled) }
    }

    fun setCrossfadeSeconds(seconds: Int) {
        viewModelScope.launch {
            repo.setCrossfadeSeconds(seconds)
            playback.applyPlaybackSettings(
                playbackState.value.shuffleEnabled,
                playbackState.value.repeatMode,
                seconds
            )
        }
    }

    fun setAudioFocusEnabled(enabled: Boolean) {
        viewModelScope.launch {
            repo.setAudioFocusEnabled(enabled)
            VerdantServiceBridge.setHandleAudioFocus(enabled)
        }
    }

    fun setLoudnessNormalization(enabled: Boolean) {
        effects.setLoudnessEnabled(enabled)
        viewModelScope.launch { repo.setLoudnessNormalization(enabled) }
    }

    // Audio Effects
    fun setEqualizerEnabled(enabled: Boolean) {
        effects.setEqualizerEnabled(enabled)
        viewModelScope.launch {
            repo.setEqualizerState(enabled, effects.serializeCurrentBandLevels())
        }
    }

    fun setEqualizerBand(index: Short, levelMb: Short) {
        effects.setBandLevel(index, levelMb)
        viewModelScope.launch {
            repo.setEqualizerState(audioEffectsState.value.eqEnabled, effects.serializeCurrentBandLevels())
        }
    }

    fun resetEqualizerBands() {
        effects.resetBands()
        viewModelScope.launch {
            repo.setEqualizerState(audioEffectsState.value.eqEnabled, effects.serializeCurrentBandLevels())
        }
    }

    fun getSystemEqualizerIntent() = effects.getSystemEqualizerIntent()
    fun getActiveOutputDeviceLabel() = effects.getActiveOutputDeviceLabel(strings.value)

    fun clearArtworkCache() {
        viewModelScope.launch(Dispatchers.IO) {
            repo.clearArtworkCache()
            _cacheSizeBytes.value = 0L
            _messages.tryEmit(strings.value.toastCacheCleared)
        }
    }

    fun refreshCacheSize() {
        viewModelScope.launch(Dispatchers.IO) {
            _cacheSizeBytes.value = repo.getArtworkCacheSizeBytes()
        }
    }

    fun resetSettings() {
        viewModelScope.launch {
            repo.resetSettingsKeepingFolder()
            effects.applyPersistedPreferences(false, "", false)
            playback.applyPlaybackSettings(false, RepeatMode.OFF, 0)
            _messages.tryEmit(strings.value.toastSettingsReset)
        }
    }

    class Factory(private val container: AppContainer) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return VerdantViewModel(container) as T
        }
    }
}
