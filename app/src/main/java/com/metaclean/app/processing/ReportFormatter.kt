package com.metaclean.app.processing

import com.google.gson.GsonBuilder
import com.metaclean.app.domain.CleaningBatchSummary
import com.metaclean.app.domain.CleaningMode
import com.metaclean.app.domain.ExportFormat
import com.metaclean.app.utils.FormatUtils

object ReportFormatter {

    fun format(summary: CleaningBatchSummary, format: ExportFormat): String = when (format) {
        ExportFormat.TXT -> formatTextReport(summary)
        ExportFormat.JSON -> formatJsonReport(summary)
        ExportFormat.CSV -> formatCsvReport(summary)
    }

    fun formatTextReport(summary: CleaningBatchSummary): String = buildString {
        appendLine("MetaClean Processing Report")
        appendLine("===========================")
        appendLine("Batch ID: ${summary.batchId}")
        appendLine("Started:  ${FormatUtils.formatDateTime(summary.startedAtMs)}")
        appendLine("Finished: ${FormatUtils.formatDateTime(summary.finishedAtMs)}")
        appendLine("Mode:     ${if (summary.mode == CleaningMode.SAFE_COPY) "Safe Copy (originals untouched)" else "Replace Original (with backup)"}")
        if (summary.mode == CleaningMode.REPLACE_ORIGINAL) {
            appendLine("Output:   In-place (originals replaced after verification)")
        } else if (!summary.destinationLabel.isBlank() && summary.destinationLabel != "Select destination folder") {
            appendLine("Output:   ${summary.destinationLabel}")
        }
        appendLine("Status:   ${if (summary.cancelled) "Cancelled" else "Completed"}")
        appendLine()
        appendLine("Summary")
        appendLine("-------")
        appendLine("Total selected:        ${summary.totalCount}")
        appendLine("Cleaned (verified):    ${summary.successCount}")
        appendLine("Partial (tags remain): ${summary.partialCount}")
        appendLine("Skipped:               ${summary.skippedCount}")
        appendLine("Failed:                ${summary.failedCount}")
        appendLine("Metadata removed:      ${summary.totalFieldsRemoved} tag(s)")
        appendLine("Original size:         ${FormatUtils.formatFileSize(summary.originalTotalBytes)}")
        appendLine("Cleaned size:          ${FormatUtils.formatFileSize(summary.cleanedTotalBytes)}")
        appendLine()
        appendLine("Per-File Details")
        appendLine("----------------")
        for (item in summary.items) {
            appendLine("[${item.status.name}] ${item.fileName} (${item.formatName})")
            appendLine("  Original: ${FormatUtils.formatFileSize(item.originalSizeBytes)} -> Cleaned: ${FormatUtils.formatFileSize(item.cleanedSizeBytes)}")
            if (item.riskScoreBefore > 0 || item.riskScoreAfter > 0) {
                appendLine("  Risk score: ${item.riskScoreBefore}/100 -> ${item.riskScoreAfter}/100")
            }
            if (item.trailingBytesStripped > 0L) {
                appendLine("  Hidden trailer stripped: ${FormatUtils.formatFileSize(item.trailingBytesStripped)}")
            }
            if (!item.sha256Before.isNullOrBlank()) {
                appendLine("  SHA-256 (before): ${item.sha256Before}")
            }
            if (!item.sha256After.isNullOrBlank()) {
                appendLine("  SHA-256 (after):  ${item.sha256After}")
            }
            appendLine("  Removed tags: ${item.removedFields.size} | Remaining tags: ${item.remainingFields.size}")
            appendLine("  Verification: ${item.verificationMessage}")
            if (!item.remainingReason.isNullOrBlank()) {
                appendLine("  Remaining reason: ${item.remainingReason}")
            }
            if (!item.errorMessage.isNullOrBlank()) {
                appendLine("  Note: ${item.errorMessage}")
            }
            if (item.remainingFields.isNotEmpty()) {
                appendLine("  Remaining: ${item.remainingFields.joinToString(", ") { "${it.source}:${it.tag}" }}")
            }
            appendLine()
        }
        appendLine("All processing ran 100% offline on-device. No files left your device.")
    }

    fun formatJsonReport(summary: CleaningBatchSummary): String {
        val gson = GsonBuilder().setPrettyPrinting().create()
        val payload = linkedMapOf(
            "batchId" to summary.batchId,
            "startedAtMs" to summary.startedAtMs,
            "finishedAtMs" to summary.finishedAtMs,
            "mode" to summary.mode.name,
            "destinationLabel" to summary.destinationLabel,
            "cancelled" to summary.cancelled,
            "totals" to linkedMapOf(
                "total" to summary.totalCount,
                "success" to summary.successCount,
                "partial" to summary.partialCount,
                "skipped" to summary.skippedCount,
                "failed" to summary.failedCount,
                "fieldsRemoved" to summary.totalFieldsRemoved,
                "originalBytes" to summary.originalTotalBytes,
                "cleanedBytes" to summary.cleanedTotalBytes
            ),
            "items" to summary.items.map { item ->
                linkedMapOf(
                    "fileName" to item.fileName,
                    "outputFileName" to item.outputFileName,
                    "format" to item.formatName,
                    "status" to item.status.name,
                    "originalBytes" to item.originalSizeBytes,
                    "cleanedBytes" to item.cleanedSizeBytes,
                    "riskBefore" to item.riskScoreBefore,
                    "riskAfter" to item.riskScoreAfter,
                    "trailingBytesStripped" to item.trailingBytesStripped,
                    "removedTags" to item.removedFields.map { "${it.source}:${it.tag}" },
                    "remainingTags" to item.remainingFields.map { "${it.source}:${it.tag}" },
                    "remainingReason" to item.remainingReason,
                    "sha256Before" to item.sha256Before,
                    "sha256After" to item.sha256After,
                    "verificationPassed" to item.verificationPassed,
                    "verificationMessage" to item.verificationMessage,
                    "errorMessage" to item.errorMessage
                )
            }
        )
        return gson.toJson(payload)
    }

    fun formatCsvReport(summary: CleaningBatchSummary): String = buildString {
        appendLine("file_name,output_file_name,format,status,original_bytes,cleaned_bytes,risk_before,risk_after,removed_tags,remaining_tags,trailing_bytes_stripped,sha256_before,sha256_after,verification_message")
        for (item in summary.items) {
            appendLine(
                listOf(
                    item.fileName,
                    item.outputFileName.orEmpty(),
                    item.formatName,
                    item.status.name,
                    item.originalSizeBytes.toString(),
                    item.cleanedSizeBytes.toString(),
                    item.riskScoreBefore.toString(),
                    item.riskScoreAfter.toString(),
                    item.removedFields.size.toString(),
                    item.remainingFields.size.toString(),
                    item.trailingBytesStripped.toString(),
                    item.sha256Before.orEmpty(),
                    item.sha256After.orEmpty(),
                    item.verificationMessage
                ).joinToString(",") { csvEscape(it) }
            )
        }
    }

    private fun csvEscape(value: String): String {
        val needsQuote = value.contains(',') || value.contains('"') || value.contains('\n') || value.contains('\r')
        return if (needsQuote) "\"${value.replace("\"", "\"\"")}\"" else value
    }
}
