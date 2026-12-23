package com.metaclean.app.metadata

import com.metaclean.app.domain.MetadataCategory
import com.metaclean.app.domain.MetadataField

object MetadataClassifier {

    private val structuralIgnoredTags = setOf(
        // JPEG structural
        "compression type", "data precision", "image height", "image width",
        "number of components", "component 1", "component 2", "component 3", "component 4",
        "number of tables", "file name", "file size", "file modified date",
        "detected file type name", "detected file type long name", "detected mime type",
        "expected file name extension", "exif image width", "exif image height",
        "image width", "image height", "bits per sample", "samples per pixel",
        "color space", "compression", "photometric interpretation", "orientation",
        "pixel x dimension", "pixel y dimension", "x resolution", "y resolution",
        "resolution unit", "rows per strip", "strip offsets", "strip byte counts",
        "tile width", "tile length", "planar configuration", "sample format",
        "ycbcr sub sampling", "ycbcr positioning", "interop index", "interop version",
        "exif version", "flashpix version", "scene type", "file source",
        "color type", "bit depth", "filter", "interlace", "compression method",
        "gamma", "srgb rendering intent", "pixels per unit x", "pixels per unit y",
        "unit specifier", "global palette size", "background color index",
        "pixel aspect ratio", "has global color table", "global color table sort flag",
        "bits per pixel", "transparent color index", "is lossless", "has alpha",
        "is animation", "image count", "frame delay", "disposal method",
        "has icc profile", "icc profile size", "major brand", "minor version",
        "compatible brands", "width", "height", "duration", "frame rate",
        "rotation", "rotation angle", "video frame rate", "media time scale",
        "preferred rate", "preferred volume", "matrix", "next track id",
        "chunk offset", "sample count", "horizontal resolution", "vertical resolution",
        "color representation", "has transparent color",
        // FFprobe container structural keys
        "major_brand", "minor_version", "compatible_brands", "duration",
        "nb_streams", "nb_programs", "format_name", "format_long_name",
        "start_time", "size", "bit_rate", "probe_score", "language"
    )

    private val locationKeywords = listOf(
        "gps", "latitude", "longitude", "altitude", "location", "geo",
        "com.apple.quicktime.location", "xyz", "city", "state", "country",
        "sub-location", "sublocation", "province", "place", "position"
    )

    private val cameraKeywords = listOf(
        "make", "model", "lens", "focal", "aperture", "f-number", "fnumber",
        "exposure", "shutter", "iso", "flash", "metering", "white balance",
        "scene capture", "gain control", "contrast", "saturation", "sharpness",
        "digital zoom", "brightness", "subject distance", "light source",
        "exif:make", "exif:model", "camera", "sensor", "maker note", "makernote",
        "sensitivity"
    )

    private val dateKeywords = listOf(
        "date", "time", "timestamp", "creation_time", "created", "modified",
        "digitized", "sub-sec", "subsec", "offset time", "timezone", "time zone",
        "year", "recording"
    )

    private val deviceKeywords = listOf(
        "serial", "body serial", "lens serial", "unique id", "image unique id",
        "device", "host computer", "android.version", "android.manufacturer",
        "android.model", "quicktime.make", "quicktime.model", "os version",
        "firmware", "owner name", "camera owner", "hardware", "phone", "product"
    )

    private val softwareKeywords = listOf(
        "software", "encoder", "writing", "handler_name", "handler", "creator tool",
        "creatortool", "processing software", "application", "generator",
        "producer", "tool", "photoshop", "lightroom", "gimp", "ffmpeg", "lavf",
        "lavc", "muxer", "muxingapp", "writingapp", "xmp toolkit", "history software",
        "editing", "library"
    )

    fun isStructuralOnly(source: String, tagName: String): Boolean {
        val src = source.lowercase()
        val tag = tagName.trim().lowercase()
        if (src in setOf("file", "file type", "jfif", "huffman", "png-ihdr", "png-srgb", "png-gama", "png-chrm", "png-phys", "gif header", "gif image", "gif control", "jpeg", "webp")) {
            // Keep explicit metadata tags inside those directories if any
            if (tag.contains("comment") || tag.contains("text") || tag.contains("copyright") ||
                tag.contains("author") || tag.contains("date") || tag.contains("software") ||
                tag.contains("gps") || tag.contains("location") || tag.contains("exif") || tag.contains("xmp")
            ) {
                return false
            }
            return true
        }
        if (tag in structuralIgnoredTags) return true
        if (tag.startsWith("unknown tag")) return true
        return false
    }

    fun classify(source: String, tagName: String, value: String): MetadataField {
        val combined = "$source $tagName".lowercase()
        val tagLower = tagName.lowercase()

        val category = when {
            source.lowercase().contains("gps") || locationKeywords.any { combined.contains(it) } ->
                MetadataCategory.LOCATION
            deviceKeywords.any { tagLower.contains(it) || combined.contains("android.") || combined.contains("serial") } ->
                MetadataCategory.DEVICE
            dateKeywords.any { tagLower.contains(it) } ->
                MetadataCategory.DATE_TIME
            softwareKeywords.any { tagLower.contains(it) } ->
                MetadataCategory.SOFTWARE
            cameraKeywords.any { tagLower.contains(it) || source.lowercase().contains("makernote") } ->
                MetadataCategory.CAMERA
            else -> MetadataCategory.OTHER
        }

        val sensitive = category == MetadataCategory.LOCATION ||
            category == MetadataCategory.DEVICE ||
            tagLower.contains("artist") ||
            tagLower.contains("author") ||
            tagLower.contains("owner") ||
            tagLower.contains("copyright") ||
            tagLower.contains("serial") ||
            tagLower.contains("thumbnail") ||
            tagLower.contains("unique id") ||
            tagLower.contains("comment") ||
            tagLower.contains("description") ||
            tagLower.contains("user comment") ||
            tagLower.contains("date/time original") ||
            tagLower.contains("creation_time")

        val sanitizedValue = value
            .replace(Regex("\\s+"), " ")
            .trim()
            .let { if (it.length > 220) it.take(217) + "…" else it }

        return MetadataField(
            source = source,
            tag = tagName,
            value = sanitizedValue,
            category = category,
            isSensitive = sensitive,
            isRemovable = true
        )
    }

    fun isEncoderArtifactOnly(field: MetadataField): Boolean {
        val tag = field.tag.lowercase()
        val valLower = field.value.trim().lowercase()
        if ((tag == "encoder" || tag == "muxingapp" || tag == "writingapp") &&
            (valLower.startsWith("lavf") || valLower.startsWith("lavc") || valLower.isBlank())
        ) {
            return true
        }
        // ISO BMFF (MP4/MOV/M4V) requires a track hdlr box; FFmpeg writes these exact generic defaults
        // when custom handler names are stripped. Custom vendor/device handler names are NOT ignored.
        if (tag == "handler_name" && valLower in setOf(
                "videohandler",
                "soundhandler",
                "subtitlehandler",
                ""
            )
        ) {
            return true
        }
        return false
    }
}
