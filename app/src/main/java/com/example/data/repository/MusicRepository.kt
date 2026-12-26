package com.example.data.repository

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.core.net.toUri
import com.example.data.db.FavoriteEntity
import com.example.data.db.PlaylistEntity
import com.example.data.db.PlaylistTrackCrossRef
import com.example.data.db.RecentPlayEntity
import com.example.data.db.VerdantDao
import com.example.data.model.Album
import com.example.data.model.AppSettings
import com.example.data.model.Artist
import com.example.data.model.FolderAccessStatus
import com.example.data.model.LibrarySnapshot
import com.example.data.model.PlaylistSummary
import com.example.data.model.RepeatMode
import com.example.data.model.SortOrder
import com.example.data.model.Track
import com.example.i18n.AppLanguage
import com.example.data.prefs.VerdantPreferences
import com.example.data.scanner.ArtworkPaletteCache
import com.example.data.scanner.SafMusicScanner
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map

class MusicRepository(
    private val context: Context,
    private val dao: VerdantDao,
    private val prefs: VerdantPreferences,
    private val scanner: SafMusicScanner
) {
    val settingsFlow: Flow<AppSettings> = prefs.settingsFlow

    val librarySnapshotFlow: Flow<LibrarySnapshot> = combine(
        dao.observeAllTracks(),
        dao.observeFavorites(),
        dao.observeRecentPlays(),
        dao.observePlaylists(),
        dao.observeAllPlaylistTracks()
    ) { entities, favorites, recents, playlists, playlistRefs ->
        val favMap = favorites.associate { it.trackKey to it.addedAtMs }
        val recentMap = recents.associateBy { it.trackKey }

        val tracks = entities.map { e ->
            val rec = recentMap[e.trackKey]
            Track(
                trackKey = e.trackKey,
                uriString = e.uriString,
                title = e.title,
                artist = e.artist,
                album = e.album,
                durationMs = e.durationMs,
                dateAddedMs = e.dateAddedMs,
                sizeBytes = e.sizeBytes,
                mimeType = e.mimeType,
                displayName = e.displayName,
                folderPath = e.folderPath,
                artworkPath = e.artworkPath,
                bitrateKbps = e.bitrateKbps,
                sampleRateHz = e.sampleRateHz,
                trackNumber = e.trackNumber,
                isFavorite = favMap.containsKey(e.trackKey),
                lastPlayedMs = rec?.lastPlayedMs ?: 0L,
                playCount = rec?.playCount ?: 0
            )
        }
        val trackByKey = tracks.associateBy { it.trackKey }

        val favTracks = favorites.mapNotNull { trackByKey[it.trackKey] }
        val recentTracks = recents.mapNotNull { trackByKey[it.trackKey] }
        val recentlyAdded = tracks.sortedByDescending { it.dateAddedMs }.take(20)

        val albums = tracks.groupBy { "${it.album}||${it.artist}" }
            .map { (key, list) ->
                val sorted = list.sortedWith(compareBy<Track> { if (it.trackNumber > 0) it.trackNumber else Int.MAX_VALUE }.thenBy { it.title.lowercase() })
                val first = sorted.first()
                Album(
                    id = key,
                    name = first.album,
                    artist = first.artist,
                    artworkPath = sorted.firstOrNull { !it.artworkPath.isNullOrBlank() }?.artworkPath,
                    trackCount = sorted.size,
                    totalDurationMs = sorted.sumOf { it.durationMs },
                    tracks = sorted
                )
            }
            .sortedBy { it.name.lowercase() }

        val artists = tracks.groupBy { it.artist }
            .map { (artistName, list) ->
                val albumCount = list.map { it.album }.distinct().size
                Artist(
                    id = artistName,
                    name = artistName,
                    artworkPath = list.firstOrNull { !it.artworkPath.isNullOrBlank() }?.artworkPath,
                    trackCount = list.size,
                    albumCount = albumCount,
                    tracks = list.sortedBy { it.title.lowercase() }
                )
            }
            .sortedBy { it.name.lowercase() }

        val refsByPlaylist = playlistRefs.groupBy { it.playlistId }
        val playlistSummaries = playlists.map { pl ->
            val refs = refsByPlaylist[pl.id].orEmpty()
            val presentTracks = refs.mapNotNull { trackByKey[it.trackKey] }
            PlaylistSummary(
                id = pl.id,
                name = pl.name,
                createdAtMs = pl.createdAtMs,
                trackCount = presentTracks.size,
                artworkPath = presentTracks.firstOrNull { !it.artworkPath.isNullOrBlank() }?.artworkPath
            )
        }

        LibrarySnapshot(
            allTracks = tracks,
            favoriteTracks = favTracks,
            recentTracks = recentTracks,
            recentlyAddedTracks = recentlyAdded,
            albums = albums,
            artists = artists,
            playlists = playlistSummaries
        )
    }.flowOn(Dispatchers.Default)

    fun observePlaylistTracks(playlistId: Long): Flow<List<Track>> {
        return combine(
            dao.observePlaylistTrackRefs(playlistId),
            librarySnapshotFlow.map { it.allTracks }
        ) { refs, allTracks ->
            val map = allTracks.associateBy { it.trackKey }
            refs.mapNotNull { map[it.trackKey] }
        }.flowOn(Dispatchers.Default)
    }

    fun checkFolderAccess(folderUriString: String?): FolderAccessStatus {
        return scanner.checkFolderAccess(folderUriString)
    }

    suspend fun selectAndScanFolder(treeUri: Uri, onProgress: (Int) -> Unit): Int {
        runCatching {
            context.contentResolver.takePersistableUriPermission(
                treeUri,
                Intent.FLAG_GRANT_READ_URI_PERMISSION
            )
        }
        val (name, displayPath) = scanner.extractFolderDisplayInfo(treeUri)
        prefs.setMusicFolder(treeUri.toString(), name, displayPath)
        val scanned = scanner.scanFolder(treeUri, onProgress)
        dao.replaceAllTracks(scanned)
        return scanned.size
    }

    suspend fun rescanFolder(folderUriString: String, onProgress: (Int) -> Unit): Int {
        val uri = folderUriString.toUri()
        val scanned = scanner.scanFolder(uri, onProgress)
        dao.replaceAllTracks(scanned)
        return scanned.size
    }

    suspend fun toggleFavorite(trackKey: String) {
        if (dao.isFavorite(trackKey)) {
            dao.removeFavorite(trackKey)
        } else {
            dao.addFavorite(FavoriteEntity(trackKey = trackKey))
        }
    }

    suspend fun recordTrackPlayed(trackKey: String) {
        val existing = dao.getRecentPlay(trackKey)
        dao.upsertRecentPlay(
            RecentPlayEntity(
                trackKey = trackKey,
                lastPlayedMs = System.currentTimeMillis(),
                playCount = (existing?.playCount ?: 0) + 1
            )
        )
    }

    suspend fun createPlaylist(name: String): Long {
        return dao.insertPlaylist(PlaylistEntity(name = name.trim()))
    }

    suspend fun renamePlaylist(playlistId: Long, newName: String) {
        dao.renamePlaylist(playlistId, newName.trim())
    }

    suspend fun deletePlaylist(playlistId: Long) {
        dao.deletePlaylist(playlistId)
    }

    suspend fun addTrackToPlaylist(playlistId: Long, trackKey: String) {
        val nextPos = dao.getMaxPlaylistPosition(playlistId) + 1
        dao.insertPlaylistTrack(
            PlaylistTrackCrossRef(playlistId = playlistId, trackKey = trackKey, position = nextPos)
        )
    }

    suspend fun removeTrackFromPlaylist(playlistId: Long, trackKey: String) {
        dao.removeTrackFromPlaylist(playlistId, trackKey)
    }

    // Preferences delegation
    suspend fun setActiveThemeId(id: String) = prefs.setActiveThemeId(id)
    suspend fun setCustomThemesJson(json: String) = prefs.setCustomThemesJson(json)
    suspend fun setAnimationsEnabled(enabled: Boolean) = prefs.setAnimationsEnabled(enabled)
    suspend fun setLaunchAnimationEnabled(enabled: Boolean) = prefs.setLaunchAnimationEnabled(enabled)
    fun isLaunchAnimationEnabledSync(): Boolean = prefs.isLaunchAnimationEnabledSync()
    suspend fun setArtworkGlowEnabled(enabled: Boolean) = prefs.setArtworkGlowEnabled(enabled)
    suspend fun setGaplessPlayback(enabled: Boolean) = prefs.setGaplessPlayback(enabled)
    suspend fun setCrossfadeSeconds(seconds: Int) = prefs.setCrossfadeSeconds(seconds)
    suspend fun setShuffleEnabled(enabled: Boolean) = prefs.setShuffleEnabled(enabled)
    suspend fun setRepeatMode(mode: RepeatMode) = prefs.setRepeatMode(mode)
    suspend fun setAudioFocusEnabled(enabled: Boolean) = prefs.setAudioFocusEnabled(enabled)
    suspend fun setLoudnessNormalization(enabled: Boolean) = prefs.setLoudnessNormalization(enabled)
    suspend fun setSortOrder(order: SortOrder) = prefs.setSortOrder(order)
    suspend fun setEqualizerState(enabled: Boolean, json: String) = prefs.setEqualizerState(enabled, json)
    suspend fun setAppLanguage(language: AppLanguage) = prefs.setAppLanguage(language)
    fun getAppLanguageSync(): AppLanguage = prefs.getAppLanguageSync()
    suspend fun resetSettingsKeepingFolder() = prefs.resetSettingsKeepingFolder()

    fun getArtworkCacheSizeBytes(): Long = scanner.getArtworkCacheSizeBytes()

    fun clearArtworkCache() {
        scanner.clearArtworkCache()
        ArtworkPaletteCache.clear()
    }
}
