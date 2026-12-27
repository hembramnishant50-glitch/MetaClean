package com.metaclean.app.metadata

import com.metaclean.app.domain.MetadataCategory
import com.metaclean.app.domain.MetadataField
import com.metaclean.app.domain.SupportedFormat
import java.io.BufferedInputStream
import java.io.File
import java.io.FileInputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder

data class DeepScanResult(
    val fields: List<MetadataField> = emptyList(),
    val hasHiddenTrailer: Boolean = false,
    val trailingBytesCount: Long = 0L
)

/**
 * Performs lightweight binary container inspection to uncover stealthy tracking
 * metadata that standard ExifInterface / metadata-extractor / FFprobe often miss:
 * - JPEG Motion Photo / Live Photo / MicroVideo trailers appended after EOI (0xFF 0xD9)
 * - JPEG C2PA/JUMBF (APP11) & Facebook/Instagram FBMD markers
 * - PNG C2PA (caBX), AI generation prompts (parameters, workflow, prompt), trailing bytes after IEND
 * - WebP trailing bytes / unknown proprietary chunks
 * - GIF trailing bytes after 0x3B
 * - MP4/MOV/M4V hidden ISOBMFF boxes (c2pa, jumb, XMP_, uuid XMP, ©xyz GPS, com.android.*, com.apple.quicktime.*)
 */
object DeepTrailerScanner {

    fun scan(file: File, format: SupportedFormat): DeepScanResult {
        return try {
            when (format) {
                SupportedFormat.JPEG -> scanJpeg(file)
                SupportedFormat.PNG -> scanPng(file)
                SupportedFormat.WEBP -> scanWebp(file)
                SupportedFormat.GIF -> scanGif(file)
                SupportedFormat.MP4, SupportedFormat.MOV, SupportedFormat.M4V, SupportedFormat.THREE_GP,
                SupportedFormat.HEIC, SupportedFormat.AVIF, SupportedFormat.M4A ->
                    scanIsoBmff(file)
                else -> DeepScanResult()
            }
        } catch (_: Exception) {
            DeepScanResult()
        }
    }

    private fun scanJpeg(file: File): DeepScanResult {
        val fields = mutableListOf<MetadataField>()
        var trailingBytes = 0L
        var sawC2pa = false
        var sawFbmd = false
        var sawExtendedXmp = false

        BufferedInputStream(FileInputStream(file), 64 * 1024).use { input ->
            val b0 = input.read()
            val b1 = input.read()
            if (b0 != 0xFF || b1 != 0xD8) return DeepScanResult()

            var inScan = false
            while (!inScan) {
                val p = input.read()
                if (p == -1 || p != 0xFF) break
                var m = input.read()
                while (m == 0xFF) m = input.read()
                if (m == -1) break
                if (m == 0x00 || m == 0x01 || m in 0xD0..0xD9) {
                    if (m == 0xD9) break
                    continue
                }
                val lh = input.read()
                val ll = input.read()
                if (lh == -1 || ll == -1) break
                val len = (lh shl 8) or ll
                if (len < 2) break
                val payloadLen = len - 2
                val previewLen = minOf(payloadLen, 256)
                val preview = ByteArray(previewLen)
                var readTotal = 0
                while (readTotal < previewLen) {
                    val r = input.read(preview, readTotal, previewLen - readTotal)
                    if (r == -1) break
                    readTotal += r
                }
                val remaining = payloadLen - readTotal
                if (remaining > 0) skipQuietly(input, remaining.toLong())

                val previewStr = String(preview, 0, readTotal, Charsets.ISO_8859_1)
                when (m) {
                    0xEB -> sawC2pa = true // APP11 JUMBF / C2PA Content Credentials
                    0xED -> if (previewStr.contains("FBMD", ignoreCase = true)) sawFbmd = true
                    0xE1 -> {
                        if (previewStr.contains("xmp/extension", ignoreCase = true)) sawExtendedXmp = true
                        if (previewStr.contains("c2pa", ignoreCase = true)) sawC2pa = true
                    }
                    0xDA -> inScan = true
                }
            }

            if (inScan) {
                // Scan forward through entropy-coded data to locate the real EOI (0xFF 0xD9)
                var prev = input.read()
                var eoiFound = false
                val buf = ByteArray(32 * 1024)
                var sawEndInScan = false
                while (!sawEndInScan) {
                    val read = input.read(buf)
                    if (read == -1) break
                    for (i in 0 until read) {
                        val cur = buf[i].toInt() and 0xFF
                        if (prev == 0xFF && cur == 0xD9) {
                            eoiFound = true
                            // Count remaining bytes in this buffer + rest of stream
                            trailingBytes = (read - 1 - i).toLong()
                            val restBuf = ByteArray(32 * 1024)
                            while (true) {
                                val r = input.read(restBuf)
                                if (r == -1) break
                                trailingBytes += r
                            }
                            sawEndInScan = true
                            break
                        }
                        prev = cur
                    }
                }
                if (!eoiFound) trailingBytes = 0L
            }
        }

        if (sawC2pa) {
            fields.add(
                MetadataField(
                    source = "Deep Scan",
                    tag = "C2PA / JUMBF Credentials",
                    value = "Embedded provenance manifest (APP11)",
                    category = MetadataCategory.SOFTWARE,
                    isSensitive = true
                )
            )
        }
        if (sawFbmd) {
            fields.add(
                MetadataField(
                    source = "Deep Scan",
                    tag = "FBMD Social Tracker",
                    value = "Facebook/Instagram tracking identifier",
                    category = MetadataCategory.OTHER,
                    isSensitive = true
                )
            )
        }
        if (sawExtendedXmp) {
            fields.add(
                MetadataField(
                    source = "Deep Scan",
                    tag = "Extended XMP",
                    value = "Multi-segment XMP metadata packet",
                    category = MetadataCategory.OTHER,
                    isSensitive = true
                )
            )
        }
        val hasTrailer = trailingBytes > 4L
        if (hasTrailer) {
            fields.add(
                MetadataField(
                    source = "Deep Scan",
                    tag = "Hidden Motion/EOF Trailer",
                    value = "$trailingBytes trailing bytes after JPEG EOI",
                    category = MetadataCategory.OTHER,
                    isSensitive = true
                )
            )
        }
        return DeepScanResult(fields, hasTrailer, trailingBytes)
    }

