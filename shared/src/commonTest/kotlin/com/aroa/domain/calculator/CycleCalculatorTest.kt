package com.aroa.domain.calculator

import com.aroa.domain.model.Cycle
import com.aroa.domain.model.enums.CyclePhase
import com.aroa.domain.model.enums.CycleRegularity
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.minus
import kotlinx.datetime.plus
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class CycleCalculatorTest {

    @Test
    fun `calculateCycleLength returns correct days between cycles`() {
        val cycleStart = LocalDate(2026, 10, 1)
        val nextCycleStart = LocalDate(2026, 10, 29)
        val length = CycleCalculator.calculateCycleLength(cycleStart, nextCycleStart)
        assertEquals(28, length)
    }

    @Test
    fun `isShortCycle flags cycles under 21 days`() {
        val cycleStart = LocalDate(2026, 10, 1)
        val nextCycleStart = LocalDate(2026, 10, 18) // 17 days
        assertTrue(CycleCalculator.isShortCycle(cycleStart, nextCycleStart))
    }

    @Test
    fun `isShortCycle returns false for cycles 21 days and above`() {
        val cycleStart = LocalDate(2026, 10, 1)
        val nextCycleStart = LocalDate(2026, 10, 22) // 21 days
        assertFalse(CycleCalculator.isShortCycle(cycleStart, nextCycleStart))
    }

    @Test
    fun `calculateCycleDayNumber returns 1 for start date and positive for future days`() {
        val start = LocalDate(2026, 10, 1)
        assertEquals(1, CycleCalculator.calculateCycleDayNumber(start, start))
        assertEquals(14, CycleCalculator.calculateCycleDayNumber(start, start.plus(13, DateTimeUnit.DAY)))
        assertNull(CycleCalculator.calculateCycleDayNumber(start, start.minus(1, DateTimeUnit.DAY)))
    }

    @Test
    fun `calculatePeriodDuration counts consecutive bleeding days`() {
        val start = LocalDate(2026, 10, 1)
        val days = listOf(
            start,
            start.plus(1, DateTimeUnit.DAY),
            start.plus(2, DateTimeUnit.DAY),
            start.plus(3, DateTimeUnit.DAY),
            start.plus(4, DateTimeUnit.DAY)
        )
        val duration = CycleCalculator.calculatePeriodDuration(days, start)
        assertEquals(5, duration)
    }

    @Test
    fun `calculatePeriodDuration bridges 1-day gap with tolerance`() {
        val start = LocalDate(2026, 10, 1)
        val days = listOf(start, start.plus(2, DateTimeUnit.DAY))
        val duration = CycleCalculator.calculatePeriodDuration(days, start, gapToleranceDays = 1)
        assertEquals(3, duration)
    }

    @Test
    fun `calculateWeightedAverageCycleLength applies 3-3-2-2-1-1 weights`() {
        // Most recent first: Cycle 1 = 30 days, Cycle 2 = 28 days
        val cycles = listOf(
            Cycle(id = "c1", startDate = LocalDate(2026, 9, 1), cycleLength = 30),
            Cycle(id = "c2", startDate = LocalDate(2026, 8, 1), cycleLength = 28)
        )
        // total weight = 3 + 3 = 6
        // weighted sum = 30 * 3 + 28 * 3 = 90 + 84 = 174
        // average = 174 / 6 = 29.0
        val avg = CycleCalculator.calculateWeightedAverageCycleLength(cycles)
        assertEquals(29.0, avg)
    }

    @Test
    fun `calculateWeightedAverageCycleLength ignores excluded cycles`() {
        val cycles = listOf(
            Cycle(id = "c1", startDate = LocalDate(2026, 9, 1), cycleLength = 28),
            Cycle(id = "c2", startDate = LocalDate(2026, 8, 1), cycleLength = 45, isExcludedFromCalculations = true)
        )
        val avg = CycleCalculator.calculateWeightedAverageCycleLength(cycles)
        assertEquals(28.0, avg)
    }

    @Test
    fun `calculateCycleLengthSD and getCycleRegularity categorizes accurately`() {
        val regularCycles = listOf(
            Cycle(id = "1", startDate = LocalDate(2026, 10, 1), cycleLength = 28),
            Cycle(id = "2", startDate = LocalDate(2026, 9, 1), cycleLength = 29),
            Cycle(id = "3", startDate = LocalDate(2026, 8, 1), cycleLength = 28)
        )
        val sd = CycleCalculator.calculateCycleLengthSD(regularCycles)
        assertEquals(CycleRegularity.REGULAR, CycleCalculator.getCycleRegularity(sd))

        val irregularCycles = listOf(
            Cycle(id = "1", startDate = LocalDate(2026, 10, 1), cycleLength = 22),
            Cycle(id = "2", startDate = LocalDate(2026, 9, 1), cycleLength = 35),
            Cycle(id = "3", startDate = LocalDate(2026, 8, 1), cycleLength = 24)
        )
        val irregularSd = CycleCalculator.calculateCycleLengthSD(irregularCycles)
        assertTrue(irregularSd > 4.0)
    }

    @Test
    fun `estimateOvulationDate and estimateFertileWindow compute calendar window`() {
        val nextPeriod = LocalDate(2026, 11, 28)
        val ovulation = CycleCalculator.estimateOvulationDate(nextPeriod, lutealPhaseLength = 14)
        assertEquals(LocalDate(2026, 11, 14), ovulation)

        val fertileWindow = CycleCalculator.estimateFertileWindow(ovulation)
        assertEquals(LocalDate(2026, 11, 9), fertileWindow.first)
        assertEquals(LocalDate(2026, 11, 14), fertileWindow.second)
    }

    @Test
    fun `computeLateDays returns null on or before predicted start, positive after`() {
        val predicted = LocalDate(2026, 11, 15)
        assertNull(CycleCalculator.computeLateDays(predicted, today = LocalDate(2026, 11, 15)))
        assertNull(CycleCalculator.computeLateDays(predicted, today = LocalDate(2026, 11, 14)))
        assertEquals(3, CycleCalculator.computeLateDays(predicted, today = LocalDate(2026, 11, 18)))
    }

    @Test
    fun `determineCyclePhase returns correct menstrual, follicular, ovulatory and luteal phases`() {
        // Cycle: 28 days, period duration: 5 days, luteal: 14 days -> ovulation day: 15
        assertEquals(CyclePhase.MENSTRUAL, CycleCalculator.determineCyclePhase(cycleDay = 1))
        assertEquals(CyclePhase.MENSTRUAL, CycleCalculator.determineCyclePhase(cycleDay = 5))
        assertEquals(CyclePhase.FOLLICULAR, CycleCalculator.determineCyclePhase(cycleDay = 6))
        assertEquals(CyclePhase.FOLLICULAR, CycleCalculator.determineCyclePhase(cycleDay = 13))
        assertEquals(CyclePhase.FOLLICULAR, CycleCalculator.determineCyclePhase(cycleDay = 14))
        assertEquals(CyclePhase.OVULATORY, CycleCalculator.determineCyclePhase(cycleDay = 15))
        assertEquals(CyclePhase.LUTEAL, CycleCalculator.determineCyclePhase(cycleDay = 16))
        assertEquals(CyclePhase.LUTEAL, CycleCalculator.determineCyclePhase(cycleDay = 28))
    }

    @Test
    fun `filterCycleOutliers filters acute 45-day outlier in 28-day history`() {
        val cycles = listOf(
            Cycle(id = "1", startDate = LocalDate(2026, 9, 1), cycleLength = 28),
            Cycle(id = "2", startDate = LocalDate(2026, 8, 1), cycleLength = 29),
            Cycle(id = "3", startDate = LocalDate(2026, 7, 1), cycleLength = 28),
            Cycle(id = "4", startDate = LocalDate(2026, 6, 1), cycleLength = 48),
            Cycle(id = "5", startDate = LocalDate(2026, 5, 1), cycleLength = 27)
        )

        val result = CycleCalculator.filterCycleOutliers(cycles)
        assertEquals(4, result.inliers.size)
        assertEquals(1, result.outliers.size)
        assertEquals(48, result.outliers.first().cycleLength)
    }

    @Test
    fun `predictNextPeriod detects outliers and computes adaptive soft window`() {
        val lastStart = LocalDate(2026, 10, 1)
        val cycles = listOf(
            Cycle(id = "1", startDate = LocalDate(2026, 9, 1), cycleLength = 28),
            Cycle(id = "2", startDate = LocalDate(2026, 8, 1), cycleLength = 28),
            Cycle(id = "3", startDate = LocalDate(2026, 7, 1), cycleLength = 29),
            Cycle(id = "4", startDate = LocalDate(2026, 6, 1), cycleLength = 48),
            Cycle(id = "5", startDate = LocalDate(2026, 5, 1), cycleLength = 28)
        )

        val prediction = CycleCalculator.predictNextPeriod(
            lastPeriodStart = lastStart,
            completedCycles = cycles
        )

        assertTrue(prediction.isOutlierAdjusted)
        assertEquals(1, prediction.outlierCycleCount)
        assertEquals(4, prediction.basedOnCycleCount)
        assertEquals(lastStart.plus(28, DateTimeUnit.DAY), prediction.predictedStartDate)
        assertTrue(prediction.earliestExpectedDate < prediction.predictedStartDate)
        assertTrue(prediction.latestExpectedDate > prediction.predictedStartDate)
    }
}
