package com.aroa.app.data.repository

import com.aroa.app.data.local.db.dao.PeriodDayDao
import com.aroa.app.data.mapper.toDomain
import com.aroa.app.data.mapper.toEntity
import com.aroa.app.domain.model.PeriodDay
import com.aroa.app.domain.repository.PeriodDayRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.time.LocalDate
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class PeriodDayRepositoryImpl @Inject constructor(
    private val periodDayDao: PeriodDayDao
) : PeriodDayRepository {

    override fun getAllPeriodDays(): Flow<List<PeriodDay>> {
        return periodDayDao.getAllPeriodDays().map { list -> list.map { it.toDomain() } }
    }

    override fun getPeriodDaysForCycle(cycleId: String): Flow<List<PeriodDay>> {
        return periodDayDao.getPeriodDaysForCycle(cycleId).map { list -> list.map { it.toDomain() } }
    }

    override suspend fun getPeriodDaysForCycleOnce(cycleId: String): List<PeriodDay> {
        return periodDayDao.getPeriodDaysForCycleOnce(cycleId).map { it.toDomain() }
    }

    override suspend fun getPeriodDayByDate(date: LocalDate): PeriodDay? {
        return periodDayDao.getPeriodDayByDate(date)?.toDomain()
    }

    override fun getPeriodDaysBetween(startDate: LocalDate, endDate: LocalDate): Flow<List<PeriodDay>> {
        return periodDayDao.getPeriodDaysBetween(startDate, endDate).map { list -> list.map { it.toDomain() } }
    }

    override suspend fun savePeriodDay(periodDay: PeriodDay) {
        periodDayDao.insertOrUpdate(periodDay.toEntity())
    }

    override suspend fun deletePeriodDay(periodDay: PeriodDay) {
        periodDayDao.delete(periodDay.toEntity())
    }

    override suspend fun deletePeriodDayByDate(date: LocalDate) {
        periodDayDao.deleteByDate(date)
    }
}
