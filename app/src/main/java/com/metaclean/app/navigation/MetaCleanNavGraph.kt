package com.metaclean.app.navigation

import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.fragment.app.FragmentActivity
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.metaclean.app.domain.SelectionFilter
import com.metaclean.app.ui.MetaCleanViewModel
import com.metaclean.app.ui.components.CleaningOptionsBottomSheet
import com.metaclean.app.ui.screens.BackupsScreen
import com.metaclean.app.ui.screens.CleaningScreen
import com.metaclean.app.ui.screens.FileBrowserScreen
import com.metaclean.app.ui.screens.FolderManagerSheet
import com.metaclean.app.ui.screens.HistoryScreen
import com.metaclean.app.ui.screens.HomeScreen
import com.metaclean.app.ui.screens.MetadataPreviewScreen
import com.metaclean.app.ui.screens.PrivacyScreen
import com.metaclean.app.ui.screens.QuickShareSheet
import com.metaclean.app.ui.screens.ResultsScreen
import com.metaclean.app.ui.screens.SettingsScreen
import com.metaclean.app.ui.theme.VaultTheme
import com.metaclean.app.utils.BiometricAuthHelper

object Routes {
    const val HOME = "home"
    const val BROWSER = "browser"
    const val PREVIEW = "preview"
    const val CLEANING = "cleaning"
    const val RESULTS = "results"
    const val SETTINGS = "settings"
    const val PRIVACY = "privacy"
    const val HISTORY = "history"
    const val BACKUPS = "backups"
}

