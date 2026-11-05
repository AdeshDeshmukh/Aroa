package com.aroa.domain.repository

import com.aroa.domain.model.DailyLog
import kotlinx.coroutines.flow.Flow
import kotlinx.datetime.LocalDate

interface DailyLogRepository {
    fun getDailyLog(date: LocalDate): Flow<DailyLog?>
    suspend fun getDailyLogOnce(date: LocalDate): DailyLog?
    fun getDailyLogsInRange(from: LocalDate, to: LocalDate): Flow<List<DailyLog>>
    suspend fun toggleSymptom(date: LocalDate, symptomOptionId: String)
    suspend fun saveDailyLogDetails(
        date: LocalDate,
        notes: String?,
        basalBodyTemperature: Float?,
        weight: Float?,
        sleepHours: Float?,
        waterIntakeMl: Int?
    )
}

