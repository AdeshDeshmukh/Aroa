package com.aroa.app.domain.usecase.sleep

import com.aroa.app.domain.model.DailyLogChange
import com.aroa.app.domain.model.enums.SleepQuality
import com.aroa.app.domain.repository.DailyLogRepository
import java.time.LocalDate

class LogSleepQualityUseCase(
    private val dailyLogRepository: DailyLogRepository
) {
    suspend operator fun invoke(date: LocalDate = LocalDate.now(), quality: SleepQuality) {
        dailyLogRepository.saveDailyLogDetails(date, listOf(DailyLogChange.SleepRating(quality)))
    }
}

