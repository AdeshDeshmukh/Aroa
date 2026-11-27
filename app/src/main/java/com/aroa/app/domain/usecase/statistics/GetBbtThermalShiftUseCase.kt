package com.aroa.app.domain.usecase.statistics

import com.aroa.app.data.local.datastore.UserPreferencesDataStore
import com.aroa.app.domain.calculator.BbtThermalShiftCalculator
import com.aroa.app.domain.model.BbtThermalShiftResult
import com.aroa.app.domain.model.enums.TemperatureUnit
import com.aroa.app.domain.repository.CycleRepository
import com.aroa.app.domain.repository.DailyLogRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import java.time.LocalDate

private data class BbtCycleParams(
    val cycleStart: LocalDate?,
    val cycleEnd: LocalDate,
    val unit: TemperatureUnit
)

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
            val activeCycle = currentCycle?.takeIf { it.startDate <= today }
                ?: allCycles.filter { it.startDate <= today }.maxByOrNull { it.startDate }
            val cycleStart = activeCycle?.startDate
            val cycleEnd = activeCycle?.endDate?.coerceAtMost(today) ?: today

            BbtCycleParams(cycleStart, cycleEnd, unit)
        }.flatMapLatest { params ->
            dailyLogRepository.getDailyLogsInRange(params.cycleStart ?: today.minusDays(27), params.cycleEnd).map { logs ->
                val bbtPairs = logs
                    .filter { it.basalBodyTemperature != null }
                    .map { Pair(it.date, it.basalBodyTemperature!!) }

                BbtThermalShiftCalculator.calculate(
                    rawLogs = bbtPairs,
                    cycleStartDate = params.cycleStart,
                    unit = params.unit
                )
            }
        }
    }
}

