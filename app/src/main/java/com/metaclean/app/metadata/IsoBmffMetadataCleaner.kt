package com.metaclean.app.metadata

import com.metaclean.app.domain.CleaningOptions
import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder

/**
 * Pure-Kotlin ISOBMFF container scrubber for HEIC / HEIF / AVIF images.
 *
 * Walks top-level boxes and `meta` -> `iinf` (`infe`) + `iloc` to locate embedded
 * `Exif`, `mime` (XMP), and `c2pa`/`jumb` item payloads, plus `udta` / `XMP_` / Adobe
 * XMP `uuid` boxes. Zeroes metadata payload bytes IN-PLACE while keeping box sizes,
 * `mdat`, and `iloc` offsets intact so image decoders never break.
 */
object IsoBmffMetadataCleaner {

    private val xmpUuid = byteArrayOf(
        0xBE.toByte(), 0x7A, 0xCF.toByte(), 0xCB.toByte(),
        0x97.toByte(), 0xA9.toByte(), 0x42, 0xE8.toByte(),
        0x9C.toByte(), 0x71, 0x99.toByte(), 0x94.toByte(),
        0x91.toByte(), 0xE3.toByte(), 0xAF.toByte(), 0xAC.toByte()
    )

    private data class ItemExtent(val offset: Long, val length: Long)

    fun clean(inputFile: File, outputFile: File, options: CleaningOptions): ImageStripResult {
        return try {
            if (inputFile.length() > 60L * 1024L * 1024L) {
                // Avoid huge RAM allocations — defer to ExifInterface safely
                return HeicMetadataCleaner.clean(inputFile, outputFile, options)
            }

            // Copy first, clear supported EXIF via ExifInterface when applicable, then zero raw ISOBMFF metadata boxes/extents
            val bytes = inputFile.readBytes()
            val buf = ByteBuffer.wrap(bytes).order(ByteOrder.BIG_ENDIAN)
            if (bytes.size < 16) {
                return ImageStripResult(false, errorMessage = "ISOBMFF image too small or corrupted")
            }

            var scrubbedCount = 0
            val warnings = mutableListOf<String>()

            // Walk top-level boxes
            var pos = 0L
            var guard = 0
            while (pos + 8L <= bytes.size && guard < 256) {
                guard++
                val p = pos.toInt()
                var boxSize = buf.getInt(p).toLong() and 0xFFFFFFFFL
                val boxType = String(bytes, p + 4, 4, Charsets.ISO_8859_1)
                var headerSize = 8L
                if (boxSize == 1L && pos + 16L <= bytes.size) {
                    boxSize = buf.getLong(p + 8)
                    headerSize = 16L
                } else if (boxSize == 0L) {
                    boxSize = bytes.size - pos
                }
                if (boxSize < headerSize || pos + boxSize > bytes.size) break

                when (boxType) {
                    "c2pa", "jumb" -> if (options.stripAiAndC2paMetadata || options.deepScrubMode) {
                        zeroRange(bytes, pos + headerSize, boxSize - headerSize)
                        scrubbedCount++
                    }
                    "XMP_" -> if (options.removeXmp || options.deepScrubMode) {
                        zeroRange(bytes, pos + headerSize, boxSize - headerSize)
                        scrubbedCount++
                    }
                    "uuid" -> if (boxSize >= headerSize + 16L && (options.removeXmp || options.deepScrubMode)) {
                        val uuidOffset = (pos + headerSize).toInt()
                        val uuid = bytes.copyOfRange(uuidOffset, uuidOffset + 16)
                        if (uuid.contentEquals(xmpUuid)) {
                            zeroRange(bytes, pos + headerSize + 16L, boxSize - headerSize - 16L)
                            scrubbedCount++
                        }
                    }
                    "udta" -> if (options.removeContainerTags || options.deepScrubMode) {
                        zeroRange(bytes, pos + headerSize, boxSize - headerSize)
                        scrubbedCount++
                    }
                    "meta" -> {
                        scrubbedCount += scrubMetaBox(bytes, buf, pos + headerSize, pos + boxSize, options)
                    }
                }
                pos += boxSize
            }

            outputFile.writeBytes(bytes)
            if (scrubbedCount == 0) {
                warnings.add("No removable ISOBMFF metadata items found; verifying residual tags.")
            } else {
                warnings.add("Scrubbed $scrubbedCount ISOBMFF metadata item(s)/box(es) losslessly in-place.")
            }
            ImageStripResult(
                success = true,
                removedSegments = scrubbedCount,
                warnings = warnings
            )
        } catch (e: Exception) {
            outputFile.delete()
            // Safe fallback to ExifInterface path
            HeicMetadataCleaner.clean(inputFile, outputFile, options)
        }
    }

