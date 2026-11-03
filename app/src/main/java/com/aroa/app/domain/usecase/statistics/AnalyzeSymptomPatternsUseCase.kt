package com.aroa.app.domain.usecase.statistics

import com.aroa.app.data.local.datastore.UserPreferencesDataStore
import com.aroa.app.domain.model.AnomalyType
import com.aroa.app.domain.model.Cycle
import com.aroa.app.domain.model.CycleAnomalyNotice
import com.aroa.app.domain.model.CyclePatternReport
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
            if (prefs.trackingMode == com.aroa.app.domain.model.enums.TrackingMode.PREGNANCY) {
                CyclePatternReport(
                    completedCyclesCount = 0,
                    hasSufficientData = false,
                    anomalies = emptyList(),
                    recurringSymptoms = emptyList()
                )
            } else {
                analyze(allCycles, dailyLogs, categories, prefs.lutealPhaseLength)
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
                    clinicalGuidance = "Mild fluctuations can occur with stress, schedule shifts, or travel. If length differences exceed 7 days across 3+ consecutive cycles, discuss this pattern during your next gynecological appointment."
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
                    clinicalGuidance = "Cycles shorter than 21 days may reflect anovulation or shortened follicular phases. It is advisable to consult a clinician for thyroid and hormone evaluation."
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
                    clinicalGuidance = "Cycles exceeding 35 days suggest delayed follicular maturation or delayed ovulation. This is helpful context to share with your gynecologist."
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
                    clinicalGuidance = "Persistent bleeding beyond 8 days warrants medical screening to assess ferritin/iron stores and ensure structural wellness."
                )
            )
        }

        // 5. Recurring PMS Symptom Correlation in Luteal Window
        val optionNameMap = categories.flatMap { it.options }.associate { it.id to it.name }
        val logsByDate = dailyLogs.associate { it.date to it.selectedSymptomOptionIds }

        val symptomCycleCounts = mutableMapOf<String, Int>()

        for (cycle in completedCycles) {
            val cycleEnd = cycle.endDate ?: continue
            val lutealStart = cycleEnd.minusDays((lutealPhaseLength - 1).toLong().coerceAtLeast(0))
            val effectiveStart = if (lutealStart.isBefore(cycle.startDate)) cycle.startDate else lutealStart

            val cycleLutealSymptoms = mutableSetOf<String>()
            var curr = effectiveStart
            while (!curr.isAfter(cycleEnd)) {
                logsByDate[curr]?.let { cycleLutealSymptoms.addAll(it) }
                curr = curr.plusDays(1)
            }

            for (symptomId in cycleLutealSymptoms) {
                symptomCycleCounts[symptomId] = (symptomCycleCounts[symptomId] ?: 0) + 1
            }
        }

        val recurringPatterns = mutableListOf<RecurringSymptomPattern>()
        for ((symptomId, count) in symptomCycleCounts) {
            val freq = (count * 100) / completedCycles.size
            if (count >= 2 && freq >= 50) {
                val name = optionNameMap[symptomId] ?: symptomId.replace("_", " ").replaceFirstChar { it.uppercase() }
                recurringPatterns.add(
                    RecurringSymptomPattern(
                        symptomId = symptomId,
                        symptomName = name,
                        phase = CyclePhase.LUTEAL,
                        occurrenceCount = count,
                        totalCyclesAnalyzed = completedCycles.size,
                        frequencyPercent = freq,
                        clinicalInsight = getClinicalInsightForSymptom(name)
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

    private fun getClinicalInsightForSymptom(name: String): String = when {
        name.contains("Cramp", ignoreCase = true) ->
            "Pre-menstrual cramping correlates with physiological uterine prostaglandin release. Gentle heat therapy, magnesium glycinate, and anti-inflammatory foods can offer comfort."
        name.contains("Headache", ignoreCase = true) || name.contains("Migraine", ignoreCase = true) ->
            "Pre-menstrual headaches frequently correlate with the late-luteal estrogen drop. Stable hydration, electrolytes, and steady blood sugar provide support."
        name.contains("Bloat", ignoreCase = true) ->
            "Luteal progesterone elevation naturally slows gastrointestinal transit time, leading to mild fluid retention. Potassium-rich foods and light movement help restore balance."
        name.contains("Fatigue", ignoreCase = true) || name.contains("Tired", ignoreCase = true) ->
            "Restful evening wind-downs and complex carbohydrates support restorative sleep during your higher-metabolic luteal window."
        name.contains("Mood", ignoreCase = true) || name.contains("Irritab", ignoreCase = true) || name.contains("Anxi", ignoreCase = true) ->
            "Luteal mood shifts reflect normal progesterone and GABA receptor modulation. Prioritizing calm routines and compassionate boundaries is deeply supportive."
        name.contains("Tender", ignoreCase = true) || name.contains("Breast", ignoreCase = true) ->
            "Breast tenderness is mediated by elevated luteal progesterone and transient fluid retention in breast tissue. Supportive garments and reducing caffeine can help."
        name.contains("Acne", ignoreCase = true) || name.contains("Skin", ignoreCase = true) ->
            "Pre-menstrual breakouts correlate with progesterone increasing sebum production. Gentle cleansing and zinc-rich foods support skin clarity."
        else ->
            "This symptom consistently surfaces during your luteal phase across consecutive cycles. Consider noting its intensity for discussions with your healthcare provider."
    }
}
