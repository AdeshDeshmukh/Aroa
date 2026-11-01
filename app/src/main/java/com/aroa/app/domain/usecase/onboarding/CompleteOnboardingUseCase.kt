package com.aroa.app.domain.usecase.onboarding

import com.aroa.app.data.local.datastore.UserPreferencesDataStore
import com.aroa.app.domain.model.Cycle
import com.aroa.app.domain.model.PeriodDay
import com.aroa.app.domain.model.UserProfile
import com.aroa.app.domain.model.enums.FlowIntensity
import com.aroa.app.domain.model.enums.GoalType
import com.aroa.app.domain.repository.CycleRepository
import com.aroa.app.domain.repository.PeriodDayRepository
import com.aroa.app.domain.repository.UserProfileRepository
import java.time.LocalDate
import java.util.UUID
import javax.inject.Inject

class CompleteOnboardingUseCase @Inject constructor(
    private val userProfileRepository: UserProfileRepository,
    private val cycleRepository: CycleRepository,
    private val periodDayRepository: PeriodDayRepository,
    private val userPreferencesDataStore: UserPreferencesDataStore
) {
    suspend operator fun invoke(
        goal: GoalType,
        lastPeriodStartDate: LocalDate,
        averageCycleLength: Int,
        averagePeriodDuration: Int,
        enableBiometricLock: Boolean
    ): Result<Unit> = runCatching {
        // 1. Create and persist UserProfile
        val profile = UserProfile(
            id = UUID.randomUUID().toString(),
            onboardingGoal = goal,
            averageCycleLength = averageCycleLength,
            averagePeriodDuration = averagePeriodDuration
        )
        userProfileRepository.saveUserProfile(profile)

        // 2. Create the first Cycle starting on the provided period start date
        val cycleId = UUID.randomUUID().toString()
        val initialCycle = Cycle(
            id = cycleId,
            startDate = lastPeriodStartDate,
            periodDuration = averagePeriodDuration
        )
        cycleRepository.saveCycle(initialCycle)

        // 3. Seed the initial period days based on reported duration
        for (i in 0 until averagePeriodDuration) {
            val periodDate = lastPeriodStartDate.plusDays(i.toLong())
            val periodDay = PeriodDay(
                id = UUID.randomUUID().toString(),
                cycleId = cycleId,
                date = periodDate,
                flowIntensity = if (i == 0 || i == 1) FlowIntensity.MEDIUM else FlowIntensity.LIGHT
            )
            periodDayRepository.savePeriodDay(periodDay)
        }

        // 4. Update Preferences
        userPreferencesDataStore.setBiometricLock(enableBiometricLock)
        userPreferencesDataStore.setOnboardingCompleted(true)
    }
}
