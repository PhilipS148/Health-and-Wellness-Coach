package io.github.philips148.wellnesscoach.data.summary

import io.github.philips148.wellnesscoach.data.model.CheckInEntry
import io.github.philips148.wellnesscoach.data.model.MealEntry
import io.github.philips148.wellnesscoach.data.model.SleepEntry
import io.github.philips148.wellnesscoach.data.model.StepTotal
import io.github.philips148.wellnesscoach.data.model.UserProfile
import io.github.philips148.wellnesscoach.data.model.WaterEntry
import io.github.philips148.wellnesscoach.data.model.WorkoutEntry
import io.github.philips148.wellnesscoach.data.steps.StepRepository
import io.github.philips148.wellnesscoach.data.user.UserRepository
import io.github.philips148.wellnesscoach.data.wellness.WellnessRepository
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import kotlinx.coroutines.CancellationException
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import io.github.philips148.wellnesscoach.data.model.WorkoutSet
import org.junit.Assert.assertFalse

class DefaultSummaryRepositoryTest {

    private val profile = UserProfile(
        uid = "test-user",
        dailyCalorieGoal = 2000,
        dailyWaterGoalOz = 64,
        dailyStepGoal = 5000,
        sleepGoalHours = 8.0,
        selectedCategories = listOf(
            "Meals",
            "Hydration",
            "Steps",
            "Sleep"
        )
    )

    @Test
    fun dailySummary_rethrowsCancellation() {
        // Simulate a profile request receiving a cancellation signal.
        val cancellingUserRepository = object : UserRepository {
            override suspend fun getProfile(): Result<UserProfile?> {
                throw CancellationException("Test cancellation")
            }

            // Required by the interface; this test does not save a profile.
            override suspend fun saveProfile(
                profile: UserProfile
            ): Result<Unit> {
                return Result.success(Unit)
            }
        }

        val repository = DefaultSummaryRepository(
            userRepository = cancellingUserRepository,
            wellnessRepository = FakeWellnessRepository(),
            stepRepository = FakeStepRepository(),
            getCurrentUserId = { profile.uid }
        )

        // Cancellation should reach the caller instead of becoming Result.failure.
        assertThrows(CancellationException::class.java) {
            runBlocking {
                repository.getDailySummary("2026-11-14")
            }
        }
    }

    @Test
    fun weeklySummary_rethrowsCancellation() {
        // Simulate a profile request receiving a cancellation signal.
        val cancellingUserRepository = object : UserRepository {
            override suspend fun getProfile(): Result<UserProfile?> {
                throw CancellationException("Test cancellation")
            }

            // Required by the interface; this test does not save a profile.
            override suspend fun saveProfile(
                profile: UserProfile
            ): Result<Unit> {
                return Result.success(Unit)
            }
        }

        val repository = DefaultSummaryRepository(
            userRepository = cancellingUserRepository,
            wellnessRepository = FakeWellnessRepository(),
            stepRepository = FakeStepRepository(),
            getCurrentUserId = { profile.uid }
        )

        // Weekly requests must also pass cancellation back to the caller.
        assertThrows(CancellationException::class.java) {
            runBlocking {
                repository.getWeeklySummary("2026-11-14")
            }
        }
    }

