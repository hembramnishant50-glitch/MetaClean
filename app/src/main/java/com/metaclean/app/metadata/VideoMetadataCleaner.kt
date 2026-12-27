package com.metaclean.app.metadata

import com.arthenica.ffmpegkit.FFmpegKit
import com.arthenica.ffmpegkit.ReturnCode
import com.metaclean.app.domain.SupportedFormat
import com.metaclean.app.utils.SafeLog
import java.io.File

data class VideoCleanResult(
    val success: Boolean,
    val warnings: List<String> = emptyList(),
    val errorMessage: String? = null
)

/**
 * Maximum anti-tracking lossless video cleaner powered by FFmpegKit stream-copy remuxing.
 *
 * - Strips container, global, stream, and chapter metadata (`-map_metadata -1`, `-map_chapters -1`)
 * - Drops opaque data/telemetry/GPS/gyro/timecode streams (`-dn`)
 * - Empties ISO BMFF handler names (`-empty_hdlr_name 1`) so even generic handler strings are stripped
 * - Explicitly blanks stealthy mobile, Apple QuickTime, Android, social, and AI provenance keys
 * - Never re-encodes video or audio streams — preserves quality, resolution, fps, sync, and duration
 */
object VideoMetadataCleaner {

    private val trackingMetadataKeys = listOf(
        "creation_time",
        "date",
        "location",
        "location-eng",
        "com.apple.quicktime.location.ISO6709",
        "com.apple.quicktime.make",
        "com.apple.quicktime.model",
        "com.apple.quicktime.software",
        "com.apple.quicktime.creationdate",
        "com.android.version",
        "com.android.manufacturer",
        "com.android.model",
        "com.android.capture.fps",
        "com.android.marketing_name",
        "aigc_info",
        "encoder",
        "comment",
        "description",
        "synopsis",
        "artist",
        "author",
        "album_artist",
        "copyright",
        "publisher",
        "title",
        "keywords",
        "show",
        "network",
        "episode_id",
        "purl"
    )

    fun clean(
        inputFile: File,
        outputFile: File,
        format: SupportedFormat,
        hasSubtitles: Boolean = false,
        stripCoverArt: Boolean = true
    ): VideoCleanResult {
        val warnings = mutableListOf<String>()

        // Primary pass: video + audio + subtitles + empty_hdlr_name + optional cover-art exclusion
        val primaryArgs = buildRemuxArgs(
            inputFile = inputFile,
            outputFile = outputFile,
            format = format,
            includeSubtitles = true,
            useEmptyHandlerName = true,
            stripCoverArt = stripCoverArt
        )
        val primarySession = try {
            FFmpegKit.executeWithArguments(primaryArgs)
        } catch (e: Throwable) {
            return VideoCleanResult(
                success = false,
                errorMessage = "FFmpeg engine unavailable on this device: ${e.message ?: "native load failure"}"
            )
        }

        if (ReturnCode.isSuccess(primarySession.returnCode) && outputFile.exists() && outputFile.length() > 0L) {
            return VideoCleanResult(success = true, warnings = warnings)
        }

        // Secondary fallback: retry without -empty_hdlr_name or negative attached_pic selector (for older muxers)
        outputFile.delete()
        val compatArgs = buildRemuxArgs(
            inputFile = inputFile,
            outputFile = outputFile,
            format = format,
            includeSubtitles = true,
            useEmptyHandlerName = false,
            stripCoverArt = false
        )
        val compatSession = try {
            FFmpegKit.executeWithArguments(compatArgs)
        } catch (e: Throwable) {
            return VideoCleanResult(false, errorMessage = "FFmpeg fallback failed: ${e.message}")
        }
        if (ReturnCode.isSuccess(compatSession.returnCode) && outputFile.exists() && outputFile.length() > 0L) {
            return VideoCleanResult(success = true, warnings = warnings)
        }

        // Tertiary fallback: drop incompatible subtitle streams while keeping video + audio lossless
        if (hasSubtitles || format in setOf(SupportedFormat.MOV, SupportedFormat.MP4, SupportedFormat.M4V, SupportedFormat.WEBM)) {
            outputFile.delete()
            SafeLog.w("Retrying ${format.displayName} remux without incompatible subtitle tracks.")
            val noSubArgs = buildRemuxArgs(
                inputFile = inputFile,
                outputFile = outputFile,
                format = format,
                includeSubtitles = false,
                useEmptyHandlerName = false
            )
            val noSubSession = try {
                FFmpegKit.executeWithArguments(noSubArgs)
            } catch (e: Throwable) {
                return VideoCleanResult(false, errorMessage = "FFmpeg fallback failed: ${e.message}")
            }
            if (ReturnCode.isSuccess(noSubSession.returnCode) && outputFile.exists() && outputFile.length() > 0L) {
                if (hasSubtitles) {
                    warnings.add("An incompatible subtitle stream could not be stream-copied cleanly and was skipped.")
                }
                return VideoCleanResult(success = true, warnings = warnings)
            }
            val tail = noSubSession.allLogsAsString?.takeLast(320)?.trim().orEmpty()
            return VideoCleanResult(
                success = false,
                errorMessage = "Stream-copy remux failed safely without altering the original. $tail".trim()
            )
        }

        val tail = compatSession.allLogsAsString?.takeLast(320)?.trim().orEmpty()
        return VideoCleanResult(
            success = false,
            errorMessage = "Stream-copy remux failed safely without altering the original. $tail".trim()
        )
    }

