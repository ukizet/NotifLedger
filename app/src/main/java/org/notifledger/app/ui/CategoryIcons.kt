package org.notifledger.app.ui

import org.notifledger.app.journal.JournalEntry

/**
 * The Lucide icon of a transaction's category account.
 *
 * A transaction's account is its first posting — the same leg the table's
 * Account column shows. An account with no icon of its own inherits the nearest
 * ancestor's: expenses:food:restaurant → expenses:food → expenses.
 */
object CategoryIcons {

    /** Drawn for an account with no icon and no ancestor that has one. */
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

    /**
     * The id to draw for a stored value: the stored id when the icon library
     * ships it, otherwise [DEFAULT_ICON], or null when even that is unknown.
     */
    fun resolve(iconId: String?, knownIconIds: Set<String>): String? = when {
        iconId != null && iconId in knownIconIds -> iconId
        DEFAULT_ICON in knownIconIds -> DEFAULT_ICON
        else -> null
    }
}
