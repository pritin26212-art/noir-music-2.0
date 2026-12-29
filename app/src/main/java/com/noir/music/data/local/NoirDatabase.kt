package com.noir.music.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [TrackEntity::class, FolderEntity::class],
    version = 1,
    exportSchema = false
)
abstract class NoirDatabase : RoomDatabase() {
    abstract fun trackDao(): TrackDao

    companion object {
        @Volatile
        private var instance: NoirDatabase? = null

        fun getInstance(context: Context): NoirDatabase {
            return instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    NoirDatabase::class.java,
                    "noir_music.db"
                ).build().also { instance = it }
            }
        }
    }
}
