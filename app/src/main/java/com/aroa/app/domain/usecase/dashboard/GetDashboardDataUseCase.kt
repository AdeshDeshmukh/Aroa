package com.aroa.app.domain.usecase.dashboard

import com.aroa.app.data.local.datastore.UserPreferencesDataStore
import com.aroa.app.domain.calculator.CycleCalculator
import com.aroa.app.domain.calculator.createCycleForecast
import com.aroa.app.domain.model.Cycle
import com.aroa.app.domain.model.DailyHormonalInsight
import com.aroa.app.domain.model.PeriodPrediction
import com.aroa.app.domain.model.PostpartumStatus
import com.aroa.app.domain.model.PregnancyStatus
import com.aroa.app.domain.model.enums.CyclePhase
import com.aroa.app.domain.model.enums.FlowIntensity
import com.aroa.app.domain.model.enums.TrackingMode
import com.aroa.app.domain.model.preferredByDate
import com.aroa.app.domain.repository.CycleRepository
import com.aroa.app.domain.repository.PeriodDayRepository
import com.aroa.app.domain.repository.UserProfileRepository
import com.aroa.app.domain.usecase.pregnancy.calculateTrackingStatus
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine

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
    val hormonalInsight: DailyHormonalInsight? = null,
    val trackingMode: TrackingMode = TrackingMode.MENSTRUAL,
    val pregnancyStatus: PregnancyStatus? = null,
    val postpartumStatus: PostpartumStatus? = null,
    val loggedFlowIntensity: FlowIntensity? = null,
    val showFertility: Boolean = false
)

class GetDashboardDataUseCase(
    private val cycleRepository: CycleRepository,
    private val periodDayRepository: PeriodDayRepository,
    private val userProfileRepository: UserProfileRepository,
    private val userPreferencesDataStore: UserPreferencesDataStore,
    private val getDailyHormonalInsightUseCase: GetDailyHormonalInsightUseCase = GetDailyHormonalInsightUseCase()
) {
    operator fun invoke(today: LocalDate = LocalDate.now()): Flow<DashboardData> =
        combine(
            cycleRepository.getAllCycles(),
            userProfileRepository.getUserProfile(),
            userPreferencesDataStore.userPreferences,
            periodDayRepository.getPeriodDaysBetween(today, today)
        ) { cycles, profile, prefs, todayPeriods ->
            val forecast = createCycleForecast(cycles, profile, prefs, today)
            val prediction = forecast.prediction
            val flow = todayPeriods.preferredByDate(cycles)[today]?.flowIntensity
            val cycleDay = forecast.cycleDayOn(today) ?: 1
            val phase = forecast.phaseOn(today, flow != null) ?: CyclePhase.UNKNOWN
            val lateDays = prediction?.let { CycleCalculator.computeLateDays(it.predictedStartDate, today) }
            val countdown = if (prediction != null && lateDays == null) {
                ChronoUnit.DAYS.between(today, prediction.predictedStartDate).toInt().coerceAtLeast(0)
            } else null
            val tracking = calculateTrackingStatus(prefs, today)
            val insight = if (forecast.showFertility && prediction != null && today < prediction.predictedStartDate) {
                getDailyHormonalInsightUseCase(cycleDay, forecast.cycleLength, forecast.periodDuration, prefs.lutealPhaseLength)
                    .takeIf { it.phase == phase }
            } else null
            DashboardData(
                currentCycle = forecast.anchor,
                cycleDayNumber = cycleDay,
                currentPhase = phase,
                periodPrediction = prediction,
                countdownDays = countdown,
                daysLate = lateDays,
                isCurrentlyBleeding = flow != null && prefs.trackingMode != TrackingMode.PREGNANCY,
                totalCycleDays = forecast.cycleLength,
                periodDuration = forecast.periodDuration,
                hormonalInsight = insight,
                trackingMode = tracking.trackingMode,
                pregnancyStatus = tracking.pregnancyStatus,
                postpartumStatus = tracking.postpartumStatus,
                loggedFlowIntensity = flow,
                showFertility = forecast.showFertility
            )
        }
}
