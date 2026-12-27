package com.metaclean.app.metadata

import com.metaclean.app.domain.CleaningOptions
import com.metaclean.app.domain.SupportedFormat
import java.io.BufferedInputStream
import java.io.BufferedOutputStream
import java.io.ByteArrayOutputStream
import java.io.DataInputStream
import java.io.EOFException
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder

data class ImageStripResult(
    val success: Boolean,
    val warnings: List<String> = emptyList(),
    val errorMessage: String? = null,
    val removedSegments: Int = 0,
    val trailingBytesStripped: Long = 0L,
    val orientationToPreserve: Int? = null
)

/**
 * Pure lossless, byte-level forensic metadata stripper for image containers.
 * Never decodes or re-encodes pixel data for JPEG, PNG, WebP, GIF, or TIFF.
 *
 * Strips:
 * - EXIF, GPS, MakerNotes, Thumbnails
 * - XMP, ExtendedXMP, IPTC, Photoshop IRB, FBMD social tracker markers
 * - C2PA / JUMBF Content Credentials (JPEG APP11, PNG caBX)
 * - AI generation prompts/workflows (PNG tEXt/iTXt/zTXt)
 * - GeoTIFF coordinates & secondary thumbnail IFDs (TIFF)
 * - Hidden trailing bytes / Motion Photo / Live Photo video trailers (JPEG/PNG/WebP/GIF)
 */
object ImageLosslessStripper {

    fun strip(
        inputFile: File,
        outputFile: File,
        format: SupportedFormat,
        options: CleaningOptions,
        originalOrientation: Int? = null
    ): ImageStripResult {
        return try {
            when (format) {
                SupportedFormat.JPEG -> stripJpeg(inputFile, outputFile, options, originalOrientation)
                SupportedFormat.PNG -> stripPng(inputFile, outputFile, options)
                SupportedFormat.WEBP -> stripWebp(inputFile, outputFile, options)
                SupportedFormat.GIF -> stripGif(inputFile, outputFile)
                SupportedFormat.TIFF -> stripTiff(inputFile, outputFile, options)
                SupportedFormat.HEIC -> ImageStripResult(
                    success = false,
                    errorMessage = "HEIC requires platform/ExifInterface handler"
                )
                else -> ImageStripResult(
                    success = false,
                    errorMessage = "Not a supported image format: ${format.displayName}"
                )
            }
        } catch (e: Exception) {
            ImageStripResult(
                success = false,
                errorMessage = e.message ?: "Failed to strip ${format.displayName} metadata"
            )
        }
    }

