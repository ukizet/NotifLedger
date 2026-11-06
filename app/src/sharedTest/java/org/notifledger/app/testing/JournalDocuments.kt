package org.notifledger.app.testing

import android.content.ContentResolver
import android.net.Uri
import java.io.FileNotFoundException

/** Replaces the whole journal document served by [uri]. */
fun ContentResolver.writeJournal(uri: Uri, content: String) {
    val stream = openOutputStream(uri, "wt") ?: throw FileNotFoundException("no output stream for $uri")
    stream.bufferedWriter().use { it.write(content) }
}

/** The whole journal document, or null when it cannot be opened. */
fun ContentResolver.readJournal(uri: Uri): String? =
    try {
        openInputStream(uri)?.bufferedReader()?.use { it.readText() }
    } catch (e: FileNotFoundException) {
        null
    }
