package com.metaclean.app.data

import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import com.metaclean.app.domain.CleaningBatchSummary
import com.metaclean.app.domain.CleaningItemResult
import com.metaclean.app.domain.CleaningMode
import com.metaclean.app.domain.DashboardStats
import com.metaclean.app.domain.ItemResultStatus
import com.metaclean.app.domain.MediaType
import com.metaclean.app.domain.MetadataCategory
import com.metaclean.app.domain.MetadataField
import com.metaclean.app.domain.ResumableBatchInfo
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class HistoryRepository(private val dao: CleaningHistoryDao) {
    private val gson = Gson()
    private val fieldListType = object : TypeToken<List<MetadataField>>() {}.type
    private val stringSetType = object : TypeToken<Set<String>>() {}.type

    fun observeStats(): Flow<DashboardStats> = dao.observeAllBatches().map { batches ->
        var filesCleaned = 0
        var fieldsRemoved = 0
        var bytesSaved = 0L
        for (b in batches) {
            filesCleaned += (b.successCount + b.partialCount)
            fieldsRemoved += b.totalFieldsRemoved
            bytesSaved += (b.originalTotalBytes - b.cleanedTotalBytes).coerceAtLeast(0L)
        }
        DashboardStats(
            totalFilesCleaned = filesCleaned,
            totalFieldsRemoved = fieldsRemoved,
            totalBytesSaved = bytesSaved,
            totalBatches = batches.size
        )
    }

    fun observeRecentBatches(limit: Int = 5): Flow<List<CleaningBatchSummary>> =
        dao.observeRecentBatches(limit).map { list -> list.map { it.toSummary(emptyList()) } }

    fun observeAllBatches(): Flow<List<CleaningBatchSummary>> =
        dao.observeAllBatches().map { list -> list.map { it.toSummary(emptyList()) } }

    suspend fun saveBatch(summary: CleaningBatchSummary, redactValues: Boolean = true) {
        val batchEntity = CleaningBatchEntity(
            batchId = summary.batchId,
            startedAtMs = summary.startedAtMs,
            finishedAtMs = summary.finishedAtMs,
            mode = summary.mode.name,
            destinationTreeUri = summary.destinationTreeUri,
            destinationLabel = summary.destinationLabel,
            totalCount = summary.totalCount,
            successCount = summary.successCount,
            partialCount = summary.partialCount,
            skippedCount = summary.skippedCount,
            failedCount = summary.failedCount,
            cancelled = summary.cancelled,
            originalTotalBytes = summary.originalTotalBytes,
            cleanedTotalBytes = summary.cleanedTotalBytes,
            totalFieldsRemoved = summary.totalFieldsRemoved
        )
        val itemEntities = summary.items.map { item ->
            val removedToPersist = if (redactValues) redactFields(item.removedFields) else item.removedFields
            val remainingToPersist = if (redactValues) redactFields(item.remainingFields) else item.remainingFields
            CleaningItemEntity(
                batchId = summary.batchId,
                sourceUri = item.sourceUri,
                outputUri = item.outputUri,
                fileName = item.fileName,
                outputFileName = item.outputFileName,
                mediaType = item.mediaType.name,
                formatName = item.formatName,
                status = item.status.name,
                originalSizeBytes = item.originalSizeBytes,
                cleanedSizeBytes = item.cleanedSizeBytes,
                removedFieldsJson = gson.toJson(removedToPersist),
                remainingFieldsJson = gson.toJson(remainingToPersist),
                verificationPassed = item.verificationPassed,
                verificationMessage = item.verificationMessage,
                errorMessage = item.errorMessage,
                processingTimeMs = item.processingTimeMs,
                riskScoreBefore = item.riskScoreBefore,
                riskScoreAfter = item.riskScoreAfter,
                trailingBytesStripped = item.trailingBytesStripped,
                sha256Before = item.sha256Before,
                sha256After = item.sha256After,
                remainingReason = item.remainingReason,
                extractedVideoUri = item.extractedVideoUri
            )
        }
        dao.insertBatch(batchEntity)
        if (itemEntities.isNotEmpty()) {
            dao.insertItems(itemEntities)
        }
    }

    suspend fun loadBatchWithItems(batchId: String): CleaningBatchSummary? {
        val batch = dao.getBatch(batchId) ?: return null
        val items = dao.getItemsForBatch(batchId).map { entity ->
            val removed: List<MetadataField> = runCatching {
                gson.fromJson<List<MetadataField>>(entity.removedFieldsJson, fieldListType)
            }.getOrNull().orEmpty()
            val remaining: List<MetadataField> = runCatching {
                gson.fromJson<List<MetadataField>>(entity.remainingFieldsJson, fieldListType)
            }.getOrNull().orEmpty()
            CleaningItemResult(
                sourceUri = entity.sourceUri,
                outputUri = entity.outputUri,
                fileName = entity.fileName,
                outputFileName = entity.outputFileName,
                mediaType = runCatching { MediaType.valueOf(entity.mediaType) }.getOrDefault(MediaType.UNSUPPORTED),
                formatName = entity.formatName,
                status = runCatching { ItemResultStatus.valueOf(entity.status) }.getOrDefault(ItemResultStatus.FAILED),
                originalSizeBytes = entity.originalSizeBytes,
                cleanedSizeBytes = entity.cleanedSizeBytes,
                removedFields = removed,
                remainingFields = remaining,
                verificationPassed = entity.verificationPassed,
                verificationMessage = entity.verificationMessage,
                errorMessage = entity.errorMessage,
                processingTimeMs = entity.processingTimeMs,
                riskScoreBefore = entity.riskScoreBefore,
                riskScoreAfter = entity.riskScoreAfter,
                trailingBytesStripped = entity.trailingBytesStripped,
                sha256Before = entity.sha256Before,
                sha256After = entity.sha256After,
                remainingReason = entity.remainingReason,
                extractedVideoUri = entity.extractedVideoUri
            )
        }
        return batch.toSummary(items)
    }

    // Resumable queue persistence
    suspend fun saveJobProgress(
        batchId: String,
        completedUris: Set<String>,
        totalCount: Int,
        payloadPath: String,
        status: String = "RUNNING"
    ) {
        dao.upsertJobState(
            BatchJobStateEntity(
                batchId = batchId,
                status = status,
                completedCount = completedUris.size,
                totalCount = totalCount,
                completedUrisJson = gson.toJson(completedUris),
                payloadPath = payloadPath,
                updatedAtMs = System.currentTimeMillis()
            )
        )
    }

    suspend fun getLatestResumableJob(): ResumableBatchInfo? {
        val job = dao.getLatestResumableJob() ?: return null
        return ResumableBatchInfo(
            batchId = job.batchId,
            completedCount = job.completedCount,
            totalCount = job.totalCount,
            updatedAtMs = job.updatedAtMs
        )
    }

    suspend fun getCompletedUris(batchId: String): Set<String> {
        val job = dao.getJobState(batchId) ?: return emptySet()
        return runCatching {
            gson.fromJson<Set<String>>(job.completedUrisJson, stringSetType)
        }.getOrNull().orEmpty()
    }

    suspend fun deleteJobState(batchId: String) {
        dao.deleteJobState(batchId)
    }

    suspend fun clearAll() {
        dao.clearAll()
        dao.clearAllJobStates()
    }

    private fun redactFields(fields: List<MetadataField>): List<MetadataField> =
        fields.map { field ->
            val shouldRedact = field.isSensitive ||
                field.category in setOf(
                    MetadataCategory.LOCATION,
                    MetadataCategory.DEVICE,
                    MetadataCategory.DATE_TIME
                )
            if (shouldRedact) field.copy(value = "[REDACTED]") else field
        }

    private fun CleaningBatchEntity.toSummary(items: List<CleaningItemResult>) = CleaningBatchSummary(
        batchId = batchId,
        startedAtMs = startedAtMs,
        finishedAtMs = finishedAtMs,
        mode = runCatching { CleaningMode.valueOf(mode) }.getOrDefault(CleaningMode.SAFE_COPY),
        destinationTreeUri = destinationTreeUri,
        destinationLabel = destinationLabel,
        totalCount = totalCount,
        successCount = successCount,
        partialCount = partialCount,
        skippedCount = skippedCount,
        failedCount = failedCount,
        cancelled = cancelled,
        originalTotalBytes = originalTotalBytes,
        cleanedTotalBytes = cleanedTotalBytes,
        totalFieldsRemoved = totalFieldsRemoved,
        items = items
    )
}