    // -------------------------------------------------------------------------
    // JPEG: segment-level lossless stripping + optional Motion Photo EOF trim
    // -------------------------------------------------------------------------
    internal fun stripJpeg(
        inputFile: File,
        outputFile: File,
        options: CleaningOptions,
        originalOrientation: Int?
    ): ImageStripResult {
        var removedCount = 0
        var trailingRemoved = 0L
        val warnings = mutableListOf<String>()

        BufferedInputStream(FileInputStream(inputFile), 64 * 1024).use { input ->
            BufferedOutputStream(FileOutputStream(outputFile), 64 * 1024).use { output ->
                val b0 = input.read()
                val b1 = input.read()
                if (b0 != 0xFF || b1 != 0xD8) {
                    return ImageStripResult(false, errorMessage = "Invalid JPEG header (missing SOI marker)")
                }
                output.write(0xFF)
                output.write(0xD8)

                // Inject minimal 1-tag EXIF APP1 ONLY if user keeps orientation and it is rotated (2..8)
                if (options.keepOrientation && originalOrientation != null && originalOrientation in 2..8) {
                    output.write(buildMinimalOrientationApp1(originalOrientation))
                }

                var seenSos = false
                while (true) {
                    val prefix = input.read()
                    if (prefix == -1) break
                    if (prefix != 0xFF) {
                        if (!seenSos) {
                            return ImageStripResult(false, errorMessage = "Corrupted JPEG marker structure")
                        }
                        output.write(prefix)
                        input.copyTo(output, bufferSize = 64 * 1024)
                        break
                    }

                    var marker = input.read()
                    while (marker == 0xFF) marker = input.read()
                    if (marker == -1) break

                    if (marker == 0x00 || marker == 0x01 || marker in 0xD0..0xD9) {
                        output.write(0xFF)
                        output.write(marker)
                        if (marker == 0xD9) break
                        continue
                    }

                    val lenHi = input.read()
                    val lenLo = input.read()
                    if (lenHi == -1 || lenLo == -1) {
                        return ImageStripResult(false, errorMessage = "Truncated JPEG segment length")
                    }
                    val length = (lenHi shl 8) or lenLo
                    if (length < 2) {
                        return ImageStripResult(false, errorMessage = "Invalid JPEG segment length: $length")
                    }
                    val payloadSize = length - 2
                    val payload = ByteArray(payloadSize)
                    if (!readFully(input, payload)) {
                        return ImageStripResult(false, errorMessage = "Truncated JPEG segment payload")
                    }

                    // SOS (Start Of Scan) -> copy SOS header + entropy-coded scan data byte-for-byte
                    if (marker == 0xDA) {
                        seenSos = true
                        output.write(0xFF)
                        output.write(marker)
                        output.write(lenHi)
                        output.write(lenLo)
                        output.write(payload)

                        if (options.stripMotionPhotoTrailer || options.deepScrubMode) {
                            // Stop cleanly at real EOI (0xFF 0xD9) and discard any Motion Photo / hidden EOF trailer!
                            val buf = ByteArray(64 * 1024)
                            var prev = -1
                            var foundEoi = false
                            while (!foundEoi) {
                                val read = input.read(buf)
                                if (read == -1) break
                                var endIdx = -1
                                for (i in 0 until read) {
                                    val cur = buf[i].toInt() and 0xFF
                                    if (prev == 0xFF && cur == 0xD9) {
                                        endIdx = i
                                        break
                                    }
                                    prev = cur
                                }
                                if (endIdx >= 0) {
                                    output.write(buf, 0, endIdx + 1)
                                    foundEoi = true
                                    trailingRemoved = (read - 1 - endIdx).toLong()
                                    val drain = ByteArray(64 * 1024)
                                    while (true) {
                                        val r = input.read(drain)
                                        if (r == -1) break
                                        trailingRemoved += r
                                    }
                                } else {
                                    output.write(buf, 0, read)
                                }
                            }
                            if (trailingRemoved > 4L) {
                                warnings.add("Removed $trailingRemoved byte(s) of hidden trailer data after JPEG end.")
                            }
                        } else {
                            input.copyTo(output, bufferSize = 64 * 1024)
                        }
                        break
                    }

                    if (shouldStripJpegMarker(marker, payload, options)) {
                        removedCount++
                    } else {
                        output.write(0xFF)
                        output.write(marker)
                        output.write(lenHi)
                        output.write(lenLo)
                        output.write(payload)
                    }
                }
            }
        }

        if (outputFile.length() < 4) {
            return ImageStripResult(false, errorMessage = "JPEG output is empty or truncated")
        }
        return ImageStripResult(
            success = true,
            warnings = warnings,
            removedSegments = removedCount,
            trailingBytesStripped = trailingRemoved,
            orientationToPreserve = originalOrientation
        )
    }

    private fun shouldStripJpegMarker(marker: Int, payload: ByteArray, options: CleaningOptions): Boolean {
        return when {
            marker == 0xFE -> true // COM comment
            marker == 0xE0 -> payload.startsWithAscii("JFXX\u0000") // strip JFXX thumbnail; keep JFIF density
            marker == 0xE1 -> {
                val isExif = payload.startsWithAscii("Exif\u0000\u0000")
                val isXmp = payload.startsWithAscii("http://ns.adobe.com/xap/1.0/\u0000") ||
                    payload.startsWithAscii("http://ns.adobe.com/xmp/extension/\u0000")
                when {
                    isExif -> options.removeExif || options.removeGps || options.removeThumbnail
                    isXmp -> options.removeXmp || options.deepScrubMode
                    else -> true // vendor APP1
                }
            }
            marker == 0xE2 -> {
                // Keep ICC_PROFILE only when preserveColorProfile is enabled; strip MPF, HDR GainMap, FlashPix, and unknown APP2
                !(options.preserveColorProfile && payload.startsWithAscii("ICC_PROFILE\u0000"))
            }
            marker == 0xEB -> options.stripAiAndC2paMetadata || options.deepScrubMode // APP11 JUMBF / C2PA
            marker == 0xED -> options.removeIptc || options.stripSocialTrackingTags || options.deepScrubMode // APP13 IPTC/Photoshop/FBMD
            marker == 0xEE -> false // Adobe color transform — required for CMYK/YCbCr correctness
            marker in 0xE3..0xEA || marker == 0xEC || marker == 0xEF -> true // all remaining vendor/tracking APP segments
            else -> false
        }
    }

