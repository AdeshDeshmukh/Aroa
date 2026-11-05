package com.aroa.domain.model

import com.aroa.util.currentTimeMillis
import kotlinx.datetime.LocalDate

data class Cycle(
    val id: String,
    val startDate: LocalDate,
    val endDate: LocalDate? = null,
    val cycleLength: Int? = null,
    val periodEndDate: LocalDate? = null,
    val periodDuration: Int? = null,
    val isExcludedFromCalculations: Boolean = false,
    val notes: String? = null,
    val createdAt: Long = currentTimeMillis(),
    val updatedAt: Long = currentTimeMillis()
) {
    val periodEnd: LocalDate?
        get() = periodEndDate
}
