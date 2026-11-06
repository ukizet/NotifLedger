package org.notifledger.app.ui.components

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.notifledger.app.ui.NotifLedgerTheme

/**
 * The settings card that toggles between a read-only value and an editable
 * field. It only trims what it saves, so these tests pin the trim and the
 * fact that validation is left to the caller.
 */
@RunWith(AndroidJUnit4::class)
class EditableSettingRowRobolectricTest {

    @get:Rule
    val compose = createComposeRule()

    private val title = "Default payment account"
    private val value = "assets:bank:checking"

    @Test
    fun `row shows its title, its value and the change button`() {
        renderRow()

        compose.onNodeWithText(title).assertIsDisplayed()
        compose.onNodeWithText(value).assertIsDisplayed()
        compose.onNodeWithText("Change").assertIsDisplayed()
    }

    @Test
    fun `saving a new value trims the surrounding whitespace`() {
        var saved: String? = null
        renderRow(onSave = { saved = it })

        compose.onNodeWithText("Change").performClick()
        compose.onNode(hasSetTextAction()).performTextClearance()
        compose.onNode(hasSetTextAction()).performTextInput("  expenses:food  ")
        compose.onNodeWithText("Save").performClick()

        assertEquals("expenses:food", saved)
    }

    @Test
    fun `a blank value is saved as an empty string`() {
        // The row has no blank guard: callers validate. Pinning it keeps a
        // future validation change a deliberate one.
        var saved: String? = null
        renderRow(onSave = { saved = it })

        compose.onNodeWithText("Change").performClick()
        compose.onNode(hasSetTextAction()).performTextClearance()
        compose.onNodeWithText("Save").performClick()

        assertEquals("", saved)
    }

    @Test
    fun `cancel goes back to the read-only row and never saves`() {
        var saves = 0
        renderRow(onSave = { saves++ })

        compose.onNodeWithText("Change").performClick()
        compose.onNode(hasSetTextAction()).performTextInput("expenses:food")
        compose.onNodeWithText("Cancel").performClick()

        assertEquals(0, saves)
        compose.onNode(hasSetTextAction()).assertDoesNotExist()
        compose.onNodeWithText(value).assertIsDisplayed()
    }

    private fun renderRow(onSave: (String) -> Unit = {}) {
        compose.setContent {
            NotifLedgerTheme {
                EditableSettingRow(title = title, value = value, onSave = onSave)
            }
        }
    }
}
