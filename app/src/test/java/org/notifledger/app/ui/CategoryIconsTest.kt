package org.notifledger.app.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.notifledger.app.journal.JournalEntry
import org.notifledger.app.model.Posting

class CategoryIconsTest {

    @Test
    fun `an account with its own icon uses it`() {
        assertEquals("pizza", CategoryIcons.iconForAccount("expenses:food:restaurant", ICONS))
    }

    @Test
    fun `an account without an icon inherits its parent`() {
        val icons = mapOf("expenses:food" to "utensils")
        assertEquals("utensils", CategoryIcons.iconForAccount("expenses:food:restaurant", icons))
    }

    @Test
    fun `the nearest ancestor wins over a grandparent`() {
        val icons = mapOf("expenses" to "shapes", "expenses:food" to "utensils")
        assertEquals("utensils", CategoryIcons.iconForAccount("expenses:food:restaurant", icons))
    }

    @Test
    fun `a grandparent is used when the parent has no icon`() {
        val icons = mapOf("expenses" to "wallet")
        assertEquals("wallet", CategoryIcons.iconForAccount("expenses:food:restaurant", icons))
    }

    @Test
    fun `a tracked category with no icon yet falls through to its parent`() {
        val icons = mapOf("expenses:food" to "utensils", "expenses:food:restaurant" to "")

        assertEquals("utensils", CategoryIcons.iconForAccount("expenses:food:restaurant", icons))
    }

    @Test
    fun `an unrelated account matches nothing`() {
        assertNull(CategoryIcons.iconForAccount("expenses:travel", mapOf("expenses:food" to "utensils")))
    }

    @Test
    fun `a blank account matches nothing`() {
        assertNull(CategoryIcons.iconForAccount("", mapOf("" to "wallet")))
    }

    @Test
    fun `an entry uses its first posting's account`() {
        val entry = entryWith("expenses:food:restaurant", "assets:bank:checking")

        assertEquals("pizza", CategoryIcons.iconFor(entry, ICONS))
    }

    @Test
    fun `an entry whose first posting has no icon falls back to the default, not the next posting`() {
        val entry = entryWith("expenses:travel", "assets:bank:checking")

        assertNull(CategoryIcons.iconFor(entry, ICONS))
    }

    @Test
    fun `an entry with no postings has no icon`() {
        val entry = JournalEntry(date = "2026-01-01", payee = "Rema", postings = emptyList(), lineOffset = 0)

        assertNull(CategoryIcons.iconFor(entry, ICONS))
    }

    @Test
    fun `a stored id the library no longer ships falls back to the default`() {
        assertEquals("shapes", CategoryIcons.resolve("not-a-real-icon", setOf("shapes", "coffee")))
    }

    @Test
    fun `a shipped stored id is kept`() {
        assertEquals("coffee", CategoryIcons.resolve("coffee", setOf("shapes", "coffee")))
    }

    @Test
    fun `no stored id falls back to the default`() {
        assertEquals("shapes", CategoryIcons.resolve(null, setOf("shapes")))
    }

    @Test
    fun `nothing renders when even the default is unknown`() {
        assertNull(CategoryIcons.resolve("coffee", emptySet()))
    }

    private fun entryWith(vararg accounts: String): JournalEntry = JournalEntry(
        date = "2026-01-01",
        payee = "Rema",
        postings = accounts.map { Posting(account = it, amount = "100.00", currency = "NOK") },
        lineOffset = 0,
    )

    private companion object {
        private val ICONS = mapOf(
            "expenses:food" to "utensils",
            "expenses:food:restaurant" to "pizza",
        )
    }
}
