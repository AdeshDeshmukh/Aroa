package com.aroa.app.domain.usecase.calendar

import com.aroa.app.domain.calculator.CycleCalculator
import com.aroa.app.domain.repository.CycleRepository
import com.aroa.app.domain.repository.PeriodDayRepository
import java.time.LocalDate
import javax.inject.Inject

class RemovePeriodDayUseCase @Inject constructor(
    private val cycleRepository: CycleRepository,
    private val periodDayRepository: PeriodDayRepository
) {

    suspend operator fun invoke(date: LocalDate) {
        val periodDay = periodDayRepository.getPeriodDayByDate(date) ?: return

        // 1. Delete the period day record
        periodDayRepository.deletePeriodDay(periodDay)

        // 2. Adjust parent cycle
        val cycle = cycleRepository.getCycleById(periodDay.cycleId) ?: return
        val remainingDays = periodDayRepository.getPeriodDaysForCycleOnce(cycle.id)
            .filter { it.date != date }
            .map { it.date }
            .sorted()

        if (remainingDays.isNotEmpty()) {
            val newStartDate = if (date == cycle.startDate) remainingDays.first() else cycle.startDate
            val newDuration = CycleCalculator.calculatePeriodDuration(
                periodDays = remainingDays,
                cycleStartDate = newStartDate
            )
            val newPeriodEnd = newStartDate.plusDays((newDuration - 1).coerceAtLeast(0).toLong())

            val updatedCycle = cycle.copy(
                startDate = newStartDate,
                periodDuration = newDuration,
                periodEnd = newPeriodEnd,
                updatedAt = System.currentTimeMillis()
            )
            cycleRepository.saveCycle(updatedCycle)
        } else {
            // No period days left in this cycle
            val updatedCycle = cycle.copy(
                periodDuration = 0,
                periodEnd = null,
                updatedAt = System.currentTimeMillis()
            )
            cycleRepository.saveCycle(updatedCycle)
        }
    }
}

