package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        CloudRepoEntity::class,
        ExtensionPluginEntity::class,
        MediaItemEntity::class,
        WatchHistoryEntity::class
    ],
    version = 2,
    exportSchema = false
)
abstract class CloudCineDatabase : RoomDatabase() {
    abstract fun cloudRepoDao(): CloudRepoDao
    abstract fun extensionPluginDao(): ExtensionPluginDao
    abstract fun mediaItemDao(): MediaItemDao
    abstract fun watchHistoryDao(): WatchHistoryDao

    companion object {
        @Volatile
        private var INSTANCE: CloudCineDatabase? = null

        fun getInstance(context: Context): CloudCineDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    CloudCineDatabase::class.java,
                    "cloudcine_local.db"
                ).fallbackToDestructiveMigration(dropAllTables = true)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