    private fun scanPng(file: File): DeepScanResult {
        val fields = mutableListOf<MetadataField>()
        var trailingBytes = 0L
        var sawC2pa = false
        var sawAiPrompt = false

        BufferedInputStream(FileInputStream(file), 64 * 1024).use { input ->
            val header = ByteArray(8)
            if (!readFully(input, header)) return DeepScanResult()
            val lenBuf = ByteArray(4)
            val typeBuf = ByteArray(4)
            while (true) {
                if (!readFully(input, lenBuf)) break
                val chunkLen = ByteBuffer.wrap(lenBuf).order(ByteOrder.BIG_ENDIAN).int
                if (chunkLen < 0) break
                if (!readFully(input, typeBuf)) break
                val type = String(typeBuf, Charsets.ISO_8859_1)
                if (type == "caBX") sawC2pa = true
                if (type == "tEXt" || type == "iTXt" || type == "zTXt") {
                    val sampleSize = minOf(chunkLen, 64)
                    val sample = ByteArray(sampleSize)
                    val read = if (sampleSize > 0) input.read(sample) else 0
                    val key = String(sample, 0, maxOf(read, 0), Charsets.ISO_8859_1).lowercase()
                    if (key.startsWith("parameters") || key.startsWith("workflow") ||
                        key.startsWith("prompt") || key.contains("comfyui")
                    ) {
                        sawAiPrompt = true
                    }
                    val left = chunkLen - maxOf(read, 0) + 4L
                    if (left > 0) skipQuietly(input, left)
                } else {
                    skipQuietly(input, chunkLen.toLong() + 4L)
                }
                if (type == "IEND") {
                    val buf = ByteArray(16 * 1024)
                    while (true) {
                        val r = input.read(buf)
                        if (r == -1) break
                        trailingBytes += r
                    }
                    break
                }
            }
        }

        if (sawC2pa) {
            fields.add(
                MetadataField("Deep Scan", "C2PA Credentials (caBX)", "Embedded AI/camera provenance", MetadataCategory.SOFTWARE, isSensitive = true)
            )
        }
        if (sawAiPrompt) {
            fields.add(
                MetadataField("Deep Scan", "AI Generation Prompt", "Embedded prompt/workflow parameters", MetadataCategory.SOFTWARE, isSensitive = true)
            )
        }
        val hasTrailer = trailingBytes > 0L
        if (hasTrailer) {
            fields.add(
                MetadataField("Deep Scan", "Hidden Trailing Bytes", "$trailingBytes byte(s) after PNG IEND", MetadataCategory.OTHER, isSensitive = true)
            )
        }
        return DeepScanResult(fields, hasTrailer, trailingBytes)
    }

