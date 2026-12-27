package com.metaclean.app.domain

enum class MediaType {
    IMAGE,
    VIDEO,
    AUDIO,
    DOCUMENT,
    UNSUPPORTED
}

enum class SupportedFormat(
    val displayName: String,
    val mediaType: MediaType,
    val extensions: Set<String>,
    val primaryMimeType: String,
    val supportsLosslessStrip: Boolean,
    val safetyNote: String
) {
    JPEG(
        displayName = "JPG",
        mediaType = MediaType.IMAGE,
        extensions = setOf("jpg", "jpeg", "jpe", "jfif"),
        primaryMimeType = "image/jpeg",
        supportsLosslessStrip = true,
        safetyNote = "Lossless APP/COM segment stripping without recompression."
    ),
    PNG(
        displayName = "PNG",
        mediaType = MediaType.IMAGE,
        extensions = setOf("png"),
        primaryMimeType = "image/png",
        supportsLosslessStrip = true,
        safetyNote = "Lossless chunk stripping (eXIf, tEXt, iTXt, zTXt, tIME, caBX); preserves IDAT & APNG."
    ),
    WEBP(
        displayName = "WebP",
        mediaType = MediaType.IMAGE,
        extensions = setOf("webp"),
        primaryMimeType = "image/webp",
        supportsLosslessStrip = true,
        safetyNote = "Lossless RIFF EXIF/XMP chunk stripping; preserves animation & alpha."
    ),
    HEIC(
        displayName = "HEIC",
        mediaType = MediaType.IMAGE,
        extensions = setOf("heic", "heif"),
        primaryMimeType = "image/heic",
        supportsLosslessStrip = true,
        safetyNote = "ISOBMFF box-level EXIF/XMP/C2PA scrubbing with ExifInterface fallback; any residual boxes are honestly reported."
    ),
    AVIF(
        displayName = "AVIF",
        mediaType = MediaType.IMAGE,
        extensions = setOf("avif"),
        primaryMimeType = "image/avif",
        supportsLosslessStrip = true,
        safetyNote = "ISOBMFF box-level EXIF/XMP/C2PA scrubbing without re-encoding pixels."
    ),
    TIFF(
        displayName = "TIFF",
        mediaType = MediaType.IMAGE,
        extensions = setOf("tif", "tiff"),
        primaryMimeType = "image/tiff",
        supportsLosslessStrip = true,
        safetyNote = "Safe IFD tag scrubbing when layout is standard; complex tiled/BigTIFF files are skipped safely."
    ),
    GIF(
        displayName = "GIF",
        mediaType = MediaType.IMAGE,
        extensions = setOf("gif"),
        primaryMimeType = "image/gif",
        supportsLosslessStrip = true,
        safetyNote = "Lossless removal of comment & XMP/non-looping app extensions; preserves animation."
    ),
    MP4(
        displayName = "MP4",
        mediaType = MediaType.VIDEO,
        extensions = setOf("mp4"),
        primaryMimeType = "video/mp4",
        supportsLosslessStrip = true,
        safetyNote = "Lossless FFmpeg stream-copy remux removing container, stream, cover-art, and chapter metadata."
    ),
    MOV(
        displayName = "MOV",
        mediaType = MediaType.VIDEO,
        extensions = setOf("mov", "qt"),
        primaryMimeType = "video/quicktime",
        supportsLosslessStrip = true,
        safetyNote = "Lossless FFmpeg stream-copy remux; drops proprietary timecode/metadata tracks when needed."
    ),
    MKV(
        displayName = "MKV",
        mediaType = MediaType.VIDEO,
        extensions = setOf("mkv"),
        primaryMimeType = "video/x-matroska",
        supportsLosslessStrip = true,
        safetyNote = "Lossless FFmpeg Matroska remux stripping tags, attachments, cover art, and chapters."
    ),
    AVI(
        displayName = "AVI",
        mediaType = MediaType.VIDEO,
        extensions = setOf("avi"),
        primaryMimeType = "video/x-msvideo",
        supportsLosslessStrip = true,
        safetyNote = "Lossless FFmpeg stream-copy remux removing INFO/LIST metadata chunks."
    ),
    WEBM(
        displayName = "WebM",
        mediaType = MediaType.VIDEO,
        extensions = setOf("webm"),
        primaryMimeType = "video/webm",
        supportsLosslessStrip = true,
        safetyNote = "Lossless FFmpeg WebM remux stripping container and track tags."
    ),
    THREE_GP(
        displayName = "3GP",
        mediaType = MediaType.VIDEO,
        extensions = setOf("3gp", "3gpp", "3g2"),
        primaryMimeType = "video/3gpp",
        supportsLosslessStrip = true,
        safetyNote = "Lossless FFmpeg stream-copy remux stripping 3GPP location and device atoms."
    ),
    M4V(
        displayName = "M4V",
        mediaType = MediaType.VIDEO,
        extensions = setOf("m4v"),
        primaryMimeType = "video/x-m4v",
        supportsLosslessStrip = true,
        safetyNote = "Lossless FFmpeg stream-copy remux stripping iTunes/MP4 metadata atoms."
    ),
    MP3(
        displayName = "MP3",
        mediaType = MediaType.AUDIO,
        extensions = setOf("mp3"),
        primaryMimeType = "audio/mpeg",
        supportsLosslessStrip = true,
        safetyNote = "Lossless FFmpeg audio stream-copy stripping ID3v1/v2 tags and embedded cover art."
    ),
    M4A(
        displayName = "M4A",
        mediaType = MediaType.AUDIO,
        extensions = setOf("m4a", "aac"),
        primaryMimeType = "audio/mp4",
        supportsLosslessStrip = true,
        safetyNote = "Lossless FFmpeg audio stream-copy stripping iTunes/GPS atoms and cover art."
    ),
    FLAC(
        displayName = "FLAC",
        mediaType = MediaType.AUDIO,
        extensions = setOf("flac"),
        primaryMimeType = "audio/flac",
        supportsLosslessStrip = true,
        safetyNote = "Lossless FFmpeg FLAC stream-copy stripping Vorbis comments and album art."
    ),
    OGG(
        displayName = "OGG",
        mediaType = MediaType.AUDIO,
        extensions = setOf("ogg", "oga", "opus"),
        primaryMimeType = "audio/ogg",
        supportsLosslessStrip = true,
        safetyNote = "Lossless FFmpeg OGG/Opus stream-copy stripping Vorbis comments and cover art."
    ),
    WAV(
        displayName = "WAV",
        mediaType = MediaType.AUDIO,
        extensions = setOf("wav"),
        primaryMimeType = "audio/wav",
        supportsLosslessStrip = true,
        safetyNote = "Lossless FFmpeg WAV stream-copy stripping RIFF INFO and BWF metadata chunks."
    ),
    PDF(
        displayName = "PDF",
        mediaType = MediaType.DOCUMENT,
        extensions = setOf("pdf"),
        primaryMimeType = "application/pdf",
        supportsLosslessStrip = true,
        safetyNote = "Offline in-place PDF /Info & XMP scrubbing preserving exact xref byte offsets."
    );

    companion object {
        fun fromExtension(fileName: String): SupportedFormat? {
            val ext = fileName.substringAfterLast('.', "").lowercase()
            if (ext.isBlank()) return null
            return entries.firstOrNull { ext in it.extensions }
        }

        fun fromMimeType(mimeType: String?): SupportedFormat? {
            if (mimeType.isNullOrBlank()) return null
            val normalized = mimeType.lowercase()
            return when {
                normalized == "image/jpeg" || normalized == "image/jpg" -> JPEG
                normalized == "image/png" -> PNG
                normalized == "image/webp" -> WEBP
                normalized == "image/avif" -> AVIF
                normalized == "image/heic" || normalized == "image/heif" ||
                    normalized == "image/heic-sequence" || normalized == "image/heif-sequence" -> HEIC
                normalized == "image/tiff" || normalized == "image/tif" -> TIFF
                normalized == "image/gif" -> GIF
                normalized == "video/mp4" -> MP4
                normalized == "video/quicktime" -> MOV
                normalized == "video/x-matroska" || normalized == "video/mkv" -> MKV
                normalized == "video/x-msvideo" || normalized == "video/avi" -> AVI
                normalized == "video/webm" -> WEBM
                normalized == "video/3gpp" || normalized == "video/3gpp2" -> THREE_GP
                normalized == "video/x-m4v" || normalized == "video/m4v" -> M4V
                normalized == "audio/mpeg" || normalized == "audio/mp3" -> MP3
                normalized == "audio/mp4" || normalized == "audio/m4a" || normalized == "audio/x-m4a" || normalized == "audio/aac" -> M4A
                normalized == "audio/flac" || normalized == "audio/x-flac" -> FLAC
                normalized == "audio/ogg" || normalized == "audio/opus" || normalized == "audio/vorbis" -> OGG
                normalized == "audio/wav" || normalized == "audio/x-wav" || normalized == "audio/wave" -> WAV
                normalized == "application/pdf" -> PDF
                else -> null
            }
        }

        /** Detect format primarily from file header magic bytes, falling back to extension/MIME. */
        fun detectFromHeader(header: ByteArray, fileName: String, mimeType: String?): SupportedFormat? {
            // PDF
            if (header.size >= 5 && header.asciiEquals(0, "%PDF-")) {
                return PDF
            }
            // JPEG
            if (header.size >= 3 && header[0] == 0xFF.toByte() && header[1] == 0xD8.toByte() && header[2] == 0xFF.toByte()) {
                return JPEG
            }
            // PNG
            if (header.size >= 8 &&
                header[0] == 0x89.toByte() && header[1] == 0x50.toByte() && header[2] == 0x4E.toByte() &&
                header[3] == 0x47.toByte() && header[4] == 0x0D.toByte() && header[5] == 0x0A.toByte() &&
                header[6] == 0x1A.toByte() && header[7] == 0x0A.toByte()
            ) {
                return PNG
            }
            // WebP
            if (header.size >= 12 && header.asciiEquals(0, "RIFF") && header.asciiEquals(8, "WEBP")) {
                return WEBP
            }
            // AVI
            if (header.size >= 12 && header.asciiEquals(0, "RIFF") && header.asciiEquals(8, "AVI ")) {
                return AVI
            }
            // WAV
            if (header.size >= 12 && header.asciiEquals(0, "RIFF") && header.asciiEquals(8, "WAVE")) {
                return WAV
            }
            // GIF
            if (header.size >= 6 && (header.asciiEquals(0, "GIF87a") || header.asciiEquals(0, "GIF89a"))) {
                return GIF
            }
            // TIFF
            if (header.size >= 4 && (
                    (header[0] == 'I'.code.toByte() && header[1] == 'I'.code.toByte() && header[2] == 0x2A.toByte() && header[3] == 0x00.toByte()) ||
                        (header[0] == 'M'.code.toByte() && header[1] == 'M'.code.toByte() && header[2] == 0x00.toByte() && header[3] == 0x2A.toByte())
                    )
            ) {
                return TIFF
            }
            // FLAC
            if (header.size >= 4 && header.asciiEquals(0, "fLaC")) {
                return FLAC
            }
            // OGG / Opus
            if (header.size >= 4 && header.asciiEquals(0, "OggS")) {
                return OGG
            }
            // MP3 (ID3 tag or MPEG frame sync)
            if (header.size >= 3 && header.asciiEquals(0, "ID3")) {
                return MP3
            }
            if (header.size >= 2 &&
                (header[0].toInt() and 0xFF) == 0xFF &&
                ((header[1].toInt() and 0xE0) == 0xE0) &&
                ((header[1].toInt() and 0x06) != 0x00)
            ) {
                val ext = fromExtension(fileName)
                if (ext == MP3 || ext == M4A || mimeType?.startsWith("audio/") == true) return MP3
            }
            // MKV / WebM
            if (header.size >= 4 &&
                header[0] == 0x1A.toByte() && header[1] == 0x45.toByte() &&
                header[2] == 0xDF.toByte() && header[3] == 0xA3.toByte()
            ) {
                val ext = fromExtension(fileName)
                if (ext == WEBM || ext == MKV) return ext
                val text = String(header.copyOfRange(0, minOf(header.size, 64)), Charsets.ISO_8859_1).lowercase()
                return if (text.contains("webm")) WEBM else MKV
            }
            // ISOBMFF (AVIF, HEIC, MOV, 3GP, M4A, M4V, MP4)
            if (header.size >= 12 && header.asciiEquals(4, "ftyp")) {
                val brand = String(header.copyOfRange(8, 12), Charsets.ISO_8859_1).lowercase()
                return when {
                    brand in setOf("avif", "avis", "avio") -> AVIF
                    brand in setOf("heic", "heix", "hevc", "hevx", "heim", "heis", "hevm", "hevs", "mif1", "msf1") -> HEIC
                    brand == "qt  " -> MOV
                    brand.startsWith("3g") -> THREE_GP
                    brand in setOf("m4a ", "m4b ", "m4p ") -> M4A
                    brand in setOf("m4v ", "m4vh", "m4vp") -> M4V
                    else -> {
                        val ext = fromExtension(fileName)
                        if (ext == MOV || ext == M4V || ext == M4A || ext == THREE_GP || ext == HEIC || ext == AVIF) ext else MP4
                    }
                }
            }
            return fromExtension(fileName) ?: fromMimeType(mimeType)
        }

        private fun ByteArray.asciiEquals(offset: Int, value: String): Boolean {
            if (offset + value.length > size) return false
            for (i in value.indices) {
                if (this[offset + i] != value[i].code.toByte()) return false
            }
            return true
        }
    }
}
