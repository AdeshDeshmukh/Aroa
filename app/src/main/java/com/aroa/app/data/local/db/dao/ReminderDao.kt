package com.aroa.app.data.local.db.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.aroa.app.data.local.db.entity.ReminderEntity
import com.aroa.app.domain.model.enums.ReminderType
import kotlinx.coroutines.flow.Flow

@Dao
interface ReminderDao {

    @Query("SELECT * FROM reminder ORDER BY created_at ASC")
    fun getAllReminders(): Flow<List<ReminderEntity>>

    @Query("SELECT * FROM reminder WHERE is_enabled = 1")
    fun getEnabledReminders(): Flow<List<ReminderEntity>>

    @Query("SELECT * FROM reminder WHERE type = :type LIMIT 1")
    fun getReminderByType(type: ReminderType): Flow<ReminderEntity?>

    @Query("SELECT * FROM reminder WHERE type = :type LIMIT 1")
    suspend fun getReminderByTypeOnce(type: ReminderType): ReminderEntity?

    @Insert
    suspend fun insertNew(reminder: ReminderEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(reminder: ReminderEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(reminders: List<ReminderEntity>)

    @Update
    suspend fun update(reminder: ReminderEntity)

    @Delete
    suspend fun delete(reminder: ReminderEntity)

    @Query("SELECT * FROM reminder ORDER BY created_at ASC")
    suspend fun getAllRemindersOnce(): List<ReminderEntity>

    @Query("DELETE FROM reminder")
    suspend fun deleteAll()
}

