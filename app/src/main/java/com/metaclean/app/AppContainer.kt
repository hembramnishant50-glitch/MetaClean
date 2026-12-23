package com.metaclean.app

import android.content.Context
import androidx.work.WorkManager
import com.metaclean.app.data.HistoryRepository
import com.metaclean.app.data.MetaCleanDatabase
import com.metaclean.app.data.SettingsRepository
import com.metaclean.app.metadata.MetadataCleanerEngine
import com.metaclean.app.metadata.MetadataInspector
import com.metaclean.app.processing.BatchJobStore
import com.metaclean.app.processing.BatchProcessor
import com.metaclean.app.storage.BackupManager
import com.metaclean.app.storage.SafRepository

class AppContainer(context: Context) {
    val appContext: Context = context.applicationContext
    val database: MetaCleanDatabase = MetaCleanDatabase.getInstance(appContext)
    val historyRepository: HistoryRepository = HistoryRepository(database.historyDao())
    val settingsRepository: SettingsRepository = SettingsRepository(appContext)
    val safRepository: SafRepository = SafRepository(appContext)
    val backupManager: BackupManager = BackupManager(appContext)
    val metadataInspector: MetadataInspector = MetadataInspector(appContext)
    val cleanerEngine: MetadataCleanerEngine = MetadataCleanerEngine(
        context = appContext,
        inspector = metadataInspector,
        safRepository = safRepository,
        backupManager = backupManager
    )
    val batchJobStore: BatchJobStore = BatchJobStore(appContext)
    val batchProcessor: BatchProcessor = BatchProcessor(cleanerEngine, historyRepository)
    val workManager: WorkManager = WorkManager.getInstance(appContext)
}
