package org.notifledger.app.ui.components

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.notifledger.app.model.FilterMode
import org.notifledger.app.model.TransactionFilter
import org.notifledger.app.ui.NotifLedgerTheme

/**
 * The Material 3 chip swallows long presses, so the per-filter menu opens from
 * the chip's trailing icon. This pins that affordance down.
 */
@RunWith(AndroidJUnit4::class)
class FilterChipMenuRobolectricTest {

    @get:Rule
    val compose = createComposeRule()

    @Test
    fun `the trailing icon opens the chip menu`() {
        compose.setContent {
            NotifLedgerTheme {
                FilterRow(
                    filters = listOf(
                        TransactionFilter("Groceries", "expenses:groceries", FilterMode.INCLUDE),
                    ),
                    maxFilters = 1,
                    accountSuggestions = emptyList(),
                    onAdd = {},
                    onRename = { _, _ -> },
                    onChangeCategory = { _, _ -> },
                    onDelete = {},
                    onToggle = {},
                )
            }
        }

        compose.onNodeWithContentDescription("Filter options").performClick()
        compose.waitForIdle()

        compose.onNodeWithText("Rename").assertExists()
    }
}
