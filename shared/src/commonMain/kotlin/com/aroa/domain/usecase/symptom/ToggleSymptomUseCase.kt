package com.aroa.domain.usecase.symptom

import com.aroa.domain.repository.DailyLogRepository
import java.time.LocalDate

class ToggleSymptomUseCase constructor(
    private val dailyLogRepository: DailyLogRepository
) {
    suspend operator fun invoke(date: LocalDate, symptomOptionId: String) {
        dailyLogRepository.toggleSymptom(date, symptomOptionId)
    }
}

