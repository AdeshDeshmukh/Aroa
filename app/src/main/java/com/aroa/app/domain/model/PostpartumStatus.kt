package com.aroa.app.domain.model

import java.time.LocalDate

data class PostpartumStatus(
    val deliveryDate: LocalDate,
    val postpartumWeeks: Int,
    val postpartumDays: Int,
    val recoveryStageTitle: String,
    val physicalHealingTip: String,
    val emotionalSanctuaryTip: String,
    val lochiaPhaseGuidance: String
)

