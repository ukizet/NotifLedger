package org.notifledger.app.ui

import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import kotlinx.coroutines.withTimeout
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.notifledger.app.NotifLedgerApp
import org.notifledger.app.filters.FilterIO
import org.notifledger.app.model.DisplayMode
import org.notifledger.app.model.FilterMode
import org.notifledger.app.model.SortOrder
import org.notifledger.app.model.TransactionFilter
import org.notifledger.app.settings.SettingsManager
import org.notifledger.app.testing.InMemoryJournalProvider
import org.notifledger.app.testing.readJournal
import org.notifledger.app.testing.writeJournal
import org.robolectric.Robolectric
import java.io.File
import java.time.LocalDate

/**
 * [MainViewModel] against the real application: settings become the initial
 * state, filters round-trip through filesDir, simulate writes through the
 * content resolver, and paging stays inside the page range.
 */
@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(AndroidJUnit4::class)
class MainViewModelRobolectricTest {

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
    fun `settings drive the initial sort display mode page limit and filter limit`() {
        runBlocking {
            app.settings.setSortOrder("oldest_first")
            app.settings.setDisplayMode("table")
            app.settings.setPageLimit(7)
            app.settings.setFilterRowLimit(3)
        }

        val viewModel = MainViewModel(app)

        runBlocking {
            assertEquals(
                SortOrder.OldestFirst,
                withTimeout(5_000) { viewModel.sortOrder.first { it == SortOrder.OldestFirst } },
            )
            assertEquals(
                DisplayMode.Table,
                withTimeout(5_000) { viewModel.displayMode.first { it == DisplayMode.Table } },
            )
            assertEquals(7, withTimeout(5_000) { viewModel.pageLimit.first { it == 7 } })
            assertEquals(3, withTimeout(5_000) { viewModel.filterLimit.first { it == 3 } })
        }
    }

    @Test
    fun `addFilter publishes and persists the filter list`() {
        val groceries = filter("expenses:groceries")
        seedFilters(groceries)
        val viewModel = MainViewModel(app)
        awaitFiltersLoaded(viewModel, 1)

        viewModel.addFilter("expenses:travel")
        viewModel.addFilter(" expenses:fuel ")

        val expected = listOf(groceries, filter("expenses:travel"), filter("expenses:fuel"))
        runBlocking {
            assertEquals(expected, withTimeout(5_000) { viewModel.filters.first { it.size == 3 } })
        }
        assertEquals(expected, awaitSavedFilters(3))
    }

    @Test
    fun `addFilter refuses blank and duplicate accounts`() {
        val groceries = filter("expenses:groceries")
        seedFilters(groceries)
        val viewModel = MainViewModel(app)
        awaitFiltersLoaded(viewModel, 1)

        viewModel.addFilter("   ")
        viewModel.addFilter("expenses:groceries")
        viewModel.addFilter("expenses:travel")

        val expected = listOf(groceries, filter("expenses:travel"))
        runBlocking {
            assertEquals(expected, withTimeout(5_000) { viewModel.filters.first { it.size == 2 } })
        }
        assertEquals(expected, awaitSavedFilters(2))
    }

    @Test
    fun `addFilter stops at the filter row limit`() {
        runBlocking { app.settings.setFilterRowLimit(2) }
        val one = filter("expenses:one")
        seedFilters(one)
        val viewModel = MainViewModel(app)

        runBlocking { withTimeout(5_000) { viewModel.filterLimit.first { it == 2 } } }
        awaitFiltersLoaded(viewModel, 1)
        viewModel.addFilter("expenses:two")
        viewModel.addFilter("expenses:three")

        val expected = listOf(one, filter("expenses:two"))
        runBlocking {
            assertEquals(expected, withTimeout(5_000) { viewModel.filters.first { it.size == 2 } })
        }
        assertEquals(expected, awaitSavedFilters(2))
    }

    @Test
    fun `rename cycle and delete republish the filters`() {
        val groceries = filter("expenses:groceries")
        val travel = filter("expenses:travel")
        seedFilters(groceries, travel)
        val viewModel = MainViewModel(app)
        awaitFiltersLoaded(viewModel, 2)

        runBlocking {
            viewModel.renameFilter(0, " Food ")
            val renamed = withTimeout(5_000) { viewModel.filters.first { it.firstOrNull()?.label == "Food" } }
            assertEquals("Food", renamed.first().label)
            assertEquals("expenses:groceries", renamed.first().account)

            for (mode in listOf(FilterMode.EXCLUDE, FilterMode.OFF, FilterMode.INCLUDE)) {
                viewModel.cycleFilterMode(0)
                val cycled = withTimeout(5_000) { viewModel.filters.first { it.firstOrNull()?.mode == mode } }
                assertEquals(mode, cycled.first().mode)
            }

            viewModel.deleteFilter(0)
            assertEquals(listOf(travel), withTimeout(5_000) { viewModel.filters.first { it.size == 1 } })
        }
    }

