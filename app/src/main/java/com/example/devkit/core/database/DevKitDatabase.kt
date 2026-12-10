package com.example.devkit.core.database

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        SnippetEntity::class,
        ToolHistoryEntity::class,
        ToolFavoriteEntity::class,
        ProjectWorkspaceEntity::class,
        SavedApiRequestEntity::class,
        ScratchpadEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class DevKitDatabase : RoomDatabase() {
    abstract fun snippetDao(): SnippetDao
    abstract fun toolHistoryDao(): ToolHistoryDao
    abstract fun toolFavoriteDao(): ToolFavoriteDao
    abstract fun projectWorkspaceDao(): ProjectWorkspaceDao
    abstract fun savedApiRequestDao(): SavedApiRequestDao
    abstract fun scratchpadDao(): ScratchpadDao

    companion object {
        @Volatile
        private var instance: DevKitDatabase? = null

        fun getInstance(context: Context): DevKitDatabase {
            return instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    DevKitDatabase::class.java,
                    "apex_devkit_v1.db"
                ).build().also { instance = it }
            }
        }
    }
}
