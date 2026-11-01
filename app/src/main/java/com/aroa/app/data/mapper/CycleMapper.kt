package com.aroa.app.data.mapper

import com.aroa.app.data.local.db.entity.CycleEntity
import com.aroa.app.domain.model.Cycle

fun CycleEntity.toDomain(): Cycle = Cycle(
    id = id,
    startDate = startDate,
    endDate = endDate,
    cycleLength = cycleLength,
    periodEndDate = periodEndDate,
    periodDuration = periodDuration,
    isExcludedFromCalculations = isExcludedFromCalculations,
    notes = notes,
    createdAt = createdAt,
    updatedAt = updatedAt
)

fun Cycle.toEntity(): CycleEntity = CycleEntity(
    id = id,
    startDate = startDate,
    endDate = endDate,
    cycleLength = cycleLength,
    periodEndDate = periodEndDate,
    periodDuration = periodDuration,
    isExcludedFromCalculations = isExcludedFromCalculations,
    notes = notes,
    createdAt = createdAt,
    updatedAt = updatedAt
)
