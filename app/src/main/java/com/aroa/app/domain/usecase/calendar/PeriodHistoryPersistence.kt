package com.aroa.app.domain.usecase.calendar

import com.aroa.app.data.local.db.AroaDatabase
import com.aroa.app.data.local.db.entity.CycleEntity
import com.aroa.app.data.local.db.entity.PeriodDayEntity

internal suspend fun AroaDatabase.readPeriodHistory(): PeriodHistory =
    PeriodHistory(cycleDao().getAllCyclesOnce(), periodDayDao().getAllPeriodDaysOnce()).canonicallyOrdered()

// Call with a Room transaction before reading and keep it through these writes.
internal suspend fun AroaDatabase.applyPeriodHistory(before: PeriodHistory, after: PeriodHistory) {
    val oldCycles = before.cycles.associateBy(CycleEntity::id)
    val oldDays = before.days.associateBy(PeriodDayEntity::id)
    val newCycleIds = after.cycles.mapTo(mutableSetOf(), CycleEntity::id)
    val newDayIds = after.days.mapTo(mutableSetOf(), PeriodDayEntity::id)

    for (cycle in after.cycles) {
        val existing = oldCycles[cycle.id]
        if (existing == null) cycleDao().insertNew(cycle)
        else if (existing != cycle) check(cycleDao().update(cycle) == 1)
    }
    for (day in before.days) {
        if (day.id !in newDayIds) periodDayDao().delete(day)
    }
    for (day in after.days) {
        val existing = oldDays[day.id]
        if (existing == null) periodDayDao().insertNew(day)
        else if (existing != day) periodDayDao().update(day)
    }
    for (cycle in before.cycles) {
        if (cycle.id !in newCycleIds) cycleDao().delete(cycle)
    }
}
