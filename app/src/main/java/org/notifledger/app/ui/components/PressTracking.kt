package org.notifledger.app.ui.components

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.pointerInput

/**
 * Reports where a finger is while it is down, following it as it slides, and
 * null when it lifts — the look-up-a-point gesture both charts share. The
 * pointer events stay unconsumed, so the pager still swipes over a chart.
 */
@Composable
internal fun Modifier.pressPositions(onPosition: (Offset?) -> Unit): Modifier {
    val report = rememberUpdatedState(onPosition)
    return pointerInput(Unit) {
        awaitEachGesture {
            val down = awaitFirstDown()
            report.value(down.position)
            try {
                while (true) {
                    val change = awaitPointerEvent().changes.firstOrNull { it.id == down.id } ?: break
                    if (!change.pressed) break
                    report.value(change.position)
                }
            } finally {
                report.value(null)
            }
        }
    }
}
