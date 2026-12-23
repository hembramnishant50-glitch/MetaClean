package com.metaclean.app.utils

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs

object FormatUtils {
    fun formatFileSize(bytes: Long): String {
        val absBytes = abs(bytes)
        val prefix = if (bytes < 0) "-" else ""
        return when {
            absBytes < 1024L -> "$prefix$absBytes B"
            absBytes < 1024L * 1024L -> String.format(Locale.US, "%s%.1f KB", prefix, absBytes / 1024.0)
            absBytes < 1024L * 1024L * 1024L -> String.format(Locale.US, "%s%.2f MB", prefix, absBytes / (1024.0 * 1024.0))
            else -> String.format(Locale.US, "%s%.2f GB", prefix, absBytes / (1024.0 * 1024.0 * 1024.0))
        }
    }

    fun formatDuration(ms: Long): String {
        if (ms <= 0L) return "0:00"
        val totalSeconds = ms / 1000L
        val hours = totalSeconds / 3600L
        val minutes = (totalSeconds % 3600L) / 60L
        val seconds = totalSeconds % 60L
        return if (hours > 0) {
            String.format(Locale.US, "%d:%02d:%02d", hours, minutes, seconds)
        } else {
            String.format(Locale.US, "%d:%02d", minutes, seconds)
        }
    }

    fun formatDate(epochMs: Long): String {
        if (epochMs <= 0L) return "Unknown date"
        val sdf = SimpleDateFormat("MMM d, yyyy", Locale.getDefault())
        return sdf.format(Date(epochMs))
    }

    fun formatDateTime(epochMs: Long): String {
        if (epochMs <= 0L) return "Unknown"
        val sdf = SimpleDateFormat("MMM d, yyyy • HH:mm", Locale.getDefault())
        return sdf.format(Date(epochMs))
    }

    fun sanitizeSuffix(raw: String): String {
        return raw.trim().replace(Regex("[/\\\\:*?\"<>|]"), "")
    }

    fun buildCleanedFileName(originalName: String, suffix: String): String {
        val safeSuffix = sanitizeSuffix(suffix)
        if (safeSuffix.isEmpty()) return originalName
        val dot = originalName.lastIndexOf('.')
        return if (dot > 0) {
            val base = originalName.substring(0, dot)
            val ext = originalName.substring(dot)
            "$base$safeSuffix$ext"
        } else {
            "$originalName$safeSuffix"
        }
    }

    /**
     * Builds an anonymous filename (e.g. clean_0001.jpg) to strip dates, usernames,
     * device prefixes (IMG_, DSC_, VID_, PXL_), and social IDs embedded in filenames.
     */
    fun buildAnonymousFileName(
        index: Int,
        totalCount: Int,
        originalName: String,
        prefix: String = "clean_"
    ): String {
        val safePrefix = sanitizeSuffix(prefix).ifEmpty { "clean_" }
        val ext = originalName.substringAfterLast('.', "").lowercase()
        val width = maxOf(4, totalCount.toString().length)
        val number = (index + 1).toString().padStart(width, '0')
        return if (ext.isNotEmpty() && ext != originalName.lowercase()) {
            "$safePrefix$number.$ext"
        } else {
            "$safePrefix$number"
        }
    }

    fun resolveDuplicateName(desiredName: String, existingNames: Set<String>): String {
        if (desiredName !in existingNames) return desiredName
        val dot = desiredName.lastIndexOf('.')
        val base = if (dot > 0) desiredName.substring(0, dot) else desiredName
        val ext = if (dot > 0) desiredName.substring(dot) else ""
        var counter = 1
        while (true) {
            val candidate = "$base ($counter)$ext"
            if (candidate !in existingNames) return candidate
            counter++
        }
    }
}
