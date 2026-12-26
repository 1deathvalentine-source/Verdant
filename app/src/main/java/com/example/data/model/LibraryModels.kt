package com.example.data.model

import androidx.compose.runtime.Immutable
import com.example.i18n.AppLanguage

@Immutable
data class Track(
    val trackKey: String,
    val uriString: String,
    val title: String,
    val artist: String,
    val album: String,
    val durationMs: Long,
    val dateAddedMs: Long,
    val sizeBytes: Long,
    val mimeType: String,
    val displayName: String,
    val folderPath: String,
    val artworkPath: String?,
    val bitrateKbps: Int,
    val sampleRateHz: Int,
    val trackNumber: Int,
    val isFavorite: Boolean = false,
    val lastPlayedMs: Long = 0L,
    val playCount: Int = 0
)

@Immutable
data class Album(
    val id: String,
    val name: String,
    val artist: String,
    val artworkPath: String?,
    val trackCount: Int,
    val totalDurationMs: Long,
    val tracks: List<Track>
)

@Immutable
data class Artist(
    val id: String,
    val name: String,
    val artworkPath: String?,
    val trackCount: Int,
    val albumCount: Int,
    val tracks: List<Track>
)

@Immutable
data class PlaylistSummary(
    val id: Long,
    val name: String,
    val createdAtMs: Long,
    val trackCount: Int,
    val artworkPath: String?
)

enum class SortOrder(val label: String) {
    TITLE("По названию"),
    ARTIST("По исполнителю"),
    ALBUM("По альбому"),
    RECENT("Недавно добавленные")
}

enum class RepeatMode {
    OFF,
    ALL,
    ONE
}

enum class FolderAccessStatus {
    NONE,
    ACCESSIBLE,
    LOST
}

@Immutable
data class ScanState(
    val isScanning: Boolean = false,
    val scannedCount: Int = 0,
    val lastScanResultCount: Int? = null,
    val errorMessage: String? = null
)

@Immutable
data class AppSettings(
    val musicFolderUri: String? = null,
    val musicFolderName: String? = null,
    val musicFolderDisplayPath: String? = null,
    val activeThemeId: String = "emerald_black",
    val customThemesJson: String = "",
    val animationsEnabled: Boolean = true,
    val launchAnimationEnabled: Boolean = true,
    val artworkGlowEnabled: Boolean = true,
    val gaplessPlayback: Boolean = true,
    val crossfadeSeconds: Int = 0,
    val shuffleEnabled: Boolean = false,
    val repeatMode: RepeatMode = RepeatMode.OFF,
    val audioFocusEnabled: Boolean = true,
    val loudnessNormalizationEnabled: Boolean = false,
    val sortOrder: SortOrder = SortOrder.TITLE,
    val eqEnabled: Boolean = false,
    val eqBandLevelsJson: String = "",
    val appLanguage: AppLanguage = AppLanguage.SYSTEM
)

@Immutable
data class LibrarySnapshot(
    val allTracks: List<Track> = emptyList(),
    val favoriteTracks: List<Track> = emptyList(),
    val recentTracks: List<Track> = emptyList(),
    val recentlyAddedTracks: List<Track> = emptyList(),
    val albums: List<Album> = emptyList(),
    val artists: List<Artist> = emptyList(),
    val playlists: List<PlaylistSummary> = emptyList()
)

fun formatDuration(ms: Long): String {
    if (ms <= 0L) return "0:00"
    val totalSeconds = ms / 1000L
    val hours = totalSeconds / 3600L
    val minutes = (totalSeconds % 3600L) / 60L
    val seconds = totalSeconds % 60L
    return if (hours > 0L) {
        String.format("%d:%02d:%02d", hours, minutes, seconds)
    } else {
        String.format("%d:%02d", minutes, seconds)
    }
}

fun formatFileSize(bytes: Long, mbUnit: String = "MB", gbUnit: String = "GB"): String {
    if (bytes <= 0L) return "0 $mbUnit"
    val mb = bytes.toDouble() / (1024.0 * 1024.0)
    return if (mb >= 1024.0) {
        String.format("%.2f %s", mb / 1024.0, gbUnit)
    } else {
        String.format("%.1f %s", mb, mbUnit)
    }
}
