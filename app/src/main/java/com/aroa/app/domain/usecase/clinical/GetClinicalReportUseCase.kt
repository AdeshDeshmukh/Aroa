package com.aroa.app.domain.usecase.clinical

import com.aroa.app.domain.calculator.CycleCalculator
import com.aroa.app.domain.model.ClinicalCycleStrip
import com.aroa.app.domain.model.ClinicalReportSummary
import com.aroa.app.domain.model.ClinicalSymptomFrequency
import com.aroa.app.domain.model.Cycle
import com.aroa.app.domain.repository.CycleRepository
import com.aroa.app.domain.repository.DailyLogRepository
import com.aroa.app.domain.repository.SymptomRepository
import com.aroa.app.domain.repository.UserProfileRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

class GetClinicalReportUseCase(
    private val cycleRepository: CycleRepository,
    private val userProfileRepository: UserProfileRepository,
    private val dailyLogRepository: DailyLogRepository,
    private val symptomRepository: SymptomRepository
) {
    operator fun invoke(
        evaluationMonths: Int = 6,
        today: LocalDate = LocalDate.now(),
        patientRef: String = "Aroa-Patient"
    ): Flow<ClinicalReportSummary> {
        val startDate = today.minusMonths(evaluationMonths.toLong())

        return combine(
            cycleRepository.getAllCycles(),
            userProfileRepository.getUserProfile(),
            dailyLogRepository.getDailyLogsInRange(startDate, today),
            symptomRepository.getCategoriesWithOptions()
        ) { allCycles, profile, dailyLogs, categories ->
            val fallbackCycleLength = profile?.averageCycleLength ?: 28
            val fallbackPeriodDuration = profile?.averagePeriodDuration ?: 5

            // Filter cycles in evaluation period
            val filteredCycles = allCycles.filter { !it.startDate.isBefore(startDate) }
            val completedCycles = filteredCycles.filter { it.endDate != null && it.cycleLength != null }

            val avgCycleLength = if (completedCycles.isNotEmpty()) {
                CycleCalculator.calculateWeightedAverageCycleLength(completedCycles, fallbackCycleLength)
            } else {
                fallbackCycleLength.toDouble()
            }

            val avgPeriodDuration = if (filteredCycles.isNotEmpty()) {
                CycleCalculator.calculateAveragePeriodDuration(filteredCycles, fallbackPeriodDuration)
            } else {
                fallbackPeriodDuration.toDouble()
            }

            val sd = CycleCalculator.calculateCycleLengthSD(completedCycles)
            val regularity = CycleCalculator.getCycleRegularity(sd)

            val minLength = completedCycles.minOfOrNull { it.cycleLength ?: fallbackCycleLength } ?: fallbackCycleLength
            val maxLength = completedCycles.maxOfOrNull { it.cycleLength ?: fallbackCycleLength } ?: fallbackCycleLength

            val monthFormatter = DateTimeFormatter.ofPattern("MMM yyyy", Locale.getDefault())

            // Create Visual Cycle Strips
            val strips = filteredCycles.sortedByDescending { it.startDate }.mapIndexed { index, cycle ->
                val duration = cycle.periodDuration ?: fallbackPeriodDuration
                val length = cycle.cycleLength ?: fallbackCycleLength
                ClinicalCycleStrip(
                    cycleNumber = filteredCycles.size - index,
                    monthLabel = cycle.startDate.format(monthFormatter),
                    startDate = cycle.startDate,
                    endDate = cycle.endDate,
                    periodDuration = duration,
                    cycleLength = length
                )
            }

            // Tally symptoms from daily logs
            val allOptionsMap = categories.flatMap { it.options }.associateBy { it.id }
            val symptomCounts = mutableMapOf<String, Int>()
            var spottingCount = 0

            dailyLogs.forEach { log ->
                log.selectedSymptomOptionIds.forEach { optionId ->
                    if (optionId == "opt_dis_spotting") {
                        spottingCount++
                    }
                    symptomCounts[optionId] = (symptomCounts[optionId] ?: 0) + 1
                }
            }

            val topSymptoms = symptomCounts.entries
                .filter { allOptionsMap.containsKey(it.key) }
                .sortedByDescending { it.value }
                .take(6)
                .map { entry ->
                    val option = allOptionsMap[entry.key]
                    val symptomName = option?.name ?: entry.key
                    val timingPhase = when {
                        symptomName.contains("Cramp", ignoreCase = true) -> "Days 1–3 (Menstrual)"
                        symptomName.contains("Headache", ignoreCase = true) || symptomName.contains("Migraine", ignoreCase = true) -> "Late Luteal"
                        symptomName.contains("Tender", ignoreCase = true) || symptomName.contains("Breast", ignoreCase = true) -> "Mid–Late Luteal"
                        symptomName.contains("Egg-white", ignoreCase = true) -> "Ovulatory Window"
                        else -> "Variable across cycle"
                    }
                    ClinicalSymptomFrequency(
                        symptomId = entry.key,
                        symptomName = symptomName,
                        occurrences = entry.value,
                        totalCycles = filteredCycles.size.coerceAtLeast(1),
                        typicalTimingPhase = timingPhase
                    )
                }

            ClinicalReportSummary(
                patientId = patientRef,
                evaluationMonths = evaluationMonths,
                generatedDate = today,
                lastMenstrualPeriod = filteredCycles.maxByOrNull { it.startDate }?.startDate,
                completedCycleCount = completedCycles.size,
                averageCycleLength = avgCycleLength,
                cycleLengthVariance = sd,
                regularity = regularity,
                averagePeriodDuration = avgPeriodDuration,
                minCycleLength = minLength,
                maxCycleLength = maxLength,
                intermenstrualSpottingCount = spottingCount,
                cycleStrips = strips,
                topSymptoms = topSymptoms
            )
        }
    }
}

