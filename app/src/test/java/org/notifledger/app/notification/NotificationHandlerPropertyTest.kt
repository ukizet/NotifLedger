package org.notifledger.app.notification

import io.kotest.property.Arb
import io.kotest.property.arbitrary.bind
import io.kotest.property.arbitrary.list
import io.kotest.property.arbitrary.map
import io.kotest.property.arbitrary.of
import io.kotest.property.arbitrary.string
import io.kotest.property.checkAll
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.notifledger.app.model.CategorizationRule
import org.notifledger.app.model.Source
import org.notifledger.app.testing.arbPayee

/**
 * Properties of the notification path.
 *
 * The design invariant is "never gated, never dropped": whatever a bank sends,
 * the handler has to produce a two-posting entry, and the rule list has to stay
 * an ordered, fault-tolerant lookup rather than a source of exceptions.
 */
class NotificationHandlerPropertyTest {

    private val defaultAccount = "assets:bank:checking"
    private val defaultExpenseAccount = "expenses:unknown"

    @Test
    fun `the first rule whose text appears in the title decides the account`() {
        runBlocking {
            checkAll(arbPayee, arbLiteralRules) { title, rules ->
                val expected = rules.firstOrNull { title.contains(it.match, ignoreCase = true) }?.account
                    ?: defaultExpenseAccount

                assertEquals(expected, NotificationHandler.matchCategory(title, rules))
                assertEquals(
                    expected,
                    NotificationHandler.processNotification(title, "Betalt 184,50 kr", defaultAccount, rules = rules)
                        .postings.first().account,
                )
            }
        }
    }

    @Test
    fun `a pattern that is not a valid regex is skipped, not fatal`() {
        runBlocking {
            checkAll(Arb.string(0, 20)) { pattern ->
                val rules = listOf(
                    CategorizationRule(match = pattern, account = "expenses:broken"),
                    CategorizationRule(match = "Rema", account = "expenses:rema"),
                )

                val account = NotificationHandler.matchCategory("Rema 1000", rules)

                // Either the pattern matched, or it was skipped and the second rule won. The
                // fallback must never be reached, because that would mean a rule was dropped.
                assertTrue(
                    "unexpected $account for pattern \"$pattern\"",
                    account == "expenses:broken" || account == "expenses:rema",
                )
            }
        }
    }

    @Test
    fun `every notification becomes an entry with two postings`() {
        runBlocking {
            checkAll(Arb.string(0, 80), Arb.string(0, 80), arbLiteralRules) { title, text, rules ->
                // Non-null is in the signature: whatever the text, an entry always comes back.
                val tx = NotificationHandler.processNotification(title, text, defaultAccount, rules = rules)
                val amount = tx.postings.first().amount

                assertEquals(title, tx.payee)
                assertEquals(2, tx.postings.size)
                assertEquals(defaultAccount, tx.postings[1].account)
                assertEquals("", tx.postings[1].amount)
                assertEquals(Source.Notification, tx.source)
                assertTrue("unreadable amount \"$amount\"", amount.isBlank() || amount.toDoubleOrNull() != null)
            }
        }
    }

    @Test
    fun `capture is enabled exactly for the packages on a non-empty allowlist`() {
        runBlocking {
            checkAll(Arb.string(0, 30), Arb.list(Arb.string(0, 30), 0..5).map { it.toSet() }) { packageName, allowed ->
                assertEquals(
                    allowed.isNotEmpty() && packageName in allowed,
                    NotificationHandler.shouldProcess(packageName, allowed),
                )
            }
        }
    }

    /** Payee words, so a plain substring scan is an independent oracle for the regex match. */
    private val literalMatches = listOf("Rema", "Kiwi", "Extra", "Spotify", "Ruter", "Coop", "Vinmonopolet")

    private val arbRuleAccount: Arb<String> =
        Arb.of("expenses:groceries", "expenses:transport", "expenses:subscriptions", "expenses:food")

    private val arbLiteralRules: Arb<List<CategorizationRule>> =
        Arb.list(
            Arb.bind(Arb.of(*literalMatches.toTypedArray()), arbRuleAccount) { match, account ->
                CategorizationRule(match = match, account = account)
            },
            0..4,
        )
}