    private fun scanWebp(file: File): DeepScanResult {
        val fileLen = file.length()
        if (fileLen < 12L) return DeepScanResult()
        BufferedInputStream(FileInputStream(file), 4096).use { input ->
            val hdr = ByteArray(12)
            if (!readFully(input, hdr)) return DeepScanResult()
            val declaredRiffSize = ByteBuffer.wrap(hdr, 4, 4).order(ByteOrder.LITTLE_ENDIAN).int.toLong() and 0xFFFFFFFFL
            val expectedTotal = declaredRiffSize + 8L
            val trailing = (fileLen - expectedTotal).coerceAtLeast(0L)
            return if (trailing > 0L) {
                DeepScanResult(
                    fields = listOf(
                        MetadataField("Deep Scan", "Hidden RIFF Trailer", "$trailing trailing byte(s)", MetadataCategory.OTHER, isSensitive = true)
                    ),
                    hasHiddenTrailer = true,
                    trailingBytesCount = trailing
                )
            } else {
                DeepScanResult()
            }
        }
    }

    private fun scanGif(file: File): DeepScanResult {
        var trailingBytes = 0L
        BufferedInputStream(FileInputStream(file), 64 * 1024).use { input ->
            val header = ByteArray(13)
            if (!readFully(input, header)) return DeepScanResult()
            val sig = String(header, 0, 6, Charsets.US_ASCII)
            if (sig != "GIF87a" && sig != "GIF89a") return DeepScanResult()

            val packed = header[10].toInt() and 0xFF
            if ((packed and 0x80) != 0) {
                val gctSize = 3 * (1 shl ((packed and 0x07) + 1))
                skipQuietly(input, gctSize.toLong())
            }

            while (true) {
                val introducer = input.read()
                if (introducer == -1) break
                when (introducer) {
                    0x3B -> {
                        val buf = ByteArray(16 * 1024)
                        while (true) {
                            val r = input.read(buf)
                            if (r == -1) break
                            trailingBytes += r
                        }
                        break
                    }
                    0x2C -> {
                        val desc = ByteArray(9)
                        if (!readFully(input, desc)) break
                        val localPacked = desc[8].toInt() and 0xFF
                        if ((localPacked and 0x80) != 0) {
                            val lctSize = 3 * (1 shl ((localPacked and 0x07) + 1))
                            skipQuietly(input, lctSize.toLong())
                        }
                        if (input.read() == -1) break // LZW min code size
                        if (!skipGifSubBlocks(input)) break
                    }
                    0x21 -> {
                        val label = input.read()
                        if (label == -1) break
                        if (label == 0xFF) {
                            val blockSize = input.read()
                            if (blockSize == -1) break
                            val appIdBytes = ByteArray(blockSize)
                            if (!readFully(input, appIdBytes)) break
                            val appId = String(appIdBytes, Charsets.ISO_8859_1)
                            if (appId.startsWith("XMP Data")) {
                                ImageLosslessStripper.skipGifXmpData(input)
                            } else if (!skipGifSubBlocks(input)) {
                                break
                            }
                        } else {
                            if (!skipGifSubBlocks(input)) break
                        }
                    }
                    else -> break
                }
            }
        }
        return if (trailingBytes > 4L) {
            DeepScanResult(
                fields = listOf(
                    MetadataField("Deep Scan", "Hidden GIF Trailer", "$trailingBytes byte(s) after GIF trailer", MetadataCategory.OTHER, isSensitive = true)
                ),
                hasHiddenTrailer = true,
                trailingBytesCount = trailingBytes
            )
        } else {
            DeepScanResult()
        }
    }

    private fun skipGifSubBlocks(input: BufferedInputStream): Boolean {
        while (true) {
            val size = input.read()
            if (size == -1) return false
            if (size == 0) return true
            skipQuietly(input, size.toLong())
        }
    }

