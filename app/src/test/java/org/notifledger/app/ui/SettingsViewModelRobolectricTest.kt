package org.notifledger.app.ui

import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.notifledger.app.NotifLedgerApp
import org.notifledger.app.settings.SettingsManager
import org.notifledger.app.testing.InMemoryJournalProvider
import org.notifledger.app.testing.readJournal
import org.notifledger.app.testing.writeJournal
import org.robolectric.Robolectric
import java.time.LocalDate

/**
 * The Test entry moved from the bottom bar into Settings, so the simulate path
 * is exercised through [SettingsViewModel] against the real application.
 */
@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(AndroidJUnit4::class)
class SettingsViewModelRobolectricTest {

    private lateinit var app: NotifLedgerApp

    @Before
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        app = ApplicationProvider.getApplicationContext()
        Robolectric.setupContentProvider(
            InMemoryJournalProvider::class.java,
            InMemoryJournalProvider.AUTHORITY,
        )
        resetSettings()
    }

    @After
    fun tearDown() {
        resetSettings()
        Dispatchers.resetMain()
    }

    @Test
    fun `simulateNotification appends the parsed entry and reports what was written`() {
        runBlocking { app.settings.setJournalPath(JOURNAL_URI) }
        // append reads before it writes, so the document has to exist already.
        app.contentResolver.writeJournal(InMemoryJournalProvider.URI, "")
        val viewModel = SettingsViewModel(app)

        val message = runBlocking { viewModel.simulateNotification("Betalt", "Betalt 184,50 kr") }

        val date = LocalDate.now().toString()
        assertEquals("Written: $date Betalt — 184.50 NOK", message)

        val journal = requireNotNull(app.contentResolver.readJournal(InMemoryJournalProvider.URI)) {
            "simulateNotification did not write the journal"
        }
        assertTrue(journal.contains("$date Betalt"))
        assertTrue(journal.contains("expenses:unknown"))
        assertTrue(journal.contains("184.50 NOK"))
        assertTrue(journal.contains("assets:bank:checking"))
        assertTrue(journal.contains("-184.50 NOK"))
    }

    @Test
    fun `simulateNotification without a journal path reports the missing path`() {
        val viewModel = SettingsViewModel(app)

        val message = runBlocking { viewModel.simulateNotification("Betalt", "Betalt 99 kr") }

        assertEquals("No journal file set.", message)
    }

    @Test
    fun `simulateNotification with unparseable text reports no number and writes nothing`() {
        runBlocking { app.settings.setJournalPath(JOURNAL_URI) }
        app.contentResolver.writeJournal(InMemoryJournalProvider.URI, SEEDED_JOURNAL)
        val viewModel = SettingsViewModel(app)

        val message = runBlocking { viewModel.simulateNotification("Hei", "Ingen tall her") }

        assertEquals("No number found in notification text.", message)
        assertEquals(SEEDED_JOURNAL, app.contentResolver.readJournal(InMemoryJournalProvider.URI))
    }

    /** The settings DataStore is a singleton for the whole test JVM. */
    private fun resetSettings() {
        runBlocking {
            app.settings.setJournalPath("")
            app.settings.setDefaultAccount(SettingsManager.DEFAULT_ACCOUNT)
            app.settings.setDefaultCurrency(SettingsManager.DEFAULT_CURRENCY)
        }
    }

    private companion object {
        private val JOURNAL_URI = InMemoryJournalProvider.URI.toString()

        private val SEEDED_JOURNAL = """
            |2026-01-01 Kiwi
            |    expenses:groceries              100.00 NOK
            |    assets:bank:checking           -100.00 NOK
        """.trimMargin()
    }
}
