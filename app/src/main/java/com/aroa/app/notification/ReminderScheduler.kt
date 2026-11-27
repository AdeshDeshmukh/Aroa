package com.aroa.app.notification

import com.aroa.app.data.local.datastore.UserPreferencesDataStore
import com.aroa.app.domain.model.Reminder
import com.aroa.app.domain.model.enums.ReminderType
import kotlinx.coroutines.sync.withLock

interface ReminderScheduler {
    suspend fun scheduleReminder(reminder: Reminder)
    fun cancelReminder(type: ReminderType)
    suspend fun rescheduleAllActive()
    suspend fun refreshCyclePredictions()
}

internal suspend fun ReminderScheduler.resumeAfterDatabaseRecovery(preferences: UserPreferencesDataStore) {
    reminderPrivacyMutex.withLock {
        if (preferences.reminderRecoveryPending() && preferences.canReadTrackingData()) {
            rescheduleAllActive()
            preferences.finishReminderRecovery()
        }
    }
}