    private fun buildMinimalOrientationApp1(orientation: Int): ByteArray {
        val tiff = ByteBuffer.allocate(26).order(ByteOrder.LITTLE_ENDIAN)
        tiff.put('I'.code.toByte())
        tiff.put('I'.code.toByte())
        tiff.putShort(0x002A)
        tiff.putInt(8)
        tiff.putShort(1)
        tiff.putShort(0x0112)
        tiff.putShort(3)
        tiff.putInt(1)
        tiff.putShort(orientation.toShort())
        tiff.putShort(0)
        tiff.putInt(0)

        val exifPayload = ByteArrayOutputStream().apply {
            write("Exif\u0000\u0000".toByteArray(Charsets.US_ASCII))
            write(tiff.array())
        }.toByteArray()
        val length = exifPayload.size + 2

        return ByteArrayOutputStream().apply {
            write(0xFF)
            write(0xE1)
            write((length ushr 8) and 0xFF)
            write(length and 0xFF)
            write(exifPayload)
        }.toByteArray()
    }

    // -------------------------------------------------------------------------
    // PNG: chunk-level lossless stripping (incl. C2PA caBX, AI prompts, EOF trim)
    // -------------------------------------------------------------------------
    internal fun stripPng(
        inputFile: File,
        outputFile: File,
        options: CleaningOptions
    ): ImageStripResult {
        val pngSig = byteArrayOf(0x89.toByte(), 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A)
        val metadataChunks = mutableSetOf(
            "tEXt", "iTXt", "zTXt", "tIME", "eXIf", "dSIG",
            "caBX", // C2PA Content Credentials
            "orNT", "zxIf", "oFFs", "sTER", "pCAL", "sCAL", "sPLT"
        )
        if (!options.preserveColorProfile) {
            metadataChunks.add("iCCP")
        }

        var removedCount = 0
        var trailingRemoved = 0L
        var sawIhdr = false
        var sawIend = false
        val warnings = mutableListOf<String>()

        DataInputStream(BufferedInputStream(FileInputStream(inputFile), 64 * 1024)).use { input ->
            BufferedOutputStream(FileOutputStream(outputFile), 64 * 1024).use { output ->
                val header = ByteArray(8)
                if (!readFully(input, header) || !header.contentEquals(pngSig)) {
                    return ImageStripResult(false, errorMessage = "Invalid PNG signature")
                }
                output.write(header)

                val lenBuf = ByteArray(4)
                val typeBuf = ByteArray(4)
                val crcBuf = ByteArray(4)
                while (true) {
                    val first = input.read()
                    if (first == -1) break
                    lenBuf[0] = first.toByte()
                    if (!readFullyOffset(input, lenBuf, 1, 3)) {
                        return ImageStripResult(false, errorMessage = "Truncated PNG chunk length")
                    }
                    val chunkLen = ByteBuffer.wrap(lenBuf).order(ByteOrder.BIG_ENDIAN).int
                    if (chunkLen < 0) {
                        return ImageStripResult(false, errorMessage = "Invalid negative PNG chunk length")
                    }
                    if (!readFully(input, typeBuf)) {
                        return ImageStripResult(false, errorMessage = "Truncated PNG chunk type")
                    }
                    val chunkType = String(typeBuf, Charsets.ISO_8859_1)
                    if (chunkType == "IHDR") sawIhdr = true

                    if (chunkType in metadataChunks) {
                        skipExactly(input, chunkLen.toLong() + 4L)
                        removedCount++
                    } else {
                        output.write(lenBuf)
                        output.write(typeBuf)
                        copyExactly(input, output, chunkLen.toLong())
                        if (!readFully(input, crcBuf)) {
                            return ImageStripResult(false, errorMessage = "Truncated PNG chunk CRC")
                        }
                        output.write(crcBuf)
                    }

                    if (chunkType == "IEND") {
                        sawIend = true
                        // Discard any trailing bytes appended after IEND
                        val drain = ByteArray(16 * 1024)
                        while (true) {
                            val r = input.read(drain)
                            if (r == -1) break
                            trailingRemoved += r
                        }
                        break
                    }
                }
            }
        }

        if (!sawIhdr || !sawIend) {
            return ImageStripResult(false, errorMessage = "Incomplete or corrupted PNG file")
        }
        if (trailingRemoved > 0L) {
            warnings.add("Removed $trailingRemoved trailing byte(s) after PNG IEND.")
        }
        return ImageStripResult(
            success = true,
            warnings = warnings,
            removedSegments = removedCount,
            trailingBytesStripped = trailingRemoved
        )
    }

