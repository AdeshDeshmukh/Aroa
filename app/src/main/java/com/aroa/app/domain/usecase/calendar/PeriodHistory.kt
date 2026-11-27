package com.aroa.app.domain.usecase.calendar

import com.aroa.app.data.local.db.entity.CycleEntity
import com.aroa.app.data.local.db.entity.PeriodDayEntity
import com.aroa.app.domain.calculator.CycleCalculator
import com.aroa.app.domain.model.enums.FlowIntensity
import java.time.LocalDate
import java.time.temporal.ChronoUnit

internal data class PeriodHistory(val cycles: List<CycleEntity>, val days: List<PeriodDayEntity>) {
    fun canonicallyOrdered(): PeriodHistory = PeriodHistory(cycles.sortedBy { it.startDate }, days.sortedBy { it.id })
}

class PeriodHistoryUndo internal constructor(
    internal val before: PeriodHistory,
    internal val after: PeriodHistory
)

internal sealed interface PeriodHistoryEdit {
    data class Saved(val history: PeriodHistory, val day: PeriodDayEntity, val startedNewCycle: Boolean) : PeriodHistoryEdit
    data class Warning(val daysFromStart: Int) : PeriodHistoryEdit
}

internal fun PeriodHistory.log(
    date: LocalDate,
    intensity: FlowIntensity,
    forceNewCycle: Boolean,
    newId: () -> String,
    timestamp: Long
): PeriodHistoryEdit {
    val existing = days.filter { it.date == date }
    if (existing.isNotEmpty()) {
        val preferredCycle = cycles.lastOrNull { it.startDate <= date && existing.any { day -> day.cycleId == it.id } }
        val preferredDay = existing.firstOrNull { it.cycleId == preferredCycle?.id } ?: existing.first()
        val updated = days.map {
            if (it.date == date && it.flowIntensity != intensity) it.copy(flowIntensity = intensity, updatedAt = timestamp)
            else it
        }
        return PeriodHistoryEdit.Saved(
            history = reconcileBoundaries(cycles, updated, emptySet(), timestamp),
            day = updated.first { it.id == preferredDay.id },
            startedNewCycle = false
        )
    }

    val prior = cycles.lastOrNull { it.startDate <= date }
    val next = cycles.firstOrNull { it.startDate > date }
    val elapsed = prior?.let { ChronoUnit.DAYS.between(it.startDate, date).toInt() } ?: 0
    val separated = prior != null && elapsed >= 2 && intensity != FlowIntensity.SPOTTING && run {
        val lastObservation = days.filter {
            it.cycleId == prior.id && it.date < date && it.flowIntensity != FlowIntensity.SPOTTING
        }.maxOfOrNull { it.date }
        val gap = ChronoUnit.DAYS.between(lastObservation ?: prior.startDate, date)
        gap > CycleCalculator.DEFAULT_GAP_TOLERANCE_DAYS + 1
    }
    val moveNext = next?.takeIf { following ->
        (prior == null || separated) &&
            ChronoUnit.DAYS.between(date, following.startDate) <= CycleCalculator.DEFAULT_GAP_TOLERANCE_DAYS + 1 &&
            days.any { it.cycleId == following.id && it.date == following.startDate }
    }
    val startsShortCycle = separated && elapsed < CycleCalculator.MIN_REGULAR_CYCLE_DAYS
    if (moveNext == null && startsShortCycle && !forceNewCycle) return PeriodHistoryEdit.Warning(elapsed)

    val startNewCycle = moveNext == null && (prior == null || separated)
    val target = when {
        moveNext != null -> moveNext.copy(startDate = date, updatedAt = timestamp)
        startNewCycle -> CycleEntity(id = newId(), startDate = date, createdAt = timestamp, updatedAt = timestamp)
        else -> requireNotNull(prior)
    }

    val adjustedDays = if ((startNewCycle || moveNext != null) && prior != null) {
        val occupiedDates = days.filter { it.cycleId == target.id }.mapTo(mutableSetOf(), PeriodDayEntity::date)
        days.map { day ->
            if (day.cycleId == prior.id && day.date > date && (next == null || day.date < next.startDate) &&
                occupiedDates.add(day.date)
            ) {
                day.copy(cycleId = target.id, updatedAt = timestamp)
            } else day
        }
    } else days
    val logged = PeriodDayEntity(
        id = newId(), cycleId = target.id, date = date, flowIntensity = intensity,
        createdAt = timestamp, updatedAt = timestamp
    )
    val parents = when {
        startNewCycle -> cycles + target
        moveNext != null -> cycles.map { if (it.id == target.id) target else it }
        else -> cycles
    }
    val durationUpdates = setOfNotNull(target.id, prior?.id)
    return PeriodHistoryEdit.Saved(
        history = reconcileBoundaries(parents, adjustedDays + logged, durationUpdates, timestamp),
        day = logged,
        startedNewCycle = startNewCycle
    )
}