    internal fun buildRemuxArgs(
        inputFile: File,
        outputFile: File,
        format: SupportedFormat,
        includeSubtitles: Boolean,
        useEmptyHandlerName: Boolean = true,
        stripCoverArt: Boolean = true
    ): Array<String> {
        val args = mutableListOf(
            "-y",
            "-hide_banner",
            "-loglevel", "error",
            "-i", inputFile.absolutePath,
            "-map", "0:v?"
        )
        if (stripCoverArt) {
            // Drop embedded attached_pic thumbnail/cover-art streams which can carry EXIF/GPS
            args.addAll(listOf("-map", "-0:v:m:attached_pic?"))
        }
        args.addAll(listOf("-map", "0:a?"))
        if (includeSubtitles) {
            args.addAll(listOf("-map", "0:s?"))
        } else {
            args.add("-sn")
        }

        args.addAll(
            listOf(
                "-dn", // drop opaque data/GPS/gyro/timecode streams
                "-map_metadata", "-1",
                "-map_metadata:s", "-1",
                "-map_metadata:g", "-1",
                "-map_chapters", "-1",
                "-c", "copy",
                "-fflags", "+bitexact",
                "-flags:v", "+bitexact",
                "-flags:a", "+bitexact"
            )
        )

        // Explicitly clear known tracking keys (covers muxers that selectively retain specific keys)
        for (key in trackingMetadataKeys) {
            args.add("-metadata")
            args.add("$key=")
        }
        args.addAll(
            listOf(
                "-metadata:s:v", "creation_time=",
                "-metadata:s:a", "creation_time=",
                "-metadata:s:s", "creation_time=",
                "-metadata:s:v", "handler_name=",
                "-metadata:s:a", "handler_name=",
                "-metadata:s:s", "handler_name="
            )
        )

        when (format) {
            SupportedFormat.MP4, SupportedFormat.M4V, SupportedFormat.MOV -> {
                args.addAll(listOf("-movflags", "+faststart"))
                if (useEmptyHandlerName) {
                    args.addAll(listOf("-empty_hdlr_name", "1"))
                }
            }
            SupportedFormat.MKV -> {
                args.addAll(listOf("-reserve_index_space", "0"))
            }
            else -> Unit
        }

        args.add(outputFile.absolutePath)
        return args.toTypedArray()
    }
}