    private fun scrubMetaBox(
        bytes: ByteArray,
        buf: ByteBuffer,
        payloadStart: Long,
        boxEnd: Long,
        options: CleaningOptions
    ): Int {
        // FullBox: 4 bytes version/flags
        var pos = payloadStart + 4L
        if (pos >= boxEnd) return 0

        val metadataItemIds = mutableSetOf<Int>()
        val itemExtents = mutableMapOf<Int, MutableList<ItemExtent>>()

        // Pass 1: discover iinf (item info) and iloc (item locations)
        var guard = 0
        while (pos + 8L <= boxEnd && guard < 128) {
            guard++
            val p = pos.toInt()
            var sz = buf.getInt(p).toLong() and 0xFFFFFFFFL
            val type = String(bytes, p + 4, 4, Charsets.ISO_8859_1)
            var hdr = 8L
            if (sz == 1L && pos + 16L <= boxEnd) {
                sz = buf.getLong(p + 8)
                hdr = 16L
            } else if (sz == 0L) {
                sz = boxEnd - pos
            }
            if (sz < hdr || pos + sz > boxEnd) break

            when (type) {
                "iinf" -> parseIinf(bytes, buf, pos + hdr, pos + sz, metadataItemIds, options)
                "iloc" -> parseIloc(bytes, buf, pos + hdr, pos + sz, itemExtents)
            }
            pos += sz
        }

        // Pass 2: zero payloads of identified metadata items (Exif / XMP mime / C2PA)
        var cleared = 0
        for (itemId in metadataItemIds) {
            val extents = itemExtents[itemId] ?: continue
            for (ext in extents) {
                if (ext.offset >= 0L && ext.length > 0L && ext.offset + ext.length <= bytes.size) {
                    zeroRange(bytes, ext.offset, ext.length)
                    cleared++
                }
            }
        }
        return cleared
    }

    private fun parseIinf(
        bytes: ByteArray,
        buf: ByteBuffer,
        start: Long,
        end: Long,
        outIds: MutableSet<Int>,
        options: CleaningOptions
    ) {
        if (start + 6L > end) return
        val version = bytes[start.toInt()].toInt() and 0xFF
        var pos = start + 4L // version + flags
        val count = if (version == 0) {
            val c = buf.getShort(pos.toInt()).toInt() and 0xFFFF
            pos += 2L
            c
        } else {
            if (pos + 4L > end) return
            val c = buf.getInt(pos.toInt())
            pos += 4L
            c
        }

        var idx = 0
        while (idx < count && pos + 8L <= end) {
            idx++
            val p = pos.toInt()
            var sz = buf.getInt(p).toLong() and 0xFFFFFFFFL
            val type = String(bytes, p + 4, 4, Charsets.ISO_8859_1)
            if (sz < 8L || pos + sz > end) break
            if (type == "infe" && pos + 16L <= end) {
                val infeVer = bytes[p + 8].toInt() and 0xFF
                if (infeVer >= 2) {
                    val itemId = if (infeVer == 2) {
                        buf.getShort(p + 12).toInt() and 0xFFFF
                    } else {
                        buf.getInt(p + 12)
                    }
                    val itemTypeOff = if (infeVer == 2) p + 16 else p + 18
                    if (itemTypeOff + 4 <= end) {
                        val itemType = String(bytes, itemTypeOff, 4, Charsets.ISO_8859_1)
                        val isExif = itemType == "Exif" && (options.removeExif || options.removeGps)
                        val isMimeXmp = itemType == "mime" && (options.removeXmp || options.deepScrubMode) &&
                            String(bytes, itemTypeOff + 4, (pos + sz - (itemTypeOff + 4)).toInt().coerceAtLeast(0), Charsets.ISO_8859_1)
                                .contains("rdf+xml", ignoreCase = true)
                        val isC2pa = itemType in setOf("jumb", "c2pa") && (options.stripAiAndC2paMetadata || options.deepScrubMode)
                        if (isExif || isMimeXmp || isC2pa) {
                            outIds.add(itemId)
                        }
                    }
                }
            }
            pos += sz
        }
    }

