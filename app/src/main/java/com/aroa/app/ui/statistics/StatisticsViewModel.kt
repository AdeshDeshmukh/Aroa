package com.aroa.app.ui.statistics

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.aroa.app.domain.model.enums.TimeWindow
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
    private val toggleExcludeCycleUseCase: ToggleExcludeCycleUseCase
) : ViewModel() {

    private val _selectedTimeWindow = MutableStateFlow(TimeWindow.SIX_MONTHS)

    val uiState: StateFlow<StatisticsUiState> = combine(
        _selectedTimeWindow,
        _selectedTimeWindow.flatMapLatest { getCycleStatisticsUseCase(it) },
        getCycleHistoryUseCase()
    ) { window, stats, history ->
        StatisticsUiState(
            selectedTimeWindow = window,
            statistics = stats,
            historyCycles = history,
            isLoading = false
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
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

