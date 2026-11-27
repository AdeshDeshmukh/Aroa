package com.aroa.app.domain.model

import com.aroa.app.domain.model.enums.TemperatureUnit
import java.time.LocalDate

data class BbtDataPoint(
    val cycleDay: Int,
    val date: LocalDate,
    val tempCelsius: Float,
    val tempDisplay: Float,
    val unit: TemperatureUnit,
    val isPostShift: Boolean,
    val isShiftStartDay: Boolean
)

data class BbtThermalShiftResult(
    val dataPoints: List<BbtDataPoint> = emptyList(),
    val coverlineCelsius: Float? = null,
    val coverlineDisplay: Float? = null,
    val shiftStartDate: LocalDate? = null,
    val shiftStartCycleDay: Int? = null,
    val hasTemperatureShift: Boolean = false,
    val averageBeforeShift: Float? = null,
    val averageAfterShift: Float? = null,
    val thermalShiftDelta: Float? = null,
    val unit: TemperatureUnit = TemperatureUnit.CELSIUS,
    val cycleStartDate: LocalDate? = null
)

