package com.aroa.app.domain.usecase.statistics

import com.aroa.app.domain.calculator.CycleCalculator
import com.aroa.app.domain.model.CycleChartPoint
import com.aroa.app.domain.model.CycleStatistics
import com.aroa.app.domain.model.enums.CycleRegularity
import com.aroa.app.domain.model.enums.TimeWindow
import com.aroa.app.domain.repository.CycleRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.time.LocalDate

class GetCycleStatisticsUseCase(
    private val cycleRepository: CycleRepository
) {

    operator fun invoke(timeWindow: TimeWindow, today: LocalDate = LocalDate.now()): Flow<CycleStatistics> {
        return cycleRepository.getAllCycles().map { allCycles ->
            val completed = allCycles.filter { it.endDate != null && it.cycleLength != null }

            val cutoffDate: LocalDate? = when (timeWindow) {
                TimeWindow.THREE_MONTHS -> today.minusMonths(3)
                TimeWindow.SIX_MONTHS -> today.minusMonths(6)
                TimeWindow.ONE_YEAR -> today.minusYears(1)
                TimeWindow.ALL_TIME -> null
            }

            val windowCycles = if (cutoffDate != null) {
                completed.filter { !it.startDate.isBefore(cutoffDate) }
            } else {
                completed
            }.sortedBy { it.startDate }

            val usableCycles = windowCycles.filter { !it.isExcludedFromCalculations }

            val avgCycleLength = CycleCalculator.calculateWeightedAverageCycleLength(
                completedCycles = usableCycles.reversed(), // newest first for WMA
                fallbackCycleLength = 28
            )

            val avgPeriodDuration = CycleCalculator.calculateAveragePeriodDuration(
                cycles = usableCycles,
                fallbackDuration = 5
            )

            val lengths = usableCycles.mapNotNull { it.cycleLength }
            val minLength = lengths.minOrNull() ?: 28
            val maxLength = lengths.maxOrNull() ?: 28

            val sd = CycleCalculator.calculateCycleLengthSD(usableCycles)
            val regularity = if (usableCycles.size >= 2) {
                CycleCalculator.getCycleRegularity(sd)
            } else {
                CycleRegularity.REGULAR
            }

            val chartPoints = windowCycles.map { cycle ->
                CycleChartPoint(
                    cycleId = cycle.id,
                    startDate = cycle.startDate,
                    cycleLength = cycle.cycleLength ?: 28,
                    isExcluded = cycle.isExcludedFromCalculations
                )
            }

            CycleStatistics(
                averageCycleLength = avgCycleLength,
                averagePeriodDuration = avgPeriodDuration,
                minCycleLength = minLength,
                maxCycleLength = maxLength,
                regularity = regularity,
                completedCycleCount = windowCycles.size,
                chartPoints = chartPoints
            )
        }
    }
}

