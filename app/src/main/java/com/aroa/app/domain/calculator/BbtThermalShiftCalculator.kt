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
        cycleStartDate: LocalDate?,
        unit: TemperatureUnit = TemperatureUnit.CELSIUS
    ): BbtThermalShiftResult {
        // Filter out extreme non-physiological temperatures (e.g. fevers >39°C or thermometer errors <35°C)
        val validLogs = rawLogs
            .filter { (cycleStartDate == null || it.first >= cycleStartDate) && it.second in 35.0f..39.0f }
            .groupBy { it.first }
            .values.mapNotNull { it.singleOrNull() }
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

        // Aroa flags a temperature pattern only when all nine calendar dates are consecutive.
        for (i in 6 until validLogs.size - 2) {
            val window = validLogs.subList(i - 6, i + 3)
            val consecutive = window.zipWithNext().all { (earlier, later) -> earlier.first.plusDays(1) == later.first }
            if (!consecutive) continue

            val centidegrees = window.map { (it.second * 100).roundToInt() }
            val maxPrior = centidegrees.take(6).max()
            val elevated = centidegrees.drop(6)
            if (elevated.all { it > maxPrior } && elevated.last() >= maxPrior + 15) {
                shiftStartIndex = i
                calculatedCoverline = maxPrior / 100f
                break
            }
        }

        val shiftStartDate = shiftStartIndex?.let { validLogs[it].first }
        val shiftStartCycleDay = if (cycleStartDate != null) {
            shiftStartDate?.let { ChronoUnit.DAYS.between(cycleStartDate, it).toInt() + 1 }
        } else null
        val axisStart = cycleStartDate ?: validLogs.first().first

        val dataPoints = validLogs.mapIndexed { index, (date, tempC) ->
            val isPostShift = shiftStartIndex?.let { index >= it } ?: false
            val isShiftStart = index == shiftStartIndex
            val dayNumber = ChronoUnit.DAYS.between(axisStart, date).toInt() + 1

            BbtDataPoint(
                cycleDay = dayNumber,
                date = date,
                tempCelsius = round2(tempC),
                tempDisplay = round2(celsiusToDisplay(tempC, unit)),
                unit = unit,
                isPostShift = isPostShift,
                isShiftStartDay = isShiftStart
            )
        }

        val beforeShift = if (shiftStartIndex != null) {
            dataPoints.filter { !it.isPostShift }
        } else emptyList()

        val afterShift = if (shiftStartIndex != null) {
            dataPoints.filter { it.isPostShift }
        } else emptyList()

        val beforeAverage = if (beforeShift.isNotEmpty()) {
            round2(beforeShift.map { it.tempCelsius }.average().toFloat())
        } else null

        val afterAverage = if (afterShift.isNotEmpty()) {
            round2(afterShift.map { it.tempCelsius }.average().toFloat())
        } else null

        val delta = if (beforeAverage != null && afterAverage != null) {
            round2(afterAverage - beforeAverage)
        } else null

        val coverlineDisplay = calculatedCoverline?.let { round2(celsiusToDisplay(it, unit)) }

        return BbtThermalShiftResult(
            dataPoints = dataPoints,
            coverlineCelsius = calculatedCoverline,
            coverlineDisplay = coverlineDisplay,
            shiftStartDate = shiftStartDate,
            shiftStartCycleDay = shiftStartCycleDay,
            hasTemperatureShift = shiftStartIndex != null,
            averageBeforeShift = beforeAverage,
            averageAfterShift = afterAverage,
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

