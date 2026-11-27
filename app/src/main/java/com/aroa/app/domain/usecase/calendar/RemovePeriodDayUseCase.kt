package com.aroa.app.domain.usecase.calendar

import androidx.room.withTransaction
import com.aroa.app.data.local.db.AroaDatabase
import java.time.LocalDate

class RemovePeriodDayUseCase(private val database: AroaDatabase) {
    suspend operator fun invoke(date: LocalDate): PeriodHistoryUndo? = database.withTransaction {
        val before = database.readPeriodHistory()
        val after = before.remove(date, System.currentTimeMillis())
        if (before == after) return@withTransaction null
        database.applyPeriodHistory(before, after)
        PeriodHistoryUndo(before, after)
    }
}
