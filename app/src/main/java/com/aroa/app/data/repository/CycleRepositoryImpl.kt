package com.aroa.app.data.repository

import com.aroa.app.data.local.db.dao.CycleDao
import com.aroa.app.data.mapper.toDomain
import com.aroa.app.data.mapper.toEntity
import com.aroa.app.domain.model.Cycle
import com.aroa.app.domain.repository.CycleRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class CycleRepositoryImpl @Inject constructor(
    private val cycleDao: CycleDao
) : CycleRepository {

    override fun getAllCycles(): Flow<List<Cycle>> {
        return cycleDao.getAllCycles().map { list -> list.map { it.toDomain() } }
    }

    override suspend fun getCycleById(id: String): Cycle? {
        return cycleDao.getCycleById(id)?.toDomain()
    }

    override suspend fun getCurrentCycle(): Cycle? {
        return cycleDao.getCurrentCycle()?.toDomain()
    }

    override fun observeCurrentCycle(): Flow<Cycle?> {
        return cycleDao.observeCurrentCycle().map { it?.toDomain() }
    }

    override suspend fun getRecentCompletedCycles(limit: Int): List<Cycle> {
        return cycleDao.getRecentCompletedCycles(limit).map { it.toDomain() }
    }

    override suspend fun getCycleForDate(date: LocalDate): Cycle? {
        return cycleDao.getCycleForDate(date)?.toDomain()
    }

    override suspend fun findOrCreateCycleForDate(date: LocalDate): Cycle {
        val existing = cycleDao.getCycleForDate(date)
        if (existing != null) {
            return existing.toDomain()
        }

        // Check if there is an ongoing previous cycle and close it
        val previousCycle = cycleDao.getPreviousCycleBefore(date)
        if (previousCycle != null && previousCycle.endDate == null) {
            val closedEndDate = date.minusDays(1)
            val cycleLength = ChronoUnit.DAYS.between(previousCycle.startDate, closedEndDate).toInt() + 1
            cycleDao.update(
                previousCycle.copy(
                    endDate = closedEndDate,
                    cycleLength = cycleLength,
                    updatedAt = System.currentTimeMillis()
                )
            )
        }

        // Create new cycle starting on this date
        val newCycle = Cycle(
            id = UUID.randomUUID().toString(),
            startDate = date
        )
        cycleDao.insert(newCycle.toEntity())
        return newCycle
    }

    override suspend fun saveCycle(cycle: Cycle) {
        cycleDao.insert(cycle.toEntity())
    }

    override suspend fun deleteCycle(cycle: Cycle) {
        cycleDao.delete(cycle.toEntity())
    }
}