    private fun scanIsoBmff(file: File): DeepScanResult {
        val fields = mutableListOf<MetadataField>()
        val size = file.length()
        if (size < 16L) return DeepScanResult()

        // Scan top-level boxes (skipping mdat payload so even 2GB videos scan in <2ms!)
        java.io.RandomAccessFile(file, "r").use { raf ->
            var pos = 0L
            var guard = 0
            while (pos + 8L <= size && guard < 128) {
                guard++
                raf.seek(pos)
                var boxSize = raf.readInt().toLong() and 0xFFFFFFFFL
                val typeBytes = ByteArray(4)
                raf.readFully(typeBytes)
                val boxType = String(typeBytes, Charsets.ISO_8859_1)
                var headerSize = 8L
                if (boxSize == 1L && pos + 16L <= size) {
                    boxSize = raf.readLong()
                    headerSize = 16L
                } else if (boxSize == 0L) {
                    boxSize = size - pos
                }
                if (boxSize < headerSize || pos + boxSize > size) break

                when (boxType) {
                    "c2pa", "jumb" -> fields.add(
                        MetadataField("ISOBMFF", "C2PA Box ($boxType)", "Embedded provenance credentials", MetadataCategory.SOFTWARE, isSensitive = true)
                    )
                    "XMP_" -> fields.add(
                        MetadataField("ISOBMFF", "XMP Box", "Embedded XMP packet", MetadataCategory.OTHER, isSensitive = true)
                    )
                    "uuid" -> {
                        if (boxSize >= 24L) {
                            val uuid = ByteArray(16)
                            raf.readFully(uuid)
                            // Adobe XMP UUID: BE7ACFCB-97A9-42E8-9C71-999491E3AFAC
                            val xmpUuid = byteArrayOf(
                                0xBE.toByte(), 0x7A, 0xCF.toByte(), 0xCB.toByte(),
                                0x97.toByte(), 0xA9.toByte(), 0x42, 0xE8.toByte(),
                                0x9C.toByte(), 0x71, 0x99.toByte(), 0x94.toByte(),
                                0x91.toByte(), 0xE3.toByte(), 0xAF.toByte(), 0xAC.toByte()
                            )
                            if (uuid.contentEquals(xmpUuid)) {
                                fields.add(
                                    MetadataField("ISOBMFF", "XMP UUID Box", "Adobe XMP tracking metadata", MetadataCategory.OTHER, isSensitive = true)
                                )
                            }
                        }
                    }
                    "moov" -> {
                        // Scan small moov atom (<= 8 MB) for stealthy mobile markers without touching mdat
                        val moovPayload = boxSize - headerSize
                        if (moovPayload in 8L..(8L * 1024L * 1024L)) {
                            val data = ByteArray(moovPayload.toInt())
                            raf.readFully(data)
                            val str = String(data, Charsets.ISO_8859_1)
                            if (str.contains("\u00A9xyz") || str.contains("ISO6709")) {
                                fields.add(
                                    MetadataField("ISOBMFF", "GPS Atom (©xyz)", "Embedded ISO6709 coordinates", MetadataCategory.LOCATION, isSensitive = true)
                                )
                            }
                            if (str.contains("com.android.model") || str.contains("com.android.manufacturer")) {
                                fields.add(
                                    MetadataField("ISOBMFF", "Android Device Atom", "Phone model/manufacturer fingerprint", MetadataCategory.DEVICE, isSensitive = true)
                                )
                            }
                            if (str.contains("com.apple.quicktime.location")) {
                                fields.add(
                                    MetadataField("ISOBMFF", "Apple Location Atom", "QuickTime GPS metadata", MetadataCategory.LOCATION, isSensitive = true)
                                )
                            }
                            if (str.contains("c2pa", ignoreCase = true) || str.contains("aigc_info")) {
                                fields.add(
                                    MetadataField("ISOBMFF", "AI / C2PA Atom", "Provenance or AIGC tracking tag", MetadataCategory.SOFTWARE, isSensitive = true)
                                )
                            }
                        }
                    }
                }
                pos += boxSize
            }
        }

        return DeepScanResult(fields = fields.distinctBy { it.uniqueKey })
    }

    private fun readFully(input: java.io.InputStream, buf: ByteArray): Boolean {
        var offset = 0
        while (offset < buf.size) {
            val r = input.read(buf, offset, buf.size - offset)
            if (r == -1) return false
            offset += r
        }
        return true
    }

    private fun skipQuietly(input: java.io.InputStream, count: Long) {
        var rem = count
        val tmp = ByteArray(4096)
        while (rem > 0L) {
            val s = input.skip(rem)
            if (s > 0L) {
                rem -= s
            } else {
                val r = input.read(tmp, 0, minOf(rem, tmp.size.toLong()).toInt())
                if (r == -1) break
                rem -= r
            }
        }
    }
}
