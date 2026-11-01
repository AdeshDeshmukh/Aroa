package com.aroa.app.domain.usecase.statistics

import com.aroa.app.domain.repository.CycleRepository

class ToggleExcludeCycleUseCase(
    private val cycleRepository: CycleRepository
) {
    suspend operator fun invoke(cycleId: String) {
        val cycle = cycleRepository.getCycleById(cycleId) ?: return
        val updated = cycle.copy(
            isExcludedFromCalculations = !cycle.isExcludedFromCalculations,
            updatedAt = System.currentTimeMillis()
        )
        cycleRepository.saveCycle(updated)
    }
}

