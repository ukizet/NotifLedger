package org.notifledger.app.model

data class Transaction(
    val date: String,
    val payee: String,
    val postings: List<Posting>,
    val note: String = "",
    val source: Source = Source.Notification,
)

data class Posting(
    val account: String,
    val amount: String,
    val currency: String,
)

enum class Source { Notification, Manual }
