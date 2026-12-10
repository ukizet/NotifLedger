package org.notifledger.app.ui.components

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.notifledger.app.ui.NotifLedgerTheme

/**
 * The picker shows the whole Lucide catalogue, so the grid is lazy: only the
 * first rows exist until the search narrows it down.
 */
@RunWith(AndroidJUnit4::class)
class IconPickerDialogRobolectricTest {

    @get:Rule
    val compose = createComposeRule()

    @Test
    fun `the catalogue starts at the first icon`() {
        renderPicker()

        compose.onNodeWithText("a-arrow-down").assertIsDisplayed()
    }

    @Test
    fun `search narrows the catalogue to matching icons`() {
        renderPicker()

        compose.onNode(hasSetTextAction()).performTextInput("coff")

        compose.onNodeWithText("coffee").assertIsDisplayed()
        compose.onNodeWithText("a-arrow-down").assertDoesNotExist()
    }

    @Test
    fun `picking an icon reports its id`() {
        var picked: String? = "unset"

        renderPicker(onPick = { picked = it })
        compose.onNodeWithText("a-arrow-down").performClick()

        assertEquals("a-arrow-down", picked)
    }

    @Test
    fun `picking default reports no icon`() {
        var picked: String? = "unset"

        renderPicker(onPick = { picked = it })
        compose.onNodeWithText("Default").performClick()

        assertNull(picked)
    }

    private fun renderPicker(onPick: (String?) -> Unit = {}) {
        compose.setContent {
            NotifLedgerTheme {
                IconPickerDialog(selectedIcon = null, onPick = onPick, onDismiss = {})
            }
        }
    }
}