    @Test
    fun dailySummary_rejectsAccountChange() = runBlocking {
        // Two fake accounts with different water goals.
        val firstProfile = profile
        val secondProfile = profile.copy(
            uid = "other-user",
            dailyWaterGoalOz = 100
        )
        var activeUserId = firstProfile.uid

        // Reuse the existing fake, but load the active account's profile.
        val userRepository =
            object : UserRepository by FakeUserRepository(firstProfile) {
                override suspend fun getProfile(): Result<UserProfile?> {
                    return Result.success(
                        if (activeUserId == firstProfile.uid) {
                            firstProfile
                        } else {
                            secondProfile
                        }
                    )
                }
            }

        // Simulate an account switch between record requests.
        val wellnessRepository =
            object : WellnessRepository by FakeWellnessRepository() {
                override suspend fun getMeals(
                    startDate: String,
                    endDate: String
                ): Result<List<MealEntry>> {
                    activeUserId = secondProfile.uid
                    return Result.success(emptyList())
                }

                override suspend fun getWaterEntries(
                    startDate: String,
                    endDate: String
                ): Result<List<WaterEntry>> {
                    val amount = if (activeUserId == secondProfile.uid) {
                        24
                    } else {
                        8
                    }

                    return Result.success(
                        listOf(
                            WaterEntry(
                                id = "water-$activeUserId",
                                date = startDate,
                                amountOz = amount
                            )
                        )
                    )
                }
            }

        val repository = DefaultSummaryRepository(
            userRepository = userRepository,
            wellnessRepository = wellnessRepository,
            stepRepository = FakeStepRepository(),
            getCurrentUserId = { activeUserId }
        )

        val result = repository.getDailySummary("2026-11-14")
        val summary = result.getOrNull()

        // A request that spans an account switch should be rejected.
        assertTrue(
            "Expected failure after account switch; " +
                    "returned goal=${summary?.waterGoalOz}, " +
                    "water=${summary?.waterOz}",
            result.isFailure
        )
    }

    @Test
    fun weeklySummary_rejectsAccountChange() = runBlocking {
        // Two fake accounts with different water goals.
        val firstProfile = profile
        val secondProfile = profile.copy(
            uid = "other-user",
            dailyWaterGoalOz = 100
        )
        var activeUserId = firstProfile.uid

        // Reuse the existing fake, but load the active account's profile.
        val userRepository =
            object : UserRepository by FakeUserRepository(firstProfile) {
                override suspend fun getProfile(): Result<UserProfile?> {
                    return Result.success(
                        if (activeUserId == firstProfile.uid) {
                            firstProfile
                        } else {
                            secondProfile
                        }
                    )
                }
            }

        // Simulate an account switch between record requests.
        val wellnessRepository =
            object : WellnessRepository by FakeWellnessRepository() {
                override suspend fun getMeals(
                    startDate: String,
                    endDate: String
                ): Result<List<MealEntry>> {
                    activeUserId = secondProfile.uid
                    return Result.success(emptyList())
                }

                override suspend fun getWaterEntries(
                    startDate: String,
                    endDate: String
                ): Result<List<WaterEntry>> {
                    val amount = if (activeUserId == secondProfile.uid) {
                        24
                    } else {
                        8
                    }

                    return Result.success(
                        listOf(
                            WaterEntry(
                                id = "water-$activeUserId",
                                date = startDate,
                                amountOz = amount
                            )
                        )
                    )
                }
            }

        val repository = DefaultSummaryRepository(
            userRepository = userRepository,
            wellnessRepository = wellnessRepository,
            stepRepository = FakeStepRepository(),
            getCurrentUserId = { activeUserId }
        )

        val result = repository.getWeeklySummary("2026-11-14")
        val summary = result.getOrNull()?.days?.firstOrNull()

        // A request that spans an account switch should be rejected.
        assertTrue(
            "Expected failure after account switch; " +
                    "returned goal=${summary?.waterGoalOz}, " +
                    "water=${summary?.waterOz}",
            result.isFailure
        )
    }

