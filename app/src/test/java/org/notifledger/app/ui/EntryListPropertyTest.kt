package org.notifledger.app.ui

import io.kotest.property.Arb
import io.kotest.property.arbitrary.bind
import io.kotest.property.arbitrary.boolean
import io.kotest.property.arbitrary.int
import io.kotest.property.arbitrary.list
import io.kotest.property.arbitrary.map
import io.kotest.property.arbitrary.of
import io.kotest.property.checkAll
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.notifledger.app.journal.JournalEntry
import org.notifledger.app.model.FilterMode
import org.notifledger.app.model.Posting
import org.notifledger.app.model.SortColumn
import org.notifledger.app.model.SortDirection
import org.notifledger.app.model.SortOrder
import org.notifledger.app.model.TransactionFilter
import org.notifledger.app.testing.arbAccount
import org.notifledger.app.testing.arbCanonicalAmount
import org.notifledger.app.testing.arbCurrency
import org.notifledger.app.testing.arbDate
import org.notifledger.app.testing.arbJournalEntries
import org.notifledger.app.testing.arbPayee
import org.notifledger.app.testing.numbered

class EntryListPropertyTest {

    @Test
    fun `sorting keeps exactly the input entries for every order`() {
        runBlocking {
            checkAll(arbNumberedEntries) { entries ->
                for (order in SortOrder.entries) {
                    val sorted = EntrySorting.sorted(entries, order)
                    assertEquals(
                        "$order lost or invented entries",
                        entries.sortedBy { it.lineOffset },
                        sorted.sortedBy { it.lineOffset },
                    )
                }
            }
        }
    }

    @Test
    fun `sorting an already sorted list keeps it unchanged`() {
        runBlocking {
            checkAll(arbSortEntries) { entries ->
                for (order in SortOrder.entries) {
                    val once = EntrySorting.sorted(entries, order)
                    assertEquals("$order is not idempotent", once, EntrySorting.sorted(once, order))
                }
            }
        }
    }

    @Test
    fun `neighbouring entries compare in the sort direction for every order`() {
        runBlocking {
            checkAll(arbSortEntries) { entries ->
                for (order in SortOrder.entries) {
                    EntrySorting.sorted(entries, order).zipWithNext().forEach { (first, second) ->
                        assertTrue(
                            "$order put ${first.lineOffset} before ${second.lineOffset}",
                            isInOrder(order, first, second),
                        )
                    }
                }
            }
        }
    }

    @Test
    fun `pages partition the filtered list without gaps or overlap`() {
        runBlocking {
            checkAll(arbNumberedEntries, arbPageQuery) { entries, query ->
                val firstPage = EntryList.visible(entries, query.filters, query.sort, query.limit)
                val pageSize = query.limit.coerceAtLeast(1)
                val wholeList = EntryList.visible(
                    entries,
                    query.filters,
                    query.sort,
                    limit = entries.size.coerceAtLeast(1),
                ).entries
                val pages = (0 until firstPage.pageCount).map {
                    EntryList.visible(entries, query.filters, query.sort, query.limit, page = it)
                }

                assertTrue("page count below one", firstPage.pageCount >= 1)
                assertEquals("pages do not add up to the whole list", wholeList, pages.flatMap { it.entries })
                pages.forEach { page ->
                    assertTrue("page ${page.page} is larger than $pageSize", page.entries.size <= pageSize)
                    assertEquals(firstPage.pageCount, page.pageCount)
                }
            }
        }
    }

    @Test
    fun `visible only shows input entries that survive the filters`() {
        runBlocking {
            checkAll(
                arbNumberedEntries,
                arbFiltersWithExclude,
                arbLimit,
            ) { entries, filters, limit ->
                val includes = filters.filter { it.mode == FilterMode.INCLUDE }.map { it.account }.toSet()
                val excludes = filters.filter { it.mode == FilterMode.EXCLUDE }.map { it.account }.toSet()

                EntryList.visible(entries, filters, SortOrder.NewestFirst, limit).entries.forEach { entry ->
                    assertTrue("${entry.lineOffset} is not one of the input entries", entry in entries)
                    assertTrue(
                        "${entry.lineOffset} touches an excluded account",
                        entry.postings.none { it.account in excludes },
                    )
                    assertTrue(
                        "${entry.lineOffset} touches no included account",
                        includes.isEmpty() || entry.postings.any { it.account in includes },
                    )
                }
            }
        }
    }

