package com.aroa.ui.calendar

import com.aroa.domain.model.PeriodDay
import com.aroa.domain.model.enums.FlowIntensity
import java.time.LocalDate
import java.time.YearMonth

data class CalendarUiState(
    val currentYearMonth: YearMonth = YearMonth.now(),
    val selectedDate: LocalDate = LocalDate.now(),
    val daysMap: Map<LocalDate, CalendarDayState> = emptyMap(),
    val selectedDayPeriod: PeriodDay? = null,
    val selectedDayCycleNumber: Int? = null,
    val isPeriodLogSheetOpen: Boolean = false,
    val shortCycleWarningDays: Int? = null,
    val pendingFlowToConfirm: FlowIntensity? = null
)

