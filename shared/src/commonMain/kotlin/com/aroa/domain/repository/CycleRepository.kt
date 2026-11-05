package com.aroa.domain.repository

import com.aroa.domain.model.Cycle
import kotlinx.coroutines.flow.Flow
import kotlinx.datetime.LocalDate

interface CycleRepository {
    fun getAllCycles(): Flow<List<Cycle>>
    suspend fun getCycleById(id: String): Cycle?
    suspend fun getCurrentCycle(): Cycle?
    fun observeCurrentCycle(): Flow<Cycle?>
    suspend fun getRecentCompletedCycles(limit: Int = 6): List<Cycle>
    suspend fun getCycleForDate(date: LocalDate): Cycle?
    suspend fun findOrCreateCycleForDate(date: LocalDate): Cycle
    suspend fun saveCycle(cycle: Cycle)
    suspend fun deleteCycle(cycle: Cycle)
}
