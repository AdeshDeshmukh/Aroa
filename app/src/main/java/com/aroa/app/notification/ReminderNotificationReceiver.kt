package com.aroa.app.notification

import android.app.Notification
import android.Manifest
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.ActivityCompat
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.aroa.app.MainActivity
import com.aroa.app.data.local.datastore.AppLockPreference
import com.aroa.app.data.local.datastore.UserPreferencesDataStore
import com.aroa.app.data.local.db.dao.ReminderDao
import com.aroa.app.domain.model.Reminder
import com.aroa.app.domain.model.enums.ReminderType
import com.aroa.app.domain.notification.NotificationPayload
import com.aroa.app.domain.notification.NotificationPayloadBuilder
import com.aroa.app.domain.usecase.dashboard.GetDashboardDataUseCase
import com.aroa.app.domain.usecase.dashboard.DashboardData
import com.aroa.app.data.local.db.DatabaseUnavailableException
import java.io.IOException
import java.time.LocalDate
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import org.koin.core.component.KoinComponent
import org.koin.core.component.inject

internal val reminderPrivacyMutex = Mutex()

class ReminderNotificationReceiver : BroadcastReceiver(), KoinComponent {

    private val reminderDao: ReminderDao by inject()
    private val preferencesDataStore: UserPreferencesDataStore by inject()
    private val reminderScheduler: ReminderScheduler by inject()
    private val dashboardData: GetDashboardDataUseCase by inject()

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != AndroidReminderScheduler.ACTION_TRIGGER_REMINDER) return

        val typeString = intent.getStringExtra(AndroidReminderScheduler.EXTRA_REMINDER_TYPE) ?: return
        val type = try {
            ReminderType.valueOf(typeString)
        } catch (e: IllegalArgumentException) {
            return
        }

        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                handleNotification(context, type)
            } catch (_: DatabaseUnavailableException) {
                preferencesDataStore.recordReminderRecovery()
            } catch (_: IOException) {
                preferencesDataStore.recordReminderRecovery()
            } finally {
                pendingResult.finish()
            }
        }
    }

    @android.annotation.SuppressLint("MissingPermission")
    private suspend fun handleNotification(context: Context, type: ReminderType) {
        reminderPrivacyMutex.withLock {
            if (!preferencesDataStore.canReadTrackingData()) return
            // 2. Fetch reminder entity to verify it is still enabled
            val reminder = reminderDao.getReminderByTypeOnce(type) ?: return
            if (!reminder.isEnabled) return
            val nextReminder = Reminder(
                id = reminder.id,
                type = reminder.type,
                isEnabled = reminder.isEnabled,
                timeOfDay = reminder.timeOfDay,
                daysBefore = reminder.daysBefore,
                customTitle = reminder.customTitle,
                isDiscreet = reminder.isDiscreet
            )
            val notificationManager = NotificationManagerCompat.from(context)
            if (!notificationManager.areNotificationsEnabled() ||
                (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                    ActivityCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) !=
                        PackageManager.PERMISSION_GRANTED)
            ) {
                reminderScheduler.scheduleReminder(nextReminder)
                return
            }

            if (type in setOf(ReminderType.PERIOD_APPROACHING, ReminderType.PERIOD_LATE, ReminderType.FERTILE_WINDOW)) {
                val today = LocalDate.now()
                val forecast = dashboardData(today).first()
                if (!forecast.matchesReminder(nextReminder, today)) {
                    reminderScheduler.scheduleReminder(nextReminder)
                    return
                }
            }

            // 3. Resolve discreet mode (either global toggle or per-reminder flag)
            val globalDiscreet = preferencesDataStore.discreetNotifications.first()
            val isDiscreet = reminder.isDiscreet || globalDiscreet

            // 4. Build payload with strict health privacy protection
            val payload = NotificationPayloadBuilder.buildPayload(
                type = type,
                isDiscreet = isDiscreet,
                daysBefore = reminder.daysBefore,
                customTitle = reminder.customTitle,
                requireAppUnlock = type == ReminderType.SLEEP_PHASE_REMINDER &&
                    preferencesDataStore.appLockPreference.first() != AppLockPreference.DISABLED
            )

            // 5. Build open intent targeting MainActivity
            val openIntent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
            val contentPendingIntent = PendingIntent.getActivity(
                context,
                AndroidReminderScheduler.getRequestCode(type),
                openIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            // Reschedule while the same lock serializes edits, privacy and deletion.
            reminderScheduler.scheduleReminder(nextReminder)
            try {
                notificationManager.notify(
                    AndroidReminderScheduler.getRequestCode(type),
                    buildReminderNotification(context, payload, contentPendingIntent)
                )
            } catch (_: SecurityException) {
                // The system may revoke permission between checking it and posting.
            }
        }
    }
}

internal fun DashboardData.matchesReminder(reminder: Reminder, today: LocalDate): Boolean {
    val estimate = periodPrediction ?: return false
    return when (reminder.type) {
        ReminderType.PERIOD_APPROACHING -> {
            val firstAlert = estimate.predictedStartDate.minusDays((reminder.daysBefore ?: 2).toLong())
            today >= firstAlert && today < estimate.predictedStartDate
        }
        ReminderType.PERIOD_LATE -> today > estimate.predictedStartDate
        ReminderType.FERTILE_WINDOW -> showFertility && today in estimate.fertileWindowStart..estimate.fertileWindowEnd
        else -> true
    }
}

internal fun buildReminderNotification(
    context: Context,
    payload: NotificationPayload,
    contentIntent: PendingIntent
): Notification {
    if (payload.channelId == NotificationPayloadBuilder.CHANNEL_SLEEP) {
        MorningSleepNotificationHelper.createNotificationChannel(context)
    }
    if (payload.offersSleepActions) {
        return MorningSleepNotificationHelper.buildSleepNotification(context, payload, contentIntent, LocalDate.now()).build()
    }
    return NotificationCompat.Builder(context, payload.channelId)
        .setSmallIcon(android.R.drawable.ic_popup_reminder)
        .setContentTitle(payload.title)
        .setContentText(payload.body)
        .setStyle(NotificationCompat.BigTextStyle().bigText(payload.body))
        .setPriority(NotificationCompat.PRIORITY_HIGH)
        .setAutoCancel(true)
        .setContentIntent(contentIntent)
        .build()
}

internal fun cancelPostedReminder(context: Context, type: ReminderType) {
    NotificationManagerCompat.from(context).cancel(AndroidReminderScheduler.getRequestCode(type))
}
