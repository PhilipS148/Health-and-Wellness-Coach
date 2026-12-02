package io.github.philips148.wellnesscoach.data.summary

import java.time.LocalDate

// Statistics for a category with a daily goal.
data class GoalStatistics(
    val average: Double? = null,
    val goal: Double? = null,
    val recordedDays: Int = 0,
    val daysWithGoal: Int = 0,
    val daysMeetingGoal: Int = 0
)

// Calculated statistics for the selected reporting period.
data class ProgressStatistics(
    val elapsedDays: Int = 0,

    val calories: GoalStatistics = GoalStatistics(),
    val hydration: GoalStatistics = GoalStatistics(),
    val steps: GoalStatistics = GoalStatistics(),
    val sleep: GoalStatistics = GoalStatistics(),

    val activeWorkoutDays: Int = 0,
    val strengthExerciseCount: Int = 0,
    val strengthSetCount: Int = 0,

    val walking: CardioSummary = CardioSummary(),
    val running: CardioSummary = CardioSummary(),

    val averageMood: Double? = null,
    val averageStress: Double? = null,
    val averageEnergy: Double? = null
)

object ProgressStatisticsCalculator {

    // Calculate statistics for either a weekly or monthly period.
    fun calculate(
        days: List<DailySummary>,
        today: LocalDate = LocalDate.now()
    ): ProgressStatistics {

        // Future dates should not affect averages or goal statistics.
        val elapsedDays = days.filter {
            !LocalDate.parse(it.date).isAfter(today)
        }

        return ProgressStatistics(
            elapsedDays = elapsedDays.size,

            calories = calculateGoalStatistics(
                days = elapsedDays,
                value = {
                    if (it.hasMealRecords) {
                        it.calories.toDouble()
                    } else {
                        null
                    }
                },
                goal = { it.calorieGoal.toDouble() },
                lowerIsBetter = true
            ),

            hydration = calculateGoalStatistics(
                days = elapsedDays,
                value = {
                    if (it.hasWaterRecords) {
                        it.waterOz.toDouble()
                    } else {
                        null
                    }
                },
                goal = { it.waterGoalOz.toDouble() }
            ),

            steps = calculateGoalStatistics(
                days = elapsedDays,
                value = { it.steps?.toDouble() },
                goal = { it.stepGoal.toDouble() }
            ),

            sleep = calculateGoalStatistics(
                days = elapsedDays,
                value = { it.sleepHours },
                goal = { it.sleepGoalHours }
            ),

            activeWorkoutDays = elapsedDays.count {
                it.workoutCount > 0
            },

            strengthExerciseCount = elapsedDays.sumOf {
                it.strengthExerciseCount
            },

            strengthSetCount = elapsedDays.sumOf {
                it.strengthSetCount
            },

            walking = combineCardioSummaries(
                elapsedDays.map { it.walking }
            ),

            running = combineCardioSummaries(
                elapsedDays.map { it.running }
            ),

            averageMood = elapsedDays
                .mapNotNull { it.mood }
                .averageOrNull(),

            averageStress = elapsedDays
                .mapNotNull { it.stressLevel }
                .averageOrNull(),

            averageEnergy = elapsedDays
                .mapNotNull { it.energyLevel }
                .averageOrNull()
        )
    }

    // Calculate averages and goal achievement using recorded days.
    private fun calculateGoalStatistics(
        days: List<DailySummary>,
        value: (DailySummary) -> Double?,
        goal: (DailySummary) -> Double,
        lowerIsBetter: Boolean = false
    ): GoalStatistics {

        val recordedDays = days.filter {
            value(it) != null
        }

        // A missing or invalid goal cannot count toward achievement.
        val daysWithGoal = recordedDays.filter {
            goal(it) > 0.0
        }

        val daysMeetingGoal = daysWithGoal.count {
            val amount = value(it) ?: return@count false

            if (lowerIsBetter) {
                amount <= goal(it)
            } else {
                amount >= goal(it)
            }
        }

        return GoalStatistics(
            average = recordedDays
                .mapNotNull { value(it) }
                .averageOrNull(),

            goal = days.firstOrNull()
                ?.let { goal(it) }
                ?.takeIf { it > 0.0 },

            recordedDays = recordedDays.size,
            daysWithGoal = daysWithGoal.size,
            daysMeetingGoal = daysMeetingGoal
        )
    }

    // Combine daily cardio statistics into reporting period totals.
    private fun combineCardioSummaries(
        summaries: List<CardioSummary>
    ): CardioSummary {
        return CardioSummary(
            count = summaries.sumOf { it.count },

            durationMinutes = summaries
                .mapNotNull { it.durationMinutes }
                .takeIf { it.isNotEmpty() }
                ?.sum(),

            distanceMiles = summaries
                .mapNotNull { it.distanceMiles }
                .takeIf { it.isNotEmpty() }
                ?.sum(),

            // Combine valid measurements instead of averaging daily paces.
            paceDurationMinutes = summaries.sumOf {
                it.paceDurationMinutes
            },

            paceDistanceMiles = summaries.sumOf {
                it.paceDistanceMiles
            }
        )
    }

    // Return null when no measurements have been recorded.
    private fun List<Double>.averageOrNull(): Double? {
        return if (isEmpty()) {
            null
        } else {
            average()
        }
    }
}