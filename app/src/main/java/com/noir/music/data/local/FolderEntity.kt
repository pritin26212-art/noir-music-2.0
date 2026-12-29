package com.noir.music.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "selected_folders")
data class FolderEntity(
    @PrimaryKey val path: String,
    val displayName: String,
    val isEnabled: Boolean = true
)
