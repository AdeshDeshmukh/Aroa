package com.aroa.app.domain.model

import com.aroa.app.domain.model.enums.FlowIntensity
import java.time.LocalDate

data class PeriodDay(
    val id: String,
    val cycleId: String,
    val date: LocalDate,
    val flowIntensity: FlowIntensity
)

internal fun List<PeriodDay>.preferredByDate(cycles: List<Cycle>): Map<LocalDate, PeriodDay> {
    val starts = cycles.associate { it.id to it.startDate }
    return sortedWith(compareBy<PeriodDay> { day ->
        starts[day.cycleId]?.takeIf { it <= day.date } ?: LocalDate.MIN
    }.thenBy { it.id }).associateBy { it.date }
}
