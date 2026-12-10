package org.notifledger.app.journal

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** One history step: the text a restore expects to find, and the text to write. */
data class JournalUndoStep(val expected: String, val restore: String)

/**
 * In-memory undo/redo chain of journal states, newest last.
 *
 * Only the app's own writes are recorded, and [limit] bounds how many steps are
 * kept, so memory is at most (limit + 1) copies of the journal text, shared
 * between neighbouring steps. Nothing is persisted: closing the app forgets it.
 */
class JournalHistory(limit: Int = DEFAULT_LIMIT) {

    private val states = ArrayDeque<String>()
    private var index = -1

    /** How many writes can be stepped back through. */
    @Volatile
    var limit: Int = limit.coerceAtLeast(1)
        @Synchronized set

    private val _canUndo = MutableStateFlow(false)
    val canUndo: StateFlow<Boolean> = _canUndo.asStateFlow()

    private val _canRedo = MutableStateFlow(false)
    val canRedo: StateFlow<Boolean> = _canRedo.asStateFlow()

    /** Records that [before] was replaced by [after]. */
    @Synchronized
    fun record(before: String, after: String) {
        while (states.size > index + 1) states.removeLast()
        if (states.isEmpty()) {
            states.addLast(before)
            index = 0
        }
        states.addLast(after)
        while (states.size > limit + 1) states.removeFirst()
        index = states.size - 1
        publish()
    }

    /** The step to undo, or null when there is nothing to undo. */
    @Synchronized
    fun undo(): JournalUndoStep? {
        if (index <= 0) return null
        val step = JournalUndoStep(expected = states[index], restore = states[index - 1])
        index--
        publish()
        return step
    }

    /** The step to redo, or null when there is nothing to redo. */
    @Synchronized
    fun redo(): JournalUndoStep? {
        if (index >= states.size - 1) return null
        val step = JournalUndoStep(expected = states[index], restore = states[index + 1])
        index++
        publish()
        return step
    }

    /** Forgets everything, for when the journal file itself changes. */
    @Synchronized
    fun clear() {
        states.clear()
        index = -1
        publish()
    }

    private fun publish() {
        _canUndo.value = index > 0
        _canRedo.value = index >= 0 && index < states.size - 1
    }

    companion object {
        /** Default undo depth: enough to walk back a mistake or two. */
        const val DEFAULT_LIMIT = 20
    }
}
