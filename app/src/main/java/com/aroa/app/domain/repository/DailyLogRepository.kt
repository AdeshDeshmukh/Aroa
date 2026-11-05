package com.aroa.app.domain.repository

import com.aroa.app.domain.model.DailyLog
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate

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
        waterIntakeMl: Int?,
        sleepQuality: com.aroa.app.domain.model.enums.SleepQuality? = null
    )
    suspend fun logSleepQuality(date: LocalDate, quality: com.aroa.app.domain.model.enums.SleepQuality)
}

