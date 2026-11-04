package com.aroa.app.ui.calendar

import com.aroa.app.domain.model.PeriodDay
import com.aroa.app.domain.model.enums.CyclePhase
import com.aroa.app.domain.model.enums.FlowIntensity
import java.time.LocalDate
import java.time.YearMonth

data class CalendarUiState(
    val currentYearMonth: YearMonth = YearMonth.now(),
    val selectedDate: LocalDate = LocalDate.now(),
    val daysMap: Map<LocalDate, CalendarDayState> = emptyMap(),
    val selectedDayPeriod: PeriodDay? = null,
    val selectedDayCycleNumber: Int? = null,
    val selectedDayPhase: CyclePhase? = null,
    val selectedDayIsOvulation: Boolean = false,
    val selectedDayIsFertile: Boolean = false,
    val isPeriodLogSheetOpen: Boolean = false,
    val isDayDetailSheetOpen: Boolean = false,
    val shortCycleWarningDays: Int? = null,
    val pendingFlowToConfirm: FlowIntensity? = null,
    val isFertilitySuppressed: Boolean = false
)