    // -------------------------------------------------------------------------
    // WebP: strict RIFF chunk allowlist + VP8X flag clearing + trailing trim
    // -------------------------------------------------------------------------
    internal fun stripWebp(
        inputFile: File,
        outputFile: File,
        options: CleaningOptions
    ): ImageStripResult {
        val safeAllowlist = mutableSetOf("VP8 ", "VP8L", "VP8X", "ALPH", "ANIM", "ANMF")
        if (options.preserveColorProfile) safeAllowlist.add("ICCP")

        val keptChunks = mutableListOf<Pair<String, ByteArray>>()
        var removedCount = 0
        var trailingRemoved = 0L

        BufferedInputStream(FileInputStream(inputFile), 64 * 1024).use { input ->
            val header = ByteArray(12)
            if (!readFully(input, header)) {
                return ImageStripResult(false, errorMessage = "Truncated WebP header")
            }
            val riff = String(header, 0, 4, Charsets.US_ASCII)
            val webp = String(header, 8, 4, Charsets.US_ASCII)
            if (riff != "RIFF" || webp != "WEBP") {
                return ImageStripResult(false, errorMessage = "Invalid WebP RIFF signature")
            }
            val declaredRiffPayload = ByteBuffer.wrap(header, 4, 4).order(ByteOrder.LITTLE_ENDIAN).int.toLong() and 0xFFFFFFFFL
            var consumed = 4L

            val chunkHeader = ByteArray(8)
            while (consumed + 8L <= declaredRiffPayload) {
                val first = input.read()
                if (first == -1) break
                chunkHeader[0] = first.toByte()
                if (!readFullyOffset(input, chunkHeader, 1, 7)) {
                    return ImageStripResult(false, errorMessage = "Truncated WebP chunk header")
                }
                val fourCC = String(chunkHeader, 0, 4, Charsets.US_ASCII)
                val size = ByteBuffer.wrap(chunkHeader, 4, 4).order(ByteOrder.LITTLE_ENDIAN).int
                if (size < 0 || size > 200 * 1024 * 1024) {
                    return ImageStripResult(false, errorMessage = "Invalid WebP chunk size: $size")
                }
                val paddedSize = size + (size and 1)
                consumed += 8L + paddedSize.toLong()

                val isAllowed = if (options.deepScrubMode) {
                    fourCC in safeAllowlist
                } else {
                    fourCC != "EXIF" && fourCC != "XMP " && fourCC != "C2PA" &&
                        (options.preserveColorProfile || fourCC != "ICCP")
                }

                if (!isAllowed) {
                    skipExactly(input, paddedSize.toLong())
                    removedCount++
                } else {
                    val data = ByteArray(size)
                    if (!readFully(input, data)) {
                        return ImageStripResult(false, errorMessage = "Truncated WebP chunk payload")
                    }
                    if ((size and 1) == 1) input.read()
                    if (fourCC == "VP8X" && data.size >= 10) {
                        var flags = data[0].toInt() and 0xFF
                        flags = flags and (1 shl 2).inv() // clear XMP flag
                        flags = flags and (1 shl 3).inv() // clear EXIF flag
                        if (!options.preserveColorProfile) {
                            flags = flags and (1 shl 5).inv() // clear ICCP flag
                        }
                        data[0] = flags.toByte()
                    }
                    keptChunks.add(fourCC to data)
                }
            }

            // Count & discard trailing bytes past RIFF declared size
            val drain = ByteArray(16 * 1024)
            while (true) {
                val r = input.read(drain)
                if (r == -1) break
                trailingRemoved += r
            }
        }

        if (keptChunks.isEmpty()) {
            return ImageStripResult(false, errorMessage = "WebP contained no image chunks")
        }

        var payloadSize = 4L
        for ((_, data) in keptChunks) {
            payloadSize += 8L + data.size.toLong() + (data.size and 1).toLong()
        }

        BufferedOutputStream(FileOutputStream(outputFile), 64 * 1024).use { output ->
            output.write("RIFF".toByteArray(Charsets.US_ASCII))
            output.write(ByteBuffer.allocate(4).order(ByteOrder.LITTLE_ENDIAN).putInt(payloadSize.toInt()).array())
            output.write("WEBP".toByteArray(Charsets.US_ASCII))
            for ((fourCC, data) in keptChunks) {
                output.write(fourCC.toByteArray(Charsets.US_ASCII))
                output.write(ByteBuffer.allocate(4).order(ByteOrder.LITTLE_ENDIAN).putInt(data.size).array())
                output.write(data)
                if ((data.size and 1) == 1) output.write(0)
            }
        }

        return ImageStripResult(
            success = true,
            removedSegments = removedCount,
            trailingBytesStripped = trailingRemoved
        )
    }

