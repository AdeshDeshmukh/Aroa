package com.aroa.domain.calculator

import com.aroa.domain.model.Cycle
import com.aroa.domain.model.PeriodPrediction
import com.aroa.domain.model.enums.CyclePhase
import com.aroa.domain.model.enums.CycleRegularity
import kotlinx.datetime.Clock
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.daysUntil
import kotlinx.datetime.minus
import kotlinx.datetime.plus
import kotlinx.datetime.todayIn
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.roundToLong
import kotlin.math.sqrt

/**
 * Pure, stateless, auditable calculation engine for cycle statistics,
 * weighted averages, predictions, and phase classification.
 * Specified in docs/CYCLE_CALCULATION_SPEC.md.
 */
object CycleCalculator {

    const val MIN_REGULAR_CYCLE_DAYS = 21
    const val MAX_REGULAR_CYCLE_DAYS = 35
    const val DEFAULT_LUTEAL_PHASE_DAYS = 14
    const val DEFAULT_GAP_TOLERANCE_DAYS = 1

    /**
     * Calculates cycle length: next_cycle.startDate - current_cycle.startDate in days.
     */
    fun calculateCycleLength(cycleStart: LocalDate, nextCycleStart: LocalDate): Int {
        return cycleStart.daysUntil(nextCycleStart)
    }

    /**
     * Checks if a cycle duration is unusually short (< 21 days).
     */
    fun isShortCycle(cycleStart: LocalDate, nextCycleStart: LocalDate): Boolean {
        return calculateCycleLength(cycleStart, nextCycleStart) < MIN_REGULAR_CYCLE_DAYS
    }

    /**
     * Calculates 1-indexed cycle day number for a given target date.
     * Day 1 is the cycle start date.
     * Returns null if targetDate is before cycleStartDate.
     */
    fun calculateCycleDayNumber(cycleStartDate: LocalDate, targetDate: LocalDate): Int? {
        if (targetDate < cycleStartDate) return null
        return cycleStartDate.daysUntil(targetDate) + 1
    }

    /**
     * Counts active period duration in days starting from the cycle start date,
     * applying gap tolerance for 1-day breaks.
     */
    fun calculatePeriodDuration(
        periodDays: List<LocalDate>,
        cycleStartDate: LocalDate,
        gapToleranceDays: Int = DEFAULT_GAP_TOLERANCE_DAYS
    ): Int {
        if (periodDays.isEmpty()) return 0
        val sorted = periodDays.filter { it >= cycleStartDate }.sorted()
        if (sorted.isEmpty()) return 0

        var duration = 1
        var lastDate = sorted.first()

        for (i in 1 until sorted.size) {
            val current = sorted[i]
            val gap = lastDate.daysUntil(current)
            if (gap <= gapToleranceDays + 1) {
                duration += gap
                lastDate = current
            } else {
                break
            }
        }
        return duration
    }

    /**
     * Weighted Moving Average (WMA) for cycle length.
     * Gives higher weight to recent cycles: [3, 3, 2, 2, 1, 1].
     */
    fun calculateWeightedAverageCycleLength(
        completedCycles: List<Cycle>,
        fallbackCycleLength: Int = 28,
        maxCycles: Int = 6
    ): Double {
        val weights = listOf(3, 3, 2, 2, 1, 1)
        val usable = completedCycles
            .filter { !it.isExcludedFromCalculations && it.cycleLength != null }
            .take(maxCycles)

        if (usable.isEmpty()) return fallbackCycleLength.toDouble()

        val totalWeight = weights.take(usable.size).sum().toDouble()
        val weightedSum = usable.mapIndexed { index, cycle ->
            cycle.cycleLength!! * weights[index]
        }.sum()

        return weightedSum / totalWeight
    }

    /**
     * Simple mean period duration across completed cycles.
     */
    fun calculateAveragePeriodDuration(
        cycles: List<Cycle>,
        fallbackDuration: Int = 5
    ): Double {
        val durations = cycles.mapNotNull { it.periodDuration }.filter { it > 0 }
        return if (durations.isEmpty()) fallbackDuration.toDouble() else durations.average()
    }

