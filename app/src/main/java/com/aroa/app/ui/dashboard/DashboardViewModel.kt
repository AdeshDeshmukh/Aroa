package com.aroa.app.ui.dashboard

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.aroa.app.domain.model.enums.FlowIntensity
import com.aroa.app.domain.usecase.calendar.LogPeriodDayUseCase
import com.aroa.app.domain.usecase.dashboard.GetDashboardDataUseCase
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate

class DashboardViewModel(
    getDashboardDataUseCase: GetDashboardDataUseCase,
    private val logPeriodDayUseCase: LogPeriodDayUseCase
) : ViewModel() {

    private val _isPeriodLogSheetOpen = MutableStateFlow(false)

    val uiState: StateFlow<DashboardUiState> = combine(
        getDashboardDataUseCase(),
        _isPeriodLogSheetOpen
    ) { data, isLogSheetOpen ->
        DashboardUiState(
            trackingMode = data.trackingMode,
            cycleDay = data.cycleDayNumber,
            totalCycleDays = data.totalCycleDays,
            currentPhase = data.currentPhase,
            countdownDays = data.countdownDays,
            daysLate = data.daysLate,
            isCurrentlyBleeding = data.isCurrentlyBleeding,
            periodPrediction = data.periodPrediction,
            hormonalInsight = data.hormonalInsight,
            pregnancyStatus = data.pregnancyStatus,
            postpartumStatus = data.postpartumStatus,
            isPeriodLogSheetOpen = isLogSheetOpen,
            isLoading = false
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.Eagerly,
        initialValue = DashboardUiState(isLoading = true)
    )

    fun onOpenPeriodLogSheet() {
        _isPeriodLogSheetOpen.value = true
    }

    fun onDismissPeriodLogSheet() {
        _isPeriodLogSheetOpen.value = false
    }

    fun onSavePeriodLog(intensity: FlowIntensity) {
        viewModelScope.launch {
            logPeriodDayUseCase(
                date = LocalDate.now(),
                flowIntensity = intensity,
                forceCreateCycle = false
            )
            _isPeriodLogSheetOpen.value = false
        }
    }
}

