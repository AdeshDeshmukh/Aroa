package com.aroa.app.domain.model

import com.aroa.app.domain.model.enums.CyclePhase

data class SleepGuidance(
    val phase: CyclePhase,
    val idealHoursMin: Double,
    val idealHoursMax: Double,
    val phaseHeadline: String,
    val hormonalWhy: String,
    val eveningProtocols: List<String>,
    val temperatureRecommendation: String,
    val phaseWarning: String? = null
)

