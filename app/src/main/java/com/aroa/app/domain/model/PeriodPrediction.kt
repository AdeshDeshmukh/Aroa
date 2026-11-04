package com.aroa.app.domain.model

import com.aroa.app.domain.model.enums.CycleRegularity
import java.time.LocalDate

data class PeriodPrediction(
    val predictedStartDate: LocalDate,
    val predictedEndDate: LocalDate,
    val estimatedOvulationDate: LocalDate,
    val fertileWindowStart: LocalDate,
    val fertileWindowEnd: LocalDate,
    val confidenceIntervalDays: Int,
    val basedOnCycleCount: Int,
    val regularity: CycleRegularity,
    val algorithmVersion: String = "aroa-v2.0-adaptive",
    val earliestExpectedDate: LocalDate = predictedStartDate.minusDays(confidenceIntervalDays.toLong()),
    val latestExpectedDate: LocalDate = predictedStartDate.plusDays(confidenceIntervalDays.toLong()),
    val isOutlierAdjusted: Boolean = false,
    val outlierCycleCount: Int = 0
)

