package com.aroa.app.domain.usecase.statistics

import com.aroa.app.domain.model.Cycle
import com.aroa.app.domain.repository.CycleRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class GetCycleHistoryUseCase(
    private val cycleRepository: CycleRepository
) {
    operator fun invoke(): Flow<List<Cycle>> {
        return cycleRepository.getAllCycles().map { cycles ->
            cycles.filter { it.endDate != null }.sortedByDescending { it.startDate }
        }
    }
}

