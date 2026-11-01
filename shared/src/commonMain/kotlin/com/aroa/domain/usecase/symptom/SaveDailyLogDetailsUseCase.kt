package com.aroa.domain.usecase.symptom

import com.aroa.domain.repository.DailyLogRepository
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
        waterMl: Int?
    ) {
        dailyLogRepository.saveDailyLogDetails(date, notes, bbt, weight, sleepHours, waterMl)
    }
}

