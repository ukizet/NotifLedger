package org.notifledger.app.ui

import org.notifledger.app.journal.JournalEntry

object CategoryIcons {

    const val DEFAULT_ICON = "shapes"

    fun iconFor(entry: JournalEntry, icons: Map<String, String>): String? =
        entry.postings.firstOrNull()?.let { iconForAccount(it.account, icons) }

    fun iconForAccount(account: String, icons: Map<String, String>): String? {
        var candidate = account
        while (candidate.isNotBlank()) {
            icons[candidate]?.takeIf { it.isNotBlank() }?.let { return it }
            candidate = candidate.substringBeforeLast(':', missingDelimiterValue = "")
        }
        return null
    }

    fun resolve(iconId: String?, knownIconIds: Set<String>): String? = when {
        iconId != null && iconId in knownIconIds -> iconId
        DEFAULT_ICON in knownIconIds -> DEFAULT_ICON
        else -> null
    }
}
