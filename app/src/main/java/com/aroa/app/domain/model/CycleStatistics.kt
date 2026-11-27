package com.aroa.app.domain.model

import com.aroa.app.domain.model.enums.CycleRegularity
import java.time.LocalDate

data class CycleChartPoint(
    val cycleId: String,
    val startDate: LocalDate,
    val cycleLength: Int,
    val isExcluded: Boolean
)

data class CycleStatistics(
    val averageCycleLength: Double?,
    val averagePeriodDuration: Double?,
    val minCycleLength: Int?,
    val maxCycleLength: Int?,
    val regularity: CycleRegularity?,
    val completedCycleCount: Int,
    val chartPoints: List<CycleChartPoint>,
    val usableCycleCount: Int = completedCycleCount,
    val lengthSampleCount: Int = minOf(usableCycleCount, 6),
    val durationSampleCount: Int = usableCycleCount
)

