package com.aroa.app.ui.calendar

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.aroa.app.data.local.datastore.UserPreferencesDataStore
import com.aroa.app.domain.calculator.CycleCalculator
import com.aroa.app.domain.model.Cycle
import com.aroa.app.domain.model.PeriodDay
import com.aroa.app.domain.model.enums.CyclePhase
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
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.YearMonth

class CalendarViewModel(
    private val cycleRepository: CycleRepository,
    private val periodDayRepository: PeriodDayRepository,
    private val logPeriodDayUseCase: LogPeriodDayUseCase,
    private val removePeriodDayUseCase: RemovePeriodDayUseCase,
    private val userPreferencesDataStore: UserPreferencesDataStore? = null
) : ViewModel() {

    private val _currentYearMonth = MutableStateFlow(YearMonth.now())
    private val _selectedDate = MutableStateFlow(LocalDate.now())
    private val _isPeriodLogSheetOpen = MutableStateFlow(false)
    private val _isDayDetailSheetOpen = MutableStateFlow(false)
    private val _shortCycleWarningDays = MutableStateFlow<Int?>(null)
    private val _pendingFlowToConfirm = MutableStateFlow<FlowIntensity?>(null)

    private data class CalendarDateState(
        val yearMonth: YearMonth,
        val selectedDate: LocalDate
    )

    private val _dateState = combine(_currentYearMonth, _selectedDate) { ym, sd ->
        CalendarDateState(ym, sd)
    }

    private data class CalendarDialogState(
        val isPeriodLogOpen: Boolean,
        val isDayDetailOpen: Boolean,
        val warningDays: Int?,
        val pendingFlow: FlowIntensity?
    )

    private val _dialogState = combine(
        _isPeriodLogSheetOpen,
        _isDayDetailSheetOpen,
        _shortCycleWarningDays,
        _pendingFlowToConfirm
    ) { periodLogOpen, dayDetailOpen, warn, flow ->
        CalendarDialogState(periodLogOpen, dayDetailOpen, warn, flow)
    }

    private val userPreferencesFlow = userPreferencesDataStore?.userPreferences ?: flowOf(null)

    val uiState: StateFlow<CalendarUiState> = combine(
        _dateState,
        _dialogState,
        periodDayRepository.getAllPeriodDays(),
        cycleRepository.getAllCycles(),
        userPreferencesFlow
    ) { dateState, dialogState, periodDays, cycles, preferences ->
        val suppressFertility = preferences?.suppressFertilityEstimates ?: false
        val lutealPhase = preferences?.lutealPhaseLength ?: 14

        val daysMap = buildCalendarDaysMap(
            yearMonth = dateState.yearMonth,
            periodDays = periodDays,
            cycles = cycles,
            selectedDate = dateState.selectedDate,
            suppressFertility = suppressFertility,
            lutealPhaseLength = lutealPhase
        )

        val selectedPeriod = periodDays.firstOrNull { it.date == dateState.selectedDate }
        val selectedCycleNumber = computeCycleDayNumber(dateState.selectedDate, cycles)
        val selectedDayState = daysMap[dateState.selectedDate]

        CalendarUiState(
            currentYearMonth = dateState.yearMonth,
            selectedDate = dateState.selectedDate,
            daysMap = daysMap,
            selectedDayPeriod = selectedPeriod,
            selectedDayCycleNumber = selectedCycleNumber,
            selectedDayPhase = selectedDayState?.cyclePhase,
            selectedDayIsOvulation = selectedDayState?.isOvulationPredicted ?: false,
            selectedDayIsFertile = selectedDayState?.isFertileWindow ?: false,
            isPeriodLogSheetOpen = dialogState.isPeriodLogOpen,
            isDayDetailSheetOpen = dialogState.isDayDetailOpen,
            shortCycleWarningDays = dialogState.warningDays,
            pendingFlowToConfirm = dialogState.pendingFlow,
            isFertilitySuppressed = suppressFertility
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.Eagerly,
        initialValue = CalendarUiState()
    )

    fun onDateSelected(date: LocalDate) {
        _selectedDate.value = date
        if (date.month != _currentYearMonth.value.month || date.year != _currentYearMonth.value.year) {
            _currentYearMonth.value = YearMonth.from(date)
        }
        _isDayDetailSheetOpen.value = true
    }

    fun onDismissDayDetailSheet() {
        _isDayDetailSheetOpen.value = false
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
        _isDayDetailSheetOpen.value = false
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
        selectedDate: LocalDate,
        suppressFertility: Boolean,
        lutealPhaseLength: Int
    ): Map<LocalDate, CalendarDayState> {
        val periodMap = periodDays.associateBy { it.date }
        val today = LocalDate.now()
        val result = mutableMapOf<LocalDate, CalendarDayState>()

        // 1. Compute prediction from latest cycle if available
        val latestCycle = cycles.filter { !it.isExcludedFromCalculations }.maxByOrNull { it.startDate }
        val prediction = if (latestCycle != null) {
            CycleCalculator.predictNextPeriod(
                lastPeriodStart = latestCycle.startDate,
                completedCycles = cycles,
                lutealPhaseLength = lutealPhaseLength
            )
        } else null

        // 2. Scan from 7 days before month start to 7 days after month end
        val startScan = yearMonth.atDay(1).minusDays(7)
        val endScan = yearMonth.atEndOfMonth().plusDays(7)

        var date = startScan
        while (!date.isAfter(endScan)) {
            val period = periodMap[date]
            val isBleedingLogged = period != null
            val cycleNumber = computeCycleDayNumber(date, cycles)

            val isPredictedPeriod = !isBleedingLogged && prediction != null &&
                    !date.isBefore(prediction.predictedStartDate) &&
                    !date.isAfter(prediction.predictedEndDate)

            val isFertile = !isBleedingLogged && !suppressFertility && prediction != null &&
                    !date.isBefore(prediction.fertileWindowStart) &&
                    !date.isAfter(prediction.fertileWindowEnd)

            val isOvulation = !isBleedingLogged && !suppressFertility && prediction != null &&
                    date == prediction.estimatedOvulationDate

            val fertilePosition = if (isFertile && prediction != null) {
                when {
                    date == prediction.fertileWindowStart && date == prediction.fertileWindowEnd -> FertileStripPosition.SINGLE
                    date == prediction.fertileWindowStart -> FertileStripPosition.START
                    date == prediction.fertileWindowEnd -> FertileStripPosition.END
                    else -> FertileStripPosition.MIDDLE
                }
            } else null

            val phase = when {
                isBleedingLogged || isPredictedPeriod -> CyclePhase.MENSTRUAL
                prediction != null && !date.isBefore(prediction.predictedStartDate) -> CyclePhase.MENSTRUAL
                isOvulation || isFertile -> CyclePhase.OVULATORY
                prediction != null && date.isBefore(prediction.fertileWindowStart) -> CyclePhase.FOLLICULAR
                prediction != null && date.isAfter(prediction.fertileWindowEnd) -> CyclePhase.LUTEAL
                else -> null
            }

            result[date] = CalendarDayState(
                date = date,
                isCurrentMonth = date.month == yearMonth.month,
                isToday = date == today,
                isSelected = date == selectedDate,
                flowIntensity = period?.flowIntensity,
                cycleDayNumber = cycleNumber,
                cyclePhase = phase,
                isPeriodPredicted = isPredictedPeriod,
                isOvulationPredicted = isOvulation,
                isFertileWindow = isFertile,
                fertileStripPosition = fertilePosition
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
