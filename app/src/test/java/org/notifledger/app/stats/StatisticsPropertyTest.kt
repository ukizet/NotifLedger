package org.notifledger.app.stats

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
import org.notifledger.app.model.Posting
import org.notifledger.app.testing.arbCanonicalAmount
import org.notifledger.app.testing.arbCurrency
import java.math.BigDecimal
import java.time.LocalDate

/**
 * Properties of the statistics screen.
 *
 * Everything it shows is a view of the same postings: the category totals, the
 * period totals and the transaction count must therefore agree with a plain
 * sum over the journal and with each other. The window's `today` is always
 * passed in, so nothing here depends on the day the suite runs.
 */
class StatisticsPropertyTest {

    private val today = LocalDate.of(2026, 10, 18)

    /** Dates on both sides of the window, so the in-range and out-of-range branches both run. */
    private val arbStatsDate: Arb<String> = Arb.int(-40, 40).map { today.plusDays(it.toLong()).toString() }

    /** The window widths that pick each bucket size: days, ISO weeks, months. */
    private val arbDays: Arb<Int> = Arb.of(1, 7, 30, 31, 32, 60, 90, 180, 181, 365)

    @Test
    fun `category totals match an independent sum over expense postings`() {
        runBlocking {
            checkAll(arbAnyEntries, arbDays, arbCurrency) { entries, days, currency ->
                assertCategoryTotalsMatch(entries, days, currency)

                Statistics.spendingByCategory(entries, emptySet(), days, today, currency)
                    .zipWithNext()
                    .forEach { (bigger, smaller) ->
                        assertTrue("not in descending order: $bigger before $smaller", bigger.total >= smaller.total)
                    }
            }
        }
    }

    @Test
    fun `the category and period views add up to the same total`() {
        runBlocking {
            checkAll(arbSpendEntries, arbDays, arbCurrency) { entries, days, currency ->
                // The list drops non-positive categories while a period total is net, so the two
                // sums only agree while spend is non-negative; a refund would explain the gap.
                val byCategory = Statistics.spendingByCategory(entries, emptySet(), days, today, currency)
                    .fold(BigDecimal.ZERO) { sum, total -> sum + total.total }
                val byPeriod = Statistics.spendingByPeriod(entries, emptySet(), days, today, currency)
                    .fold(BigDecimal.ZERO) { sum, total -> sum + total.total }

                assertEquals("category and period sums differ", 0, byCategory.compareTo(byPeriod))
            }
        }
    }

    @Test
    fun `a currency matches only its own exact spelling`() {
        runBlocking {
            checkAll(arbNearMissEntries, arbDays) { entries, days ->
                for (currency in nearMissCurrencies + "NOK") {
                    assertCategoryTotalsMatch(entries, days, currency)
                }
            }
        }
    }

    @Test
    fun `entries outside the window never contribute`() {
        runBlocking {
            checkAll(arbAnyEntries, arbDays, arbCurrency) { entries, days, currency ->
                val inWindow = entries.filter { isInWindow(it.date, days) }
                assertEquals(
                    "dropping the out-of-window entries changed the totals",
                    Statistics.spendingByCategory(inWindow, emptySet(), days, today, currency),
                    Statistics.spendingByCategory(entries, emptySet(), days, today, currency),
                )
            }
        }
    }

    @Test
    fun `transactionCount counts exactly the entries inside the window`() {
        runBlocking {
            checkAll(arbAnyEntries, arbDays) { entries, days ->
                val expected = entries.count { isInWindow(it.date, days) }
                val actual = Statistics.transactionCount(entries, emptySet(), days, today)

                assertEquals(expected, actual)
                assertTrue("count exceeds the journal", actual <= entries.size)
            }
        }
    }

    /** Asserts the screen agrees with the reference category by category, for one currency. */
    private fun assertCategoryTotalsMatch(entries: List<JournalEntry>, days: Int, currency: String) {
        val expected = referenceTotals(entries, days, currency).filterValues { it > BigDecimal.ZERO }
        val actual = Statistics.spendingByCategory(entries, emptySet(), days, today, currency)

        assertEquals("categories for currency \"$currency\"", expected.keys, actual.map { it.label }.toSet())
        actual.forEach { total ->
            assertEquals("total for ${total.label}", 0, expected.getValue(total.label).compareTo(total.total))
        }
    }

    /** An independent walk over the expense postings in the window, grouped by first account segment. */
    private fun referenceTotals(entries: List<JournalEntry>, days: Int, currency: String): Map<String, BigDecimal> {
        val totals = mutableMapOf<String, BigDecimal>()
        entries.filter { isInWindow(it.date, days) }.forEach { entry ->
            entry.postings.forEach { posting ->
                if (isExpense(posting.account) && posting.currency == currency && posting.amount.isNotBlank()) {
                    val category = posting.account.removePrefix("expenses:").substringBefore(":")
                    totals[category] = (totals[category] ?: BigDecimal.ZERO) + BigDecimal(posting.amount)
                }
            }
        }
        return totals
    }

    private fun isInWindow(date: String, days: Int): Boolean {
        val cutoff = today.minusDays(days - 1L)
        val parsed = LocalDate.parse(date)
        return !parsed.isBefore(cutoff) && !parsed.isAfter(today)
    }

    private fun isExpense(account: String): Boolean =
        account == "expenses" || account.startsWith("expenses:")

    // Blank first postings (auto-balanced), zeros and refunds all have to be summed correctly.
    private val arbStatsAmount: Arb<String> =
        Arb.bind(arbCanonicalAmount, Arb.boolean(), Arb.int(0, 5)) { amount, isNegative, variant ->
            when {
                variant == 0 -> ""
                variant == 1 -> "0.00"
                isNegative -> "-$amount"
                else -> amount
            }
        }

    /** Non-negative spend, the only case where the two views total the same (see the sum property). */
    private val arbSpendAmount: Arb<String> =
        Arb.bind(arbCanonicalAmount, Arb.int(0, 4)) { amount, variant ->
            if (variant == 0) "" else amount
        }

    private fun entryGenerator(amount: Arb<String>, currencies: Arb<String>): Arb<JournalEntry> =
        Arb.bind(
            arbStatsDate,
            Arb.list(Arb.bind(Arb.of(*accounts.toTypedArray()), amount, currencies, ::Posting), 1..4),
        ) { date, postings ->
            JournalEntry(date = date, payee = "Test", postings = postings, lineOffset = 0)
        }

    private val accounts = listOf(
        "expenses",
        "expenses:groceries",
        "expenses:groceries:snacks",
        "expenses:transport",
        "assets:bank:checking",
        "liabilities:card",
    )

    /** Spellings that must not be read as "NOK": the currency filter is exact. */
    private val nearMissCurrencies = listOf("", "nok", "NOK ", " NOK", "Nok", "NOKX")

    private val arbAnyEntries: Arb<List<JournalEntry>> =
        Arb.list(entryGenerator(arbStatsAmount, arbCurrency), 0..8)

    private val arbSpendEntries: Arb<List<JournalEntry>> =
        Arb.list(entryGenerator(arbSpendAmount, arbCurrency), 0..8)

    private val arbNearMissEntries: Arb<List<JournalEntry>> =
        Arb.list(entryGenerator(arbSpendAmount, Arb.of(*nearMissCurrencies.toTypedArray())), 0..8)
}
