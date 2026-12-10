package org.notifledger.app.ui

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** The list footer: the page-size chip sits beside the pager. */
@RunWith(AndroidJUnit4::class)
class MainTransactionFooterRobolectricTest {

    @get:Rule
    val compose = createComposeRule()

    @Test
    fun `chip stays when a single page needs no pager`() {
        renderFooter(page = 0, pageCount = 1)

        compose.onNodeWithText("20").assertIsDisplayed()
        compose.onNodeWithText("Page 1 of 1").assertDoesNotExist()
    }

    @Test
    fun `footer steps to the previous and next page`() {
        var previous = 0
        var next = 0
        renderFooter(
            page = 1,
            pageCount = 3,
            onPrevious = { previous++ },
            onNext = { next++ },
        )

        compose.onNodeWithText("Page 2 of 3").assertIsDisplayed()
        compose.onNodeWithContentDescription("Previous page").performClick()
        compose.onNodeWithContentDescription("Next page").performClick()

        assertEquals(1, previous)
        assertEquals(1, next)
    }

    private fun renderFooter(
        page: Int,
        pageCount: Int,
        onPrevious: () -> Unit = {},
        onNext: () -> Unit = {},
    ) {
        compose.setContent {
            NotifLedgerTheme {
                TransactionFooter(
                    page = page,
                    pageCount = pageCount,
                    pageLimit = 20,
                    onPageLimitChange = {},
                    onPrevious = onPrevious,
                    onNext = onNext,
                )
            }
        }
    }
}
