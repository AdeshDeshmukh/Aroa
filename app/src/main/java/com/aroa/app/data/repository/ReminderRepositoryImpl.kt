package com.aroa.app.data.repository

import com.aroa.app.data.local.db.dao.ReminderDao
import com.aroa.app.data.local.db.entity.ReminderEntity
import com.aroa.app.domain.model.Reminder
import com.aroa.app.domain.model.enums.ReminderType
import com.aroa.app.domain.repository.ReminderRepository
import com.aroa.app.notification.ReminderScheduler
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.time.LocalTime


class ReminderRepositoryImpl constructor(
    private val reminderDao: ReminderDao,
    private val reminderScheduler: ReminderScheduler? = null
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
        if (reminder.isEnabled) {
            reminderScheduler?.scheduleReminder(reminder)
        } else {
            reminderScheduler?.cancelReminder(reminder.type)
        }
    }

    override suspend fun toggleReminder(type: ReminderType, enabled: Boolean) {
        val existing = reminderDao.getReminderByTypeOnce(type)
        if (existing != null) {
            val updated = existing.copy(isEnabled = enabled, updatedAt = System.currentTimeMillis())
            reminderDao.update(updated)
            if (enabled) {
                reminderScheduler?.scheduleReminder(updated.toDomain())
            } else {
                reminderScheduler?.cancelReminder(type)
            }
        }
    }

    override suspend fun updateReminderTime(type: ReminderType, time: LocalTime) {
        val existing = reminderDao.getReminderByTypeOnce(type)
        if (existing != null) {
            val updated = existing.copy(timeOfDay = time, updatedAt = System.currentTimeMillis())
            reminderDao.update(updated)
            if (updated.isEnabled) {
                reminderScheduler?.scheduleReminder(updated.toDomain())
            }
        }
    }

    override suspend fun updateDaysBefore(type: ReminderType, daysBefore: Int) {
        val existing = reminderDao.getReminderByTypeOnce(type)
        if (existing != null) {
            val updated = existing.copy(daysBefore = daysBefore, updatedAt = System.currentTimeMillis())
            reminderDao.update(updated)
            if (updated.isEnabled) {
                reminderScheduler?.scheduleReminder(updated.toDomain())
            }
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

