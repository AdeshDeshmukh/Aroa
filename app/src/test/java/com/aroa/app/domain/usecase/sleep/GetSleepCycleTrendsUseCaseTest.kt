package com.aroa.app.domain.usecase.sleep

import app.cash.turbine.test
import com.aroa.app.data.local.datastore.UserPreferences
import com.aroa.app.data.local.datastore.UserPreferencesDataStore
import com.aroa.app.domain.model.Cycle
import com.aroa.app.domain.model.DailyLog
import com.aroa.app.domain.model.UserProfile
import com.aroa.app.domain.model.enums.CyclePhase
import com.aroa.app.domain.model.enums.CycleRegularity
import com.aroa.app.domain.model.enums.GoalType
import com.aroa.app.domain.model.enums.SleepQuality
import com.aroa.app.domain.model.sleep.SleepTrendRange
import com.aroa.app.domain.repository.CycleRepository
import com.aroa.app.domain.repository.DailyLogRepository
import com.aroa.app.domain.repository.UserProfileRepository
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import java.time.LocalDate

class GetSleepCycleTrendsUseCaseTest {

    private val dailyLogRepository = mockk<DailyLogRepository>()
    private val cycleRepository = mockk<CycleRepository>()
    private val userProfileRepository = mockk<UserProfileRepository>()
    private val userPreferencesDataStore = mockk<UserPreferencesDataStore>()

    private lateinit var useCase: GetSleepCycleTrendsUseCase

    private val today = LocalDate.of(2026, 11, 20)

    @BeforeEach
    fun setUp() {
        useCase = GetSleepCycleTrendsUseCase(
            dailyLogRepository = dailyLogRepository,
            cycleRepository = cycleRepository,
            userProfileRepository = userProfileRepository,
            userPreferencesDataStore = userPreferencesDataStore
        )

        every { userProfileRepository.getUserProfile() } returns flowOf(
            UserProfile(
                id = "user_1",
                onboardingCompleted = true,
                averageCycleLength = 28,
                averagePeriodDuration = 5,
                cycleRegularity = CycleRegularity.REGULAR,
                primaryGoal = GoalType.TRACK_CYCLE,
                hasConsentedToDataStorage = true,
                createdAt = 0L,
                updatedAt = 0L
            )
        )

        every { userPreferencesDataStore.userPreferences } returns flowOf(
            UserPreferences(
                lutealPhaseLength = 14
            )
        )

        // Current cycle started on Nov 1
        every { cycleRepository.observeCurrentCycle() } returns flowOf(
            Cycle(
                id = "cycle_1",
                startDate = LocalDate.of(2026, 11, 1),
                endDate = null,
                cycleLength = null,
                periodDuration = 5,
                isExcluded = false,
                createdAt = 0L
            )
        )
    }

    @Test
    fun `invoke returns correct 7 day records with phase and sleep calculations`() = runTest {
        // Mock 7 days logs
        val sampleLogs = listOf(
            DailyLog(id = "1", date = today.minusDays(6), sleepHours = 8.0f, sleepQuality = SleepQuality.GREAT),
            DailyLog(id = "2", date = today.minusDays(5), sleepHours = 7.5f, sleepQuality = SleepQuality.OKAY),
            DailyLog(id = "3", date = today.minusDays(4), sleepHours = 7.0f, sleepQuality = SleepQuality.OKAY),
            DailyLog(id = "4", date = today.minusDays(3), sleepHours = 6.0f, sleepQuality = SleepQuality.DISTURBED),
            DailyLog(id = "5", date = today.minusDays(2), sleepHours = 6.5f, sleepQuality = SleepQuality.DISTURBED),
            DailyLog(id = "6", date = today.minusDays(1), sleepHours = 7.0f, sleepQuality = SleepQuality.OKAY),
            DailyLog(id = "7", date = today, sleepHours = 8.0f, sleepQuality = SleepQuality.GREAT)
        )

        every { dailyLogRepository.getDailyLogsInRange(any(), any()) } returns flowOf(sampleLogs)

        useCase(range = SleepTrendRange.SEVEN_DAYS, today = today).test {
            val result = awaitItem()

            assertEquals(7, result.records.size)
            assertEquals(7, result.analysis.loggedDaysCount)
            assertTrue(result.analysis.overallAverageHours > 7.0f)
            assertNotNull(result.analysis.correlationInsight)

            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `invoke identifies luteal sleep deficit when luteal average is lower`() = runTest {
        // Nov 1 to Nov 20: Nov 1-5 is Menstrual, 6-13 is Follicular, 14 is Ovulatory, 15-20 is Luteal
        // Let's test a case where luteal days have low sleep
        val logs = listOf(
            DailyLog(id = "1", date = LocalDate.of(2026, 11, 12), sleepHours = 8.0f, sleepQuality = SleepQuality.GREAT), // Follicular
            DailyLog(id = "2", date = LocalDate.of(2026, 11, 13), sleepHours = 8.0f, sleepQuality = SleepQuality.GREAT), // Follicular
            DailyLog(id = "3", date = LocalDate.of(2026, 11, 16), sleepHours = 6.0f, sleepQuality = SleepQuality.DISTURBED), // Luteal
            DailyLog(id = "4", date = LocalDate.of(2026, 11, 17), sleepHours = 5.5f, sleepQuality = SleepQuality.DISTURBED)  // Luteal
        )

        every { dailyLogRepository.getDailyLogsInRange(any(), any()) } returns flowOf(logs)

        useCase(range = SleepTrendRange.SEVEN_DAYS, today = today).test {
            val result = awaitItem()

            assertEquals(4, result.analysis.loggedDaysCount)
            assertTrue(result.analysis.correlationInsight.contains("Progesterone", ignoreCase = true))

            cancelAndIgnoreRemainingEvents()
        }
    }
}
