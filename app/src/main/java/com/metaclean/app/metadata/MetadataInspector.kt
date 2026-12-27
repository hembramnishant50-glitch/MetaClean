package com.metaclean.app.metadata

import android.content.Context
import android.graphics.BitmapFactory
import android.media.MediaMetadataRetriever
import android.net.Uri
import androidx.exifinterface.media.ExifInterface
import com.arthenica.ffmpegkit.FFprobeKit
import com.drew.imaging.ImageMetadataReader
import com.drew.metadata.exif.ExifIFD0Directory
import com.drew.metadata.exif.GpsDirectory
import com.metaclean.app.domain.MediaType
import com.metaclean.app.domain.MetadataCategory
import com.metaclean.app.domain.MetadataField
import com.metaclean.app.domain.MetadataReport
import com.metaclean.app.domain.QuickRiskBadge
import com.metaclean.app.domain.SupportedFormat
import com.metaclean.app.utils.FormatUtils
import com.metaclean.app.utils.SafeLog
import org.json.JSONObject
import java.io.File
import java.io.FileInputStream

/**
 * Inspects images and videos locally without altering them.
 * Uses metadata-extractor + ExifInterface for images and FFprobeKit + MediaMetadataRetriever for videos.
 */
class MetadataInspector(private val context: Context) {

    fun inspectUri(uri: Uri, fileName: String, fileSizeBytes: Long, mimeType: String?): MetadataReport {
        val header = readHeader(uri, 64)
        val format = SupportedFormat.detectFromHeader(header, fileName, mimeType)
            ?: return MetadataReport(
                fileName = fileName,
                fileSizeBytes = fileSizeBytes,
                detectedFormat = null,
                fields = emptyList(),
                warnings = listOf("Unsupported or unrecognized file format."),
                isReadable = false,
                errorMessage = "Unsupported file format"
            )

        // Deep-scan image streams too when previewing SAF URIs (stages small images only <= 30 MB)
        if (format.mediaType == MediaType.IMAGE && fileSizeBytes in 1L..(30L * 1024L * 1024L)) {
            var tempFile: File? = null
            try {
                val ext = format.extensions.first()
                tempFile = File.createTempFile("mc_prev_", ".$ext", context.cacheDir)
                context.contentResolver.openInputStream(uri)?.use { input ->
                    tempFile.outputStream().use { output -> input.copyTo(output, 64 * 1024) }
                }
                return inspectImageFile(tempFile, fileName, format)
            } catch (_: Exception) {
                // Fall back to streaming inspection below
            } finally {
                tempFile?.delete()
            }
        }

        return when (format.mediaType) {
            MediaType.IMAGE -> inspectImageUri(uri, fileName, fileSizeBytes, format)
            MediaType.VIDEO, MediaType.AUDIO -> inspectVideoUri(uri, fileName, fileSizeBytes, format)
            MediaType.DOCUMENT -> inspectPdfUri(uri, fileName, fileSizeBytes, format)
            MediaType.UNSUPPORTED -> MetadataReport(
                fileName = fileName,
                fileSizeBytes = fileSizeBytes,
                detectedFormat = null,
                fields = emptyList(),
                isReadable = false,
                errorMessage = "Unsupported file format"
            )
        }
    }

    /** Lightweight risk scan for Media Browser thumbnail badges. */
    fun quickScanRisk(uri: Uri, fileName: String, fileSizeBytes: Long, mimeType: String?): QuickRiskBadge {
        return try {
            val report = inspectUri(uri, fileName, fileSizeBytes, mimeType)
            val pills = buildList {
                if (report.hasLocationData) add("GPS")
                if (report.threatTags.any { it.contains("C2PA", ignoreCase = true) || it.contains("AI", ignoreCase = true) }) add("C2PA")
                if (report.hasHiddenTrailer) add("TRAILER")
                if (report.threatTags.any { it.contains("Serial", ignoreCase = true) }) add("ID")
            }.take(2)
            QuickRiskBadge(
                score = report.riskScore,
                level = report.riskLevel,
                pills = pills
            )
        } catch (_: Exception) {
            QuickRiskBadge(0, com.metaclean.app.domain.RiskLevel.CLEAN, emptyList())
        }
    }

