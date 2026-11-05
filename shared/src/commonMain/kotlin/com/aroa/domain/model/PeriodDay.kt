package com.aroa.domain.model

import com.aroa.domain.model.enums.FlowIntensity
import kotlinx.datetime.LocalDate

data class PeriodDay(
    val id: String,
    val cycleId: String,
    val date: LocalDate,
    val flowIntensity: FlowIntensity
)
