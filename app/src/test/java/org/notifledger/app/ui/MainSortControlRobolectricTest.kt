package org.notifledger.app.ui

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.notifledger.app.model.SortOrder

@RunWith(AndroidJUnit4::class)
class MainSortControlRobolectricTest {

    @get:Rule
    val compose = createComposeRule()

    @Test
    fun `chip shows the current order and reports the picked one`() {
        val picked = mutableListOf<SortOrder>()
        compose.setContent {
            NotifLedgerTheme {
                SortControl(
                    sortOrder = SortOrder.NewestFirst,
                    onSortOrderChange = { picked.add(it) },
                )
            }
        }

        compose.onNodeWithText("Newest first").performClick()
        compose.onNodeWithText("Payee A–Z").performClick()

        assertEquals(listOf(SortOrder.PayeeAscending), picked)
    }
}
