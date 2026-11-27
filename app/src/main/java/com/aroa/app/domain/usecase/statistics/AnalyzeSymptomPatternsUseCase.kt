package com.aroa.app.domain.usecase.statistics

import com.aroa.app.data.local.datastore.UserPreferencesDataStore
import com.aroa.app.domain.model.AnomalyType
import com.aroa.app.domain.model.Cycle
import com.aroa.app.domain.model.CycleAnomalyNotice
import com.aroa.app.domain.model.CyclePatternReport
import com.aroa.app.domain.model.cycleAt
import com.aroa.app.domain.model.DailyLog
import com.aroa.app.domain.model.RecurringSymptomPattern
import com.aroa.app.domain.model.SymptomCategory
import com.aroa.app.domain.model.enums.CyclePhase
import com.aroa.app.domain.repository.CycleRepository
import com.aroa.app.domain.repository.DailyLogRepository
import com.aroa.app.domain.repository.SymptomRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import java.time.LocalDate

class AnalyzeSymptomPatternsUseCase(
    private val cycleRepository: CycleRepository,
    private val dailyLogRepository: DailyLogRepository,
    private val symptomRepository: SymptomRepository,
    private val userPreferencesDataStore: UserPreferencesDataStore
) {

    operator fun invoke(): Flow<CyclePatternReport> {
        val today = LocalDate.now()
        val evaluationPeriodStart = today.minusYears(1)

        return combine(
            cycleRepository.getAllCycles(),
            dailyLogRepository.getDailyLogsInRange(evaluationPeriodStart, today),
            symptomRepository.getCategoriesWithOptions(),
            userPreferencesDataStore.userPreferences
        ) { allCycles, dailyLogs, categories, prefs ->
            if (!prefs.protectedFieldsAvailable || prefs.trackingMode != com.aroa.app.domain.model.enums.TrackingMode.MENSTRUAL) {
                CyclePatternReport(
                    completedCyclesCount = 0,
                    hasSufficientData = false,
                    anomalies = emptyList(),
                    recurringSymptoms = emptyList()
                )
            } else {
                val recent = allCycles.filter { it.startDate <= today && (it.endDate == null || it.endDate >= evaluationPeriodStart) }
                analyze(recent, dailyLogs, categories, prefs.lutealPhaseLength)
            }
        }
    }

    fun analyze(
        allCycles: List<Cycle>,
        dailyLogs: List<DailyLog>,
        categories: List<SymptomCategory>,
        lutealPhaseLength: Int = 14
    ): CyclePatternReport {
        val completedCycles = allCycles
            .filter { it.endDate != null && it.cycleLength != null && !it.isExcludedFromCalculations }
            .sortedBy { it.startDate }

        if (completedCycles.size < 2) {
            return CyclePatternReport(
                completedCyclesCount = completedCycles.size,
                hasSufficientData = false
            )
        }

        val anomalies = mutableListOf<CycleAnomalyNotice>()
        val lengths = completedCycles.mapNotNull { it.cycleLength }
        val minLen = lengths.minOrNull() ?: 28
        val maxLen = lengths.maxOrNull() ?: 28

        // 1. Check Cycle Length Variation (> 7 days)
        if (maxLen - minLen > 7) {
            anomalies.add(
                CycleAnomalyNotice(
                    type = AnomalyType.IRREGULAR_CYCLE_LENGTH,
                    title = "Cycle Length Variation (>7 days)",
                    description = "Your recent cycles vary by ${maxLen - minLen} days (${minLen}–${maxLen} days).",
                    clinicalGuidance = ""
                )
            )
        }

        // 2. Check Frequent Cycles (< 21 days - FIGO polymenorrhea criteria)
        val shortCycles = completedCycles.filter { (it.cycleLength ?: 28) < 21 }
        if (shortCycles.isNotEmpty()) {
            anomalies.add(
                CycleAnomalyNotice(
                    type = AnomalyType.FREQUENT_CYCLES,
                    title = "Shorter Cycles (<21 days)",
                    description = "${shortCycles.size} cycle(s) lasted under 21 days.",
                    clinicalGuidance = ""
                )
            )
        }

        // 3. Check Infrequent Cycles (> 35 days - FIGO oligomenorrhea criteria)
        val longCycles = completedCycles.filter { (it.cycleLength ?: 28) > 35 }
        if (longCycles.isNotEmpty()) {
            anomalies.add(
                CycleAnomalyNotice(
                    type = AnomalyType.INFREQUENT_CYCLES,
                    title = "Longer Cycles (>35 days)",
                    description = "${longCycles.size} cycle(s) lasted over 35 days.",
                    clinicalGuidance = ""
                )
            )
        }

        // 4. Check Prolonged Bleeding (> 8 days)
        val prolongedPeriods = completedCycles.filter { (it.periodDuration ?: 5) > 8 }
        if (prolongedPeriods.isNotEmpty()) {
            anomalies.add(
                CycleAnomalyNotice(
                    type = AnomalyType.PROLONGED_MENSTRUATION,
                    title = "Extended Period Flow (>8 days)",
                    description = "Menstrual bleeding exceeded 8 days in ${prolongedPeriods.size} recorded cycle(s).",
                    clinicalGuidance = ""
                )
            )
        }

        // 5. Recurring PMS Symptom Correlation in Luteal Window
        val optionNameMap = categories.flatMap { it.options }.associate { it.id to it.name }
        val observationsByCycle = dailyLogs.mapNotNull { log ->
            allCycles.cycleAt(log.date)?.let { it.id to log }
        }.groupBy({ it.first }, { it.second })

        val symptomCycleCounts = mutableMapOf<String, Int>()
        val windowDays = lutealPhaseLength.coerceAtLeast(1)
        var cyclesWithEntries = 0

        for (cycle in completedCycles) {
            val cycleEnd = cycle.endDate ?: continue
            val effectiveStart = maxOf(cycle.startDate, cycleEnd.minusDays(windowDays.toLong() - 1))
            val observations = observationsByCycle[cycle.id].orEmpty().filter { it.date in effectiveStart..cycleEnd }
            if (observations.isEmpty()) continue
            cyclesWithEntries++
            val cycleLutealSymptoms = observations.flatMap { it.selectedSymptomOptionIds }.toSet()

            for (symptomId in cycleLutealSymptoms) {
                symptomCycleCounts[symptomId] = (symptomCycleCounts[symptomId] ?: 0) + 1
            }
        }

        val recurringPatterns = mutableListOf<RecurringSymptomPattern>()
        for ((symptomId, count) in symptomCycleCounts) {
            val freq = (count * 100) / cyclesWithEntries
            if (count >= 2 && freq >= 50) {
                val name = optionNameMap[symptomId] ?: symptomId.replace("_", " ").replaceFirstChar { it.uppercase() }
                recurringPatterns.add(
                    RecurringSymptomPattern(
                        symptomId = symptomId,
                        symptomName = name,
                        phase = CyclePhase.LUTEAL,
                        occurrenceCount = count,
                        totalCyclesAnalyzed = cyclesWithEntries,
                        frequencyPercent = freq,
                        clinicalInsight = "Logged in $count of $cyclesWithEntries cycles with entries in their final $windowDays days."
                    )
                )
            }
        }

        recurringPatterns.sortByDescending { it.frequencyPercent }

        return CyclePatternReport(
            recurringSymptoms = recurringPatterns,
            anomalies = anomalies,
            completedCyclesCount = completedCycles.size,
            hasSufficientData = true
        )
    }
}
