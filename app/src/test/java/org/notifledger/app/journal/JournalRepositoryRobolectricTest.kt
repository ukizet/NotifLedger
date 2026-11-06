package org.notifledger.app.journal

import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.notifledger.app.NotifLedgerApp
import org.notifledger.app.log.AppLogger
import org.notifledger.app.model.Posting
import org.notifledger.app.model.Transaction
import org.notifledger.app.testing.InMemoryJournalProvider
import org.robolectric.Robolectric
import java.io.File
import java.time.LocalDateTime

/**
 * [JournalRepository] against the shared fake provider: the real ContentResolver
 * read/write path, the pre-write backup, and backup rotation.
 */
@RunWith(AndroidJUnit4::class)
class JournalRepositoryRobolectricTest {

    private lateinit var app: NotifLedgerApp
    private lateinit var repository: JournalRepository

    @Before
    fun setUp() {
        app = ApplicationProvider.getApplicationContext<NotifLedgerApp>()
        Robolectric.setupContentProvider(
            InMemoryJournalProvider::class.java,
            InMemoryJournalProvider.AUTHORITY,
        )
        repository = JournalRepository(app)
    }

    @After
    fun tearDown() {
        AppLogger.clear()
    }

    @Test
    fun `append writes the entry through the resolver and returns the parsed journal`() {
        writeJournal(oneEntryJournal)

        val result = runBlocking { repository.append(JOURNAL_URI, transaction("2026-07-12", "Rema 1000")) }

        assertNotNull(result)
        val written = result!!
        val raw = readJournal()
        assertTrue(raw.contains("2026-07-12 Rema 1000"))
        assertTrue(raw.contains("184.50 NOK"))
        assertEquals(2, written.entries.size)
        assertEquals(JournalWriter.readAll(raw), written.entries)
    }

    @Test
    fun `append onto a non-empty journal backs up the previous text`() {
        writeJournal(oneEntryJournal)

        val result = runBlocking { repository.append(JOURNAL_URI, transaction("2026-07-12", "Rema 1000")) }

        assertNotNull(result)
        val backups = backupFiles()
        assertEquals(1, backups.size)
        assertTrue(backups[0].name.startsWith("journal_backup_"))
        assertTrue(backups[0].name.endsWith(".txt"))
        assertEquals(oneEntryJournal, backups[0].readText())
    }

    @Test
    fun `two appends produce two backups holding the previous texts`() {
        writeJournal(oneEntryJournal)

        val first = runBlocking { repository.append(JOURNAL_URI, transaction("2026-07-12", "Rema 1000")) }
        assertNotNull(first)
        val firstWritten = first!!
        waitForNextMillisecond()
        val second = runBlocking { repository.append(JOURNAL_URI, transaction("2026-07-13", "Vipps")) }

        assertNotNull(second)
        val backups = backupFiles()
        assertEquals(2, backups.size)
        assertEquals(setOf(oneEntryJournal, firstWritten.content), backups.map { it.readText() }.toSet())
    }

    @Test
    fun `rotation keeps only the ten newest backups`() {
        val seeded = seedTenBackups()
        writeJournal(oneEntryJournal)

        val result = runBlocking { repository.append(JOURNAL_URI, transaction("2026-07-12", "Rema 1000")) }

        assertNotNull(result)
        assertEquals(10, backupFiles().size)
        assertFalse(seeded.first().exists())
        assertTrue(seeded.last().exists())
    }

    @Test
    fun `reading a journal whose document does not exist returns null and leaves nothing behind`() {
        val content = runBlocking { repository.read(JOURNAL_URI) }

        assertNull(content)
        assertFalse(journalFile().exists())
        assertTrue(backupFiles().isEmpty())
    }

    @Test
    fun `replace through the repository matches the pure writer`() {
        writeJournal(twoEntryJournal)
        val replacement = transaction("2026-03-03", "Coop")

        val actual = runBlocking { repository.replace(JOURNAL_URI, SECOND_ENTRY_OFFSET, replacement) }
        val expected = JournalWriter.replaceInContent(twoEntryJournal, SECOND_ENTRY_OFFSET, replacement)

        assertNotNull(actual)
        val written = actual!!
        assertEquals(expected.content, written.content)
        assertEquals(expected.entries, written.entries)
        assertEquals(expected.content, readJournal())
    }

    @Test
    fun `delete through the repository matches the pure writer`() {
        writeJournal(twoEntryJournal)

        val actual = runBlocking { repository.delete(JOURNAL_URI, SECOND_ENTRY_OFFSET) }
        val expected = JournalWriter.deleteFromContent(twoEntryJournal, SECOND_ENTRY_OFFSET)

        assertNotNull(actual)
        val written = actual!!
        assertEquals(expected.content, written.content)
        assertEquals(expected.entries, written.entries)
        assertEquals(expected.content, readJournal())
    }

    private fun readJournal(): String =
        app.contentResolver.openInputStream(InMemoryJournalProvider.URI)!!
            .bufferedReader()
            .use { it.readText() }

    private fun writeJournal(content: String) {
        app.contentResolver.openOutputStream(InMemoryJournalProvider.URI, "wt")!!
            .bufferedWriter()
            .use { it.write(content) }
    }

    private fun seedTenBackups(): List<File> {
        val dir = backupDirectory().apply { mkdirs() }
        // Relative to now so the new backup is the newest whatever the test clock says.
        val base = LocalDateTime.now().minusMinutes(1)
        return (1..10).map { offset ->
            val name = JournalBackup.fileName(base.plusSeconds(offset.toLong()))
            File(dir, name).apply { writeText("seed $offset") }
        }
    }

    /**
     * Backup names carry milliseconds; two appends inside the same millisecond
     * would land on one file name and keep a single recovery point.
     */
    private fun waitForNextMillisecond() {
        Thread.sleep(10)
    }

    private fun backupDirectory(): File = File(app.filesDir, "backups")

    private fun backupFiles(): List<File> = backupDirectory().listFiles()?.toList().orEmpty()

    private fun journalFile(): File = File(app.filesDir, "test-journal/journal.ledger")

    private fun transaction(date: String, payee: String): Transaction = Transaction(
        date = date,
        payee = payee,
        postings = listOf(
            Posting(account = "expenses:groceries", amount = "184.50", currency = "NOK"),
            Posting(account = "assets:bank:checking", amount = "", currency = "NOK"),
        ),
    )

    private companion object {
        private val JOURNAL_URI = InMemoryJournalProvider.URI.toString()

        /** Second entry of [twoEntryJournal] starts on line 4. */
        private const val SECOND_ENTRY_OFFSET = 4

        private val oneEntryJournal = """
            |2026-01-01 Kiwi
            |    expenses:groceries              100.00 NOK
            |    assets:bank:checking           -100.00 NOK
        """.trimMargin()

        private val twoEntryJournal = """
            |2026-01-01 Kiwi
            |    expenses:groceries              100.00 NOK
            |    assets:bank:checking           -100.00 NOK
            |
            |2026-01-02 Vipps
            |    expenses:unknown                 50.00 NOK
            |    assets:bank:checking            -50.00 NOK
        """.trimMargin()
    }
}
