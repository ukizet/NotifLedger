package org.notifledger.app.settings

object SettingsCodecs {

    fun decodeSources(raw: String): List<String> =
        if (raw.isBlank()) emptyList() else raw.split(",").map { it.trim() }.filter { it.isNotEmpty() }

    fun encodeSources(sources: List<String>): String = sources.joinToString(",")

    fun normalizeFilterLimit(limit: Int): Int = limit.coerceAtLeast(1)

    fun normalizeUndoBufferSize(size: Int): Int = size.coerceIn(1, MAX_UNDO_BUFFER_SIZE)

    /** A deep history is a lot of journal text held in memory, hence the ceiling. */
    const val MAX_UNDO_BUFFER_SIZE = 50

    /**
     * One `account<TAB>iconId` line per entry; a blank icon marks a category
     * the user added but has not given an icon yet. A tab cannot appear in an
     * hledger account name, so neither side needs escaping.
     */
    fun encodeCategoryIcons(icons: Map<String, String>): String =
        icons.entries
            .sortedBy { it.key }
            .joinToString("\n") { "${it.key}\t${it.value}" }

    /** Skips blank and tab-less lines; a repeated account keeps the last icon. */
    fun decodeCategoryIcons(raw: String): Map<String, String> =
        raw.lineSequence()
            .mapNotNull { line ->
                val account = line.substringBefore('\t', missingDelimiterValue = "")
                if (account.isBlank()) null
                else account to line.substringAfter('\t', missingDelimiterValue = "")
            }
            .toMap()
}
