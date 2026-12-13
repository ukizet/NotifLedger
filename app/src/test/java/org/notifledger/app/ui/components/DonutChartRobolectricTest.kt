package org.notifledger.app.ui.components

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.notifledger.app.ui.NotifLedgerTheme
import java.math.BigDecimal

/**
 * The donut's touch behaviour: holding a slice names it in the middle of the
 * ring, releasing brings the total back, and a legend row reports the category
 * behind it so the caller can filter on it.
 */
@RunWith(AndroidJUnit4::class)
class DonutChartRobolectricTest {

    @get:Rule
    val compose = createComposeRule()

    private var clicked: DonutSlice? = null

    private val slices = listOf(
        DonutSlice("groceries", BigDecimal("60.00"), "60.00 NOK", account = "expenses:groceries"),
        DonutSlice("transport", BigDecimal("40.00"), "40.00 NOK", account = "expenses:transport"),
    )

    @Test
    fun `holding a slice names it in the centre and releasing restores the total`() {
        render()

        compose.onNodeWithText("100.00").assertIsDisplayed()

        pressRing(rightHandSide = true)
        compose.onAllNodesWithText("groceries").assertCountEquals(2)
        compose.onAllNodesWithText("60.00 NOK").assertCountEquals(2)
        compose.onAllNodesWithText("100.00").assertCountEquals(0)

        compose.onNodeWithTag(DONUT_DIAL_TAG).performTouchInput { up() }
        compose.waitForIdle()
        compose.onAllNodesWithText("groceries").assertCountEquals(1)
        compose.onNodeWithText("100.00").assertIsDisplayed()
    }

    @Test
    fun `holding the left hand slice names that one instead`() {
        render()

        pressRing(rightHandSide = false)

        compose.onAllNodesWithText("transport").assertCountEquals(2)
        compose.onAllNodesWithText("groceries").assertCountEquals(1)
    }

    @Test
    fun `holding the hole in the middle selects nothing`() {
        render()

        compose.onNodeWithTag(DONUT_DIAL_TAG).performTouchInput {
            down(Offset(width * 0.5f, height * 0.5f))
        }
        compose.waitForIdle()

        compose.onAllNodesWithText("groceries").assertCountEquals(1)
        compose.onNodeWithText("100.00").assertIsDisplayed()
    }

    @Test
    fun `tapping a legend row reports the category behind it`() {
        render()

        compose.onNodeWithText("transport").performClick()

        assertEquals(slices[1], clicked)
    }

    /** Presses the middle of the ring, which sits one stroke-width inside the dial's edge. */
    private fun pressRing(rightHandSide: Boolean) {
        val dial = compose.onNodeWithTag(DONUT_DIAL_TAG).fetchSemanticsNode()
        val radius = dial.size.height / 2f - with(compose.density) { RING_STROKE.toPx() } / 2f
        val x = if (rightHandSide) dial.size.width / 2f + radius else dial.size.width / 2f - radius
        compose.onNodeWithTag(DONUT_DIAL_TAG).performTouchInput {
            down(Offset(x, dial.size.height / 2f))
        }
        compose.waitForIdle()
    }

    private fun render() {
        compose.setContent {
            NotifLedgerTheme {
                DonutChart(
                    slices = slices,
                    centerValue = "100.00",
                    centerLabel = "NOK",
                    currency = "NOK",
                    onSliceClick = { clicked = it },
                )
            }
        }
    }

    private companion object {
        /** Mirrors the stroke the dial is drawn with. */
        val RING_STROKE = 28.dp
    }
}
