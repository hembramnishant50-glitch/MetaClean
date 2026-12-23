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
    val hasHiddenTrailer: Boolean = false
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
    val previewTotalBytes: Long = 0L
)

enum class CleaningMode {
    SAFE_COPY,
    REPLACE_ORIGINAL
}

enum class ItemResultStatus {
    SUCCESS,
    PARTIAL,
    SKIPPED,
    FAILED
}

data class CleaningOptions(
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
    val preserveColorProfile: Boolean = true,
    val deepScrubMode: Boolean = true,
    val stripMotionPhotoTrailer: Boolean = true,
    val stripAiAndC2paMetadata: Boolean = true,
    val stripSocialTrackingTags: Boolean = true,
    val anonymizeFilenames: Boolean = false,
    val anonymizePrefix: String = "clean_"
)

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
    val trailingBytesStripped: Long = 0L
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
    val stripMotionTrailersDefault: Boolean = true
)

enum class SelectionFilter(val label: String) {
    ALL("All"),
    PHOTOS("Photos"),
    VIDEOS("Videos")
}

enum class SortOption(val label: String) {
    NAME("Name"),
    SIZE("Size"),
    DATE("Date"),
    TYPE("Type")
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
