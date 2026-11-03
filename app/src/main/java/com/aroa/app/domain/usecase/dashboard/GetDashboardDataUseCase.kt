package com.aroa.app.domain.usecase.dashboard

import com.aroa.app.data.local.datastore.UserPreferencesDataStore
import com.aroa.app.domain.calculator.CycleCalculator
import com.aroa.app.domain.model.Cycle
import com.aroa.app.domain.model.DailyHormonalInsight
import com.aroa.app.domain.model.PeriodPrediction
import com.aroa.app.domain.model.enums.CyclePhase
import com.aroa.app.domain.repository.CycleRepository
import com.aroa.app.domain.repository.PeriodDayRepository
import com.aroa.app.domain.repository.UserProfileRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import java.time.LocalDate
import java.time.temporal.ChronoUnit

data class DashboardData(
    val currentCycle: Cycle?,
    val cycleDayNumber: Int,
    val currentPhase: CyclePhase,
    val periodPrediction: PeriodPrediction?,
    val countdownDays: Int?,
    val daysLate: Int?,
    val isCurrentlyBleeding: Boolean,
    val totalCycleDays: Int,
    val periodDuration: Int,
    val hormonalInsight: DailyHormonalInsight? = null
)

class GetDashboardDataUseCase(
    private val cycleRepository: CycleRepository,
    private val periodDayRepository: PeriodDayRepository,
    private val userProfileRepository: UserProfileRepository,
    private val userPreferencesDataStore: UserPreferencesDataStore,
    private val getDailyHormonalInsightUseCase: GetDailyHormonalInsightUseCase = GetDailyHormonalInsightUseCase()
) {

    operator fun invoke(today: LocalDate = LocalDate.now()): Flow<DashboardData> {
        return combine(
            cycleRepository.observeCurrentCycle(),
            cycleRepository.getAllCycles(),
            userProfileRepository.getUserProfile(),
            userPreferencesDataStore.lutealPhaseLength
        ) { currentCycle, allCycles, userProfile, lutealPhaseLength ->
            val fallbackCycleLength = userProfile?.averageCycleLength ?: 28
            val fallbackPeriodDuration = userProfile?.averagePeriodDuration ?: 5

            val completedCycles = allCycles.filter { it.endDate != null }

            val cycleStart = currentCycle?.startDate ?: today
            val cycleDay = CycleCalculator.calculateCycleDayNumber(cycleStart, today) ?: 1

            // Calculate active period duration
            val currentCyclePeriodDuration = currentCycle?.periodDuration ?: fallbackPeriodDuration

            // Check if user logged bleeding for today
            val todayPeriod = periodDayRepository.getPeriodDayByDate(today)
            val isBleeding = todayPeriod != null

            // Predict next period
            val prediction = CycleCalculator.predictNextPeriod(
                lastPeriodStart = cycleStart,
                completedCycles = completedCycles,
                userDefaultCycleLength = fallbackCycleLength,
                userDefaultPeriodDuration = fallbackPeriodDuration,
                lutealPhaseLength = lutealPhaseLength
            )

            // Determine cycle phase
            val phase = CycleCalculator.determineCyclePhase(
                cycleDay = cycleDay,
                periodDuration = currentCyclePeriodDuration,
                cycleLength = fallbackCycleLength,
                lutealPhaseLength = lutealPhaseLength
            )

            // Calculate countdown / late days
            val daysLate = CycleCalculator.computeLateDays(prediction.predictedStartDate, today)
            val countdownDays = if (daysLate == null) {
                val remaining = ChronoUnit.DAYS.between(today, prediction.predictedStartDate).toInt()
                remaining.coerceAtLeast(0)
            } else {
                null
            }

            val insight = getDailyHormonalInsightUseCase(
                cycleDay = cycleDay,
                totalCycleDays = fallbackCycleLength,
                periodDuration = currentCyclePeriodDuration,
                lutealPhaseLength = lutealPhaseLength
            )

            DashboardData(
                currentCycle = currentCycle,
                cycleDayNumber = cycleDay,
                currentPhase = phase,
                periodPrediction = prediction,
                countdownDays = countdownDays,
                daysLate = daysLate,
                isCurrentlyBleeding = isBleeding,
                totalCycleDays = fallbackCycleLength,
                periodDuration = currentCyclePeriodDuration,
                hormonalInsight = insight
            )
        }
    }
}
