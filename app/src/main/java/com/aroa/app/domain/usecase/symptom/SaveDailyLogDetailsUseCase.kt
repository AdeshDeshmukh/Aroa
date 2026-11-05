package com.aroa.app.domain.usecase.symptom

import com.aroa.app.domain.repository.DailyLogRepository
import java.time.LocalDate

class SaveDailyLogDetailsUseCase constructor(
    private val dailyLogRepository: DailyLogRepository
) {
    suspend operator fun invoke(
        date: LocalDate,
        notes: String?,
        bbt: Float?,
        weight: Float?,
        sleepHours: Float?,
        waterMl: Int?,
        sleepQuality: com.aroa.app.domain.model.enums.SleepQuality? = null
    ) {
        dailyLogRepository.saveDailyLogDetails(date, notes, bbt, weight, sleepHours, waterMl, sleepQuality)
    }
}

