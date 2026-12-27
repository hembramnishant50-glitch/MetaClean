package com.metaclean.app.storage

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.DocumentsContract
import androidx.core.content.FileProvider
import androidx.core.net.toUri
import androidx.documentfile.provider.DocumentFile
import com.metaclean.app.domain.FolderSelection
import com.metaclean.app.domain.MediaItem
import com.metaclean.app.domain.MediaType
import com.metaclean.app.domain.SupportedFormat
import com.metaclean.app.utils.SafeLog
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream

/**
 * Storage Access Framework (SAF) repository using fast DocumentsContract cursor queries
 * so scanning folders with hundreds or thousands of photos/videos stays responsive.
 */
class SafRepository(private val context: Context) {

    fun takePersistablePermission(uri: Uri, writeAccess: Boolean = true) {
        val flags = if (writeAccess) {
            Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
        } else {
            Intent.FLAG_GRANT_READ_URI_PERMISSION
        }
        try {
            context.contentResolver.takePersistableUriPermission(uri, flags)
        } catch (_: SecurityException) {
            try {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            } catch (e: Exception) {
                SafeLog.w("Could not persist URI permission", e)
            }
        }
    }

    fun getDisplayName(treeUri: Uri): String {
        val doc = DocumentFile.fromTreeUri(context, treeUri)
        val name = doc?.name
        if (!name.isNullOrBlank()) return name
        val docId = runCatching { DocumentsContract.getTreeDocumentId(treeUri) }.getOrNull()
        return docId?.substringAfterLast(':')?.substringAfterLast('/')?.ifBlank { "Selected Folder" }
            ?: "Selected Folder"
    }