    @Test
    fun dailySummary_calculatesTotalsAndProgress() = runBlocking {
        val wellnessRepository = FakeWellnessRepository(
            meals = listOf(
                MealEntry(
                    id = "meal1",
                    date = "2026-11-14",
                    mealName = "Breakfast",
                    calories = 500
                ),
                MealEntry(
                    id = "meal2",
                    date = "2026-11-14",
                    mealName = "Lunch",
                    calories = 300
                )
            ),
            water = listOf(
                WaterEntry(
                    id = "water1",
                    date = "2026-11-14",
                    amountOz = 20
                ),
                WaterEntry(
                    id = "water2",
                    date = "2026-11-14",
                    amountOz = 28
                )
            ),
            workouts = listOf(
                WorkoutEntry(
                    id = "workout1",
                    date = "2026-11-14",
                    workoutType = "Cardio",
                    durationMinutes = 30
                ),
                WorkoutEntry(
                    id = "workout2",
                    date = "2026-11-14",
                    workoutType = "Strength",
                    durationMinutes = 20
                )
            ),
            sleep = listOf(
                SleepEntry(
                    id = "sleep1",
                    date = "2026-11-14",
                    hoursSlept = 7.5
                )
            ),
            checkIns = listOf(
                CheckInEntry(
                    id = "check1",
                    date = "2026-11-14",
                    stressLevel = 4,
                    mood = 8,
                    energyLevel = 7,
                    createdAt = 100L
                )
            )
        )

        val stepRepository = FakeStepRepository(
            totals = listOf(
                StepTotal(
                    id = "2026-11-14",
                    date = "2026-11-14",
                    steps = 4000
                )
            )
        )

        val repository = DefaultSummaryRepository(
            userRepository = FakeUserRepository(profile),
            wellnessRepository = wellnessRepository,
            stepRepository = stepRepository,
            getCurrentUserId = { profile.uid }
        )

        val summary = repository
            .getDailySummary("2026-11-14")
            .getOrThrow()

        assertEquals(800, summary.calories)
        assertEquals(48, summary.waterOz)

        assertTrue(summary.hasMealRecords)
        assertTrue(summary.hasWaterRecords)

        assertEquals(4000, summary.steps)
        assertEquals(7.5, summary.sleepHours!!, 0.001)

        assertEquals(2, summary.workoutCount)
        assertEquals(50, summary.workoutMinutes)

        assertEquals(4.0, summary.stressLevel)
        assertEquals(8.0, summary.mood)
        assertEquals(7.0, summary.energyLevel)

        assertEquals(0.4, summary.calorieProgress, 0.001)
        assertEquals(0.75, summary.waterProgress, 0.001)
        assertEquals(0.8, summary.stepProgress!!, 0.001)
        assertEquals(0.9375, summary.sleepProgress!!, 0.001)
    }

    @Test
    fun dailySummary_averagesRecordedCheckInRatings() = runBlocking {
        val date = "2026-11-14"

        val wellnessRepository = FakeWellnessRepository(
            checkIns = listOf(
                CheckInEntry(
                    id = "check1",
                    date = date,
                    mood = 8,
                    stressLevel = 3,
                    energyLevel = 7,
                    createdAt = 100L
                ),
                CheckInEntry(
                    id = "check2",
                    date = date,
                    mood = 7,
                    stressLevel = 6,
                    energyLevel = 5,
                    createdAt = 200L
                ),
                CheckInEntry(
                    id = "check3",
                    date = date,
                    mood = 9,
                    createdAt = 300L
                )
            )
        )

        val repository = DefaultSummaryRepository(
            userRepository = FakeUserRepository(profile),
            wellnessRepository = wellnessRepository,
            stepRepository = FakeStepRepository(
                totals = emptyList()
            ),
            getCurrentUserId = { profile.uid }
        )

        val summary = repository
            .getDailySummary(date)
            .getOrThrow()

        // Missing ratings should not count toward the averages.
        assertEquals(8.0, summary.mood!!, 0.001)
        assertEquals(4.5, summary.stressLevel!!, 0.001)
        assertEquals(6.0, summary.energyLevel!!, 0.001)
    }

