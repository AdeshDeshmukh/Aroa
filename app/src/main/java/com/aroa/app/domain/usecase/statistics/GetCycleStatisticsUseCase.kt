package com.aroa.app.domain.usecase.statistics

import com.aroa.app.domain.calculator.summarizeObservedCycles
import com.aroa.app.domain.model.CycleChartPoint
import com.aroa.app.domain.model.CycleStatistics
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
            val completed = allCycles.filter { it.startDate <= today && it.endDate != null && (it.cycleLength ?: 0) > 0 }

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

            val metrics = summarizeObservedCycles(windowCycles)

            val chartPoints = windowCycles.map { cycle ->
                CycleChartPoint(
                    cycleId = cycle.id,
                    startDate = cycle.startDate,
                    cycleLength = checkNotNull(cycle.cycleLength),
                    isExcluded = cycle.isExcludedFromCalculations
                )
            }

            CycleStatistics(
                averageCycleLength = metrics.averageLength,
                averagePeriodDuration = metrics.averagePeriodDuration,
                minCycleLength = metrics.minLength,
                maxCycleLength = metrics.maxLength,
                regularity = metrics.regularity,
                completedCycleCount = windowCycles.size,
                chartPoints = chartPoints,
                usableCycleCount = metrics.usableCycleCount,
                lengthSampleCount = metrics.lengthSampleCount,
                durationSampleCount = metrics.durationSampleCount
            )
        }
    }
}

