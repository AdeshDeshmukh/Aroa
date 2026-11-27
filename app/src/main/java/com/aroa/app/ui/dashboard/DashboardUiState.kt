package com.aroa.app.ui.dashboard

import com.aroa.app.domain.model.DailyHormonalInsight
import com.aroa.app.domain.model.PeriodPrediction
import com.aroa.app.domain.model.PostpartumStatus
import com.aroa.app.domain.model.PregnancyStatus
import com.aroa.app.domain.model.enums.CyclePhase
import com.aroa.app.domain.model.enums.FlowIntensity
import com.aroa.app.domain.model.enums.TrackingMode

data class DashboardUiState(
    val trackingMode: TrackingMode = TrackingMode.MENSTRUAL,
    val cycleDay: Int = 1,
    val totalCycleDays: Int = 28,
    val currentPhase: CyclePhase = CyclePhase.FOLLICULAR,
    val countdownDays: Int? = null,
    val daysLate: Int? = null,
    val isCurrentlyBleeding: Boolean = false,
    val periodPrediction: PeriodPrediction? = null,
    val hormonalInsight: DailyHormonalInsight? = null,
    val pregnancyStatus: PregnancyStatus? = null,
    val postpartumStatus: PostpartumStatus? = null,
    val isPeriodLogSheetOpen: Boolean = false,
    val activeCeremony: com.aroa.app.ui.animation.CeremonyType? = null,
    val sleepTrendData: com.aroa.app.domain.model.sleep.SleepCycleTrendData? = null,
    val sleepTrendRange: com.aroa.app.domain.model.sleep.SleepTrendRange = com.aroa.app.domain.model.sleep.SleepTrendRange.SEVEN_DAYS,
    val isLoading: Boolean = false,
    val loggedFlowIntensity: FlowIntensity? = null,
    val hasRecordedCycle: Boolean = false,
    val showFertility: Boolean = false
)