@Composable
fun MetaCleanNavGraph(viewModel: MetaCleanViewModel) {
    val navController = rememberNavController()
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }

    val stats by viewModel.dashboardStats.collectAsState()
    val recentBatches by viewModel.recentBatches.collectAsState()
    val allBatches by viewModel.allBatches.collectAsState()
    val browserState by viewModel.browserState.collectAsState()
    val previewState by viewModel.previewState.collectAsState()
    val quickShareState by viewModel.quickShareState.collectAsState()
    val resumableBatch by viewModel.resumableBatch.collectAsState()
    val backups by viewModel.backups.collectAsState()
    val storageAudit by viewModel.storageAudit.collectAsState()
    val progress by viewModel.batchProgress.collectAsState()
    val activeResult by viewModel.activeResult.collectAsState()
    val cleaningOptions by viewModel.cleaningOptions.collectAsState()
    val settings by viewModel.settings.collectAsState()
    val snackbarMsg by viewModel.snackbarMessage.collectAsState()
    val pendingOpenBrowser by viewModel.pendingNavigateToBrowser.collectAsState()

    var showFolderSheet by remember { mutableStateOf(false) }
    var showCleanSheet by remember { mutableStateOf(false) }
    var pendingPresetFilter by remember { mutableStateOf(SelectionFilter.ALL) }
    var destinationForSettings by remember { mutableStateOf(false) }

    LaunchedEffect(pendingOpenBrowser) {
        if (pendingOpenBrowser) {
            viewModel.consumeNavigateToBrowser()
            if (navController.currentDestination?.route != Routes.BROWSER) {
                navController.navigate(Routes.BROWSER)
            }
        }
    }

    LaunchedEffect(snackbarMsg) {
        snackbarMsg?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            viewModel.consumeSnackbar()
        }
    }

    LaunchedEffect(activeResult, progress?.isRunning) {
        if (activeResult != null && progress?.isRunning == false &&
            navController.currentDestination?.route == Routes.CLEANING
        ) {
            navController.navigate(Routes.RESULTS) {
                popUpTo(Routes.HOME)
            }
        }
    }

    val pickMultipleMediaLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenMultipleDocuments()
    ) { uris ->
        if (uris.isNotEmpty()) {
            viewModel.addPickedFiles(uris, presetFilter = pendingPresetFilter)
            if (navController.currentDestination?.route != Routes.BROWSER) {
                navController.navigate(Routes.BROWSER)
            }
        }
    }

    val pickSourceFolderLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree()
    ) { uri ->
        if (uri != null) {
            viewModel.addFolderTree(uri, presetFilter = pendingPresetFilter)
            if (navController.currentDestination?.route != Routes.BROWSER) {
                navController.navigate(Routes.BROWSER)
            }
        }
    }

    val pickDestFolderLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree()
    ) { uri ->
        if (uri != null) {
            viewModel.setDestinationFolder(uri, saveAsDefault = destinationForSettings)
            destinationForSettings = false
        }
    }

    fun launchSafeIntent(intent: Intent?, chooserTitle: String? = null) {
        if (intent == null) return
        runCatching {
            if (chooserTitle != null) {
                context.startActivity(Intent.createChooser(intent, chooserTitle))
            } else {
                context.startActivity(intent)
            }
        }
    }

    fun openWithOptionalBiometricGate(onAuthorized: () -> Unit) {
        val activity = context as? FragmentActivity
        if (settings.biometricLockHistory && activity != null) {
            BiometricAuthHelper.authenticate(
                activity = activity,
                onSuccess = onAuthorized,
                onError = { /* Keep user on current screen */ }
            )
        } else {
            onAuthorized()
        }
    }

    val p = VaultTheme.palette
    Scaffold(
        containerColor = p.bgCanvas,
        snackbarHost = {
            SnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier
                    .navigationBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 14.dp)
            ) { data ->
                Surface(
                    shape = CircleShape,
                    color = if (p.isDark) Color(0xF2181C22) else Color(0xF2101614),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.12f)),
                    shadowElevation = 8.dp
                ) {
                    Text(
                        text = data.visuals.message,
                        modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp),
                        style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.5.sp),
                        color = Color.White
                    )
                }
            }
        },
        contentWindowInsets = WindowInsets(0, 0, 0, 0)
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            NavHost(
                navController = navController,
                startDestination = Routes.HOME
            ) {
                composable(Routes.HOME) {
                    HomeScreen(
                        stats = stats,
                        recentBatches = recentBatches,
                        hasActiveBatch = progress?.isRunning == true,
                        resumableBatch = resumableBatch,
                        onCleanPhotos = {
                            pendingPresetFilter = SelectionFilter.PHOTOS
                            pickMultipleMediaLauncher.launch(arrayOf("image/*"))
                        },
                        onCleanVideos = {
                            pendingPresetFilter = SelectionFilter.VIDEOS
                            pickMultipleMediaLauncher.launch(arrayOf("video/*"))
                        },
                        onBulkClean = {
                            pendingPresetFilter = SelectionFilter.ALL
                            navController.navigate(Routes.BROWSER)
                        },
                        onSelectFolder = {
                            pendingPresetFilter = SelectionFilter.ALL
                            pickSourceFolderLauncher.launch(null)
                        },
                        onOpenSettings = { navController.navigate(Routes.SETTINGS) },
                        onOpenPrivacy = { navController.navigate(Routes.PRIVACY) },
                        onOpenHistory = {
                            openWithOptionalBiometricGate {
                                navController.navigate(Routes.HISTORY)
                            }
                        },
                        onOpenBatchReport = { batchId ->
                            openWithOptionalBiometricGate {
                                viewModel.loadBatchReport(batchId) {
                                    navController.navigate(Routes.RESULTS)
                                }
                            }
                        },
                        onResumeActiveBatch = {
                            navController.navigate(Routes.CLEANING)
                        },
                        onResumeInterruptedBatch = {
                            viewModel.resumeInterruptedBatch {
                                navController.navigate(Routes.CLEANING) {
                                    popUpTo(Routes.HOME)
                                }
                            }
                        },
                        onDiscardInterruptedBatch = viewModel::discardInterruptedBatch
                    )
                }

                composable(Routes.BROWSER) {
                    FileBrowserScreen(
                        state = browserState,
                        onBack = { navController.popBackStack() },
                        onPickFiles = {
                            pendingPresetFilter = browserState.activeFilter
                            pickMultipleMediaLauncher.launch(
                                arrayOf("image/*", "video/*", "audio/*", "application/pdf")
                            )
                        },
                        onOpenFolders = { showFolderSheet = true },
                        onToggleSelection = viewModel::toggleItemSelection,
                        onSelectAll = viewModel::selectAllFiles,
                        onSelectAllPhotos = viewModel::selectAllPhotos,
                        onSelectAllVideos = viewModel::selectAllVideos,
                        onSelectByFormat = viewModel::selectByFormat,
                        onSelectByFolder = viewModel::selectByFolder,
                        onSelectHighRisk = viewModel::selectHighRiskOnly,
                        onScanRisks = viewModel::scanBrowserRisks,
                        onDeselectAll = viewModel::deselectAll,
                        onInvertSelection = viewModel::invertSelection,
                        onSearchChange = viewModel::setSearchQuery,
                        onFilterChange = viewModel::setActiveFilter,
                        onFormatFilterChange = viewModel::setFormatFilter,
                        onSortChange = viewModel::setSort,
                        onToggleGridView = viewModel::toggleGridView,
                        onPreviewSelected = {
                            viewModel.loadPreviewForSelection()
                            navController.navigate(Routes.PREVIEW)
                        },
                        onPreviewSingle = { item ->
                            viewModel.loadPreviewForSelection(singleItem = item)
                            navController.navigate(Routes.PREVIEW)
                        },
                        onCleanSelected = { showCleanSheet = true }
                    )
                }

                composable(Routes.PREVIEW) {
                    MetadataPreviewScreen(
                        state = previewState,
                        onBack = { navController.popBackStack() },
                        onSelectIndex = viewModel::selectPreviewIndex,
                        onCleanNow = { showCleanSheet = true }
                    )
                }

                composable(Routes.CLEANING) {
                    CleaningScreen(
                        progress = progress,
                        onCancel = viewModel::cancelActiveBatch,
                        onDoneNavigateHome = {
                            navController.popBackStack(Routes.HOME, inclusive = false)
                        }
                    )
                }

                composable(Routes.RESULTS) {
                    ResultsScreen(
                        summary = activeResult,
                        onBackHome = {
                            navController.popBackStack(Routes.HOME, inclusive = false)
                        },
                        onCleanAnother = {
                            viewModel.clearBrowser()
                            navController.navigate(Routes.BROWSER) {
                                popUpTo(Routes.HOME)
                            }
                        },
                        onOpenFolder = {
                            val intent = viewModel.buildOpenFolderIntent(activeResult?.destinationTreeUri)
                            launchSafeIntent(intent, "Open cleaned folder")
                        },
                        onShareCleaned = {
                            activeResult?.let { summary ->
                                launchSafeIntent(viewModel.buildShareCleanedIntent(summary), "Share cleaned files")
                            }
                        },
                        onExportReport = { format ->
                            activeResult?.let { summary ->
                                launchSafeIntent(
                                    viewModel.buildExportReportIntent(summary, format),
                                    "Export ${format.label} report"
                                )
                            }
                        }
                    )
                }

                composable(Routes.SETTINGS) {
                    SettingsScreen(
                        settings = settings,
                        onBack = { navController.popBackStack() },
                        onThemeChange = viewModel::setThemePreference,
                        onDefaultModeChange = viewModel::setDefaultMode,
                        onPickDefaultDestination = {
                            destinationForSettings = true
                            pickDestFolderLauncher.launch(null)
                        },
                        onClearDefaultDestination = viewModel::clearDefaultDestination,
                        onSuffixChange = viewModel::setFilenameSuffix,
                        onToggleIncludeSubfolders = viewModel::setIncludeSubfoldersDefault,
                        onToggleKeepOrientation = viewModel::setKeepOrientationDefault,
                        onTogglePreserveColor = viewModel::setPreserveColorProfileDefault,
                        onToggleDeepScrub = viewModel::setDeepScrubDefault,
                        onToggleAnonymizeFilenames = viewModel::setAnonymizeFilenamesDefault,
                        onToggleStripTrailers = viewModel::setStripMotionTrailersDefault,
                        onToggleRedactHistory = viewModel::setRedactHistoryValues,
                        onToggleBiometricLock = viewModel::setBiometricLockHistory,
                        onToggleIncludeHashes = viewModel::setIncludeIntegrityHashesDefault,
                        onToggleStripVideoCoverArt = viewModel::setStripVideoCoverArtDefault,
                        onOpenBackups = {
                            viewModel.refreshBackups()
                            navController.navigate(Routes.BACKUPS)
                        },
                        onOpenPrivacy = { navController.navigate(Routes.PRIVACY) },
                        onClearHistory = viewModel::clearHistory
                    )
                }

                composable(Routes.PRIVACY) {
                    PrivacyScreen(
                        audit = storageAudit,
                        onRefreshAudit = viewModel::refreshStorageAudit,
                        onWipeCacheAndBackups = viewModel::wipeTempCacheAndBackups,
                        onBack = { navController.popBackStack() }
                    )
                }

                composable(Routes.HISTORY) {
                    HistoryScreen(
                        batches = allBatches,
                        onBack = { navController.popBackStack() },
                        onOpenBatch = { batchId ->
                            viewModel.loadBatchReport(batchId) {
                                navController.navigate(Routes.RESULTS)
                            }
                        }
                    )
                }

                composable(Routes.BACKUPS) {
                    BackupsScreen(
                        backups = backups,
                        onBack = { navController.popBackStack() },
                        onShareBackup = { entry ->
                            launchSafeIntent(viewModel.buildShareBackupIntent(entry), "Export backup")
                        },
                        onDeleteBackup = viewModel::deleteBackup,
                        onClearAll = viewModel::clearAllBackups
                    )
                }
            }
        }
    }

    if (showFolderSheet) {
        FolderManagerSheet(
            folders = browserState.folders,
            onDismiss = { showFolderSheet = false },
            onAddFolder = {
                pendingPresetFilter = browserState.activeFilter
                pickSourceFolderLauncher.launch(null)
            },
            onRemoveFolder = viewModel::removeFolder,
            onToggleRecursive = viewModel::toggleFolderRecursive,
            onToggleExcludeSubfolder = viewModel::toggleSubfolderExclusion,
            onRescan = { viewModel.rescanFolders() }
        )
    }

    if (showCleanSheet) {
        CleaningOptionsBottomSheet(
            selectedCount = browserState.selectedCount,
            selectedTotalBytes = browserState.selectedTotalBytes,
            options = cleaningOptions,
            onDismiss = { showCleanSheet = false },
            onPickDestination = {
                destinationForSettings = false
                pickDestFolderLauncher.launch(null)
            },
            onUpdateOptions = viewModel::updateCleaningOptions,
            onStartCleaning = {
                showCleanSheet = false
                viewModel.startCleaningBatch {
                    navController.navigate(Routes.CLEANING) {
                        popUpTo(Routes.HOME)
                    }
                }
            }
        )
    }

    if (quickShareState.isVisible) {
        QuickShareSheet(
            state = quickShareState,
            onSelectPreset = viewModel::setQuickSharePreset,
            onScrubAndShare = {
                viewModel.runQuickShareAndSend { intent ->
                    launchSafeIntent(intent, "Share cleaned files")
                }
            },
            onOpenFullBrowser = viewModel::openQuickShareInBrowser,
            onDismiss = viewModel::dismissQuickShare
        )
    }
}
