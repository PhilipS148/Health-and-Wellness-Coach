package io.github.philips148.wellnesscoach.util

import io.github.philips148.wellnesscoach.data.summary.DailySummary
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.temporal.TemporalAdjusters
import java.util.Locale
import kotlin.math.roundToInt

// Available reporting periods on the Progress screen.
enum class ProgressPeriod {
    DAILY,
    WEEKLY,
    MONTHLY
}

object ProgressPeriods {

    // Weeks begin on Monday.
    fun weekStart(date: LocalDate): LocalDate {
        return date.with(
            TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY)
        )
    }

    fun monthStart(date: LocalDate): LocalDate {
        return date.withDayOfMonth(1)
    }

    // Find the first date of the selected reporting period.
    fun periodStart(
        date: LocalDate,
        period: ProgressPeriod
    ): LocalDate {
        return when (period) {
            ProgressPeriod.DAILY -> date
            ProgressPeriod.WEEKLY -> weekStart(date)
            ProgressPeriod.MONTHLY -> monthStart(date)
        }
    }

    // Find the last date of the selected reporting period.
    fun periodEnd(
        date: LocalDate,
        period: ProgressPeriod
    ): LocalDate {
        return when (period) {
            ProgressPeriod.DAILY -> date
            ProgressPeriod.WEEKLY -> weekStart(date).plusDays(6)
            ProgressPeriod.MONTHLY ->
                date.withDayOfMonth(date.lengthOfMonth())
        }
    }

    // Move backward or forward by the selected reporting period.
    fun shift(
        date: LocalDate,
        period: ProgressPeriod,
        steps: Long,
        today: LocalDate = LocalDate.now()
    ): LocalDate {
        val shiftedDate = when (period) {
            ProgressPeriod.DAILY -> date.plusDays(steps)
            ProgressPeriod.WEEKLY -> date.plusWeeks(steps)
            ProgressPeriod.MONTHLY -> date.plusMonths(steps)
        }

        // Prevent navigation beyond today.
        return minOf(shiftedDate, today)
    }

    // Only allow forward navigation when viewing an earlier period.
    fun canGoNext(
        date: LocalDate,
        period: ProgressPeriod,
        today: LocalDate
    ): Boolean {
        return periodStart(date, period)
            .isBefore(periodStart(today, period))
    }

    // Format the selected date or date range for display.
    fun periodLabel(
        date: LocalDate,
        period: ProgressPeriod,
        locale: Locale = Locale.US
    ): String {
        return when (period) {
            ProgressPeriod.DAILY -> {
                date.format(
                    DateTimeFormatter.ofPattern(
                        "EEE, MMM d, yyyy",
                        locale
                    )
                )
            }

            ProgressPeriod.WEEKLY -> {
                val start = weekStart(date)
                val end = start.plusDays(6)

                val shortFormat = DateTimeFormatter.ofPattern(
                    "MMM d",
                    locale
                )

                val fullFormat = DateTimeFormatter.ofPattern(
                    "MMM d, yyyy",
                    locale
                )

                // Display both years when a week crosses New Year's.
                if (start.year != end.year) {
                    "${start.format(fullFormat)} – ${end.format(fullFormat)}"
                } else {
                    "${start.format(shortFormat)} – ${end.format(fullFormat)}"
                }
            }

            ProgressPeriod.MONTHLY -> {
                date.format(
                    DateTimeFormatter.ofPattern(
                        "MMMM yyyy",
                        locale
                    )
                )
            }
        }
    }

    // Check whether any records exist for the date.
    fun hasData(day: DailySummary): Boolean {
        return day.hasMealRecords ||
                day.hasWaterRecords ||
                day.calories > 0 ||
                day.waterOz > 0 ||
                day.workoutCount > 0 ||
                day.steps != null ||
                day.sleepHours != null ||
                day.stressLevel != null ||
                day.mood != null ||
                day.energyLevel != null
    }

    fun percent(progress: Double?): String {
        return if (progress == null) {
            "No data"
        } else {
            "${(progress * 100).roundToInt()}%"
        }
    }

    fun average(value: Double?): String {
        return if (value == null) {
            "No data"
        } else {
            String.format(Locale.US, "%.1f", value)
        }
    }

    fun ratio(value: Double?, goal: Double): Double? {
        return if (value == null || goal <= 0.0) {
            null
        } else {
            value / goal
        }
    }
}