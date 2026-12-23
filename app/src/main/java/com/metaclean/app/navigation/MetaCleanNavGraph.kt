package com.metaclean.app.navigation

import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.metaclean.app.domain.SelectionFilter
import com.metaclean.app.ui.MetaCleanViewModel
import com.metaclean.app.ui.components.CleaningOptionsBottomSheet
import com.metaclean.app.ui.screens.CleaningScreen
import com.metaclean.app.ui.screens.FileBrowserScreen
import com.metaclean.app.ui.screens.FolderManagerSheet
import com.metaclean.app.ui.screens.HistoryScreen
import com.metaclean.app.ui.screens.HomeScreen
import com.metaclean.app.ui.screens.MetadataPreviewScreen
import com.metaclean.app.ui.screens.PrivacyScreen
import com.metaclean.app.ui.screens.ResultsScreen
import com.metaclean.app.ui.screens.SettingsScreen

object Routes {
    const val HOME = "home"
    const val BROWSER = "browser"
    const val PREVIEW = "preview"
    const val CLEANING = "cleaning"
    const val RESULTS = "results"
    const val SETTINGS = "settings"
    const val PRIVACY = "privacy"
    const val HISTORY = "history"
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

    // Auto-navigate from Cleaning screen to Results once WorkManager finishes & report loads
    LaunchedEffect(activeResult, progress?.isRunning) {
        if (activeResult != null && progress?.isRunning == false &&
            navController.currentDestination?.route == Routes.CLEANING
        ) {
            navController.navigate(Routes.RESULTS) {
                popUpTo(Routes.HOME)
            }
        }
    }

    // SAF Launchers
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

    Scaffold(
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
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
                        onOpenHistory = { navController.navigate(Routes.HISTORY) },
                        onOpenBatchReport = { batchId ->
                            viewModel.loadBatchReport(batchId) {
                                navController.navigate(Routes.RESULTS)
                            }
                        },
                        onResumeActiveBatch = {
                            navController.navigate(Routes.CLEANING)
                        }
                    )
                }

                composable(Routes.BROWSER) {
                    FileBrowserScreen(
                        state = browserState,
                        onBack = { navController.popBackStack() },
                        onPickFiles = {
                            pendingPresetFilter = browserState.activeFilter
                            pickMultipleMediaLauncher.launch(arrayOf("image/*", "video/*"))
                        },
                        onOpenFolders = { showFolderSheet = true },
                        onToggleSelection = viewModel::toggleItemSelection,
                        onSelectAll = viewModel::selectAllFiles,
                        onSelectAllPhotos = viewModel::selectAllPhotos,
                        onSelectAllVideos = viewModel::selectAllVideos,
                        onSelectByFormat = viewModel::selectByFormat,
                        onSelectByFolder = viewModel::selectByFolder,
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
                        onExportReport = {
                            activeResult?.let { summary ->
                                launchSafeIntent(viewModel.buildExportReportIntent(summary), "Export cleaning report")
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
                        onOpenPrivacy = { navController.navigate(Routes.PRIVACY) },
                        onClearHistory = viewModel::clearHistory
                    )
                }

                composable(Routes.PRIVACY) {
                    PrivacyScreen(onBack = { navController.popBackStack() })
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
}
