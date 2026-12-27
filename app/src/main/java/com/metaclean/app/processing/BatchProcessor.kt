package com.metaclean.app.processing

import com.metaclean.app.data.HistoryRepository
import com.metaclean.app.domain.BatchProgress
import com.metaclean.app.domain.CleaningBatchSummary
import com.metaclean.app.domain.CleaningItemResult
import com.metaclean.app.domain.CleaningMode
import com.metaclean.app.domain.ItemResultStatus
import com.metaclean.app.metadata.MetadataCleanerEngine
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.Collections

/**
 * Executes batch metadata cleaning safely with live progress, cancellation,
 * per-file fault isolation, resumable checkpointing, and Room persistence
 * with optional value redaction.
 */
class BatchProcessor(
    private val engine: MetadataCleanerEngine,
    private val historyRepository: HistoryRepository
) {
    private val _progress = MutableStateFlow<BatchProgress?>(null)
    val progress: StateFlow<BatchProgress?> = _progress.asStateFlow()

    @Volatile
    private var cancelRequested: Boolean = false

    fun requestCancel() {
        cancelRequested = true
    }

    fun resetProgress() {
        _progress.value = null
    }

    suspend fun runBatch(
        payload: BatchJobPayload,
        payloadPath: String = "",
        alreadyCompletedUris: Set<String> = emptySet(),
        onProgressUpdate: suspend (BatchProgress) -> Unit = {}
    ): CleaningBatchSummary {
        cancelRequested = false
        val startedAtMs = System.currentTimeMillis()
        val items = payload.items
        val results = ArrayList<CleaningItemResult>(items.size)
        val reservedNames = Collections.synchronizedSet(HashSet<String>())
        val completedUris = HashSet<String>(alreadyCompletedUris)

        val existingDestNames = if (payload.options.mode == CleaningMode.SAFE_COPY &&
            !payload.options.destinationTreeUri.isNullOrBlank()
        ) {
            engine.snapshotDestinationNames(payload.options.destinationTreeUri)
        } else {
            null
        }

        var successCount = 0
        var partialCount = 0
        var skippedCount = 0
        var failedCount = 0
        var originalBytes = 0L
        var cleanedBytes = 0L
        var totalFieldsRemoved = 0
        var wasCancelled = false

        val initial = BatchProgress(
            batchId = payload.batchId,
            currentFileName = items.firstOrNull()?.name ?: "",
            completedCount = alreadyCompletedUris.size,
            totalCount = items.size,
            successCount = 0,
            partialCount = 0,
            skippedCount = 0,
            failedCount = 0,
            isRunning = true
        )
        _progress.value = initial
        onProgressUpdate(initial)

        for ((index, item) in items.withIndex()) {
            // Skip items already completed before an OS process kill / resume
            if (item.uriString in alreadyCompletedUris) {
                continue
            }

            try {
                currentCoroutineContext().ensureActive()
            } catch (e: CancellationException) {
                wasCancelled = true
                break
            }
            if (cancelRequested) {
                wasCancelled = true
                break
            }

            val pre = BatchProgress(
                batchId = payload.batchId,
                currentFileName = item.name,
                completedCount = completedUris.size,
                totalCount = items.size,
                successCount = successCount,
                partialCount = partialCount,
                skippedCount = skippedCount,
                failedCount = failedCount,
                isRunning = true,
                recentResults = results.takeLast(8).reversed()
            )
            _progress.value = pre
            onProgressUpdate(pre)

            val result = engine.processItem(
                item = item,
                options = payload.options,
                reservedOutputNames = reservedNames,
                batchIndex = index,
                batchTotal = items.size,
                existingDestNames = existingDestNames
            )
            results.add(result)
            completedUris.add(item.uriString)

            if (payloadPath.isNotEmpty()) {
                historyRepository.saveJobProgress(
                    batchId = payload.batchId,
                    completedUris = completedUris,
                    totalCount = items.size,
                    payloadPath = payloadPath,
                    status = "RUNNING"
                )
            }

            when (result.status) {
                ItemResultStatus.SUCCESS -> {
                    successCount++
                    originalBytes += result.originalSizeBytes
                    cleanedBytes += result.cleanedSizeBytes
                }
                ItemResultStatus.PARTIAL -> {
                    partialCount++
                    originalBytes += result.originalSizeBytes
                    cleanedBytes += result.cleanedSizeBytes
                }
                ItemResultStatus.SKIPPED -> skippedCount++
                ItemResultStatus.FAILED -> failedCount++
            }
            totalFieldsRemoved += result.removedFields.size

            val post = BatchProgress(
                batchId = payload.batchId,
                currentFileName = item.name,
                completedCount = completedUris.size,
                totalCount = items.size,
                successCount = successCount,
                partialCount = partialCount,
                skippedCount = skippedCount,
                failedCount = failedCount,
                isRunning = completedUris.size < items.size && !cancelRequested,
                isCancelled = cancelRequested,
                recentResults = results.takeLast(8).reversed()
            )
            _progress.value = post
            onProgressUpdate(post)
        }

        val isReplaceMode = payload.options.mode == CleaningMode.REPLACE_ORIGINAL
        val summary = CleaningBatchSummary(
            batchId = payload.batchId,
            startedAtMs = startedAtMs,
            finishedAtMs = System.currentTimeMillis(),
            mode = payload.options.mode,
            destinationTreeUri = if (isReplaceMode || payload.options.verifyOnlyMode) null else payload.options.destinationTreeUri,
            destinationLabel = when {
                payload.options.verifyOnlyMode -> "Verify-Only (no files modified)"
                isReplaceMode -> "In-place (originals replaced)"
                else -> payload.options.destinationLabel
            },
            totalCount = items.size,
            successCount = successCount,
            partialCount = partialCount,
            skippedCount = skippedCount,
            failedCount = failedCount,
            cancelled = wasCancelled,
            originalTotalBytes = originalBytes,
            cleanedTotalBytes = cleanedBytes,
            totalFieldsRemoved = totalFieldsRemoved,
            items = results
        )

        historyRepository.saveBatch(summary, redactValues = payload.options.redactHistoryValues)
        historyRepository.deleteJobState(payload.batchId)

        _progress.value = BatchProgress(
            batchId = payload.batchId,
            currentFileName = if (wasCancelled) "Cancelled" else "Complete",
            completedCount = completedUris.size,
            totalCount = items.size,
            successCount = successCount,
            partialCount = partialCount,
            skippedCount = skippedCount,
            failedCount = failedCount,
            isRunning = false,
            isCancelled = wasCancelled,
            recentResults = results.takeLast(8).reversed()
        )
        return summary
    }
}
