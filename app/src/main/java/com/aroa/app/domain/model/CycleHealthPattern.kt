package com.aroa.app.domain.model

import com.aroa.app.domain.model.enums.CyclePhase

enum class AnomalyType {
    SHORT_LUTEAL_PHASE,
    IRREGULAR_CYCLE_LENGTH,
    PROLONGED_MENSTRUATION,
    FREQUENT_CYCLES,
    INFREQUENT_CYCLES
}

data class RecurringSymptomPattern(
    val symptomId: String,
    val symptomName: String,
    val phase: CyclePhase,
    val occurrenceCount: Int,
    val totalCyclesAnalyzed: Int,
    val frequencyPercent: Int,
    val clinicalInsight: String
)

data class CycleAnomalyNotice(
    val type: AnomalyType,
    val title: String,
    val description: String,
    val clinicalGuidance: String,
    val isActionable: Boolean = true
)

data class CyclePatternReport(
    val recurringSymptoms: List<RecurringSymptomPattern> = emptyList(),
    val anomalies: List<CycleAnomalyNotice> = emptyList(),
    val completedCyclesCount: Int = 0,
    val hasSufficientData: Boolean = false
)
