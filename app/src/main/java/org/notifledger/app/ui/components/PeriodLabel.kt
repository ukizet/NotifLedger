package org.notifledger.app.ui.components

import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale

/** How a period label (`2026-10-12` or `2026-10`) reads on a chart axis: `12.10.` or `Oct`. */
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

/** How the same label reads in full in a chart readout: `12.10.2026` or `October 2026`. */
fun periodReadoutLabel(label: String): String = when {
    label.length == 10 -> runCatching {
        LocalDate.parse(label).format(DateTimeFormatter.ofPattern("d.M.yyyy"))
    }.getOrElse { label }
    label.length == 7 -> runCatching { monthLabel(YearMonth.parse(label)) }.getOrElse { label }
    else -> label
}

/** The month as the period picker lists it: `October 2026`. */
fun monthLabel(month: YearMonth): String =
    month.format(DateTimeFormatter.ofPattern("LLLL yyyy", Locale.getDefault()))
