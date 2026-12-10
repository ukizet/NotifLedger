package org.notifledger.app.journal

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class JournalHistoryTest {

    private val history = JournalHistory()

    @Test
    fun `a fresh history has nothing to undo or redo`() {
        assertFalse(history.canUndo.value)
        assertFalse(history.canRedo.value)
        assertNull(history.undo())
        assertNull(history.redo())
    }

    @Test
    fun `a recorded write can be undone back to the text it replaced`() {
        history.record("a", "b")

        assertTrue(history.canUndo.value)
        assertEquals(JournalUndoStep(expected = "b", restore = "a"), history.undo())
        assertTrue(history.canRedo.value)
    }

    @Test
    fun `redo returns to the text the undo left behind`() {
        history.record("a", "b")
        history.undo()

        assertEquals(JournalUndoStep(expected = "a", restore = "b"), history.redo())
        assertFalse(history.canRedo.value)
    }

    @Test
    fun `consecutive writes walk back one state at a time`() {
        history.record("one", "two")
        history.record("two", "three")

        assertEquals("two", history.undo()?.restore)
        assertEquals("one", history.undo()?.restore)
        assertFalse(history.canUndo.value)
    }

    @Test
    fun `a write after an undo drops the redo branch`() {
        history.record("a", "b")
        history.undo()

        history.record("a", "c")

        assertFalse(history.canRedo.value)
        assertEquals("a", history.undo()?.restore)
    }

    @Test
    fun `the limit keeps only the newest steps`() {
        history.limit = 2
        history.record("a", "b")
        history.record("b", "c")
        history.record("c", "d")

        assertEquals("c", history.undo()?.restore)
        assertEquals("b", history.undo()?.restore)
        assertFalse(history.canUndo.value)
    }

    @Test
    fun `clearing forgets everything`() {
        history.record("a", "b")

        history.clear()

        assertFalse(history.canUndo.value)
        assertFalse(history.canRedo.value)
    }
}
