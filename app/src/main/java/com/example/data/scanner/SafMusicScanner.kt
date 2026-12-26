package com.example.data.scanner

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.provider.DocumentsContract
import androidx.core.net.toUri
import androidx.documentfile.provider.DocumentFile
import com.example.data.db.TrackEntity
import com.example.data.model.FolderAccessStatus
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.security.MessageDigest
import java.util.Locale

class SafMusicScanner(private val context: Context) {

    private val artworkDir: File by lazy {
        File(context.cacheDir, "artwork").apply { mkdirs() }
    }

    private val supportedExtensions = setOf(
        "mp3", "flac", "wav", "m4a", "aac", "ogg", "opus", "wma", "aiff", "alac"
    )

    fun extractFolderDisplayInfo(treeUri: Uri): Pair<String, String> {
        val doc = runCatching { DocumentFile.fromTreeUri(context, treeUri) }.getOrNull()
        val docName = doc?.name?.takeIf { it.isNotBlank() }
        val docId = runCatching { DocumentsContract.getTreeDocumentId(treeUri) }.getOrNull() ?: ""
        val prettyPath = when {
            docId.startsWith("primary:") -> {
                val rel = docId.removePrefix("primary:").trimStart('/')
                if (rel.isEmpty()) "Внутренняя память" else rel
            }
            docId.contains(":") -> {
                val rel = docId.substringAfter(':').trimStart('/')
                if (rel.isEmpty()) docId.substringBefore(':') else rel
            }
            else -> docName ?: "Выбранная папка"
        }
        val finalName = docName ?: prettyPath.substringAfterLast('/').ifBlank { "Папка с музыкой" }
        return finalName to prettyPath
    }

