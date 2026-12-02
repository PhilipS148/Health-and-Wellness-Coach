package io.github.philips148.wellnesscoach.util

import io.github.philips148.wellnesscoach.data.summary.DailySummary
import java.time.LocalDate
import java.util.Locale
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ProgressPeriodsTest {

    private val today = LocalDate.parse("2026-11-29")

    @Test
    fun weeklyPeriodStartsOnMonday() {
        val date = LocalDate.parse("2026-11-25")

        assertEquals(
            LocalDate.parse("2026-11-23"),
            ProgressPeriods.periodStart(date, ProgressPeriod.WEEKLY)
        )

        assertEquals(
            LocalDate.parse("2026-11-29"),
            ProgressPeriods.periodEnd(date, ProgressPeriod.WEEKLY)
        )
    }

    @Test
    fun monthlyPeriodUsesCalendarMonth() {
        val date = LocalDate.parse("2026-11-15")

        assertEquals(
            LocalDate.parse("2026-11-01"),
            ProgressPeriods.periodStart(date, ProgressPeriod.MONTHLY)
        )

        assertEquals(
            LocalDate.parse("2026-11-30"),
            ProgressPeriods.periodEnd(date, ProgressPeriod.MONTHLY)
        )
    }

    @Test
    fun monthlyPeriodHandlesLeapYear() {
        val date = LocalDate.parse("2024-02-15")

        assertEquals(
            LocalDate.parse("2024-02-29"),
            ProgressPeriods.periodEnd(date, ProgressPeriod.MONTHLY)
        )
    }

    @Test
    fun navigationMovesBySelectedPeriod() {
        assertEquals(
            LocalDate.parse("2026-11-28"),
            ProgressPeriods.shift(
                today, ProgressPeriod.DAILY, -1, today
            )
        )

        assertEquals(
            LocalDate.parse("2026-11-22"),
            ProgressPeriods.shift(
                today, ProgressPeriod.WEEKLY, -1, today
            )
        )

        assertEquals(
            LocalDate.parse("2026-10-29"),
            ProgressPeriods.shift(
                today, ProgressPeriod.MONTHLY, -1, today
            )
        )
    }

    @Test
    fun monthlyNavigationHandlesShorterMonths() {
        val date = LocalDate.parse("2026-03-31")

        assertEquals(
            LocalDate.parse("2026-02-28"),
            ProgressPeriods.shift(
                date, ProgressPeriod.MONTHLY, -1, today
            )
        )
    }

    @Test
    fun navigationCannotMoveBeyondToday() {
        // Forward navigation must stop at today's date.
        ProgressPeriod.entries.forEach { period ->
            assertEquals(
                today,
                ProgressPeriods.shift(today, period, 1, today)
            )
        }
    }

    @Test
    fun nextButtonIsDisabledForCurrentPeriod() {
        assertFalse(
            ProgressPeriods.canGoNext(
                today, ProgressPeriod.DAILY, today
            )
        )

        assertFalse(
            ProgressPeriods.canGoNext(
                LocalDate.parse("2026-11-23"),
                ProgressPeriod.WEEKLY,
                today
            )
        )

        assertFalse(
            ProgressPeriods.canGoNext(
                LocalDate.parse("2026-11-01"),
                ProgressPeriod.MONTHLY,
                today
            )
        )
    }

    @Test
    fun nextButtonIsEnabledForEarlierPeriods() {
        assertTrue(
            ProgressPeriods.canGoNext(
                LocalDate.parse("2026-11-28"),
                ProgressPeriod.DAILY,
                today
            )
        )

        assertTrue(
            ProgressPeriods.canGoNext(
                LocalDate.parse("2026-11-22"),
                ProgressPeriod.WEEKLY,
                today
            )
        )

        assertTrue(
            ProgressPeriods.canGoNext(
                LocalDate.parse("2026-10-29"),
                ProgressPeriod.MONTHLY,
                today
            )
        )
    }

    @Test
    fun weeklyLabelHandlesYearBoundary() {
        val date = LocalDate.parse("2026-12-30")

        assertEquals(
            "Dec 28, 2026 – Jan 3, 2027",
            ProgressPeriods.periodLabel(
                date, ProgressPeriod.WEEKLY, Locale.US
            )
        )
    }

    @Test
    fun recordedZeroIsRecognizedAsData() {
        assertTrue(
            ProgressPeriods.hasData(
                DailySummary(
                    date = today.toString(),
                    calories = 0,
                    hasMealRecords = true
                )
            )
        )

        assertTrue(
            ProgressPeriods.hasData(
                DailySummary(
                    date = today.toString(),
                    steps = 0
                )
            )
        )

        assertFalse(
            ProgressPeriods.hasData(
                DailySummary(date = today.toString())
            )
        )
    }
}