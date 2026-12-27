package com.metaclean.app.ui

import android.app.Application
import android.content.Intent
import android.net.Uri
import androidx.core.net.toUri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.OutOfQuotaPolicy
import androidx.work.WorkInfo
import androidx.work.workDataOf
import com.metaclean.app.MetaCleanApp
import com.metaclean.app.domain.AppSettings
import com.metaclean.app.domain.BackupEntry
import com.metaclean.app.domain.BatchProgress
import com.metaclean.app.domain.CleaningBatchSummary
import com.metaclean.app.domain.CleaningMode
import com.metaclean.app.domain.CleaningOptions
import com.metaclean.app.domain.CleaningPreset
import com.metaclean.app.domain.DashboardStats
import com.metaclean.app.domain.ExportFormat
import com.metaclean.app.domain.FolderSelection
import com.metaclean.app.domain.MediaItem
import com.metaclean.app.domain.MediaType
import com.metaclean.app.domain.MetadataReport
import com.metaclean.app.domain.QuickRiskBadge
import com.metaclean.app.domain.ResumableBatchInfo
import com.metaclean.app.domain.SelectionFilter
import com.metaclean.app.domain.SortDirection
import com.metaclean.app.domain.SortOption
import com.metaclean.app.domain.SupportedFormat
import com.metaclean.app.domain.ThemePreference
import com.metaclean.app.processing.BatchJobPayload
import com.metaclean.app.processing.ReportFormatter
import com.metaclean.app.utils.FormatUtils
import com.metaclean.app.workers.BatchCleanWorker
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.util.UUID

data class BrowserUiState(
    val allItems: List<MediaItem> = emptyList(),
    val folders: List<FolderSelection> = emptyList(),
    val selectedUris: Set<String> = emptySet(),
    val quickRiskMap: Map<String, QuickRiskBadge> = emptyMap(),
    val isRiskScanning: Boolean = false,
    val searchQuery: String = "",
    val activeFilter: SelectionFilter = SelectionFilter.ALL,
    val selectedFormatFilter: SupportedFormat? = null,
    val sortOption: SortOption = SortOption.DATE,
    val sortDirection: SortDirection = SortDirection.DESC,
    val isGridView: Boolean = true,
    val isScanning: Boolean = false,
    val scanMessage: String = ""
) {
    val availableFormats: List<SupportedFormat>
        get() = allItems.mapNotNull { it.format }.distinct().sortedBy { it.displayName }

    val availableFolders: List<String>
        get() = allItems.map { it.folderName }.distinct().sorted()

    val filteredItems: List<MediaItem>
        get() {
            val q = searchQuery.trim().lowercase()
            val list = allItems.filter { item ->
                val matchesType = when (activeFilter) {
                    SelectionFilter.ALL -> true
                    SelectionFilter.PHOTOS -> item.mediaType == MediaType.IMAGE
                    SelectionFilter.VIDEOS -> item.mediaType == MediaType.VIDEO
                    SelectionFilter.AUDIO -> item.mediaType == MediaType.AUDIO
                    SelectionFilter.DOCS -> item.mediaType == MediaType.DOCUMENT
                }
                val matchesFormat = selectedFormatFilter == null || item.format == selectedFormatFilter
                val matchesQuery = q.isEmpty() ||
                    item.name.lowercase().contains(q) ||
                    item.folderName.lowercase().contains(q) ||
                    (item.format?.displayName?.lowercase()?.contains(q) == true)
                matchesType && matchesFormat && matchesQuery
            }
            val comparator: Comparator<MediaItem> = when (sortOption) {
                SortOption.NAME -> compareBy(String.CASE_INSENSITIVE_ORDER) { it.name }
                SortOption.SIZE -> compareBy { it.sizeBytes }
                SortOption.DATE -> compareBy { it.dateModifiedMs }
                SortOption.TYPE -> compareBy<MediaItem> { it.format?.displayName ?: "ZZZ" }
                    .thenBy(String.CASE_INSENSITIVE_ORDER) { it.name }
                SortOption.RISK -> compareBy<MediaItem> { quickRiskMap[it.uriString]?.score ?: -1 }
                    .thenBy(String.CASE_INSENSITIVE_ORDER) { it.name }
            }
            return if (sortDirection == SortDirection.ASC) list.sortedWith(comparator)
            else list.sortedWith(comparator.reversed())
        }

    val selectedItems: List<MediaItem>
        get() = allItems.filter { it.uriString in selectedUris }

    val selectedCount: Int get() = selectedUris.size
    val selectedTotalBytes: Long
        get() = allItems.asSequence().filter { it.uriString in selectedUris }.sumOf { it.sizeBytes }
}

