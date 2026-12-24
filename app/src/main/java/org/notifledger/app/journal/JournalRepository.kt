package org.notifledger.app.journal

import android.app.Application
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.notifledger.app.log.AppLogger
import org.notifledger.app.model.Transaction
import java.io.File
import java.time.LocalDateTime

class JournalRepository(
    private val app: Application,
    private val history: JournalHistory = JournalHistory(),
) {

    private val mutex = Mutex()

    suspend fun read(path: String): String? = mutex.withLock {
        withContext(Dispatchers.IO) { readContent("Read", path) }
    }

    suspend fun append(path: String, tx: Transaction): JournalWriteResult? = mutex.withLock {
        withContext(Dispatchers.IO) {
            val existing = readContent("Append", path) ?: return@withContext null
            writeResult("Append", path, existing, JournalWriter.appendToContent(existing, tx))
        }
    }

    suspend fun appendRaw(path: String, tx: Transaction): Boolean = mutex.withLock {
        withContext(Dispatchers.IO) {
            val existing = readContent("Append", path) ?: return@withContext false
            val content = JournalWriter.appendToContentRaw(existing, tx)
            if (writeContent("Append", path, existing, content)) {
                history.record(existing, content)
                true
            } else {
                false
            }
        }
    }

    suspend fun replace(path: String, offset: Int, tx: Transaction): JournalWriteResult? = mutex.withLock {
        withContext(Dispatchers.IO) {
            val existing = readContent("Replace", path) ?: return@withContext null
            writeResult("Replace", path, existing, JournalWriter.replaceInContent(existing, offset, tx))
        }
    }

    suspend fun replaceMany(path: String, updates: Map<Int, Transaction>): JournalWriteResult? = mutex.withLock {
        withContext(Dispatchers.IO) {
            val existing = readContent("Replace", path) ?: return@withContext null
            writeResult("Replace", path, existing, JournalWriter.replaceManyInContent(existing, updates))
        }
    }

    suspend fun delete(path: String, offset: Int): JournalWriteResult? = mutex.withLock {
        withContext(Dispatchers.IO) {
            val existing = readContent("Delete", path) ?: return@withContext null
            writeResult("Delete", path, existing, JournalWriter.deleteFromContent(existing, offset))
        }
    }

    private fun readContent(operation: String, path: String): String? = try {
        val uri = Uri.parse(path)
        val stream = app.contentResolver.openInputStream(uri)
        if (stream == null) {
            AppLogger.error(TAG, "$operation read failed for $path: no input stream")
            null
        } else {
            stream.bufferedReader().use { it.readText() }
        }
    } catch (e: Exception) {
        AppLogger.error(TAG, "$operation read failed for $path: ${e.message}")
        null
    }

    private fun writeResult(
        operation: String,
        path: String,
        existing: String,
        result: JournalWriteResult,
    ): JournalWriteResult? =
        if (writeContent(operation, path, existing, result.content)) {
            history.record(existing, result.content)
            result
        } else {
            null
        }

    suspend fun restore(path: String, expected: String, content: String): Boolean = mutex.withLock {
        withContext(Dispatchers.IO) {
            val existing = readContent("Restore", path) ?: return@withContext false
            val journalMatchesExpectedContent = existing == expected
            if (!journalMatchesExpectedContent) {
                AppLogger.warn(TAG, "Restore skipped: journal changed outside the app")
                return@withContext false
            }
            writeContent("Restore", path, existing, content)
        }
    }

    private fun writeContent(operation: String, path: String, existing: String, content: String): Boolean {
        val hasExistingContent = existing.isNotBlank()
        val backupNote = if (hasExistingContent) " (previous content saved to $BACKUP_DIR/)" else ""
        if (hasExistingContent && !writeBackupBeforeOverwrite(operation, path, existing)) return false
        return try {
            val uri = Uri.parse(path)
            val stream = app.contentResolver.openOutputStream(uri, "wt")
            if (stream == null) {
                AppLogger.error(TAG, "$operation write failed for $path: no output stream$backupNote")
                false
            } else {
                stream.bufferedWriter().use { it.write(content) }
                true
            }
        } catch (e: Exception) {
            AppLogger.error(TAG, "$operation write failed for $path: ${e.message}$backupNote")
            false
        }
    }

    private fun writeBackupBeforeOverwrite(operation: String, path: String, content: String): Boolean = try {
        val dir = File(app.filesDir, BACKUP_DIR).apply { mkdirs() }
        File(dir, JournalBackup.fileName(LocalDateTime.now())).writeText(content)
        pruneOldBackups(dir)
        true
    } catch (e: Exception) {
        AppLogger.error(
            TAG,
            "$operation write aborted for $path: backup to $BACKUP_DIR failed: " +
                "${e.message} — journal untouched",
        )
        false
    }

    private fun pruneOldBackups(dir: File) {
        JournalBackup.namesToDelete(dir.list()?.toList().orEmpty(), MAX_BACKUPS)
            .forEach { File(dir, it).delete() }
    }

    companion object {
        private const val TAG = "Journal"
        private const val BACKUP_DIR = "backups"
        private const val MAX_BACKUPS = 10
    }
}
