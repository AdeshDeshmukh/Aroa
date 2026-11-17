package com.aroa.app.domain.usecase.sleep

import com.aroa.app.data.local.datastore.UserPreferencesDataStore
import com.aroa.app.domain.calculator.CycleCalculator
import com.aroa.app.domain.model.enums.CyclePhase
import com.aroa.app.domain.model.sleep.DailySleepRecord
import com.aroa.app.domain.model.sleep.SleepCycleTrendData
import com.aroa.app.domain.model.sleep.SleepTrendAnalysis
import com.aroa.app.domain.model.sleep.SleepTrendRange
import com.aroa.app.domain.repository.CycleRepository
import com.aroa.app.domain.repository.DailyLogRepository
import com.aroa.app.domain.repository.UserProfileRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import java.time.LocalDate
import java.time.format.TextStyle
import java.util.Locale

class GetSleepCycleTrendsUseCase(
    private val dailyLogRepository: DailyLogRepository,
    private val cycleRepository: CycleRepository,
    private val userProfileRepository: UserProfileRepository,
    private val userPreferencesDataStore: UserPreferencesDataStore
) {

    operator fun invoke(
        range: SleepTrendRange = SleepTrendRange.SEVEN_DAYS,
        today: LocalDate = LocalDate.now()
    ): Flow<SleepCycleTrendData> {
        val startDate = today.minusDays((range.days - 1).toLong())

        return combine(
            dailyLogRepository.getDailyLogsInRange(startDate, today),
            cycleRepository.observeCurrentCycle(),
            userProfileRepository.getUserProfile(),
            userPreferencesDataStore.userPreferences
        ) { logs, currentCycle, userProfile, prefs ->
            val fallbackCycleLength = userProfile?.averageCycleLength ?: 28
            val fallbackPeriodDuration = userProfile?.averagePeriodDuration ?: 5
            val lutealPhaseLength = prefs.lutealPhaseLength
            val cycleStart = currentCycle?.startDate ?: today

            val records = (0 until range.days).map { offset ->
                val date = startDate.plusDays(offset.toLong())
                val dayLog = logs.find { it.date == date }

                val cycleDay = if (!date.isBefore(cycleStart)) {
                    (date.toEpochDay() - cycleStart.toEpochDay()).toInt() + 1
                } else {
                    val daysBefore = (cycleStart.toEpochDay() - date.toEpochDay()).toInt()
                    val modDay = (fallbackCycleLength - (daysBefore % fallbackCycleLength)) % fallbackCycleLength
                    if (modDay == 0) fallbackCycleLength else modDay
                }

                val phase = CycleCalculator.determineCyclePhase(
                    cycleDay = cycleDay,
                    periodDuration = fallbackPeriodDuration,
                    cycleLength = fallbackCycleLength,
                    lutealPhaseLength = lutealPhaseLength
                )

                DailySleepRecord(
                    date = date,
                    dayLabel = date.dayOfWeek.getDisplayName(TextStyle.SHORT, Locale.getDefault()),
                    hours = dayLog?.sleepHours,
                    quality = dayLog?.sleepQuality,
                    phase = phase,
                    isToday = date == today
                )
            }

            val loggedRecords = records.filter { it.hours != null && it.hours > 0f }
            val overallAvg = if (loggedRecords.isNotEmpty()) {
                loggedRecords.map { it.hours!! }.sum() / loggedRecords.size
            } else {
                0f
            }

            val follicularLogs = loggedRecords.filter { it.phase == CyclePhase.FOLLICULAR }
            val follicularAvg = if (follicularLogs.isNotEmpty()) {
                follicularLogs.map { it.hours!! }.sum() / follicularLogs.size
            } else null

            val lutealLogs = loggedRecords.filter { it.phase == CyclePhase.LUTEAL }
            val lutealAvg = if (lutealLogs.isNotEmpty()) {
                lutealLogs.map { it.hours!! }.sum() / lutealLogs.size
            } else null

            val menstrualLogs = loggedRecords.filter { it.phase == CyclePhase.MENSTRUAL }
            val menstrualAvg = if (menstrualLogs.isNotEmpty()) {
                menstrualLogs.map { it.hours!! }.sum() / menstrualLogs.size
            } else null

            val insight = when {
                lutealAvg != null && follicularAvg != null && lutealAvg < (follicularAvg - 0.4f) -> {
                    val diff = String.format(Locale.US, "%.1f", follicularAvg - lutealAvg)
                    "Progesterone Thermoregulation: You average ${diff}h less sleep in Luteal vs Follicular. Progesterone elevates core temp (+0.3°C), shortening deep REM. Keep your bedroom cool (~18°C) to sleep deeper."
                }
                menstrualAvg != null && menstrualAvg >= 8.0f -> {
                    val hoursStr = String.format(Locale.US, "%.1f", menstrualAvg)
                    "Restorative Hibernation: Averaging ${hoursStr}h during menstruation honors peak uterine energy expenditure and cellular repair."
                }
                overallAvg in 7.0f..8.5f -> {
                    val hoursStr = String.format(Locale.US, "%.1f", overallAvg)
                    "Optimal Hormonal Recovery: Your average sleep of ${hoursStr}h promotes balanced cortisol and steady metabolic rhythms."
                }
                overallAvg > 0f && overallAvg < 6.5f -> {
                    "Sleep Deficit Alert: Averaging under 6.5h elevates cortisol, which can delay ovulation or exacerbate cramps. Aim for a calming 20-min wind-down tonight."
                }
                else -> {
                    "Log your rest with one tap each morning to uncover how your biological cycle influences your sleep architecture."
                }
            }

            val analysis = SleepTrendAnalysis(
                overallAverageHours = overallAvg,
                loggedDaysCount = loggedRecords.size,
                follicularAverageHours = follicularAvg,
                lutealAverageHours = lutealAvg,
                menstrualAverageHours = menstrualAvg,
                correlationInsight = insight,
                hasSleepDeficit = overallAvg > 0f && overallAvg < 6.5f
            )

            SleepCycleTrendData(
                records = records,
                analysis = analysis
            )
        }
    }
}
