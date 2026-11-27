package com.aroa.app.domain.usecase.clinical

import com.aroa.app.domain.calculator.summarizeObservedCycles
import com.aroa.app.domain.model.ClinicalCycleStrip
import com.aroa.app.domain.model.ClinicalReportSummary
import com.aroa.app.domain.model.ClinicalSymptomFrequency
import com.aroa.app.domain.model.Cycle
import com.aroa.app.domain.model.cycleAt
import com.aroa.app.domain.model.enums.FlowIntensity
import com.aroa.app.domain.repository.CycleRepository
import com.aroa.app.domain.repository.DailyLogRepository
import com.aroa.app.domain.repository.PeriodDayRepository
import com.aroa.app.domain.repository.SymptomRepository
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.util.Locale
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine

class GetClinicalReportUseCase(
    private val cycleRepository: CycleRepository,
    private val periodDayRepository: PeriodDayRepository,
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
            periodDayRepository.getPeriodDaysBetween(startDate, today),
            dailyLogRepository.getDailyLogsInRange(startDate, today),
            symptomRepository.getCategoriesWithOptions()
        ) { allCycles, periods, logs, categories ->
            val chosenCycles = allCycles.filter { it.startDate in startDate..today }.sortedByDescending(Cycle::startDate)
            val metrics = summarizeObservedCycles(chosenCycles)
            val monthFormat = DateTimeFormatter.ofPattern("MMM yyyy", Locale.getDefault())
            val optionNames = categories.flatMap { it.options }.associate { it.id to it.name }
            val datesBySymptom = mutableMapOf<String, MutableSet<LocalDate>>()

            for (log in logs) {
                for (symptom in log.selectedSymptomOptionIds) {
                    datesBySymptom.getOrPut(symptom) { mutableSetOf() }.add(log.date)
                }
            }
            val countedSpotting = datesBySymptom["opt_dis_spotting"].orEmpty() +
                periods.filter { it.flowIntensity == FlowIntensity.SPOTTING }.map { it.date }
            val knownTimeline = allCycles.filter { it.startDate <= today }.sortedByDescending(Cycle::startDate)
            val topSymptoms = datesBySymptom.entries
                .sortedWith(compareByDescending<Map.Entry<String, Set<LocalDate>>> { it.value.size }.thenBy { it.key })
                .take(6)
                .map { (symptomId, dates) ->
                    val matched = dates.mapNotNull { date ->
                        val cycle = knownTimeline.cycleAt(date) ?: return@mapNotNull null
                        cycle.id to (ChronoUnit.DAYS.between(cycle.startDate, date).toInt() + 1)
                    }
                    val cycleDays = matched.map { it.second }.sorted()
                    val earliest = cycleDays.firstOrNull()
                    val latest = cycleDays.lastOrNull()
                    val timing = when {
                        earliest == null -> "No recorded cycle timing"
                        earliest == latest -> "Cycle day $earliest"
                        else -> "Cycle days $earliest–$latest"
                    }
                    val outside = dates.size - matched.size
                    ClinicalSymptomFrequency(
                        symptomId = symptomId,
                        symptomName = optionNames[symptomId] ?: "Recorded symptom",
                        loggedDays = dates.size,
                        affectedCycles = matched.map { it.first }.distinct().size,
                        timingSummary = if (outside in 1 until dates.size) "$timing · $outside outside" else timing
                    )
                }
            ClinicalReportSummary(
                patientId = patientRef,
                evaluationMonths = evaluationMonths,
                generatedDate = today,
                lastMenstrualPeriod = knownTimeline.firstOrNull()?.startDate,
                completedCycleCount = metrics.usableCycleCount,
                lengthSampleCount = metrics.lengthSampleCount,
                durationSampleCount = metrics.durationSampleCount,
                averageCycleLength = metrics.averageLength,
                cycleLengthVariance = metrics.standardDeviation,
                regularity = metrics.regularity,
                averagePeriodDuration = metrics.averagePeriodDuration,
                minCycleLength = metrics.minLength,
                maxCycleLength = metrics.maxLength,
                intermenstrualSpottingCount = countedSpotting.size,
                cycleStrips = chosenCycles.mapIndexed { index, cycle ->
                    ClinicalCycleStrip(
                        cycleNumber = chosenCycles.size - index,
                        monthLabel = cycle.startDate.format(monthFormat),
                        startDate = cycle.startDate,
                        endDate = cycle.endDate,
                        periodDuration = cycle.periodDuration?.takeIf { it > 0 },
                        cycleLength = cycle.cycleLength?.takeIf { it > 0 },
                        isExcluded = cycle.isExcludedFromCalculations
                    )
                },
                topSymptoms = topSymptoms
            )
        }
    }
}
