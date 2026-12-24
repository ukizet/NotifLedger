package org.notifledger.app.parser

import org.notifledger.app.model.Posting
import org.notifledger.app.model.Source
import org.notifledger.app.model.Transaction
import java.time.LocalDate

object ParserEngine {

    fun parse(
        title: String,
        text: String,
        expenseAccount: String,
        moneyAccount: String,
        currency: String = "",
    ): Transaction? {
        val amount = findAmount(text) ?: findAmount(title) ?: return null

        return Transaction(
            date = LocalDate.now().toString(),
            payee = title,
            postings = listOf(
                Posting(account = expenseAccount, amount = amount, currency = currency),
                Posting(account = moneyAccount, amount = "", currency = currency),
            ),
            source = Source.Notification,
        )
    }

    private fun findAmount(text: String): String? {
        val allCandidates = numberRunPattern.findAll(text).flatMap { candidatesForMatch(text, it) }.toList()
        return allCandidates.firstOrNull { it.isNextToCurrency }?.amount
            ?: allCandidates.firstOrNull()?.amount
    }

    private data class Candidate(val amount: String, val isNextToCurrency: Boolean)

    private data class NumberGroup(val text: String, val start: Int, val end: Int)

    private fun candidatesForMatch(text: String, match: MatchResult): List<Candidate> {
        if (isPrecededByMask(text, match)) return candidatesAfterCardMask(text, match)
        val numbers = numberGroups(match).filter { stripLeadingDate(it.text) != null }
        if (numbers.isEmpty()) return emptyList()
        if (isThousandsGrouping(numbers.map { it.text })) return listOfNotNull(joinNumberGroups(text, numbers))
        return numbers.mapNotNull { group -> candidate(text, group.text, group.start, group.end) }
    }

    private fun numberGroups(match: MatchResult): List<NumberGroup> =
        numberGroupPattern.findAll(match.value).map { group ->
            NumberGroup(
                text = group.value,
                start = match.range.first + group.range.first,
                end = match.range.first + group.range.last,
            )
        }.toList()

    private fun joinNumberGroups(text: String, numbers: List<NumberGroup>): Candidate? =
        candidate(
            text,
            numbers.joinToString(" ") { it.text },
            numbers.first().start,
            numbers.last().end,
        )

    private fun isThousandsGrouping(groups: List<String>): Boolean {
        val blocks = groups.dropLast(1)
        if (blocks.isEmpty()) return false
        return blocks.withIndex().all { (index, block) -> isThousandsBlock(index, block) }
    }

    private fun isThousandsBlock(index: Int, block: String): Boolean =
        block.all { it.isDigit() } &&
            (if (index == 0) block.length <= 3 else block.length == 3)

    private fun candidatesAfterCardMask(text: String, match: MatchResult): List<Candidate> {
        val remainder = match.value.trim()
            .replaceFirst(maskPrefixPattern, "")
            .trimStart(' ', ',', '.')
        val leftover = numberGroupPattern.findAll(remainder).map { it.value }.toList()
        if (leftover.isEmpty()) return emptyList()
        if (leftover.size > 1 && !isThousandsGrouping(leftover)) return emptyList()
        val amount = leftover.joinToString(" ")
        val hasDecimalMark = amount.contains(',') || amount.contains('.')
        if (!hasDecimalMark && !isNextToCurrency(text, match.range.first, match.range.last)) return emptyList()
        return listOfNotNull(candidate(text, amount, match.range.first, match.range.last))
    }

    private fun candidate(text: String, raw: String, start: Int, end: Int): Candidate? {
        val run = stripLeadingDate(raw) ?: return null
        val amount = parseSingleAmount(run) ?: return null
        return Candidate(amount, isNextToCurrency(text, start, end))
    }

    private fun isPrecededByMask(text: String, match: MatchResult): Boolean =
        match.range.first > 0 && text[match.range.first - 1] == '*'

    private fun stripLeadingDate(run: String): String? {
        val withoutDate = run.replaceFirst(datePrefixPattern, "")
        if (withoutDate == run) return run
        return withoutDate.trim().ifEmpty { null }
    }

    private fun parseSingleAmount(matched: String): String? {
        val cleaned = matched.filterNot { it.isWhitespace() }.trimEnd('.', ',')
        if (cleaned.isEmpty()) return null
        val decimalMark = cleaned.indexOfLast { it == '.' || it == ',' }
        if (decimalMark < 0) return cleaned.takeIf { it.all { char -> char.isDigit() } }
        if (cleaned.count { it == cleaned[decimalMark] } > 1) return null
        val integerPart = cleaned.substring(0, decimalMark)
        if (!hasValidIntegerGrouping(integerPart)) return null
        val digits = cleaned.filter { it.isDigit() }
        val fractionLength = cleaned.length - decimalMark - 1
        if (fractionLength == 0) return digits
        return (digits.dropLast(fractionLength) + "." + digits.takeLast(fractionLength))
            .takeIf { it.toDoubleOrNull() != null }
    }

    private fun hasValidIntegerGrouping(integerPart: String): Boolean {
        val blocks = integerPart.split('.', ',')
        if (blocks.size == 1) return blocks[0].isNotEmpty() && blocks[0].all { it.isDigit() }
        return blocks.withIndex().all { (index, block) ->
            block.all { it.isDigit() } &&
                (if (index == 0) block.length in 1..3 else block.length == 3)
        }
    }

    private fun isNextToCurrency(text: String, start: Int, end: Int): Boolean {
        val after = text.substring(end + 1).trimStart()
        val before = text.substring(0, start).trimEnd()
        return hasCurrencyAfter(after) || hasCurrencyBefore(before)
    }

    private fun hasCurrencyAfter(text: String): Boolean {
        if (text.startsWith("kr", ignoreCase = true)) return true
        if (currencySymbols.any { text.startsWith(it) }) return true
        return hasWholeCurrencyCodeAfter(text)
    }

    private fun hasCurrencyBefore(text: String): Boolean {
        if (text.endsWith("kr", ignoreCase = true)) return true
        if (currencySymbols.any { text.endsWith(it) }) return true
        return hasWholeCurrencyCodeBefore(text)
    }

    private fun hasWholeCurrencyCodeAfter(text: String): Boolean {
        val code = text.take(3).uppercase()
        if (code !in currencyCodes) return false
        return text.length == 3 || !text[3].isLetter()
    }

    private fun hasWholeCurrencyCodeBefore(text: String): Boolean {
        val code = text.takeLast(3).uppercase()
        if (code !in currencyCodes) return false
        return text.length == 3 || !text[text.length - 4].isLetter()
    }

    private val numberRunPattern = Regex("""\d[\d\s.,]*""")
    private val numberGroupPattern = Regex("""\S+""")
    private val maskPrefixPattern = Regex("""^\d{4,}""")
    private val datePrefixPattern = Regex("""^\d{1,2}[./-]\d{1,2}[./-]\d{2,4}\s*""")
    private val currencyCodes = setOf("NOK", "USD", "EUR", "GBP", "SEK", "DKK")
    private val currencySymbols = listOf("€", "$", "£")
}