    @Test
    fun dailySummary_calculatesActivityStatistics() = runBlocking {
        val date = "2026-11-14"

        // Simulate two strength exercises, a walk, and a run.
        val wellnessRepository = FakeWellnessRepository(
            workouts = listOf(
                WorkoutEntry(
                    date = date,
                    workoutType = "strength",
                    exerciseName = "Bench press",
                    sets = List(3) {
                        WorkoutSet(repetitions = 10)
                    }
                ),
                WorkoutEntry(
                    date = date,
                    workoutType = "strength",
                    exerciseName = "Squats",
                    sets = List(4) {
                        WorkoutSet(repetitions = 8)
                    }
                ),
                WorkoutEntry(
                    date = date,
                    workoutType = "walk",
                    distanceMiles = 1.0,
                    durationMinutes = 20
                ),
                WorkoutEntry(
                    date = date,
                    workoutType = "run",
                    distanceMiles = 2.0,
                    durationMinutes = 15
                )
            )
        )

        val repository = DefaultSummaryRepository(
            userRepository = FakeUserRepository(profile),
            wellnessRepository = wellnessRepository,
            stepRepository = FakeStepRepository(),
            getCurrentUserId = { profile.uid }
        )

        val summary = repository
            .getDailySummary(date)
            .getOrThrow()

        // Verify strength training totals.
        assertEquals(2, summary.strengthExerciseCount)
        assertEquals(7, summary.strengthSetCount)

        // Verify combined walking and running totals.
        assertEquals(2, summary.walkingRunningCount)
        assertEquals(35, summary.walkingRunningMinutes)
        assertEquals(
            3.0,
            summary.walkingRunningDistanceMiles!!,
            0.001
        )

        // Verify separate walking statistics.
        assertEquals(1, summary.walking.count)
        assertEquals(20, summary.walking.durationMinutes)
        assertEquals(1.0, summary.walking.distanceMiles!!, 0.001)
        assertEquals(
            20.0,
            summary.walking.averagePaceMinutesPerMile!!,
            0.001
        )

// Verify separate running statistics.
        assertEquals(1, summary.running.count)
        assertEquals(15, summary.running.durationMinutes)
        assertEquals(2.0, summary.running.distanceMiles!!, 0.001)
        assertEquals(
            7.5,
            summary.running.averagePaceMinutesPerMile!!,
            0.001
        )

        // Preserve the existing workout totals.
        assertEquals(4, summary.workoutCount)
        assertEquals(35, summary.workoutMinutes)
    }

    @Test
    fun dailySummary_calculatesWeightedRunningPace() = runBlocking {
        val date = "2026-11-14"

        val wellnessRepository = FakeWellnessRepository(
            workouts = listOf(
                WorkoutEntry(
                    date = date,
                    workoutType = "run",
                    distanceMiles = 2.0,
                    durationMinutes = 18
                ),
                WorkoutEntry(
                    date = date,
                    workoutType = "run",
                    distanceMiles = 3.0,
                    durationMinutes = 30
                ),
                WorkoutEntry(
                    date = date,
                    workoutType = "run",
                    distanceMiles = 1.0,
                    durationMinutes = 12
                ),
                // Missing duration should exclude this run from pace.
                WorkoutEntry(
                    date = date,
                    workoutType = "run",
                    distanceMiles = 2.0
                ),
                // Missing distance should exclude this run from pace.
                WorkoutEntry(
                    date = date,
                    workoutType = "run",
                    durationMinutes = 15
                )
            )
        )

        val repository = DefaultSummaryRepository(
            userRepository = FakeUserRepository(profile),
            wellnessRepository = wellnessRepository,
            stepRepository = FakeStepRepository(),
            getCurrentUserId = { profile.uid }
        )

        val summary = repository
            .getDailySummary(date)
            .getOrThrow()

        // Include all recorded measurements in the activity totals.
        assertEquals(5, summary.running.count)
        assertEquals(75, summary.running.durationMinutes)
        assertEquals(8.0, summary.running.distanceMiles!!, 0.001)

        // Only complete records contribute to average pace.
        assertEquals(60, summary.running.paceDurationMinutes)
        assertEquals(6.0, summary.running.paceDistanceMiles, 0.001)
        assertEquals(
            10.0,
            summary.running.averagePaceMinutesPerMile!!,
            0.001
        )
    }

    @Test
    fun dailySummary_handlesMissingActivityRecords() = runBlocking {
        val repository = DefaultSummaryRepository(
            userRepository = FakeUserRepository(profile),
            wellnessRepository = FakeWellnessRepository(),
            stepRepository = FakeStepRepository(),
            getCurrentUserId = { profile.uid }
        )

        val summary = repository
            .getDailySummary("2026-11-14")
            .getOrThrow()

        // No meals or water have been recorded.
        assertEquals(false, summary.hasMealRecords)
        assertEquals(false, summary.hasWaterRecords)

        // No strength exercises have been recorded.
        assertEquals(0, summary.strengthExerciseCount)
        assertEquals(0, summary.strengthSetCount)

        // Missing walking and running measurements remain null.
        assertEquals(0, summary.walkingRunningCount)
        assertNull(summary.walkingRunningMinutes)
        assertNull(summary.walkingRunningDistanceMiles)

        // Missing walking records should not produce a pace.
        assertEquals(0, summary.walking.count)
        assertNull(summary.walking.durationMinutes)
        assertNull(summary.walking.distanceMiles)
        assertNull(summary.walking.averagePaceMinutesPerMile)

// Missing running records should not produce a pace.
        assertEquals(0, summary.running.count)
        assertNull(summary.running.durationMinutes)
        assertNull(summary.running.distanceMiles)
        assertNull(summary.running.averagePaceMinutesPerMile)
    }

