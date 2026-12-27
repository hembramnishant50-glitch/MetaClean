package com.metaclean.app.metadata

import com.arthenica.ffmpegkit.FFmpegKit
import com.arthenica.ffmpegkit.ReturnCode
import com.metaclean.app.domain.SupportedFormat
import java.io.File

data class AudioCleanResult(
    val success: Boolean,
    val warnings: List<String> = emptyList(),
    val errorMessage: String? = null
)

/**
 * Lossless audio metadata scrubber powered by FFmpegKit stream copy.
 * Strips ID3v1/v2, Vorbis comments, iTunes atoms, GPS/location tags, chapters,
 * encoder tags, and embedded album/cover art (`-vn`).
 */
object AudioMetadataCleaner {

    private val audioTrackingKeys = listOf(
        "title", "artist", "album", "album_artist", "author", "composer",
        "comment", "description", "date", "creation_time", "genre",
        "copyright", "encoder", "publisher", "location", "location-eng",
        "com.apple.quicktime.location.ISO6709", "com.android.version",
        "com.android.model", "com.android.manufacturer", "track", "disc"
    )

    fun clean(
        inputFile: File,
        outputFile: File,
        format: SupportedFormat
    ): AudioCleanResult {
        val args = buildRemuxArgs(inputFile, outputFile, format)
        val session = try {
            FFmpegKit.executeWithArguments(args)
        } catch (e: Throwable) {
            return AudioCleanResult(
                success = false,
                errorMessage = "FFmpeg engine unavailable on this device: ${e.message ?: "native load failure"}"
            )
        }

        if (ReturnCode.isSuccess(session.returnCode) && outputFile.exists() && outputFile.length() > 0L) {
            return AudioCleanResult(success = true)
        }

        // Safe fallback without format-specific extras
        outputFile.delete()
        val fallbackArgs = buildFallbackArgs(inputFile, outputFile)
        val fallbackSession = try {
            FFmpegKit.executeWithArguments(fallbackArgs)
        } catch (e: Throwable) {
            return AudioCleanResult(false, errorMessage = "Audio fallback failed: ${e.message}")
        }
        return if (ReturnCode.isSuccess(fallbackSession.returnCode) && outputFile.exists() && outputFile.length() > 0L) {
            AudioCleanResult(success = true)
        } else {
            val tail = fallbackSession.allLogsAsString?.takeLast(280)?.trim().orEmpty()
            AudioCleanResult(
                success = false,
                errorMessage = "Audio metadata removal failed safely without altering the original. $tail".trim()
            )
        }
    }

    internal fun buildRemuxArgs(
        inputFile: File,
        outputFile: File,
        format: SupportedFormat
    ): Array<String> {
        val args = mutableListOf(
            "-y",
            "-hide_banner",
            "-loglevel", "error",
            "-i", inputFile.absolutePath,
            "-map", "0:a:0",
            "-vn",
            "-sn",
            "-dn",
            "-map_metadata", "-1",
            "-map_metadata:s", "-1",
            "-map_chapters", "-1",
            "-c:a", "copy",
            "-fflags", "+bitexact",
            "-flags:a", "+bitexact"
        )
        for (key in audioTrackingKeys) {
            args.add("-metadata")
            args.add("$key=")
        }
        when (format) {
            SupportedFormat.MP3 -> args.addAll(listOf("-id3v2_version", "0", "-write_id3v1", "0"))
            SupportedFormat.M4A -> args.addAll(listOf("-movflags", "+faststart"))
            else -> Unit
        }
        args.add(outputFile.absolutePath)
        return args.toTypedArray()
    }

    private fun buildFallbackArgs(inputFile: File, outputFile: File): Array<String> = arrayOf(
        "-y", "-hide_banner", "-loglevel", "error",
        "-i", inputFile.absolutePath,
        "-map", "0:a:0", "-vn", "-dn",
        "-map_metadata", "-1",
        "-map_chapters", "-1",
        "-c:a", "copy",
        outputFile.absolutePath
    )
}
