package com.aroa.app.domain.usecase.onboarding

import com.aroa.app.data.local.datastore.UserPreferencesDataStore
import com.aroa.app.domain.model.enums.GoalType
import com.aroa.app.domain.repository.CycleRepository
import com.aroa.app.domain.repository.PeriodDayRepository
import com.aroa.app.domain.repository.UserProfileRepository
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import java.time.LocalDate

class CompleteOnboardingUseCaseTest {

    private val userProfileRepository = mockk<UserProfileRepository>(relaxed = true)
    private val cycleRepository = mockk<CycleRepository>(relaxed = true)
    private val periodDayRepository = mockk<PeriodDayRepository>(relaxed = true)
    private val userPreferencesDataStore = mockk<UserPreferencesDataStore>(relaxed = true)

    private lateinit var useCase: CompleteOnboardingUseCase

    @BeforeEach
    fun setUp() {
        useCase = CompleteOnboardingUseCase(
            userProfileRepository = userProfileRepository,
            cycleRepository = cycleRepository,
            periodDayRepository = periodDayRepository,
            userPreferencesDataStore = userPreferencesDataStore
        )
    }

    @Test
    fun `should create user profile and initial cycle and period days on onboarding complete`() = runTest {
        val lastPeriodStart = LocalDate.of(2026, 10, 15)
        val cycleLength = 28
        val periodDuration = 5

        coEvery { userProfileRepository.saveUserProfile(any()) } returns Unit
        coEvery { cycleRepository.saveCycle(any()) } returns Unit
        coEvery { periodDayRepository.savePeriodDay(any()) } returns Unit
        coEvery { userPreferencesDataStore.setOnboardingCompleted(true) } returns Unit

        val result = useCase(
            goal = GoalType.TRACK_CYCLE,
            lastPeriodStartDate = lastPeriodStart,
            averageCycleLength = cycleLength,
            averagePeriodDuration = periodDuration,
            enableBiometricLock = true
        )

        assertTrue(result.isSuccess)

        // Verify UserProfile was saved
        coVerify(exactly = 1) {
            userProfileRepository.saveUserProfile(match {
                it.onboardingGoal == GoalType.TRACK_CYCLE &&
                it.averageCycleLength == 28 &&
                it.averagePeriodDuration == 5
            })
        }

        // Verify Initial Cycle was created
        coVerify(exactly = 1) {
            cycleRepository.saveCycle(match {
                it.startDate == lastPeriodStart &&
                it.periodDuration == periodDuration
            })
        }

        // Verify exactly periodDuration PeriodDays were saved
        coVerify(exactly = periodDuration) {
            periodDayRepository.savePeriodDay(any())
        }

        // Verify Preferences updated
        coVerify(exactly = 1) {
            userPreferencesDataStore.setBiometricLock(true)
            userPreferencesDataStore.setOnboardingCompleted(true)
        }
    }
}
