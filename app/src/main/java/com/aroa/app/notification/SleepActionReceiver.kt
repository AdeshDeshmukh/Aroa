package com.aroa.app.notification

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import android.widget.Toast
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.aroa.app.MainActivity
import com.aroa.app.data.local.db.dao.DailyLogDao
import com.aroa.app.data.local.db.entity.DailyLogEntity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import org.koin.core.component.KoinComponent
import org.koin.core.component.inject
import java.time.LocalDate
import java.util.UUID

class SleepActionReceiver : BroadcastReceiver(), KoinComponent {

    private val dailyLogDao: DailyLogDao by inject()

    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action ?: return
        val hours = when (action) {
            ACTION_LOG_SLEEP_LESS_THAN_6 -> 5.5f
            ACTION_LOG_SLEEP_7_8 -> 7.5f
            ACTION_LOG_SLEEP_8_PLUS -> 8.5f
            else -> return
        }

        val qualityLabel = when (action) {
            ACTION_LOG_SLEEP_LESS_THAN_6 -> "LESS_THAN_6"
            ACTION_LOG_SLEEP_7_8 -> "SEVEN_TO_EIGHT"
            ACTION_LOG_SLEEP_8_PLUS -> "EIGHT_PLUS"
            else -> "SEVEN_TO_EIGHT"
        }

        val friendlyToast = when (action) {
            ACTION_LOG_SLEEP_LESS_THAN_6 -> "Recorded < 6 hrs • Take it extra gentle today 🐱"
            ACTION_LOG_SLEEP_7_8 -> "Recorded 7-8 hrs • Restorative sleep logged 🐱"
            ACTION_LOG_SLEEP_8_PLUS -> "Recorded 8+ hrs • Deeply rested & replenished 🐱"
            else -> "Sleep logged"
        }

        // Dismiss the notification
        NotificationManagerCompat.from(context).cancel(NOTIFICATION_ID_SLEEP)

        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val today = LocalDate.now()
                val existing = dailyLogDao.getDailyLogForDate(today)
                if (existing != null) {
                    dailyLogDao.update(
                        existing.copy(
                            sleepHours = hours,
                            sleepQuality = qualityLabel,
                            updatedAt = System.currentTimeMillis()
                        )
                    )
                } else {
                    dailyLogDao.insert(
                        DailyLogEntity(
                            id = UUID.randomUUID().toString(),
                            date = today,
                            sleepHours = hours,
                            sleepQuality = qualityLabel,
                            createdAt = System.currentTimeMillis(),
                            updatedAt = System.currentTimeMillis()
                        )
                    )
                }
            } finally {
                pendingResult.finish()
            }
        }

        Toast.makeText(context, friendlyToast, Toast.LENGTH_SHORT).show()
    }

    companion object {
        const val NOTIFICATION_ID_SLEEP = 9001
        const val CHANNEL_ID_SLEEP = "channel_sleep_sanctuary"

        const val ACTION_LOG_SLEEP_LESS_THAN_6 = "com.aroa.app.ACTION_LOG_SLEEP_LESS_THAN_6"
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

    fun buildSleepNotification(context: Context): NotificationCompat.Builder {
        createNotificationChannel(context)

        val contentIntent = PendingIntent.getActivity(
            context,
            0,
            Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        fun createAction(action: String, title: String, requestCode: Int): NotificationCompat.Action {
            val intent = Intent(context, SleepActionReceiver::class.java).apply {
                this.action = action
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
            .setContentTitle("Good morning ☀️ How did you rest?")
            .setContentText("Tap your sleep hours below with one touch:")
            .setStyle(
                NotificationCompat.BigTextStyle()
                    .bigText("Good morning! Log your rest in one tap to tailor your daily cycle energy:")
            )
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(contentIntent)
            .addAction(createAction(SleepActionReceiver.ACTION_LOG_SLEEP_LESS_THAN_6, "< 6 hrs", 101))
            .addAction(createAction(SleepActionReceiver.ACTION_LOG_SLEEP_7_8, "7 – 8 hrs", 102))
            .addAction(createAction(SleepActionReceiver.ACTION_LOG_SLEEP_8_PLUS, "8+ hrs", 103))
    }
}