internal fun PeriodHistory.remove(date: LocalDate, timestamp: Long): PeriodHistory {
    val affectedCycleIds = days.filter { it.date == date }.mapTo(mutableSetOf(), PeriodDayEntity::cycleId)
    if (affectedCycleIds.isEmpty()) return this

    val remaining = days.filter { it.date != date }.toMutableList()
    val existingStarts = cycles.mapTo(mutableSetOf(), CycleEntity::startDate)
    val adjustedCycles = cycles.mapIndexedNotNull { index, cycle ->
        if (cycle.id !in affectedCycleIds) return@mapIndexedNotNull cycle
        val firstRemaining = remaining.filter { it.cycleId == cycle.id }.minOfOrNull { it.date }
        if (firstRemaining == null && cycle.startDate == date && cycle.notes.isNullOrBlank()) return@mapIndexedNotNull null
        if (cycle.startDate == date && firstRemaining != null) {
            val nextStart = cycles.getOrNull(index + 1)?.startDate
            if (firstRemaining > date && (nextStart == null || firstRemaining < nextStart) && existingStarts.add(firstRemaining)) {
                return@mapIndexedNotNull cycle.copy(startDate = firstRemaining, updatedAt = timestamp)
            }
            if (nextStart != null && firstRemaining >= nextStart) {
                moveOverlappingObservations(cycle, remaining, affectedCycleIds, timestamp)
                if (remaining.none { it.cycleId == cycle.id } && cycle.notes.isNullOrBlank()) return@mapIndexedNotNull null
                // Keep conflicting imported records or notes without using an unobserved start for estimates.
                return@mapIndexedNotNull cycle.copy(isExcludedFromCalculations = true, updatedAt = timestamp)
            }
        }
        cycle
    }
    return reconcileBoundaries(adjustedCycles, remaining, affectedCycleIds, timestamp)
}

private fun PeriodHistory.moveOverlappingObservations(
    source: CycleEntity,
    observations: MutableList<PeriodDayEntity>,
    durationUpdates: MutableSet<String>,
    timestamp: Long
) {
    val referencedDates = observations.mapTo(mutableSetOf()) { it.cycleId to it.date }
    for ((index, day) in observations.withIndex()) {
        if (day.cycleId != source.id) continue
        val owner = cycles.lastOrNull { it.startDate <= day.date } ?: continue
        if (owner.id != source.id && referencedDates.add(owner.id to day.date)) {
            observations[index] = day.copy(cycleId = owner.id, updatedAt = timestamp)
            durationUpdates += owner.id
        }
    }
}

private fun reconcileBoundaries(
    cycles: List<CycleEntity>,
    days: List<PeriodDayEntity>,
    durationUpdates: Set<String>,
    timestamp: Long
): PeriodHistory {
    val sorted = cycles.sortedBy { it.startDate }
    val datesByCycle = days.groupBy(PeriodDayEntity::cycleId)
    val updated = sorted.mapIndexed { i, cycle ->
        val next = sorted.getOrNull(i + 1)?.startDate
        val end = next?.minusDays(1)
        val observed = datesByCycle[cycle.id].orEmpty().map { it.date }
            .filter { it >= cycle.startDate && (end == null || it <= end) }
        val needsDurationUpdate = cycle.id in durationUpdates ||
            (end != null && cycle.periodEndDate?.let { it > end } == true)
        val duration = if (needsDurationUpdate) {
            CycleCalculator.calculatePeriodDuration(
                periodDays = observed,
                cycleStartDate = cycle.startDate
            )
        } else cycle.periodDuration
        val periodEnd = if (needsDurationUpdate) {
            duration?.takeIf { it > 0 }?.let { observed.minOrNull()?.plusDays(it.toLong() - 1) }
        } else cycle.periodEndDate
        val corrected = cycle.copy(
            endDate = end,
            cycleLength = next?.let { ChronoUnit.DAYS.between(cycle.startDate, it).toInt() },
            periodDuration = duration,
            periodEndDate = periodEnd
        )
        if (corrected == cycle) cycle else corrected.copy(updatedAt = timestamp)
    }
    return PeriodHistory(updated, days.sortedBy { it.id })
}