    @Test
    fun missingStepRecord_remainsNull() = runBlocking {
        val repository = DefaultSummaryRepository(
            userRepository = FakeUserRepository(profile),
            wellnessRepository = FakeWellnessRepository(),
            stepRepository = FakeStepRepository(),
            getCurrentUserId = { profile.uid }
        )

        val summary = repository
            .getDailySummary("2026-11-14")
            .getOrThrow()

        assertNull(summary.steps)
        assertNull(summary.stepProgress)
    }

    @Test
    fun missingSleepAndRatings_remainNull() = runBlocking {
        val repository = DefaultSummaryRepository(
            userRepository = FakeUserRepository(profile),
            wellnessRepository = FakeWellnessRepository(),
            stepRepository = FakeStepRepository(),
            getCurrentUserId = { profile.uid }
        )

        val summary = repository
            .getDailySummary("2026-11-14")
            .getOrThrow()

        assertNull(summary.sleepHours)
        assertNull(summary.sleepProgress)
        assertNull(summary.stressLevel)
        assertNull(summary.mood)
        assertNull(summary.energyLevel)
    }

    @Test
    fun weeklySummary_usesSevenDayInclusiveRange() = runBlocking {
        val wellnessRepository = FakeWellnessRepository()
        val stepRepository = FakeStepRepository()

        val repository = DefaultSummaryRepository(
            userRepository = FakeUserRepository(profile),
            wellnessRepository = wellnessRepository,
            stepRepository = stepRepository,
            getCurrentUserId = { profile.uid }
        )

        val summary = repository
            .getWeeklySummary("2026-11-10")
            .getOrThrow()

        assertEquals("2026-11-10", summary.startDate)
        assertEquals("2026-11-16", summary.endDate)
        assertEquals(7, summary.days.size)

        assertEquals("2026-11-10", summary.days.first().date)
        assertEquals("2026-11-16", summary.days.last().date)

        assertEquals(
            "2026-11-10",
            wellnessRepository.lastStartDate
        )

        assertEquals(
            "2026-11-16",
            wellnessRepository.lastEndDate
        )

        assertEquals(
            "2026-11-10",
            stepRepository.lastStartDate
        )

        assertEquals(
            "2026-11-16",
            stepRepository.lastEndDate
        )
    }

    @Test
    fun weeklySummary_averagesOnlyRecordedStepsAndSleep() = runBlocking {
        val wellnessRepository = FakeWellnessRepository(
            sleep = listOf(
                SleepEntry(
                    id = "sleep1",
                    date = "2026-11-10",
                    hoursSlept = 6.0
                ),
                SleepEntry(
                    id = "sleep2",
                    date = "2026-11-11",
                    hoursSlept = 8.0
                )
            )
        )

        val stepRepository = FakeStepRepository(
            totals = listOf(
                StepTotal(
                    id = "2026-11-10",
                    date = "2026-11-10",
                    steps = 1000
                ),
                StepTotal(
                    id = "2026-11-11",
                    date = "2026-11-11",
                    steps = 3000
                )
            )
        )

        val repository = DefaultSummaryRepository(
            userRepository = FakeUserRepository(profile),
            wellnessRepository = wellnessRepository,
            stepRepository = stepRepository,
            getCurrentUserId = { profile.uid }
        )

        val summary = repository
            .getWeeklySummary("2026-11-10")
            .getOrThrow()

        assertEquals(
            2000.0,
            summary.averageDailySteps!!,
            0.001
        )

        assertEquals(
            7.0,
            summary.averageSleepHours!!,
            0.001
        )
    }

