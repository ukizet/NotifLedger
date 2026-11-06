package org.notifledger.app.notification

import io.kotest.property.Arb
import io.kotest.property.arbitrary.bind
import io.kotest.property.arbitrary.list
import io.kotest.property.arbitrary.long
import io.kotest.property.arbitrary.map
import io.kotest.property.arbitrary.of
import io.kotest.property.arbitrary.string
import io.kotest.property.checkAll
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Properties of the dedup window.
 *
 * It is the only thing standing between a reconnect (or a catch-up scan) and a
 * duplicated journal entry, so the state has to be a set of ids with a strict
 * "newest maxEntries" bound, and adding a known id has to be a no-op.
 */
class NotificationDedupPropertyTest {

    private val arbMaxEntries: Arb<Int> = Arb.of(1, 2, 3, 5, NotificationDedup.MAX_ENTRIES)

    @Test
    fun `add returns null exactly when the id is already recorded`() {
        runBlocking {
            checkAll(arbRawState, arbId, arbMaxEntries) { raw, id, maxEntries ->
                assertEquals(id in idsIn(raw), NotificationDedup.add(raw, id, maxEntries) == null)
            }
        }
    }

    @Test
    fun `the new state is the newest maxEntries ids in insertion order`() {
        runBlocking {
            checkAll(arbRawState, arbId, arbMaxEntries) { raw, id, maxEntries ->
                if (id in idsIn(raw)) return@checkAll

                val updated = NotificationDedup.add(raw, id, maxEntries)!!

                assertEquals((idsIn(raw) + id).takeLast(maxEntries), idsIn(updated))
                assertEquals(id, idsIn(updated).last())
                assertTrue("cap exceeded", idsIn(updated).size <= maxEntries)
            }
        }
    }

    @Test
    fun `recording an id twice keeps it once`() {
        runBlocking {
            checkAll(arbRawState, arbId, arbMaxEntries) { raw, id, maxEntries ->
                val once = NotificationDedup.add(raw, id, maxEntries)

                if (once == null) {
                    assertNull(NotificationDedup.add(raw, id, maxEntries))
                } else {
                    assertNull("re-adding a recorded id must not change the state", NotificationDedup.add(once, id, maxEntries))
                    assertEquals(1, idsIn(once).count { it == id })
                }
            }
        }
    }

    @Test
    fun `the default cap keeps the newest ids`() {
        val ids = (1..(NotificationDedup.MAX_ENTRIES + 1)).map { NotificationDedup.notificationId(it.toLong(), "k$it") }
        var raw = ""
        for (id in ids) {
            raw = NotificationDedup.add(raw, id)!!
        }

        val kept = idsIn(raw)

        assertEquals(ids.takeLast(NotificationDedup.MAX_ENTRIES), kept)
        assertFalse("the oldest id survived the cap", ids.first() in kept)
    }

    /** One id per line, with the padding and blank lines the decoder is expected to tolerate. */
    private fun idsIn(raw: String): List<String> = raw.lines().map { it.trim() }.filter { it.isNotEmpty() }

    /** A notification id is `postTime|key`; a key never spans lines, so one id is one line. */
    private val arbId: Arb<String> =
        Arb.bind(Arb.long(0, 9_999_999), Arb.string(0, 8)) { postTime, key ->
            NotificationDedup.notificationId(postTime, key.filter { it.isLetterOrDigit() })
        }

    private val arbRawState: Arb<String> = Arb.list(arbId, 0..6).map { ids ->
        ids.joinToString("\n\n") { "  $it  " }
    }
}