data class PreviewUiState(
    val isLoading: Boolean = false,
    val items: List<MediaItem> = emptyList(),
    val activeIndex: Int = 0,
    val reports: Map<String, MetadataReport> = emptyMap(),
    val errorMessage: String? = null
) {
    val activeItem: MediaItem? get() = items.getOrNull(activeIndex)
    val activeReport: MetadataReport? get() = activeItem?.let { reports[it.uriString] }
}

data class QuickShareState(
    val items: List<MediaItem> = emptyList(),
    val preset: CleaningPreset = CleaningPreset.SOCIAL_SHARE,
    val isProcessing: Boolean = false,
    val progressText: String = "",
    val isVisible: Boolean = false
)

data class StorageAuditStats(
    val cacheBytes: Long = 0L,
    val backupBytes: Long = 0L,
    val dbBytes: Long = 0L,
    val jobManifestBytes: Long = 0L,
    val declaredPermissions: List<String> = emptyList()
)

class MetaCleanViewModel(application: Application) : AndroidViewModel(application) {
    private val container = (application as MetaCleanApp).container
    private val safRepository = container.safRepository
    private val historyRepository = container.historyRepository
    private val settingsRepository = container.settingsRepository
    private val backupManager = container.backupManager
    private val cleanerEngine = container.cleanerEngine
    private val inspector = container.metadataInspector
    private val batchProcessor = container.batchProcessor
    private val workManager = container.workManager

