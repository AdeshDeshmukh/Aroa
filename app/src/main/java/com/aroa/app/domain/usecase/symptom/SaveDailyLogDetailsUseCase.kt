package com.aroa.app.domain.usecase.symptom

import com.aroa.app.domain.repository.DailyLogRepository
import java.time.LocalDate
import javax.inject.Inject

class SaveDailyLogDetailsUseCase @Inject constructor(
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

