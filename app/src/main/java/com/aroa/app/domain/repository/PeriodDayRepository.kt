package com.aroa.app.domain.repository

import com.aroa.app.domain.model.PeriodDay
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate

interface PeriodDayRepository {
    fun getAllPeriodDays(): Flow<List<PeriodDay>>
    fun getPeriodDaysForCycle(cycleId: String): Flow<List<PeriodDay>>
    suspend fun getPeriodDaysForCycleOnce(cycleId: String): List<PeriodDay>
    suspend fun getPeriodDayByDate(date: LocalDate): PeriodDay?
    fun getPeriodDaysBetween(startDate: LocalDate, endDate: LocalDate): Flow<List<PeriodDay>>
    suspend fun savePeriodDay(periodDay: PeriodDay)
    suspend fun deletePeriodDay(periodDay: PeriodDay)
    suspend fun deletePeriodDayByDate(date: LocalDate)
}
