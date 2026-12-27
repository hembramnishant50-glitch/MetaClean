package com.metaclean.app.domain

enum class MetadataCategory(val title: String, val priority: Int) {
    LOCATION("Location Information", 0),
    CAMERA("Camera Information", 1),
    DATE_TIME("Date & Time", 2),
    DEVICE("Device Information", 3),
    SOFTWARE("Software & AI Provenance", 4),
    OTHER("Other & Hidden Trailers", 5)
}

enum class RiskLevel(val label: String) {
    CLEAN("Clean"),
    LOW("Low Risk"),
    MODERATE("Moderate"),
    HIGH("High Risk"),
    CRITICAL("Critical Leak")
}

data class MetadataField(
    val source: String,
    val tag: String,
    val value: String,
    val category: MetadataCategory,
    val isSensitive: Boolean = false,
    val isRemovable: Boolean = true
) {
    val uniqueKey: String get() = "$source:$tag"
}

data class GpsPrecisionInfo(
    val estimatedRadiusLabel: String,
    val severityHint: String,
    val decimalPlaces: Int
)

data class MetadataReport(
    val fileName: String,
    val fileSizeBytes: Long,
    val detectedFormat: SupportedFormat?,
    val fields: List<MetadataField>,
    val warnings: List<String> = emptyList(),
    val width: Int? = null,
    val height: Int? = null,
    val durationMs: Long? = null,
    val videoCodec: String? = null,
    val audioTrackCount: Int = 0,
    val subtitleTrackCount: Int = 0,
    val isReadable: Boolean = true,
    val errorMessage: String? = null,
    val riskScore: Int = 0,
    val riskLevel: RiskLevel = RiskLevel.CLEAN,
    val threatTags: List<String> = emptyList(),
    val hasHiddenTrailer: Boolean = false,
    val gpsPrecision: GpsPrecisionInfo? = null,
    val hasTimezoneLeak: Boolean = false,
    val sha256Hex: String? = null
) {
    val groupedFields: Map<MetadataCategory, List<MetadataField>>
        get() = MetadataCategory.entries
            .sortedBy { it.priority }
            .associateWith { cat -> fields.filter { it.category == cat } }
            .filterValues { it.isNotEmpty() }

    val totalFieldCount: Int get() = fields.size
    val sensitiveFieldCount: Int get() = fields.count { it.isSensitive }
    val hasLocationData: Boolean get() = fields.any { it.category == MetadataCategory.LOCATION }
}

data class QuickRiskBadge(
    val score: Int,
    val level: RiskLevel,
    val pills: List<String>
)

data class MediaItem(
    val uriString: String,
    val name: String,
    val relativePath: String,
    val folderName: String,
    val folderTreeUri: String?,
    val sizeBytes: Long,
    val dateModifiedMs: Long,
    val mimeType: String?,
    val mediaType: MediaType,
    val format: SupportedFormat?,
    val width: Int = 0,
    val height: Int = 0,
    val durationMs: Long = 0L
)

data class FolderSelection(
    val treeUriString: String,
    val displayName: String,
    val includeSubfolders: Boolean = true,
    val excludedSubfolders: Set<String> = emptySet(),
    val discoveredSubfolders: List<String> = emptyList(),
    val previewFileCount: Int = 0,
    val previewImageCount: Int = 0,
    val previewVideoCount: Int = 0,
    val previewAudioCount: Int = 0,
    val previewDocCount: Int = 0,
    val previewTotalBytes: Long = 0L
)

enum class CleaningMode {
    SAFE_COPY,
    REPLACE_ORIGINAL
}

enum class CleaningPreset(val label: String, val description: String) {
    SOCIAL_SHARE("Social Share", "Strip GPS, serials, C2PA & trailers; keep orientation & ICC."),
    MAX_ANONYMITY("Max Anonymity", "Strip everything incl. ICC, orientation, random hex names."),
    PHOTOGRAPHER("Photographer", "Strip GPS & device serials; keep copyright, artist & ICC."),
    CUSTOM("Custom", "Fine-tune individual metadata controls below.")
}

enum class AnonymizeStyle(val label: String) {
    SEQUENTIAL("Sequential (clean_0001)"),
    RANDOM_HEX("Random Hex (a9f31c8e)")
}

