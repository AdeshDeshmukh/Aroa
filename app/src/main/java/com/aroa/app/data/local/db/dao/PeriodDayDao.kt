package com.aroa.app.data.local.db.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.aroa.app.data.local.db.entity.PeriodDayEntity
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate

@Dao
interface PeriodDayDao {

    @Query("SELECT * FROM period_day ORDER BY date DESC")
    fun getAllPeriodDays(): Flow<List<PeriodDayEntity>>

    @Query("SELECT * FROM period_day ORDER BY date DESC")
    suspend fun getAllPeriodDaysOnce(): List<PeriodDayEntity>

    @Query("SELECT * FROM period_day WHERE cycle_id = :cycleId ORDER BY date ASC")
    fun getPeriodDaysForCycle(cycleId: String): Flow<List<PeriodDayEntity>>

    @Query("SELECT * FROM period_day WHERE cycle_id = :cycleId ORDER BY date ASC")
    suspend fun getPeriodDaysForCycleOnce(cycleId: String): List<PeriodDayEntity>

    @Query("SELECT * FROM period_day WHERE date = :date LIMIT 1")
    suspend fun getPeriodDayByDate(date: LocalDate): PeriodDayEntity?

    @Query("SELECT * FROM period_day WHERE date BETWEEN :startDate AND :endDate ORDER BY date ASC")
    fun getPeriodDaysBetween(startDate: LocalDate, endDate: LocalDate): Flow<List<PeriodDayEntity>>

    @Insert
    suspend fun insertNew(periodDay: PeriodDayEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertOrUpdate(periodDay: PeriodDayEntity)

    @Update
    suspend fun update(periodDay: PeriodDayEntity)

    @Delete
    suspend fun delete(periodDay: PeriodDayEntity)

    @Query("DELETE FROM period_day WHERE date = :date")
    suspend fun deleteByDate(date: LocalDate)

    @Query("DELETE FROM period_day")
    suspend fun deleteAll()
}

