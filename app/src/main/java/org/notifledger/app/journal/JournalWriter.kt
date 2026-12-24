package org.notifledger.app.journal

import org.notifledger.app.model.Posting
import org.notifledger.app.model.Transaction

object JournalWriter {

    private const val ACCOUNT_COLUMN_WIDTH = 35
    private const val MIN_ACCOUNT_AMOUNT_GAP = 2

    private val dateLineRegex = Regex("^(\\d{4}-\\d{2}-\\d{2})(\\s.*)?$")
    private val postingLineRegex = Regex("^(?:\\s{4,}.*|\\t+.*|\\s+[a-z].*)$")
    private val postingSplitRegex = Regex("\\s{2,}|\\t")
    private val postingAmountRegex = Regex("^(-?)([\\d.,]+)(?:\\s*([a-zA-Z]+))?$")
    private val plainAmountRegex = Regex("^-?\\d+(?:\\.\\d+)?$")
    private val entryStartDateRegex = Regex("^\\d{4}-\\d{2}-\\d{2}(\\s|$)")

    fun format(tx: Transaction): String {
        val postings = resolveAmounts(tx.postings)
        val dateLine = formatDateLine(tx)
        val postingLines = postings.joinToString("\n") { formatPostingLine(it) }
        return "$dateLine\n$postingLines"
    }

    private fun resolveAmounts(postings: List<Posting>): List<Posting> {
        val normalized = postings.map { posting ->
            posting.copy(amount = normalizeAmount(posting.amount) ?: posting.amount.trim())
        }
        val blankAmountCount = normalized.count { it.amount.isBlank() }
        return when {
            blankAmountCount == 1 -> balanceBlankAmount(normalized)
            blankAmountCount >= 2 -> replaceBlankAmountsWithZero(normalized)
            else -> normalized
        }
    }

    private fun balanceBlankAmount(postings: List<Posting>): List<Posting> {
        val nonBlankTotal = postings
            .filter { it.amount.isNotBlank() }
            .sumOf { it.amount.toDoubleOrNull() ?: 0.0 }
        val balanceAmount = String.format(java.util.Locale.ROOT, "%.2f", -nonBlankTotal)
        return postings.map { posting ->
            if (posting.amount.isBlank()) posting.copy(amount = balanceAmount) else posting
        }
    }

    private fun replaceBlankAmountsWithZero(postings: List<Posting>): List<Posting> =
        postings.map { posting ->
            if (posting.amount.isBlank()) posting.copy(amount = "0.00") else posting
        }

    private fun formatDateLine(tx: Transaction): String = buildString {
        append(tx.date)
        if (tx.payee.isNotBlank()) {
            append(" ")
            append(tx.payee)
        }
        if (tx.note.isNotBlank()) {
            append("  ; ")
            append(tx.note)
        }
    }

    private fun formatPostingLine(posting: Posting): String {
        val amountPart = if (posting.amount.isNotBlank()) "${posting.amount} ${posting.currency}" else ""
        return "    ${posting.account}${accountAmountGap(posting.account)}$amountPart"
    }

    fun normalizeAmount(amount: String): String? =
        amount.trim().replace(',', '.').takeIf { plainAmountRegex.matches(it) }

    fun appendToContentRaw(existingContent: String, tx: Transaction): String =
        existingContent.trimEnd() + "\n\n" + format(tx) + "\n"

    fun appendToContent(existingContent: String, tx: Transaction): JournalWriteResult {
        val content = appendToContentRaw(existingContent, tx)
        return JournalWriteResult(content, readAll(content))
    }

    fun replaceInContent(content: String, lineOffset: Int, tx: Transaction): JournalWriteResult {
        val lines = content.lines().toMutableList()
        val oldLineCount = countEntryLines(lines, lineOffset)
        removeLines(lines, lineOffset, oldLineCount)
        val newEntry = format(tx)
        lines.addAll(lineOffset, newEntry.lines())
        ensureBlankLineAfter(lines, lineOffset + newEntry.lines().size)

        val newContent = lines.joinToString("\n")
        return JournalWriteResult(newContent, readAll(newContent))
    }

    private fun removeLines(lines: MutableList<String>, startIndex: Int, count: Int) {
        repeat(count) { if (startIndex < lines.size) lines.removeAt(startIndex) }
    }

    private fun ensureBlankLineAfter(lines: MutableList<String>, index: Int) {
        if (index < lines.size && lines[index].isNotBlank()) lines.add(index, "")
    }

    fun replaceManyInContent(content: String, updates: Map<Int, Transaction>): JournalWriteResult {
        if (updates.isEmpty()) return JournalWriteResult(content, readAll(content))
        var result = JournalWriteResult(content, readAll(content))
        for (offset in updates.keys.sortedDescending()) {
            result = replaceInContent(result.content, offset, updates.getValue(offset))
        }
        return result
    }

