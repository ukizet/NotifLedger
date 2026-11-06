package org.notifledger.app.journal

import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.notifledger.app.NotifLedgerApp
import org.notifledger.app.model.Posting
import org.notifledger.app.model.Transaction
import org.notifledger.app.testing.InMemoryJournalProvider
import org.notifledger.app.testing.readJournal
import org.notifledger.app.testing.writeJournal
import java.io.File

/**
 * The journal write path against Android's real ContentResolver.
 *
 * The Robolectric test covers the same code on the JVM; this one proves the
 * document modes ("wt" truncation), the backup files and the parser behave the
 * same on a device, where the resolver is not a shadow.
 */
@RunWith(AndroidJUnit4::class)
class JournalRepositoryInstrumentedTest {

    private lateinit var app: NotifLedgerApp
    private lateinit var repository: JournalRepository

    private val journal = InMemoryJournalProvider.URI.toString()

    private val firstEntry = """
        |2026-01-01 Coop Extra
        |    expenses:groceries              99.00 NOK
        |    assets:bank:checking           -99.00 NOK
        |
    """.trimMargin()

    private fun transaction(payee: String, amount: String, date: String = "2026-01-02") = Transaction(
        date = date,
        payee = payee,
        postings = listOf(
            Posting("expenses:groceries", amount, "NOK"),
            Posting("assets:bank:checking", "", "NOK"),
        ),
    )

    @Before
    fun setUp() {
        app = ApplicationProvider.getApplicationContext()
        repository = JournalRepository(app)
        File(app.filesDir, "backups").deleteRecursively()
        app.contentResolver.writeJournal(InMemoryJournalProvider.URI, "")
    }

    @Test
    fun appendWritesAnEntryTheResolverCanReadBack() {
        runBlocking {
            val result = repository.append(journal, transaction("Rema 1000", "184.50"))

            assertNotNull(result)
            val text = app.contentResolver.readJournal(InMemoryJournalProvider.URI)
            assertTrue("journal text was: $text", text!!.contains("Rema 1000"))
            assertTrue(text.contains("184.50 NOK"))
            assertEquals(1, result!!.entries.size)
        }
    }

    @Test
    fun appendBacksUpThePreviousContentBeforeOverwriting() {
        runBlocking {
            app.contentResolver.writeJournal(InMemoryJournalProvider.URI, firstEntry)

            repository.append(journal, transaction("Kiwi", "42.00"))

            val backups = File(app.filesDir, "backups").listFiles().orEmpty()
            assertEquals(1, backups.size)
            assertEquals(firstEntry, backups.single().readText())
        }
    }

    @Test
    fun backupsAreCappedAtTheNewestTen() {
        runBlocking {
            app.contentResolver.writeJournal(InMemoryJournalProvider.URI, firstEntry)
            repeat(12) { repository.append(journal, transaction("Kiwi", "1.00")) }

            // Same-millisecond names can collide, so the cap is the assertion, not the count.
            val backups = File(app.filesDir, "backups").listFiles().orEmpty()
            assertTrue("kept ${backups.size} backups", backups.size <= 10)
        }
    }

    @Test
    fun replaceThroughTheResolverMatchesThePureWriter() {
        runBlocking {
            app.contentResolver.writeJournal(InMemoryJournalProvider.URI, "")
            repository.append(journal, transaction("Rema 1000", "184.50"))
            val content = repository.append(journal, transaction("Kiwi", "42.00"))!!.content
            val offset = JournalWriter.readAll(content).first().lineOffset
            val replacement = transaction("Rema 1000", "200.00")

            val expected = JournalWriter.replaceInContent(content, offset, replacement)
            val actual = repository.replace(journal, offset, replacement)

            assertEquals(expected.content, actual!!.content)
            assertEquals(expected.entries, actual.entries)
        }
    }

    @Test
    fun deleteThroughTheResolverRemovesTheEntry() {
        runBlocking {
            app.contentResolver.writeJournal(InMemoryJournalProvider.URI, "")
            repository.append(journal, transaction("Rema 1000", "184.50"))
            val content = repository.append(journal, transaction("Kiwi", "42.00"))!!.content
            val offset = JournalWriter.readAll(content).first().lineOffset

            val result = repository.delete(journal, offset)

            assertNotNull(result)
            assertEquals(listOf("Kiwi"), result!!.entries.map { it.payee })
        }
    }

    @Test
    fun readingAnUnknownDocumentReturnsNull() {
        runBlocking {
            assertNull(repository.read("content://org.notifledger.test.missing/journal"))
        }
    }
}
