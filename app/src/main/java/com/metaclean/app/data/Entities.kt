package com.metaclean.app.data

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "cleaning_batches")
data class CleaningBatchEntity(
    @PrimaryKey val batchId: String,
    val startedAtMs: Long,
    val finishedAtMs: Long,
    val mode: String,
    val destinationTreeUri: String?,
    val destinationLabel: String,
    val totalCount: Int,
    val successCount: Int,
    val partialCount: Int,
    val skippedCount: Int,
    val failedCount: Int,
    val cancelled: Boolean,
    val originalTotalBytes: Long,
    val cleanedTotalBytes: Long,
    val totalFieldsRemoved: Int
)

@Entity(
    tableName = "cleaning_items",
    foreignKeys = [
        ForeignKey(
            entity = CleaningBatchEntity::class,
            parentColumns = ["batchId"],
            childColumns = ["batchId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("batchId")]
)
data class CleaningItemEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val batchId: String,
    val sourceUri: String,
    val outputUri: String?,
    val fileName: String,
    val outputFileName: String?,
    val mediaType: String,
    val formatName: String,
    val status: String,
    val originalSizeBytes: Long,
    val cleanedSizeBytes: Long,
    val removedFieldsJson: String,
    val remainingFieldsJson: String,
    val verificationPassed: Boolean,
    val verificationMessage: String,
    val errorMessage: String?,
    val processingTimeMs: Long
)
