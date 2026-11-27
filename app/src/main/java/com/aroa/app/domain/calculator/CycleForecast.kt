package com.aroa.app.domain.calculator

import com.aroa.app.data.local.datastore.UserPreferences
import com.aroa.app.domain.model.Cycle
import com.aroa.app.domain.model.PeriodPrediction
import com.aroa.app.domain.model.UserProfile
import com.aroa.app.domain.model.enums.CyclePhase
import com.aroa.app.domain.model.enums.CycleRegularity
import com.aroa.app.domain.model.enums.TrackingMode
import java.time.LocalDate
import java.time.temporal.ChronoUnit

internal data class CycleForecast(
    val anchor: Cycle?,
    val prediction: PeriodPrediction?,
    val showFertility: Boolean,
    val cycleLength: Int,
    val periodDuration: Int
) {
    fun cycleDayOn(date: LocalDate): Int? =
        anchor?.let { CycleCalculator.calculateCycleDayNumber(it.startDate, date) }

    fun phaseOn(date: LocalDate, loggedFlow: Boolean): CyclePhase? {
        if (loggedFlow) return CyclePhase.MENSTRUAL
        val estimate = prediction ?: return null
        val start = anchor?.startDate ?: return null
        if (date < start || date > estimate.predictedEndDate) return null
        if (date >= estimate.predictedStartDate) return CyclePhase.MENSTRUAL
        if (!showFertility) return null
        if (date < start.plusDays(periodDuration.toLong())) return CyclePhase.MENSTRUAL
        return when {
            date < estimate.estimatedOvulationDate -> CyclePhase.FOLLICULAR
            date == estimate.estimatedOvulationDate -> CyclePhase.OVULATORY
            else -> CyclePhase.LUTEAL
        }
    }
}

internal fun createCycleForecast(
    cycles: List<Cycle>,
    profile: UserProfile?,
    prefs: UserPreferences,
    today: LocalDate
): CycleForecast {
    val latestFirst = cycles.filter { it.startDate <= today }.sortedByDescending(Cycle::startDate)
    val anchor = latestFirst.firstOrNull()
    val fallbackLength = profile?.averageCycleLength ?: 28
    val fallbackDuration = profile?.averagePeriodDuration ?: 5
    val observedDuration = anchor?.periodDuration?.takeIf { it > 0 } ?: fallbackDuration
    val mayEstimate = prefs.protectedFieldsAvailable && prefs.trackingMode == TrackingMode.MENSTRUAL
    val completed = latestFirst.filter { it.endDate != null && it.cycleLength != null && !it.isExcludedFromCalculations }
    val predicted = if (mayEstimate && anchor != null && !anchor.isExcludedFromCalculations) {
        CycleCalculator.predictNextPeriod(
            lastPeriodStart = anchor.startDate,
            completedCycles = completed,
            userDefaultCycleLength = fallbackLength,
            userDefaultPeriodDuration = fallbackDuration,
            lutealPhaseLength = prefs.lutealPhaseLength
        )
    } else null
    val showFertility = predicted != null && anchor != null && !prefs.suppressFertilityEstimates &&
        predicted.basedOnCycleCount >= 3 &&
        CycleCalculator.getCycleRegularity(CycleCalculator.calculateCycleLengthSD(completed)) != CycleRegularity.HIGHLY_IRREGULAR &&
        predicted.fertileWindowStart >= anchor.startDate.plusDays(observedDuration.toLong())

    return CycleForecast(
        anchor = anchor,
        prediction = predicted,
        showFertility = showFertility,
        cycleLength = if (predicted != null && anchor != null) {
            ChronoUnit.DAYS.between(anchor.startDate, predicted.predictedStartDate).toInt()
        } else fallbackLength,
        periodDuration = observedDuration
    )
}