    // -------------------------------------------------------------------------
    // GIF: block-level lossless stripping + trailer trim
    // -------------------------------------------------------------------------
    internal fun stripGif(
        inputFile: File,
        outputFile: File
    ): ImageStripResult {
        var removedCount = 0
        var trailingRemoved = 0L
        var sawTrailer = false

        BufferedInputStream(FileInputStream(inputFile), 64 * 1024).use { input ->
            BufferedOutputStream(FileOutputStream(outputFile), 64 * 1024).use { output ->
                val header = ByteArray(13)
                if (!readFully(input, header)) {
                    return ImageStripResult(false, errorMessage = "Truncated GIF header")
                }
                val sig = String(header, 0, 6, Charsets.US_ASCII)
                if (sig != "GIF87a" && sig != "GIF89a") {
                    return ImageStripResult(false, errorMessage = "Invalid GIF signature")
                }
                output.write(header)

                val packed = header[10].toInt() and 0xFF
                if ((packed and 0x80) != 0) {
                    val gctSize = 3 * (1 shl ((packed and 0x07) + 1))
                    copyExactly(input, output, gctSize.toLong())
                }

                while (true) {
                    val introducer = input.read()
                    if (introducer == -1) break
                    when (introducer) {
                        0x3B -> {
                            output.write(0x3B)
                            sawTrailer = true
                            val drain = ByteArray(8192)
                            while (true) {
                                val r = input.read(drain)
                                if (r == -1) break
                                trailingRemoved += r
                            }
                            break
                        }
                        0x2C -> {
                            output.write(0x2C)
                            val desc = ByteArray(9)
                            if (!readFully(input, desc)) {
                                return ImageStripResult(false, errorMessage = "Truncated GIF image descriptor")
                            }
                            output.write(desc)
                            val localPacked = desc[8].toInt() and 0xFF
                            if ((localPacked and 0x80) != 0) {
                                val lctSize = 3 * (1 shl ((localPacked and 0x07) + 1))
                                copyExactly(input, output, lctSize.toLong())
                            }
                            val lzwMinCode = input.read()
                            if (lzwMinCode == -1) {
                                return ImageStripResult(false, errorMessage = "Truncated GIF LZW code size")
                            }
                            output.write(lzwMinCode)
                            copyGifSubBlocks(input, output)
                        }
                        0x21 -> {
                            val label = input.read()
                            if (label == -1) {
                                return ImageStripResult(false, errorMessage = "Truncated GIF extension label")
                            }
                            when (label) {
                                0xFE -> {
                                    skipGifSubBlocks(input)
                                    removedCount++
                                }
                                0xFF -> {
                                    val blockSize = input.read()
                                    if (blockSize == -1) {
                                        return ImageStripResult(false, errorMessage = "Truncated GIF app extension")
                                    }
                                    val appIdBytes = ByteArray(blockSize)
                                    if (!readFully(input, appIdBytes)) {
                                        return ImageStripResult(false, errorMessage = "Truncated GIF app identifier")
                                    }
                                    val appId = String(appIdBytes, Charsets.ISO_8859_1)
                                    val keep = appId.startsWith("NETSCAPE2.0") || appId.startsWith("ANIMEXTS1.0")
                                    if (keep) {
                                        output.write(0x21)
                                        output.write(0xFF)
                                        output.write(blockSize)
                                        output.write(appIdBytes)
                                        copyGifSubBlocks(input, output)
                                    } else {
                                        if (appId.startsWith("XMP Data")) skipGifXmpData(input)
                                        else skipGifSubBlocks(input)
                                        removedCount++
                                    }
                                }
                                0x01 -> {
                                    skipGifSubBlocks(input)
                                    removedCount++
                                }
                                else -> {
                                    output.write(0x21)
                                    output.write(label)
                                    copyGifSubBlocks(input, output)
                                }
                            }
                        }
                        else -> return ImageStripResult(false, errorMessage = "Unexpected GIF block introducer: 0x${introducer.toString(16)}")
                    }
                }
            }
        }

        if (!sawTrailer) {
            return ImageStripResult(false, errorMessage = "GIF file missing trailer byte")
        }
        return ImageStripResult(
            success = true,
            removedSegments = removedCount,
            trailingBytesStripped = trailingRemoved
        )
    }

    private fun copyGifSubBlocks(input: BufferedInputStream, output: BufferedOutputStream) {
        while (true) {
            val size = input.read()
            if (size == -1) throw EOFException("Unexpected EOF inside GIF sub-block")
            output.write(size)
            if (size == 0) break
            copyExactly(input, output, size.toLong())
        }
    }

    private fun skipGifSubBlocks(input: BufferedInputStream) {
        while (true) {
            val size = input.read()
            if (size == -1) throw EOFException("Unexpected EOF skipping GIF sub-block")
            if (size == 0) break
            skipExactly(input, size.toLong())
        }
    }

