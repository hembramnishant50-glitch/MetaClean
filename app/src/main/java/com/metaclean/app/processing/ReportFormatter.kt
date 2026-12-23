package com.metaclean.app.processing

import com.metaclean.app.domain.CleaningBatchSummary
import com.metaclean.app.domain.CleaningMode
import com.metaclean.app.utils.FormatUtils

object ReportFormatter {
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
            appendLine("  Removed tags: ${item.removedFields.size} | Remaining tags: ${item.remainingFields.size}")
            appendLine("  Verification: ${item.verificationMessage}")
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
}