    @Test
    fun `toggling the same entry twice restores the selection`() {
        runBlocking {
            checkAll(Arb.list(Arb.int(-3, 20), 0..6).map { it.toSet() }, Arb.int(-3, 20)) { selected, offset ->
                val toggled = toggleSelection(selected, offset)
                assertEquals(offset !in selected, offset in toggled)
                assertEquals(selected, toggleSelection(toggled, offset))
            }
        }
    }

    private fun isInOrder(order: SortOrder, first: JournalEntry, second: JournalEntry): Boolean =
        when (order.column) {
            SortColumn.Date -> inDirection(order.direction, first.date, second.date)
            SortColumn.Payee -> inDirection(order.direction, first.payee.lowercase(), second.payee.lowercase())
            SortColumn.Account -> inDirection(order.direction, firstAccount(first), firstAccount(second))
            SortColumn.Currency -> inDirection(order.direction, firstCurrency(first), firstCurrency(second))
            SortColumn.Amount -> inDirection(order.direction, firstAmount(first), firstAmount(second))
        }

    private fun <T : Comparable<T>> inDirection(direction: SortDirection, first: T, second: T): Boolean =
        if (direction == SortDirection.Ascending) first <= second else first >= second

    private fun firstAccount(entry: JournalEntry): String = entry.postings.firstOrNull()?.account?.lowercase() ?: ""

    private fun firstCurrency(entry: JournalEntry): String = entry.postings.firstOrNull()?.currency?.lowercase() ?: ""

    private fun firstAmount(entry: JournalEntry): Double = entry.postings.firstOrNull()?.amount?.toDoubleOrNull() ?: 0.0

    private val arbSortAmount: Arb<String> =
        Arb.bind(arbCanonicalAmount, Arb.int(0, 4), Arb.boolean()) { amount, variant, isNegative ->
            when {
                variant == 0 -> ""
                isNegative -> "-$amount"
                else -> amount
            }
        }

    private val arbSortEntry: Arb<JournalEntry> =
        Arb.bind(
            arbDate,
            arbPayee,
            Arb.list(Arb.bind(arbAccount, arbSortAmount, arbCurrency, ::Posting), 1..3),
        ) { date, payee, postings ->
            JournalEntry(date = date, payee = payee, postings = postings, lineOffset = 0)
        }

    private val arbSortEntries: Arb<List<JournalEntry>> = Arb.list(arbSortEntry, 0..8).map { it.numbered() }

    private val arbNumberedEntries: Arb<List<JournalEntry>> = arbJournalEntries.map { it.numbered() }

    private val arbFilter: Arb<TransactionFilter> =
        Arb.bind(arbAccount, Arb.of(FilterMode.INCLUDE, FilterMode.EXCLUDE, FilterMode.OFF)) { account, mode ->
            TransactionFilter(label = account, account = account, mode = mode)
        }

    private val arbFilters: Arb<List<TransactionFilter>> = Arb.list(arbFilter, 0..3)

    private val arbFiltersWithExclude: Arb<List<TransactionFilter>> =
        Arb.bind(arbAccount, arbFilters) { account, filters ->
            filters + TransactionFilter(label = account, account = account, mode = FilterMode.EXCLUDE)
        }

    private val arbLimit: Arb<Int> = Arb.of(-5, -1, 0, 1, 2, 3, 5, 100)

    private val arbSort: Arb<SortOrder> = Arb.of(*SortOrder.entries.toTypedArray())

    private data class PageQuery(
        val filters: List<TransactionFilter>,
        val limit: Int,
        val sort: SortOrder,
    )

    private val arbPageQuery: Arb<PageQuery> =
        Arb.bind(arbFilters, arbLimit, arbSort) { filters, limit, sort -> PageQuery(filters, limit, sort) }
}
