package com.metaclean.app.storage

import android.content.Context
import android.net.Uri
import com.metaclean.app.utils.SafeLog
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream

/**
 * Manages temporary local safety backups used strictly in Replace Original Mode.
 * No original file is overwritten until a verified backup exists, and any failure
 * triggers automatic rollback from the backup before notifying the user.
 */
class BackupManager(private val context: Context) {

    private val backupDir: File
        get() = File(context.filesDir, "backups").apply { mkdirs() }

    fun createBackup(sourceUri: Uri, fileName: String): File? {
        return try {
            val safeName = fileName.replace(Regex("[^A-Za-z0-9._-]"), "_")
            val backupFile = File.createTempFile("bak_", "_$safeName", backupDir)
            val copied = context.contentResolver.openInputStream(sourceUri)?.use { input ->
                FileOutputStream(backupFile).use { output ->
                    input.copyTo(output, 128 * 1024)
                }
            } ?: 0L
            if (copied <= 0L) {
                backupFile.delete()
                null
            } else {
                backupFile
            }
        } catch (e: Exception) {
            SafeLog.e("Failed creating safety backup for $fileName", e)
            null
        }
    }

    fun restoreBackup(backupFile: File, targetUri: Uri): Boolean {
        if (!backupFile.exists()) return false
        return try {
            val restored = context.contentResolver.openOutputStream(targetUri, "wt")?.use { output ->
                FileInputStream(backupFile).use { input ->
                    input.copyTo(output, 128 * 1024)
                }
            } ?: 0L
            if (restored == backupFile.length()) {
                backupFile.delete()
                true
            } else {
                false
            }
        } catch (e: Exception) {
            SafeLog.e("CRITICAL: failed restoring backup", e)
            false
        }
    }

    fun cleanupStaleBackups() {
        backupDir.listFiles()?.forEach { file ->
            // Leave files newer than 24h in case user needs recovery
            val ageMs = System.currentTimeMillis() - file.lastModified()
            if (ageMs > 24L * 60L * 60L * 1000L) {
                file.delete()
            }
        }
    }
}
