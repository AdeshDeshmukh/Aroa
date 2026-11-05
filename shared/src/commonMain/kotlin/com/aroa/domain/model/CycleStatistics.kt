package com.aroa.domain.model

import com.aroa.domain.model.enums.CycleRegularity
import kotlinx.datetime.LocalDate

data class CycleChartPoint(
    val cycleId: String,
    val startDate: LocalDate,
    val cycleLength: Int,
    val isExcluded: Boolean
)

data class CycleStatistics(
    val averageCycleLength: Double,
    val averagePeriodDuration: Double,
    val minCycleLength: Int,
    val maxCycleLength: Int,
    val regularity: CycleRegularity,
    val completedCycleCount: Int,
    val chartPoints: List<CycleChartPoint>
)

