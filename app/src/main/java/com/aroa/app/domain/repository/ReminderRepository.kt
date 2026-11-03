package com.aroa.app.domain.repository

import com.aroa.app.domain.model.Reminder
import com.aroa.app.domain.model.enums.ReminderType
import kotlinx.coroutines.flow.Flow
import java.time.LocalTime

interface ReminderRepository {
    fun getAllReminders(): Flow<List<Reminder>>
    fun getEnabledReminders(): Flow<List<Reminder>>
    fun getReminderByType(type: ReminderType): Flow<Reminder?>
    suspend fun updateReminder(reminder: Reminder)
    suspend fun toggleReminder(type: ReminderType, enabled: Boolean)
    suspend fun updateReminderTime(type: ReminderType, time: LocalTime)
    suspend fun updateDaysBefore(type: ReminderType, daysBefore: Int)
    suspend fun updateDiscreetMode(type: ReminderType, isDiscreet: Boolean)
}

