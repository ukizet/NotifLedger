package org.notifledger.app.journal

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class JournalUndoStep(val expected: String, val restore: String)

class JournalHistory(limit: Int = DEFAULT_LIMIT) {

    private val states = ArrayDeque<String>()
    private var index = -1

    @Volatile
    var limit: Int = limit.coerceAtLeast(1)
        @Synchronized set

    private val _canUndo = MutableStateFlow(false)
    val canUndo: StateFlow<Boolean> = _canUndo.asStateFlow()

    private val _canRedo = MutableStateFlow(false)
    val canRedo: StateFlow<Boolean> = _canRedo.asStateFlow()

    @Synchronized
    fun record(before: String, after: String) {
        discardRedoSteps()
        if (states.isEmpty()) {
            states.addLast(before)
        }
        states.addLast(after)
        trimOldestSteps()
        index = states.size - 1
        publish()
    }

    private fun discardRedoSteps() {
        while (states.size > index + 1) states.removeLast()
    }

    private fun trimOldestSteps() {
        while (states.size > limit + 1) states.removeFirst()
    }

    @Synchronized
    fun undo(): JournalUndoStep? {
        if (index <= 0) return null
        val step = JournalUndoStep(expected = states[index], restore = states[index - 1])
        index--
        publish()
        return step
    }

    @Synchronized
    fun redo(): JournalUndoStep? {
        if (index >= states.size - 1) return null
        val step = JournalUndoStep(expected = states[index], restore = states[index + 1])
        index++
        publish()
        return step
    }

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
        const val DEFAULT_LIMIT = 20
    }
}
