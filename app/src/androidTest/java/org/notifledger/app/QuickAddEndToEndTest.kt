package org.notifledger.app

import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.notifledger.app.settings.SettingsManager
import org.notifledger.app.settings.dataStore
import org.notifledger.app.testing.GrantNotificationPermissionRule
import org.notifledger.app.testing.InMemoryJournalProvider
import org.notifledger.app.testing.readJournal
import org.notifledger.app.testing.writeJournal

/**
 * The manual-entry journey end to end: the form writes through the real
 * repository into the journal document, and the main list shows the result.
 * This is the one test that would catch a break between the UI, the writer and
 * the reader, so it is deliberately allowed to be slow.
 */
@RunWith(AndroidJUnit4::class)
class QuickAddEndToEndTest {

    @get:Rule
    val notifications = GrantNotificationPermissionRule()

    @get:Rule
    val compose = createEmptyComposeRule()

    private lateinit var app: NotifLedgerApp

    @Before
    fun setUp() {
        app = ApplicationProvider.getApplicationContext()
        runBlocking {
            SettingsManager(app.dataStore).setJournalPath(InMemoryJournalProvider.URI.toString())
            app.contentResolver.writeJournal(InMemoryJournalProvider.URI, "")
        }
    }

    @Test
    fun aTypedTransactionIsWrittenToTheJournalAndShownInTheList() {
        ActivityScenario.launch(MainActivity::class.java).use {
            compose.onNodeWithContentDescription("Quick add").performClick()

            // The posting amount is the only "Amount" field while the details stay
            // collapsed; the payee field only exists once they are expanded.
            compose.onNodeWithText("Amount").performTextInput("184.50")
            compose.onNodeWithText("Show details").performClick()
            compose.onNodeWithText("Payee").performTextInput("Rema 1000")
            compose.onNodeWithText("Save").performClick()

            compose.waitUntil(timeoutMillis = 10_000) {
                compose.onAllNodesWithText("Rema 1000").fetchSemanticsNodes().isNotEmpty()
            }

            val journal = app.contentResolver.readJournal(InMemoryJournalProvider.URI)
            assertTrue("journal was: $journal", journal!!.contains("Rema 1000"))
            assertTrue("journal was: $journal", journal.contains("184.50"))
        }
    }
}
