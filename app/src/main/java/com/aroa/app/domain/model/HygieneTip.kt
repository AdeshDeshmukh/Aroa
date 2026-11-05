package com.aroa.app.domain.model

import com.aroa.app.domain.model.enums.CyclePhase
import com.aroa.app.domain.model.enums.HygieneUrgency

data class HygieneTip(
    val id: String,
    val title: String,
    val body: String,
    val phaseApplicability: List<CyclePhase>,
    val urgencyLevel: HygieneUrgency = HygieneUrgency.HEALTH_TIP,
    val emoji: String,
    val clinicalRationale: String
)