    /**
     * Standard deviation of cycle lengths to assess regularity.
     */
    fun calculateCycleLengthSD(cycles: List<Cycle>): Double {
        val lengths = cycles.mapNotNull { it.cycleLength }
        if (lengths.size < 2) return 0.0
        val mean = lengths.average()
        val variance = lengths.map { (it - mean).pow(2) }.average()
        return sqrt(variance)
    }

    /**
     * Classifies regularity based on SD:
     * <= 4.0 days: REGULAR
     * <= 8.0 days: IRREGULAR
     * > 8.0 days: HIGHLY_IRREGULAR
     */
    fun getCycleRegularity(sd: Double): CycleRegularity = when {
        sd <= 4.0 -> CycleRegularity.REGULAR
        sd <= 8.0 -> CycleRegularity.IRREGULAR
        else -> CycleRegularity.HIGHLY_IRREGULAR
    }

    data class OutlierDetectionResult(
        val inliers: List<Cycle>,
        val outliers: List<Cycle>
    )

    /**
     * Filters anomalous cycle lengths (e.g. from acute stress, illness, travel, emergency contraception)
     * using Interquartile Range (IQR) when >= 4 cycles exist, or physiological bounds [18, 55] when < 4.
     */
    fun filterCycleOutliers(cycles: List<Cycle>): OutlierDetectionResult {
        val usable = cycles.filter { !it.isExcludedFromCalculations && it.cycleLength != null }
        if (usable.size < 4) {
            val inliers = usable.filter { it.cycleLength!! in 18..55 }
            val outliers = usable.filter { it.cycleLength!! !in 18..55 }
            return OutlierDetectionResult(inliers = inliers, outliers = outliers)
        }

        val sortedLengths = usable.map { it.cycleLength!! }.sorted()
        val q1Index = (sortedLengths.size * 0.25).toInt().coerceIn(0, sortedLengths.lastIndex)
        val q3Index = (sortedLengths.size * 0.75).toInt().coerceIn(0, sortedLengths.lastIndex)
        val q1 = sortedLengths[q1Index]
        val q3 = sortedLengths[q3Index]
        val iqr = maxOf(q3 - q1, 2)

        val lowerBound = maxOf(18.0, q1 - 1.5 * iqr)
        val upperBound = minOf(55.0, q3 + 1.5 * iqr)

        val inliers = mutableListOf<Cycle>()
        val outliers = mutableListOf<Cycle>()

        for (cycle in usable) {
            val length = cycle.cycleLength!!
            if (length in lowerBound.roundToInt()..upperBound.roundToInt()) {
                inliers.add(cycle)
            } else {
                outliers.add(cycle)
            }
        }

        if (inliers.isEmpty()) {
            return OutlierDetectionResult(inliers = usable, outliers = emptyList())
        }

        return OutlierDetectionResult(inliers = inliers, outliers = outliers)
    }

