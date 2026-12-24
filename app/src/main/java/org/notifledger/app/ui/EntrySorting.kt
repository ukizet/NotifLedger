package org.notifledger.app.ui

import org.notifledger.app.journal.JournalEntry
import org.notifledger.app.model.SortColumn
import org.notifledger.app.model.SortDirection
import org.notifledger.app.model.SortOrder

object EntrySorting {

    fun sorted(entries: List<JournalEntry>, order: SortOrder): List<JournalEntry> =
        entries.sortedWith(comparator(order))

    private fun comparator(order: SortOrder): Comparator<JournalEntry> {
        val ascending = ascendingComparator(order.column)
        return if (order.direction == SortDirection.Ascending) ascending else ascending.reversed()
    }

    private fun ascendingComparator(column: SortColumn): Comparator<JournalEntry> = when (column) {
        SortColumn.Date -> compareBy { it.date }
        SortColumn.Amount -> compareBy { postedAmount(it) }
        SortColumn.Payee -> textColumnComparator(JournalEntry::payee)
        SortColumn.Account -> textColumnComparator(::firstAccount)
        SortColumn.Currency -> textColumnComparator(::firstCurrency)
    }

    private fun textColumnComparator(value: (JournalEntry) -> String): Comparator<JournalEntry> =
        compareBy<JournalEntry> { value(it).lowercase() }.thenByDescending { it.date }

    fun toggle(column: SortColumn, current: SortOrder): SortOrder =
        if (current.column != column) firstTapOrder(column) else opposite(current)

    fun indicator(column: SortColumn, current: SortOrder): SortDirection? =
        if (current.column == column) current.direction else null

    private fun firstTapOrder(column: SortColumn): SortOrder = when (column) {
        SortColumn.Date -> SortOrder.OldestFirst
        SortColumn.Payee -> SortOrder.PayeeAscending
        SortColumn.Account -> SortOrder.AccountAscending
        SortColumn.Amount -> SortOrder.LowestAmount
        SortColumn.Currency -> SortOrder.CurrencyAscending
    }

    private fun opposite(order: SortOrder): SortOrder = when (order) {
        SortOrder.NewestFirst -> SortOrder.OldestFirst
        SortOrder.OldestFirst -> SortOrder.NewestFirst
        SortOrder.HighestAmount -> SortOrder.LowestAmount
        SortOrder.LowestAmount -> SortOrder.HighestAmount
        SortOrder.PayeeAscending -> SortOrder.PayeeDescending
        SortOrder.PayeeDescending -> SortOrder.PayeeAscending
        SortOrder.AccountAscending -> SortOrder.AccountDescending
        SortOrder.AccountDescending -> SortOrder.AccountAscending
        SortOrder.CurrencyAscending -> SortOrder.CurrencyDescending
        SortOrder.CurrencyDescending -> SortOrder.CurrencyAscending
    }

    fun postedAmount(entry: JournalEntry): Double =
        entry.postings.firstOrNull()?.amount?.toDoubleOrNull() ?: 0.0

    fun firstAmount(entry: JournalEntry): String = entry.postings.firstOrNull()?.amount ?: ""

    fun firstAccount(entry: JournalEntry): String = entry.postings.firstOrNull()?.account ?: ""

    fun firstCurrency(entry: JournalEntry): String = entry.postings.firstOrNull()?.currency ?: ""
}