    internal fun skipGifXmpData(input: BufferedInputStream) {
        val window = ArrayDeque<Int>()
        var sawXpacketEnd = false
        while (true) {
            val b = input.read()
            if (b == -1) break
            window.addLast(b)
            if (window.size > 24) window.removeFirst()
            if (!sawXpacketEnd) {
                val str = window.map { it.toChar() }.joinToString("")
                if (str.contains("<?xpacket end")) sawXpacketEnd = true
            } else if (window.size >= 4) {
                // Adobe XMP GIF magic trailer ends with 0x03 0x02 0x01 0x00 (block terminator)
                val last = window.toList()
                val n = last.size
                if (last[n - 3] == 0x02 && last[n - 2] == 0x01 && last[n - 1] == 0x00) {
                    break
                }
            }
        }
    }

    // -------------------------------------------------------------------------
    // TIFF: safe IFD scrubber (incl. GeoTIFF coords, DNG private, thumbnail IFD1)
    // -------------------------------------------------------------------------
    internal fun stripTiff(
        inputFile: File,
        outputFile: File,
        options: CleaningOptions
    ): ImageStripResult {
        val bytes = inputFile.readBytes()
        if (bytes.size < 16) {
            return ImageStripResult(false, errorMessage = "TIFF file too small or corrupted")
        }
        val order = when {
            bytes[0] == 'I'.code.toByte() && bytes[1] == 'I'.code.toByte() -> ByteOrder.LITTLE_ENDIAN
            bytes[0] == 'M'.code.toByte() && bytes[1] == 'M'.code.toByte() -> ByteOrder.BIG_ENDIAN
            else -> return ImageStripResult(false, errorMessage = "Invalid TIFF byte order marker")
        }
        val buf = ByteBuffer.wrap(bytes).order(order)
        val magic = buf.getShort(2).toInt() and 0xFFFF
        if (magic == 43) {
            return ImageStripResult(false, errorMessage = "BigTIFF format is not supported for safe in-place stripping")
        }
        if (magic != 42) {
            return ImageStripResult(false, errorMessage = "Unsupported TIFF magic number: $magic")
        }

        val removableTags = mutableSetOf(
            0x010D, // DocumentName
            0x010E, // ImageDescription
            0x010F, // Make
            0x0110, // Model
            0x0131, // Software
            0x0132, // DateTime
            0x013B, // Artist
            0x013C, // HostComputer
            0x02BC, // XMP (XMLPacket)
            0x8298, // Copyright
            0x830E, // ModelPixelScaleTag (GeoTIFF)
            0x83BB, // IPTC-NAA
            0x8482, // ModelTiepointTag (GeoTIFF)
            0x85D8, // ModelTransformationTag (GeoTIFF)
            0x8649, // Photoshop ImageResources
            0x8769, // ExifIFD pointer
            0x87AF, // GeoKeyDirectoryTag (GeoTIFF)
            0x87B0, // GeoDoubleParamsTag (GeoTIFF)
            0x87B1, // GeoAsciiParamsTag (GeoTIFF)
            0x8825, // GPSInfoIFD pointer
            0x9C9B, 0x9C9C, 0x9C9D, 0x9C9E, 0x9C9F, // Windows XP tags
            0xC4A5, // PrintImageMatching
            0xC614, // UniqueCameraModel
            0xC621, // LocalizedCameraModel
            0xC62F, // CameraSerialNumber
            0xC630, // LensInfo
            0xC634, // DNGPrivateData
            0xC65D  // RawImageUniqueID
        )
        if (!options.preserveColorProfile) {
            removableTags.add(0x8773) // ICC Profile
        }

        var ifdOffset = buf.getInt(4).toLong() and 0xFFFFFFFFL
        var visitedIfds = 0
        var removedCount = 0

        while (ifdOffset != 0L && visitedIfds < 16) {
            if (ifdOffset < 8L || ifdOffset + 2L > bytes.size) {
                return ImageStripResult(false, errorMessage = "Corrupted TIFF IFD offset")
            }
            val entryCount = buf.getShort(ifdOffset.toInt()).toInt() and 0xFFFF
            val entriesStart = ifdOffset.toInt() + 2
            val nextIfdPos = entriesStart + entryCount * 12
            if (nextIfdPos + 4 > bytes.size) {
                return ImageStripResult(false, errorMessage = "Truncated TIFF IFD table")
            }

            val nextIfdOffset = buf.getInt(nextIfdPos).toLong() and 0xFFFFFFFFL
            val keptEntries = ArrayList<ByteArray>(entryCount)

            for (i in 0 until entryCount) {
                val entryPos = entriesStart + i * 12
                val tag = buf.getShort(entryPos).toInt() and 0xFFFF
                if (tag in removableTags) {
                    val type = buf.getShort(entryPos + 2).toInt() and 0xFFFF
                    val count = buf.getInt(entryPos + 4).toLong() and 0xFFFFFFFFL
                    val typeSize = tiffTypeSize(type)
                    val totalSize = count * typeSize
                    if (typeSize > 0 && totalSize > 4 && tag != 0x8769 && tag != 0x8825) {
                        val valOffset = buf.getInt(entryPos + 8).toLong() and 0xFFFFFFFFL
                        if (valOffset >= 8L && valOffset + totalSize <= bytes.size && totalSize <= 2 * 1024 * 1024) {
                            java.util.Arrays.fill(bytes, valOffset.toInt(), (valOffset + totalSize).toInt(), 0.toByte())
                        }
                    } else if (tag == 0x8769 || tag == 0x8825) {
                        val subOffset = buf.getInt(entryPos + 8).toLong() and 0xFFFFFFFFL
                        zeroSubIfdSafely(bytes, buf, subOffset)
                    }
                    removedCount++
                } else {
                    keptEntries.add(bytes.copyOfRange(entryPos, entryPos + 12))
                }
            }

            // Detach secondary thumbnail IFD1 (if present and deep scrub enabled)
            val safeNextIfd = if (visitedIfds == 0 && nextIfdOffset != 0L && options.removeThumbnail && options.deepScrubMode) {
                // Only unlink if IFD1 looks like a thumbnail (NewSubfileType == 1)
                if (looksLikeThumbnailIfd(bytes, buf, nextIfdOffset)) {
                    removedCount++
                    0L
                } else nextIfdOffset
            } else nextIfdOffset

            buf.putShort(ifdOffset.toInt(), keptEntries.size.toShort())
            var writePos = entriesStart
            for (entry in keptEntries) {
                System.arraycopy(entry, 0, bytes, writePos, 12)
                writePos += 12
            }
            buf.putInt(writePos, safeNextIfd.toInt())
            if (writePos + 4 < nextIfdPos + 4) {
                java.util.Arrays.fill(bytes, writePos + 4, nextIfdPos + 4, 0.toByte())
            }

            ifdOffset = safeNextIfd
            visitedIfds++
        }

        FileOutputStream(outputFile).use { it.write(bytes) }
        return ImageStripResult(success = true, removedSegments = removedCount)
    }

