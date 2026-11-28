package com.aroa.app.domain.usecase.symptom

import com.aroa.app.domain.model.DailyLogChange
import com.aroa.app.domain.repository.DailyLogRepository
import java.time.LocalDate

class SaveDailyLogDetailsUseCase(
    private val dailyLogRepository: DailyLogRepository
) {
    suspend operator fun invoke(date: LocalDate, changes: List<DailyLogChange>) {
        dailyLogRepository.saveDailyLogDetails(date, changes)
    }
}
