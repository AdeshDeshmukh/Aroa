package com.aroa.app.data.local.db.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import com.aroa.app.data.local.db.entity.CycleEntity
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate

@Dao
interface CycleDao {

    @Query("SELECT * FROM cycle ORDER BY start_date DESC")
    fun getAllCycles(): Flow<List<CycleEntity>>

    @Query("SELECT * FROM cycle ORDER BY start_date DESC")
    suspend fun getAllCyclesOnce(): List<CycleEntity>

    @Query("SELECT * FROM cycle WHERE id = :id LIMIT 1")
    suspend fun getCycleById(id: String): CycleEntity?

    @Query("SELECT * FROM cycle WHERE end_date IS NULL ORDER BY start_date DESC LIMIT 1")
    suspend fun getCurrentCycle(): CycleEntity?

    @Query("SELECT * FROM cycle WHERE end_date IS NULL ORDER BY start_date DESC LIMIT 1")
    fun observeCurrentCycle(): Flow<CycleEntity?>

    @Query("SELECT * FROM cycle WHERE is_excluded = 0 AND end_date IS NOT NULL ORDER BY start_date DESC LIMIT :limit")
    suspend fun getRecentCompletedCycles(limit: Int = 6): List<CycleEntity>

    @Query("SELECT * FROM cycle WHERE start_date <= :date AND (end_date >= :date OR end_date IS NULL) ORDER BY start_date DESC LIMIT 1")
    suspend fun getCycleForDate(date: LocalDate): CycleEntity?

    @Query("SELECT * FROM cycle WHERE start_date > :date ORDER BY start_date ASC LIMIT 1")
    suspend fun getNextCycleAfter(date: LocalDate): CycleEntity?

    @Query("SELECT * FROM cycle WHERE start_date < :date ORDER BY start_date DESC LIMIT 1")
    suspend fun getPreviousCycleBefore(date: LocalDate): CycleEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(cycle: CycleEntity)

    @Insert
    suspend fun insertNew(cycle: CycleEntity)

    @Update
    suspend fun update(cycle: CycleEntity): Int

    @Transaction
    suspend fun savePreservingPeriodDays(cycle: CycleEntity) {
        // Replacing a cycle deletes its period days through the foreign key.
        if (update(cycle) == 0) {
            insertNew(cycle)
        }
    }

    @Delete
    suspend fun delete(cycle: CycleEntity)

    @Query("DELETE FROM cycle")
    suspend fun deleteAll()
}

