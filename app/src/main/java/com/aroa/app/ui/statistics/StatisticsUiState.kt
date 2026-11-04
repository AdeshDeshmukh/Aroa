package com.aroa.app.ui.statistics

import com.aroa.app.domain.model.BbtThermalShiftResult
import com.aroa.app.domain.model.Cycle
import com.aroa.app.domain.model.CyclePatternReport
import com.aroa.app.domain.model.CycleStatistics
import com.aroa.app.domain.model.enums.TimeWindow

data class StatisticsUiState(
    val selectedTimeWindow: TimeWindow = TimeWindow.SIX_MONTHS,
    val statistics: CycleStatistics? = null,
    val historyCycles: List<Cycle> = emptyList(),
    val patternReport: CyclePatternReport? = null,
    val bbtResult: BbtThermalShiftResult? = null,
    val isLoading: Boolean = false
)