    fun checkFolderAccess(treeUriString: String?): FolderAccessStatus {
        if (treeUriString.isNullOrBlank()) return FolderAccessStatus.NONE
        val treeUri = runCatching { treeUriString.toUri() }.getOrNull() ?: return FolderAccessStatus.LOST
        val hasPersistedPermission = context.contentResolver.persistedUriPermissions.any { perm ->
            perm.uri == treeUri && perm.isReadPermission
        }
        if (!hasPersistedPermission) return FolderAccessStatus.LOST

        return try {
            val docId = DocumentsContract.getTreeDocumentId(treeUri)
            val docUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, docId)
            context.contentResolver.query(
                docUri,
                arrayOf(DocumentsContract.Document.COLUMN_DOCUMENT_ID),
                null,
                null,
                null
            )?.use { cursor ->
                if (cursor.moveToFirst()) FolderAccessStatus.ACCESSIBLE else FolderAccessStatus.LOST
            } ?: FolderAccessStatus.LOST
        } catch (_: Exception) {
            FolderAccessStatus.LOST
        }
    }

    suspend fun scanFolder(
        treeUri: Uri,
        onProgress: (Int) -> Unit
    ): List<TrackEntity> = withContext(Dispatchers.IO) {
        val discovered = mutableListOf<DiscoveredAudioFile>()
        val rootDocId = DocumentsContract.getTreeDocumentId(treeUri)
        val rootName = extractFolderDisplayInfo(treeUri).first
        scanDirectoryRecursive(treeUri, rootDocId, rootName, discovered, maxDepth = 8, currentDepth = 0)

        val tracks = mutableListOf<TrackEntity>()
        val retriever = MediaMetadataRetriever()
        try {
            discovered.forEachIndexed { index, audioFile ->
                val track = extractTrackMetadata(retriever, audioFile)
                tracks.add(track)
                if ((index + 1) % 3 == 0 || index == discovered.lastIndex) {
                    onProgress(index + 1)
                }
            }
        } finally {
            runCatching { retriever.release() }
        }
        tracks.sortedBy { it.title.lowercase(Locale.getDefault()) }
    }

    private fun scanDirectoryRecursive(
        treeUri: Uri,
        parentDocId: String,
        currentPath: String,
        out: MutableList<DiscoveredAudioFile>,
        maxDepth: Int,
        currentDepth: Int
    ) {
        if (currentDepth > maxDepth) return
        val childrenUri = DocumentsContract.buildChildDocumentsUriUsingTree(treeUri, parentDocId)
        val projection = arrayOf(
            DocumentsContract.Document.COLUMN_DOCUMENT_ID,
            DocumentsContract.Document.COLUMN_DISPLAY_NAME,
            DocumentsContract.Document.COLUMN_MIME_TYPE,
            DocumentsContract.Document.COLUMN_SIZE,
            DocumentsContract.Document.COLUMN_LAST_MODIFIED
        )

        val subDirs = mutableListOf<Pair<String, String>>()
        try {
            context.contentResolver.query(childrenUri, projection, null, null, null)?.use { cursor ->
                val idCol = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_DOCUMENT_ID)
                val nameCol = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_DISPLAY_NAME)
                val mimeCol = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_MIME_TYPE)
                val sizeCol = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_SIZE)
                val modCol = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_LAST_MODIFIED)

                while (cursor.moveToNext()) {
                    if (idCol < 0 || nameCol < 0) continue
                    val docId = cursor.getString(idCol) ?: continue
                    val name = cursor.getString(nameCol) ?: continue
                    val mime = if (mimeCol >= 0) cursor.getString(mimeCol) ?: "" else ""
                    val size = if (sizeCol >= 0) cursor.getLong(sizeCol) else 0L
                    val modified = if (modCol >= 0) cursor.getLong(modCol) else System.currentTimeMillis()

                    if (mime == DocumentsContract.Document.MIME_TYPE_DIR) {
                        if (!name.startsWith(".")) {
                            subDirs.add(docId to "$currentPath/$name")
                        }
                    } else if (isSupportedAudio(name, mime)) {
                        val docUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, docId)
                        out.add(
                            DiscoveredAudioFile(
                                uri = docUri,
                                displayName = name,
                                mimeType = mime.ifBlank { guessMimeType(name) },
                                sizeBytes = size,
                                lastModifiedMs = if (modified > 0L) modified else System.currentTimeMillis(),
                                folderPath = currentPath
                            )
                        )
                    }
                }
            }
        } catch (_: Exception) {
            // Skip unreadable sub-directories gracefully.
        }

        subDirs.forEach { (dirId, dirPath) ->
            scanDirectoryRecursive(treeUri, dirId, dirPath, out, maxDepth, currentDepth + 1)
        }
    }

    private fun isSupportedAudio(name: String, mimeType: String): Boolean {
        val ext = name.substringAfterLast('.', "").lowercase(Locale.ROOT)
        if (ext in supportedExtensions) return true
        return mimeType.startsWith("audio/") && !mimeType.contains("mpegurl") && !mimeType.contains("pls")
    }

    private fun guessMimeType(name: String): String {
        return when (name.substringAfterLast('.', "").lowercase(Locale.ROOT)) {
            "mp3" -> "audio/mpeg"
            "flac" -> "audio/flac"
            "wav" -> "audio/wav"
            "m4a", "alac" -> "audio/mp4"
            "aac" -> "audio/aac"
            "ogg", "opus" -> "audio/ogg"
            else -> "audio/*"
        }
    }

    private fun extractTrackMetadata(
        retriever: MediaMetadataRetriever,
        file: DiscoveredAudioFile
    ): TrackEntity {
        val fallbackTitle = file.displayName
            .substringBeforeLast('.')
            .replace('_', ' ')
            .trim()
            .ifBlank { "Без названия" }

        var title = fallbackTitle
        var artist = "Неизвестный исполнитель"
        var album = "Неизвестный альбом"
        var durationMs = 0L
        var bitrateKbps = 0
        var sampleRateHz = 0
        var trackNumber = 0
        var artworkBytes: ByteArray? = null

        try {
            retriever.setDataSource(context, file.uri)
            title = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_TITLE)
                ?.trim()?.takeIf { it.isNotEmpty() } ?: fallbackTitle
            artist = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ARTIST)
                ?.trim()?.takeIf { it.isNotEmpty() }
                ?: retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ALBUMARTIST)
                    ?.trim()?.takeIf { it.isNotEmpty() }
                ?: "Неизвестный исполнитель"
            album = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ALBUM)
                ?.trim()?.takeIf { it.isNotEmpty() } ?: "Неизвестный альбом"
            durationMs = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
                ?.toLongOrNull() ?: 0L
            bitrateKbps = (retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_BITRATE)
                ?.toLongOrNull() ?: 0L).let { (it / 1000L).toInt() }
            sampleRateHz = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_SAMPLERATE)
                ?.toIntOrNull() ?: 0
            trackNumber = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_CD_TRACK_NUMBER)
                ?.substringBefore('/')?.trim()?.toIntOrNull() ?: 0
            artworkBytes = retriever.embeddedPicture
        } catch (_: Throwable) {
            // Keep graceful filename fallbacks if retriever fails or hits memory limits.
        }

        val stableKey = sha256("${file.displayName.lowercase(Locale.ROOT)}|${file.sizeBytes}|$durationMs")
        val artworkPath = artworkBytes?.let { bytes ->
            cacheArtwork(bytes, album, artist, stableKey)
        }

        return TrackEntity(
            trackKey = stableKey,
            uriString = file.uri.toString(),
            title = title,
            artist = artist,
            album = album,
            durationMs = durationMs,
            dateAddedMs = file.lastModifiedMs,
            sizeBytes = file.sizeBytes,
            mimeType = file.mimeType,
            displayName = file.displayName,
            folderPath = file.folderPath,
            artworkPath = artworkPath,
            bitrateKbps = bitrateKbps,
            sampleRateHz = sampleRateHz,
            trackNumber = trackNumber
        )
    }

    private fun cacheArtwork(
        bytes: ByteArray,
        album: String,
        artist: String,
        trackKey: String
    ): String? {
        if (bytes.isEmpty() || bytes.size > 8 * 1024 * 1024) return null
        return try {
            artworkDir.mkdirs()
            val cacheKey = if (album != "Неизвестный альбом" && artist != "Неизвестный исполнитель") {
                "alb_${sha256("$artist|$album")}"
            } else {
                "trk_$trackKey"
            }
            val file = File(artworkDir, "$cacheKey.jpg")
            if (file.exists() && file.length() > 0L) {
                return file.absolutePath
            }
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
            val maxDim = 512
            var sampleSize = 1
            while (bounds.outWidth / sampleSize > maxDim || bounds.outHeight / sampleSize > maxDim) {
                sampleSize *= 2
            }
            val decodeOpts = BitmapFactory.Options().apply {
                inSampleSize = sampleSize
                inPreferredConfig = Bitmap.Config.RGB_565
            }
            val bitmap = BitmapFactory.decodeByteArray(bytes, 0, bytes.size, decodeOpts) ?: return null
            try {
                FileOutputStream(file).use { out ->
                    bitmap.compress(Bitmap.CompressFormat.JPEG, 84, out)
                }
            } finally {
                bitmap.recycle()
            }
            file.absolutePath
        } catch (_: Throwable) {
            null
        }
    }

    fun getArtworkCacheSizeBytes(): Long {
        if (!artworkDir.exists()) return 0L
        return artworkDir.walkTopDown().filter { it.isFile }.sumOf { it.length() }
    }

    fun clearArtworkCache() {
        runCatching {
            if (artworkDir.exists()) {
                artworkDir.deleteRecursively()
                artworkDir.mkdirs()
            }
        }
    }

    private fun sha256(input: String): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(input.toByteArray())
        return digest.take(12).joinToString("") { "%02x".format(it) }
    }

    private data class DiscoveredAudioFile(
        val uri: Uri,
        val displayName: String,
        val mimeType: String,
        val sizeBytes: Long,
        val lastModifiedMs: Long,
        val folderPath: String
    )
}
