package org.notifledger.app.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** The stored form of the main screen's sort order, and the tables EntrySorting relies on. */
class SortOrderTest {

    @Test
    fun `every order round-trips through its stored value`() {
        SortOrder.entries.forEach { order ->
            assertEquals(order, SortOrder.fromValue(SortOrder.toValue(order)))
        }
    }

    @Test
    fun `stored values are distinct and non-blank`() {
        val values = SortOrder.entries.map { SortOrder.toValue(it) }

        assertTrue("blank stored value", values.none { it.isBlank() })
        assertEquals("two orders share a stored value", values.size, values.toSet().size)
    }

    @Test
    fun `unknown and blank values fall back to newest first`() {
        assertEquals(SortOrder.NewestFirst, SortOrder.fromValue(""))
        assertEquals(SortOrder.NewestFirst, SortOrder.fromValue("   "))
        assertEquals(SortOrder.NewestFirst, SortOrder.fromValue("bogus"))
        // The stored names are exact; a case variant is unknown, not a match.
        assertEquals(SortOrder.NewestFirst, SortOrder.fromValue("PAYEE_ASCENDING"))
    }

    @Test
    fun `every column has one ascending and one descending order`() {
        SortColumn.entries.forEach { column ->
            val orders = SortOrder.entries.filter { it.column == column }

            assertEquals("$column has ${orders.size} orders", 2, orders.size)
            assertEquals(
                "$column is missing a direction",
                setOf(SortDirection.Ascending, SortDirection.Descending),
                orders.map { it.direction }.toSet(),
            )
        }
    }
}