    fun readAll(content: String): List<JournalEntry> {
        if (content.isBlank()) return emptyList()
        val lines = content.lines()
        val entries = mutableListOf<JournalEntry>()

        var i = 0
        while (i < lines.size) {
            val entry = parseEntry(lines, i)
            if (entry != null) {
                entries.add(entry.toJournalEntry())
                i = entry.nextLineIndex
            } else {
                i++
            }
        }
        return entries
    }

    private fun parseEntry(lines: List<String>, startIndex: Int): ParsedEntry? {
        val line = lines[startIndex].trim()
        val dateMatch = dateLineRegex.find(line) ?: return null
        val date = dateMatch.groupValues[1]
        val payeeRaw = dateMatch.groupValues[2].substringBefore("  ;").trim()
        val note = dateMatch.groupValues[2].substringAfter("  ;", "").trim()

        val (postingLines, nextIndex) = collectPostingLines(lines, startIndex + 1)
        val postings = postingLines.mapNotNull { parsePosting(it) }

        return ParsedEntry(
            date = date,
            payee = payeeRaw.ifBlank { postings.firstOrNull()?.account ?: "" },
            postings = postings,
            lineOffset = startIndex,
            nextLineIndex = nextIndex,
            note = note,
        )
    }

    private fun collectPostingLines(lines: List<String>, startIndex: Int): Pair<List<String>, Int> {
        val postingLines = mutableListOf<String>()
        var j = startIndex
        while (j < lines.size) {
            val next = lines[j]
            if (next.isBlank()) { j++; break }
            if (next.matches(postingLineRegex)) {
                postingLines.add(next.trim())
                j++
            } else {
                break
            }
        }
        return Pair(postingLines, j)
    }

    private data class ParsedEntry(
        val date: String,
        val payee: String,
        val postings: List<Posting>,
        val lineOffset: Int,
        val nextLineIndex: Int,
        val note: String,
    ) {
        fun toJournalEntry() = JournalEntry(date, payee, postings, lineOffset, note)
    }

    private fun parsePosting(line: String): Posting? {
        val parts = line.split(postingSplitRegex).filter { it.isNotBlank() }
        if (parts.isEmpty()) return null
        val account = parts[0].trim()
        val parsedAmount = parts.getOrNull(1)?.let { parsePostingAmount(it.trim()) }
        return Posting(
            account = account,
            amount = parsedAmount?.first.orEmpty(),
            currency = parsedAmount?.second.orEmpty(),
        )
    }

    private fun parsePostingAmount(amountStr: String): Pair<String, String>? {
        val match = postingAmountRegex.find(amountStr) ?: return null
        val neg = if (match.groupValues[1] == "-") "-" else ""
        val num = canonicalNumber(match.groupValues[2])
        if (num.isEmpty()) return null
        return Pair(neg + num, match.groupValues[3])
    }

    private fun canonicalNumber(raw: String): String {
        val digits = raw.filter { it.isDigit() }
        val decimalMark = raw.indexOfLast { it == '.' || it == ',' }
        if (decimalMark < 0) return raw
        val fractionLength = raw.substring(decimalMark + 1).count { it.isDigit() }
        if (fractionLength == 0) return digits
        return digits.dropLast(fractionLength) + "." + digits.takeLast(fractionLength)
    }

    fun countEntryLines(lines: List<String>, startOffset: Int): Int {
        var count = 1
        for (k in (startOffset + 1) until lines.size) {
            val line = lines[k]
            if (line.isBlank()) { break }
            if (entryStartDateRegex.containsMatchIn(line)) break
            count++
        }
        return count
    }

    fun deleteFromContent(content: String, lineOffset: Int): JournalWriteResult {
        val lines = content.lines().toMutableList()
        removeLines(lines, lineOffset, countEntryLines(lines, lineOffset))
        removeBlankLineAt(lines, lineOffset)
        removeBlankLineAt(lines, lineOffset - 1)
        val newContent = lines.joinToString("\n")
        return JournalWriteResult(newContent, readAll(newContent))
    }

    private fun removeBlankLineAt(lines: MutableList<String>, index: Int) {
        if (index in lines.indices && lines[index].isBlank()) lines.removeAt(index)
    }

    private fun accountAmountGap(account: String): String {
        val spaces = (ACCOUNT_COLUMN_WIDTH - account.length).coerceAtLeast(MIN_ACCOUNT_AMOUNT_GAP)
        return " ".repeat(spaces)
    }
}

data class JournalEntry(
    val date: String,
    val payee: String,
    val postings: List<Posting>,
    val lineOffset: Int,
    val note: String = "",
)

data class JournalWriteResult(
    val content: String,
    val entries: List<JournalEntry>,
)
