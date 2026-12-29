package com.noir.music.data.scanner

import android.content.ContentUris
import android.content.Context
import android.os.Build
import android.provider.MediaStore
import com.noir.music.data.local.FolderEntity
import com.noir.music.data.local.TrackEntity
import com.noir.music.domain.VersionDetector
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

data class ScanResult(
    val tracks: List<TrackEntity>,
    val discoveredFolders: List<FolderEntity>
)

class LocalMusicScanner(private val context: Context) {
    suspend fun scan(allowedFolders: Set<String>? = null): ScanResult = withContext(Dispatchers.IO) {
        val collection = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            MediaStore.Audio.Media.getContentUri(MediaStore.VOLUME_EXTERNAL)
        } else {
            MediaStore.Audio.Media.EXTERNAL_CONTENT_URI
        }

        val projection = arrayOf(
            MediaStore.Audio.Media._ID,
            MediaStore.Audio.Media.TITLE,
            MediaStore.Audio.Media.ARTIST,
            MediaStore.Audio.Media.ALBUM,
            MediaStore.Audio.Media.DURATION,
            MediaStore.Audio.Media.DATA,
            MediaStore.Audio.Media.MIME_TYPE,
            MediaStore.Audio.Media.BITRATE,
            MediaStore.Audio.Media.ALBUM_ID
        )

        val selection = "${MediaStore.Audio.Media.IS_MUSIC} != 0"
        val tracks = mutableListOf<TrackEntity>()
        val folders = linkedMapOf<String, FolderEntity>()

        context.contentResolver.query(
            collection, projection, selection, null, "${MediaStore.Audio.Media.ARTIST} ASC"
        )?.use { cursor ->
            val idCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media._ID)
            val titleCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.TITLE)
            val artistCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ARTIST)
            val albumCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM)
            val durationCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DURATION)
            val dataCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DATA)
            val mimeCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.MIME_TYPE)
            val bitrateCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.BITRATE)
            val albumIdCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM_ID)

            while (cursor.moveToNext()) {
                val mediaId = cursor.getLong(idCol)
                val filePath = cursor.getString(dataCol).orEmpty()
                val folderFile = if (filePath.isNotBlank()) File(filePath).parentFile else null
                val folderPath = folderFile?.absolutePath.orEmpty()

                if (folderPath.isNotBlank()) {
                    folders.putIfAbsent(
                        folderPath,
                        FolderEntity(
                            path = folderPath,
                            displayName = folderFile?.name ?: folderPath,
                            isEnabled = allowedFolders?.contains(folderPath) ?: true
                        )
                    )
                }

                if (allowedFolders != null && folderPath.isNotEmpty() && folderPath !in allowedFolders) {
                    continue
                }

                val title = cursor.getString(titleCol)?.takeIf { it.isNotBlank() } ?: "Unknown Track"
                val artist = cursor.getString(artistCol)?.takeIf { it.isNotBlank() } ?: "Unknown Artist"
                val album = cursor.getString(albumCol)?.takeIf { it.isNotBlank() } ?: "Unknown Album"
                val durationMs = cursor.getLong(durationCol)
                val mimeType = cursor.getString(mimeCol)
                val bitrate = cursor.getInt(bitrateCol).takeIf { it > 0 }?.div(1000)

                val trackUri = ContentUris.withAppendedId(collection, mediaId).toString()
                val albumId = cursor.getLong(albumIdCol)
                val artworkUri = if (albumId > 0) {
                    ContentUris.withAppendedId(MediaStore.Audio.Albums.EXTERNAL_CONTENT_URI, albumId).toString()
                } else null

                tracks += TrackEntity(
                    id = "local:$mediaId",
                    title = title,
                    artist = artist,
                    album = album,
                    durationMs = durationMs,
                    uri = trackUri,
                    folderPath = folderPath,
                    artworkUri = artworkUri,
                    source = "local",
                    version = VersionDetector.detect(title, album),
                    canonicalKey = VersionDetector.canonicalKey(title, artist),
                    mimeType = mimeType,
                    bitrateKbps = bitrate
                )
            }
        }
        ScanResult(tracks = tracks, discoveredFolders = folders.values.toList())
    }
}
