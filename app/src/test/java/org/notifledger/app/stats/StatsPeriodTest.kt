package org.notifledger.app.stats

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate
import java.time.YearMonth

class StatsPeriodTest {

    private val today = LocalDate.of(2026, 12, 13)

    @Test
    fun `last 7 and 30 days end today and count both ends`() {
        assertEquals(DateRange(LocalDate.of(2026, 12, 7), today), PeriodPreset.LAST_7_DAYS.dateRange(today))
        assertEquals(7, PeriodPreset.LAST_7_DAYS.dateRange(today).dayCount)
        assertEquals(DateRange(LocalDate.of(2026, 11, 14), today), PeriodPreset.LAST_30_DAYS.dateRange(today))
        assertEquals(30, PeriodPreset.LAST_30_DAYS.dateRange(today).dayCount)
    }

    @Test
    fun `this year starts on new year's day and last year covers the whole previous year`() {
        assertEquals(DateRange(LocalDate.of(2026, 1, 1), today), PeriodPreset.THIS_YEAR.dateRange(today))
        assertEquals(
            DateRange(LocalDate.of(2025, 1, 1), LocalDate.of(2025, 12, 31)),
            PeriodPreset.LAST_YEAR.dateRange(today),
        )
    }

    @Test
    fun `last year keeps the leap day of a leap year`() {
        val range = PeriodPreset.LAST_YEAR.dateRange(LocalDate.of(2025, 3, 4))

        assertEquals(DateRange(LocalDate.of(2024, 1, 1), LocalDate.of(2024, 12, 31)), range)
        assertEquals(366, range.dayCount)
    }

    @Test
    fun `monthRange spans the first to the last day of the month`() {
        assertEquals(
            DateRange(LocalDate.of(2026, 2, 1), LocalDate.of(2026, 2, 28)),
            monthRange(YearMonth.of(2026, 2)),
        )
        assertEquals(
            DateRange(LocalDate.of(2024, 2, 1), LocalDate.of(2024, 2, 29)),
            monthRange(YearMonth.of(2024, 2)),
        )
    }

    @Test
    fun `recentMonths lists the current month first and walks back`() {
        assertEquals(
            listOf(YearMonth.of(2026, 12), YearMonth.of(2026, 11), YearMonth.of(2025, 12)),
            listOf(
                recentMonths(today, 1).first(),
                recentMonths(today, 2).last(),
                recentMonths(today, 13).last(),
            ),
        )
    }
}
