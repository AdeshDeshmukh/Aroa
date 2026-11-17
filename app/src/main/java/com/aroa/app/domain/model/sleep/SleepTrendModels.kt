package com.aroa.app.domain.model.sleep

import com.aroa.app.domain.model.enums.CyclePhase
import com.aroa.app.domain.model.enums.SleepQuality
import java.time.LocalDate

data class DailySleepRecord(
    val date: LocalDate,
    val dayLabel: String,
    val hours: Float?,
    val quality: SleepQuality?,
    val phase: CyclePhase,
    val isToday: Boolean
)

data class SleepTrendAnalysis(
    val overallAverageHours: Float,
    val loggedDaysCount: Int,
    val follicularAverageHours: Float?,
    val lutealAverageHours: Float?,
    val menstrualAverageHours: Float?,
    val correlationInsight: String,
    val hasSleepDeficit: Boolean
)

data class SleepCycleTrendData(
    val records: List<DailySleepRecord>,
    val analysis: SleepTrendAnalysis
)

enum class SleepTrendRange(val days: Int, val label: String) {
    SEVEN_DAYS(7, "7 Days"),
    FOURTEEN_DAYS(14, "14 Days")
}