    @Test
    fun `simulateNotification appends the parsed entry and reports what was written`() {
        runBlocking { app.settings.setJournalPath(JOURNAL_URI) }
        // append reads before it writes, so the document has to exist already.
        app.contentResolver.writeJournal(InMemoryJournalProvider.URI, "")
        val viewModel = MainViewModel(app)

        val message = runBlocking { viewModel.simulateNotification("Betalt", "Betalt 184,50 kr") }

        val date = LocalDate.now().toString()
        assertEquals("Written: $date Betalt — 184.50 NOK", message)
        assertEquals("Simulated: Written: $date Betalt — 184.50 NOK", viewModel.uiMessage.value)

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
        val viewModel = MainViewModel(app)

        val message = runBlocking { viewModel.simulateNotification("Betalt", "Betalt 99 kr") }

        assertEquals("No journal file set.", message)
        assertEquals("No journal file set.", viewModel.uiMessage.value)
    }

    @Test
    fun `simulateNotification with unparseable text reports no number and writes nothing`() {
        runBlocking { app.settings.setJournalPath(JOURNAL_URI) }
        app.contentResolver.writeJournal(InMemoryJournalProvider.URI, SEEDED_JOURNAL)
        val viewModel = MainViewModel(app)

        val message = runBlocking { viewModel.simulateNotification("Hei", "Ingen tall her") }

        assertEquals("No number found in notification text.", message)
        assertEquals(SEEDED_JOURNAL, app.contentResolver.readJournal(InMemoryJournalProvider.URI))
    }

    @Test
    fun `nextPage and previousPage stay inside the page range`() {
        runBlocking {
            app.settings.setPageLimit(2)
            app.settings.setJournalPath(JOURNAL_URI)
        }
        app.contentResolver.writeJournal(InMemoryJournalProvider.URI, journalWithEntries(5))
        val viewModel = MainViewModel(app)

        runBlocking {
            val first = awaitPage(viewModel) { it.pageCount == 3 }
            assertEquals(0, first.page)
            assertEquals(listOf("2026-01-05", "2026-01-04"), first.entries.map { it.date })

            viewModel.nextPage()
            assertEquals(
                listOf("2026-01-03", "2026-01-02"),
                awaitPage(viewModel) { it.page == 1 }.entries.map { it.date },
            )

            viewModel.nextPage()
            assertEquals(listOf("2026-01-01"), awaitPage(viewModel) { it.page == 2 }.entries.map { it.date })

            // On the last page already: nextPage must not publish a page past pageCount - 1.
            viewModel.nextPage()
            assertEquals(2, awaitPage(viewModel) { it.page == 2 }.page)

            viewModel.previousPage()
            assertEquals(1, awaitPage(viewModel) { it.page == 1 }.page)

            viewModel.previousPage()
            assertEquals(0, awaitPage(viewModel) { it.page == 0 }.page)

            // On the first page already: previousPage must not publish a negative page.
            viewModel.previousPage()
            assertEquals(0, awaitPage(viewModel) { it.page == 0 }.page)
        }
    }

    private suspend fun awaitPage(viewModel: MainViewModel, predicate: suspend (EntryPage) -> Boolean): EntryPage =
        withTimeout(5_000) { viewModel.entryPage.first(predicate) }

    /**
     * MainViewModel loads filters from disk on Dispatchers.IO at construction.
     * addFilter edits that loaded list, so the test waits for it to land.
     */
    private fun awaitFiltersLoaded(viewModel: MainViewModel, count: Int) {
        runBlocking { withTimeout(5_000) { viewModel.filters.first { it.size == count } } }
    }

    private fun seedFilters(vararg filters: TransactionFilter) {
        FilterIO.saveFilters(filtersDir(), filters.toList())
    }

    private fun filter(account: String): TransactionFilter =
        TransactionFilter(label = account, account = account)

    /**
     * persistFilters saves on Dispatchers.IO, so the published flow can be
     * ahead of the file FilterIO later loads.
     */
    private fun awaitSavedFilters(count: Int): List<TransactionFilter> = runBlocking {
        withTimeout(5_000) {
            var saved = FilterIO.loadFilters(filtersDir())
            while (saved.size != count) {
                delay(10)
                saved = FilterIO.loadFilters(filtersDir())
            }
            saved
        }
    }

    private fun filtersDir(): File = File(app.filesDir, "filters")

    /**
     * The settings DataStore is a singleton for the whole test JVM, so values
     * written by one test would otherwise leak into the next one.
     */
    private fun resetSettings() {
        runBlocking {
            app.settings.setJournalPath("")
            app.settings.setDefaultAccount(SettingsManager.DEFAULT_ACCOUNT)
            app.settings.setDefaultCurrency(SettingsManager.DEFAULT_CURRENCY)
            app.settings.setSortOrder("newest_first")
            app.settings.setDisplayMode("journal")
            app.settings.setPageLimit(20)
            app.settings.setFilterRowLimit(SettingsManager.DEFAULT_FILTER_ROW_LIMIT)
        }
    }

    private fun journalWithEntries(count: Int): String =
        (1..count).joinToString("\n\n") { day ->
            "2026-01-0$day Payee $day\n" +
                "    expenses:unknown                1$day.00 NOK\n" +
                "    assets:bank:checking           -1$day.00 NOK"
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