    /** Quickly inspects a single picked file URI (ACTION_OPEN_DOCUMENT). */
    fun buildMediaItemFromDocumentUri(uri: Uri): MediaItem? {
        return try {
            val resolver = context.contentResolver
            var name = "media_file"
            var size = 0L
            var dateMs = 0L
            val mime = resolver.getType(uri)

            resolver.query(
                uri,
                arrayOf(
                    DocumentsContract.Document.COLUMN_DISPLAY_NAME,
                    DocumentsContract.Document.COLUMN_SIZE,
                    DocumentsContract.Document.COLUMN_LAST_MODIFIED
                ),
                null,
                null,
                null
            )?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val nameIdx = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_DISPLAY_NAME)
                    val sizeIdx = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_SIZE)
                    val modIdx = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_LAST_MODIFIED)
                    if (nameIdx >= 0 && !cursor.isNull(nameIdx)) name = cursor.getString(nameIdx)
                    if (sizeIdx >= 0 && !cursor.isNull(sizeIdx)) size = cursor.getLong(sizeIdx)
                    if (modIdx >= 0 && !cursor.isNull(modIdx)) dateMs = cursor.getLong(modIdx)
                }
            }

            val format = SupportedFormat.fromExtension(name) ?: SupportedFormat.fromMimeType(mime)
            MediaItem(
                uriString = uri.toString(),
                name = name,
                relativePath = name,
                folderName = "Picked Files",
                folderTreeUri = null,
                sizeBytes = size,
                dateModifiedMs = dateMs,
                mimeType = mime,
                mediaType = format?.mediaType ?: MediaType.UNSUPPORTED,
                format = format
            )
        } catch (e: Exception) {
            SafeLog.w("Failed inspecting document URI", e)
            null
        }
    }

    data class FolderScanResult(
        val items: List<MediaItem>,
        val discoveredSubfolders: List<String>
    )

    /**
     * Scans a SAF folder tree using DocumentsContract cursors (significantly faster than DocumentFile.listFiles()).
     * Respects includeSubfolders and excludedSubfolders (relative paths like "Screenshots" or "Vacation/RAW").
     */
    suspend fun scanFolder(
        folder: FolderSelection,
        includeUnsupported: Boolean = false
    ): FolderScanResult = withContext(Dispatchers.IO) {
        val treeUri = folder.treeUriString.toUri()
        val rootDocId = runCatching { DocumentsContract.getTreeDocumentId(treeUri) }.getOrNull()
            ?: return@withContext FolderScanResult(emptyList(), emptyList())

        val items = ArrayList<MediaItem>(256)
        val discoveredSubfolders = LinkedHashSet<String>()
        val stack = ArrayDeque<Pair<String, String>>() // (documentId, relativeFolderPath)
        stack.add(rootDocId to "")

        val projection = arrayOf(
            DocumentsContract.Document.COLUMN_DOCUMENT_ID,
            DocumentsContract.Document.COLUMN_DISPLAY_NAME,
            DocumentsContract.Document.COLUMN_MIME_TYPE,
            DocumentsContract.Document.COLUMN_SIZE,
            DocumentsContract.Document.COLUMN_LAST_MODIFIED
        )

        var safetyVisitedDirs = 0
        val maxDirs = 500

        while (stack.isNotEmpty() && safetyVisitedDirs < maxDirs) {
            val (dirDocId, relDir) = stack.removeFirst()
            safetyVisitedDirs++

            val childrenUri = DocumentsContract.buildChildDocumentsUriUsingTree(treeUri, dirDocId)
            try {
                context.contentResolver.query(childrenUri, projection, null, null, null)?.use { cursor ->
                    val idIdx = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_DOCUMENT_ID)
                    val nameIdx = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_DISPLAY_NAME)
                    val mimeIdx = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_MIME_TYPE)
                    val sizeIdx = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_SIZE)
                    val modIdx = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_LAST_MODIFIED)

                    while (cursor.moveToNext()) {
                        val childId = if (idIdx >= 0) cursor.getString(idIdx) else continue
                        val name = if (nameIdx >= 0 && !cursor.isNull(nameIdx)) cursor.getString(nameIdx) else continue
                        val mime = if (mimeIdx >= 0 && !cursor.isNull(mimeIdx)) cursor.getString(mimeIdx) else null
                        val size = if (sizeIdx >= 0 && !cursor.isNull(sizeIdx)) cursor.getLong(sizeIdx) else 0L
                        val modified = if (modIdx >= 0 && !cursor.isNull(modIdx)) cursor.getLong(modIdx) else 0L

                        // Skip hidden OS metadata files like .trashed or .nomedia
                        if (name.startsWith(".")) continue

                        val childRelPath = if (relDir.isEmpty()) name else "$relDir/$name"

                        if (mime == DocumentsContract.Document.MIME_TYPE_DIR) {
                            discoveredSubfolders.add(childRelPath)
                            val excluded = folder.excludedSubfolders.any { ex ->
                                childRelPath == ex || childRelPath.startsWith("$ex/")
                            }
                            if (folder.includeSubfolders && !excluded) {
                                stack.addLast(childId to childRelPath)
                            }
                        } else {
                            val format = SupportedFormat.fromExtension(name)
                                ?: SupportedFormat.fromMimeType(mime)
                            if (format != null || includeUnsupported) {
                                val docUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, childId)
                                val displayFolder = if (relDir.isEmpty()) folder.displayName else "${folder.displayName}/$relDir"
                                items.add(
                                    MediaItem(
                                        uriString = docUri.toString(),
                                        name = name,
                                        relativePath = childRelPath,
                                        folderName = displayFolder,
                                        folderTreeUri = folder.treeUriString,
                                        sizeBytes = size,
                                        dateModifiedMs = modified,
                                        mimeType = mime ?: format?.primaryMimeType,
                                        mediaType = format?.mediaType ?: MediaType.UNSUPPORTED,
                                        format = format
                                    )
                                )
                            }
                        }
                    }
                }
            } catch (e: Exception) {
                SafeLog.w("Error scanning directory $relDir", e)
            }
        }

        FolderScanResult(
            items = items,
            discoveredSubfolders = discoveredSubfolders.toList().sorted()
        )
    }

    fun listChildNames(treeUriString: String): Set<String> {
        val names = HashSet<String>()
        val treeUri = treeUriString.toUri()
        val rootDocId = runCatching { DocumentsContract.getTreeDocumentId(treeUri) }.getOrNull() ?: return names
        val childrenUri = DocumentsContract.buildChildDocumentsUriUsingTree(treeUri, rootDocId)
        try {
            context.contentResolver.query(
                childrenUri,
                arrayOf(DocumentsContract.Document.COLUMN_DISPLAY_NAME),
                null,
                null,
                null
            )?.use { cursor ->
                val idx = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_DISPLAY_NAME)
                while (cursor.moveToNext()) {
                    if (idx >= 0 && !cursor.isNull(idx)) {
                        names.add(cursor.getString(idx))
                    }
                }
            }
        } catch (e: Exception) {
            SafeLog.w("Failed listing destination folder children", e)
        }
        return names
    }

    fun createFileAndCopy(
        treeUriString: String,
        fileName: String,
        mimeType: String,
        sourceFile: File
    ): Uri? {
        return try {
            val treeUri = treeUriString.toUri()
            val rootDocId = DocumentsContract.getTreeDocumentId(treeUri)
            val parentUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, rootDocId)
            val createdUri = DocumentsContract.createDocument(
                context.contentResolver,
                parentUri,
                mimeType,
                fileName
            ) ?: return null

            val copied = context.contentResolver.openOutputStream(createdUri, "w")?.use { output ->
                FileInputStream(sourceFile).use { input ->
                    input.copyTo(output, 128 * 1024)
                }
            } ?: 0L

            if (copied != sourceFile.length()) {
                runCatching { DocumentsContract.deleteDocument(context.contentResolver, createdUri) }
                return null
            }
            createdUri
        } catch (e: Exception) {
            SafeLog.e("Failed creating output file $fileName", e)
            null
        }
    }

    fun buildOpenFolderIntent(treeUriString: String): Intent? {
        return try {
            val treeUri = treeUriString.toUri()
            val rootDocId = DocumentsContract.getTreeDocumentId(treeUri)
            val docUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, rootDocId)
            Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(docUri, DocumentsContract.Document.MIME_TYPE_DIR)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
            }
        } catch (_: Exception) {
            null
        }
    }

    fun buildShareFilesIntent(uris: List<Uri>, mimeType: String = "*/*"): Intent? {
        if (uris.isEmpty()) return null
        return if (uris.size == 1) {
            Intent(Intent.ACTION_SEND).apply {
                type = mimeType
                putExtra(Intent.EXTRA_STREAM, uris.first())
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
        } else {
            Intent(Intent.ACTION_SEND_MULTIPLE).apply {
                type = mimeType
                putParcelableArrayListExtra(Intent.EXTRA_STREAM, ArrayList(uris.take(100)))
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
        }
    }

    fun exportTextReportToCacheAndShare(
        reportText: String,
        fileName: String,
        mimeType: String = "text/plain"
    ): Intent? {
        return try {
            val dir = File(context.cacheDir, "reports").apply { mkdirs() }
            val reportFile = File(dir, fileName)
            FileOutputStream(reportFile).use { it.write(reportText.toByteArray(Charsets.UTF_8)) }
            val contentUri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                reportFile
            )
            Intent(Intent.ACTION_SEND).apply {
                type = mimeType
                putExtra(Intent.EXTRA_STREAM, contentUri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
        } catch (e: Exception) {
            SafeLog.e("Failed exporting report", e)
            null
        }
    }

    fun buildShareCacheFilesIntent(files: List<File>): Intent? {
        if (files.isEmpty()) return null
        val uris = files.mapNotNull { file ->
            runCatching {
                FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
            }.getOrNull()
        }
        return buildShareFilesIntent(uris)
    }
}
