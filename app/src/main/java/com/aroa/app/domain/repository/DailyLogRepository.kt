package com.aroa.app.domain.repository

import com.aroa.app.domain.model.DailyLog
import com.aroa.app.domain.model.DailyLogChange
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate

interface DailyLogRepository {
    fun getDailyLog(date: LocalDate): Flow<DailyLog?>
    suspend fun getDailyLogOnce(date: LocalDate): DailyLog?
    fun getDailyLogsInRange(from: LocalDate, to: LocalDate): Flow<List<DailyLog>>
    suspend fun toggleSymptom(date: LocalDate, symptomOptionId: String)
    suspend fun saveDailyLogDetails(date: LocalDate, changes: List<DailyLogChange>)
}
