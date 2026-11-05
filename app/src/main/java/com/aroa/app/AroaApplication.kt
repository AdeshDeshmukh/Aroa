package com.aroa.app

import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import android.os.Build
import com.aroa.app.di.appModules
import net.sqlcipher.database.SQLiteDatabase
import org.koin.android.ext.koin.androidContext
import org.koin.android.ext.koin.androidLogger
import org.koin.core.context.startKoin
import org.koin.core.logger.Level

class AroaApplication : Application() {

    override fun onCreate() {
        super.onCreate()

        // 1. Initialize SQLCipher native encryption binaries
        SQLiteDatabase.loadLibs(this)

        // 2. Initialize Koin Multiplatform Dependency Injection
        startKoin {
            androidLogger(Level.ERROR)
            androidContext(this@AroaApplication)
            modules(appModules)
        }

        // 3. Set up notification channels for local reminders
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

            val pillChannel = NotificationChannel(
                CHANNEL_PILL_REMINDERS,
                getString(R.string.notification_channel_pill),
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Daily contraceptive pill and medication reminders"
                enableLights(true)
            }

            val wellnessChannel = NotificationChannel(
                CHANNEL_WELLNESS_REMINDERS,
                getString(R.string.notification_channel_wellness),
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = "Daily reminders for phase transition, sleep sanctuary, nutrition plate, and care tips"
            }

            notificationManager?.createNotificationChannels(listOf(periodChannel, symptomsChannel, pillChannel, wellnessChannel))
        }
    }

    companion object {
        const val CHANNEL_PERIOD_REMINDERS = "aroa_period_reminders"
        const val CHANNEL_SYMPTOM_REMINDERS = "aroa_symptom_reminders"
        const val CHANNEL_PILL_REMINDERS = "aroa_pill_reminders"
        const val CHANNEL_WELLNESS_REMINDERS = "aroa_wellness_reminders"
    }
}
