package org.notifledger.app.journal

import io.kotest.property.Arb
import io.kotest.property.arbitrary.boolean
import io.kotest.property.arbitrary.filter
import io.kotest.property.arbitrary.string
import io.kotest.property.checkAll
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.notifledger.app.model.Posting
import org.notifledger.app.model.Transaction
import org.notifledger.app.testing.arbCanonicalAmount
import org.notifledger.app.testing.arbPosting
import org.notifledger.app.testing.arbTransaction
import org.notifledger.app.testing.arbTransactions
import org.notifledger.app.testing.journalContentOf
import java.math.BigDecimal

/**
 * Properties of the pure journal text formatter.
 *
 * The round trip format -> readAll is the contract the rest of the app leans
 * on: whatever the writer emits, the reader has to give back. The other
 * properties cover the two mutations that rewrite existing text (replace,
 * delete) and hledger's amount syntax.
 */
class JournalWriterPropertyTest {

    @Test
    fun `a formatted transaction parses back unchanged`() {
        runBlocking {
            checkAll(arbTransaction) { tx ->
                val entries = JournalWriter.readAll(JournalWriter.format(tx))
                assertEquals(1, entries.size)
                val entry = entries.single()
                assertEquals(tx.date, entry.date)
                assertEquals(tx.payee.trim(), entry.payee)
                assertEquals(tx.postings, entry.postings)
            }
        }
    }

    @Test
    fun `formatting is deterministic`() {
        runBlocking {
            checkAll(arbTransaction) { tx ->
                assertEquals(JournalWriter.format(tx), JournalWriter.format(tx))
            }
        }
    }

    @Test
    fun `every posting line separates the account from the amount by at least two spaces`() {
        runBlocking {
            checkAll(arbTransaction) { tx ->
                JournalWriter.format(tx).lines().drop(1).forEach { line ->
                    val parts = line.trim().split(Regex("\\s{2,}|\\t"))
                    assertEquals("bad posting split: \"$line\"", 2, parts.size)
                }
            }
        }
    }

    @Test
    fun `a single blank amount balances the transaction to zero`() {
        runBlocking {
            checkAll(arbPosting, arbPosting) { first, second ->
                val tx = Transaction(
                    date = "2026-01-01",
                    payee = "Test",
                    postings = listOf(first, second, Posting("expenses:unknown", "", "NOK")),
                )
                val parsed = JournalWriter.readAll(JournalWriter.format(tx)).single()
                assertTrue("blank amount was not resolved", parsed.postings[2].amount.isNotBlank())
                assertEquals(first.amount, parsed.postings[0].amount)
                assertEquals(second.amount, parsed.postings[1].amount)
                val total = parsed.postings.sumOf { it.amount.toBigDecimal() }
                assertEquals("amounts do not balance: $total", 0, total.compareTo(BigDecimal.ZERO))
            }
        }
    }

    @Test
    fun `two blank amounts both become zero instead of balancing`() {
        runBlocking {
            checkAll(arbPosting) { posting ->
                val tx = Transaction(
                    date = "2026-01-01",
                    payee = "Best effort",
                    postings = listOf(
                        posting,
                        Posting("expenses:unknown", "", "NOK"),
                        Posting("expenses:unknown", "", "NOK"),
                    ),
                )
                val parsed = JournalWriter.readAll(JournalWriter.format(tx)).single()
                assertEquals(posting.amount, parsed.postings[0].amount)
                assertEquals("0.00", parsed.postings[1].amount)
                assertEquals("0.00", parsed.postings[2].amount)
            }
        }
    }

    @Test
    fun `appending adds exactly one entry and leaves the earlier ones untouched`() {
        runBlocking {
            checkAll(arbTransactions, arbTransaction) { existing, added ->
                val content = journalContentOf(existing)
                val before = JournalWriter.readAll(content)
                val after = JournalWriter.readAll(JournalWriter.appendToContentRaw(content, added))
                assertEquals(before.size + 1, after.size)
                assertEquals(before, after.take(before.size))
                assertEquals(added.date, after.last().date)
                assertEquals(added.payee, after.last().payee)
            }
        }
    }

    @Test
    fun `deleting an entry removes exactly that entry`() {
        runBlocking {
            checkAll(arbTransactions.filter { it.isNotEmpty() }) { transactions ->
                val content = journalContentOf(transactions)
                val entries = JournalWriter.readAll(content)
                entries.forEachIndexed { index, entry ->
                    val after = JournalWriter.readAll(
                        JournalWriter.deleteFromContent(content, entry.lineOffset).content,
                    )
                    val expected = entries.filterIndexed { i, _ -> i != index }.map { it.copy(lineOffset = 0) }
                    assertEquals(expected, after.map { it.copy(lineOffset = 0) })
                }
            }
        }
    }

    @Test
    fun `replacing an entry with its own parsed value leaves the journal unchanged`() {
        runBlocking {
            checkAll(arbTransactions) { transactions ->
                val content = journalContentOf(transactions)
                val entries = JournalWriter.readAll(content)
                entries.forEach { entry ->
                    val rewritten = Transaction(
                        date = entry.date,
                        payee = entry.payee,
                        postings = entry.postings,
                        note = entry.note,
                    )
                    val after = JournalWriter.readAll(
                        JournalWriter.replaceInContent(content, entry.lineOffset, rewritten).content,
                    )
                    assertEquals(
                        entries.map { it.copy(lineOffset = 0) },
                        after.map { it.copy(lineOffset = 0) },
                    )
                }
            }
        }
    }

    @Test
    fun `a canonical amount normalizes to itself, with either sign`() {
        runBlocking {
            checkAll(arbCanonicalAmount, Arb.boolean()) { amount, isNegative ->
                val text = if (isNegative) "-$amount" else amount
                assertEquals(text, JournalWriter.normalizeAmount(text))
            }
        }
    }

    @Test
    fun `a comma decimal mark reads the same as a dot`() {
        runBlocking {
            checkAll(arbCanonicalAmount) { amount ->
                assertEquals(amount, JournalWriter.normalizeAmount(amount.replace('.', ',')))
            }
        }
    }

    @Test
    fun `normalizeAmount either rejects the text or returns a number`() {
        runBlocking {
            checkAll(Arb.string(0, 15)) { text ->
                val normalized = JournalWriter.normalizeAmount(text)
                if (normalized != null) {
                    assertTrue("not a number: \"$normalized\"", normalized.toDoubleOrNull() != null)
                }
            }
        }
    }
}
