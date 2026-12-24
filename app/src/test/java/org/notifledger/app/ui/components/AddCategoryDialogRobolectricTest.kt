package org.notifledger.app.ui.components

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.notifledger.app.ui.NotifLedgerTheme

@RunWith(AndroidJUnit4::class)
class AddCategoryDialogRobolectricTest {

    @get:Rule
    val compose = createComposeRule()

    @Test
    fun `search narrows the categories`() {
        renderDialog(listOf("expenses:fuel", "expenses:groceries"))

        compose.onNodeWithText("expenses:groceries").assertIsDisplayed()

        compose.onNode(hasSetTextAction()).performTextInput("fuel")

        compose.onNodeWithText("expenses:fuel").assertIsDisplayed()
        compose.onNodeWithText("expenses:groceries").assertDoesNotExist()
    }

    @Test
    fun `picking a category reports it`() {
        var picked: String? = null

        renderDialog(listOf("expenses:fuel"), onPick = { picked = it })
        compose.onNodeWithText("expenses:fuel").performClick()

        assertEquals("expenses:fuel", picked)
    }

    @Test
    fun `no match shows the hint`() {
        renderDialog(listOf("expenses:fuel"))

        compose.onNode(hasSetTextAction()).performTextInput("zzz")

        compose.onNodeWithText("No matching categories.").assertIsDisplayed()
    }

    @Test
    fun `a category that is not listed can be typed and added`() {
        var picked: String? = null

        renderDialog(listOf("expenses:banking:savings"), onPick = { picked = it })
        compose.onNode(hasSetTextAction()).performTextInput("expenses:banking")
        compose.onNodeWithText("Add").performClick()

        assertEquals("expenses:banking", picked)
    }

    private fun renderDialog(categories: List<String>, onPick: (String) -> Unit = {}) {
        compose.setContent {
            NotifLedgerTheme {
                AddCategoryDialog(categories = categories, onPick = onPick, onDismiss = {})
            }
        }
    }
}