enum class SpoofMode(val label: String, val description: String) {
    NONE("Off", "Remove metadata cleanly without adding placeholder tags."),
    NEUTRAL_DUMMY("Neutral Dummy", "Insert safe generic camera & 2000-01-01 date."),
    ROUNDED_MONTH("Rounded Month", "Replace exact photo date with YYYY:MM:01 00:00:00.")
}

enum class ExportFormat(val label: String, val extension: String, val mimeType: String) {
    TXT("TXT", "txt", "text/plain"),
    JSON("JSON", "json", "application/json"),
    CSV("CSV", "csv", "text/csv")
}

enum class ItemResultStatus {
    SUCCESS,
    PARTIAL,
    SKIPPED,
    FAILED
}

data class CleaningOptions(
    val preset: CleaningPreset = CleaningPreset.SOCIAL_SHARE,
    val mode: CleaningMode = CleaningMode.SAFE_COPY,
    val destinationTreeUri: String? = null,
    val destinationLabel: String = "Select destination folder",
    val filenameSuffix: String = "_clean",
    val removeExif: Boolean = true,
    val removeGps: Boolean = true,
    val removeXmp: Boolean = true,
    val removeIptc: Boolean = true,
    val removeThumbnail: Boolean = true,
    val removeContainerTags: Boolean = true,
    val keepOrientation: Boolean = true,
    val bakeJpegOrientation: Boolean = false,
    val preserveColorProfile: Boolean = true,
    val deepScrubMode: Boolean = true,
    val stripMotionPhotoTrailer: Boolean = true,
    val splitMotionPhotoVideo: Boolean = false,
    val stripAiAndC2paMetadata: Boolean = true,
    val stripSocialTrackingTags: Boolean = true,
    val stripVideoCoverArt: Boolean = true,
    val keepArtistAndCopyright: Boolean = false,
    val anonymizeFilenames: Boolean = false,
    val anonymizeStyle: AnonymizeStyle = AnonymizeStyle.SEQUENTIAL,
    val anonymizePrefix: String = "clean_",
    val spoofMode: SpoofMode = SpoofMode.NONE,
    val verifyOnlyMode: Boolean = false,
    val includeIntegrityHashes: Boolean = false,
    val redactHistoryValues: Boolean = true
) {
    fun applyPreset(target: CleaningPreset): CleaningOptions = when (target) {
        CleaningPreset.SOCIAL_SHARE -> copy(
            preset = target,
            removeExif = true,
            removeGps = true,
            removeXmp = true,
            removeIptc = true,
            removeThumbnail = true,
            removeContainerTags = true,
            keepOrientation = true,
            bakeJpegOrientation = false,
            preserveColorProfile = true,
            deepScrubMode = true,
            stripMotionPhotoTrailer = true,
            stripAiAndC2paMetadata = true,
            stripSocialTrackingTags = true,
            stripVideoCoverArt = true,
            keepArtistAndCopyright = false,
            anonymizeFilenames = false,
            spoofMode = SpoofMode.NONE
        )
        CleaningPreset.MAX_ANONYMITY -> copy(
            preset = target,
            removeExif = true,
            removeGps = true,
            removeXmp = true,
            removeIptc = true,
            removeThumbnail = true,
            removeContainerTags = true,
            keepOrientation = false,
            bakeJpegOrientation = true,
            preserveColorProfile = false,
            deepScrubMode = true,
            stripMotionPhotoTrailer = true,
            stripAiAndC2paMetadata = true,
            stripSocialTrackingTags = true,
            stripVideoCoverArt = true,
            keepArtistAndCopyright = false,
            anonymizeFilenames = true,
            anonymizeStyle = AnonymizeStyle.RANDOM_HEX,
            spoofMode = SpoofMode.NONE
        )
        CleaningPreset.PHOTOGRAPHER -> copy(
            preset = target,
            removeExif = true,
            removeGps = true,
            removeXmp = true,
            removeIptc = false,
            removeThumbnail = true,
            removeContainerTags = true,
            keepOrientation = true,
            bakeJpegOrientation = false,
            preserveColorProfile = true,
            deepScrubMode = true,
            stripMotionPhotoTrailer = true,
            stripAiAndC2paMetadata = true,
            stripSocialTrackingTags = true,
            stripVideoCoverArt = true,
            keepArtistAndCopyright = true,
            anonymizeFilenames = false,
            spoofMode = SpoofMode.NONE
        )
        CleaningPreset.CUSTOM -> copy(preset = CleaningPreset.CUSTOM)
    }
}

