package com.aroa.app.notification

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.aroa.app.data.local.datastore.UserPreferencesDataStore
import com.aroa.app.data.local.db.DatabaseUnavailableException
import java.io.IOException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.withLock
import org.koin.core.component.KoinComponent
import org.koin.core.component.inject

class BootCompletedReceiver : BroadcastReceiver(), KoinComponent {

    private val reminderScheduler: ReminderScheduler by inject()
    private val preferences: UserPreferencesDataStore by inject()

    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action
        if (action == Intent.ACTION_BOOT_COMPLETED ||
            action == Intent.ACTION_MY_PACKAGE_REPLACED ||
            action == Intent.ACTION_TIME_CHANGED ||
            action == Intent.ACTION_TIMEZONE_CHANGED
        ) {
            val pendingResult = goAsync()
            CoroutineScope(Dispatchers.IO).launch {
                try {
                    reminderPrivacyMutex.withLock {
                        if (preferences.canReadTrackingData()) {
                            reminderScheduler.rescheduleAllActive()
                            preferences.finishReminderRecovery()
                        }
                    }
                } catch (_: DatabaseUnavailableException) {
                    preferences.recordReminderRecovery()
                } catch (_: IOException) {
                    preferences.recordReminderRecovery()
                } finally {
                    pendingResult.finish()
                }
            }
        }
    }
}

