package com.aroa.app.domain.calculator

import com.aroa.app.domain.model.BbtDataPoint
import com.aroa.app.domain.model.BbtThermalShiftResult
import com.aroa.app.domain.model.enums.TemperatureUnit
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import kotlin.math.roundToInt

object BbtThermalShiftCalculator {

    fun calculate(
        rawLogs: List<Pair<LocalDate, Float>>, // (date, basalBodyTemperatureCelsius)
        cycleStartDate: LocalDate,
        unit: TemperatureUnit = TemperatureUnit.CELSIUS
    ): BbtThermalShiftResult {
        // Filter out extreme non-physiological temperatures (e.g. fevers >39°C or thermometer errors <35°C)
        val validLogs = rawLogs
            .filter { it.second in 35.0f..39.0f }
            .sortedBy { it.first }

        if (validLogs.isEmpty()) {
            return BbtThermalShiftResult(
                dataPoints = emptyList(),
                unit = unit,
                cycleStartDate = cycleStartDate
            )
        }

        var shiftStartIndex: Int? = null
        var calculatedCoverline: Float? = null

        // Evaluate the clinical 3-over-6 rule
        // Need at least 6 pre-shift readings and 3 post-shift readings (total >= 9)
        if (validLogs.size >= 9) {
            for (i in 6 until validLogs.size - 2) {
                val prior6 = validLogs.subList(i - 6, i).map { it.second }
                val maxPrior6 = prior6.maxOrNull() ?: continue

                val t1 = validLogs[i].second
                val t2 = validLogs[i + 1].second
                val t3 = validLogs[i + 2].second

                // All 3 must be higher than the highest of the previous 6,
                // with the 3rd reading showing a definitive elevation of at least 0.15°C
                if (t1 > maxPrior6 && t2 > maxPrior6 && (t3 >= maxPrior6 + 0.15f || (t1 + t2 + t3) / 3f >= maxPrior6 + 0.15f)) {
                    shiftStartIndex = i
                    calculatedCoverline = round2(maxPrior6 + 0.05f)
                    break
                }
            }
        }

        val isConfirmed = shiftStartIndex != null
        val ovulationConfirmedDate = if (isConfirmed) validLogs[shiftStartIndex!! - 1].first else null
        val ovulationCycleDay = if (ovulationConfirmedDate != null) {
            ChronoUnit.DAYS.between(cycleStartDate, ovulationConfirmedDate).toInt() + 1
        } else null

        val dataPoints = validLogs.mapIndexed { index, (date, tempC) ->
            val isPostShift = isConfirmed && index >= shiftStartIndex!!
            val isOvulationDay = isConfirmed && (index == shiftStartIndex!! - 1)
            val dayNumber = (ChronoUnit.DAYS.between(cycleStartDate, date).toInt() + 1).coerceAtLeast(1)

            BbtDataPoint(
                cycleDay = dayNumber,
                date = date,
                tempCelsius = round2(tempC),
                tempDisplay = round2(celsiusToDisplay(tempC, unit)),
                unit = unit,
                isPostShift = isPostShift,
                isOvulationConfirmedDay = isOvulationDay
            )
        }

        val follicularPoints = if (isConfirmed) {
            dataPoints.filter { !it.isPostShift }
        } else emptyList()

        val lutealPoints = if (isConfirmed) {
            dataPoints.filter { it.isPostShift }
        } else emptyList()

        val avgFollicular = if (follicularPoints.isNotEmpty()) {
            round2(follicularPoints.map { it.tempCelsius }.average().toFloat())
        } else null

        val avgLuteal = if (lutealPoints.isNotEmpty()) {
            round2(lutealPoints.map { it.tempCelsius }.average().toFloat())
        } else null

        val delta = if (avgFollicular != null && avgLuteal != null) {
            round2(avgLuteal - avgFollicular)
        } else null

        val coverlineDisplay = calculatedCoverline?.let { round2(celsiusToDisplay(it, unit)) }

        return BbtThermalShiftResult(
            dataPoints = dataPoints,
            coverlineCelsius = calculatedCoverline,
            coverlineDisplay = coverlineDisplay,
            ovulationConfirmedDate = ovulationConfirmedDate,
            ovulationCycleDay = ovulationCycleDay,
            isOvulationConfirmed = isConfirmed,
            avgFollicularTemp = avgFollicular,
            avgLutealTemp = avgLuteal,
            thermalShiftDelta = delta,
            unit = unit,
            cycleStartDate = cycleStartDate
        )
    }

    fun celsiusToDisplay(celsius: Float, unit: TemperatureUnit): Float {
        return when (unit) {
            TemperatureUnit.CELSIUS -> celsius
            TemperatureUnit.FAHRENHEIT -> (celsius * 1.8f) + 32f
        }
    }

    private fun round2(value: Float): Float {
        return (value * 100f).roundToInt() / 100f
    }
}

