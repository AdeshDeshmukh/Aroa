package com.aroa.app.ui.calendar

import com.aroa.app.domain.model.enums.FlowIntensity
import java.time.LocalDate

data class CalendarDayState(
    val date: LocalDate,
    val isCurrentMonth: Boolean,
    val isToday: Boolean = false,
    val isSelected: Boolean = false,
    val flowIntensity: FlowIntensity? = null,
    val cycleDayNumber: Int? = null,
    val isPeriodPredicted: Boolean = false,
    val isOvulationPredicted: Boolean = false,
    val isFertileWindow: Boolean = false
)

