package com.metaclean.app.storage

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.core.content.FileProvider
import com.metaclean.app.domain.BackupEntry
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

    val backupDir: File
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

    fun listBackups(): List<BackupEntry> {
        return backupDir.listFiles()
            ?.filter { it.isFile }
            ?.sortedByDescending { it.lastModified() }
            ?.map { f ->
                BackupEntry(
                    fileName = f.name,
                    absolutePath = f.absolutePath,
                    sizeBytes = f.length(),
                    createdAtMs = f.lastModified()
                )
            }
            .orEmpty()
    }

    fun deleteBackup(path: String): Boolean {
        val file = File(path)
        return file.exists() && file.parentFile?.absolutePath == backupDir.absolutePath && file.delete()
    }

    fun clearAllBackups(): Long {
        var freed = 0L
        backupDir.listFiles()?.forEach { file ->
            if (file.isFile) {
                freed += file.length()
                file.delete()
            }
        }
        return freed
    }

    fun buildShareBackupIntent(entry: BackupEntry): Intent? {
        return try {
            val file = File(entry.absolutePath)
            if (!file.exists()) return null
            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
            Intent(Intent.ACTION_SEND).apply {
                type = "*/*"
                putExtra(Intent.EXTRA_STREAM, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
        } catch (e: Exception) {
            SafeLog.e("Failed sharing backup", e)
            null
        }
    }

    fun cleanupStaleBackups() {
        backupDir.listFiles()?.forEach { file ->
            val ageMs = System.currentTimeMillis() - file.lastModified()
            if (ageMs > 24L * 60L * 60L * 1000L) {
                file.delete()
            }
        }
    }
}