    private fun looksLikeThumbnailIfd(bytes: ByteArray, buf: ByteBuffer, offset: Long): Boolean {
        if (offset < 8L || offset + 2L > bytes.size) return false
        val count = buf.getShort(offset.toInt()).toInt() and 0xFFFF
        val tableEnd = offset.toInt() + 2 + count * 12
        if (count > 64 || tableEnd > bytes.size) return false
        for (i in 0 until count) {
            val pos = offset.toInt() + 2 + i * 12
            val tag = buf.getShort(pos).toInt() and 0xFFFF
            if (tag == 0x00FE) { // NewSubfileType
                val value = buf.getInt(pos + 8)
                return (value and 1) != 0
            }
        }
        return false
    }

    private fun zeroSubIfdSafely(bytes: ByteArray, buf: ByteBuffer, subOffset: Long) {
        if (subOffset < 8L || subOffset + 2L > bytes.size) return
        val count = buf.getShort(subOffset.toInt()).toInt() and 0xFFFF
        val tableEnd = subOffset.toInt() + 2 + count * 12 + 4
        if (count > 256 || tableEnd > bytes.size) return
        for (i in 0 until count) {
            val pos = subOffset.toInt() + 2 + i * 12
            val tag = buf.getShort(pos).toInt() and 0xFFFF
            val type = buf.getShort(pos + 2).toInt() and 0xFFFF
            val cnt = buf.getInt(pos + 4).toLong() and 0xFFFFFFFFL
            val sz = tiffTypeSize(type)
            val total = cnt * sz
            if (sz > 0 && total > 4 && total <= 512 * 1024 && tag != 0xA301) {
                val off = buf.getInt(pos + 8).toLong() and 0xFFFFFFFFL
                if (off >= 8L && off + total <= bytes.size) {
                    java.util.Arrays.fill(bytes, off.toInt(), (off + total).toInt(), 0.toByte())
                }
            }
        }
        java.util.Arrays.fill(bytes, subOffset.toInt(), tableEnd, 0.toByte())
    }

