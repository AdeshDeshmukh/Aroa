package com.aroa.app.domain.usecase.settings

import android.content.Context
import androidx.core.app.NotificationManagerCompat
import androidx.room.withTransaction
import com.aroa.app.data.export.ClinicalReportExporter
import com.aroa.app.data.local.datastore.UserPreferencesDataStore
import com.aroa.app.data.local.db.AroaDatabase
import com.aroa.app.domain.model.enums.ReminderType
import com.aroa.app.notification.ReminderScheduler
import com.aroa.app.notification.reminderPrivacyMutex
import com.aroa.app.widget.AroaWidgetUpdater
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

class DeleteAllDataUseCase internal constructor(
    private val database: AroaDatabase,
    private val userPreferencesDataStore: UserPreferencesDataStore,
    private val reminderScheduler: ReminderScheduler,
    private val clearVisibleData: suspend () -> Unit
) {
    constructor(
        context: Context,
        database: AroaDatabase,
        preferences: UserPreferencesDataStore,
        reminderScheduler: ReminderScheduler
    ) : this(database, preferences, reminderScheduler, {
        NotificationManagerCompat.from(context).cancelAll()
        AroaWidgetUpdater.showPrivateWidgets(context)
        ClinicalReportExporter.removeLocalReports(context)
    })

    private val resetMutex = Mutex()

    suspend operator fun invoke() = withContext(Dispatchers.IO) {
        resetMutex.withLock {
            reminderPrivacyMutex.withLock {
                userPreferencesDataStore.markDataResetPending()
                finishReset()
            }
        }
    }

    internal suspend fun resumeIfPending() {
        resetMutex.withLock {
            if (userPreferencesDataStore.dataResetPending.first()) {
                reminderPrivacyMutex.withLock { finishReset() }
            }
        }
    }

    private suspend fun finishReset() {
        clearVisibleData()
        for (type in ReminderType.entries) reminderScheduler.cancelReminder(type)

        database.withTransaction {
            database.symptomEntryDao().deleteAll()
            database.dailyLogDao().deleteAll()
            database.periodDayDao().deleteAll()
            database.cycleDao().deleteAll()
            database.userProfileDao().deleteAll()
            database.reminderDao().deleteAll()
            database.reminderDao().insertAll(AroaDatabase.DEFAULT_REMINDERS)
        }

        // Clearing this flag last lets startup retry an interrupted reset.
        userPreferencesDataStore.clear()
    }
}
