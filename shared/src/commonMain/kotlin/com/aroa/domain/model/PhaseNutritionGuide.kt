package com.aroa.domain.model

import com.aroa.domain.model.enums.CyclePhase

data class PhaseNutritionGuide(
    val phase: CyclePhase,
    val phaseTitle: String,
    val metabolicSummary: String,
    val keyFoods: List<NutrientFood>,
    val whatToNourish: List<String>,
    val whatToMinimize: List<String>,
    val hydrationTip: String
)
