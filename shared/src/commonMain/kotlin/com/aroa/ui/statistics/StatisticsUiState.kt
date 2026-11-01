package com.aroa.ui.statistics

import com.aroa.domain.model.Cycle
import com.aroa.domain.model.CycleStatistics
import com.aroa.domain.model.enums.TimeWindow

data class StatisticsUiState(
    val selectedTimeWindow: TimeWindow = TimeWindow.SIX_MONTHS,
    val statistics: CycleStatistics? = null,
    val historyCycles: List<Cycle> = emptyList(),
    val isLoading: Boolean = false
)

