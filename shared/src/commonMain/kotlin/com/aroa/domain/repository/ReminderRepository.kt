package com.aroa.domain.repository

import com.aroa.domain.model.Reminder
import com.aroa.domain.model.enums.ReminderType
import kotlinx.coroutines.flow.Flow
import kotlinx.datetime.LocalTime

interface ReminderRepository {
    fun getAllReminders(): Flow<List<Reminder>>
    fun getEnabledReminders(): Flow<List<Reminder>>
    fun getReminderByType(type: ReminderType): Flow<Reminder?>
    suspend fun updateReminder(reminder: Reminder)
    suspend fun toggleReminder(type: ReminderType, enabled: Boolean)
    suspend fun updateReminderTime(type: ReminderType, time: LocalTime)
    suspend fun updateDiscreetMode(type: ReminderType, isDiscreet: Boolean)
}

