package com.metaclean.app.metadata

import androidx.exifinterface.media.ExifInterface
import com.metaclean.app.domain.CleaningOptions
import java.io.File

/**
 * Handles HEIC/HEIF metadata clearing safely using AndroidX ExifInterface.
 * Never re-encodes or corrupts HEIF container boxes; any residual tags are
 * subsequently detected and honestly reported by MetadataInspector.
 */
object HeicMetadataCleaner {

    private val tagsToClear = listOf(
        ExifInterface.TAG_GPS_LATITUDE,
        ExifInterface.TAG_GPS_LATITUDE_REF,
        ExifInterface.TAG_GPS_LONGITUDE,
        ExifInterface.TAG_GPS_LONGITUDE_REF,
        ExifInterface.TAG_GPS_ALTITUDE,
        ExifInterface.TAG_GPS_ALTITUDE_REF,
        ExifInterface.TAG_GPS_TIMESTAMP,
        ExifInterface.TAG_GPS_DATESTAMP,
        ExifInterface.TAG_GPS_PROCESSING_METHOD,
        ExifInterface.TAG_GPS_AREA_INFORMATION,
        ExifInterface.TAG_GPS_SPEED,
        ExifInterface.TAG_GPS_SPEED_REF,
        ExifInterface.TAG_GPS_TRACK,
        ExifInterface.TAG_GPS_TRACK_REF,
        ExifInterface.TAG_GPS_IMG_DIRECTION,
        ExifInterface.TAG_GPS_IMG_DIRECTION_REF,
        ExifInterface.TAG_MAKE,
        ExifInterface.TAG_MODEL,
        ExifInterface.TAG_SOFTWARE,
        ExifInterface.TAG_DATETIME,
        ExifInterface.TAG_DATETIME_ORIGINAL,
        ExifInterface.TAG_DATETIME_DIGITIZED,
        ExifInterface.TAG_SUBSEC_TIME,
        ExifInterface.TAG_SUBSEC_TIME_ORIGINAL,
        ExifInterface.TAG_SUBSEC_TIME_DIGITIZED,
        ExifInterface.TAG_OFFSET_TIME,
        ExifInterface.TAG_OFFSET_TIME_ORIGINAL,
        ExifInterface.TAG_OFFSET_TIME_DIGITIZED,
        ExifInterface.TAG_ARTIST,
        ExifInterface.TAG_COPYRIGHT,
        ExifInterface.TAG_IMAGE_DESCRIPTION,
        ExifInterface.TAG_USER_COMMENT,
        ExifInterface.TAG_BODY_SERIAL_NUMBER,
        ExifInterface.TAG_LENS_MAKE,
        ExifInterface.TAG_LENS_MODEL,
        ExifInterface.TAG_LENS_SERIAL_NUMBER,
        ExifInterface.TAG_CAMERA_OWNER_NAME,
        ExifInterface.TAG_IMAGE_UNIQUE_ID,
        ExifInterface.TAG_MAKER_NOTE,
        ExifInterface.TAG_XMP
    )

    fun clean(inputFile: File, outputFile: File, options: CleaningOptions): ImageStripResult {
        return try {
            inputFile.copyTo(outputFile, overwrite = true)
            val exif = ExifInterface(outputFile.absolutePath)
            val originalOrientation = exif.getAttributeInt(
                ExifInterface.TAG_ORIENTATION,
                ExifInterface.ORIENTATION_NORMAL
            )
            var cleared = 0
            for (tag in tagsToClear) {
                if (exif.getAttribute(tag) != null) {
                    exif.setAttribute(tag, null)
                    cleared++
                }
            }
            if (!options.keepOrientation) {
                exif.setAttribute(ExifInterface.TAG_ORIENTATION, null)
            } else if (originalOrientation in 2..8) {
                exif.setAttribute(ExifInterface.TAG_ORIENTATION, originalOrientation.toString())
            }
            exif.saveAttributes()

            ImageStripResult(
                success = true,
                removedSegments = cleared,
                warnings = listOf(
                    "HEIC uses ISOBMFF containers; ExifInterface cleared supported tags without re-encoding. Residual XMP/maker items (if any) are reported below."
                )
            )
        } catch (e: UnsupportedOperationException) {
            outputFile.delete()
            ImageStripResult(
                success = false,
                errorMessage = "HEIC lossless metadata writing is not supported on this Android version."
            )
        } catch (e: Exception) {
            outputFile.delete()
            ImageStripResult(
                success = false,
                errorMessage = "HEIC cleaning failed safely: ${e.message ?: "unsupported container structure"}"
            )
        }
    }
}