    fun inspectFile(file: File, fileName: String = file.name, mimeType: String? = null): MetadataReport {
        if (!file.exists() || !file.isFile) {
            return MetadataReport(
                fileName = fileName,
                fileSizeBytes = 0L,
                detectedFormat = null,
                fields = emptyList(),
                isReadable = false,
                errorMessage = "File does not exist"
            )
        }
        val header = readHeaderFromFile(file, 64)
        val format = SupportedFormat.detectFromHeader(header, fileName, mimeType)
            ?: return MetadataReport(
                fileName = fileName,
                fileSizeBytes = file.length(),
                detectedFormat = null,
                fields = emptyList(),
                warnings = listOf("Unsupported or unrecognized file format."),
                isReadable = false,
                errorMessage = "Unsupported file format"
            )

        return when (format.mediaType) {
            MediaType.IMAGE -> inspectImageFile(file, fileName, format)
            MediaType.VIDEO, MediaType.AUDIO -> inspectVideoFile(file, fileName, format)
            MediaType.DOCUMENT -> inspectPdfFile(file, fileName, format)
            MediaType.UNSUPPORTED -> MetadataReport(
                fileName = fileName,
                fileSizeBytes = file.length(),
                detectedFormat = null,
                fields = emptyList(),
                isReadable = false,
                errorMessage = "Unsupported file format"
            )
        }
    }

    private fun inspectPdfUri(
        uri: Uri,
        fileName: String,
        fileSizeBytes: Long,
        format: SupportedFormat
    ): MetadataReport {
        if (fileSizeBytes > 40L * 1024L * 1024L) {
            return MetadataReport(
                fileName = fileName,
                fileSizeBytes = fileSizeBytes,
                detectedFormat = format,
                fields = emptyList(),
                warnings = listOf("PDF larger than 40 MB skipped for preview."),
                isReadable = true
            )
        }
        var tempFile: File? = null
        return try {
            tempFile = File.createTempFile("mc_pdf_", ".pdf", context.cacheDir)
            context.contentResolver.openInputStream(uri)?.use { input ->
                tempFile.outputStream().use { output -> input.copyTo(output, 64 * 1024) }
            } ?: return MetadataReport(fileName, fileSizeBytes, format, emptyList(), isReadable = false, errorMessage = "Unable to open PDF")
            inspectPdfFile(tempFile, fileName, format)
        } catch (e: Exception) {
            MetadataReport(fileName, fileSizeBytes, format, emptyList(), isReadable = false, errorMessage = e.message)
        } finally {
            tempFile?.delete()
        }
    }

    private fun inspectPdfFile(file: File, fileName: String, format: SupportedFormat): MetadataReport {
        val (fields, warnings) = PdfMetadataCleaner.inspect(file)
        val risk = PrivacyRiskAnalyzer.analyze(fields, hasHiddenTrailer = false)
        val valid = try {
            FileInputStream(file).use { input ->
                val hdr = ByteArray(5)
                input.read(hdr) == 5 && String(hdr, Charsets.US_ASCII) == "%PDF-"
            }
        } catch (_: Exception) {
            false
        }
        return MetadataReport(
            fileName = fileName,
            fileSizeBytes = file.length(),
            detectedFormat = format,
            fields = fields,
            warnings = warnings,
            isReadable = valid,
            errorMessage = if (!valid) "Invalid PDF signature" else null,
            riskScore = risk.score,
            riskLevel = risk.level,
            threatTags = risk.threatTags
        )
    }

