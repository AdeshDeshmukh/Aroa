package com.aroa.app.ui.statistics

import com.aroa.app.domain.model.Cycle
import com.aroa.app.domain.model.CycleStatistics
import com.aroa.app.domain.model.enums.TimeWindow

data class StatisticsUiState(
    val selectedTimeWindow: TimeWindow = TimeWindow.SIX_MONTHS,
    val statistics: CycleStatistics? = null,
    val historyCycles: List<Cycle> = emptyList(),
    val isLoading: Boolean = false
)

