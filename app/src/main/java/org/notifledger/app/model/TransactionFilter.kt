package org.notifledger.app.model

enum class FilterMode { INCLUDE, EXCLUDE, OFF }

/**
 * A transaction filter: [label] is what the chip shows; [account] is the account
 * name matched, together with its sub-accounts.
 *
 * INCLUDE keeps entries whose postings touch [account] or a sub-account of it
 * (union across include filters). EXCLUDE hides entries whose postings touch
 * either. OFF is ignored.
 */
data class TransactionFilter(
    val label: String,
    val account: String,
    val mode: FilterMode = FilterMode.INCLUDE,
)
