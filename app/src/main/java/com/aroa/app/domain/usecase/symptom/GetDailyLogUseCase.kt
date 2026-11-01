package com.aroa.app.domain.usecase.symptom

import com.aroa.app.domain.model.DailyLog
import com.aroa.app.domain.repository.DailyLogRepository
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate
import javax.inject.Inject

class GetDailyLogUseCase @Inject constructor(
    private val dailyLogRepository: DailyLogRepository
) {
    operator fun invoke(date: LocalDate): Flow<DailyLog?> {
        return dailyLogRepository.getDailyLog(date)
    }
}

