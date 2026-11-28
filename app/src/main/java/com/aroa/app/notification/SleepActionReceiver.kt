package com.aroa.app.notification

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.widget.Toast
import androidx.core.app.NotificationCompat
import com.aroa.app.data.local.datastore.AppLockPreference
import com.aroa.app.data.local.datastore.UserPreferencesDataStore
import com.aroa.app.data.local.db.dao.ReminderDao
import com.aroa.app.domain.model.DailyLogChange
import com.aroa.app.domain.model.enums.ReminderType
import com.aroa.app.domain.notification.NotificationPayload
import com.aroa.app.domain.notification.NotificationPayloadBuilder
import com.aroa.app.data.local.db.DatabaseUnavailableException
import com.aroa.app.domain.usecase.symptom.SaveDailyLogDetailsUseCase
import com.aroa.app.R
import java.io.IOException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.koin.core.component.KoinComponent
import org.koin.core.component.inject
import java.time.LocalDate
import java.time.format.DateTimeParseException

class SleepActionReceiver : BroadcastReceiver(), KoinComponent {

    private val saveDailyLogDetails: SaveDailyLogDetailsUseCase by inject()
    private val reminderDao: ReminderDao by inject()
    private val preferences: UserPreferencesDataStore by inject()

    override fun onReceive(context: Context, intent: Intent) {
        val hours = when (intent.action) {
            ACTION_LOG_SLEEP_6_5 -> 6.5f
            ACTION_LOG_SLEEP_7_8 -> 7.5f
            ACTION_LOG_SLEEP_8_PLUS -> 8.5f
            else -> return
        }
        val date = try {
            LocalDate.parse(intent.getStringExtra(EXTRA_SLEEP_DATE) ?: return)
        } catch (_: DateTimeParseException) {
            return
        }

        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                reminderPrivacyMutex.withLock {
                    if (!preferences.canReadTrackingData()) return@launch
                    val type = ReminderType.SLEEP_PHASE_REMINDER
                    val reminder = reminderDao.getReminderByTypeOnce(type) ?: return@launch
                    val payload = NotificationPayloadBuilder.buildPayload(
                        type = type,
                        isDiscreet = reminder.isDiscreet || preferences.discreetNotifications.first(),
                        requireAppUnlock = preferences.appLockPreference.first() != AppLockPreference.DISABLED
                    )
                    if (!reminder.isEnabled || !payload.offersSleepActions) {
                        cancelPostedReminder(context, type)
                        return@launch
                    }

                    if (date != LocalDate.now()) return@launch
                    saveDailyLogDetails(date, listOf(DailyLogChange.SleepDuration(hours)))
                    cancelPostedReminder(context, type)
                    withContext(Dispatchers.Main) {
                        Toast.makeText(context, R.string.sleep_duration_saved, Toast.LENGTH_SHORT).show()
                    }
                }
            } catch (_: DatabaseUnavailableException) {
                // Leave the reminder available and do not confirm a write that could not run.
            } catch (_: IOException) {
                // The local preferences must be available before applying a lock-screen action.
            } finally {
                pendingResult.finish()
            }
        }
    }

    companion object {
        const val CHANNEL_ID_SLEEP = NotificationPayloadBuilder.CHANNEL_SLEEP

        internal const val EXTRA_SLEEP_DATE = "com.aroa.app.EXTRA_SLEEP_DATE"
        const val ACTION_LOG_SLEEP_6_5 = "com.aroa.app.ACTION_LOG_SLEEP_6_5"
        const val ACTION_LOG_SLEEP_7_8 = "com.aroa.app.ACTION_LOG_SLEEP_7_8"
        const val ACTION_LOG_SLEEP_8_PLUS = "com.aroa.app.ACTION_LOG_SLEEP_8_PLUS"
    }
}

object MorningSleepNotificationHelper {

    fun createNotificationChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val name = "Sleep Sanctuary Check-in"
            val description = "One-tap morning rest check-in"
            val importance = NotificationManager.IMPORTANCE_HIGH
            val channel = NotificationChannel(SleepActionReceiver.CHANNEL_ID_SLEEP, name, importance).apply {
                this.description = description
                enableVibration(false)
            }
            val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            notificationManager.createNotificationChannel(channel)
        }
    }

    fun buildSleepNotification(
        context: Context,
        payload: NotificationPayload,
        contentIntent: PendingIntent,
        date: LocalDate
    ): NotificationCompat.Builder {
        fun createAction(action: String, title: String, requestCode: Int): NotificationCompat.Action {
            val intent = Intent(context, SleepActionReceiver::class.java).apply {
                this.action = action
                data = Uri.fromParts("aroa-sleep", date.toString(), null)
                putExtra(SleepActionReceiver.EXTRA_SLEEP_DATE, date.toString())
            }
            val pendingIntent = PendingIntent.getBroadcast(
                context,
                requestCode,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            return NotificationCompat.Action.Builder(0, title, pendingIntent).build()
        }

        return NotificationCompat.Builder(context, SleepActionReceiver.CHANNEL_ID_SLEEP)
            .setSmallIcon(android.R.drawable.ic_popup_reminder)
            .setContentTitle(payload.title)
            .setContentText(payload.body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(payload.body))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(contentIntent)
            .addAction(createAction(SleepActionReceiver.ACTION_LOG_SLEEP_6_5, "6.5 h", 101))
            .addAction(createAction(SleepActionReceiver.ACTION_LOG_SLEEP_7_8, "7.5 h", 102))
            .addAction(createAction(SleepActionReceiver.ACTION_LOG_SLEEP_8_PLUS, "8.5 h", 103))
    }
}

