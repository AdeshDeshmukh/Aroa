package com.aroa.app.data.mapper

import com.aroa.app.data.local.db.entity.PeriodDayEntity
import com.aroa.app.domain.model.PeriodDay

fun PeriodDayEntity.toDomain(): PeriodDay = PeriodDay(
    id = id,
    cycleId = cycleId,
    date = date,
    flowIntensity = flowIntensity
)

fun PeriodDay.toEntity(): PeriodDayEntity = PeriodDayEntity(
    id = id,
    cycleId = cycleId,
    date = date,
    flowIntensity = flowIntensity
)
