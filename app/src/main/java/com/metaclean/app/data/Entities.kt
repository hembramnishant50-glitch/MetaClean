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
    val processingTimeMs: Long,
    val riskScoreBefore: Int = 0,
    val riskScoreAfter: Int = 0,
    val trailingBytesStripped: Long = 0L,
    val sha256Before: String? = null,
    val sha256After: String? = null,
    val remainingReason: String? = null,
    val extractedVideoUri: String? = null
)

/** Persists active/interrupted batch state so an OS-killed batch can resume safely. */
@Entity(tableName = "batch_jobs")
data class BatchJobStateEntity(
    @PrimaryKey val batchId: String,
    val status: String, // RUNNING, INTERRUPTED, COMPLETED
    val completedCount: Int,
    val totalCount: Int,
    val completedUrisJson: String,
    val payloadPath: String,
    val updatedAtMs: Long
)
