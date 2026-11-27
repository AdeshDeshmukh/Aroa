package com.aroa.app.domain.calculator

import com.aroa.app.domain.model.Cycle
import com.aroa.app.domain.model.enums.CycleRegularity

internal data class ObservedCycleMetrics(
    val averageLength: Double?,
    val averagePeriodDuration: Double?,
    val minLength: Int?,
    val maxLength: Int?,
    val standardDeviation: Double?,
    val regularity: CycleRegularity?,
    val usableCycleCount: Int,
    val lengthSampleCount: Int,
    val durationSampleCount: Int
)

internal fun summarizeObservedCycles(cycles: List<Cycle>): ObservedCycleMetrics {
    val usable = cycles.filter { !it.isExcludedFromCalculations }
    val completed = usable.filter { it.endDate != null && (it.cycleLength ?: 0) > 0 }
        .sortedByDescending(Cycle::startDate)
    val lengths = completed.mapNotNull(Cycle::cycleLength)
    val durationSamples = completed.mapNotNull(Cycle::periodDuration).filter { it > 0 }
    val deviation = if (completed.size >= 2) CycleCalculator.calculateCycleLengthSD(completed) else null
    return ObservedCycleMetrics(
        averageLength = if (completed.isEmpty()) null else CycleCalculator.calculateWeightedAverageCycleLength(completed),
        averagePeriodDuration = if (durationSamples.isEmpty()) null else durationSamples.average(),
        minLength = lengths.minOrNull(),
        maxLength = lengths.maxOrNull(),
        standardDeviation = deviation,
        regularity = deviation?.let(CycleCalculator::getCycleRegularity),
        usableCycleCount = completed.size,
        lengthSampleCount = minOf(completed.size, 6),
        durationSampleCount = durationSamples.size
    )
}
