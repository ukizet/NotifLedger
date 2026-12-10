package org.notifledger.app.ui.components

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeRight
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.notifledger.app.journal.JournalEntry
import org.notifledger.app.model.Posting
import org.notifledger.app.ui.NotifLedgerTheme
import org.notifledger.app.ui.formatDisplayDate

/**
 * Behaviour of the journal row: what it shows, and what a tap, a long press
 * and a swipe do. Selection only recolours the card, so the only selection
 * behaviour a semantics test can see is that selection mode turns the swipe off.
 */
@RunWith(AndroidJUnit4::class)
class TransactionRowRobolectricTest {

    @get:Rule
    val compose = createComposeRule()

    private val payee = "Rema 1000"

    private val entry = JournalEntry(
        date = "2026-11-06",
        payee = payee,
        postings = listOf(
            Posting(account = "expenses:groceries", amount = "184.50", currency = "NOK"),
            Posting(account = "assets:bank:checking", amount = "-184.50", currency = "NOK"),
        ),
        lineOffset = 0,
    )

    @Test
    fun `row shows the payee, the formatted date and every posting`() {
        renderRow()

        compose.onNodeWithText(payee).assertIsDisplayed()
        compose.onNodeWithText(formatDisplayDate(entry.date)).assertIsDisplayed()
        compose.onNodeWithText("expenses:groceries: 184.50 NOK").assertIsDisplayed()
        compose.onNodeWithText("assets:bank:checking: -184.50 NOK").assertIsDisplayed()
        compose.onNodeWithText(entry.date).assertDoesNotExist()
    }

    @Test
    fun `row shows the category icon`() {
        renderRow(iconId = "coffee")

        compose.onNodeWithTag(CATEGORY_ICON_TAG, useUnmergedTree = true).assertIsDisplayed()
    }

    @Test
    fun `click invokes onClick`() {
        var clicks = 0
        renderRow(onClick = { clicks++ })

        compose.onNodeWithText(payee).performClick()

        assertEquals(1, clicks)
    }

    @Test
    fun `long click invokes onLongClick instead of onClick`() {
        var clicks = 0
        var longClicks = 0
        renderRow(onClick = { clicks++ }, onLongClick = { longClicks++ })

        compose.onNodeWithText(payee).performTouchInput { longClick() }
        compose.waitForIdle()

        assertEquals(1, longClicks)
        assertEquals(0, clicks)
    }

    @Test
    fun `selection mode turns swipe to delete off`() {
        var deletes = 0
        renderRow(selectionMode = true, onDelete = { deletes++ })

        compose.onNodeWithText(payee).performTouchInput {
            swipeRight(startX = width * 0.02f, endX = width * 0.9f)
        }
        compose.waitForIdle()

        assertEquals(0, deletes)
    }

    private fun renderRow(
        iconId: String? = null,
        selectionMode: Boolean = false,
        onClick: () -> Unit = {},
        onLongClick: () -> Unit = {},
        onDelete: () -> Unit = {},
    ) {
        compose.setContent {
            NotifLedgerTheme {
                TransactionRow(
                    entry = entry,
                    iconId = iconId,
                    onClick = onClick,
                    onDelete = onDelete,
                    selectionMode = selectionMode,
                    onLongClick = onLongClick,
                )
            }
        }
    }
}
