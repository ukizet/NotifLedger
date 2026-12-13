package org.notifledger.app

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import kotlinx.coroutines.runBlocking
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.notifledger.app.settings.SettingsManager
import org.notifledger.app.settings.dataStore
import org.notifledger.app.testing.GrantNotificationPermissionRule

/**
 * The navigation graph only exists inside MainActivity, so this is the layer
 * that proves the bottom bar reaches every screen and back returns to Main.
 *
 * The activity is launched by hand (not by a compose rule) so the journal
 * path can be cleared before it starts: a stale path from another test would
 * put an error snackbar over the bottom bar.
 */
@RunWith(AndroidJUnit4::class)
class MainActivityNavigationTest {

    @get:Rule
    val notifications = GrantNotificationPermissionRule()

    @get:Rule
    val compose = createEmptyComposeRule()

    private lateinit var app: NotifLedgerApp

    @Before
    fun setUp() {
        app = ApplicationProvider.getApplicationContext()
        runBlocking { SettingsManager(app.dataStore).setJournalPath("") }
    }

    @Test
    fun bottomBarReachesStatisticsAndBackReturnsToMain() {
        ActivityScenario.launch(MainActivity::class.java).use {
            compose.onNodeWithText("Stats").performClick()
            compose.onNodeWithText("Period").assertIsDisplayed()

            compose.onNodeWithContentDescription("Back").performClick()
            compose.onNodeWithContentDescription("Quick add").assertIsDisplayed()
        }
    }

    @Test
    fun bottomBarReachesRulesJournalAndIconsAndSettingsReachesLogs() {
        ActivityScenario.launch(MainActivity::class.java).use {
            compose.onNodeWithText("Rules").performClick()
            compose.onNodeWithText("Add rule").assertIsDisplayed()

            compose.onNodeWithContentDescription("Back").performClick()
            compose.onNodeWithText("Journal").performClick()
            compose.onNodeWithText("No journal file selected or file is empty.").assertIsDisplayed()

            compose.onNodeWithContentDescription("Back").performClick()
            compose.onNodeWithText("Icons").performClick()
            compose.onNodeWithText("Add icon to category").assertIsDisplayed()

            compose.onNodeWithContentDescription("Back").performClick()
            compose.onNodeWithText("Settings").performClick()
            compose.onNodeWithText("Logs").performScrollTo().performClick()
            compose.onNodeWithText("Entries").assertIsDisplayed()
        }
    }

    @Test
    fun settingsScreenIsReachableAndShowsItsSections() {
        ActivityScenario.launch(MainActivity::class.java).use {
            compose.onNodeWithText("Settings").performClick()
            compose.onNodeWithText("Journal file").assertIsDisplayed()

            compose.onNodeWithContentDescription("Back").performClick()
            compose.onNodeWithContentDescription("Quick add").assertIsDisplayed()
        }
    }

    @Test
    fun quickAddFabOpensTheFormAndBackReturnsToMain() {
        ActivityScenario.launch(MainActivity::class.java).use {
            compose.onNodeWithContentDescription("Quick add").performClick()
            compose.onNodeWithText("Postings").assertIsDisplayed()

            compose.onNodeWithText("Cancel").performClick()
            compose.onNodeWithContentDescription("Quick add").assertIsDisplayed()
        }
    }
}
