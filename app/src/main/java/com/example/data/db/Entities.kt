package com.example.data.db

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "tracks")
data class TrackEntity(
    @PrimaryKey val trackKey: String,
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
    val trackNumber: Int
)

@Entity(tableName = "favorites")
data class FavoriteEntity(
    @PrimaryKey val trackKey: String,
    val addedAtMs: Long = System.currentTimeMillis()
)

@Entity(tableName = "recent_plays")
data class RecentPlayEntity(
    @PrimaryKey val trackKey: String,
    val lastPlayedMs: Long,
    val playCount: Int
)

@Entity(tableName = "playlists")
data class PlaylistEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val name: String,
    val createdAtMs: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "playlist_tracks",
    primaryKeys = ["playlistId", "trackKey"],
    indices = [Index("playlistId"), Index("trackKey")]
)
data class PlaylistTrackCrossRef(
    val playlistId: Long,
    val trackKey: String,
    val position: Int
)
