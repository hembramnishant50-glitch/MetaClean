package com.metaclean.app.metadata

import android.content.Context
import android.net.Uri
import android.os.StatFs
import com.metaclean.app.domain.CleaningItemResult
import com.metaclean.app.domain.CleaningMode
import com.metaclean.app.domain.CleaningOptions
import com.metaclean.app.domain.ItemResultStatus
import com.metaclean.app.domain.MediaItem
import com.metaclean.app.domain.MediaType
import com.metaclean.app.domain.MetadataField
import com.metaclean.app.domain.MetadataReport
import com.metaclean.app.domain.SupportedFormat
import com.metaclean.app.storage.BackupManager
import com.metaclean.app.storage.SafRepository
import com.metaclean.app.utils.FormatUtils
import com.metaclean.app.utils.SafeLog
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import kotlin.math.abs

/**
 * End-to-end metadata removal orchestrator:
 * 1. Validates format via magic bytes (never trusts extension alone)
 * 2. Checks available cache storage space
 * 3. Copies source to a private staging file (original remains untouched)
 * 4. Analyzes metadata before cleaning
 * 5. Runs lossless format-specific cleaner into a staged output file
 * 6. Strictly verifies output readability, media integrity, and remaining metadata
 * 7. Commits safely via SAF (Safe Mode copy or backed-up Replace Original Mode)
 */
