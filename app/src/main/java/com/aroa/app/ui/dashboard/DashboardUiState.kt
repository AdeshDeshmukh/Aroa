package com.aroa.app.ui.dashboard

import com.aroa.app.domain.model.DailyHormonalInsight
import com.aroa.app.domain.model.PeriodPrediction
import com.aroa.app.domain.model.enums.CyclePhase

data class DashboardUiState(
    val cycleDay: Int = 1,
    val totalCycleDays: Int = 28,
    val currentPhase: CyclePhase = CyclePhase.FOLLICULAR,
    val countdownDays: Int? = null,
    val daysLate: Int? = null,
    val isCurrentlyBleeding: Boolean = false,
    val periodPrediction: PeriodPrediction? = null,
    val hormonalInsight: DailyHormonalInsight? = null,
    val isPeriodLogSheetOpen: Boolean = false,
    val isLoading: Boolean = false
)