data class CleaningItemResult(
    val sourceUri: String,
    val outputUri: String?,
    val fileName: String,
    val outputFileName: String?,
    val mediaType: MediaType,
    val formatName: String,
    val status: ItemResultStatus,
    val originalSizeBytes: Long,
    val cleanedSizeBytes: Long,
    val removedFields: List<MetadataField>,
    val remainingFields: List<MetadataField>,
    val verificationPassed: Boolean,
    val verificationMessage: String,
    val errorMessage: String? = null,
    val processingTimeMs: Long = 0L,
    val riskScoreBefore: Int = 0,
    val riskScoreAfter: Int = 0,
    val trailingBytesStripped: Long = 0L,
    val sha256Before: String? = null,
    val sha256After: String? = null,
    val remainingReason: String? = null,
    val extractedVideoUri: String? = null
)

data class CleaningBatchSummary(
    val batchId: String,
    val startedAtMs: Long,
    val finishedAtMs: Long,
    val mode: CleaningMode,
    val destinationTreeUri: String?,
    val destinationLabel: String,
    val totalCount: Int,
    val successCount: Int,
    val partialCount: Int,
    val skippedCount: Int,
    val failedCount: Int,
    val cancelled: Boolean,
    val originalTotalBytes: Long,
    val cleanedTotalBytes: Long,
    val totalFieldsRemoved: Int,
    val items: List<CleaningItemResult>
)

data class BatchProgress(
    val batchId: String,
    val currentFileName: String,
    val completedCount: Int,
    val totalCount: Int,
    val successCount: Int,
    val partialCount: Int,
    val skippedCount: Int,
    val failedCount: Int,
    val isRunning: Boolean,
    val isCancelled: Boolean = false,
    val recentResults: List<CleaningItemResult> = emptyList()
) {
    val remainingCount: Int get() = (totalCount - completedCount).coerceAtLeast(0)
    val fraction: Float get() = if (totalCount <= 0) 0f else (completedCount.toFloat() / totalCount).coerceIn(0f, 1f)
}

data class ResumableBatchInfo(
    val batchId: String,
    val completedCount: Int,
    val totalCount: Int,
    val updatedAtMs: Long
)

data class BackupEntry(
    val fileName: String,
    val absolutePath: String,
    val sizeBytes: Long,
    val createdAtMs: Long
)

enum class ThemePreference {
    SYSTEM,
    LIGHT,
    DARK
}

data class AppSettings(
    val themePreference: ThemePreference = ThemePreference.DARK,
    val defaultMode: CleaningMode = CleaningMode.SAFE_COPY,
    val defaultDestinationTreeUri: String? = null,
    val defaultDestinationLabel: String = "Ask every time",
    val filenameSuffix: String = "_clean",
    val includeSubfoldersDefault: Boolean = true,
    val keepOrientationDefault: Boolean = true,
    val preserveColorProfileDefault: Boolean = true,
    val deepScrubDefault: Boolean = true,
    val anonymizeFilenamesDefault: Boolean = false,
    val stripMotionTrailersDefault: Boolean = true,
    val redactHistoryValues: Boolean = true,
    val biometricLockHistory: Boolean = false,
    val includeIntegrityHashesDefault: Boolean = false,
    val stripVideoCoverArtDefault: Boolean = true
)

enum class SelectionFilter(val label: String) {
    ALL("All"),
    PHOTOS("Photos"),
    VIDEOS("Videos"),
    AUDIO("Audio"),
    DOCS("PDF")
}

enum class SortOption(val label: String) {
    NAME("Name"),
    SIZE("Size"),
    DATE("Date"),
    TYPE("Type"),
    RISK("Risk")
}

enum class SortDirection {
    ASC,
    DESC
}

data class DashboardStats(
    val totalFilesCleaned: Int = 0,
    val totalFieldsRemoved: Int = 0,
    val totalBytesSaved: Long = 0L,
    val totalBatches: Int = 0
)
