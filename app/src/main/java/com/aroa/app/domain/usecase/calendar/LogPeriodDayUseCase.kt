package com.aroa.app.domain.usecase.calendar

import androidx.room.withTransaction
import com.aroa.app.data.local.db.AroaDatabase
import com.aroa.app.data.mapper.toDomain
import com.aroa.app.domain.model.Cycle
import com.aroa.app.domain.model.PeriodDay
import com.aroa.app.domain.model.enums.FlowIntensity
import java.time.LocalDate
import java.util.UUID

sealed class LogPeriodResult {
    data class Success(
        val cycle: Cycle,
        val periodDay: PeriodDay,
        val startedNewCycle: Boolean = false,
        val undo: PeriodHistoryUndo? = null
    ) : LogPeriodResult()

    data class ShortCycleWarning(val daysElapsed: Int) : LogPeriodResult() {
        val daysFromCycleStart: Int get() = daysElapsed
    }
}

class LogPeriodDayUseCase(private val database: AroaDatabase) {
    suspend operator fun invoke(
        date: LocalDate,
        flowIntensity: FlowIntensity,
        forceCreateCycle: Boolean = false
    ): LogPeriodResult = database.withTransaction {
        val before = database.readPeriodHistory()
        require(date <= LocalDate.now() || before.days.any { it.date == date }) { "A new flow record must be dated today or earlier" }
        when (val edit = before.log(date, flowIntensity, forceCreateCycle, { UUID.randomUUID().toString() }, System.currentTimeMillis())) {
            is PeriodHistoryEdit.Warning -> LogPeriodResult.ShortCycleWarning(edit.daysFromStart)
            is PeriodHistoryEdit.Saved -> {
                database.applyPeriodHistory(before, edit.history)
                LogPeriodResult.Success(
                    cycle = edit.history.cycles.first { it.id == edit.day.cycleId }.toDomain(),
                    periodDay = edit.day.toDomain(),
                    startedNewCycle = edit.startedNewCycle,
                    undo = if (before == edit.history) null else PeriodHistoryUndo(before, edit.history)
                )
            }
        }
    }

    suspend fun undo(token: PeriodHistoryUndo): Boolean = database.withTransaction {
        val current = database.readPeriodHistory()
        if (current != token.after) return@withTransaction false
        database.applyPeriodHistory(current, token.before)
        true
    }
}
