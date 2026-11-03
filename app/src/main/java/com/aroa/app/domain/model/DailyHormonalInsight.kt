package com.aroa.app.domain.model

import com.aroa.app.domain.model.enums.CyclePhase

data class HormonalLevelEstimates(
    val estrogenPercent: Int,     // 0 - 100%
    val progesteronePercent: Int, // 0 - 100%
    val lhPercent: Int,           // 0 - 100%
    val fshPercent: Int           // 0 - 100%
)

data class DailyHormonalInsight(
    val cycleDay: Int,
    val cycleLength: Int,
    val phase: CyclePhase,
    val subPhaseTitle: String,
    val headline: String,
    val energyNarrative: String,
    val bodySignal: String,
    val nutritionTip: String,
    val movementTip: String,
    val hormonalLevels: HormonalLevelEstimates
)
