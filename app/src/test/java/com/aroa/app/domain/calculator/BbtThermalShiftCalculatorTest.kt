package com.aroa.app.domain.calculator

import com.aroa.app.domain.model.enums.TemperatureUnit
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.time.LocalDate

class BbtThermalShiftCalculatorTest {

    private val cycleStart = LocalDate.of(2026, 10, 1)

    @Test
    fun `qualifying nine day pattern marks the first elevated reading`() {
        // 6 Low Follicular temperatures (Days 1 to 6) -> max is 36.30°C
        // Day 7: 36.45°C (> 36.30)
        // Day 8: 36.50°C (> 36.30)
        // Day 9: 36.55°C (>= 36.30 + 0.15 = 36.45)
        val logs = listOf(
            Pair(LocalDate.of(2026, 10, 1), 36.20f),
            Pair(LocalDate.of(2026, 10, 2), 36.25f),
            Pair(LocalDate.of(2026, 10, 3), 36.15f),
            Pair(LocalDate.of(2026, 10, 4), 36.30f),
            Pair(LocalDate.of(2026, 10, 5), 36.20f),
            Pair(LocalDate.of(2026, 10, 6), 36.25f),
            Pair(LocalDate.of(2026, 10, 7), 36.45f), // 1st high temp
            Pair(LocalDate.of(2026, 10, 8), 36.50f), // 2nd high temp
            Pair(LocalDate.of(2026, 10, 9), 36.55f)  // 3rd high temp
        )

        val result = BbtThermalShiftCalculator.calculate(
            rawLogs = logs,
            cycleStartDate = cycleStart,
            unit = TemperatureUnit.CELSIUS
        )

        assertTrue(result.hasTemperatureShift)
        assertEquals(LocalDate.of(2026, 10, 7), result.shiftStartDate)
        assertEquals(7, result.shiftStartCycleDay)
        assertNotNull(result.coverlineCelsius)
        // The chart line is the baseline peak used by the rule.
        assertEquals(36.30f, result.coverlineCelsius)
        assertEquals(36.30f, result.coverlineDisplay)

        // Follicular vs Luteal means
        assertNotNull(result.averageBeforeShift)
        assertNotNull(result.averageAfterShift)
        assertNotNull(result.thermalShiftDelta)
        assertTrue(result.thermalShiftDelta!! > 0.20f)

        // Check data point states
        val d6 = result.dataPoints.find { it.cycleDay == 6 }
        assertFalse(d6?.isShiftStartDay == true)

        val d7 = result.dataPoints.find { it.cycleDay == 7 }
        assertTrue(d7 != null && d7.isPostShift && d7.isShiftStartDay)
    }

    @Test
    fun `flat readings do not identify a shift`() {
        val flatLogs = (1..10).map { day ->
            Pair(cycleStart.plusDays((day - 1).toLong()), 36.20f + (day % 3) * 0.05f)
        }

        val result = BbtThermalShiftCalculator.calculate(
            rawLogs = flatLogs,
            cycleStartDate = cycleStart,
            unit = TemperatureUnit.CELSIUS
        )

        assertFalse(result.hasTemperatureShift)
        assertNull(result.coverlineCelsius)
        assertNull(result.shiftStartDate)
    }

    @Test
    fun `fahrenheit unit scales display values properly`() {
        val celsius = 36.0f
        val fahrenheit = BbtThermalShiftCalculator.celsiusToDisplay(celsius, TemperatureUnit.FAHRENHEIT)

        // 36 * 1.8 + 32 = 96.8
        assertEquals(96.8f, fahrenheit, 0.01f)
    }

    @Test
    fun `temperatures outside physiological human range are safely discarded`() {
        val noisyLogs = listOf(
            Pair(LocalDate.of(2026, 10, 1), 32.0f), // Error reading (<35)
            Pair(LocalDate.of(2026, 10, 2), 40.5f), // High fever (>39)
            Pair(LocalDate.of(2026, 10, 3), 36.4f)  // Valid reading
        )

        val result = BbtThermalShiftCalculator.calculate(
            rawLogs = noisyLogs,
            cycleStartDate = cycleStart,
            unit = TemperatureUnit.CELSIUS
        )

        assertEquals(1, result.dataPoints.size)
        assertEquals(36.4f, result.dataPoints[0].tempCelsius)
    }
    @Test
    fun `third reading below baseline cannot be rescued by the average`() {
        val baseline = (0..5).map { cycleStart.plusDays(it.toLong()) to 36.4f }
        val after = listOf(37.0f, 37.0f, 36.3f).mapIndexed { index, value ->
            cycleStart.plusDays(index + 6L) to value
        }
        assertFalse(BbtThermalShiftCalculator.calculate(baseline + after, cycleStart).hasTemperatureShift)
    }

    @Test
    fun `a skipped day or duplicate measurement date cannot complete the rule`() {
        val baseline = (0..5).map { cycleStart.plusDays(it.toLong()) to 36.4f }
        val missing = listOf(6L, 8L, 9L).map { cycleStart.plusDays(it) to 36.65f }
        val repeated = listOf(6L, 7L, 7L, 8L).map { cycleStart.plusDays(it) to 36.65f }
        assertFalse(BbtThermalShiftCalculator.calculate(baseline + missing, cycleStart).hasTemperatureShift)
        assertFalse(BbtThermalShiftCalculator.calculate(baseline + repeated, cycleStart).hasTemperatureShift)
    }

    @Test
    fun `a shift without a cycle anchor has a calendar date only`() {
        val observations = (0..8).map { day -> cycleStart.plusDays(day.toLong()) to if (day < 6) 36.4f else 36.55f }
        val result = BbtThermalShiftCalculator.calculate(observations, cycleStartDate = null)
        assertTrue(result.hasTemperatureShift)
        assertEquals(cycleStart.plusDays(6), result.shiftStartDate)
        assertNull(result.shiftStartCycleDay)
        assertNull(result.cycleStartDate)
    }

}