class MetadataCleanerEngine(
    private val context: Context,
    private val inspector: MetadataInspector,
    private val safRepository: SafRepository,
    private val backupManager: BackupManager
) {

    private val stagingDir: File
        get() = File(context.cacheDir, "cleaned").apply { mkdirs() }

    fun processItem(
        item: MediaItem,
        options: CleaningOptions,
        reservedOutputNames: MutableSet<String>,
        batchIndex: Int = 0,
        batchTotal: Int = 1
    ): CleaningItemResult {
        val startMs = System.currentTimeMillis()
        val uri = Uri.parse(item.uriString)
        val stageInput: File?
        val stageOutput: File?

        // Quick disk space sanity check (need ~2.1x file size in cache for staging input + output)
        val requiredBytes = (item.sizeBytes * 2.15).toLong().coerceAtLeast(1024L * 1024L)
        if (!hasEnoughSpace(context.cacheDir, requiredBytes)) {
            return failedResult(
                item = item,
                startMs = startMs,
                error = "Insufficient storage space on device to safely stage and verify this file."
            )
        }

        val safeExt = item.format?.extensions?.firstOrNull()
            ?: item.name.substringAfterLast('.', "bin").lowercase()

        stageInput = try {
            File.createTempFile("mc_in_", ".$safeExt", stagingDir)
        } catch (e: Exception) {
            return failedResult(item, startMs, "Could not create temp file: ${e.message}")
        }

        stageOutput = try {
            File.createTempFile("mc_out_", ".$safeExt", stagingDir)
        } catch (e: Exception) {
            stageInput.delete()
            return failedResult(item, startMs, "Could not create output temp file: ${e.message}")
        }

        try {
            // Copy source URI to staging input
            val copiedBytes = try {
                context.contentResolver.openInputStream(uri)?.use { input ->
                    FileOutputStream(stageInput).use { output ->
                        input.copyTo(output, 128 * 1024)
                    }
                } ?: return failedResult(item, startMs, "Permission denied or unable to open source file.")
            } catch (e: SecurityException) {
                return failedResult(item, startMs, "Storage permission lost for this file.")
            } catch (e: Exception) {
                return failedResult(item, startMs, "Failed reading file: ${e.message ?: "I/O error"}")
            }

            if (copiedBytes <= 0L) {
                return failedResult(item, startMs, "Source file is empty (0 bytes).")
            }

            // Detect real format from magic bytes
            val header = readHeader(stageInput, 64)
            val format = SupportedFormat.detectFromHeader(header, item.name, item.mimeType)
                ?: return skippedResult(
                    item = item,
                    startMs = startMs,
                    reason = "Unsupported or unrecognized file format."
                )

            // Inspect metadata before cleaning
            val beforeReport = inspector.inspectFile(stageInput, item.name, format.primaryMimeType)
            if (!beforeReport.isReadable) {
                return failedResult(
                    item = item,
                    startMs = startMs,
                    formatName = format.displayName,
                    error = beforeReport.errorMessage ?: "File appears corrupted or unreadable."
                )
            }

            // Execute format-specific lossless cleaning
            val warnings = mutableListOf<String>()
            val cleanSucceeded: Boolean
            val cleanError: String?
            var trailingBytesStripped = 0L

            if (format.mediaType == MediaType.IMAGE) {
                val stripResult = if (format == SupportedFormat.HEIC) {
                    HeicMetadataCleaner.clean(stageInput, stageOutput, options)
                } else {
                    val orientation = if (options.keepOrientation && format == SupportedFormat.JPEG) {
                        inspector.readOrientation(stageInput)
                    } else null
                    ImageLosslessStripper.strip(stageInput, stageOutput, format, options, orientation)
                }
                warnings.addAll(stripResult.warnings)
                cleanSucceeded = stripResult.success
                cleanError = stripResult.errorMessage
                trailingBytesStripped = stripResult.trailingBytesStripped
            } else {
                val videoResult = VideoMetadataCleaner.clean(
                    inputFile = stageInput,
                    outputFile = stageOutput,
                    format = format,
                    hasSubtitles = beforeReport.subtitleTrackCount > 0
                )
                warnings.addAll(videoResult.warnings)
                cleanSucceeded = videoResult.success
                cleanError = videoResult.errorMessage
            }

            if (!cleanSucceeded) {
                // If format isn't safely writable (e.g., BigTIFF or unsupported HEIC on old API), mark SKIPPED
                val isUnsupported = cleanError?.contains("not supported", ignoreCase = true) == true ||
                    cleanError?.contains("BigTIFF", ignoreCase = true) == true
                return if (isUnsupported) {
                    skippedResult(item, startMs, cleanError ?: "Format cannot be cleaned safely.", format.displayName)
                } else {
                    failedResult(item, startMs, cleanError ?: "Metadata cleaning failed.", format.displayName)
                }
            }

            // Verify cleaned output file
            val afterReport = inspector.inspectFile(stageOutput, item.name, format.primaryMimeType)
            val verification = verifyOutput(format, beforeReport, afterReport, stageOutput)
            if (!verification.passed) {
                return failedResult(
                    item = item,
                    startMs = startMs,
                    formatName = format.displayName,
                    error = "Verification failed (original kept safe): ${verification.message}"
                )
            }

            val removedFields = computeRemovedFields(beforeReport.fields, afterReport.fields)
            val remainingPrivacyFields = afterReport.fields.filterNot {
                MetadataClassifier.isEncoderArtifactOnly(it)
            }

            // Commit to destination (Safe Mode copy or Replace Original with verified backup)
            val commitResult = commitOutput(
                sourceItem = item,
                format = format,
                stagedOutput = stageOutput,
                options = options,
                reservedOutputNames = reservedOutputNames,
                batchIndex = batchIndex,
                batchTotal = batchTotal
            )
            if (!commitResult.success) {
                return failedResult(
                    item = item,
                    startMs = startMs,
                    formatName = format.displayName,
                    error = commitResult.errorMessage ?: "Failed writing cleaned file to destination."
                )
            }

            val finalStatus = if (remainingPrivacyFields.isEmpty()) {
                ItemResultStatus.SUCCESS
            } else {
                ItemResultStatus.PARTIAL
            }

            val summaryNote = buildString {
                append(verification.message)
                if (trailingBytesStripped > 0L) {
                    append(" • Trimmed ${FormatUtils.formatFileSize(trailingBytesStripped)} hidden trailer.")
                }
                if (remainingPrivacyFields.isNotEmpty()) {
                    append(" • ${remainingPrivacyFields.size} metadata tag(s) remain.")
                }
                if (warnings.isNotEmpty()) {
                    append(" • ${warnings.joinToString(" ")}")
                }
            }

            return CleaningItemResult(
                sourceUri = item.uriString,
                outputUri = commitResult.outputUri,
                fileName = item.name,
                outputFileName = commitResult.outputFileName,
                mediaType = format.mediaType,
                formatName = format.displayName,
                status = finalStatus,
                originalSizeBytes = copiedBytes,
                cleanedSizeBytes = stageOutput.length(),
                removedFields = removedFields,
                remainingFields = remainingPrivacyFields,
                verificationPassed = true,
                verificationMessage = summaryNote,
                processingTimeMs = System.currentTimeMillis() - startMs,
                riskScoreBefore = beforeReport.riskScore,
                riskScoreAfter = afterReport.riskScore,
                trailingBytesStripped = trailingBytesStripped
            )
        } catch (e: Exception) {
            SafeLog.e("Unexpected failure cleaning ${item.name}", e)
            return failedResult(item, startMs, e.message ?: "Unexpected error during cleaning.")
        } finally {
            stageInput.delete()
            stageOutput.delete()
        }
    }

    private data class VerificationOutcome(val passed: Boolean, val message: String)

    private fun verifyOutput(
        format: SupportedFormat,
        before: MetadataReport,
        after: MetadataReport,
        outputFile: File
    ): VerificationOutcome {
        if (!outputFile.exists() || outputFile.length() == 0L) {
            return VerificationOutcome(false, "Output file is empty.")
        }
        if (!after.isReadable) {
            return VerificationOutcome(false, after.errorMessage ?: "Output file could not be decoded.")
        }
        if (format.mediaType == MediaType.IMAGE) {
            if (before.width != null && after.width != null && before.width != after.width) {
                return VerificationOutcome(false, "Image width changed (${before.width} -> ${after.width}).")
            }
            if (before.height != null && after.height != null && before.height != after.height) {
                return VerificationOutcome(false, "Image height changed (${before.height} -> ${after.height}).")
            }
            return VerificationOutcome(true, "Verified readable image (${after.width ?: "?"}×${after.height ?: "?"}).")
        } else {
            val durBefore = before.durationMs ?: 0L
            val durAfter = after.durationMs ?: 0L
            if (durBefore > 0 && durAfter > 0 && abs(durBefore - durAfter) > 1500L) {
                return VerificationOutcome(false, "Video duration shifted unexpectedly (${durBefore}ms -> ${durAfter}ms).")
            }
            if (before.audioTrackCount > 0 && after.audioTrackCount < before.audioTrackCount) {
                return VerificationOutcome(false, "Audio track count dropped (${before.audioTrackCount} -> ${after.audioTrackCount}).")
            }
            val tracksMsg = buildString {
                append("Verified playable video")
                if (after.width != null && after.height != null) append(" ${after.width}×${after.height}")
                if (after.audioTrackCount > 0) append(", ${after.audioTrackCount} audio")
                if (after.subtitleTrackCount > 0) append(", ${after.subtitleTrackCount} sub")
            }
            return VerificationOutcome(true, "$tracksMsg.")
        }
    }

    private fun computeRemovedFields(
        before: List<MetadataField>,
        after: List<MetadataField>
    ): List<MetadataField> {
        val afterMap = after.associateBy { it.uniqueKey }
        return before.filter { field ->
            val afterField = afterMap[field.uniqueKey]
            when {
                afterField == null -> true
                // If a real tag (e.g. custom handler_name or encoder) was replaced with a generic muxer default, count it as removed!
                !MetadataClassifier.isEncoderArtifactOnly(field) &&
                    MetadataClassifier.isEncoderArtifactOnly(afterField) -> true
                else -> false
            }
        }
    }

    private data class CommitResult(
        val success: Boolean,
        val outputUri: String? = null,
        val outputFileName: String? = null,
        val errorMessage: String? = null
    )

    private fun commitOutput(
        sourceItem: MediaItem,
        format: SupportedFormat,
        stagedOutput: File,
        options: CleaningOptions,
        reservedOutputNames: MutableSet<String>,
        batchIndex: Int,
        batchTotal: Int
    ): CommitResult {
        return when (options.mode) {
            CleaningMode.SAFE_COPY -> {
                val destTree = options.destinationTreeUri
                    ?: return CommitResult(false, errorMessage = "No destination folder selected.")
                val desiredName = if (options.anonymizeFilenames) {
                    FormatUtils.buildAnonymousFileName(
                        index = batchIndex,
                        totalCount = batchTotal,
                        originalName = sourceItem.name,
                        prefix = options.anonymizePrefix
                    )
                } else {
                    FormatUtils.buildCleanedFileName(sourceItem.name, options.filenameSuffix)
                }
                val existingNames = safRepository.listChildNames(destTree) + reservedOutputNames
                val uniqueName = FormatUtils.resolveDuplicateName(desiredName, existingNames)
                reservedOutputNames.add(uniqueName)

                val createdUri = safRepository.createFileAndCopy(
                    treeUriString = destTree,
                    fileName = uniqueName,
                    mimeType = format.primaryMimeType,
                    sourceFile = stagedOutput
                ) ?: return CommitResult(false, errorMessage = "Failed creating file in destination folder (check permissions/free space).")

                CommitResult(
                    success = true,
                    outputUri = createdUri.toString(),
                    outputFileName = uniqueName
                )
            }

            CleaningMode.REPLACE_ORIGINAL -> {
                val sourceUri = Uri.parse(sourceItem.uriString)
                // 1. Always create a verified local backup BEFORE touching the original
                val backupFile = backupManager.createBackup(sourceUri, sourceItem.name)
                    ?: return CommitResult(false, errorMessage = "Could not create safety backup; original was left untouched.")
                try {
                    // 2. Write verified staged output over original via SAF
                    val written = context.contentResolver.openOutputStream(sourceUri, "wt")?.use { out ->
                        FileInputStream(stagedOutput).use { input ->
                            input.copyTo(out, 128 * 1024)
                        }
                    }
                    if (written == null || written != stagedOutput.length()) {
                        // Rollback from backup immediately!
                        backupManager.restoreBackup(backupFile, sourceUri)
                        return CommitResult(false, errorMessage = "Overwrite incomplete; original restored from backup.")
                    }
                    // 3. Verify overwritten file is readable before deleting backup
                    val checkReport = inspector.inspectUri(sourceUri, sourceItem.name, written, format.primaryMimeType)
                    if (!checkReport.isReadable) {
                        backupManager.restoreBackup(backupFile, sourceUri)
                        return CommitResult(false, errorMessage = "Post-write verification failed; original restored from backup.")
                    }
                    backupFile.delete()
                    CommitResult(
                        success = true,
                        outputUri = sourceItem.uriString,
                        outputFileName = sourceItem.name
                    )
                } catch (e: Exception) {
                    backupManager.restoreBackup(backupFile, sourceUri)
                    CommitResult(
                        success = false,
                        errorMessage = "Replace failed safely (backup restored): ${e.message ?: "permission denied"}"
                    )
                }
            }
        }
    }

    private fun hasEnoughSpace(dir: File, requiredBytes: Long): Boolean {
        return try {
            val stat = StatFs(dir.absolutePath)
            stat.availableBytes >= requiredBytes
        } catch (_: Exception) {
            true
        }
    }

    private fun readHeader(file: File, maxBytes: Int): ByteArray {
        return try {
            FileInputStream(file).use { input ->
                val buf = ByteArray(maxBytes)
                val read = input.read(buf)
                if (read > 0) buf.copyOf(read) else ByteArray(0)
            }
        } catch (_: Exception) {
            ByteArray(0)
        }
    }

    private fun failedResult(
        item: MediaItem,
        startMs: Long,
        error: String,
        formatName: String = item.format?.displayName ?: "Unknown"
    ) = CleaningItemResult(
        sourceUri = item.uriString,
        outputUri = null,
        fileName = item.name,
        outputFileName = null,
        mediaType = item.mediaType,
        formatName = formatName,
        status = ItemResultStatus.FAILED,
        originalSizeBytes = item.sizeBytes,
        cleanedSizeBytes = 0L,
        removedFields = emptyList(),
        remainingFields = emptyList(),
        verificationPassed = false,
        verificationMessage = "Not verified",
        errorMessage = error,
        processingTimeMs = System.currentTimeMillis() - startMs
    )

    private fun skippedResult(
        item: MediaItem,
        startMs: Long,
        reason: String,
        formatName: String = item.format?.displayName ?: "Unsupported"
    ) = CleaningItemResult(
        sourceUri = item.uriString,
        outputUri = null,
        fileName = item.name,
        outputFileName = null,
        mediaType = item.mediaType,
        formatName = formatName,
        status = ItemResultStatus.SKIPPED,
        originalSizeBytes = item.sizeBytes,
        cleanedSizeBytes = 0L,
        removedFields = emptyList(),
        remainingFields = emptyList(),
        verificationPassed = false,
        verificationMessage = reason,
        errorMessage = reason,
        processingTimeMs = System.currentTimeMillis() - startMs
    )
}
