package com.metaclean.app.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [CleaningBatchEntity::class, CleaningItemEntity::class],
    version = 1,
    exportSchema = true
)
abstract class MetaCleanDatabase : RoomDatabase() {
    abstract fun historyDao(): CleaningHistoryDao

    companion object {
        @Volatile
        private var instance: MetaCleanDatabase? = null

        fun getInstance(context: Context): MetaCleanDatabase {
            return instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    MetaCleanDatabase::class.java,
                    "metaclean.db"
                ).build().also { instance = it }
            }
        }
    }
}
