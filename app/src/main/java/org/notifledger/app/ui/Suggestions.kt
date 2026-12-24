package org.notifledger.app.ui

import org.notifledger.app.journal.JournalEntry

fun List<JournalEntry>.payeeSuggestions(): List<String> =
    map { it.payee }.filter { it.isNotBlank() }.distinct().sorted()

fun List<JournalEntry>.accountSuggestions(): List<String> =
    flatMap { entry -> entry.postings.map { it.account } }
        .filter { it.isNotBlank() }
        .distinct()
        .sorted()
