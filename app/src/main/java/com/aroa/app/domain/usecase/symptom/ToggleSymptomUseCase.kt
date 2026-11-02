package com.aroa.app.domain.usecase.symptom

import com.aroa.app.domain.repository.DailyLogRepository
import java.time.LocalDate

class ToggleSymptomUseCase constructor(
    private val dailyLogRepository: DailyLogRepository
) {
    suspend operator fun invoke(date: LocalDate, symptomOptionId: String) {
        dailyLogRepository.toggleSymptom(date, symptomOptionId)
    }
}

