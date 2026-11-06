package org.notifledger.app.ui.components

import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.notifledger.app.model.FilterMode
import org.notifledger.app.model.TransactionFilter
import org.notifledger.app.ui.NotifLedgerTheme

/**
 * The filter chip row: labels and mode state, the add affordance and its
 * limit, and the add dialog that turns a known account into a filter.
 * Tapping a chip only reports the index; the include -> exclude -> off cycle
 * lives in the caller (MainViewModel.cycleFilterMode).
 */
@RunWith(AndroidJUnit4::class)
class FilterRowRobolectricTest {

    @get:Rule
    val compose = createComposeRule()

    private val filters = listOf(
        TransactionFilter(label = "Groceries", account = "expenses:groceries"),
        TransactionFilter(label = "Travel", account = "expenses:travel"),
    )

    @Test
    fun `chips render their label and the state of their mode`() {
        renderRow(
            filters = listOf(
                TransactionFilter("Groceries", "expenses:groceries", FilterMode.INCLUDE),
                TransactionFilter("Travel", "expenses:travel", FilterMode.EXCLUDE),
                TransactionFilter("Coffee", "expenses:coffee", FilterMode.OFF),
            ),
            maxFilters = 3,
        )

        assertChipState("Groceries", "Included")
        assertChipState("Travel", "Excluded")
        assertChipState("Coffee", "Off")
    }

    @Test
    fun `tapping a chip reports its index to onToggle`() {
        val toggled = mutableListOf<Int>()
        renderRow(filters = filters, onToggle = { toggled.add(it) })

        compose.onNodeWithText("Groceries").performClick()
        compose.onNodeWithText("Travel").performClick()

        assertEquals(listOf(0, 1), toggled)
    }

    @Test
    fun `add button is shown while the row has room`() {
        renderRow(filters = filters)

        compose.onNodeWithText("Add filter").assertIsDisplayed()
    }

    @Test
    fun `add button is gone at the filter limit`() {
        renderRow(filters = filters, maxFilters = filters.size)

        compose.onNodeWithText("Add filter").assertDoesNotExist()
        compose.onNodeWithText("Groceries").assertIsDisplayed()
    }

    @Test
    fun `add dialog suggests known accounts and reports the picked one`() {
        var added: String? = null
        renderRow(
            filters = emptyList(),
            accountSuggestions = listOf("expenses:groceries", "expenses:travel", "assets:bank:checking"),
            onAdd = { added = it },
        )

        compose.onNodeWithText("Add filter").performClick()
        compose.onNodeWithText("expenses:groceries").performClick()
        clickDialogConfirm("Add filter")

        assertEquals("expenses:groceries", added)
        compose.onNode(isDialog()).assertDoesNotExist()
    }

    private fun assertChipState(label: String, state: String) {
        compose.onNodeWithText(label).assert(
            SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, state),
        )
    }

    // The add button and the dialog's confirm button share one string; only the
    // dialog's button sits inside the dialog and has a click action.
    private fun clickDialogConfirm(label: String) {
        compose.onNode(hasText(label) and hasClickAction() and hasAnyAncestor(isDialog())).performClick()
    }

    private fun renderRow(
        filters: List<TransactionFilter>,
        maxFilters: Int = 5,
        accountSuggestions: List<String> = emptyList(),
        onAdd: (String) -> Unit = {},
        onToggle: (Int) -> Unit = {},
    ) {
        compose.setContent {
            NotifLedgerTheme {
                FilterRow(
                    filters = filters,
                    maxFilters = maxFilters,
                    accountSuggestions = accountSuggestions,
                    onAdd = onAdd,
                    onRename = { _, _ -> },
                    onChangeCategory = { _, _ -> },
                    onDelete = {},
                    onToggle = onToggle,
                )
            }
        }
    }
}
