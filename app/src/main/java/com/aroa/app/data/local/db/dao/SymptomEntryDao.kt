package com.aroa.app.data.local.db.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.aroa.app.data.local.db.entity.SymptomEntryEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface SymptomEntryDao {

    @Query("SELECT * FROM symptom_entry WHERE daily_log_id = :dailyLogId")
    fun getEntriesForDailyLog(dailyLogId: String): Flow<List<SymptomEntryEntity>>

    @Query("SELECT * FROM symptom_entry WHERE daily_log_id = :dailyLogId")
    suspend fun getEntriesForDailyLogOnce(dailyLogId: String): List<SymptomEntryEntity>

    @Query("SELECT * FROM symptom_entry WHERE daily_log_id = :dailyLogId AND symptom_option_id = :symptomOptionId LIMIT 1")
    suspend fun getEntry(dailyLogId: String, symptomOptionId: String): SymptomEntryEntity?

    @Query("DELETE FROM symptom_entry WHERE daily_log_id = :dailyLogId AND symptom_option_id = :symptomOptionId")
    suspend fun deleteByOptionAndLog(dailyLogId: String, symptomOptionId: String)

    @Insert
    suspend fun insertNew(entry: SymptomEntryEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entry: SymptomEntryEntity)

    @Delete
    suspend fun delete(entry: SymptomEntryEntity)

    @Query("SELECT * FROM symptom_entry")
    suspend fun getAllEntriesOnce(): List<SymptomEntryEntity>

    @Query("DELETE FROM symptom_entry")
    suspend fun deleteAll()
}

