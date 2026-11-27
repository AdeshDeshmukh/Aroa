package com.aroa.app.domain.calculator

import com.aroa.app.data.local.datastore.UserPreferences
import com.aroa.app.domain.model.Cycle
import com.aroa.app.domain.model.UserProfile
import com.aroa.app.domain.model.enums.CyclePhase
import com.aroa.app.domain.model.enums.TemperatureUnit
import com.aroa.app.domain.model.enums.TrackingMode
import java.time.LocalDate
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class CycleForecastTest {
    private val start = LocalDate.of(2026, 3, 1)
    private val prefs = UserPreferences(true, "SYSTEM", TemperatureUnit.CELSIUS, 14, true, false)
    private val baseline = UserProfile("baseline", averageCycleLength = 35, averagePeriodDuration = 7)

    @Test
    fun `a known start uses selected averages without showing fertility from insufficient history`() {
        val forecast = createCycleForecast(listOf(Cycle("current", start)), baseline, prefs, start)
        val estimate = checkNotNull(forecast.prediction)
        assertEquals(start.plusDays(35), estimate.predictedStartDate)
        assertEquals(start.plusDays(41), estimate.predictedEndDate)
        assertEquals(35, forecast.cycleLength)
        assertFalse(forecast.showFertility)
        assertNull(forecast.phaseOn(estimate.predictedEndDate.plusDays(1), loggedFlow = false))
        assertEquals(CyclePhase.MENSTRUAL, forecast.phaseOn(start, loggedFlow = true))
    }

    @Test
    fun `settings mode and irregular history suppress fertility while preserving available observations`() {
        val regular = listOf(28, 28, 28)
        val regularHistory = history(regular)
        val forecast = createCycleForecast(regularHistory, baseline, prefs, start)
        val estimate = checkNotNull(forecast.prediction)
        assertTrue(forecast.showFertility)
        assertEquals(CyclePhase.OVULATORY, forecast.phaseOn(estimate.estimatedOvulationDate, false))

        val suppressed = createCycleForecast(regularHistory, baseline, prefs.copy(suppressFertilityEstimates = true), start)
        assertFalse(suppressed.showFertility)
        assertEquals(estimate, suppressed.prediction)
        assertNull(suppressed.phaseOn(estimate.estimatedOvulationDate, false))
        assertEquals(CyclePhase.MENSTRUAL, suppressed.phaseOn(start, true))

        val irregular = createCycleForecast(history(listOf(21, 37, 53)), baseline, prefs, start)
        assertFalse(irregular.showFertility)
        val longFlow = regularHistory.map { if (it.endDate == null) it.copy(periodDuration = 13) else it }
        assertFalse(createCycleForecast(longFlow, baseline, prefs, start).showFertility)
        val pregnancy = createCycleForecast(regularHistory, baseline, prefs.copy(trackingMode = TrackingMode.PREGNANCY), start)
        assertNull(pregnancy.prediction)
        assertFalse(pregnancy.showFertility)
    }

    @Test
    fun `missing dates and an excluded latest anchor do not fabricate a prediction`() {
        assertNull(createCycleForecast(emptyList(), baseline, prefs, start).prediction)
        val older = Cycle("previous", start.minusDays(28), endDate = start.minusDays(1), cycleLength = 28)
        val excluded = Cycle("excluded", start, isExcludedFromCalculations = true)
        val forecast = createCycleForecast(listOf(excluded, older), baseline, prefs, start)
        assertNull(forecast.prediction)
        assertEquals(start, forecast.anchor?.startDate)
        val unavailable = createCycleForecast(
            history(listOf(28, 28, 28)), baseline, prefs.copy(protectedFieldsAvailable = false), start
        )
        assertNull(unavailable.prediction)
        assertFalse(unavailable.showFertility)
    }

    private fun history(lengths: List<Int>): List<Cycle> {
        var end = start
        return listOf(Cycle("current", start)) + lengths.mapIndexed { index, len ->
            val next = end
            end = next.minusDays(len.toLong())
            Cycle("cycle-$index", end, next.minusDays(1), len, periodDuration = 5)
        }
    }
}
