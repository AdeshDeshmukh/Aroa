package com.aroa.app.domain.usecase.sleep

import com.aroa.app.data.local.datastore.UserPreferencesDataStore
import com.aroa.app.domain.calculator.CycleCalculator
import com.aroa.app.domain.model.Cycle
import com.aroa.app.domain.model.enums.CyclePhase
import com.aroa.app.domain.model.enums.TrackingMode
import com.aroa.app.domain.model.sleep.DailySleepRecord
import com.aroa.app.domain.model.sleep.SleepCycleTrendData
import com.aroa.app.domain.model.sleep.SleepPhaseSummary
import com.aroa.app.domain.model.sleep.SleepTrendAnalysis
import com.aroa.app.domain.model.sleep.SleepTrendRange
import com.aroa.app.domain.repository.CycleRepository
import com.aroa.app.domain.repository.DailyLogRepository
import java.time.LocalDate
import java.time.format.TextStyle
import java.util.Locale
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine

class GetSleepCycleTrendsUseCase(
    private val dailyLogRepository: DailyLogRepository,
    private val cycleRepository: CycleRepository,
    private val userPreferencesDataStore: UserPreferencesDataStore
) {

    operator fun invoke(
        range: SleepTrendRange = SleepTrendRange.SEVEN_DAYS,
        today: LocalDate = LocalDate.now()
    ): Flow<SleepCycleTrendData> {
        val startDate = today.minusDays((range.days - 1).toLong())

        return combine(
            dailyLogRepository.getDailyLogsInRange(startDate, today),
            cycleRepository.getAllCycles(),
            userPreferencesDataStore.userPreferences
        ) { logs, cycles, prefs ->
            val byDate = logs.associateBy { it.date }
            val orderedCycles = cycles.filter { it.startDate <= today }.sortedByDescending { it.startDate }
            val records = (0 until range.days).map { offset ->
                val date = startDate.plusDays(offset.toLong())
                val log = byDate[date]
                val phase = if (prefs.trackingMode == TrackingMode.MENSTRUAL && prefs.protectedFieldsAvailable) {
                    val position = orderedCycles.indexOfFirst { it.startDate <= date }
                    determinePhase(
                        date = date,
                        cycle = orderedCycles.getOrNull(position),
                        nextStart = orderedCycles.getOrNull(position - 1)?.startDate,
                        allowEstimates = !prefs.suppressFertilityEstimates,
                        lutealDays = prefs.lutealPhaseLength
                    )
                } else {
                    CyclePhase.UNKNOWN
                }
                DailySleepRecord(
                    date = date,
                    dayLabel = date.dayOfWeek.getDisplayName(TextStyle.SHORT, Locale.getDefault()),
                    hours = log?.sleepHours?.takeIf { it in 0f..24f },
                    quality = log?.sleepQuality,
                    phase = phase,
                    isToday = date == today
                )
            }

            val logged = records.filter { it.hours != null }
            val summaries = logged
                .filter { it.phase != CyclePhase.UNKNOWN }
                .groupBy { it.phase }
                .mapValues { (_, days) ->
                    SleepPhaseSummary(days.mapNotNull { it.hours }.average().toFloat(), days.size)
                }

            SleepCycleTrendData(
                records = records,
                analysis = SleepTrendAnalysis(
                    overallAverageHours = logged.takeIf { it.isNotEmpty() }
                        ?.mapNotNull { it.hours }?.average()?.toFloat(),
                    loggedDaysCount = logged.size,
                    phaseSummaries = summaries
                )
            )
        }
    }

    private fun determinePhase(
        date: LocalDate,
        cycle: Cycle?,
        nextStart: LocalDate?,
        allowEstimates: Boolean,
        lutealDays: Int
    ): CyclePhase {
        if (cycle == null || cycle.isExcludedFromCalculations) return CyclePhase.UNKNOWN
        if (cycle.endDate?.let { date > it } == true) return CyclePhase.UNKNOWN

        val day = CycleCalculator.calculateCycleDayNumber(cycle.startDate, date) ?: return CyclePhase.UNKNOWN
        val periodDays = cycle.periodEndDate?.let { CycleCalculator.calculateCycleDayNumber(cycle.startDate, it) }
            ?: cycle.periodDuration?.takeIf { it > 0 }
        if (day == 1 || (periodDays != null && day <= periodDays)) return CyclePhase.MENSTRUAL

        // A completed, recorded interval provides context for a historical estimate only.
        if (!allowEstimates || nextStart == null || cycle.endDate != nextStart.minusDays(1) || periodDays == null) {
            return CyclePhase.UNKNOWN
        }
        val length = CycleCalculator.calculateCycleLength(cycle.startDate, nextStart)
        if (length <= lutealDays || day > length || periodDays > length) return CyclePhase.UNKNOWN
        return CycleCalculator.determineCyclePhase(day, periodDays, length, lutealDays)
    }
}
