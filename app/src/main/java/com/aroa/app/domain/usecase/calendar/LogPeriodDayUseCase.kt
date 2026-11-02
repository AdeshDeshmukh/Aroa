package com.aroa.app.domain.usecase.calendar

import com.aroa.app.domain.calculator.CycleCalculator
import com.aroa.app.domain.model.Cycle
import com.aroa.app.domain.model.PeriodDay
import com.aroa.app.domain.model.enums.FlowIntensity
import com.aroa.app.domain.repository.CycleRepository
import com.aroa.app.domain.repository.PeriodDayRepository
import kotlinx.coroutines.flow.firstOrNull
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import java.util.UUID

sealed class LogPeriodResult {
    data class Success(val cycle: Cycle, val periodDay: PeriodDay) : LogPeriodResult()
    data class ShortCycleWarning(val daysElapsed: Int) : LogPeriodResult() {
        val daysFromCycleStart: Int get() = daysElapsed
    }
}

class LogPeriodDayUseCase(
    private val cycleRepository: CycleRepository,
    private val periodDayRepository: PeriodDayRepository
) {

    suspend operator fun invoke(
        date: LocalDate,
        flowIntensity: FlowIntensity,
        forceCreateCycle: Boolean = false
    ): LogPeriodResult {
        // 1. Check if a period record already exists for this date
        val existingPeriodDay = periodDayRepository.getPeriodDayByDate(date)
        if (existingPeriodDay != null) {
            val updated = existingPeriodDay.copy(flowIntensity = flowIntensity)
            periodDayRepository.savePeriodDay(updated)
            val parentCycle = cycleRepository.getCycleById(existingPeriodDay.cycleId)
                ?: cycleRepository.findOrCreateCycleForDate(date)
            return LogPeriodResult.Success(parentCycle, updated)
        }

        // 2. Fetch or create cycle boundary
        val currentCycle = cycleRepository.getCycleForDate(date)
            ?: cycleRepository.getAllCycles().firstOrNull()?.filter { it.startDate <= date }?.maxByOrNull { it.startDate }

        val targetCycle: Cycle = if (currentCycle != null) {
            val daysFromCycleStart = ChronoUnit.DAYS.between(currentCycle.startDate, date).toInt()

            if (currentCycle.endDate == null && daysFromCycleStart >= CycleCalculator.MIN_REGULAR_CYCLE_DAYS) {
                // Time elapsed is >= 21 days from current cycle start: Start new cycle!
                // Close the prior cycle
                val closedPrior = currentCycle.copy(
                    endDate = date.minusDays(1),
                    cycleLength = daysFromCycleStart,
                    updatedAt = System.currentTimeMillis()
                )
                cycleRepository.saveCycle(closedPrior)

                // Create new cycle
                val newCycle = Cycle(
                    id = UUID.randomUUID().toString(),
                    startDate = date,
                    periodDuration = 1,
                    periodEndDate = date
                )
                cycleRepository.saveCycle(newCycle)
                newCycle
            } else if (currentCycle.endDate == null && daysFromCycleStart in 2..<CycleCalculator.MIN_REGULAR_CYCLE_DAYS) {
                // Short cycle scenario (< 21 days, but after a multi-day break)
                val cyclePeriodDays = periodDayRepository.getPeriodDaysForCycleOnce(currentCycle.id)
                val lastLoggedDate = cyclePeriodDays.maxOfOrNull { it.date } ?: currentCycle.startDate
                val gapFromLastPeriod = ChronoUnit.DAYS.between(lastLoggedDate, date).toInt()

                if (gapFromLastPeriod > CycleCalculator.DEFAULT_GAP_TOLERANCE_DAYS + 1 &&
                    flowIntensity != FlowIntensity.SPOTTING
                ) {
                    if (!forceCreateCycle) {
                        return LogPeriodResult.ShortCycleWarning(daysFromCycleStart)
                    }
                    // User confirmed starting a short cycle
                    val closedPrior = currentCycle.copy(
                        endDate = date.minusDays(1),
                        cycleLength = daysFromCycleStart,
                        updatedAt = System.currentTimeMillis()
                    )
                    cycleRepository.saveCycle(closedPrior)

                    val newCycle = Cycle(
                        id = UUID.randomUUID().toString(),
                        startDate = date,
                        periodDuration = 1,
                        periodEndDate = date
                    )
                    cycleRepository.saveCycle(newCycle)
                    newCycle
                } else {
                    currentCycle
                }
            } else {
                currentCycle
            }
        } else {
            // No prior cycle before this date; create new initial cycle
            val newCycle = Cycle(
                id = UUID.randomUUID().toString(),
                startDate = date,
                periodDuration = 1,
                periodEndDate = date
            )
            cycleRepository.saveCycle(newCycle)
            newCycle
        }

        // 3. Persist the PeriodDay
        val newPeriodDay = PeriodDay(
            id = UUID.randomUUID().toString(),
            cycleId = targetCycle.id,
            date = date,
            flowIntensity = flowIntensity
        )
        periodDayRepository.savePeriodDay(newPeriodDay)

        // 4. Update cycle's period duration and periodEndDate with gap tolerance
        val allPeriodDays = periodDayRepository.getPeriodDaysForCycleOnce(targetCycle.id)
            .map { it.date }
            .plus(date)
            .distinct()

        val updatedDuration = CycleCalculator.calculatePeriodDuration(
            periodDays = allPeriodDays,
            cycleStartDate = targetCycle.startDate
        )
        val calculatedEnd = targetCycle.startDate.plusDays((updatedDuration - 1).coerceAtLeast(0).toLong())

        val updatedCycle = targetCycle.copy(
            periodDuration = updatedDuration,
            periodEndDate = calculatedEnd,
            updatedAt = System.currentTimeMillis()
        )
        cycleRepository.saveCycle(updatedCycle)

        return LogPeriodResult.Success(updatedCycle, newPeriodDay)
    }
}
