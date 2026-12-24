package org.notifledger.app.ui.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.TouchInjectionScope
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeLeft
import androidx.compose.ui.test.swipeRight
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.notifledger.app.ui.NotifLedgerTheme

/**
 * The swipe gesture itself, now the Material 3 dismiss box: a rightward drag
 * past half the row deletes, a short rightward drag or a leftward drag does
 * not, and a disabled swipe ignores the gesture. The tag comes from the test,
 * not the component.
 */
@RunWith(AndroidJUnit4::class)
class SwipeToDeleteRobolectricTest {

    @get:Rule
    val compose = createComposeRule()

    private var deletes = 0

    @Test
    fun `dragging right past the delete threshold deletes`() {
        renderSwipe()

        swipe { swipeRight(startX = width * 0.02f, endX = width * 0.9f) }

        assertEquals(1, deletes)
    }

    @Test
    fun `a slow drag below the delete threshold does not delete`() {
        renderSwipe()

        // A flick may dismiss on velocity alone, so this drag pauses before the
        // lift: the velocity tracker then reads zero and only the positional
        // threshold can decide the outcome.
        swipe {
            down(Offset(width * 0.02f, centerY))
            moveTo(Offset(width * 0.4f, centerY))
            advanceEventTime(500)
            up()
        }

        assertEquals(0, deletes)
    }

    @Test
    fun `dragging left does not delete`() {
        renderSwipe()

        swipe { swipeLeft(startX = width * 0.2f, endX = 0f) }

        assertEquals(0, deletes)
    }

    @Test
    fun `a disabled swipe ignores the gesture`() {
        renderSwipe(enabled = false)

        swipe { swipeRight(startX = width * 0.02f, endX = width * 0.9f) }

        assertEquals(0, deletes)
    }

    @Test
    fun `a row restored by undo is not deleted again`() {
        var present by mutableStateOf(true)
        compose.setContent {
            NotifLedgerTheme {
                val stateHolder = rememberSaveableStateHolder()
                if (present) {
                    stateHolder.SaveableStateProvider(SWIPE_TAG) {
                        SwipeToDelete(
                            onDelete = { deletes++ },
                            modifier = Modifier.fillMaxWidth().testTag(SWIPE_TAG),
                        ) {
                            Box(Modifier.fillMaxWidth().height(60.dp)) {
                                Text("Swipe me")
                            }
                        }
                    }
                }
            }
        }

        swipe { swipeRight(startX = width * 0.02f, endX = width * 0.9f) }
        assertEquals(1, deletes)

        compose.runOnIdle { present = false }
        compose.waitForIdle()
        compose.runOnIdle { present = true }
        compose.waitForIdle()

        assertEquals(1, deletes)
    }

    private fun renderSwipe(enabled: Boolean = true) {
        compose.setContent {
            NotifLedgerTheme {
                SwipeToDelete(
                    onDelete = { deletes++ },
                    enabled = enabled,
                    modifier = Modifier.fillMaxWidth().testTag(SWIPE_TAG),
                ) {
                    Box(Modifier.fillMaxWidth().height(60.dp)) {
                        Text("Swipe me")
                    }
                }
            }
        }
    }

    private fun swipe(gesture: TouchInjectionScope.() -> Unit) {
        compose.onNodeWithTag(SWIPE_TAG).performTouchInput(gesture)
        compose.waitForIdle()
    }

    private companion object {
        const val SWIPE_TAG = "swipe-to-delete"
    }
}
