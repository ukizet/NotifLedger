package org.notifledger.app.model

enum class FilterMode { INCLUDE, EXCLUDE, OFF }

data class TransactionFilter(
    val label: String,
    val account: String,
    val mode: FilterMode = FilterMode.INCLUDE,
)