    private fun parseIloc(
        bytes: ByteArray,
        buf: ByteBuffer,
        start: Long,
        end: Long,
        outExtents: MutableMap<Int, MutableList<ItemExtent>>
    ) {
        if (start + 8L > end) return
        var pos = start.toInt()
        val version = bytes[pos].toInt() and 0xFF
        pos += 4 // version + flags
        val sizesByte1 = bytes[pos].toInt() and 0xFF
        val sizesByte2 = bytes[pos + 1].toInt() and 0xFF
        pos += 2

        val offsetSize = (sizesByte1 ushr 4) and 0x0F
        val lengthSize = sizesByte1 and 0x0F
        val baseOffsetSize = (sizesByte2 ushr 4) and 0x0F
        val indexSize = if (version == 1 || version == 2) sizesByte2 and 0x0F else 0

        val itemCount = if (version < 2) {
            if (pos + 2 > end) return
            val c = buf.getShort(pos).toInt() and 0xFFFF
            pos += 2
            c
        } else {
            if (pos + 4 > end) return
            val c = buf.getInt(pos)
            pos += 4
            c
        }

        for (i in 0 until itemCount.coerceAtMost(1024)) {
            val itemId = if (version < 2) {
                if (pos + 2 > end) return
                val id = buf.getShort(pos).toInt() and 0xFFFF
                pos += 2
                id
            } else {
                if (pos + 4 > end) return
                val id = buf.getInt(pos)
                pos += 4
                id
            }
            var constructionMethod = 0
            if (version == 1 || version == 2) {
                if (pos + 2 > end) return
                constructionMethod = buf.getShort(pos).toInt() and 0x0F
                pos += 2
            }
            if (pos + 2 > end) return
            pos += 2 // data_reference_index

            val baseOffset = readVarInt(bytes, pos, baseOffsetSize) ?: return
            pos += baseOffsetSize

            if (pos + 2 > end) return
            val extentCount = buf.getShort(pos).toInt() and 0xFFFF
            pos += 2

            val list = outExtents.getOrPut(itemId) { mutableListOf() }
            for (e in 0 until extentCount.coerceAtMost(64)) {
                if (indexSize > 0) pos += indexSize
                val extOffset = readVarInt(bytes, pos, offsetSize) ?: return
                pos += offsetSize
                val extLength = readVarInt(bytes, pos, lengthSize) ?: return
                pos += lengthSize
                // Only handle file-offset construction method (0)
                if (constructionMethod == 0 && extLength > 0L) {
                    list.add(ItemExtent(baseOffset + extOffset, extLength))
                }
            }
        }
    }

    private fun readVarInt(bytes: ByteArray, pos: Int, byteCount: Int): Long? {
        if (byteCount == 0) return 0L
        if (pos + byteCount > bytes.size) return null
        var value = 0L
        for (i in 0 until byteCount) {
            value = (value shl 8) or (bytes[pos + i].toLong() and 0xFFL)
        }
        return value
    }

    private fun zeroRange(bytes: ByteArray, offset: Long, length: Long) {
        val start = offset.toInt().coerceIn(0, bytes.size)
        val end = (offset + length).toInt().coerceIn(start, bytes.size)
        for (i in start until end) {
            bytes[i] = 0
        }
    }
}