    @Test
    fun repeatedRefresh_doesNotAddStepTotalsTogether() = runBlocking {
        val stepRepository = FakeStepRepository(
            totals = listOf(
                StepTotal(
                    id = "2026-11-14",
                    date = "2026-11-14",
                    steps = 5000
                )
            )
        )

        val repository = DefaultSummaryRepository(
            userRepository = FakeUserRepository(profile),
            wellnessRepository = FakeWellnessRepository(),
            stepRepository = stepRepository,
            getCurrentUserId = { profile.uid }
        )

        val first = repository
            .getDailySummary("2026-11-14")
            .getOrThrow()

        val second = repository
            .getDailySummary("2026-11-14")
            .getOrThrow()

        assertEquals(5000, first.steps)
        assertEquals(5000, second.steps)
    }

    @Test
    fun monthlySummary_usesCorrectCalendarMonth() = runBlocking {
        val repository = DefaultSummaryRepository(
            userRepository = FakeUserRepository(profile),
            wellnessRepository = FakeWellnessRepository(),
            stepRepository = FakeStepRepository(
                totals = emptyList()
            ),
            getCurrentUserId = { profile.uid }
        )

        val months = listOf(
            Triple("2026-02-15", "2026-02-28", 28),
            Triple("2024-02-15", "2024-02-29", 29),
            Triple("2026-11-15", "2026-11-30", 30),
            Triple("2026-12-15", "2026-12-31", 31)
        )

        // Verify month lengths, including leap years.
        months.forEach { (date, expectedEnd, expectedDays) ->
            val summary = repository
                .getMonthlySummary(date)
                .getOrThrow()

            val expectedStart = date.take(7) + "-01"

            assertEquals(expectedStart, summary.startDate)
            assertEquals(expectedEnd, summary.endDate)
            assertEquals(expectedDays, summary.days.size)

            assertEquals(expectedStart, summary.days.first().date)
            assertEquals(expectedEnd, summary.days.last().date)
        }
    }

    @Test
    fun monthlySummary_groupsRecordsByDate() = runBlocking {
        val wellnessRepository = FakeWellnessRepository(
            meals = listOf(
                MealEntry(
                    id = "meal1",
                    date = "2026-11-05",
                    calories = 500
                ),
                MealEntry(
                    id = "meal2",
                    date = "2026-11-05",
                    calories = 700
                ),
                MealEntry(
                    id = "meal3",
                    date = "2026-11-20",
                    calories = 800
                ),
                MealEntry(
                    id = "meal4",
                    date = "2026-10-31",
                    calories = 900
                )
            )
        )

        val repository = DefaultSummaryRepository(
            userRepository = FakeUserRepository(profile),
            wellnessRepository = wellnessRepository,
            stepRepository = FakeStepRepository(
                totals = emptyList()
            ),
            getCurrentUserId = { profile.uid }
        )

        val summary = repository
            .getMonthlySummary("2026-11-15")
            .getOrThrow()

        val fifth = summary.days.first {
            it.date == "2026-11-05"
        }

        val twentieth = summary.days.first {
            it.date == "2026-11-20"
        }

        val emptyDay = summary.days.first {
            it.date == "2026-11-06"
        }

        assertEquals(1200, fifth.calories)
        assertEquals(800, twentieth.calories)
        assertEquals(2000, summary.days.sumOf { it.calories })

        assertTrue(fifth.hasMealRecords)
        assertTrue(twentieth.hasMealRecords)
        assertFalse(emptyDay.hasMealRecords)
    }
}

private class FakeUserRepository(
    private val profile: UserProfile?
) : UserRepository {

    override suspend fun getProfile(): Result<UserProfile?> {
        return Result.success(profile)
    }

    override suspend fun saveProfile(
        profile: UserProfile
    ): Result<Unit> {
        return Result.success(Unit)
    }
}

private class FakeStepRepository(
    private val totals: List<StepTotal> = emptyList()
) : StepRepository {

    var lastStartDate: String? = null
    var lastEndDate: String? = null

    override suspend fun saveDailyTotal(
        total: StepTotal
    ): Result<Unit> {
        return Result.success(Unit)
    }

    override suspend fun getStepTotals(
        startDate: String,
        endDate: String
    ): Result<List<StepTotal>> {
        lastStartDate = startDate
        lastEndDate = endDate

        return Result.success(
            totals.filter {
                it.date >= startDate &&
                        it.date <= endDate
            }
        )
    }
}

