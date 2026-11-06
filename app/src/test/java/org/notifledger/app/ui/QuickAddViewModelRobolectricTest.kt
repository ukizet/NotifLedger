package org.notifledger.app.ui

import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import kotlinx.coroutines.withTimeout
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.notifledger.app.NotifLedgerApp
import org.notifledger.app.model.Posting
import org.notifledger.app.model.Source
import org.notifledger.app.model.Transaction
import org.notifledger.app.settings.SettingsManager
import org.notifledger.app.testing.InMemoryJournalProvider
import org.notifledger.app.testing.readJournal
import org.notifledger.app.testing.writeJournal
import org.robolectric.Robolectric

/**
 * [QuickAddViewModel] against the real application: settings defaults, the
 * manual write through the content resolver, and journal-backed suggestions.
 */
@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(AndroidJUnit4::class)
class QuickAddViewModelRobolectricTest {

    private lateinit var app: NotifLedgerApp

    @Before
    fun setUp() {
        // viewModelScope runs on Dispatchers.Main.immediate.
        Dispatchers.setMain(UnconfinedTestDispatcher())
        app = ApplicationProvider.getApplicationContext<NotifLedgerApp>()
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
    fun `default account and currency come from settings`() {
        runBlocking {
            app.settings.setDefaultAccount("assets:bank:savings")
            app.settings.setDefaultCurrency("EUR")
        }

        val viewModel = QuickAddViewModel(app)

        runBlocking {
            assertEquals(
                "assets:bank:savings",
                withTimeout(5_000) { viewModel.defaultAccount.first { it == "assets:bank:savings" } },
            )
            assertEquals("EUR", withTimeout(5_000) { viewModel.defaultCurrency.first { it == "EUR" } })
        }
    }

    @Test
    fun `addTransaction writes the entry and reports Saved`() {
        runBlocking { app.settings.setJournalPath(JOURNAL_URI) }
        // append reads before it writes, so the document has to exist already.
        app.contentResolver.writeJournal(InMemoryJournalProvider.URI, "")
        val viewModel = QuickAddViewModel(app)

        viewModel.addTransaction(TRANSACTION)
        val message = runBlocking { withTimeout(5_000) { viewModel.uiMessage.first { it == "Saved" } } }

        assertEquals("Saved", message)
        val journal = requireNotNull(app.contentResolver.readJournal(InMemoryJournalProvider.URI)) {
            "addTransaction did not write the journal"
        }
        assertTrue(journal.contains("2026-07-12 Rema 1000"))
        assertTrue(journal.contains("184.50 NOK"))
        assertTrue(journal.contains("-184.50 NOK"))
    }

    @Test
    fun `addTransaction without a journal path writes nothing and stays silent`() {
        app.contentResolver.writeJournal(InMemoryJournalProvider.URI, SEEDED_JOURNAL)
        val viewModel = QuickAddViewModel(app)

        viewModel.addTransaction(TRANSACTION)
        awaitWrites()

        assertNull(viewModel.uiMessage.value)
        assertEquals(SEEDED_JOURNAL, app.contentResolver.readJournal(InMemoryJournalProvider.URI))
    }

    @Test
    fun `payee and account suggestions come from the journal session entries`() {
        runBlocking { app.settings.setJournalPath(JOURNAL_URI) }
        app.contentResolver.writeJournal(InMemoryJournalProvider.URI, SEEDED_JOURNAL)
        runBlocking { app.journalSession.refresh() }
        val viewModel = QuickAddViewModel(app)

        runBlocking {
            assertEquals(
                listOf("Rema 1000", "Vipps"),
                withTimeout(5_000) { viewModel.existingPayees.first { it.isNotEmpty() } },
            )
            assertEquals(
                listOf("assets:bank:checking", "expenses:groceries", "expenses:unknown"),
                withTimeout(5_000) { viewModel.existingAccounts.first { it.isNotEmpty() } },
            )
        }
    }

    /**
     * addTransaction writes on app.writeScope, not viewModelScope, so the test
     * waits for that job before asserting the negative outcome.
     */
    private fun awaitWrites() {
        runBlocking {
            val writeJob = checkNotNull(app.writeScope.coroutineContext[Job])
            writeJob.children.toList().forEach { it.join() }
        }
    }

    /**
     * The settings DataStore is a singleton for the whole test JVM, so values
     * written by one test would otherwise leak into the next one.
     */
    private fun resetSettings() {
        runBlocking {
            app.settings.setJournalPath("")
            app.settings.setDefaultAccount(SettingsManager.DEFAULT_ACCOUNT)
            app.settings.setDefaultCurrency(SettingsManager.DEFAULT_CURRENCY)
        }
    }

    private companion object {
        private val JOURNAL_URI = InMemoryJournalProvider.URI.toString()

        private val TRANSACTION = Transaction(
            date = "2026-07-12",
            payee = "Rema 1000",
            postings = listOf(
                Posting(account = "expenses:groceries", amount = "184.50", currency = "NOK"),
                Posting(account = "assets:bank:checking", amount = "", currency = "NOK"),
            ),
            source = Source.Manual,
        )

        private val SEEDED_JOURNAL = """
            |2026-01-01 Rema 1000
            |    expenses:groceries              184.50 NOK
            |    assets:bank:checking           -184.50 NOK
            |
            |2026-01-02 Vipps
            |    expenses:unknown                 50.00 NOK
            |    assets:bank:checking            -50.00 NOK
        """.trimMargin()
    }
}
