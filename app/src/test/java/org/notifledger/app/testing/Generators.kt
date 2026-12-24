package org.notifledger.app.testing

import io.kotest.property.Arb
import io.kotest.property.arbitrary.bind
import io.kotest.property.arbitrary.int
import io.kotest.property.arbitrary.list
import io.kotest.property.arbitrary.map
import io.kotest.property.arbitrary.of
import org.notifledger.app.journal.JournalEntry
import org.notifledger.app.journal.JournalWriter
import org.notifledger.app.model.Posting
import org.notifledger.app.model.Transaction
import java.time.LocalDate


val arbAccount: Arb<String> = Arb.of(
    "expenses:groceries",
    "expenses:transport",
    "expenses:unknown",
    "assets:bank:checking",
    "assets:cash",
    "liabilities:card",
)

val arbCurrency: Arb<String> = Arb.of("", "NOK", "USD", "EUR")

val arbPayee: Arb<String> = Arb.of(
    "Rema 1000",
    "Kiwi",
    "Vinmonopolet",
    "Ruter",
    "Spotify",
    "Coop Extra",
)

val arbCanonicalAmount: Arb<String> =
    Arb.bind(Arb.int(0, 999_999), Arb.int(0, 99)) { whole, cents ->
        whole.toString() + "." + cents.toString().padStart(2, '0')
    }

val arbPosting: Arb<Posting> = Arb.bind(arbAccount, arbCanonicalAmount, arbCurrency, ::Posting)

val arbPostings: Arb<List<Posting>> = Arb.list(arbPosting, 2..4)

val arbDate: Arb<String> = Arb.int(0, 10_000).map { LocalDate.of(2000, 1, 1).plusDays(it.toLong()).toString() }

val arbTransaction: Arb<Transaction> =
    Arb.bind(arbDate, arbPayee, arbPostings) { date, payee, postings ->
        Transaction(date = date, payee = payee, postings = postings)
    }

val arbTransactions: Arb<List<Transaction>> = Arb.list(arbTransaction, 0..6)

val arbJournalEntry: Arb<JournalEntry> =
    Arb.bind(arbDate, arbPayee, arbPostings) { date, payee, postings ->
        JournalEntry(date = date, payee = payee, postings = postings, lineOffset = 0)
    }

val arbJournalEntries: Arb<List<JournalEntry>> = Arb.list(arbJournalEntry, 0..12)

fun List<JournalEntry>.numbered(): List<JournalEntry> =
    mapIndexed { index, entry -> entry.copy(lineOffset = index) }

fun journalContentOf(transactions: List<Transaction>): String =
    transactions.fold("") { content, tx -> JournalWriter.appendToContentRaw(content, tx) }

private val yamlHostileFragments = listOf(
    "a:b",
    "key: value",
    "ends:",
    "# not a comment",
    "C#",
    "it's",
    "'quoted'",
    "say \"hi\"",
    "line\nbreak",
    "a  b",
    " leading",
    "trailing ",
    "- dash",
    "[list]",
    "{map}",
    "&anchor",
    "*alias",
    "!tag",
    "|pipe",
    ">folded",
    "%tag",
    "@at",
    "`tick",
    "?query",
    "back\\slash",
    "café",
    "æøå",
    "日本語",
    "100%",
    "http://example.com/a?b=c#d",
)

val arbYamlHostileText: Arb<String> =
    Arb.list(Arb.of(*yamlHostileFragments.toTypedArray()), 1..3).map { it.joinToString("") }
