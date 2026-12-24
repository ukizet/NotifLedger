package org.notifledger.app.ui.components

import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale

fun shortPeriodLabel(label: String): String = when {
    label.length == 10 -> runCatching {
        val date = LocalDate.parse(label)
        "${date.dayOfMonth}.${date.monthValue}."
    }.getOrElse { label }
    label.length == 7 -> runCatching {
        YearMonth.parse(label).month.getDisplayName(TextStyle.SHORT, Locale.getDefault())
    }.getOrElse { label }
    else -> label
}

fun periodReadoutLabel(label: String): String = when {
    label.length == 10 -> runCatching {
        LocalDate.parse(label).format(DateTimeFormatter.ofPattern("d.M.yyyy"))
    }.getOrElse { label }
    label.length == 7 -> runCatching { monthLabel(YearMonth.parse(label)) }.getOrElse { label }
    else -> label
}

fun monthLabel(month: YearMonth): String =
    month.format(DateTimeFormatter.ofPattern("LLLL yyyy", Locale.getDefault()))
