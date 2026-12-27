package com.metaclean.app

import com.metaclean.app.domain.CleaningBatchSummary
import com.metaclean.app.domain.CleaningItemResult
import com.metaclean.app.domain.CleaningMode
import com.metaclean.app.domain.CleaningOptions
import com.metaclean.app.domain.ItemResultStatus
import com.metaclean.app.domain.MediaType
import com.metaclean.app.domain.MetadataCategory
import com.metaclean.app.domain.RiskLevel
import com.metaclean.app.domain.SupportedFormat
import com.metaclean.app.metadata.DeepTrailerScanner
import com.metaclean.app.metadata.ImageLosslessStripper
import com.metaclean.app.metadata.MetadataClassifier
import com.metaclean.app.metadata.PrivacyRiskAnalyzer
import com.metaclean.app.metadata.VideoMetadataCleaner
import com.metaclean.app.processing.ReportFormatter
import com.metaclean.app.utils.FormatUtils
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.ByteArrayOutputStream
import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.zip.CRC32

class MetaCleanEngineTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    // -------------------------------------------------------------------------
    // Format Detection Tests
    // -------------------------------------------------------------------------
    @Test
    fun detectFormatsByMagicBytesAndExtensions() {
        assertEquals(SupportedFormat.JPEG, SupportedFormat.detectFromHeader(byteArrayOf(0xFF.toByte(), 0xD8.toByte(), 0xFF.toByte(), 0xE0.toByte()), "fake.txt", null))
        assertEquals(SupportedFormat.PNG, SupportedFormat.detectFromHeader(byteArrayOf(0x89.toByte(), 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A), "image.bin", null))
        assertEquals(SupportedFormat.WEBP, SupportedFormat.detectFromHeader("RIFF\u0000\u0000\u0000\u0000WEBP".toByteArray(Charsets.ISO_8859_1), "x", null))
        assertEquals(SupportedFormat.GIF, SupportedFormat.detectFromHeader("GIF89a".toByteArray(Charsets.ISO_8859_1), "x", null))
        assertEquals(SupportedFormat.TIFF, SupportedFormat.detectFromHeader(byteArrayOf('I'.code.toByte(), 'I'.code.toByte(), 0x2A, 0x00), "x", null))
        assertEquals(SupportedFormat.AVI, SupportedFormat.detectFromHeader("RIFF\u0000\u0000\u0000\u0000AVI ".toByteArray(Charsets.ISO_8859_1), "x", null))
        assertEquals(SupportedFormat.MP4, SupportedFormat.detectFromHeader("\u0000\u0000\u0000\u0018ftypisom".toByteArray(Charsets.ISO_8859_1), "video.mp4", null))
        assertEquals(SupportedFormat.MOV, SupportedFormat.detectFromHeader("\u0000\u0000\u0000\u0014ftypqt  ".toByteArray(Charsets.ISO_8859_1), "clip.mov", null))
        assertEquals(SupportedFormat.HEIC, SupportedFormat.detectFromHeader("\u0000\u0000\u0000\u0018ftypheic".toByteArray(Charsets.ISO_8859_1), "photo.heic", null))
        assertEquals(SupportedFormat.MKV, SupportedFormat.detectFromHeader(byteArrayOf(0x1A, 0x45, 0xDF.toByte(), 0xA3.toByte()), "movie.mkv", null))
        assertEquals(SupportedFormat.WEBM, SupportedFormat.detectFromHeader(byteArrayOf(0x1A, 0x45, 0xDF.toByte(), 0xA3.toByte()), "clip.webm", null))
        assertEquals(SupportedFormat.THREE_GP, SupportedFormat.detectFromHeader("\u0000\u0000\u0000\u0014ftyp3gp4".toByteArray(Charsets.ISO_8859_1), "old.3gp", null))
        assertEquals(SupportedFormat.M4V, SupportedFormat.detectFromHeader("\u0000\u0000\u0000\u0014ftypM4V ".toByteArray(Charsets.ISO_8859_1), "home.m4v", null))
        assertNull(SupportedFormat.detectFromHeader("HELLO WORLD".toByteArray(), "notes.txt", "text/plain"))
    }

    // -------------------------------------------------------------------------
    // JPEG Lossless Stripping Tests
    // -------------------------------------------------------------------------
    @Test
    fun jpegStripsExifXmpIptcCommentAndPreservesIccAndScanData() {
        val scanData = byteArrayOf(0x12, 0x34, 0x56, 0x78, 0xFF.toByte(), 0xD9.toByte())
        val iccPayload = "ICC_PROFILE\u0000\u0001\u0001dummyicc".toByteArray(Charsets.ISO_8859_1)
        val exifPayload = "Exif\u0000\u0000GPS_SECRET_DATA".toByteArray(Charsets.ISO_8859_1)
        val xmpPayload = "http://ns.adobe.com/xap/1.0/\u0000<x:xmpmeta>Author</x:xmpmeta>".toByteArray(Charsets.ISO_8859_1)
        val iptcPayload = "Photoshop 3.0\u0000Copyright".toByteArray(Charsets.ISO_8859_1)
        val comPayload = "Secret camera comment".toByteArray(Charsets.ISO_8859_1)

        val jpeg = ByteArrayOutputStream().apply {
            write(0xFF); write(0xD8) // SOI
            writeJpegSegment(this, 0xE1, exifPayload)
            writeJpegSegment(this, 0xE1, xmpPayload)
            writeJpegSegment(this, 0xE2, iccPayload)
            writeJpegSegment(this, 0xED, iptcPayload)
            writeJpegSegment(this, 0xFE, comPayload)
            writeJpegSegment(this, 0xDA, byteArrayOf(0x01, 0x01, 0x00, 0x00, 0x3F, 0x00)) // SOS
            write(scanData)
        }.toByteArray()

        val input = tempFolder.newFile("in.jpg").apply { writeBytes(jpeg) }
        val output = File(tempFolder.root, "out.jpg")
        val opts = CleaningOptions(preserveColorProfile = true, keepOrientation = false)

        val result = ImageLosslessStripper.strip(input, output, SupportedFormat.JPEG, opts)
        assertTrue(result.success)
        assertEquals(4, result.removedSegments)

        val outBytes = output.readBytes()
        val outStr = String(outBytes, Charsets.ISO_8859_1)
        assertFalse(outStr.contains("GPS_SECRET_DATA"))
        assertFalse(outStr.contains("Author"))
        assertFalse(outStr.contains("Copyright"))
        assertFalse(outStr.contains("Secret camera comment"))
        assertTrue(outStr.contains("ICC_PROFILE"))
        // Scan data preserved byte-for-byte at end
        assertArrayEquals(scanData, outBytes.copyOfRange(outBytes.size - scanData.size, outBytes.size))
    }

    @Test
    fun jpegPreservesMinimalOrientationTagOnly() {
        val jpeg = ByteArrayOutputStream().apply {
            write(0xFF); write(0xD8)
            writeJpegSegment(this, 0xE1, "Exif\u0000\u0000GPS_AND_SERIAL".toByteArray(Charsets.ISO_8859_1))
            writeJpegSegment(this, 0xDA, byteArrayOf(0x01, 0x01, 0x00, 0x00, 0x3F, 0x00))
            write(byteArrayOf(0xAA.toByte(), 0xBB.toByte(), 0xFF.toByte(), 0xD9.toByte()))
        }.toByteArray()

        val input = tempFolder.newFile("rot.jpg").apply { writeBytes(jpeg) }
        val output = File(tempFolder.root, "rot_clean.jpg")
        val res = ImageLosslessStripper.strip(
            input,
            output,
            SupportedFormat.JPEG,
            CleaningOptions(keepOrientation = true),
            originalOrientation = 6
        )
        assertTrue(res.success)
        val outStr = String(output.readBytes(), Charsets.ISO_8859_1)
        assertFalse(outStr.contains("GPS_AND_SERIAL"))
        assertTrue(outStr.contains("Exif\u0000\u0000"))
    }

    @Test
    fun corruptedJpegReturnsFailureSafely() {
        val input = tempFolder.newFile("bad.jpg").apply { writeBytes(byteArrayOf(0x00, 0x01, 0x02, 0x03)) }
        val output = File(tempFolder.root, "bad_out.jpg")
        val res = ImageLosslessStripper.strip(input, output, SupportedFormat.JPEG, CleaningOptions())
        assertFalse(res.success)
        assertNotNull(res.errorMessage)
    }

    // -------------------------------------------------------------------------
    // PNG Lossless Stripping Tests
    // -------------------------------------------------------------------------
    @Test
    fun pngStripsMetadataChunksAndPreservesImageChunks() {
        val png = ByteArrayOutputStream().apply {
            write(byteArrayOf(0x89.toByte(), 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A))
            writePngChunk(this, "IHDR", ByteArray(13))
            writePngChunk(this, "tEXt", "Author\u0000Jane Doe".toByteArray(Charsets.ISO_8859_1))
            writePngChunk(this, "iTXt", "XML:com.adobe.xmp\u0000Secret".toByteArray(Charsets.ISO_8859_1))
            writePngChunk(this, "eXIf", "GPS_DATA".toByteArray(Charsets.ISO_8859_1))
            writePngChunk(this, "tIME", byteArrayOf(0x07, 0xEA.toByte(), 1, 1, 0, 0, 0))
            writePngChunk(this, "IDAT", byteArrayOf(1, 2, 3, 4, 5, 6, 7, 8))
            writePngChunk(this, "IEND", ByteArray(0))
        }.toByteArray()

        val input = tempFolder.newFile("in.png").apply { writeBytes(png) }
        val output = File(tempFolder.root, "out.png")
        val res = ImageLosslessStripper.strip(input, output, SupportedFormat.PNG, CleaningOptions())

        assertTrue(res.success)
        assertEquals(4, res.removedSegments)
        val outStr = String(output.readBytes(), Charsets.ISO_8859_1)
        assertTrue(outStr.contains("IHDR"))
        assertTrue(outStr.contains("IDAT"))
        assertTrue(outStr.contains("IEND"))
        assertFalse(outStr.contains("Jane Doe"))
        assertFalse(outStr.contains("GPS_DATA"))
        assertFalse(outStr.contains("tEXt"))
        assertFalse(outStr.contains("iTXt"))
        assertFalse(outStr.contains("eXIf"))
        assertFalse(outStr.contains("tIME"))
    }

    // -------------------------------------------------------------------------
    // WebP Lossless Stripping Tests
    // -------------------------------------------------------------------------
    @Test
    fun webpStripsExifXmpAndUpdatesVp8xFlagsAndRiffSize() {
        val vp8x = ByteArray(10).apply {
            // Set EXIF (bit 3 = 0x08) and XMP (bit 2 = 0x04) and ICC (bit 5 = 0x20)
            this[0] = (0x08 or 0x04 or 0x20).toByte()
        }
        val imageData = byteArrayOf(10, 20, 30, 40, 50)
        val exifData = "EXIF_SECRET_LOCATION".toByteArray(Charsets.ISO_8859_1)
        val xmpData = "<xmp>EditingTool</xmp>".toByteArray(Charsets.ISO_8859_1)

        val body = ByteArrayOutputStream().apply {
            write("WEBP".toByteArray(Charsets.US_ASCII))
            writeWebpChunk(this, "VP8X", vp8x)
            writeWebpChunk(this, "VP8L", imageData)
            writeWebpChunk(this, "EXIF", exifData)
            writeWebpChunk(this, "XMP ", xmpData)
        }.toByteArray()

        val webp = ByteArrayOutputStream().apply {
            write("RIFF".toByteArray(Charsets.US_ASCII))
            write(ByteBuffer.allocate(4).order(ByteOrder.LITTLE_ENDIAN).putInt(body.size).array())
            write(body)
        }.toByteArray()

        val input = tempFolder.newFile("in.webp").apply { writeBytes(webp) }
        val output = File(tempFolder.root, "out.webp")
        val res = ImageLosslessStripper.strip(input, output, SupportedFormat.WEBP, CleaningOptions(preserveColorProfile = true))

        assertTrue(res.success)
        assertEquals(2, res.removedSegments)
        val out = output.readBytes()
        val declaredSize = ByteBuffer.wrap(out, 4, 4).order(ByteOrder.LITTLE_ENDIAN).int
        assertEquals(out.size - 8, declaredSize)

        // VP8X flags should have EXIF (0x08) & XMP (0x04) cleared, ICC (0x20) preserved!
        val flags = out[20].toInt() and 0xFF
        assertEquals(0, flags and 0x08)
        assertEquals(0, flags and 0x04)
        assertTrue((flags and 0x20) != 0)

        val outStr = String(out, Charsets.ISO_8859_1)
        assertFalse(outStr.contains("EXIF_SECRET_LOCATION"))
        assertFalse(outStr.contains("EditingTool"))
    }

    // -------------------------------------------------------------------------
    // GIF Lossless Stripping Tests
    // -------------------------------------------------------------------------
    @Test
    fun gifStripsCommentAndPreservesNetscapeLoop() {
        val comment = "Creator: SecretApp"
        val gif = ByteArrayOutputStream().apply {
            write("GIF89a".toByteArray(Charsets.US_ASCII))
            // LSD (width=1, height=1, no GCT)
            write(byteArrayOf(1, 0, 1, 0, 0, 0, 0))
            // NETSCAPE2.0 looping extension (must keep)
            write(byteArrayOf(0x21, 0xFF.toByte(), 11))
            write("NETSCAPE2.0".toByteArray(Charsets.ISO_8859_1))
            write(byteArrayOf(3, 1, 0, 0, 0))
            // Comment extension (must strip)
            write(byteArrayOf(0x21, 0xFE.toByte(), comment.length.toByte()))
            write(comment.toByteArray(Charsets.ISO_8859_1))
            write(0)
            // Trailer
            write(0x3B)
        }.toByteArray()

        val input = tempFolder.newFile("in.gif").apply { writeBytes(gif) }
        val output = File(tempFolder.root, "out.gif")
        val res = ImageLosslessStripper.strip(input, output, SupportedFormat.GIF, CleaningOptions())

        assertTrue(res.success)
        assertEquals(1, res.removedSegments)
        val outStr = String(output.readBytes(), Charsets.ISO_8859_1)
        assertTrue(outStr.contains("NETSCAPE2.0"))
        assertFalse(outStr.contains("SecretApp"))
        assertEquals(0x3B.toByte(), output.readBytes().last())
    }

    // -------------------------------------------------------------------------
    // TIFF Safe IFD Scrubbing Tests
    // -------------------------------------------------------------------------
    @Test
    fun tiffStripsIdentifyingTagsAndRefusesBigTiff() {
        val makeBytes = "SecretCam\u0000".toByteArray(Charsets.US_ASCII)
        val tiffBuf = ByteBuffer.allocate(128).order(ByteOrder.LITTLE_ENDIAN)
        tiffBuf.put('I'.code.toByte()); tiffBuf.put('I'.code.toByte())
        tiffBuf.putShort(42)
        tiffBuf.putInt(8) // IFD0 offset
        // 2 entries: ImageWidth (0x0100) and Make (0x010F)
        tiffBuf.putShort(2)
        // ImageWidth = 100
        tiffBuf.putShort(0x0100); tiffBuf.putShort(4); tiffBuf.putInt(1); tiffBuf.putInt(100)
        // Make pointer at offset 64
        tiffBuf.putShort(0x010F); tiffBuf.putShort(2); tiffBuf.putInt(makeBytes.size); tiffBuf.putInt(64)
        // Next IFD = 0
        tiffBuf.putInt(0)
        tiffBuf.position(64)
        tiffBuf.put(makeBytes)

        val input = tempFolder.newFile("in.tif").apply { writeBytes(tiffBuf.array()) }
        val output = File(tempFolder.root, "out.tif")
        val res = ImageLosslessStripper.strip(input, output, SupportedFormat.TIFF, CleaningOptions())
        assertTrue(res.success)
        assertEquals(1, res.removedSegments)
        val outBytes = output.readBytes()
        assertFalse(String(outBytes, Charsets.ISO_8859_1).contains("SecretCam"))
        // ImageWidth entry preserved
        val outBuf = ByteBuffer.wrap(outBytes).order(ByteOrder.LITTLE_ENDIAN)
        assertEquals(1, outBuf.getShort(8).toInt())
        assertEquals(0x0100, outBuf.getShort(10).toInt())

        // BigTIFF must be safely rejected
        val bigTiff = tempFolder.newFile("big.tif").apply {
            writeBytes(byteArrayOf('I'.code.toByte(), 'I'.code.toByte(), 43, 0, 8, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0))
        }
        val bigOut = File(tempFolder.root, "big_out.tif")
        val bigRes = ImageLosslessStripper.strip(bigTiff, bigOut, SupportedFormat.TIFF, CleaningOptions())
        assertFalse(bigRes.success)
        assertTrue(bigRes.errorMessage!!.contains("BigTIFF"))
    }

    // -------------------------------------------------------------------------
    // Video FFmpeg Remux Args Tests
    // -------------------------------------------------------------------------
    @Test
    fun videoRemuxUsesStreamCopyAndStripsAllMetadata() {
        val args = VideoMetadataCleaner.buildRemuxArgs(
            inputFile = File("/tmp/in.mp4"),
            outputFile = File("/tmp/out.mp4"),
            format = SupportedFormat.MP4,
            includeSubtitles = true
        ).toList()

        assertTrue(args.contains("-c"))
        assertEquals("copy", args[args.indexOf("-c") + 1])
        assertTrue(args.contains("-map_metadata"))
        assertEquals("-1", args[args.indexOf("-map_metadata") + 1])
        assertTrue(args.contains("-map_chapters"))
        assertEquals("-1", args[args.indexOf("-map_chapters") + 1])
        assertTrue(args.contains("-dn"))
        assertTrue(args.contains("+bitexact"))
        assertTrue(args.contains("+faststart"))
        assertTrue(args.contains("0:s?"))
    }

    // -------------------------------------------------------------------------
    // Utils, Classification, Duplicate Filenames, Report Formatter Tests
    // -------------------------------------------------------------------------
    @Test
    fun duplicateFilenamesAndSuffixSanitization() {
        assertEquals("photo_clean.jpg", FormatUtils.buildCleanedFileName("photo.jpg", "_clean"))
        assertEquals("photo_clean.jpg", FormatUtils.buildCleanedFileName("photo.jpg", "_clean/:*"))
        assertEquals("archive_clean", FormatUtils.buildCleanedFileName("archive", "_clean"))
        assertEquals(
            "photo_clean (1).jpg",
            FormatUtils.resolveDuplicateName("photo_clean.jpg", setOf("photo_clean.jpg"))
        )
        assertEquals(
            "photo_clean (2).jpg",
            FormatUtils.resolveDuplicateName("photo_clean.jpg", setOf("photo_clean.jpg", "photo_clean (1).jpg"))
        )
    }

    @Test
    fun metadataClassifierGroupsCorrectly() {
        val gps = MetadataClassifier.classify("GPS", "GPS Latitude", "12.9716 N")
        assertEquals(MetadataCategory.LOCATION, gps.category)
        assertTrue(gps.isSensitive)

        val cam = MetadataClassifier.classify("Exif IFD0", "Model", "Pixel 9 Pro")
        assertEquals(MetadataCategory.CAMERA, cam.category)

        val dt = MetadataClassifier.classify("Exif SubIFD", "Date/Time Original", "2026:05:10 14:22:00")
        assertEquals(MetadataCategory.DATE_TIME, dt.category)

        val dev = MetadataClassifier.classify("Exif SubIFD", "Body Serial Number", "ABC123456")
        assertEquals(MetadataCategory.DEVICE, dev.category)
        assertTrue(dev.isSensitive)

        val sw = MetadataClassifier.classify("Container", "encoder", "Lavf60.16.100")
        assertEquals(MetadataCategory.SOFTWARE, sw.category)
        assertTrue(MetadataClassifier.isEncoderArtifactOnly(sw))

        val genericHandler = MetadataClassifier.classify("Stream #0 (video)", "handler_name", "VideoHandler")
        assertTrue(MetadataClassifier.isEncoderArtifactOnly(genericHandler))
        val genericAudioHandler = MetadataClassifier.classify("Stream #1 (audio)", "handler_name", "SoundHandler")
        assertTrue(MetadataClassifier.isEncoderArtifactOnly(genericAudioHandler))

        val customHandler = MetadataClassifier.classify("Stream #0 (video)", "handler_name", "Core Media Video")
        assertFalse(MetadataClassifier.isEncoderArtifactOnly(customHandler))
    }

    @Test
    fun reportFormatterProducesReadableSummary() {
        val summary = CleaningBatchSummary(
            batchId = "12345678-abcd",
            startedAtMs = 1_700_000_000_000L,
            finishedAtMs = 1_700_000_005_000L,
            mode = CleaningMode.SAFE_COPY,
            destinationTreeUri = "content://dest",
            destinationLabel = "CleanedMedia",
            totalCount = 1,
            successCount = 1,
            partialCount = 0,
            skippedCount = 0,
            failedCount = 0,
            cancelled = false,
            originalTotalBytes = 2048L,
            cleanedTotalBytes = 1536L,
            totalFieldsRemoved = 5,
            items = listOf(
                CleaningItemResult(
                    sourceUri = "content://src/1",
                    outputUri = "content://dest/1",
                    fileName = "vacation.jpg",
                    outputFileName = "vacation_clean.jpg",
                    mediaType = MediaType.IMAGE,
                    formatName = "JPG",
                    status = ItemResultStatus.SUCCESS,
                    originalSizeBytes = 2048L,
                    cleanedSizeBytes = 1536L,
                    removedFields = emptyList(),
                    remainingFields = emptyList(),
                    verificationPassed = true,
                    verificationMessage = "Verified readable image (4000×3000)."
                )
            )
        )
        val report = ReportFormatter.formatTextReport(summary)
        assertTrue(report.contains("MetaClean Processing Report"))
        assertTrue(report.contains("vacation.jpg"))
        assertTrue(report.contains("100% offline"))
    }

    // -------------------------------------------------------------------------
    // Deep Anti-Tracking Tests (v2.0)
    // -------------------------------------------------------------------------
    @Test
    fun jpegStripsC2paApp11FbmdAndMotionPhotoTrailer() {
        val motionTrailer = "MOTION_PHOTO_HIDDEN_MP4_STREAM_PAYLOAD_123456789".toByteArray(Charsets.ISO_8859_1)
        val c2paPayload = "jumb\u0000c2pa.manifest.data".toByteArray(Charsets.ISO_8859_1)
        val fbmdPayload = "Photoshop 3.0\u0000FBMD01000a1b".toByteArray(Charsets.ISO_8859_1)
        val scanData = byteArrayOf(0x11, 0x22, 0x33, 0xFF.toByte(), 0xD9.toByte())

        val jpeg = ByteArrayOutputStream().apply {
            write(0xFF); write(0xD8)
            writeJpegSegment(this, 0xEB, c2paPayload) // APP11 C2PA/JUMBF
            writeJpegSegment(this, 0xED, fbmdPayload) // APP13 FBMD
            writeJpegSegment(this, 0xDA, byteArrayOf(0x01, 0x01, 0x00, 0x00, 0x3F, 0x00))
            write(scanData)
            write(motionTrailer) // Hidden trailer appended after EOI!
        }.toByteArray()

        val input = tempFolder.newFile("motion.jpg").apply { writeBytes(jpeg) }
        val preScan = DeepTrailerScanner.scan(input, SupportedFormat.JPEG)
        assertTrue(preScan.hasHiddenTrailer)
        assertTrue(preScan.fields.any { it.tag.contains("C2PA") })
        assertTrue(preScan.fields.any { it.tag.contains("FBMD") })

        val output = File(tempFolder.root, "motion_clean.jpg")
        val res = ImageLosslessStripper.strip(
            input,
            output,
            SupportedFormat.JPEG,
            CleaningOptions(deepScrubMode = true, stripMotionPhotoTrailer = true, stripAiAndC2paMetadata = true)
        )
        assertTrue(res.success)
        assertEquals(motionTrailer.size.toLong(), res.trailingBytesStripped)

        val postScan = DeepTrailerScanner.scan(output, SupportedFormat.JPEG)
        assertFalse(postScan.hasHiddenTrailer)
        assertTrue(postScan.fields.isEmpty())
    }

    @Test
    fun pngStripsC2paAiPromptAndTrailingBytes() {
        val trailing = "SECRET_STEGO_TRAILER_BYTES".toByteArray(Charsets.ISO_8859_1)
        val png = ByteArrayOutputStream().apply {
            write(byteArrayOf(0x89.toByte(), 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A))
            writePngChunk(this, "IHDR", ByteArray(13))
            writePngChunk(this, "caBX", "c2pa_manifest".toByteArray(Charsets.ISO_8859_1))
            writePngChunk(this, "tEXt", "parameters\u0000masterpiece prompt seed:123".toByteArray(Charsets.ISO_8859_1))
            writePngChunk(this, "IDAT", byteArrayOf(9, 8, 7, 6))
            writePngChunk(this, "IEND", ByteArray(0))
            write(trailing)
        }.toByteArray()

        val input = tempFolder.newFile("ai.png").apply { writeBytes(png) }
        val preScan = DeepTrailerScanner.scan(input, SupportedFormat.PNG)
        assertTrue(preScan.hasHiddenTrailer)
        assertTrue(preScan.fields.any { it.tag.contains("C2PA") })
        assertTrue(preScan.fields.any { it.tag.contains("AI Generation") })

        val output = File(tempFolder.root, "ai_clean.png")
        val res = ImageLosslessStripper.strip(input, output, SupportedFormat.PNG, CleaningOptions(deepScrubMode = true))
        assertTrue(res.success)
        assertEquals(trailing.size.toLong(), res.trailingBytesStripped)
        val postScan = DeepTrailerScanner.scan(output, SupportedFormat.PNG)
        assertFalse(postScan.hasHiddenTrailer)
        assertTrue(postScan.fields.isEmpty())
    }

    @Test
    fun webpDeepScrubDropsUnknownChunksAndTrailingBytes() {
        val body = ByteArrayOutputStream().apply {
            write("WEBP".toByteArray(Charsets.US_ASCII))
            writeWebpChunk(this, "VP8L", byteArrayOf(1, 2, 3, 4))
            writeWebpChunk(this, "CUST", "SECRET_VENDOR_TAG".toByteArray(Charsets.ISO_8859_1))
        }.toByteArray()
        val webp = ByteArrayOutputStream().apply {
            write("RIFF".toByteArray(Charsets.US_ASCII))
            write(ByteBuffer.allocate(4).order(ByteOrder.LITTLE_ENDIAN).putInt(body.size).array())
            write(body)
            write("EXTRA_TRAILING_DATA".toByteArray(Charsets.ISO_8859_1))
        }.toByteArray()

        val input = tempFolder.newFile("cust.webp").apply { writeBytes(webp) }
        val output = File(tempFolder.root, "cust_clean.webp")
        val res = ImageLosslessStripper.strip(input, output, SupportedFormat.WEBP, CleaningOptions(deepScrubMode = true))
        assertTrue(res.success)
        assertEquals(1, res.removedSegments)
        assertTrue(res.trailingBytesStripped > 0L)
        assertFalse(String(output.readBytes(), Charsets.ISO_8859_1).contains("SECRET_VENDOR_TAG"))
        assertFalse(String(output.readBytes(), Charsets.ISO_8859_1).contains("EXTRA_TRAILING_DATA"))
    }

    @Test
    fun privacyRiskAnalyzerScoresAndLevelsCorrectly() {
        val clean = PrivacyRiskAnalyzer.analyze(emptyList())
        assertEquals(0, clean.score)
        assertEquals(RiskLevel.CLEAN, clean.level)

        val critical = PrivacyRiskAnalyzer.analyze(
            fields = listOf(
                MetadataClassifier.classify("GPS", "Coordinates", "12.9716, 77.5946"),
                MetadataClassifier.classify("Exif SubIFD", "Body Serial Number", "XYZ999"),
                MetadataClassifier.classify("Deep Scan", "C2PA Credentials", "Present")
            ),
            hasHiddenTrailer = true
        )
        assertTrue(critical.score >= 70)
        assertEquals(RiskLevel.CRITICAL, critical.level)
        assertTrue(critical.threatTags.contains("GPS Location"))
        assertTrue(critical.threatTags.contains("Hidden File Trailer"))
    }

    @Test
    fun anonymousFilenameScrubberHidesOriginalName() {
        assertEquals("clean_0001.jpg", FormatUtils.buildAnonymousFileName(0, 12, "IMG_20261223_184512.jpg", "clean_"))
        assertEquals("clean_0012.mp4", FormatUtils.buildAnonymousFileName(11, 12, "neha_vibes_4045.mp4", "clean_"))
        assertEquals("anon_00001.png", FormatUtils.buildAnonymousFileName(0, 10000, "secret_screenshot.png", "anon_"))
    }

    @Test
    fun videoRemuxUsesEmptyHandlerNameAndWipesMobileKeys() {
        val args = VideoMetadataCleaner.buildRemuxArgs(
            inputFile = File("/tmp/in.mp4"),
            outputFile = File("/tmp/out.mp4"),
            format = SupportedFormat.MP4,
            includeSubtitles = true,
            useEmptyHandlerName = true
        ).toList()
        assertTrue(args.contains("-empty_hdlr_name"))
        assertTrue(args.contains("com.apple.quicktime.location.ISO6709="))
        assertTrue(args.contains("com.android.model="))
        assertTrue(args.contains("aigc_info="))
        assertTrue(args.contains("-dn"))
    }

    @Test
    fun gifStreamingScannerDetectsTrailerContainingSemicolonByte() {
        // Hidden payload contains 0x3B (';') which previously broke lastIndexOf(0x3B) scanning
        val hiddenPayload = byteArrayOf(
            'S'.code.toByte(), 'E'.code.toByte(), 'C'.code.toByte(), 'R'.code.toByte(),
            0x3B, 'E'.code.toByte(), 'T'.code.toByte(), 0x3B, 0x3B, 'X'.code.toByte()
        )
        val gif = ByteArrayOutputStream().apply {
            write("GIF89a".toByteArray(Charsets.US_ASCII))
            write(byteArrayOf(1, 0, 1, 0, 0, 0, 0))
            // Comment extension (must be skipped accurately before real trailer)
            write(byteArrayOf(0x21, 0xFE.toByte(), 3))
            write("abc".toByteArray(Charsets.ISO_8859_1))
            write(0)
            // Real GIF trailer byte
            write(0x3B)
            // Appended trailer containing 0x3B bytes
            write(hiddenPayload)
        }.toByteArray()

        val input = tempFolder.newFile("trailer_semicolon.gif").apply { writeBytes(gif) }
        val preScan = DeepTrailerScanner.scan(input, SupportedFormat.GIF)
        assertTrue(preScan.hasHiddenTrailer)
        assertEquals(hiddenPayload.size.toLong(), preScan.trailingBytesCount)

        val output = File(tempFolder.root, "trailer_semicolon_clean.gif")
        val res = ImageLosslessStripper.strip(input, output, SupportedFormat.GIF, CleaningOptions())
        assertTrue(res.success)
        assertEquals(hiddenPayload.size.toLong(), res.trailingBytesStripped)

        val postScan = DeepTrailerScanner.scan(output, SupportedFormat.GIF)
        assertFalse(postScan.hasHiddenTrailer)
        assertEquals(0L, postScan.trailingBytesCount)
    }

    @Test
    fun jpegIccProfileFollowsPreserveColorProfileFlag() {
        val iccPayload = "ICC_PROFILE\u0000\u0001\u0001dummyicc".toByteArray(Charsets.ISO_8859_1)
        val jpeg = ByteArrayOutputStream().apply {
            write(0xFF); write(0xD8)
            writeJpegSegment(this, 0xE2, iccPayload)
            writeJpegSegment(this, 0xDA, byteArrayOf(0x01, 0x01, 0x00, 0x00, 0x3F, 0x00))
            write(byteArrayOf(0x11, 0x22, 0xFF.toByte(), 0xD9.toByte()))
        }.toByteArray()
        val input = tempFolder.newFile("icc.jpg").apply { writeBytes(jpeg) }

        val outKeep = File(tempFolder.root, "icc_keep.jpg")
        val keepRes = ImageLosslessStripper.strip(
            input,
            outKeep,
            SupportedFormat.JPEG,
            CleaningOptions(preserveColorProfile = true, deepScrubMode = true)
        )
        assertTrue(keepRes.success)
        assertTrue(String(outKeep.readBytes(), Charsets.ISO_8859_1).contains("ICC_PROFILE"))

        val outStrip = File(tempFolder.root, "icc_strip.jpg")
        val stripRes = ImageLosslessStripper.strip(
            input,
            outStrip,
            SupportedFormat.JPEG,
            CleaningOptions(preserveColorProfile = false, deepScrubMode = false)
        )
        assertTrue(stripRes.success)
        assertFalse(String(outStrip.readBytes(), Charsets.ISO_8859_1).contains("ICC_PROFILE"))
    }

    @Test
    fun historyRepositoryPersistsRiskScoresAndTrailerBytes() = kotlinx.coroutines.test.runTest {
        val savedBatches = mutableListOf<com.metaclean.app.data.CleaningBatchEntity>()
        val savedItems = mutableListOf<com.metaclean.app.data.CleaningItemEntity>()
        val fakeDao = object : com.metaclean.app.data.CleaningHistoryDao {
            override suspend fun insertBatch(batch: com.metaclean.app.data.CleaningBatchEntity) {
                savedBatches.add(batch)
            }
            override suspend fun insertItems(items: List<com.metaclean.app.data.CleaningItemEntity>) {
                savedItems.addAll(items)
            }
            override fun observeAllBatches() = kotlinx.coroutines.flow.flowOf(savedBatches.toList())
            override fun observeRecentBatches(limit: Int) = kotlinx.coroutines.flow.flowOf(savedBatches.take(limit))
            override suspend fun getBatch(batchId: String) = savedBatches.firstOrNull { it.batchId == batchId }
            override suspend fun getItemsForBatch(batchId: String) = savedItems.filter { it.batchId == batchId }
            override suspend fun clearAll() {
                savedBatches.clear()
                savedItems.clear()
            }
            override suspend fun upsertJobState(state: com.metaclean.app.data.BatchJobStateEntity) {}
            override suspend fun getLatestResumableJob(): com.metaclean.app.data.BatchJobStateEntity? = null
            override suspend fun getJobState(batchId: String): com.metaclean.app.data.BatchJobStateEntity? = null
            override suspend fun deleteJobState(batchId: String) {}
            override suspend fun clearAllJobStates() {}
        }
        val repo = com.metaclean.app.data.HistoryRepository(fakeDao)
        val summary = CleaningBatchSummary(
            batchId = "batch-risk-1",
            startedAtMs = 100L,
            finishedAtMs = 200L,
            mode = CleaningMode.SAFE_COPY,
            destinationTreeUri = "content://dest",
            destinationLabel = "Clean",
            totalCount = 1,
            successCount = 1,
            partialCount = 0,
            skippedCount = 0,
            failedCount = 0,
            cancelled = false,
            originalTotalBytes = 5000L,
            cleanedTotalBytes = 4000L,
            totalFieldsRemoved = 3,
            items = listOf(
                CleaningItemResult(
                    sourceUri = "content://src/1",
                    outputUri = "content://dest/1",
                    fileName = "motion.jpg",
                    outputFileName = "motion_clean.jpg",
                    mediaType = MediaType.IMAGE,
                    formatName = "JPG",
                    status = ItemResultStatus.SUCCESS,
                    originalSizeBytes = 5000L,
                    cleanedSizeBytes = 4000L,
                    removedFields = emptyList(),
                    remainingFields = emptyList(),
                    verificationPassed = true,
                    verificationMessage = "OK",
                    riskScoreBefore = 85,
                    riskScoreAfter = 0,
                    trailingBytesStripped = 1024L
                )
            )
        )
        repo.saveBatch(summary)
        val loaded = repo.loadBatchWithItems("batch-risk-1")
        assertNotNull(loaded)
        val item = loaded!!.items.single()
        assertEquals(85, item.riskScoreBefore)
        assertEquals(0, item.riskScoreAfter)
        assertEquals(1024L, item.trailingBytesStripped)
    }

    // -------------------------------------------------------------------------
    // v3.0 Feature Regression Tests
    // -------------------------------------------------------------------------
    @Test
    fun detectNewAudioPdfAndAvifFormatsByMagicBytes() {
        assertEquals(SupportedFormat.PDF, SupportedFormat.detectFromHeader("%PDF-1.7\n".toByteArray(Charsets.US_ASCII), "doc.bin", null))
        assertEquals(SupportedFormat.AVIF, SupportedFormat.detectFromHeader("\u0000\u0000\u0000\u0018ftypavif".toByteArray(Charsets.ISO_8859_1), "pic.bin", null))
        assertEquals(SupportedFormat.MP3, SupportedFormat.detectFromHeader("ID3\u0003\u0000".toByteArray(Charsets.ISO_8859_1), "song.bin", null))
        assertEquals(SupportedFormat.FLAC, SupportedFormat.detectFromHeader("fLaC\u0000\u0000".toByteArray(Charsets.ISO_8859_1), "lossless.bin", null))
        assertEquals(SupportedFormat.OGG, SupportedFormat.detectFromHeader("OggS\u0000\u0002".toByteArray(Charsets.ISO_8859_1), "voice.bin", null))
        assertEquals(SupportedFormat.WAV, SupportedFormat.detectFromHeader("RIFF\u0000\u0000\u0000\u0000WAVE".toByteArray(Charsets.ISO_8859_1), "rec.bin", null))
        assertEquals(SupportedFormat.M4A, SupportedFormat.detectFromHeader("\u0000\u0000\u0000\u0018ftypM4A ".toByteArray(Charsets.ISO_8859_1), "memo.bin", null))
    }

    @Test
    fun pdfCleanerScrubsInfoAndXmpPreservingByteLength() {
        val rawPdf = """
            %PDF-1.4
            1 0 obj
            << /Author (Jane Secret) /Creator (Photoshop Pro) /Producer (SecretPDF) /CreationDate (D:20261227120000) >>
            endobj
            2 0 obj
            << /Metadata 3 0 R >>
            endobj
            <x:xmpmeta xmlns:x="adobe:ns:meta/">Secret XMP Tracking</x:xmpmeta>
            %%EOF
        """.trimIndent()
        val input = tempFolder.newFile("in.pdf").apply { writeBytes(rawPdf.toByteArray(Charsets.ISO_8859_1)) }
        val (preFields, _) = com.metaclean.app.metadata.PdfMetadataCleaner.inspect(input)
        assertTrue(preFields.any { it.tag == "Author" })
        assertTrue(preFields.any { it.tag == "XMP Packet" })

        val output = File(tempFolder.root, "out.pdf")
        val res = com.metaclean.app.metadata.PdfMetadataCleaner.clean(input, output)
        assertTrue(res.success)
        assertEquals(input.length(), output.length())
        val outStr = String(output.readBytes(), Charsets.ISO_8859_1)
        assertFalse(outStr.contains("Jane Secret"))
        assertFalse(outStr.contains("Photoshop Pro"))
        assertFalse(outStr.contains("Secret XMP Tracking"))
        val (postFields, _) = com.metaclean.app.metadata.PdfMetadataCleaner.inspect(output)
        assertTrue(postFields.isEmpty())
    }

    @Test
    fun isoBmffCleanerZeroesExifItemPayloadWithoutChangingSize() {
        val exifPayload = "EXIF_GPS_LAT_LON_SECRET_PAYLOAD_123456".toByteArray(Charsets.ISO_8859_1)
        // Build minimal HEIC-like ISOBMFF with ftyp + meta(iinf/infe + iloc) + mdat
        val infe = ByteArrayOutputStream().apply {
            write(byteArrayOf(0, 0, 0, 24)) // size 24
            write("infe".toByteArray(Charsets.US_ASCII))
            write(byteArrayOf(2, 0, 0, 0)) // version 2, flags 0
            write(byteArrayOf(0, 1)) // item_id = 1
            write(byteArrayOf(0, 0)) // protection_index = 0
            write("Exif".toByteArray(Charsets.US_ASCII))
            write(byteArrayOf(0, 0, 0, 0)) // padding
        }.toByteArray()
        val iinf = ByteArrayOutputStream().apply {
            val sz = 14 + infe.size
            write(ByteBuffer.allocate(4).order(ByteOrder.BIG_ENDIAN).putInt(sz).array())
            write("iinf".toByteArray(Charsets.US_ASCII))
            write(byteArrayOf(0, 0, 0, 0)) // v0, flags 0
            write(byteArrayOf(0, 1)) // entry_count = 1
            write(infe)
        }.toByteArray()
        // ftyp(20) + meta(12 + iinf.size + iloc(30)) + mdat_hdr(8)
        val ilocSize = 30
        val metaSize = 12 + iinf.size + ilocSize
        val exifFileOffset = 20 + metaSize + 8
        val iloc = ByteArrayOutputStream().apply {
            write(ByteBuffer.allocate(4).order(ByteOrder.BIG_ENDIAN).putInt(ilocSize).array())
            write("iloc".toByteArray(Charsets.US_ASCII))
            write(byteArrayOf(0, 0, 0, 0)) // v0
            write(byteArrayOf(0x44, 0x00)) // offset_size=4, length_size=4, base_offset_size=0
            write(byteArrayOf(0, 1)) // item_count = 1
            write(byteArrayOf(0, 1)) // item_id = 1
            write(byteArrayOf(0, 0)) // data_ref_idx
            write(byteArrayOf(0, 1)) // extent_count = 1
            write(ByteBuffer.allocate(4).order(ByteOrder.BIG_ENDIAN).putInt(exifFileOffset).array())
            write(ByteBuffer.allocate(4).order(ByteOrder.BIG_ENDIAN).putInt(exifPayload.size).array())
        }.toByteArray()
        val meta = ByteArrayOutputStream().apply {
            write(ByteBuffer.allocate(4).order(ByteOrder.BIG_ENDIAN).putInt(metaSize).array())
            write("meta".toByteArray(Charsets.US_ASCII))
            write(byteArrayOf(0, 0, 0, 0))
            write(iinf)
            write(iloc)
        }.toByteArray()
        val ftyp = ByteArrayOutputStream().apply {
            write(ByteBuffer.allocate(4).order(ByteOrder.BIG_ENDIAN).putInt(20).array())
            write("ftyp".toByteArray(Charsets.US_ASCII))
            write("heic".toByteArray(Charsets.US_ASCII))
            write(ByteArray(8))
        }.toByteArray()
        val mdat = ByteArrayOutputStream().apply {
            write(ByteBuffer.allocate(4).order(ByteOrder.BIG_ENDIAN).putInt(8 + exifPayload.size).array())
            write("mdat".toByteArray(Charsets.US_ASCII))
            write(exifPayload)
        }.toByteArray()

        val input = tempFolder.newFile("sample.heic").apply {
            writeBytes(ftyp + meta + mdat)
        }
        val output = File(tempFolder.root, "sample_clean.heic")
        val res = com.metaclean.app.metadata.IsoBmffMetadataCleaner.clean(input, output, CleaningOptions())
        assertTrue(res.success)
        assertEquals(input.length(), output.length())
        assertEquals(1, res.removedSegments)
        assertFalse(String(output.readBytes(), Charsets.ISO_8859_1).contains("EXIF_GPS_LAT_LON_SECRET"))
    }

    @Test
    fun audioAndVideoCoverArtArgsAreConfiguredCorrectly() {
        val audioArgs = com.metaclean.app.metadata.AudioMetadataCleaner.buildRemuxArgs(
            File("/tmp/in.mp3"),
            File("/tmp/out.mp3"),
            SupportedFormat.MP3
        ).toList()
        assertTrue(audioArgs.contains("-vn"))
        assertTrue(audioArgs.contains("-id3v2_version"))
        assertTrue(audioArgs.contains("0"))
        assertTrue(audioArgs.contains("-write_id3v1"))

        val videoArgs = VideoMetadataCleaner.buildRemuxArgs(
            File("/tmp/in.mp4"),
            File("/tmp/out.mp4"),
            SupportedFormat.MP4,
            includeSubtitles = true,
            useEmptyHandlerName = true,
            stripCoverArt = true
        ).toList()
        assertTrue(videoArgs.contains("-0:v:m:attached_pic?"))
    }

    @Test
    fun randomHexGpsPrecisionSha256AndReportFormats() {
        val r1 = FormatUtils.buildRandomHexFileName("IMG_2026.jpg")
        val r2 = FormatUtils.buildRandomHexFileName("IMG_2026.jpg")
        assertTrue(r1.endsWith(".jpg"))
        assertTrue(r1 != r2)

        val precision = FormatUtils.estimateGpsPrecision("12.971598, 77.594566")
        assertNotNull(precision)
        assertEquals(6, precision!!.decimalPlaces)
        assertEquals("±0.1 m", precision.estimatedRadiusLabel)

        val hashFile = tempFolder.newFile("hash.bin").apply { writeBytes("metaclean".toByteArray()) }
        val hash = FormatUtils.sha256(hashFile)
        assertNotNull(hash)
        assertEquals(64, hash!!.length)

        val summary = CleaningBatchSummary(
            batchId = "abc-123",
            startedAtMs = 1L,
            finishedAtMs = 2L,
            mode = CleaningMode.SAFE_COPY,
            destinationTreeUri = null,
            destinationLabel = "Test",
            totalCount = 1,
            successCount = 1,
            partialCount = 0,
            skippedCount = 0,
            failedCount = 0,
            cancelled = false,
            originalTotalBytes = 100L,
            cleanedTotalBytes = 80L,
            totalFieldsRemoved = 2,
            items = listOf(
                CleaningItemResult(
                    sourceUri = "content://s/1",
                    outputUri = "content://d/1",
                    fileName = "a,b.jpg",
                    outputFileName = "a_clean.jpg",
                    mediaType = MediaType.IMAGE,
                    formatName = "JPG",
                    status = ItemResultStatus.SUCCESS,
                    originalSizeBytes = 100L,
                    cleanedSizeBytes = 80L,
                    removedFields = emptyList(),
                    remainingFields = emptyList(),
                    verificationPassed = true,
                    verificationMessage = "OK",
                    sha256Before = hash,
                    sha256After = hash
                )
            )
        )
        val json = ReportFormatter.format(summary, com.metaclean.app.domain.ExportFormat.JSON)
        assertTrue(json.contains("\"batchId\": \"abc-123\""))
        val csv = ReportFormatter.format(summary, com.metaclean.app.domain.ExportFormat.CSV)
        assertTrue(csv.contains("\"a,b.jpg\""))
    }

    @Test
    fun motionPhotoExtractorIgnoresEmbeddedThumbnailEoi() {
        val fakeMp4 = ByteArray(160) { 0 }.apply {
            this[4] = 'f'.code.toByte(); this[5] = 't'.code.toByte()
            this[6] = 'y'.code.toByte(); this[7] = 'p'.code.toByte()
            this[8] = 'm'.code.toByte(); this[9] = 'p'.code.toByte()
            this[10] = '4'.code.toByte(); this[11] = '2'.code.toByte()
        }
        val jpeg = ByteArrayOutputStream().apply {
            write(0xFF); write(0xD8)
            // EXIF segment containing a fake thumbnail EOI (0xFF 0xD9) before SOS
            writeJpegSegment(this, 0xE1, byteArrayOf('E'.code.toByte(), 'x'.code.toByte(), 'i'.code.toByte(), 'f'.code.toByte(), 0, 0, 0xFF.toByte(), 0xD9.toByte()))
            writeJpegSegment(this, 0xDA, byteArrayOf(0x01, 0x01, 0x00, 0x00, 0x3F, 0x00))
            write(byteArrayOf(0x11, 0x22, 0x33, 0xFF.toByte(), 0xD9.toByte()))
            write(fakeMp4)
        }.toByteArray()

        val jpegFile = tempFolder.newFile("mp.jpg").apply { writeBytes(jpeg) }
        val vidOut = File(tempFolder.root, "extracted.mp4")
        assertTrue(ImageLosslessStripper.extractMotionPhotoVideo(jpegFile, vidOut))
        assertEquals(fakeMp4.size.toLong(), vidOut.length())
    }

    @Test
    fun historyRepositoryRedactsSensitiveValuesWhenEnabled() = kotlinx.coroutines.test.runTest {
        val savedItems = mutableListOf<com.metaclean.app.data.CleaningItemEntity>()
        val fakeDao = object : com.metaclean.app.data.CleaningHistoryDao {
            override suspend fun insertBatch(batch: com.metaclean.app.data.CleaningBatchEntity) {}
            override suspend fun insertItems(items: List<com.metaclean.app.data.CleaningItemEntity>) { savedItems.addAll(items) }
            override fun observeAllBatches() = kotlinx.coroutines.flow.flowOf(emptyList<com.metaclean.app.data.CleaningBatchEntity>())
            override fun observeRecentBatches(limit: Int) = kotlinx.coroutines.flow.flowOf(emptyList<com.metaclean.app.data.CleaningBatchEntity>())
            override suspend fun getBatch(batchId: String): com.metaclean.app.data.CleaningBatchEntity? = null
            override suspend fun getItemsForBatch(batchId: String) = savedItems
            override suspend fun clearAll() {}
            override suspend fun upsertJobState(state: com.metaclean.app.data.BatchJobStateEntity) {}
            override suspend fun getLatestResumableJob(): com.metaclean.app.data.BatchJobStateEntity? = null
            override suspend fun getJobState(batchId: String): com.metaclean.app.data.BatchJobStateEntity? = null
            override suspend fun deleteJobState(batchId: String) {}
            override suspend fun clearAllJobStates() {}
        }
        val repo = com.metaclean.app.data.HistoryRepository(fakeDao)
        val summary = CleaningBatchSummary(
            batchId = "redact-1",
            startedAtMs = 1L,
            finishedAtMs = 2L,
            mode = CleaningMode.SAFE_COPY,
            destinationTreeUri = null,
            destinationLabel = "Test",
            totalCount = 1,
            successCount = 1,
            partialCount = 0,
            skippedCount = 0,
            failedCount = 0,
            cancelled = false,
            originalTotalBytes = 10L,
            cleanedTotalBytes = 8L,
            totalFieldsRemoved = 1,
            items = listOf(
                CleaningItemResult(
                    sourceUri = "content://s/1",
                    outputUri = "content://d/1",
                    fileName = "home.jpg",
                    outputFileName = "home_clean.jpg",
                    mediaType = MediaType.IMAGE,
                    formatName = "JPG",
                    status = ItemResultStatus.SUCCESS,
                    originalSizeBytes = 10L,
                    cleanedSizeBytes = 8L,
                    removedFields = listOf(MetadataClassifier.classify("GPS", "Coordinates", "12.9716, 77.5946")),
                    remainingFields = emptyList(),
                    verificationPassed = true,
                    verificationMessage = "OK"
                )
            )
        )
        repo.saveBatch(summary, redactValues = true)
        val storedJson = savedItems.single().removedFieldsJson
        assertFalse(storedJson.contains("12.9716"))
        assertTrue(storedJson.contains("[REDACTED]"))
    }

    // -------------------------------------------------------------------------
    // Helpers
    // -------------------------------------------------------------------------
    private fun writeJpegSegment(out: ByteArrayOutputStream, marker: Int, payload: ByteArray) {
        val len = payload.size + 2
        out.write(0xFF)
        out.write(marker)
        out.write((len ushr 8) and 0xFF)
        out.write(len and 0xFF)
        out.write(payload)
    }

    private fun writePngChunk(out: ByteArrayOutputStream, type: String, data: ByteArray) {
        val typeBytes = type.toByteArray(Charsets.ISO_8859_1)
        out.write(ByteBuffer.allocate(4).order(ByteOrder.BIG_ENDIAN).putInt(data.size).array())
        out.write(typeBytes)
        out.write(data)
        val crc = CRC32().apply {
            update(typeBytes)
            update(data)
        }.value.toInt()
        out.write(ByteBuffer.allocate(4).order(ByteOrder.BIG_ENDIAN).putInt(crc).array())
    }

    private fun writeWebpChunk(out: ByteArrayOutputStream, fourCC: String, data: ByteArray) {
        out.write(fourCC.toByteArray(Charsets.US_ASCII))
        out.write(ByteBuffer.allocate(4).order(ByteOrder.LITTLE_ENDIAN).putInt(data.size).array())
        out.write(data)
        if ((data.size and 1) == 1) out.write(0)
    }
}
