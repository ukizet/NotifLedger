package org.notifledger.app.stats

import java.time.LocalDate
import java.time.YearMonth
import java.time.temporal.ChronoUnit

/** An inclusive calendar window. */
data class DateRange(val start: LocalDate, val end: LocalDate) {
    val dayCount: Int = ChronoUnit.DAYS.between(start, end).toInt() + 1
}

/** The quick windows the statistics period picker offers above the month list. */
enum class PeriodPreset { LAST_7_DAYS, LAST_30_DAYS, THIS_YEAR, LAST_YEAR }

fun PeriodPreset.dateRange(today: LocalDate): DateRange = when (this) {
    PeriodPreset.LAST_7_DAYS -> DateRange(today.minusDays(6), today)
    PeriodPreset.LAST_30_DAYS -> DateRange(today.minusDays(29), today)
    PeriodPreset.THIS_YEAR -> DateRange(today.withDayOfYear(1), today)
    PeriodPreset.LAST_YEAR -> {
        val year = today.year - 1
        DateRange(LocalDate.of(year, 1, 1), LocalDate.of(year, 12, 31))
    }
}

fun monthRange(month: YearMonth): DateRange = DateRange(month.atDay(1), month.atEndOfMonth())

/** The last [count] months, the current one first. */
fun recentMonths(today: LocalDate, count: Int): List<YearMonth> =
    (0 until count).map { YearMonth.from(today).minusMonths(it.toLong()) }
