package org.notifledger.app.ui.components

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.notifledger.app.R
import org.notifledger.app.ui.NotifLedgerTheme

/**
 * The first-run checklist. A done item and an open item differ only by their
 * leading icon (Lucide.Check in primary vs Lucide.Circle in onSurfaceVariant),
 * and both icons have no contentDescription, so the done state has no
 * semantics surface. What a semantics test can see is pinned here: labels,
 * taps, and the whole card vanishing once every item is done.
 */
@RunWith(AndroidJUnit4::class)
class OnboardingChecklistRobolectricTest {

    @get:Rule
    val compose = createComposeRule()

    private val journalItem = "Pick journal file"
    private val accessItem = "Grant notification access"

    @Test
    fun `checklist shows its title and every item label`() {
        renderChecklist(
            OnboardingItem(journalItem, done = true, onClick = {}),
            OnboardingItem(accessItem, done = false, onClick = {}),
        )

        compose.onNodeWithText(checklistTitle()).assertIsDisplayed()
        compose.onNodeWithText(journalItem).assertIsDisplayed()
        compose.onNodeWithText(accessItem).assertIsDisplayed()
    }

    @Test
    fun `tapping an item runs its action whether it is done or not`() {
        var journalClicks = 0
        var accessClicks = 0
        renderChecklist(
            OnboardingItem(journalItem, done = true, onClick = { journalClicks++ }),
            OnboardingItem(accessItem, done = false, onClick = { accessClicks++ }),
        )

        compose.onNodeWithText(journalItem).performClick()
        compose.onNodeWithText(accessItem).performClick()

        assertEquals(1, journalClicks)
        assertEquals(1, accessClicks)
    }

    @Test
    fun `checklist is gone once every item is done`() {
        renderChecklist(
            OnboardingItem(journalItem, done = true, onClick = {}),
            OnboardingItem(accessItem, done = true, onClick = {}),
        )

        compose.onNodeWithText(checklistTitle()).assertDoesNotExist()
        compose.onNodeWithText(journalItem).assertDoesNotExist()
    }

    private fun renderChecklist(vararg items: OnboardingItem) {
        compose.setContent {
            NotifLedgerTheme {
                OnboardingChecklist(items = items.toList())
            }
        }
    }

    private fun checklistTitle(): String =
        ApplicationProvider.getApplicationContext<Context>().getString(R.string.onboarding_title)
}
