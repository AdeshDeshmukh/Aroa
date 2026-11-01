package com.aroa.app.domain.usecase.symptom

import com.aroa.app.domain.repository.DailyLogRepository
import java.time.LocalDate
import javax.inject.Inject

class ToggleSymptomUseCase @Inject constructor(
    private val dailyLogRepository: DailyLogRepository
) {
    suspend operator fun invoke(date: LocalDate, symptomOptionId: String) {
        dailyLogRepository.toggleSymptom(date, symptomOptionId)
    }
}

