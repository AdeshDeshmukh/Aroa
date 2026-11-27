package com.aroa.app.ui.dashboard

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.aroa.app.domain.model.enums.FlowIntensity
import com.aroa.app.domain.model.sleep.SleepTrendRange
import com.aroa.app.domain.usecase.calendar.LogPeriodDayUseCase
import com.aroa.app.domain.usecase.calendar.LogPeriodResult
import com.aroa.app.domain.usecase.dashboard.GetDashboardDataUseCase
import com.aroa.app.domain.usecase.sleep.GetSleepCycleTrendsUseCase
import com.aroa.app.ui.animation.CeremonyType
import com.aroa.app.ui.calendar.PeriodEditController
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate

@OptIn(ExperimentalCoroutinesApi::class)
class DashboardViewModel(
    getDashboardDataUseCase: GetDashboardDataUseCase,
    logPeriodDayUseCase: LogPeriodDayUseCase,
    private val getSleepCycleTrendsUseCase: GetSleepCycleTrendsUseCase
) : ViewModel() {

    private val _isPeriodLogSheetOpen = MutableStateFlow(false)
    private val _activeCeremony = MutableStateFlow<CeremonyType?>(null)
    private val _sleepTrendRange = MutableStateFlow(SleepTrendRange.SEVEN_DAYS)

    val uiState: StateFlow<DashboardUiState> = combine(
        getDashboardDataUseCase(),
        _isPeriodLogSheetOpen,
        _activeCeremony,
        _sleepTrendRange.flatMapLatest { getSleepCycleTrendsUseCase(it) },
        _sleepTrendRange
    ) { data, isLogSheetOpen, ceremony, sleepData, range ->
        DashboardUiState(
            trackingMode = data.trackingMode,
            cycleDay = data.cycleDayNumber,
            totalCycleDays = data.totalCycleDays,
            currentPhase = data.currentPhase,
            countdownDays = data.countdownDays,
            daysLate = data.daysLate,
            isCurrentlyBleeding = data.isCurrentlyBleeding,
            loggedFlowIntensity = data.loggedFlowIntensity,
            hasRecordedCycle = data.currentCycle != null,
            showFertility = data.showFertility,
            periodPrediction = data.periodPrediction,
            hormonalInsight = data.hormonalInsight,
            pregnancyStatus = data.pregnancyStatus,
            postpartumStatus = data.postpartumStatus,
            isPeriodLogSheetOpen = isLogSheetOpen,
            activeCeremony = ceremony,
            sleepTrendData = sleepData,
            sleepTrendRange = range,
            isLoading = false
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.Eagerly,
        initialValue = DashboardUiState(isLoading = true)
    )

    private val periodEditor = PeriodEditController(viewModelScope, logPeriodDayUseCase) { result ->
        _isPeriodLogSheetOpen.value = false
        if (result is LogPeriodResult.Success && result.startedNewCycle &&
            result.periodDay.flowIntensity != FlowIntensity.SPOTTING
        ) {
            _activeCeremony.value = CeremonyType.PERIOD_START
        }
    }
    internal val periodEdits = periodEditor.state

    fun onSelectSleepTrendRange(range: SleepTrendRange) {
        _sleepTrendRange.value = range
    }

    fun onOpenPeriodLogSheet() {
        _isPeriodLogSheetOpen.value = true
    }

    fun onDismissPeriodLogSheet() {
        _isPeriodLogSheetOpen.value = false
    }

    fun onSavePeriodLog(intensity: FlowIntensity) = periodEditor.log(LocalDate.now(), intensity)

    fun onConfirmShortCycle() = periodEditor.confirm(asSpotting = false)

    fun onLogSpotting() = periodEditor.confirm(asSpotting = true)

    fun onDismissShortCycleWarning() = periodEditor.dismissWarning()

    fun onUndoPeriodEdit() = periodEditor.undo()

    fun onConcludePeriod() {
        _activeCeremony.value = CeremonyType.PERIOD_END
    }

    fun onDismissCeremony() {
        _activeCeremony.value = null
    }
}
