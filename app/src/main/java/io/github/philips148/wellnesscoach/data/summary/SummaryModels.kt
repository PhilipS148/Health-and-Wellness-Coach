package io.github.philips148.wellnesscoach.data.summary

data class DailySummary(
    val date: String,

    val selectedCategories: List<String> = emptyList(),

    val calories: Int = 0,
    val calorieGoal: Int = 0,
    val calorieProgress: Double = 0.0,

    val waterOz: Int = 0,
    val waterGoalOz: Int = 0,
    val waterProgress: Double = 0.0,

    // Null means no step record exists for the date.
    val steps: Int? = null,
    val stepGoal: Int = 0,
    val stepProgress: Double? = null,

    // Null means no sleep record exists for the date.
    val sleepHours: Double? = null,
    val sleepGoalHours: Double = 0.0,
    val sleepProgress: Double? = null,

    val workoutCount: Int = 0,
    val workoutMinutes: Int = 0,

    // Daily averages calculated from recorded check-in ratings.
    // Null means no rating was recorded for that category.
    val stressLevel: Double? = null,
    val mood: Double? = null,
    val energyLevel: Double? = null,

    // Distinguish missing records from recorded totals of zero.
    val hasMealRecords: Boolean = false,
    val hasWaterRecords: Boolean = false,

    // Daily strength training statistics.
    val strengthExerciseCount: Int = 0,
    val strengthSetCount: Int = 0,

    // Combined walking and running statistics for the Dashboard.
    val walkingRunningCount: Int = 0,
    val walkingRunningMinutes: Int? = null,
    val walkingRunningDistanceMiles: Double? = null,

    // Separate activity statistics for Progress.
    val walking: CardioSummary = CardioSummary(),
    val running: CardioSummary = CardioSummary()
)

data class WeeklySummary(
    val startDate: String,
    val endDate: String,
    val days: List<DailySummary> = emptyList(),

    val averageDailyCalories: Double = 0.0,
    val averageDailyWaterOz: Double = 0.0,

    // Calculated only from dates that actually contain records.
    val averageDailySteps: Double? = null,
    val averageSleepHours: Double? = null,

    val totalWorkouts: Int = 0,
    val totalWorkoutMinutes: Int = 0,

    val averageStressLevel: Double? = null,
    val averageMood: Double? = null,
    val averageEnergyLevel: Double? = null
)

// Daily summaries for a selected reporting period.
data class PeriodSummary(
    val startDate: String,
    val endDate: String,
    val days: List<DailySummary> = emptyList()
)

// Statistics for walking or running activities.
data class CardioSummary(
    val count: Int = 0,
    val durationMinutes: Int? = null,
    val distanceMiles: Double? = null,

    // Only records with valid distance and duration contribute to pace.
    val paceDurationMinutes: Int = 0,
    val paceDistanceMiles: Double = 0.0
) {
    val averagePaceMinutesPerMile: Double?
        get() = if (paceDistanceMiles > 0.0) {
            paceDurationMinutes.toDouble() / paceDistanceMiles
        } else {
            null
        }
}