    private fun inspectImageUri(
        uri: Uri,
        fileName: String,
        fileSizeBytes: Long,
        format: SupportedFormat
    ): MetadataReport {
        val fields = LinkedHashMap<String, MetadataField>()
        val warnings = mutableListOf<String>()
        var width: Int? = null
        var height: Int? = null

        // Check bounds first
        try {
            val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, opts)
            }
            if (opts.outWidth > 0 && opts.outHeight > 0) {
                width = opts.outWidth
                height = opts.outHeight
            }
        } catch (e: Exception) {
            SafeLog.w("Failed decoding bounds for $fileName", e)
        }

        // Primary inspection: metadata-extractor
        try {
            context.contentResolver.openInputStream(uri)?.use { stream ->
                extractImageMetadataFromStream(stream, fields)
            }
        } catch (e: Exception) {
            warnings.add("metadata-extractor reported: ${e.message ?: "unreadable metadata"}")
        }

        // Secondary inspection: ExifInterface (catches GPS & XMP nuances on Android)
        try {
            context.contentResolver.openInputStream(uri)?.use { stream ->
                extractExifInterfaceFields(stream, fields)
            }
        } catch (_: Exception) {
            // ExifInterface may reject PNG/GIF/TIFF on older devices — metadata-extractor already covers them
        }

        if (format == SupportedFormat.HEIC) {
            warnings.add("HEIC metadata removal depends on platform container support; residual tags are always verified and reported.")
        }

        val risk = PrivacyRiskAnalyzer.analyze(fields.values.toList(), hasHiddenTrailer = false)
        val gpsCoord = fields.values.firstOrNull { it.category == MetadataCategory.LOCATION && it.tag.contains("Coord", true) }?.value
        val hasTz = fields.values.any { it.tag.contains("offset", true) || it.tag.contains("timezone", true) || it.tag.contains("time zone", true) }
        return MetadataReport(
            fileName = fileName,
            fileSizeBytes = fileSizeBytes,
            detectedFormat = format,
            fields = fields.values.toList(),
            warnings = warnings,
            width = width,
            height = height,
            isReadable = true,
            riskScore = risk.score,
            riskLevel = risk.level,
            threatTags = risk.threatTags,
            hasHiddenTrailer = false,
            gpsPrecision = gpsCoord?.let { FormatUtils.estimateGpsPrecision(it) },
            hasTimezoneLeak = hasTz
        )
    }

    fun inspectImageFile(file: File, fileName: String, format: SupportedFormat): MetadataReport {
        val fields = LinkedHashMap<String, MetadataField>()
        val warnings = mutableListOf<String>()
        var width: Int? = null
        var height: Int? = null

        val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(file.absolutePath, opts)
        if (opts.outWidth > 0 && opts.outHeight > 0) {
            width = opts.outWidth
            height = opts.outHeight
        }

        var readable = (width != null && height != null)

        try {
            FileInputStream(file).use { stream ->
                extractImageMetadataFromStream(stream, fields)
            }
            readable = true
        } catch (e: Exception) {
            warnings.add("Metadata read error: ${e.message ?: "corrupted or unsupported"}")
        }

        try {
            FileInputStream(file).use { stream ->
                extractExifInterfaceFields(stream, fields)
            }
        } catch (_: Exception) {
            // Ignore when format not supported by ExifInterface
        }

        val deepScan = DeepTrailerScanner.scan(file, format)
        for (f in deepScan.fields) {
            fields.putIfAbsent(f.uniqueKey, f)
        }
        val risk = PrivacyRiskAnalyzer.analyze(fields.values.toList(), hasHiddenTrailer = deepScan.hasHiddenTrailer)
        val gpsCoord = fields.values.firstOrNull { it.category == MetadataCategory.LOCATION && it.tag.contains("Coord", true) }?.value
        val hasTz = fields.values.any { it.tag.contains("offset", true) || it.tag.contains("timezone", true) || it.tag.contains("time zone", true) }

        return MetadataReport(
            fileName = fileName,
            fileSizeBytes = file.length(),
            detectedFormat = format,
            fields = fields.values.toList(),
            warnings = warnings,
            width = width,
            height = height,
            isReadable = readable,
            riskScore = risk.score,
            riskLevel = risk.level,
            threatTags = risk.threatTags,
            hasHiddenTrailer = deepScan.hasHiddenTrailer,
            gpsPrecision = gpsCoord?.let { FormatUtils.estimateGpsPrecision(it) },
            hasTimezoneLeak = hasTz
        )
    }

    private fun extractImageMetadataFromStream(
        stream: java.io.InputStream,
        out: LinkedHashMap<String, MetadataField>
    ) {
        val metadata = ImageMetadataReader.readMetadata(stream)
        for (dir in metadata.directories) {
            val dirName = dir.name ?: "Metadata"
            if (dir is GpsDirectory) {
                val geo = dir.geoLocation
                if (geo != null && !geo.isZero) {
                    val f = MetadataField(
                        source = "GPS",
                        tag = "Coordinates",
                        value = "%.6f, %.6f".format(geo.latitude, geo.longitude),
                        category = MetadataCategory.LOCATION,
                        isSensitive = true
                    )
                    out[f.uniqueKey] = f
                }
            }
            for (tag in dir.tags) {
                val tagName = tag.tagName ?: continue
                val desc = tag.description?.trim().orEmpty()
                if (desc.isEmpty()) continue
                if (MetadataClassifier.isStructuralOnly(dirName, tagName)) continue

                val field = MetadataClassifier.classify(dirName, tagName, desc)
                out.putIfAbsent(field.uniqueKey, field)
            }
            if (dir is ExifIFD0Directory && dir.containsTag(ExifIFD0Directory.TAG_MODEL)) {
                val model = dir.getString(ExifIFD0Directory.TAG_MODEL)
                if (!model.isNullOrBlank()) {
                    val f = MetadataField("Exif IFD0", "Model", model, MetadataCategory.CAMERA, isSensitive = false)
                    out[f.uniqueKey] = f
                }
            }
        }
        // Check embedded thumbnail presence via metadata-extractor directories
        if (metadata.directories.any { it.name.contains("Thumbnail", ignoreCase = true) }) {
            val f = MetadataField(
                source = "EXIF",
                tag = "Embedded Thumbnail",
                value = "Present",
                category = MetadataCategory.OTHER,
                isSensitive = true
            )
            out.putIfAbsent(f.uniqueKey, f)
        }
    }

    private fun extractExifInterfaceFields(
        stream: java.io.InputStream,
        out: LinkedHashMap<String, MetadataField>
    ) {
        val exif = ExifInterface(stream)
        val latLong = exif.latLong
        if (latLong != null) {
            val f = MetadataField(
                source = "GPS",
                tag = "Coordinates",
                value = "%.6f, %.6f".format(latLong[0], latLong[1]),
                category = MetadataCategory.LOCATION,
                isSensitive = true
            )
            out[f.uniqueKey] = f
        }
        if (exif.hasThumbnail()) {
            val f = MetadataField(
                source = "EXIF",
                tag = "Embedded Thumbnail",
                value = "Present",
                category = MetadataCategory.OTHER,
                isSensitive = true
            )
            out[f.uniqueKey] = f
        }
        val tagChecks = listOf(
            ExifInterface.TAG_MAKE to "Make",
            ExifInterface.TAG_MODEL to "Model",
            ExifInterface.TAG_SOFTWARE to "Software",
            ExifInterface.TAG_DATETIME to "Date/Time",
            ExifInterface.TAG_DATETIME_ORIGINAL to "Date/Time Original",
            ExifInterface.TAG_DATETIME_DIGITIZED to "Date/Time Digitized",
            ExifInterface.TAG_ARTIST to "Artist",
            ExifInterface.TAG_COPYRIGHT to "Copyright",
            ExifInterface.TAG_IMAGE_DESCRIPTION to "Image Description",
            ExifInterface.TAG_USER_COMMENT to "User Comment",
            ExifInterface.TAG_BODY_SERIAL_NUMBER to "Body Serial Number",
            ExifInterface.TAG_LENS_MAKE to "Lens Make",
            ExifInterface.TAG_LENS_MODEL to "Lens Model",
            ExifInterface.TAG_LENS_SERIAL_NUMBER to "Lens Serial Number",
            ExifInterface.TAG_CAMERA_OWNER_NAME to "Camera Owner Name",
            ExifInterface.TAG_IMAGE_UNIQUE_ID to "Image Unique ID",
            ExifInterface.TAG_XMP to "XMP Packet"
        )
        for ((tag, label) in tagChecks) {
            val value = exif.getAttribute(tag)
            if (!value.isNullOrBlank()) {
                val displayVal = if (tag == ExifInterface.TAG_XMP) "Embedded XML (${value.length} bytes)" else value
                val field = MetadataClassifier.classify("ExifInterface", label, displayVal)
                // Avoid duplicate if metadata-extractor already captured the exact same logical tag
                if (out.values.none { it.tag.equals(label, ignoreCase = true) }) {
                    out[field.uniqueKey] = field
                }
            }
        }
    }

    private fun inspectVideoUri(
        uri: Uri,
        fileName: String,
        fileSizeBytes: Long,
        format: SupportedFormat
    ): MetadataReport {
        // Stage to temp file briefly only if needed for FFprobe (SAF URIs can't be passed directly without FD protocol)
        var tempFile: File? = null
        return try {
            val ext = fileName.substringAfterLast('.', format.extensions.first())
            tempFile = File.createTempFile("inspect_", ".$ext", context.cacheDir)
            context.contentResolver.openInputStream(uri)?.use { input ->
                tempFile.outputStream().use { output ->
                    input.copyTo(output, 128 * 1024)
                }
            } ?: return MetadataReport(
                fileName = fileName,
                fileSizeBytes = fileSizeBytes,
                detectedFormat = format,
                fields = emptyList(),
                isReadable = false,
                errorMessage = "Unable to open video stream"
            )
            inspectVideoFile(tempFile, fileName, format)
        } catch (e: Exception) {
            // Fallback to lightweight MediaMetadataRetriever on URI
            inspectVideoWithRetriever(uri, fileName, fileSizeBytes, format, e.message)
        } finally {
            tempFile?.delete()
        }
    }

    fun inspectVideoFile(file: File, fileName: String, format: SupportedFormat): MetadataReport {
        val fields = LinkedHashMap<String, MetadataField>()
        val warnings = mutableListOf<String>()
        var width: Int? = null
        var height: Int? = null
        var durationMs: Long? = null
        var videoCodec: String? = null
        var audioTracks = 0
        var subtitleTracks = 0
        var readable = false

        try {
            val session = FFprobeKit.executeWithArguments(
                arrayOf(
                    "-v", "quiet",
                    "-print_format", "json",
                    "-show_format",
                    "-show_streams",
                    "-show_chapters",
                    file.absolutePath
                )
            )
            val output = session.output
            if (session.returnCode.isValueSuccess && !output.isNullOrBlank()) {
                val json = JSONObject(output)
                val fmt = json.optJSONObject("format")
                if (fmt != null) {
                    readable = true
                    val durSec = fmt.optString("duration").toDoubleOrNull()
                    if (durSec != null && durSec >= 0) {
                        durationMs = (durSec * 1000.0).toLong()
                    }
                    val tags = fmt.optJSONObject("tags")
                    if (tags != null) {
                        extractJsonTags("Container", tags, fields)
                    }
                }
                val streams = json.optJSONArray("streams")
                if (streams != null) {
                    for (i in 0 until streams.length()) {
                        val s = streams.optJSONObject(i) ?: continue
                        val codecType = s.optString("codec_type")
                        when (codecType) {
                            "video" -> {
                                if (videoCodec == null) {
                                    videoCodec = s.optString("codec_name").ifBlank { null }
                                    val w = s.optInt("width", 0)
                                    val h = s.optInt("height", 0)
                                    if (w > 0 && h > 0) {
                                        width = w
                                        height = h
                                    }
                                }
                            }
                            "audio" -> audioTracks++
                            "subtitle" -> subtitleTracks++
                        }
                        val tags = s.optJSONObject("tags")
                        if (tags != null) {
                            extractJsonTags("Stream #$i ($codecType)", tags, fields)
                        }
                    }
                }
                val chapters = json.optJSONArray("chapters")
                if (chapters != null && chapters.length() > 0) {
                    val f = MetadataField(
                        source = "Container",
                        tag = "Chapters",
                        value = "${chapters.length()} embedded chapter(s)",
                        category = MetadataCategory.OTHER,
                        isSensitive = false
                    )
                    fields[f.uniqueKey] = f
                }
            } else {
                warnings.add("FFprobe could not inspect video streams cleanly.")
            }
        } catch (e: Throwable) {
            SafeLog.w("FFprobe failed for $fileName", e)
            warnings.add("FFprobe unavailable: ${e.message ?: "unknown error"}")
        }

        if (!readable) {
            // Secondary fallback via Android MediaMetadataRetriever
            val retriever = MediaMetadataRetriever()
            try {
                retriever.setDataSource(file.absolutePath)
                readable = true
                durationMs = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull()
                width = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_WIDTH)?.toIntOrNull()
                height = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_HEIGHT)?.toIntOrNull()
                extractRetrieverTags(retriever, fields)
            } catch (e: Exception) {
                warnings.add("MediaMetadataRetriever failed: ${e.message ?: "corrupted video"}")
            } finally {
                try { retriever.release() } catch (_: Exception) {}
            }
        }

        val deepScan = DeepTrailerScanner.scan(file, format)
        for (f in deepScan.fields) {
            fields.putIfAbsent(f.uniqueKey, f)
        }
        val risk = PrivacyRiskAnalyzer.analyze(fields.values.toList(), hasHiddenTrailer = deepScan.hasHiddenTrailer)
        val gpsCoord = fields.values.firstOrNull { it.category == MetadataCategory.LOCATION }?.value
        val hasTz = fields.values.any { it.tag.contains("offset", true) || it.tag.contains("timezone", true) }

        return MetadataReport(
            fileName = fileName,
            fileSizeBytes = file.length(),
            detectedFormat = format,
            fields = fields.values.toList(),
            warnings = warnings,
            width = width,
            height = height,
            durationMs = durationMs,
            videoCodec = videoCodec,
            audioTrackCount = audioTracks,
            subtitleTrackCount = subtitleTracks,
            isReadable = readable,
            errorMessage = if (!readable) "Video file appears corrupted or unsupported" else null,
            riskScore = risk.score,
            riskLevel = risk.level,
            threatTags = risk.threatTags,
            hasHiddenTrailer = deepScan.hasHiddenTrailer,
            gpsPrecision = gpsCoord?.let { FormatUtils.estimateGpsPrecision(it) },
            hasTimezoneLeak = hasTz
        )
    }

    private fun inspectVideoWithRetriever(
        uri: Uri,
        fileName: String,
        fileSizeBytes: Long,
        format: SupportedFormat,
        priorError: String?
    ): MetadataReport {
        val fields = LinkedHashMap<String, MetadataField>()
        val warnings = mutableListOf<String>()
        if (!priorError.isNullOrBlank()) warnings.add(priorError)
        var readable = false
        var durationMs: Long? = null
        var width: Int? = null
        var height: Int? = null

        val retriever = MediaMetadataRetriever()
        try {
            retriever.setDataSource(context, uri)
            readable = true
            durationMs = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull()
            width = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_WIDTH)?.toIntOrNull()
            height = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_HEIGHT)?.toIntOrNull()
            extractRetrieverTags(retriever, fields)
        } catch (e: Exception) {
            warnings.add(e.message ?: "Unable to inspect video")
        } finally {
            try { retriever.release() } catch (_: Exception) {}
        }

        val risk = PrivacyRiskAnalyzer.analyze(fields.values.toList(), hasHiddenTrailer = false)
        return MetadataReport(
            fileName = fileName,
            fileSizeBytes = fileSizeBytes,
            detectedFormat = format,
            fields = fields.values.toList(),
            warnings = warnings,
            width = width,
            height = height,
            durationMs = durationMs,
            isReadable = readable,
            riskScore = risk.score,
            riskLevel = risk.level,
            threatTags = risk.threatTags,
            hasHiddenTrailer = false
        )
    }

    private fun extractJsonTags(
        source: String,
        tags: JSONObject,
        out: LinkedHashMap<String, MetadataField>
    ) {
        val keys = tags.keys()
        while (keys.hasNext()) {
            val key = keys.next()
            val value = tags.optString(key).trim()
            if (value.isEmpty()) continue
            if (MetadataClassifier.isStructuralOnly(source, key)) continue
            val field = MetadataClassifier.classify(source, key, value)
            out[field.uniqueKey] = field
        }
    }

    private fun extractRetrieverTags(
        retriever: MediaMetadataRetriever,
        out: LinkedHashMap<String, MetadataField>
    ) {
        val mapping = listOf(
            MediaMetadataRetriever.METADATA_KEY_LOCATION to "Location",
            MediaMetadataRetriever.METADATA_KEY_DATE to "Recording Date",
            MediaMetadataRetriever.METADATA_KEY_TITLE to "Title",
            MediaMetadataRetriever.METADATA_KEY_ARTIST to "Artist",
            MediaMetadataRetriever.METADATA_KEY_AUTHOR to "Author",
            MediaMetadataRetriever.METADATA_KEY_ALBUM to "Album",
            MediaMetadataRetriever.METADATA_KEY_WRITER to "Writer",
            MediaMetadataRetriever.METADATA_KEY_COMPOSER to "Composer",
            MediaMetadataRetriever.METADATA_KEY_GENRE to "Genre"
        )
        for ((key, label) in mapping) {
            val v = retriever.extractMetadata(key)
            if (!v.isNullOrBlank()) {
                val f = MetadataClassifier.classify("Container", label, v)
                out.putIfAbsent(f.uniqueKey, f)
            }
        }
    }

    fun readOrientation(file: File): Int? {
        return try {
            val exif = ExifInterface(file.absolutePath)
            val ori = exif.getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)
            if (ori in 2..8) ori else null
        } catch (_: Exception) {
            null
        }
    }

    private fun readHeader(uri: Uri, maxBytes: Int): ByteArray {
        return try {
            context.contentResolver.openInputStream(uri)?.use { input ->
                val buf = ByteArray(maxBytes)
                val read = input.read(buf)
                if (read > 0) buf.copyOf(read) else ByteArray(0)
            } ?: ByteArray(0)
        } catch (_: Exception) {
            ByteArray(0)
        }
    }

    private fun readHeaderFromFile(file: File, maxBytes: Int): ByteArray {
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
}
