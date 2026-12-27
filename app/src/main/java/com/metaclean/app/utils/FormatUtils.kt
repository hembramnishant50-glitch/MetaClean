package com.metaclean.app.utils

import com.metaclean.app.domain.GpsPrecisionInfo
import java.io.BufferedInputStream
import java.io.File
import java.io.FileInputStream
import java.security.MessageDigest
import java.security.SecureRandom
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs

object FormatUtils {
    private val secureRandom = SecureRandom()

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

    /**
     * Builds a cryptographically random hex filename (e.g. a9f31c8e42b0.jpg)
     * so neither original name nor batch order/count can be inferred.
     */
    fun buildRandomHexFileName(originalName: String, byteCount: Int = 6): String {
        val bytes = ByteArray(byteCount.coerceIn(4, 16))
        secureRandom.nextBytes(bytes)
        val hex = bytes.joinToString("") { "%02x".format(it) }
        val ext = originalName.substringAfterLast('.', "").lowercase()
        return if (ext.isNotEmpty() && ext != originalName.lowercase()) {
            "$hex.$ext"
        } else {
            hex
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

    /** Computes SHA-256 hex digest of a file offline using streaming 64 KB buffer. */
    fun sha256(file: File): String? {
        if (!file.exists() || !file.isFile) return null
        return try {
            val digest = MessageDigest.getInstance("SHA-256")
            BufferedInputStream(FileInputStream(file), 64 * 1024).use { input ->
                val buf = ByteArray(64 * 1024)
                while (true) {
                    val read = input.read(buf)
                    if (read == -1) break
                    digest.update(buf, 0, read)
                }
            }
            digest.digest().joinToString("") { "%02x".format(it) }
        } catch (_: Exception) {
            null
        }
    }

    /**
     * Estimates real-world location exposure radius purely offline from
     * decimal coordinate precision (no network or geocoding required).
     */
    fun estimateGpsPrecision(coordValue: String): GpsPrecisionInfo? {
        val matches = Regex("-?\\d+\\.(\\d+)").findAll(coordValue).toList()
        if (matches.isEmpty()) return null
        val decimals = matches.maxOf { it.groupValues[1].length }
        return when {
            decimals >= 6 -> GpsPrecisionInfo("±0.1 m", "Exact home / doorway precision", decimals)
            decimals == 5 -> GpsPrecisionInfo("±1.1 m", "Exact building / street precision", decimals)
            decimals == 4 -> GpsPrecisionInfo("±11 m", "House / block precision", decimals)
            decimals == 3 -> GpsPrecisionInfo("±110 m", "Neighborhood precision", decimals)
            decimals == 2 -> GpsPrecisionInfo("±1.1 km", "District / town precision", decimals)
            else -> GpsPrecisionInfo("±11 km+", "City / region level", decimals)
        }
    }
}
