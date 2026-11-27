package com.aroa.app.domain.model

import java.time.LocalDate

data class Cycle(
    val id: String,
    val startDate: LocalDate,
    val endDate: LocalDate? = null,
    val cycleLength: Int? = null,
    val periodEndDate: LocalDate? = null,
    val periodDuration: Int? = null,
    val isExcludedFromCalculations: Boolean = false,
    val notes: String? = null,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
) {
    val periodEnd: LocalDate?
        get() = periodEndDate
}

internal fun List<Cycle>.cycleAt(date: LocalDate): Cycle? =
    filter { date >= it.startDate && (it.endDate == null || date <= it.endDate) }.maxByOrNull(Cycle::startDate)
