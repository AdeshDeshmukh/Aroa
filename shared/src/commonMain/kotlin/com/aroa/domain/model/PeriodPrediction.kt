package com.aroa.domain.model

import com.aroa.domain.model.enums.CycleRegularity
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.minus
import kotlinx.datetime.plus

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
    val earliestExpectedDate: LocalDate = predictedStartDate.minus(confidenceIntervalDays, DateTimeUnit.DAY),
    val latestExpectedDate: LocalDate = predictedStartDate.plus(confidenceIntervalDays, DateTimeUnit.DAY),
    val isOutlierAdjusted: Boolean = false,
    val outlierCycleCount: Int = 0
)

