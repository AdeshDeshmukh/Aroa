package com.aroa.app.domain.usecase.statistics

import com.aroa.app.data.local.datastore.UserPreferencesDataStore
import com.aroa.app.domain.calculator.BbtThermalShiftCalculator
import com.aroa.app.domain.model.BbtThermalShiftResult
import com.aroa.app.domain.repository.CycleRepository
import com.aroa.app.domain.repository.DailyLogRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import java.time.LocalDate

class GetBbtThermalShiftUseCase(
    private val cycleRepository: CycleRepository,
    private val dailyLogRepository: DailyLogRepository,
    private val userPreferencesDataStore: UserPreferencesDataStore
) {

    operator fun invoke(): Flow<BbtThermalShiftResult> {
        val today = LocalDate.now()

        return combine(
            cycleRepository.observeCurrentCycle(),
            cycleRepository.getAllCycles(),
            userPreferencesDataStore.temperatureUnit
        ) { currentCycle, allCycles, unit ->
            // Use current active cycle or most recent recorded cycle
            val activeCycle = currentCycle ?: allCycles.maxByOrNull { it.startDate }
            val cycleStart = activeCycle?.startDate ?: today.minusDays(28)
            val cycleEnd = activeCycle?.endDate ?: today

            Triple(cycleStart, cycleEnd, unit)
        }.flatMapLatest { (cycleStart, cycleEnd, unit) ->
            dailyLogRepository.getDailyLogsInRange(cycleStart, cycleEnd).flatMapLatest { logs ->
                val bbtPairs = logs
                    .filter { it.basalBodyTemperature != null }
                    .map { Pair(it.date, it.basalBodyTemperature!!) }

                val result = BbtThermalShiftCalculator.calculate(
                    rawLogs = bbtPairs,
                    cycleStartDate = cycleStart,
                    unit = unit
                )
                flowOf(result)
            }
        }
    }
}

