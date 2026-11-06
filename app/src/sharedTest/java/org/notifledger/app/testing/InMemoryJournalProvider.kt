package org.notifledger.app.testing

import android.content.ContentProvider
import android.content.ContentValues
import android.database.Cursor
import android.net.Uri
import android.os.ParcelFileDescriptor
import java.io.File
import java.io.FileNotFoundException

/**
 * Serves one journal file over content:// so the app's real ContentResolver
 * path can be exercised without a Storage Access Framework document picker.
 *
 * Shared by the Robolectric tests and the instrumented tests: both source sets
 * include src/sharedTest/java. The file lives in the provider's own filesDir,
 * so a write through the resolver is what the next reader sees, in this
 * process or another.
 */
class InMemoryJournalProvider : ContentProvider() {

    override fun onCreate(): Boolean = true

    override fun openFile(uri: Uri, mode: String): ParcelFileDescriptor {
        val flags = when (mode) {
            "r" -> ParcelFileDescriptor.MODE_READ_ONLY
            "w", "wt" -> ParcelFileDescriptor.MODE_WRITE_ONLY or
                ParcelFileDescriptor.MODE_CREATE or
                ParcelFileDescriptor.MODE_TRUNCATE
            "wa" -> ParcelFileDescriptor.MODE_WRITE_ONLY or
                ParcelFileDescriptor.MODE_CREATE or
                ParcelFileDescriptor.MODE_APPEND
            "rw" -> ParcelFileDescriptor.MODE_READ_WRITE or ParcelFileDescriptor.MODE_CREATE
            "rwt" -> ParcelFileDescriptor.MODE_READ_WRITE or
                ParcelFileDescriptor.MODE_CREATE or
                ParcelFileDescriptor.MODE_TRUNCATE
            else -> throw FileNotFoundException("unsupported mode: $mode")
        }
        return ParcelFileDescriptor.open(journalFile(), flags)
    }

    override fun query(
        uri: Uri,
        projection: Array<out String>?,
        selection: String?,
        selectionArgs: Array<out String>?,
        sortOrder: String?,
    ): Cursor? = null

    override fun getType(uri: Uri): String = "text/plain"

    override fun insert(uri: Uri, values: ContentValues?): Uri? = null

    override fun delete(uri: Uri, selection: String?, selectionArgs: Array<out String>?): Int = 0

    override fun update(
        uri: Uri,
        values: ContentValues?,
        selection: String?,
        selectionArgs: Array<out String>?,
    ): Int = 0

    private fun journalFile(): File {
        val directory = File(checkNotNull(context).filesDir, "test-journal").apply { mkdirs() }
        return File(directory, "journal.ledger")
    }

    companion object {
        const val AUTHORITY = "org.notifledger.test.journal"

        val URI: Uri = Uri.parse("content://$AUTHORITY/journal")
    }
}
