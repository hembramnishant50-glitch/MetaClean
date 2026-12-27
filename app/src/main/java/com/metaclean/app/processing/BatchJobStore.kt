package com.metaclean.app.processing

import android.content.Context
import com.google.gson.Gson
import com.metaclean.app.domain.CleaningOptions
import com.metaclean.app.domain.MediaItem
import java.io.File

data class BatchJobPayload(
    val batchId: String,
    val items: List<MediaItem>,
    val options: CleaningOptions
)

/**
 * Persists large batch job manifests (hundreds/thousands of files) to app-private JSON
 * instead of WorkManager Data (which enforces a strict 10 KB limit).
 */
class BatchJobStore(private val context: Context) {
    private val gson = Gson()
    private val jobsDir: File
        get() = File(context.filesDir, "batch_jobs").apply { mkdirs() }

    fun saveJob(payload: BatchJobPayload): File {
        val target = File(jobsDir, "${payload.batchId}.json")
        val tmp = File(jobsDir, "${payload.batchId}.json.tmp")
        tmp.writeText(gson.toJson(payload), Charsets.UTF_8)
        if (!tmp.renameTo(target)) {
            target.writeText(tmp.readText(Charsets.UTF_8), Charsets.UTF_8)
            tmp.delete()
        }
        return target
    }

    fun loadJob(batchId: String): BatchJobPayload? {
        val file = File(jobsDir, "$batchId.json")
        if (!file.exists()) return null
        return runCatching {
            gson.fromJson(file.readText(Charsets.UTF_8), BatchJobPayload::class.java)
        }.getOrNull()
    }

    fun deleteJob(batchId: String) {
        File(jobsDir, "$batchId.json").delete()
    }
}
