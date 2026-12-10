package org.notifledger.app.ui

import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * The page-size control: a bare number on the chip, the sizes spelled out in
 * its menu, and a dialog for sizes the presets do not cover.
 */
@RunWith(AndroidJUnit4::class)
class MainPageSizeMenuRobolectricTest {

    @get:Rule
    val compose = createComposeRule()

    @Test
    fun `chip reports a preset from its menu`() {
        val picked = mutableListOf<Int>()
        renderMenu(onPageLimitChange = { picked.add(it) })

        compose.onNodeWithText("20").performClick()
        compose.onNodeWithText("50 per page").performClick()

        assertEquals(listOf(50), picked)
    }

    @Test
    fun `custom dialog reports the typed size`() {
        val picked = mutableListOf<Int>()
        renderMenu(onPageLimitChange = { picked.add(it) })
        openCustomSizeDialog()

        val field = compose.onNode(hasSetTextAction())
        field.performTextClearance()
        field.performTextInput("37")
        compose.onNodeWithText("Done").performClick()

        assertEquals(listOf(37), picked)
    }

    @Test
    fun `custom dialog refuses an empty size`() {
        var picked: Int? = null
        renderMenu(onPageLimitChange = { picked = it })
        openCustomSizeDialog()

        compose.onNode(hasSetTextAction()).performTextClearance()

        compose.onNodeWithText("Done").assertIsNotEnabled()
        assertNull(picked)
    }

    private fun openCustomSizeDialog() {
        compose.onNodeWithText("20").performClick()
        compose.onNodeWithText("Custom…").performClick()
    }

    private fun renderMenu(
        pageLimit: Int = 20,
        onPageLimitChange: (Int) -> Unit = {},
    ) {
        compose.setContent {
            NotifLedgerTheme {
                PageSizeMenu(pageLimit = pageLimit, onPageLimitChange = onPageLimitChange)
            }
        }
    }
}
