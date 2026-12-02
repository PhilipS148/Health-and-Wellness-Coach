package io.github.philips148.wellnesscoach.data.summary

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ProgressStatisticsTest {

    private val today = LocalDate.parse("2026-11-15")

    @Test
    fun averagesExcludeMissingRecordsAndFutureDates() {
        val days = listOf(
            DailySummary(
                date = "2026-11-13",
                calories = 1800,
                hasMealRecords = true,
                waterOz = 64,
                hasWaterRecords = true,
                steps = 4000,
                sleepHours = 6.0
            ),
            DailySummary(
                date = "2026-11-14"
            ),
            DailySummary(
                date = "2026-11-15",
                calories = 2200,
                hasMealRecords = true,
                waterOz = 80,
                hasWaterRecords = true,
                steps = 6000,
                sleepHours = 8.0
            ),
            // Future records must not affect statistics.
            DailySummary(
                date = "2026-11-16",
                calories = 3000,
                hasMealRecords = true,
                waterOz = 100,
                hasWaterRecords = true,
                steps = 10000,
                sleepHours = 10.0
            )
        )

        val result = ProgressStatisticsCalculator.calculate(days, today)

        assertEquals(3, result.elapsedDays)

        assertEquals(2000.0, result.calories.average!!, 0.001)
        assertEquals(72.0, result.hydration.average!!, 0.001)
        assertEquals(5000.0, result.steps.average!!, 0.001)
        assertEquals(7.0, result.sleep.average!!, 0.001)

        assertEquals(2, result.calories.recordedDays)
        assertEquals(2, result.hydration.recordedDays)
        assertEquals(2, result.steps.recordedDays)
        assertEquals(2, result.sleep.recordedDays)
    }

    @Test
    fun recordedZeroIsIncludedInAverage() {
        val days = listOf(
            DailySummary(
                date = "2026-11-14",
                steps = 0
            ),
            DailySummary(
                date = "2026-11-15",
                steps = 6000
            )
        )

        val result = ProgressStatisticsCalculator.calculate(days, today)

        assertEquals(3000.0, result.steps.average!!, 0.001)
        assertEquals(2, result.steps.recordedDays)
    }

    @Test
    fun goalAchievementUsesCorrectComparison() {
        val days = listOf(
            DailySummary(
                date = "2026-11-13",
                calories = 1800,
                calorieGoal = 2000,
                hasMealRecords = true,
                waterOz = 48,
                waterGoalOz = 64,
                hasWaterRecords = true,
                steps = 4000,
                stepGoal = 5000,
                sleepHours = 7.0,
                sleepGoalHours = 8.0
            ),
            DailySummary(
                date = "2026-11-14",
                calories = 2000,
                calorieGoal = 2000,
                hasMealRecords = true,
                waterOz = 64,
                waterGoalOz = 64,
                hasWaterRecords = true,
                steps = 5000,
                stepGoal = 5000,
                sleepHours = 8.0,
                sleepGoalHours = 8.0
            ),
            DailySummary(
                date = "2026-11-15",
                calories = 2200,
                calorieGoal = 2000,
                hasMealRecords = true,
                waterOz = 80,
                waterGoalOz = 64,
                hasWaterRecords = true,
                steps = 6000,
                stepGoal = 5000,
                sleepHours = 9.0,
                sleepGoalHours = 8.0
            )
        )

        val result = ProgressStatisticsCalculator.calculate(days, today)

        // Calories use an upper limit.
        assertEquals(2, result.calories.daysMeetingGoal)

        // Other categories use a minimum target.
        assertEquals(2, result.hydration.daysMeetingGoal)
        assertEquals(2, result.steps.daysMeetingGoal)
        assertEquals(2, result.sleep.daysMeetingGoal)

        assertEquals(3, result.calories.daysWithGoal)
        assertEquals(3, result.hydration.daysWithGoal)
        assertEquals(3, result.steps.daysWithGoal)
        assertEquals(3, result.sleep.daysWithGoal)
    }

    @Test
    fun missingGoalsDoNotCountTowardAchievement() {
        val days = listOf(
            DailySummary(
                date = "2026-11-15",
                calories = 1800,
                calorieGoal = 0,
                hasMealRecords = true
            )
        )

        val result = ProgressStatisticsCalculator.calculate(days, today)

        assertEquals(1, result.calories.recordedDays)
        assertEquals(0, result.calories.daysWithGoal)
        assertEquals(0, result.calories.daysMeetingGoal)
        assertNull(result.calories.goal)
    }

    @Test
    fun combinesStrengthAndCardioStatistics() {
        val days = listOf(
            DailySummary(
                date = "2026-11-13",
                workoutCount = 5,
                strengthExerciseCount = 3,
                strengthSetCount = 9,
                walking = CardioSummary(
                    count = 1,
                    durationMinutes = 20,
                    distanceMiles = 1.0,
                    paceDurationMinutes = 20,
                    paceDistanceMiles = 1.0
                ),
                running = CardioSummary(
                    count = 1,
                    durationMinutes = 18,
                    distanceMiles = 2.0,
                    paceDurationMinutes = 18,
                    paceDistanceMiles = 2.0
                )
            ),
            DailySummary(
                date = "2026-11-14"
            ),
            DailySummary(
                date = "2026-11-15",
                workoutCount = 6,
                strengthExerciseCount = 4,
                strengthSetCount = 12,
                walking = CardioSummary(
                    count = 1,
                    durationMinutes = 30,
                    distanceMiles = 2.0,
                    paceDurationMinutes = 30,
                    paceDistanceMiles = 2.0
                ),
                running = CardioSummary(
                    count = 1,
                    durationMinutes = 36,
                    distanceMiles = 3.0,
                    paceDurationMinutes = 36,
                    paceDistanceMiles = 3.0
                )
            )
        )

        val result = ProgressStatisticsCalculator.calculate(days, today)

        assertEquals(2, result.activeWorkoutDays)
        assertEquals(7, result.strengthExerciseCount)
        assertEquals(21, result.strengthSetCount)

        // Verify walking totals and weighted pace.
        assertEquals(2, result.walking.count)
        assertEquals(50, result.walking.durationMinutes)
        assertEquals(3.0, result.walking.distanceMiles!!, 0.001)
        assertEquals(
            50.0 / 3.0,
            result.walking.averagePaceMinutesPerMile!!,
            0.001
        )

        // Verify running totals and weighted pace.
        assertEquals(2, result.running.count)
        assertEquals(54, result.running.durationMinutes)
        assertEquals(5.0, result.running.distanceMiles!!, 0.001)
        assertEquals(
            10.8,
            result.running.averagePaceMinutesPerMile!!,
            0.001
        )
    }

    @Test
    fun checkInAveragesExcludeMissingRatings() {
        val days = listOf(
            DailySummary(
                date = "2026-11-13",
                mood = 8.0,
                stressLevel = 4.0
            ),
            DailySummary(
                date = "2026-11-14",
                mood = 6.0,
                energyLevel = 7.0
            ),
            DailySummary(
                date = "2026-11-15",
                stressLevel = 6.0,
                energyLevel = 9.0
            )
        )

        val result = ProgressStatisticsCalculator.calculate(days, today)

        assertEquals(7.0, result.averageMood!!, 0.001)
        assertEquals(5.0, result.averageStress!!, 0.001)
        assertEquals(8.0, result.averageEnergy!!, 0.001)
    }

    @Test
    fun emptyRecordsDoNotProduceFalseAverages() {
        val days = listOf(
            DailySummary(date = "2026-11-15")
        )

        val result = ProgressStatisticsCalculator.calculate(days, today)

        assertNull(result.calories.average)
        assertNull(result.hydration.average)
        assertNull(result.steps.average)
        assertNull(result.sleep.average)

        assertNull(result.averageMood)
        assertNull(result.averageStress)
        assertNull(result.averageEnergy)

        assertNull(result.walking.averagePaceMinutesPerMile)
        assertNull(result.running.averagePaceMinutesPerMile)

        assertEquals(0, result.activeWorkoutDays)
        assertEquals(0, result.strengthExerciseCount)
        assertEquals(0, result.strengthSetCount)
    }
}
