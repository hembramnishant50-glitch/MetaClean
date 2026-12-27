package com.metaclean.app.metadata

import com.metaclean.app.domain.MetadataCategory
import com.metaclean.app.domain.MetadataField
import java.io.File

data class PdfCleanResult(
    val success: Boolean,
    val removedCount: Int = 0,
    val warnings: List<String> = emptyList(),
    val errorMessage: String? = null
)

/**
 * Pure-Kotlin offline PDF metadata scrubber.
 * Inspects and overwrites identifying /Info dictionary string values and embedded
 * XMP packets (<x:xmpmeta>...</x:xmpmeta>) IN-PLACE preserving exact byte lengths
 * so PDF cross-reference (`xref`) tables remain 100% valid without external PDF libraries.
 */
object PdfMetadataCleaner {

    private val infoKeys = listOf(
        "Author", "Creator", "Producer", "Title", "Subject",
        "Keywords", "CreationDate", "ModDate", "Trapped"
    )

    private val infoKeyRegex = Regex("/(${infoKeys.joinToString("|")})\\s*\\(([^\\\\)]*(?:\\\\.[^\\\\)]*)*)\\)")
    private val infoHexRegex = Regex("/(${infoKeys.joinToString("|")})\\s*<([0-9A-Fa-f\\s]+)>")
    private val xmpBlockRegex = Regex("<x:xmpmeta[\\s\\S]*?</x:xmpmeta>")
    private val annotRegex = Regex("/Type\\s*/Annot\\b")

    fun inspect(file: File): Pair<List<MetadataField>, List<String>> {
        val warnings = mutableListOf<String>()
        if (!file.exists() || file.length() > 40L * 1024L * 1024L) {
            if (file.length() > 40L * 1024L * 1024L) {
                warnings.add("PDF larger than 40 MB skipped for in-memory inspection.")
            }
            return emptyList<MetadataField>() to warnings
        }
        val text = String(file.readBytes(), Charsets.ISO_8859_1)
        if (!text.startsWith("%PDF-")) {
            return emptyList<MetadataField>() to listOf("Invalid PDF header.")
        }

        val fields = LinkedHashMap<String, MetadataField>()
        for (m in infoKeyRegex.findAll(text)) {
            val key = m.groupValues[1]
            val raw = m.groupValues[2].trim()
            if (raw.isNotEmpty() && raw.any { it != ' ' }) {
                val field = MetadataClassifier.classify("PDF Info", key, raw)
                fields.putIfAbsent(field.uniqueKey, field)
            }
        }
        for (m in infoHexRegex.findAll(text)) {
            val key = m.groupValues[1]
            val hex = m.groupValues[2].replace(Regex("\\s+"), "")
            val decoded = decodePdfHexString(hex).trim()
            if (decoded.isNotEmpty() && decoded.any { it != ' ' && it != '\u0000' }) {
                val field = MetadataClassifier.classify("PDF Info", key, decoded)
                fields.putIfAbsent(field.uniqueKey, field)
            }
        }
        if (xmpBlockRegex.containsMatchIn(text)) {
            fields["PDF XMP:XMP Packet"] = MetadataField(
                source = "PDF XMP",
                tag = "XMP Packet",
                value = "Embedded XML provenance metadata",
                category = MetadataCategory.SOFTWARE,
                isSensitive = true
            )
        }
        val annotCount = annotRegex.findAll(text).count()
        if (annotCount > 0) {
            warnings.add("Detected $annotCount annotation/comment object(s) (not modified to preserve layout).")
        }
        return fields.values.toList() to warnings
    }

    fun clean(inputFile: File, outputFile: File): PdfCleanResult {
        return try {
            if (inputFile.length() > 40L * 1024L * 1024L) {
                return PdfCleanResult(
                    success = false,
                    errorMessage = "PDF larger than 40 MB is not supported for safe in-place cleaning."
                )
            }
            val bytes = inputFile.readBytes()
            val text = String(bytes, Charsets.ISO_8859_1)
            if (!text.startsWith("%PDF-")) {
                return PdfCleanResult(false, errorMessage = "Invalid PDF signature")
            }

            var removed = 0
            // Blank literal string values inside /Info keys with spaces (exact same byte length!)
            for (m in infoKeyRegex.findAll(text)) {
                val inner = m.groups[2] ?: continue
                if (inner.value.isNotEmpty() && inner.value.any { it != ' ' }) {
                    for (i in inner.range) {
                        bytes[i] = ' '.code.toByte()
                    }
                    removed++
                }
            }
            // Blank hex string values inside /Info keys with ASCII '20' space bytes (exact same byte length!)
            for (m in infoHexRegex.findAll(text)) {
                val inner = m.groups[2] ?: continue
                val raw = inner.value
                val stripped = raw.replace(Regex("\\s+"), "")
                val decoded = decodePdfHexString(stripped)
                if (decoded.isNotEmpty() && decoded.any { it != ' ' && it != '\u0000' }) {
                    for (i in inner.range) {
                        val b = bytes[i].toInt() and 0xFF
                        if (b != ' '.code && b != '\n'.code && b != '\r'.code && b != '\t'.code) {
                            bytes[i] = '0'.code.toByte()
                        }
                    }
                    removed++
                }
            }
            // Blank embedded XMP XML blocks with spaces (exact same byte length — preserves xref!)
            for (m in xmpBlockRegex.findAll(text)) {
                for (i in m.range) {
                    bytes[i] = ' '.code.toByte()
                }
                removed++
            }

            outputFile.writeBytes(bytes)
            val warnings = mutableListOf<String>()
            if (text.contains("/ObjStm") && removed == 0) {
                warnings.add("Compressed PDF object streams (/ObjStm) are preserved untouched; verify if metadata was deflated inside.")
            }
            PdfCleanResult(success = true, removedCount = removed, warnings = warnings)
        } catch (e: Exception) {
            outputFile.delete()
            PdfCleanResult(
                success = false,
                errorMessage = "PDF cleaning failed safely: ${e.message ?: "I/O error"}"
            )
        }
    }

    private fun decodePdfHexString(hex: String): String {
        val padded = if (hex.length % 2 == 1) "${hex}0" else hex
        val out = ByteArray(padded.length / 2)
        for (i in out.indices) {
            val v = padded.substring(i * 2, i * 2 + 2).toIntOrNull(16) ?: 0
            out[i] = v.toByte()
        }
        return if (out.size >= 2 && out[0] == 0xFE.toByte() && out[1] == 0xFF.toByte()) {
            String(out, 2, out.size - 2, Charsets.UTF_16BE)
        } else {
            String(out, Charsets.ISO_8859_1)
        }
    }
}