    private fun tiffTypeSize(type: Int): Int = when (type) {
        1, 2, 6, 7 -> 1
        3, 8 -> 2
        4, 9, 11 -> 4
        5, 10, 12 -> 8
        else -> 0
    }

    private fun ByteArray.startsWithAscii(prefix: String): Boolean {
        if (size < prefix.length) return false
        for (i in prefix.indices) {
            if (this[i] != prefix[i].code.toByte()) return false
        }
        return true
    }

    private fun readFully(input: java.io.InputStream, buffer: ByteArray): Boolean =
        readFullyOffset(input, buffer, 0, buffer.size)

    /**
     * Extracts an embedded Motion Photo / Live Photo MP4 trailer appended after JPEG EOI.
     * Returns true if a valid ISOBMFF (`ftyp`) trailer was extracted to [videoOut].
     */
    fun extractMotionPhotoVideo(jpegFile: File, videoOut: File): Boolean {
        return try {
            val bytes = jpegFile.readBytes()
            if (bytes.size < 16 || (bytes[0].toInt() and 0xFF) != 0xFF || (bytes[1].toInt() and 0xFF) != 0xD8) {
                return false
            }
            // Skip JPEG header segments cleanly up to Start-Of-Scan (0xFF 0xDA) so EXIF thumbnail EOIs are ignored
            var p = 2
            var sosOffset = -1
            while (p + 1 < bytes.size) {
                if ((bytes[p].toInt() and 0xFF) != 0xFF) break
                while (p < bytes.size && (bytes[p].toInt() and 0xFF) == 0xFF) p++
                if (p >= bytes.size) break
                val marker = bytes[p++].toInt() and 0xFF
                if (marker == 0x00 || marker == 0x01 || marker in 0xD0..0xD9) {
                    if (marker == 0xD9) return false
                    continue
                }
                if (p + 1 >= bytes.size) break
                val segLen = ((bytes[p].toInt() and 0xFF) shl 8) or (bytes[p + 1].toInt() and 0xFF)
                if (segLen < 2) break
                if (marker == 0xDA) {
                    sosOffset = p + segLen
                    break
                }
                p += segLen
            }
            if (sosOffset < 0 || sosOffset >= bytes.size) return false

            var eoiPos = -1
            for (i in sosOffset until bytes.size - 1) {
                if ((bytes[i].toInt() and 0xFF) == 0xFF && (bytes[i + 1].toInt() and 0xFF) == 0xD9) {
                    eoiPos = i + 2
                    break
                }
            }
            if (eoiPos < 0 || eoiPos >= bytes.size - 12) return false
            // Search trailing bytes for an ISOBMFF 'ftyp' box signature (at offset +4 of box)
            var ftypStart = -1
            for (i in eoiPos until bytes.size - 8) {
                if (bytes[i + 4] == 'f'.code.toByte() &&
                    bytes[i + 5] == 't'.code.toByte() &&
                    bytes[i + 6] == 'y'.code.toByte() &&
                    bytes[i + 7] == 'p'.code.toByte()
                ) {
                    ftypStart = i
                    break
                }
            }
            if (ftypStart < 0 || bytes.size - ftypStart < 128) return false
            videoOut.writeBytes(bytes.copyOfRange(ftypStart, bytes.size))
            true
        } catch (_: Exception) {
            false
        }
    }

    private fun readFullyOffset(input: java.io.InputStream, buffer: ByteArray, offset: Int, length: Int): Boolean {
        var total = 0
        while (total < length) {
            val read = input.read(buffer, offset + total, length - total)
            if (read == -1) return false
            total += read
        }
        return true
    }

    private fun skipExactly(input: java.io.InputStream, bytesToSkip: Long) {
        var remaining = bytesToSkip
        val scratch = ByteArray(8192)
        while (remaining > 0L) {
            val skipped = input.skip(remaining)
            if (skipped > 0L) {
                remaining -= skipped
            } else {
                val read = input.read(scratch, 0, minOf(remaining, scratch.size.toLong()).toInt())
                if (read == -1) throw EOFException("Unexpected EOF while skipping bytes")
                remaining -= read.toLong()
            }
        }
    }

    private fun copyExactly(input: java.io.InputStream, output: java.io.OutputStream, bytesToCopy: Long) {
        var remaining = bytesToCopy
        val buffer = ByteArray(64 * 1024)
        while (remaining > 0L) {
            val toRead = minOf(remaining, buffer.size.toLong()).toInt()
            val read = input.read(buffer, 0, toRead)
            if (read == -1) throw EOFException("Unexpected EOF while copying bytes")
            output.write(buffer, 0, read)
            remaining -= read.toLong()
        }
    }
}
