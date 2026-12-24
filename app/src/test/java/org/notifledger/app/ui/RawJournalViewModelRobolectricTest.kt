package org.notifledger.app.ui

import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import kotlinx.coroutines.withTimeout
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.notifledger.app.NotifLedgerApp
import org.notifledger.app.testing.InMemoryJournalProvider
import org.notifledger.app.testing.writeJournal
import org.robolectric.Robolectric

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(AndroidJUnit4::class)
class RawJournalViewModelRobolectricTest {

    private lateinit var app: NotifLedgerApp

    @Before
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        app = ApplicationProvider.getApplicationContext<NotifLedgerApp>()
        Robolectric.setupContentProvider(
            InMemoryJournalProvider::class.java,
            InMemoryJournalProvider.AUTHORITY,
        )
        runBlocking { app.settings.setJournalPath("") }
    }

    @After
    fun tearDown() {
        runBlocking { app.settings.setJournalPath("") }
        Dispatchers.resetMain()
    }

    @Test
    fun `reading a seeded journal returns its text unchanged`() {
        app.contentResolver.writeJournal(InMemoryJournalProvider.URI, SEEDED_JOURNAL)
        val viewModel = RawJournalViewModel(app)

        assertEquals(SEEDED_JOURNAL, runBlocking { viewModel.readRawJournal(JOURNAL_URI) })
    }

    @Test
    fun `journal path mirrors the configured setting`() {
        runBlocking { app.settings.setJournalPath(JOURNAL_URI) }
        val viewModel = RawJournalViewModel(app)

        runBlocking {
            assertEquals(JOURNAL_URI, withTimeout(5_000) { viewModel.journalPath.first { it == JOURNAL_URI } })
        }
    }

    @Test
    fun `reading a missing document returns null which the screen shows as an error`() {
        val viewModel = RawJournalViewModel(app)

        assertNull(runBlocking { viewModel.readRawJournal(JOURNAL_URI) })
    }

    @Test
    fun `reading an empty journal returns blank text not an error`() {
        app.contentResolver.writeJournal(InMemoryJournalProvider.URI, "")
        val viewModel = RawJournalViewModel(app)

        assertEquals("", runBlocking { viewModel.readRawJournal(JOURNAL_URI) })
    }

    private companion object {
        private val JOURNAL_URI = InMemoryJournalProvider.URI.toString()

        private val SEEDED_JOURNAL = """
            |2026-01-01 Rema 1000
            |    expenses:groceries              184.50 NOK
            |    assets:bank:checking           -184.50 NOK
        """.trimMargin()
    }
}
