package com.aroa.app.ui.statistics

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.aroa.app.domain.model.enums.TimeWindow
import com.aroa.app.domain.usecase.statistics.AnalyzeSymptomPatternsUseCase
import com.aroa.app.domain.usecase.statistics.GetBbtThermalShiftUseCase
import com.aroa.app.domain.usecase.statistics.GetCycleHistoryUseCase
import com.aroa.app.domain.usecase.statistics.GetCycleStatisticsUseCase
import com.aroa.app.domain.usecase.statistics.ToggleExcludeCycleUseCase
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@OptIn(ExperimentalCoroutinesApi::class)
class StatisticsViewModel(
    private val getCycleStatisticsUseCase: GetCycleStatisticsUseCase,
    getCycleHistoryUseCase: GetCycleHistoryUseCase,
    private val toggleExcludeCycleUseCase: ToggleExcludeCycleUseCase,
    analyzeSymptomPatternsUseCase: AnalyzeSymptomPatternsUseCase,
    getBbtThermalShiftUseCase: GetBbtThermalShiftUseCase
) : ViewModel() {

    private val _selectedTimeWindow = MutableStateFlow(TimeWindow.SIX_MONTHS)

    val uiState: StateFlow<StatisticsUiState> = combine(
        _selectedTimeWindow,
        _selectedTimeWindow.flatMapLatest { getCycleStatisticsUseCase(it) },
        getCycleHistoryUseCase(),
        analyzeSymptomPatternsUseCase(),
        getBbtThermalShiftUseCase()
    ) { window, stats, history, patternReport, bbtResult ->
        StatisticsUiState(
            selectedTimeWindow = window,
            statistics = stats,
            historyCycles = history,
            patternReport = patternReport,
            bbtResult = bbtResult,
            isLoading = false
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.Eagerly,
        initialValue = StatisticsUiState(isLoading = true)
    )

    fun onTimeWindowSelected(window: TimeWindow) {
        _selectedTimeWindow.value = window
    }

    fun onToggleExcludeCycle(cycleId: String) {
        viewModelScope.launch {
            toggleExcludeCycleUseCase(cycleId)
        }
    }
}

