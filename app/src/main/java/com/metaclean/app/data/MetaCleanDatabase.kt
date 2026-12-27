package com.metaclean.app.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [CleaningBatchEntity::class, CleaningItemEntity::class, BatchJobStateEntity::class],
    version = 3,
    exportSchema = true
)
abstract class MetaCleanDatabase : RoomDatabase() {
    abstract fun historyDao(): CleaningHistoryDao

    companion object {
        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE cleaning_items ADD COLUMN riskScoreBefore INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE cleaning_items ADD COLUMN riskScoreAfter INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE cleaning_items ADD COLUMN trailingBytesStripped INTEGER NOT NULL DEFAULT 0")
            }
        }

        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE cleaning_items ADD COLUMN sha256Before TEXT")
                db.execSQL("ALTER TABLE cleaning_items ADD COLUMN sha256After TEXT")
                db.execSQL("ALTER TABLE cleaning_items ADD COLUMN remainingReason TEXT")
                db.execSQL("ALTER TABLE cleaning_items ADD COLUMN extractedVideoUri TEXT")
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `batch_jobs` (
                        `batchId` TEXT NOT NULL,
                        `status` TEXT NOT NULL,
                        `completedCount` INTEGER NOT NULL,
                        `totalCount` INTEGER NOT NULL,
                        `completedUrisJson` TEXT NOT NULL,
                        `payloadPath` TEXT NOT NULL,
                        `updatedAtMs` INTEGER NOT NULL,
                        PRIMARY KEY(`batchId`)
                    )
                    """.trimIndent()
                )
            }
        }

        @Volatile
        private var instance: MetaCleanDatabase? = null

        fun getInstance(context: Context): MetaCleanDatabase {
            return instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    MetaCleanDatabase::class.java,
                    "metaclean.db"
                )
                    .addMigrations(MIGRATION_1_2, MIGRATION_2_3)
                    .build()
                    .also { instance = it }
            }
        }
    }
}
