package com.metaclean.app.workers

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.pm.ServiceInfo
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.work.CoroutineWorker
import androidx.work.ForegroundInfo
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import com.metaclean.app.MetaCleanApp
import com.metaclean.app.R
import com.metaclean.app.domain.BatchProgress
import kotlinx.coroutines.CancellationException

/**
 * WorkManager worker running bulk metadata removal in the background.
 * Handles Android 14+ foreground service types and cleans up staged job payloads.
 */
class BatchCleanWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val batchId = inputData.getString(KEY_BATCH_ID) ?: return Result.failure()
        val container = (applicationContext as MetaCleanApp).container
        val payload = container.batchJobStore.loadJob(batchId) ?: return Result.failure(
            workDataOf(KEY_ERROR to "Batch job payload missing")
        )

        ensureNotificationChannel()
        try {
            setForeground(buildForegroundInfo(0, payload.items.size, "Preparing files…"))
        } catch (_: Exception) {
            // If foreground promotion is denied on restricted OEM background state, continue best-effort
        }

        return try {
            val completedBefore = container.historyRepository.getCompletedUris(batchId)
            val payloadFile = java.io.File(applicationContext.filesDir, "batch_jobs/$batchId.json")
            val summary = container.batchProcessor.runBatch(
                payload = payload,
                payloadPath = payloadFile.absolutePath,
                alreadyCompletedUris = completedBefore
            ) { progress ->
                if (isStopped) {
                    container.batchProcessor.requestCancel()
                }
                setProgress(
                    workDataOf(
                        KEY_BATCH_ID to batchId,
                        KEY_COMPLETED to progress.completedCount,
                        KEY_TOTAL to progress.totalCount,
                        KEY_CURRENT_FILE to progress.currentFileName
                    )
                )
                if (progress.completedCount == 0 || progress.completedCount == progress.totalCount || progress.completedCount % 2 == 0) {
                    updateNotification(progress)
                }
            }
            container.batchJobStore.deleteJob(batchId)
            Result.success(
                workDataOf(
                    KEY_BATCH_ID to summary.batchId,
                    KEY_COMPLETED to summary.items.size,
                    KEY_TOTAL to summary.totalCount
                )
            )
        } catch (e: CancellationException) {
            container.batchProcessor.requestCancel()
            Result.failure(workDataOf(KEY_BATCH_ID to batchId, KEY_ERROR to "Cancelled"))
        } catch (e: Exception) {
            Result.failure(workDataOf(KEY_BATCH_ID to batchId, KEY_ERROR to (e.message ?: "Unexpected failure")))
        }
    }

    private fun buildForegroundInfo(completed: Int, total: Int, currentFile: String): ForegroundInfo {
        val notification = NotificationCompat.Builder(applicationContext, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_menu_manage)
            .setContentTitle("MetaClean • Cleaning metadata")
            .setContentText("$completed / $total • $currentFile")
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setProgress(total.coerceAtLeast(1), completed.coerceAtLeast(0), total <= 0)
            .build()

        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            ForegroundInfo(
                NOTIFICATION_ID,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC
            )
        } else {
            ForegroundInfo(NOTIFICATION_ID, notification)
        }
    }

    private fun updateNotification(progress: BatchProgress) {
        try {
            val nm = applicationContext.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            val notification = NotificationCompat.Builder(applicationContext, CHANNEL_ID)
                .setSmallIcon(android.R.drawable.ic_menu_manage)
                .setContentTitle("MetaClean • Cleaning metadata")
                .setContentText("${progress.completedCount} / ${progress.totalCount} • ${progress.currentFileName}")
                .setOngoing(progress.isRunning)
                .setOnlyAlertOnce(true)
                .setProgress(progress.totalCount.coerceAtLeast(1), progress.completedCount, false)
                .build()
            nm.notify(NOTIFICATION_ID, notification)
        } catch (_: Exception) {
            // Notifications may be disabled by user; never interrupt processing
        }
    }

    private fun ensureNotificationChannel() {
        val nm = applicationContext.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val channel = NotificationChannel(
            CHANNEL_ID,
            applicationContext.getString(R.string.notification_channel_cleaning),
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = applicationContext.getString(R.string.notification_channel_cleaning_desc)
            setShowBadge(false)
        }
        nm.createNotificationChannel(channel)
    }

    companion object {
        const val CHANNEL_ID = "metaclean_cleaning_channel"
        const val NOTIFICATION_ID = 4201
        const val KEY_BATCH_ID = "batch_id"
        const val KEY_COMPLETED = "completed"
        const val KEY_TOTAL = "total"
        const val KEY_CURRENT_FILE = "current_file"
        const val KEY_ERROR = "error"
        const val UNIQUE_WORK_NAME = "metaclean_active_batch"
    }
}