    /**
     * Predicts the next period start, end, estimated ovulation, and fertile window
     * with adaptive outlier rejection and confidence interval windows.
     */
    fun predictNextPeriod(
        lastPeriodStart: LocalDate,
        completedCycles: List<Cycle>,
        userDefaultCycleLength: Int = 28,
        userDefaultPeriodDuration: Int = 5,
        lutealPhaseLength: Int = DEFAULT_LUTEAL_PHASE_DAYS
    ): PeriodPrediction {
        val outlierResult = filterCycleOutliers(completedCycles)
        val cleanCycles = outlierResult.inliers
        val outlierCount = outlierResult.outliers.size
        val isOutlierAdjusted = outlierCount > 0

        val cycleCount = cleanCycles.size
        val avgCycleLength = calculateWeightedAverageCycleLength(
            completedCycles = cleanCycles,
            fallbackCycleLength = userDefaultCycleLength
        )
        val avgPeriodDuration = calculateAveragePeriodDuration(
            cycles = cleanCycles,
            fallbackDuration = userDefaultPeriodDuration
        )
        val sd = calculateCycleLengthSD(cleanCycles)
        val regularity = getCycleRegularity(sd)

        val baseConfidenceInterval = when {
            cycleCount == 0 -> 4
            cycleCount == 1 -> 4
            cycleCount == 2 -> 3
            else -> maxOf(2, sd.roundToInt())
        }
        val confidenceInterval = if (isOutlierAdjusted) baseConfidenceInterval + 1 else baseConfidenceInterval

        val predictedStart = lastPeriodStart.plus(avgCycleLength.roundToInt(), DateTimeUnit.DAY)
        val predictedEnd = predictedStart.plus((avgPeriodDuration.roundToInt() - 1).coerceAtLeast(0), DateTimeUnit.DAY)

        val ovulationDate = estimateOvulationDate(predictedStart, lutealPhaseLength)
        val fertileWindow = estimateFertileWindow(ovulationDate)

        return PeriodPrediction(
            predictedStartDate = predictedStart,
            predictedEndDate = predictedEnd,
            estimatedOvulationDate = ovulationDate,
            fertileWindowStart = fertileWindow.first,
            fertileWindowEnd = fertileWindow.second,
            confidenceIntervalDays = confidenceInterval,
            basedOnCycleCount = cycleCount,
            regularity = regularity,
            algorithmVersion = "aroa-v2.0-adaptive",
            earliestExpectedDate = predictedStart.minus(confidenceInterval, DateTimeUnit.DAY),
            latestExpectedDate = predictedStart.plus(confidenceInterval, DateTimeUnit.DAY),
            isOutlierAdjusted = isOutlierAdjusted,
            outlierCycleCount = outlierCount
        )
    }

    /**
     * Calculates days late if today has passed the predicted period start.
     * Returns null if period is not late (today <= predictedStart).
     */
    fun computeLateDays(
        predictedStart: LocalDate,
        today: LocalDate = Clock.System.todayIn(TimeZone.currentSystemDefault())
    ): Int? {
        val diff = predictedStart.daysUntil(today)
        return if (diff > 0) diff else null
    }

    /**
     * Estimates ovulation date: (lutealPhaseLength) days before the predicted next period start.
     */
    fun estimateOvulationDate(
        predictedNextPeriodStart: LocalDate,
        lutealPhaseLength: Int = DEFAULT_LUTEAL_PHASE_DAYS
    ): LocalDate {
        return predictedNextPeriodStart.minus(lutealPhaseLength, DateTimeUnit.DAY)
    }

    /**
     * Fertile window = 6 days (5 days before ovulation + ovulation day).
     */
    fun estimateFertileWindow(ovulationDate: LocalDate): Pair<LocalDate, LocalDate> {
        return Pair(ovulationDate.minus(5, DateTimeUnit.DAY), ovulationDate)
    }

    /**
     * Determines cycle phase:
     * - MENSTRUAL: Days 1 through periodDuration
     * - FOLLICULAR: Post-period, pre-ovulation
     * - OVULATORY: Estimated ovulation day
     * - LUTEAL: Post-ovulation, pre-period
     */
    fun determineCyclePhase(
        cycleDay: Int,
        periodDuration: Int = 5,
        cycleLength: Int = 28,
        lutealPhaseLength: Int = DEFAULT_LUTEAL_PHASE_DAYS
    ): CyclePhase {
        val ovulationDay = (cycleLength - lutealPhaseLength + 1).coerceAtLeast(periodDuration + 1)
        return when {
            cycleDay <= 0 -> CyclePhase.UNKNOWN
            cycleDay <= periodDuration -> CyclePhase.MENSTRUAL
            cycleDay < ovulationDay -> CyclePhase.FOLLICULAR
            cycleDay == ovulationDay -> CyclePhase.OVULATORY
            else -> CyclePhase.LUTEAL
        }
    }
}
