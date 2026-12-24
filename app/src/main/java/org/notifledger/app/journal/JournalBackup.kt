package org.notifledger.app.journal

import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

internal object JournalBackup {

    private const val PREFIX = "journal_backup_"
    private const val SUFFIX = ".txt"
    private val fixedWidthTimestampFormat = DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss_SSS")
    private val generatedNamePattern = Regex("""$PREFIX\d{8}_\d{6}_\d{3}\.txt""")

    fun fileName(timestamp: LocalDateTime): String =
        "$PREFIX${timestamp.format(fixedWidthTimestampFormat)}$SUFFIX"

    fun namesToDelete(names: List<String>, keep: Int): List<String> =
        names.filter { generatedNamePattern.matches(it) }.sorted().dropLast(keep)
}
