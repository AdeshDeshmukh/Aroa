package com.aroa.app.domain.model

import com.aroa.app.domain.model.enums.FlowIntensity
import java.time.LocalDate

data class PeriodDay(
    val id: String,
    val cycleId: String,
    val date: LocalDate,
    val flowIntensity: FlowIntensity
)
