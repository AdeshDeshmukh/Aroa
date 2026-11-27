package com.aroa.app.data.local.db.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import com.aroa.app.data.local.db.entity.DailyLogEntity
import com.aroa.app.data.local.db.entity.DailyLogWithSymptoms
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate

@Dao
interface DailyLogDao {

    @Query("SELECT * FROM daily_log WHERE date = :date LIMIT 1")
    suspend fun getDailyLogForDate(date: LocalDate): DailyLogEntity?

    @Query("SELECT * FROM daily_log WHERE date = :date LIMIT 1")
    fun observeDailyLogForDate(date: LocalDate): Flow<DailyLogEntity?>

    @Transaction
    @Query("SELECT * FROM daily_log WHERE date BETWEEN :from AND :to ORDER BY date DESC")
    fun getDailyLogsInRange(from: LocalDate, to: LocalDate): Flow<List<DailyLogWithSymptoms>>

    @Insert
    suspend fun insertNew(dailyLog: DailyLogEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(dailyLog: DailyLogEntity)

    @Update
    suspend fun update(dailyLog: DailyLogEntity)

    @Delete
    suspend fun delete(dailyLog: DailyLogEntity)

    @Query("SELECT * FROM daily_log ORDER BY date DESC")
    suspend fun getAllDailyLogsOnce(): List<DailyLogEntity>

    @Query("DELETE FROM daily_log")
    suspend fun deleteAll()
}

