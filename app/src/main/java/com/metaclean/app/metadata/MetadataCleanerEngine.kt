package com.metaclean.app.metadata

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.os.StatFs
import androidx.core.net.toUri
import androidx.exifinterface.media.ExifInterface
import com.metaclean.app.domain.AnonymizeStyle
import com.metaclean.app.domain.CleaningItemResult
import com.metaclean.app.domain.CleaningMode
import com.metaclean.app.domain.CleaningOptions
import com.metaclean.app.domain.ItemResultStatus
import com.metaclean.app.domain.MediaItem
import com.metaclean.app.domain.MediaType
import com.metaclean.app.domain.MetadataField
import com.metaclean.app.domain.MetadataReport
import com.metaclean.app.domain.SpoofMode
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
 * End-to-end metadata removal orchestrator (v3.0):
 * - Supports Images (JPG/PNG/WebP/GIF/TIFF/HEIC/AVIF), Videos (MP4/MOV/MKV/AVI/WebM/3GP/M4V),
 *   Audio (MP3/M4A/FLAC/OGG/WAV), and Documents (PDF)
 * - Supports Verify-Only Certificate Mode, SHA-256 Integrity Hashes, Metadata Spoofing,
 *   Photographer Artist/Copyright Preservation, Motion Photo Split & Clean,
 *   Optional JPEG Orientation Baking, Random Hex Filenames, and One-Tap Clean & Share
 */
