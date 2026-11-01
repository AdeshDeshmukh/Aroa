package com.aroa.app.ui.calendar

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.aroa.app.domain.calculator.CycleCalculator
import com.aroa.app.domain.model.Cycle
import com.aroa.app.domain.model.PeriodDay
import com.aroa.app.domain.model.enums.FlowIntensity
import com.aroa.app.domain.repository.CycleRepository
import com.aroa.app.domain.repository.PeriodDayRepository
import com.aroa.app.domain.usecase.calendar.LogPeriodDayUseCase
import com.aroa.app.domain.usecase.calendar.LogPeriodResult
import com.aroa.app.domain.usecase.calendar.RemovePeriodDayUseCase
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.YearMonth

class CalendarViewModel(
    private val cycleRepository: CycleRepository,
    private val periodDayRepository: PeriodDayRepository,
    private val logPeriodDayUseCase: LogPeriodDayUseCase,
    private val removePeriodDayUseCase: RemovePeriodDayUseCase
) : ViewModel() {

    private val _currentYearMonth = MutableStateFlow(YearMonth.now())
    private val _selectedDate = MutableStateFlow(LocalDate.now())
    private val _isPeriodLogSheetOpen = MutableStateFlow(false)
    private val _shortCycleWarningDays = MutableStateFlow<Int?>(null)
    private val _pendingFlowToConfirm = MutableStateFlow<FlowIntensity?>(null)

    private data class CalendarInternalState(
        val yearMonth: YearMonth,
        val selectedDate: LocalDate,
        val isLogSheetOpen: Boolean,
        val warningDays: Int?,
        val pendingFlow: FlowIntensity?
    )

    private val _internalState = combine(
        _currentYearMonth,
        _selectedDate,
        _isPeriodLogSheetOpen,
        _shortCycleWarningDays,
        _pendingFlowToConfirm
    ) { ym, sd, logOpen, warn, flow ->
        CalendarInternalState(ym, sd, logOpen, warn, flow)
    }

    val uiState: StateFlow<CalendarUiState> = combine(
        _internalState,
        periodDayRepository.getAllPeriodDays(),
        cycleRepository.getAllCycles()
    ) { state, periodDays, cycles ->
        val daysMap = buildCalendarDaysMap(state.yearMonth, periodDays, cycles, state.selectedDate)
        val selectedPeriod = periodDays.firstOrNull { it.date == state.selectedDate }
        val selectedCycleNumber = computeCycleDayNumber(state.selectedDate, cycles)

        CalendarUiState(
            currentYearMonth = state.yearMonth,
            selectedDate = state.selectedDate,
            daysMap = daysMap,
            selectedDayPeriod = selectedPeriod,
            selectedDayCycleNumber = selectedCycleNumber,
            isPeriodLogSheetOpen = state.isLogSheetOpen,
            shortCycleWarningDays = state.warningDays,
            pendingFlowToConfirm = state.pendingFlow
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = CalendarUiState()
    )

    fun onDateSelected(date: LocalDate) {
        _selectedDate.value = date
        if (date.month != _currentYearMonth.value.month || date.year != _currentYearMonth.value.year) {
            _currentYearMonth.value = YearMonth.from(date)
        }
    }

    fun onPreviousMonth() {
        _currentYearMonth.update { it.minusMonths(1) }
    }

    fun onNextMonth() {
        _currentYearMonth.update { it.plusMonths(1) }
    }

    fun onJumpToToday() {
        val today = LocalDate.now()
        _selectedDate.value = today
        _currentYearMonth.value = YearMonth.from(today)
    }

    fun onOpenLogSheet() {
        _isPeriodLogSheetOpen.value = true
    }

    fun onDismissLogSheet() {
        _isPeriodLogSheetOpen.value = false
    }

    fun onSavePeriodLog(intensity: FlowIntensity) {
        viewModelScope.launch {
            val date = _selectedDate.value
            when (val result = logPeriodDayUseCase(date, intensity, forceCreateCycle = false)) {
                is LogPeriodResult.Success -> {
                    _isPeriodLogSheetOpen.value = false
                }
                is LogPeriodResult.ShortCycleWarning -> {
                    _isPeriodLogSheetOpen.value = false
                    _shortCycleWarningDays.value = result.daysElapsed
                    _pendingFlowToConfirm.value = intensity
                }
            }
        }
    }

    fun onConfirmShortCycle() {
        val pendingIntensity = _pendingFlowToConfirm.value ?: return
        viewModelScope.launch {
            logPeriodDayUseCase(
                date = _selectedDate.value,
                flowIntensity = pendingIntensity,
                forceCreateCycle = true
            )
            _shortCycleWarningDays.value = null
            _pendingFlowToConfirm.value = null
        }
    }

    fun onDismissShortCycleWarning() {
        _shortCycleWarningDays.value = null
        _pendingFlowToConfirm.value = null
    }

    fun onRemovePeriodLog() {
        viewModelScope.launch {
            removePeriodDayUseCase(_selectedDate.value)
            _isPeriodLogSheetOpen.value = false
        }
    }

    private fun buildCalendarDaysMap(
        yearMonth: YearMonth,
        periodDays: List<PeriodDay>,
        cycles: List<Cycle>,
        selectedDate: LocalDate
    ): Map<LocalDate, CalendarDayState> {
        val periodMap = periodDays.associateBy { it.date }
        val today = LocalDate.now()
        val result = mutableMapOf<LocalDate, CalendarDayState>()

        // Scan from 7 days before month start to 7 days after month end
        val startScan = yearMonth.atDay(1).minusDays(7)
        val endScan = yearMonth.atEndOfMonth().plusDays(7)

        var date = startScan
        while (!date.isAfter(endScan)) {
            val period = periodMap[date]
            val cycleNumber = computeCycleDayNumber(date, cycles)

            result[date] = CalendarDayState(
                date = date,
                isCurrentMonth = date.month == yearMonth.month,
                isToday = date == today,
                isSelected = date == selectedDate,
                flowIntensity = period?.flowIntensity,
                cycleDayNumber = cycleNumber
            )
            date = date.plusDays(1)
        }
        return result
    }

    private fun computeCycleDayNumber(date: LocalDate, cycles: List<Cycle>): Int? {
        val matchingCycle = cycles.firstOrNull { cycle ->
            !date.isBefore(cycle.startDate) && (cycle.endDate == null || !date.isAfter(cycle.endDate))
        } ?: return null

        return CycleCalculator.calculateCycleDayNumber(matchingCycle.startDate, date)
    }
}

