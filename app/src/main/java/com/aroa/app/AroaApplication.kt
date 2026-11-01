package com.aroa.app

import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import android.os.Build
import dagger.hilt.android.HiltAndroidApp
import net.zetetic.database.sqlcipher.SQLiteDatabase

@HiltAndroidApp
class AroaApplication : Application() {

    override fun onCreate() {
        super.onCreate()

        // 1. Initialize SQLCipher native encryption binaries
        SQLiteDatabase.loadLibs(this)

        // 2. Set up notification channels for local reminders
        setupNotificationChannels()
    }

    private fun setupNotificationChannels() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val notificationManager = getSystemService(NotificationManager::class.java)

            val periodChannel = NotificationChannel(
                CHANNEL_PERIOD_REMINDERS,
                getString(R.string.notification_channel_period),
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Reminders for upcoming or late periods"
                enableLights(true)
            }

            val symptomsChannel = NotificationChannel(
                CHANNEL_SYMPTOM_REMINDERS,
                getString(R.string.notification_channel_symptoms),
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = "Daily reminder to log physical and emotional symptoms"
            }

            notificationManager?.createNotificationChannels(listOf(periodChannel, symptomsChannel))
        }
    }

    companion object {
        const val CHANNEL_PERIOD_REMINDERS = "aroa_period_reminders"
        const val CHANNEL_SYMPTOM_REMINDERS = "aroa_symptom_reminders"
    }
}
