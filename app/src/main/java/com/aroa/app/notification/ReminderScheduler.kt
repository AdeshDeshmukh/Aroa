package com.aroa.app.notification

import com.aroa.app.domain.model.Reminder
import com.aroa.app.domain.model.enums.ReminderType

interface ReminderScheduler {
    suspend fun scheduleReminder(reminder: Reminder)
    fun cancelReminder(type: ReminderType)
    suspend fun rescheduleAllActive()
    suspend fun refreshCyclePredictions()
}

