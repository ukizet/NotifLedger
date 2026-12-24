package org.notifledger.app.settings

object SettingsCodecs {

    fun decodeSources(raw: String): List<String> =
        if (raw.isBlank()) emptyList() else raw.split(",").map { it.trim() }.filter { it.isNotEmpty() }

    fun encodeSources(sources: List<String>): String = sources.joinToString(",")

    fun normalizeFilterLimit(limit: Int): Int = limit.coerceAtLeast(1)

    fun normalizeUndoBufferSize(size: Int): Int = size.coerceIn(1, MAX_UNDO_BUFFER_SIZE)

    const val MAX_UNDO_BUFFER_SIZE = 50

    fun encodeCategoryIcons(icons: Map<String, String>): String =
        icons.entries
            .sortedBy { it.key }
            .joinToString("\n") { "${it.key}\t${it.value}" }

    fun decodeCategoryIcons(raw: String): Map<String, String> =
        raw.lineSequence()
            .mapNotNull(::decodeCategoryIconLine)
            .toMap()

    private fun decodeCategoryIconLine(line: String): Pair<String, String>? {
        val account = line.substringBefore('\t', missingDelimiterValue = "")
        if (account.isBlank()) return null
        return account to line.substringAfter('\t', missingDelimiterValue = "")
    }
}