    val settings: StateFlow<AppSettings> = settingsRepository.settings
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), AppSettings())

    val dashboardStats: StateFlow<DashboardStats> = historyRepository.observeStats()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), DashboardStats())

    val recentBatches: StateFlow<List<CleaningBatchSummary>> = historyRepository.observeRecentBatches(5)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allBatches: StateFlow<List<CleaningBatchSummary>> = historyRepository.observeAllBatches()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _browserState = MutableStateFlow(BrowserUiState())
    val browserState: StateFlow<BrowserUiState> = _browserState.asStateFlow()

    private val _previewState = MutableStateFlow(PreviewUiState())
    val previewState: StateFlow<PreviewUiState> = _previewState.asStateFlow()

    private val _quickShareState = MutableStateFlow(QuickShareState())
    val quickShareState: StateFlow<QuickShareState> = _quickShareState.asStateFlow()

    private val _resumableBatch = MutableStateFlow<ResumableBatchInfo?>(null)
    val resumableBatch: StateFlow<ResumableBatchInfo?> = _resumableBatch.asStateFlow()

    private val _backups = MutableStateFlow<List<BackupEntry>>(emptyList())
    val backups: StateFlow<List<BackupEntry>> = _backups.asStateFlow()

    private val _storageAudit = MutableStateFlow(StorageAuditStats())
    val storageAudit: StateFlow<StorageAuditStats> = _storageAudit.asStateFlow()

    val batchProgress: StateFlow<BatchProgress?> = batchProcessor.progress

    private val _activeResult = MutableStateFlow<CleaningBatchSummary?>(null)
    val activeResult: StateFlow<CleaningBatchSummary?> = _activeResult.asStateFlow()

    private val _activeBatchId = MutableStateFlow<String?>(null)
    val activeBatchId: StateFlow<String?> = _activeBatchId.asStateFlow()

    private val _cleaningOptions = MutableStateFlow(CleaningOptions())
    val cleaningOptions: StateFlow<CleaningOptions> = _cleaningOptions.asStateFlow()

    private val _snackbarMessage = MutableStateFlow<String?>(null)
    val snackbarMessage: StateFlow<String?> = _snackbarMessage.asStateFlow()

    private val _pendingNavigateToBrowser = MutableStateFlow(false)
    val pendingNavigateToBrowser: StateFlow<Boolean> = _pendingNavigateToBrowser.asStateFlow()

    private var workObserverJob: Job? = null
    private var riskScanJob: Job? = null

    init {
        viewModelScope.launch {
            val s = settingsRepository.settings.first()
            _cleaningOptions.update { current ->
                current.copy(
                    mode = if (current.destinationTreeUri == null) s.defaultMode else current.mode,
                    destinationTreeUri = current.destinationTreeUri ?: s.defaultDestinationTreeUri,
                    destinationLabel = if (current.destinationTreeUri == null && s.defaultDestinationTreeUri != null) {
                        s.defaultDestinationLabel
                    } else if (current.destinationTreeUri == null) {
                        "Select destination folder"
                    } else current.destinationLabel,
                    filenameSuffix = s.filenameSuffix,
                    keepOrientation = s.keepOrientationDefault,
                    preserveColorProfile = s.preserveColorProfileDefault,
                    deepScrubMode = s.deepScrubDefault,
                    anonymizeFilenames = s.anonymizeFilenamesDefault,
                    stripMotionPhotoTrailer = s.stripMotionTrailersDefault,
                    redactHistoryValues = s.redactHistoryValues,
                    includeIntegrityHashes = s.includeIntegrityHashesDefault,
                    stripVideoCoverArt = s.stripVideoCoverArtDefault
                )
            }
            refreshResumableBatch()
        }
    }

    fun consumeSnackbar() {
        _snackbarMessage.value = null
    }

    fun consumeNavigateToBrowser() {
        _pendingNavigateToBrowser.value = false
    }

    private fun showMessage(msg: String) {
        _snackbarMessage.value = msg
    }

    // -------------------------------------------------------------------------
    // App Shortcuts & One-Tap Clean & Share
    // -------------------------------------------------------------------------

    fun requestShortcutFilter(filter: SelectionFilter) {
        _browserState.update { it.copy(activeFilter = filter, selectedFormatFilter = null) }
        _pendingNavigateToBrowser.value = true
    }

    fun handleSharedUrisForQuickShare(uris: List<Uri>) {
        if (uris.isEmpty()) return
        viewModelScope.launch {
            val items = withContext(Dispatchers.IO) {
                uris.mapNotNull { uri ->
                    runCatching { safRepository.takePersistablePermission(uri, writeAccess = false) }
                    safRepository.buildMediaItemFromDocumentUri(uri)
                }
            }
            if (items.isNotEmpty()) {
                _quickShareState.value = QuickShareState(
                    items = items,
                    preset = CleaningPreset.SOCIAL_SHARE,
                    isProcessing = false,
                    isVisible = true
                )
            }
        }
    }

    fun setQuickSharePreset(preset: CleaningPreset) {
        _quickShareState.update { it.copy(preset = preset) }
    }

    fun dismissQuickShare() {
        _quickShareState.value = QuickShareState()
    }

    fun openQuickShareInBrowser() {
        val items = _quickShareState.value.items
        _quickShareState.value = QuickShareState()
        if (items.isEmpty()) return
        _browserState.update { state ->
            val map = LinkedHashMap<String, MediaItem>()
            state.allItems.forEach { map[it.uriString] = it }
            items.forEach { map[it.uriString] = it }
            state.copy(
                allItems = map.values.toList(),
                selectedUris = state.selectedUris + items.map { it.uriString },
                activeFilter = SelectionFilter.ALL
            )
        }
        _pendingNavigateToBrowser.value = true
    }

    fun runQuickShareAndSend(onReadyIntent: (Intent) -> Unit) {
        val snapshot = _quickShareState.value
        if (snapshot.items.isEmpty() || snapshot.isProcessing) return
        viewModelScope.launch {
            _quickShareState.update { it.copy(isProcessing = true, progressText = "Scrubbing ${snapshot.items.size} file(s)…") }
            val opts = CleaningOptions().applyPreset(snapshot.preset)
            val cleanedFiles = withContext(Dispatchers.IO) {
                cleanerEngine.cleanupOldQuickShareFiles(maxAgeMs = 10L * 60L * 1000L)
                snapshot.items.mapIndexedNotNull { idx, item ->
                    cleanerEngine.cleanToQuickShareFile(item, opts, idx, snapshot.items.size)
                }
            }
            if (cleanedFiles.isEmpty()) {
                _quickShareState.update { it.copy(isProcessing = false, progressText = "") }
                showMessage("Could not clean shared file(s) safely.")
                return@launch
            }
            val intent = safRepository.buildShareCacheFilesIntent(cleanedFiles)
            _quickShareState.value = QuickShareState()
            if (intent != null) {
                onReadyIntent(intent)
                showMessage("Scrubbed ${cleanedFiles.size} file(s) — zero storage clutter!")
            } else {
                showMessage("Could not prepare share intent.")
            }
        }
    }

    // -------------------------------------------------------------------------
    // File & Folder Selection
    // -------------------------------------------------------------------------

    fun addPickedFiles(uris: List<Uri>, presetFilter: SelectionFilter = SelectionFilter.ALL) {
        if (uris.isEmpty()) return
        viewModelScope.launch {
            _browserState.update { it.copy(isScanning = true, scanMessage = "Reading ${uris.size} file(s)…") }
            val added = withContext(Dispatchers.IO) {
                uris.mapNotNull { uri ->
                    runCatching { safRepository.takePersistablePermission(uri, writeAccess = true) }
                    safRepository.buildMediaItemFromDocumentUri(uri)
                }
            }
            _browserState.update { state ->
                val map = LinkedHashMap<String, MediaItem>()
                state.allItems.forEach { map[it.uriString] = it }
                added.forEach { map[it.uriString] = it }
                val newSelected = state.selectedUris + added.map { it.uriString }
                state.copy(
                    allItems = map.values.toList(),
                    selectedUris = newSelected,
                    activeFilter = presetFilter,
                    isScanning = false,
                    scanMessage = ""
                )
            }
            if (added.isNotEmpty()) {
                showMessage("Added ${added.size} file(s)")
            }
        }
    }

    fun addFolderTree(treeUri: Uri, presetFilter: SelectionFilter = SelectionFilter.ALL) {
        safRepository.takePersistablePermission(treeUri, writeAccess = true)
        val uriStr = treeUri.toString()
        val displayName = safRepository.getDisplayName(treeUri)
        val includeSub = settings.value.includeSubfoldersDefault

        val existing = _browserState.value.folders.firstOrNull { it.treeUriString == uriStr }
        if (existing != null) {
            rescanFolders()
            return
        }

        val folder = FolderSelection(
            treeUriString = uriStr,
            displayName = displayName,
            includeSubfolders = includeSub
        )
        _browserState.update {
            it.copy(
                folders = it.folders + folder,
                activeFilter = presetFilter
            )
        }
        rescanFolders(selectNewFromFolder = uriStr)
    }

    fun removeFolder(treeUriString: String) {
        _browserState.update { state ->
            val remainingFolders = state.folders.filterNot { it.treeUriString == treeUriString }
            val remainingItems = state.allItems.filterNot { it.folderTreeUri == treeUriString }
            val remainingUris = remainingItems.map { it.uriString }.toSet()
            state.copy(
                folders = remainingFolders,
                allItems = remainingItems,
                selectedUris = state.selectedUris.intersect(remainingUris),
                quickRiskMap = state.quickRiskMap.filterKeys { it in remainingUris }
            )
        }
    }

    fun toggleFolderRecursive(treeUriString: String) {
        _browserState.update { state ->
            state.copy(
                folders = state.folders.map {
                    if (it.treeUriString == treeUriString) it.copy(includeSubfolders = !it.includeSubfolders) else it
                }
            )
        }
        rescanFolders()
    }

    fun toggleSubfolderExclusion(treeUriString: String, subfolderPath: String) {
        _browserState.update { state ->
            state.copy(
                folders = state.folders.map { folder ->
                    if (folder.treeUriString == treeUriString) {
                        val updated = if (subfolderPath in folder.excludedSubfolders) {
                            folder.excludedSubfolders - subfolderPath
                        } else {
                            folder.excludedSubfolders + subfolderPath
                        }
                        folder.copy(excludedSubfolders = updated)
                    } else folder
                }
            )
        }
        rescanFolders()
    }

    fun rescanFolders(selectNewFromFolder: String? = null) {
        val foldersSnapshot = _browserState.value.folders
        if (foldersSnapshot.isEmpty()) return

        viewModelScope.launch {
            _browserState.update { it.copy(isScanning = true, scanMessage = "Scanning ${foldersSnapshot.size} folder(s)…") }

            val manualItems = _browserState.value.allItems.filter { it.folderTreeUri == null }
            val updatedFolders = mutableListOf<FolderSelection>()
            val scannedMap = LinkedHashMap<String, MediaItem>()
            manualItems.forEach { scannedMap[it.uriString] = it }

            var newlyAddedCount = 0
            val newlyAddedUris = HashSet<String>()

            withContext(Dispatchers.IO) {
                for (folder in foldersSnapshot) {
                    val result = safRepository.scanFolder(folder)
                    val imgCount = result.items.count { it.mediaType == MediaType.IMAGE }
                    val vidCount = result.items.count { it.mediaType == MediaType.VIDEO }
                    val audCount = result.items.count { it.mediaType == MediaType.AUDIO }
                    val docCount = result.items.count { it.mediaType == MediaType.DOCUMENT }
                    val totalBytes = result.items.sumOf { it.sizeBytes }
                    val mergedSubfolders = (folder.discoveredSubfolders + result.discoveredSubfolders).distinct().sorted()
                    updatedFolders.add(
                        folder.copy(
                            discoveredSubfolders = mergedSubfolders,
                            previewFileCount = result.items.size,
                            previewImageCount = imgCount,
                            previewVideoCount = vidCount,
                            previewAudioCount = audCount,
                            previewDocCount = docCount,
                            previewTotalBytes = totalBytes
                        )
                    )
                    for (item in result.items) {
                        scannedMap[item.uriString] = item
                        if (folder.treeUriString == selectNewFromFolder) {
                            newlyAddedUris.add(item.uriString)
                            newlyAddedCount++
                        }
                    }
                }
            }

            _browserState.update { state ->
                val validUris = scannedMap.keys
                val retained = state.selectedUris.intersect(validUris)
                val nextSelected = if (selectNewFromFolder != null) retained + newlyAddedUris else retained
                state.copy(
                    folders = updatedFolders,
                    allItems = scannedMap.values.toList(),
                    selectedUris = nextSelected,
                    isScanning = false,
                    scanMessage = ""
                )
            }
            if (selectNewFromFolder != null) {
                showMessage("Found $newlyAddedCount supported file(s)")
            }
        }
    }

    // -------------------------------------------------------------------------
    // Quick Pre-Clean Risk Badge Scanner
    // -------------------------------------------------------------------------

    fun scanBrowserRisks() {
        val items = _browserState.value.allItems
        if (items.isEmpty()) return
        riskScanJob?.cancel()
        riskScanJob = viewModelScope.launch {
            _browserState.update { it.copy(isRiskScanning = true) }
            val toScan = items.filter { it.uriString !in _browserState.value.quickRiskMap }.take(120)
            var highRiskFound = 0
            withContext(Dispatchers.IO) {
                for (item in toScan) {
                    val badge = inspector.quickScanRisk(
                        uri = item.uriString.toUri(),
                        fileName = item.name,
                        fileSizeBytes = item.sizeBytes,
                        mimeType = item.mimeType
                    )
                    if (badge.score >= 45) highRiskFound++
                    _browserState.update { s ->
                        s.copy(quickRiskMap = s.quickRiskMap + (item.uriString to badge))
                    }
                }
            }
            _browserState.update { it.copy(isRiskScanning = false) }
            showMessage("Risk scan complete • $highRiskFound high-risk file(s) flagged")
        }
    }

    fun selectHighRiskOnly() {
        val riskMap = _browserState.value.quickRiskMap
        if (riskMap.isEmpty()) {
            showMessage("Tap \"Scan Risks\" first to flag high-risk files.")
            return
        }
        val high = riskMap.filterValues { it.score >= 45 }.keys
        _browserState.update { state ->
            state.copy(selectedUris = state.allItems.map { it.uriString }.toSet().intersect(high))
        }
        showMessage("Selected ${high.size} high-risk file(s)")
    }

    // -------------------------------------------------------------------------
    // Bulk Selection Operations
    // -------------------------------------------------------------------------

    fun toggleItemSelection(uriString: String) {
        _browserState.update { state ->
            val next = if (uriString in state.selectedUris) state.selectedUris - uriString
            else state.selectedUris + uriString
            state.copy(selectedUris = next)
        }
    }

    fun selectAllFiles() {
        _browserState.update { state ->
            state.copy(selectedUris = state.allItems.map { it.uriString }.toSet())
        }
    }

    fun selectAllPhotos() {
        _browserState.update { state ->
            state.copy(
                selectedUris = state.allItems.filter { it.mediaType == MediaType.IMAGE }.map { it.uriString }.toSet()
            )
        }
    }

    fun selectAllVideos() {
        _browserState.update { state ->
            state.copy(
                selectedUris = state.allItems.filter { it.mediaType == MediaType.VIDEO }.map { it.uriString }.toSet()
            )
        }
    }

    fun selectByFormat(format: SupportedFormat) {
        _browserState.update { state ->
            state.copy(
                selectedUris = state.selectedUris +
                    state.allItems.filter { it.format == format }.map { it.uriString }
            )
        }
    }

    fun selectByFolder(folderName: String) {
        _browserState.update { state ->
            state.copy(
                selectedUris = state.selectedUris +
                    state.allItems.filter { it.folderName == folderName }.map { it.uriString }
            )
        }
    }

    fun deselectAll() {
        _browserState.update { it.copy(selectedUris = emptySet()) }
    }

    fun invertSelection() {
        _browserState.update { state ->
            val all = state.allItems.map { it.uriString }.toSet()
            state.copy(selectedUris = all - state.selectedUris)
        }
    }

    fun setSearchQuery(query: String) {
        _browserState.update { it.copy(searchQuery = query) }
    }

    fun setActiveFilter(filter: SelectionFilter) {
        _browserState.update { it.copy(activeFilter = filter, selectedFormatFilter = null) }
    }

    fun setFormatFilter(format: SupportedFormat?) {
        _browserState.update { it.copy(selectedFormatFilter = format) }
    }

    fun setSort(option: SortOption) {
        _browserState.update { state ->
            val dir = if (state.sortOption == option) {
                if (state.sortDirection == SortDirection.ASC) SortDirection.DESC else SortDirection.ASC
            } else {
                if (option == SortOption.NAME || option == SortOption.TYPE) SortDirection.ASC else SortDirection.DESC
            }
            state.copy(sortOption = option, sortDirection = dir)
        }
    }

    fun toggleGridView() {
        _browserState.update { it.copy(isGridView = !it.isGridView) }
    }

    fun clearBrowser() {
        riskScanJob?.cancel()
        _browserState.update { BrowserUiState() }
    }

    // -------------------------------------------------------------------------
    // Metadata Preview
    // -------------------------------------------------------------------------

    fun loadPreviewForSelection(singleItem: MediaItem? = null) {
        val targetItems = if (singleItem != null) {
            listOf(singleItem)
        } else {
            _browserState.value.selectedItems.take(50)
        }
        if (targetItems.isEmpty()) return

        _previewState.value = PreviewUiState(
            isLoading = true,
            items = targetItems,
            activeIndex = 0,
            reports = emptyMap()
        )
        inspectPreviewItem(0)
    }

    fun selectPreviewIndex(index: Int) {
        val items = _previewState.value.items
        if (index !in items.indices) return
        _previewState.update { it.copy(activeIndex = index) }
        if (!_previewState.value.reports.containsKey(items[index].uriString)) {
            inspectPreviewItem(index)
        }
    }

    private fun inspectPreviewItem(index: Int) {
        val item = _previewState.value.items.getOrNull(index) ?: return
        viewModelScope.launch {
            _previewState.update { it.copy(isLoading = true, errorMessage = null) }
            val report = withContext(Dispatchers.IO) {
                inspector.inspectUri(
                    uri = item.uriString.toUri(),
                    fileName = item.name,
                    fileSizeBytes = item.sizeBytes,
                    mimeType = item.mimeType
                )
            }
            _previewState.update { state ->
                state.copy(
                    isLoading = false,
                    reports = state.reports + (item.uriString to report)
                )
            }
        }
    }

    // -------------------------------------------------------------------------
    // Cleaning Options, WorkManager & Resumable Batch Queue
    // -------------------------------------------------------------------------

    fun updateCleaningOptions(transform: (CleaningOptions) -> CleaningOptions) {
        _cleaningOptions.update(transform)
    }

    fun applyCleaningPreset(preset: CleaningPreset) {
        _cleaningOptions.update { it.applyPreset(preset) }
    }

    fun setDestinationFolder(treeUri: Uri, saveAsDefault: Boolean = false) {
        safRepository.takePersistablePermission(treeUri, writeAccess = true)
        val label = safRepository.getDisplayName(treeUri)
        val uriStr = treeUri.toString()
        _cleaningOptions.update {
            it.copy(destinationTreeUri = uriStr, destinationLabel = label)
        }
        if (saveAsDefault) {
            viewModelScope.launch {
                settingsRepository.setDefaultDestination(uriStr, label)
            }
        }
    }

    fun startCleaningBatch(onStarted: (String) -> Unit) {
        val items = _browserState.value.selectedItems
        if (items.isEmpty()) {
            showMessage("Select at least one file first.")
            return
        }
        val opts = _cleaningOptions.value
        if (!opts.verifyOnlyMode && opts.mode == CleaningMode.SAFE_COPY && opts.destinationTreeUri.isNullOrBlank()) {
            showMessage("Choose a destination folder for Safe Mode copies.")
            return
        }

        val batchId = UUID.randomUUID().toString()
        _activeBatchId.value = batchId
        _activeResult.value = null
        batchProcessor.resetProgress()

        val payload = BatchJobPayload(
            batchId = batchId,
            items = items,
            options = opts
        )
        container.batchJobStore.saveJob(payload)
        enqueueBatchWorker(batchId, onStarted)
    }

    fun refreshResumableBatch() {
        viewModelScope.launch {
            val job = historyRepository.getLatestResumableJob()
            if (job != null && container.batchJobStore.loadJob(job.batchId) != null &&
                batchProgress.value?.isRunning != true
            ) {
                _resumableBatch.value = job
            } else {
                _resumableBatch.value = null
            }
        }
    }

    fun resumeInterruptedBatch(onStarted: (String) -> Unit) {
        val job = _resumableBatch.value ?: return
        _resumableBatch.value = null
        _activeBatchId.value = job.batchId
        _activeResult.value = null
        batchProcessor.resetProgress()
        enqueueBatchWorker(job.batchId, onStarted)
    }

    fun discardInterruptedBatch() {
        val job = _resumableBatch.value ?: return
        _resumableBatch.value = null
        viewModelScope.launch {
            historyRepository.deleteJobState(job.batchId)
            container.batchJobStore.deleteJob(job.batchId)
            showMessage("Discarded interrupted batch")
        }
    }

    private fun enqueueBatchWorker(batchId: String, onStarted: (String) -> Unit) {
        val request = OneTimeWorkRequestBuilder<BatchCleanWorker>()
            .setInputData(workDataOf(BatchCleanWorker.KEY_BATCH_ID to batchId))
            .setExpedited(OutOfQuotaPolicy.RUN_AS_NON_EXPEDITED_WORK_REQUEST)
            .build()

        workManager.enqueueUniqueWork(
            BatchCleanWorker.UNIQUE_WORK_NAME,
            ExistingWorkPolicy.REPLACE,
            request
        )

        workObserverJob?.cancel()
        workObserverJob = viewModelScope.launch {
            val finishedInfo = workManager.getWorkInfoByIdFlow(request.id).first { info ->
                info != null && (info.state == WorkInfo.State.SUCCEEDED ||
                    info.state == WorkInfo.State.FAILED ||
                    info.state == WorkInfo.State.CANCELLED)
            }
            if (finishedInfo != null) {
                val saved = historyRepository.loadBatchWithItems(batchId)
                if (saved != null) {
                    _activeResult.value = saved
                }
                refreshResumableBatch()
            }
        }

        onStarted(batchId)
    }

    fun cancelActiveBatch() {
        batchProcessor.requestCancel()
        workManager.cancelUniqueWork(BatchCleanWorker.UNIQUE_WORK_NAME)
        showMessage("Cancelling batch…")
    }

    fun loadBatchReport(batchId: String, onLoaded: () -> Unit = {}) {
        viewModelScope.launch {
            val summary = historyRepository.loadBatchWithItems(batchId)
            if (summary != null) {
                _activeResult.value = summary
                onLoaded()
            } else {
                showMessage("Report not found.")
            }
        }
    }

    // -------------------------------------------------------------------------
    // Recovery Backups & Live Self-Audit
    // -------------------------------------------------------------------------

    fun refreshBackups() {
        viewModelScope.launch {
            val list = withContext(Dispatchers.IO) { backupManager.listBackups() }
            _backups.value = list
        }
    }

    fun deleteBackup(entry: BackupEntry) {
        viewModelScope.launch {
            withContext(Dispatchers.IO) { backupManager.deleteBackup(entry.absolutePath) }
            refreshBackups()
            showMessage("Deleted backup ${entry.fileName}")
        }
    }

    fun clearAllBackups() {
        viewModelScope.launch {
            val freed = withContext(Dispatchers.IO) { backupManager.clearAllBackups() }
            refreshBackups()
            refreshStorageAudit()
            showMessage("Cleared backups (${FormatUtils.formatFileSize(freed)} freed)")
        }
    }

    fun buildShareBackupIntent(entry: BackupEntry): Intent? =
        backupManager.buildShareBackupIntent(entry)

    fun refreshStorageAudit() {
        val ctx = getApplication<Application>()
        viewModelScope.launch {
            val stats = withContext(Dispatchers.IO) {
                val pkgInfo = runCatching {
                    @Suppress("DEPRECATION")
                    ctx.packageManager.getPackageInfo(
                        ctx.packageName,
                        android.content.pm.PackageManager.GET_PERMISSIONS
                    )
                }.getOrNull()
                val perms = pkgInfo?.requestedPermissions?.toList().orEmpty().sorted()
                StorageAuditStats(
                    cacheBytes = dirSize(ctx.cacheDir),
                    backupBytes = dirSize(backupManager.backupDir),
                    dbBytes = ctx.getDatabasePath("metaclean.db").takeIf { it.exists() }?.length() ?: 0L,
                    jobManifestBytes = dirSize(File(ctx.filesDir, "batch_jobs")),
                    declaredPermissions = perms
                )
            }
            _storageAudit.value = stats
        }
    }

    fun wipeTempCacheAndBackups() {
        val ctx = getApplication<Application>()
        viewModelScope.launch {
            val freed = withContext(Dispatchers.IO) {
                var total = 0L
                total += deleteChildren(File(ctx.cacheDir, "cleaned"))
                total += deleteChildren(File(ctx.cacheDir, "quick_share"))
                total += deleteChildren(File(ctx.cacheDir, "reports"))
                total += backupManager.clearAllBackups()
                total
            }
            refreshBackups()
            refreshStorageAudit()
            showMessage("Wiped temp cache & backups (${FormatUtils.formatFileSize(freed)} freed)")
        }
    }

    private fun dirSize(dir: File): Long {
        if (!dir.exists()) return 0L
        return dir.walkTopDown().filter { it.isFile }.sumOf { it.length() }
    }

    private fun deleteChildren(dir: File): Long {
        if (!dir.exists()) return 0L
        var freed = 0L
        dir.listFiles()?.forEach { f ->
            if (f.isFile) {
                freed += f.length()
                f.delete()
            } else if (f.isDirectory) {
                freed += deleteChildren(f)
                f.delete()
            }
        }
        return freed
    }

    // -------------------------------------------------------------------------
    // Export / Share / Open Helpers
    // -------------------------------------------------------------------------

    fun buildOpenFolderIntent(treeUriString: String?): Intent? {
        if (treeUriString.isNullOrBlank()) return null
        return safRepository.buildOpenFolderIntent(treeUriString)
    }

    fun buildShareCleanedIntent(summary: CleaningBatchSummary): Intent? {
        val uris = summary.items.mapNotNull { it.outputUri?.let(Uri::parse) }
        return safRepository.buildShareFilesIntent(uris)
    }

    fun buildExportReportIntent(
        summary: CleaningBatchSummary,
        format: ExportFormat = ExportFormat.TXT
    ): Intent? {
        val text = ReportFormatter.format(summary, format)
        val fileName = "MetaClean_Report_${summary.batchId.take(8)}.${format.extension}"
        return safRepository.exportTextReportToCacheAndShare(text, fileName, format.mimeType)
    }

    // -------------------------------------------------------------------------
    // Settings Actions
    // -------------------------------------------------------------------------

    fun setThemePreference(pref: ThemePreference) {
        viewModelScope.launch { settingsRepository.setTheme(pref) }
    }

    fun setDefaultMode(mode: CleaningMode) {
        viewModelScope.launch { settingsRepository.setDefaultMode(mode) }
        _cleaningOptions.update { it.copy(mode = mode) }
    }

    fun setFilenameSuffix(suffix: String) {
        viewModelScope.launch { settingsRepository.setFilenameSuffix(suffix) }
        _cleaningOptions.update { it.copy(filenameSuffix = suffix) }
    }

    fun setIncludeSubfoldersDefault(value: Boolean) {
        viewModelScope.launch { settingsRepository.setIncludeSubfoldersDefault(value) }
    }

    fun setKeepOrientationDefault(value: Boolean) {
        viewModelScope.launch { settingsRepository.setKeepOrientationDefault(value) }
        _cleaningOptions.update { it.copy(keepOrientation = value) }
    }

    fun setDeepScrubDefault(value: Boolean) {
        viewModelScope.launch { settingsRepository.setDeepScrubDefault(value) }
        _cleaningOptions.update { it.copy(deepScrubMode = value) }
    }

    fun setAnonymizeFilenamesDefault(value: Boolean) {
        viewModelScope.launch { settingsRepository.setAnonymizeFilenamesDefault(value) }
        _cleaningOptions.update { it.copy(anonymizeFilenames = value) }
    }

    fun setStripMotionTrailersDefault(value: Boolean) {
        viewModelScope.launch { settingsRepository.setStripMotionTrailersDefault(value) }
        _cleaningOptions.update { it.copy(stripMotionPhotoTrailer = value) }
    }

    fun setPreserveColorProfileDefault(value: Boolean) {
        viewModelScope.launch { settingsRepository.setPreserveColorProfileDefault(value) }
        _cleaningOptions.update { it.copy(preserveColorProfile = value) }
    }

    fun setRedactHistoryValues(value: Boolean) {
        viewModelScope.launch { settingsRepository.setRedactHistoryValues(value) }
        _cleaningOptions.update { it.copy(redactHistoryValues = value) }
    }

    fun setBiometricLockHistory(value: Boolean) {
        viewModelScope.launch { settingsRepository.setBiometricLockHistory(value) }
    }

    fun setIncludeIntegrityHashesDefault(value: Boolean) {
        viewModelScope.launch { settingsRepository.setIncludeIntegrityHashesDefault(value) }
        _cleaningOptions.update { it.copy(includeIntegrityHashes = value) }
    }

    fun setStripVideoCoverArtDefault(value: Boolean) {
        viewModelScope.launch { settingsRepository.setStripVideoCoverArtDefault(value) }
        _cleaningOptions.update { it.copy(stripVideoCoverArt = value) }
    }

    fun clearDefaultDestination() {
        viewModelScope.launch {
            settingsRepository.setDefaultDestination(null, "Ask every time")
        }
        _cleaningOptions.update {
            it.copy(destinationTreeUri = null, destinationLabel = "Select destination folder")
        }
    }

    fun clearHistory() {
        viewModelScope.launch {
            historyRepository.clearAll()
            _resumableBatch.value = null
            showMessage("Cleaning history cleared")
        }
    }
}