class MetadataCleanerEngine(
    private val context: Context,
    private val inspector: MetadataInspector,
    private val safRepository: SafRepository,
    private val backupManager: BackupManager
) {

    private val stagingDir: File
        get() = File(context.cacheDir, "cleaned").apply { mkdirs() }

    val quickShareDir: File
        get() = File(context.cacheDir, "quick_share").apply { mkdirs() }

    fun snapshotDestinationNames(treeUriString: String): Set<String> =
        safRepository.listChildNames(treeUriString)

    fun cleanupOldQuickShareFiles(maxAgeMs: Long = 10L * 60L * 1000L) {
        val now = System.currentTimeMillis()
        quickShareDir.listFiles()?.forEach { f ->
            if (f.isFile && (now - f.lastModified()) > maxAgeMs) {
                f.delete()
            }
        }
    }

    /**
     * Cleans a single media item straight into `cacheDir/quick_share/` for instant Clean & Share.
     * Returns the cleaned temp file (or null on failure).
     */
    fun cleanToQuickShareFile(
        item: MediaItem,
        options: CleaningOptions,
        index: Int,
        total: Int
    ): File? {
        val uri = item.uriString.toUri()
        val safeExt = item.format?.extensions?.firstOrNull()
            ?: item.name.substringAfterLast('.', "bin").lowercase()
        val stageInput = runCatching { File.createTempFile("qs_in_", ".$safeExt", stagingDir) }.getOrNull()
            ?: return null
        val outName = resolveTargetFileName(item.name, options, index, total)
        val outFile = File(quickShareDir, outName)

        return try {
            val copied = context.contentResolver.openInputStream(uri)?.use { input ->
                FileOutputStream(stageInput).use { output -> input.copyTo(output, 128 * 1024) }
            } ?: return null
            if (copied <= 0L) return null

            val format = SupportedFormat.detectFromHeader(readHeader(stageInput, 64), item.name, item.mimeType)
                ?: return null
            val beforeReport = inspector.inspectFile(stageInput, item.name, format.primaryMimeType)
            if (!beforeReport.isReadable) return null

            val clean = runFormatCleaner(stageInput, outFile, format, beforeReport, options)
            if (!clean.succeeded || !outFile.exists() || outFile.length() == 0L) {
                outFile.delete()
                null
            } else {
                outFile
            }
        } catch (e: Exception) {
            SafeLog.e("Quick share clean failed for ${item.name}", e)
            outFile.delete()
            null
        } finally {
            stageInput.delete()
        }
    }

    fun processItem(
        item: MediaItem,
        options: CleaningOptions,
        reservedOutputNames: MutableSet<String>,
        batchIndex: Int = 0,
        batchTotal: Int = 1,
        existingDestNames: Set<String>? = null
    ): CleaningItemResult {
        val startMs = System.currentTimeMillis()
        val uri = item.uriString.toUri()
        val stageInput: File?
        val stageOutput: File?

        val multiplier = if (options.verifyOnlyMode) 1.1 else if (options.mode == CleaningMode.REPLACE_ORIGINAL) 3.15 else 2.15
        val requiredBytes = (item.sizeBytes * multiplier).toLong().coerceAtLeast(1024L * 1024L)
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

        var splitVideoTmp: File? = null
        var splitVideoCleanTmp: File? = null

        try {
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

            val format = SupportedFormat.detectFromHeader(readHeader(stageInput, 64), item.name, item.mimeType)
                ?: return skippedResult(
                    item = item,
                    startMs = startMs,
                    reason = "Unsupported or unrecognized file format."
                )

            val shaBefore = if (options.includeIntegrityHashes) FormatUtils.sha256(stageInput) else null
            val beforeReport = inspector.inspectFile(stageInput, item.name, format.primaryMimeType)
            if (!beforeReport.isReadable) {
                return failedResult(
                    item = item,
                    startMs = startMs,
                    formatName = format.displayName,
                    error = beforeReport.errorMessage ?: "File appears corrupted or unreadable."
                )
            }

            // VERIFY-ONLY / CHECK CERTIFICATE MODE — never alters the file
            if (options.verifyOnlyMode) {
                val privacyFields = beforeReport.fields.filterNot { MetadataClassifier.isEncoderArtifactOnly(it) }
                val isClean = privacyFields.isEmpty() && !beforeReport.hasHiddenTrailer
                val msg = if (isClean) {
                    "Certificate verified: ZERO tracking metadata detected (file untouched)."
                } else {
                    "Audit found ${privacyFields.size} metadata tag(s)${if (beforeReport.hasHiddenTrailer) " + hidden trailer" else ""} (file untouched)."
                }
                return CleaningItemResult(
                    sourceUri = item.uriString,
                    outputUri = null,
                    fileName = item.name,
                    outputFileName = null,
                    mediaType = format.mediaType,
                    formatName = format.displayName,
                    status = if (isClean) ItemResultStatus.SUCCESS else ItemResultStatus.PARTIAL,
                    originalSizeBytes = copiedBytes,
                    cleanedSizeBytes = copiedBytes,
                    removedFields = emptyList(),
                    remainingFields = privacyFields,
                    verificationPassed = true,
                    verificationMessage = msg,
                    processingTimeMs = System.currentTimeMillis() - startMs,
                    riskScoreBefore = beforeReport.riskScore,
                    riskScoreAfter = beforeReport.riskScore,
                    sha256Before = shaBefore,
                    sha256After = shaBefore,
                    remainingReason = if (privacyFields.isNotEmpty()) "Verify-only mode does not modify files." else null
                )
            }

            // Optional Motion Photo Split & Clean BEFORE trimming JPEG trailer
            var extractedVideoUri: String? = null
            val extraWarnings = mutableListOf<String>()
            if (options.splitMotionPhotoVideo && format == SupportedFormat.JPEG &&
                beforeReport.hasHiddenTrailer && options.mode == CleaningMode.SAFE_COPY &&
                !options.destinationTreeUri.isNullOrBlank()
            ) {
                splitVideoTmp = File.createTempFile("mc_motion_", ".mp4", stagingDir)
                splitVideoCleanTmp = File.createTempFile("mc_motion_clean_", ".mp4", stagingDir)
                if (ImageLosslessStripper.extractMotionPhotoVideo(stageInput, splitVideoTmp)) {
                    val vRes = VideoMetadataCleaner.clean(
                        inputFile = splitVideoTmp,
                        outputFile = splitVideoCleanTmp,
                        format = SupportedFormat.MP4,
                        hasSubtitles = false,
                        stripCoverArt = options.stripVideoCoverArt
                    )
                    if (vRes.success && splitVideoCleanTmp.exists() && splitVideoCleanTmp.length() > 0L) {
                        val base = item.name.substringBeforeLast('.')
                        val vidDesired = "${base}_motion.mp4"
                        val existing = (existingDestNames ?: safRepository.listChildNames(options.destinationTreeUri)) + reservedOutputNames
                        val uniqueVid = FormatUtils.resolveDuplicateName(vidDesired, existing)
                        reservedOutputNames.add(uniqueVid)
                        val created = safRepository.createFileAndCopy(
                            treeUriString = options.destinationTreeUri,
                            fileName = uniqueVid,
                            mimeType = "video/mp4",
                            sourceFile = splitVideoCleanTmp
                        )
                        if (created != null) {
                            extractedVideoUri = created.toString()
                            extraWarnings.add("Saved cleaned Motion Photo video as $uniqueVid.")
                        }
                    }
                }
            }

            val clean = runFormatCleaner(stageInput, stageOutput, format, beforeReport, options)
            val warnings = extraWarnings + clean.warnings

            if (!clean.succeeded) {
                val isUnsupported = clean.errorMessage?.contains("not supported", ignoreCase = true) == true ||
                    clean.errorMessage?.contains("BigTIFF", ignoreCase = true) == true
                return if (isUnsupported) {
                    skippedResult(item, startMs, clean.errorMessage ?: "Format cannot be cleaned safely.", format.displayName)
                } else {
                    failedResult(item, startMs, clean.errorMessage ?: "Metadata cleaning failed.", format.displayName)
                }
            }

            val shaAfter = if (options.includeIntegrityHashes) FormatUtils.sha256(stageOutput) else null
            val afterReport = inspector.inspectFile(stageOutput, item.name, format.primaryMimeType)
            val verification = verifyOutput(format, beforeReport, afterReport, stageOutput, options)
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
            val remainingReason = buildRemainingReason(format, remainingPrivacyFields, options)

            val commitResult = commitOutput(
                sourceItem = item,
                format = format,
                stagedOutput = stageOutput,
                options = options,
                reservedOutputNames = reservedOutputNames,
                batchIndex = batchIndex,
                batchTotal = batchTotal,
                existingDestNames = existingDestNames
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
                if (clean.trailingBytesStripped > 0L) {
                    append(" • Trimmed ${FormatUtils.formatFileSize(clean.trailingBytesStripped)} hidden trailer.")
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
                trailingBytesStripped = clean.trailingBytesStripped,
                sha256Before = shaBefore,
                sha256After = shaAfter,
                remainingReason = remainingReason,
                extractedVideoUri = extractedVideoUri
            )
        } catch (e: Exception) {
            SafeLog.e("Unexpected failure cleaning ${item.name}", e)
            return failedResult(item, startMs, e.message ?: "Unexpected error during cleaning.")
        } finally {
            stageInput.delete()
            stageOutput.delete()
            splitVideoTmp?.delete()
            splitVideoCleanTmp?.delete()
        }
    }

    private data class FormatCleanOutcome(
        val succeeded: Boolean,
        val warnings: List<String> = emptyList(),
        val errorMessage: String? = null,
        val trailingBytesStripped: Long = 0L
    )

    private fun runFormatCleaner(
        stageInput: File,
        stageOutput: File,
        format: SupportedFormat,
        beforeReport: MetadataReport,
        options: CleaningOptions
    ): FormatCleanOutcome {
        return when (format.mediaType) {
            MediaType.IMAGE -> {
                val warnings = mutableListOf<String>()
                // Capture artist/copyright before stripping when Photographer preset keeps them
                val keptArtist = if (options.keepArtistAndCopyright && format == SupportedFormat.JPEG) {
                    runCatching { ExifInterface(stageInput.absolutePath).getAttribute(ExifInterface.TAG_ARTIST) }.getOrNull()
                } else null
                val keptCopyright = if (options.keepArtistAndCopyright && format == SupportedFormat.JPEG) {
                    runCatching { ExifInterface(stageInput.absolutePath).getAttribute(ExifInterface.TAG_COPYRIGHT) }.getOrNull()
                } else null
                val originalDate = if (options.spoofMode == SpoofMode.ROUNDED_MONTH && format == SupportedFormat.JPEG) {
                    runCatching { ExifInterface(stageInput.absolutePath).getAttribute(ExifInterface.TAG_DATETIME_ORIGINAL) }.getOrNull()
                } else null

                val stripResult = when (format) {
                    SupportedFormat.HEIC, SupportedFormat.AVIF -> {
                        val isoRes = IsoBmffMetadataCleaner.clean(stageInput, stageOutput, options)
                        if (isoRes.success) isoRes else HeicMetadataCleaner.clean(stageInput, stageOutput, options)
                    }
                    else -> {
                        val orientation = if (options.keepOrientation && !options.bakeJpegOrientation && format == SupportedFormat.JPEG) {
                            inspector.readOrientation(stageInput)
                        } else null
                        ImageLosslessStripper.strip(stageInput, stageOutput, format, options, orientation)
                    }
                }
                warnings.addAll(stripResult.warnings)
                if (!stripResult.success) {
                    return FormatCleanOutcome(false, warnings, stripResult.errorMessage)
                }

                // Optional JPEG orientation pixel bake (Q98) to eliminate even the 26-byte Orientation APP1 tag
                if (options.bakeJpegOrientation && format == SupportedFormat.JPEG) {
                    val ori = inspector.readOrientation(stageInput)
                    if (ori != null && ori in 2..8) {
                        if (bakeJpegRotation(stageOutput, ori)) {
                            warnings.add("Baked rotation into pixels (JPEG Q98); orientation tag removed.")
                        }
                    }
                }

                // Apply Photographer kept tags or SpoofMode cleanly (JPEG only, zero GPS/serials)
                if (format == SupportedFormat.JPEG && (
                        !keptArtist.isNullOrBlank() || !keptCopyright.isNullOrBlank() || options.spoofMode != SpoofMode.NONE
                        )
                ) {
                    applyPostStripJpegTags(stageOutput, keptArtist, keptCopyright, options.spoofMode, originalDate, warnings)
                }

                FormatCleanOutcome(true, warnings, null, stripResult.trailingBytesStripped)
            }

            MediaType.VIDEO -> {
                val res = VideoMetadataCleaner.clean(
                    inputFile = stageInput,
                    outputFile = stageOutput,
                    format = format,
                    hasSubtitles = beforeReport.subtitleTrackCount > 0,
                    stripCoverArt = options.stripVideoCoverArt
                )
                FormatCleanOutcome(res.success, res.warnings, res.errorMessage)
            }

            MediaType.AUDIO -> {
                val res = AudioMetadataCleaner.clean(
                    inputFile = stageInput,
                    outputFile = stageOutput,
                    format = format
                )
                FormatCleanOutcome(res.success, res.warnings, res.errorMessage)
            }

            MediaType.DOCUMENT -> {
                val res = PdfMetadataCleaner.clean(stageInput, stageOutput)
                FormatCleanOutcome(res.success, res.warnings, res.errorMessage)
            }

            MediaType.UNSUPPORTED -> FormatCleanOutcome(false, errorMessage = "Unsupported format")
        }
    }

    private fun bakeJpegRotation(file: File, orientation: Int): Boolean {
        return try {
            val bitmap = BitmapFactory.decodeFile(file.absolutePath) ?: return false
            val matrix = Matrix().apply {
                when (orientation) {
                    ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> postScale(-1f, 1f)
                    ExifInterface.ORIENTATION_ROTATE_180 -> postRotate(180f)
                    ExifInterface.ORIENTATION_FLIP_VERTICAL -> postScale(1f, -1f)
                    ExifInterface.ORIENTATION_TRANSPOSE -> { postRotate(90f); postScale(-1f, 1f) }
                    ExifInterface.ORIENTATION_ROTATE_90 -> postRotate(90f)
                    ExifInterface.ORIENTATION_TRANSVERSE -> { postRotate(-90f); postScale(-1f, 1f) }
                    ExifInterface.ORIENTATION_ROTATE_270 -> postRotate(270f)
                    else -> { bitmap.recycle(); return false }
                }
            }
            val rotated = Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
            FileOutputStream(file).use { out ->
                rotated.compress(Bitmap.CompressFormat.JPEG, 98, out)
            }
            if (rotated != bitmap) rotated.recycle()
            bitmap.recycle()
            true
        } catch (_: Throwable) {
            false
        }
    }

    private fun applyPostStripJpegTags(
        file: File,
        keptArtist: String?,
        keptCopyright: String?,
        spoofMode: SpoofMode,
        originalDate: String?,
        warnings: MutableList<String>
    ) {
        try {
            val exif = ExifInterface(file.absolutePath)
            if (!keptArtist.isNullOrBlank()) exif.setAttribute(ExifInterface.TAG_ARTIST, keptArtist)
            if (!keptCopyright.isNullOrBlank()) exif.setAttribute(ExifInterface.TAG_COPYRIGHT, keptCopyright)
            when (spoofMode) {
                SpoofMode.NEUTRAL_DUMMY -> {
                    exif.setAttribute(ExifInterface.TAG_MAKE, "Generic")
                    exif.setAttribute(ExifInterface.TAG_MODEL, "Camera")
                    exif.setAttribute(ExifInterface.TAG_DATETIME_ORIGINAL, "2000:01:01 00:00:00")
                    warnings.add("Inserted neutral dummy camera & date tags.")
                }
                SpoofMode.ROUNDED_MONTH -> {
                    val ym = originalDate?.take(7)?.takeIf { Regex("\\d{4}:\\d{2}").matches(it) } ?: "2000:01"
                    exif.setAttribute(ExifInterface.TAG_DATETIME_ORIGINAL, "$ym:01 00:00:00")
                    warnings.add("Rounded timestamp to $ym:01 00:00:00.")
                }
                SpoofMode.NONE -> Unit
            }
            exif.saveAttributes()
        } catch (_: Exception) {
            // Never fail cleaning solely because optional post-strip tag writing failed
        }
    }

    private fun buildRemainingReason(
        format: SupportedFormat,
        remaining: List<MetadataField>,
        options: CleaningOptions
    ): String? {
        if (remaining.isEmpty()) return null
        return when {
            options.keepArtistAndCopyright && remaining.all { it.tag.contains("Artist", true) || it.tag.contains("Copyright", true) } ->
                "Kept intentionally by Photographer preset."
            options.spoofMode != SpoofMode.NONE ->
                "Neutral/rounded spoof tags inserted by your selected spoof mode."
            format == SupportedFormat.HEIC || format == SupportedFormat.AVIF ->
                "Container box uses an indirect/non-file-offset layout; residual tags could not be zeroed safely."
            format == SupportedFormat.PDF ->
                "Metadata may reside inside a compressed PDF object stream (/ObjStm)."
            else ->
                "Proprietary container tag kept to prevent corrupting playback or rendering."
        }
    }

    private data class VerificationOutcome(val passed: Boolean, val message: String)

    private fun verifyOutput(
        format: SupportedFormat,
        before: MetadataReport,
        after: MetadataReport,
        outputFile: File,
        options: CleaningOptions
    ): VerificationOutcome {
        if (!outputFile.exists() || outputFile.length() == 0L) {
            return VerificationOutcome(false, "Output file is empty.")
        }
        if (!after.isReadable) {
            return VerificationOutcome(false, after.errorMessage ?: "Output file could not be decoded.")
        }
        return when (format.mediaType) {
            MediaType.IMAGE -> {
                val orientationBaked = options.bakeJpegOrientation && format == SupportedFormat.JPEG
                if (!orientationBaked) {
                    if (before.width != null && after.width != null && before.width != after.width) {
                        return VerificationOutcome(false, "Image width changed (${before.width} -> ${after.width}).")
                    }
                    if (before.height != null && after.height != null && before.height != after.height) {
                        return VerificationOutcome(false, "Image height changed (${before.height} -> ${after.height}).")
                    }
                }
                VerificationOutcome(true, "Verified readable image (${after.width ?: "?"}×${after.height ?: "?"}).")
            }
            MediaType.VIDEO -> {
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
                VerificationOutcome(true, "$tracksMsg.")
            }
            MediaType.AUDIO -> {
                val durBefore = before.durationMs ?: 0L
                val durAfter = after.durationMs ?: 0L
                if (durBefore > 0 && durAfter > 0 && abs(durBefore - durAfter) > 1500L) {
                    return VerificationOutcome(false, "Audio duration shifted unexpectedly (${durBefore}ms -> ${durAfter}ms).")
                }
                VerificationOutcome(true, "Verified playable audio (${FormatUtils.formatDuration(durAfter)}).")
            }
            MediaType.DOCUMENT -> VerificationOutcome(true, "Verified intact PDF header and byte length.")
            MediaType.UNSUPPORTED -> VerificationOutcome(false, "Unsupported format.")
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
                !MetadataClassifier.isEncoderArtifactOnly(field) &&
                    MetadataClassifier.isEncoderArtifactOnly(afterField) -> true
                else -> false
            }
        }
    }

    private fun resolveTargetFileName(
        originalName: String,
        options: CleaningOptions,
        batchIndex: Int,
        batchTotal: Int
    ): String = if (options.anonymizeFilenames) {
        when (options.anonymizeStyle) {
            AnonymizeStyle.RANDOM_HEX -> FormatUtils.buildRandomHexFileName(originalName)
            AnonymizeStyle.SEQUENTIAL -> FormatUtils.buildAnonymousFileName(
                index = batchIndex,
                totalCount = batchTotal,
                originalName = originalName,
                prefix = options.anonymizePrefix
            )
        }
    } else {
        FormatUtils.buildCleanedFileName(originalName, options.filenameSuffix)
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
        batchTotal: Int,
        existingDestNames: Set<String>? = null
    ): CommitResult {
        return when (options.mode) {
            CleaningMode.SAFE_COPY -> {
                val destTree = options.destinationTreeUri
                    ?: return CommitResult(false, errorMessage = "No destination folder selected.")
                val desiredName = resolveTargetFileName(sourceItem.name, options, batchIndex, batchTotal)
                val baseNames = existingDestNames ?: safRepository.listChildNames(destTree)
                val existingNames = baseNames + reservedOutputNames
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
                val sourceUri = sourceItem.uriString.toUri()
                val backupFile = backupManager.createBackup(sourceUri, sourceItem.name)
                    ?: return CommitResult(false, errorMessage = "Could not create safety backup; original was left untouched.")
                try {
                    val written = context.contentResolver.openOutputStream(sourceUri, "wt")?.use { out ->
                        FileInputStream(stagedOutput).use { input ->
                            input.copyTo(out, 128 * 1024)
                        }
                    }
                    if (written == null || written != stagedOutput.length()) {
                        val restored = backupManager.restoreBackup(backupFile, sourceUri)
                        val note = if (restored) {
                            "Overwrite incomplete; original restored from backup."
                        } else {
                            "Overwrite incomplete and automatic restore failed. Backup kept at ${backupFile.name}."
                        }
                        return CommitResult(false, errorMessage = note)
                    }
                    val checkReport = inspector.inspectUri(sourceUri, sourceItem.name, written, format.primaryMimeType)
                    if (!checkReport.isReadable) {
                        val restored = backupManager.restoreBackup(backupFile, sourceUri)
                        val note = if (restored) {
                            "Post-write verification failed; original restored from backup."
                        } else {
                            "Post-write verification failed and automatic restore failed. Backup kept at ${backupFile.name}."
                        }
                        return CommitResult(false, errorMessage = note)
                    }
                    backupFile.delete()
                    CommitResult(
                        success = true,
                        outputUri = sourceItem.uriString,
                        outputFileName = sourceItem.name
                    )
                } catch (e: Exception) {
                    val restored = backupManager.restoreBackup(backupFile, sourceUri)
                    val prefix = if (restored) {
                        "Replace failed safely (backup restored)"
                    } else {
                        "Replace failed and automatic restore failed (backup kept at ${backupFile.name})"
                    }
                    CommitResult(
                        success = false,
                        errorMessage = "$prefix: ${e.message ?: "permission denied"}"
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
