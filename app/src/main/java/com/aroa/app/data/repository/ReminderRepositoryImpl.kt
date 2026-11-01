package com.aroa.app.data.repository

import com.aroa.app.data.local.db.dao.ReminderDao
import com.aroa.app.data.local.db.entity.ReminderEntity
import com.aroa.app.domain.model.Reminder
import com.aroa.app.domain.model.enums.ReminderType
import com.aroa.app.domain.repository.ReminderRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.time.LocalTime
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ReminderRepositoryImpl @Inject constructor(
    private val reminderDao: ReminderDao
) : ReminderRepository {

    override fun getAllReminders(): Flow<List<Reminder>> {
        return reminderDao.getAllReminders().map { list -> list.map { it.toDomain() } }
    }

    override fun getEnabledReminders(): Flow<List<Reminder>> {
        return reminderDao.getEnabledReminders().map { list -> list.map { it.toDomain() } }
    }

    override fun getReminderByType(type: ReminderType): Flow<Reminder?> {
        return reminderDao.getReminderByType(type).map { it?.toDomain() }
    }

    override suspend fun updateReminder(reminder: Reminder) {
        reminderDao.update(reminder.toEntity())
    }

    override suspend fun toggleReminder(type: ReminderType, enabled: Boolean) {
        val existing = reminderDao.getReminderByTypeOnce(type)
        if (existing != null) {
            reminderDao.update(existing.copy(isEnabled = enabled, updatedAt = System.currentTimeMillis()))
        }
    }

    override suspend fun updateReminderTime(type: ReminderType, time: LocalTime) {
        val existing = reminderDao.getReminderByTypeOnce(type)
        if (existing != null) {
            reminderDao.update(existing.copy(timeOfDay = time, updatedAt = System.currentTimeMillis()))
        }
    }

    override suspend fun updateDiscreetMode(type: ReminderType, isDiscreet: Boolean) {
        val existing = reminderDao.getReminderByTypeOnce(type)
        if (existing != null) {
            reminderDao.update(existing.copy(isDiscreet = isDiscreet, updatedAt = System.currentTimeMillis()))
        }
    }

    private fun ReminderEntity.toDomain() = Reminder(
        id = id,
        type = type,
        isEnabled = isEnabled,
        timeOfDay = timeOfDay,
        daysBefore = daysBefore,
        customTitle = customTitle,
        isDiscreet = isDiscreet
    )

    private fun Reminder.toEntity() = ReminderEntity(
        id = id,
        type = type,
        isEnabled = isEnabled,
        timeOfDay = timeOfDay,
        daysBefore = daysBefore,
        customTitle = customTitle,
        isDiscreet = isDiscreet,
        updatedAt = System.currentTimeMillis()
    )
}

