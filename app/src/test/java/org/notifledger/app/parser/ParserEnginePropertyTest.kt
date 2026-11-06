package org.notifledger.app.parser

import io.kotest.property.Arb
import io.kotest.property.arbitrary.int
import io.kotest.property.arbitrary.long
import io.kotest.property.arbitrary.string
import io.kotest.property.checkAll
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

/**
 * Properties of the generic amount heuristic.
 *
 * The example-based ParserEngineTest pins individual notification wordings;
 * these properties pin the rules that must hold for every wording — a
 * currency-adjacent number is recovered exactly, grouping never changes the
 * value, a card mask is never the amount, and the parser is total.
 */
class ParserEnginePropertyTest {

    private val expenseAccount = "expenses:unknown"
    private val moneyAccount = "assets:bank:checking"

    private fun amountIn(title: String, text: String): String? =
        ParserEngine.parse(title, text, expenseAccount, moneyAccount)?.postings?.first()?.amount

    @Test
    fun `a plain integer amount next to kr is recovered exactly`() {
        runBlocking {
            checkAll(Arb.long(0, 9_999_999)) { amount ->
                assertEquals(amount.toString(), amountIn("Rema 1000", "Betalt $amount kr"))
            }
        }
    }

    @Test
    fun `a norwegian decimal amount keeps every digit`() {
        runBlocking {
            checkAll(Arb.int(0, 999_999), Arb.int(1, 99)) { whole, fraction ->
                assertEquals("$whole.$fraction", amountIn("Kiwi", "Betalt $whole,$fraction kr"))
            }
        }
    }

    @Test
    fun `dot-grouped, space-grouped and plain spellings are the same amount`() {
        runBlocking {
            checkAll(Arb.int(1, 999), Arb.int(0, 999), Arb.int(0, 99)) { thousands, units, cents ->
                val tail = units.toString().padStart(3, '0') + "," + cents.toString().padStart(2, '0')
                val expected = "$thousands$tail".replace(',', '.')
                assertEquals(expected, amountIn("Test", "$thousands.$tail kr"))
                assertEquals(expected, amountIn("Test", "$thousands $tail kr"))
            }
        }
    }

    @Test
    fun `a card mask in front of the amount is never the amount`() {
        runBlocking {
            checkAll(Arb.int(1000, 999_999), Arb.int(1, 99_999)) { mask, amount ->
                assertEquals("$amount.00", amountIn("Vipps", "*$mask $amount,00 kr"))
            }
        }
    }

    @Test
    fun `the number next to the currency marker wins over an earlier number`() {
        runBlocking {
            checkAll(Arb.int(1, 9_999), Arb.int(1, 9_999)) { first, second ->
                assertEquals(second.toString(), amountIn("Kort", "$first varer og $second kr"))
            }
        }
    }

    @Test
    fun `a number that only exists in the title is used`() {
        runBlocking {
            checkAll(Arb.int(1, 99_999)) { amount ->
                assertEquals("$amount.00", amountIn("Overfort $amount,00", "Ingen tall her"))
            }
        }
    }

    @Test
    fun `arbitrary text never throws and never yields an unreadable amount`() {
        runBlocking {
            checkAll(Arb.string(0, 80), Arb.string(0, 80)) { title, text ->
                val parsed = ParserEngine.parse(title, text, expenseAccount, moneyAccount)
                if (parsed != null) {
                    val amount = parsed.postings.first().amount
                    assertNotNull("not a number: \"$amount\"", amount.toDoubleOrNull())
                    assertTrue("blank amount", amount.isNotBlank())
                    assertTrue("whitespace in \"$amount\"", amount.none { it.isWhitespace() })
                }
            }
        }
    }

    @Test
    fun `a parsed transaction always has the documented shape`() {
        runBlocking {
            checkAll(Arb.string(0, 40), Arb.string(0, 40)) { title, text ->
                val parsed = ParserEngine.parse(title, text, expenseAccount, moneyAccount, "NOK")
                    ?: return@checkAll
                assertEquals(title, parsed.payee)
                assertEquals(LocalDate.now().toString(), parsed.date)
                assertEquals(2, parsed.postings.size)
                assertEquals(expenseAccount, parsed.postings[0].account)
                assertEquals(moneyAccount, parsed.postings[1].account)
                assertEquals("", parsed.postings[1].amount)
                assertTrue(parsed.postings.all { it.currency == "NOK" })
            }
        }
    }

    @Test
    fun `parsing the same notification twice gives the same transaction`() {
        runBlocking {
            checkAll(Arb.string(0, 40), Arb.string(0, 40)) { title, text ->
                assertEquals(
                    ParserEngine.parse(title, text, expenseAccount, moneyAccount),
                    ParserEngine.parse(title, text, expenseAccount, moneyAccount),
                )
            }
        }
    }
}
