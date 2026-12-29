package com.noir.music.data.local

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "tracks",
    indices = [
        Index(value = ["canonicalKey"]),
        Index(value = ["source"]),
        Index(value = ["isFavorite"])
    ]
)
data class TrackEntity(
    @PrimaryKey val id: String,
    val title: String,
    val artist: String,
    val album: String,
    val durationMs: Long,
    val uri: String,
    val folderPath: String,
    val artworkUri: String? = null,
    val source: String = "local",
    val version: TrackVersion = TrackVersion.ORIGINAL,
    val canonicalKey: String,
    val mimeType: String? = null,
    val bitrateKbps: Int? = null,
    val isFavorite: Boolean = false,
    val playCount: Int = 0,
    val lastPlayedAt: Long? = null
)