private class FakeWellnessRepository(
    private val meals: List<MealEntry> = emptyList(),
    private val water: List<WaterEntry> = emptyList(),
    private val workouts: List<WorkoutEntry> = emptyList(),
    private val sleep: List<SleepEntry> = emptyList(),
    private val checkIns: List<CheckInEntry> = emptyList()
) : WellnessRepository {

    var lastStartDate: String? = null
    var lastEndDate: String? = null

    private fun recordRange(
        startDate: String,
        endDate: String
    ) {
        lastStartDate = startDate
        lastEndDate = endDate
    }

    override suspend fun createMeal(
        entry: MealEntry
    ): Result<String> {
        return Result.success("meal-id")
    }

    override suspend fun getMeals(
        startDate: String,
        endDate: String
    ): Result<List<MealEntry>> {
        recordRange(startDate, endDate)

        return Result.success(
            meals.filter {
                it.date >= startDate &&
                        it.date <= endDate
            }
        )
    }

    override suspend fun updateMeal(
        entry: MealEntry
    ): Result<Unit> {
        return Result.success(Unit)
    }

    override suspend fun deleteMeal(
        id: String
    ): Result<Unit> {
        return Result.success(Unit)
    }

    override suspend fun createWaterEntry(
        entry: WaterEntry
    ): Result<String> {
        return Result.success("water-id")
    }

    override suspend fun getWaterEntries(
        startDate: String,
        endDate: String
    ): Result<List<WaterEntry>> {
        recordRange(startDate, endDate)

        return Result.success(
            water.filter {
                it.date >= startDate &&
                        it.date <= endDate
            }
        )
    }

    override suspend fun updateWaterEntry(
        entry: WaterEntry
    ): Result<Unit> {
        return Result.success(Unit)
    }

    override suspend fun deleteWaterEntry(
        id: String
    ): Result<Unit> {
        return Result.success(Unit)
    }

    override suspend fun createWorkout(
        entry: WorkoutEntry
    ): Result<String> {
        return Result.success("workout-id")
    }

    override suspend fun getWorkouts(
        startDate: String,
        endDate: String
    ): Result<List<WorkoutEntry>> {
        recordRange(startDate, endDate)

        return Result.success(
            workouts.filter {
                it.date >= startDate &&
                        it.date <= endDate
            }
        )
    }

    override suspend fun updateWorkout(
        entry: WorkoutEntry
    ): Result<Unit> {
        return Result.success(Unit)
    }

    override suspend fun deleteWorkout(
        id: String
    ): Result<Unit> {
        return Result.success(Unit)
    }

    override suspend fun createSleepEntry(
        entry: SleepEntry
    ): Result<String> {
        return Result.success("sleep-id")
    }

    override suspend fun getSleepEntries(
        startDate: String,
        endDate: String
    ): Result<List<SleepEntry>> {
        recordRange(startDate, endDate)

        return Result.success(
            sleep.filter {
                it.date >= startDate &&
                        it.date <= endDate
            }
        )
    }

    override suspend fun updateSleepEntry(
        entry: SleepEntry
    ): Result<Unit> {
        return Result.success(Unit)
    }

    override suspend fun deleteSleepEntry(
        id: String
    ): Result<Unit> {
        return Result.success(Unit)
    }

    override suspend fun createCheckIn(
        entry: CheckInEntry
    ): Result<String> {
        return Result.success("check-in-id")
    }

    override suspend fun getCheckIns(
        startDate: String,
        endDate: String
    ): Result<List<CheckInEntry>> {
        recordRange(startDate, endDate)

        return Result.success(
            checkIns.filter {
                it.date >= startDate &&
                        it.date <= endDate
            }
        )
    }

    override suspend fun updateCheckIn(
        entry: CheckInEntry
    ): Result<Unit> {
        return Result.success(Unit)
    }

    override suspend fun deleteCheckIn(
        id: String
    ): Result<Unit> {
        return Result.success(Unit)
    }
}