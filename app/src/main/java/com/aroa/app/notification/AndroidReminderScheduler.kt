package com.aroa.app.notification

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.AlarmManagerCompat
import com.aroa.app.data.local.datastore.UserPreferencesDataStore
import com.aroa.app.data.local.db.dao.CycleDao
import com.aroa.app.data.local.db.dao.ReminderDao
import com.aroa.app.data.mapper.toDomain
import com.aroa.app.domain.calculator.CycleCalculator
import com.aroa.app.domain.model.Reminder
import com.aroa.app.domain.model.enums.ReminderType
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.firstOrNull
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId

class AndroidReminderScheduler(
    private val context: Context,
    private val reminderDao: ReminderDao,
    private val cycleDao: CycleDao,
    private val userPreferencesDataStore: UserPreferencesDataStore
) : ReminderScheduler {

    companion object {
        const val ACTION_TRIGGER_REMINDER = "com.aroa.app.ACTION_TRIGGER_REMINDER"
        const val EXTRA_REMINDER_TYPE = "extra_reminder_type"

        fun getRequestCode(type: ReminderType): Int = when (type) {
            ReminderType.PERIOD_APPROACHING -> 1001
            ReminderType.PERIOD_LATE -> 1002
            ReminderType.LOG_SYMPTOMS -> 1003
            ReminderType.PILL_REMINDER -> 1004
            ReminderType.FERTILE_WINDOW -> 1005
            ReminderType.CUSTOM -> 1006
            ReminderType.PHASE_TRANSITION -> 1007
            ReminderType.SLEEP_PHASE_REMINDER -> 1008
            ReminderType.NUTRITION_PHASE_REMINDER -> 1009
            ReminderType.HYGIENE_PHASE_REMINDER -> 1010
        }
    }

    override suspend fun scheduleReminder(reminder: Reminder) {
        if (!reminder.isEnabled) {
            cancelReminder(reminder.type)
            return
        }

        val triggerAtMillis = calculateNextTriggerMillis(reminder) ?: return
        if (!userPreferencesDataStore.canReadTrackingData()) return

        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val intent = Intent(context, ReminderNotificationReceiver::class.java).apply {
            action = ACTION_TRIGGER_REMINDER
            putExtra(EXTRA_REMINDER_TYPE, reminder.type.name)
        }
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            getRequestCode(reminder.type),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                if (alarmManager.canScheduleExactAlarms()) {
                    AlarmManagerCompat.setExactAndAllowWhileIdle(
                        alarmManager,
                        AlarmManager.RTC_WAKEUP,
                        triggerAtMillis,
                        pendingIntent
                    )
                } else {
                    AlarmManagerCompat.setAndAllowWhileIdle(
                        alarmManager,
                        AlarmManager.RTC_WAKEUP,
                        triggerAtMillis,
                        pendingIntent
                    )
                }
            } else {
                AlarmManagerCompat.setExactAndAllowWhileIdle(
                    alarmManager,
                    AlarmManager.RTC_WAKEUP,
                    triggerAtMillis,
                    pendingIntent
                )
            }
        } catch (e: SecurityException) {
            // Fallback gracefully to inexact while idle
            AlarmManagerCompat.setAndAllowWhileIdle(
                alarmManager,
                AlarmManager.RTC_WAKEUP,
                triggerAtMillis,
                pendingIntent
            )
        }
    }

    override fun cancelReminder(type: ReminderType) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val intent = Intent(context, ReminderNotificationReceiver::class.java).apply {
            action = ACTION_TRIGGER_REMINDER
            putExtra(EXTRA_REMINDER_TYPE, type.name)
        }
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            getRequestCode(type),
            intent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        )
        if (pendingIntent != null) {
            alarmManager.cancel(pendingIntent)
            pendingIntent.cancel()
        }
    }

    override suspend fun rescheduleAllActive() {
        val enabledReminders = reminderDao.getAllRemindersOnce().filter { it.isEnabled }
        for (entity in enabledReminders) {
            scheduleReminder(
                Reminder(
                    id = entity.id,
                    type = entity.type,
                    isEnabled = entity.isEnabled,
                    timeOfDay = entity.timeOfDay,
                    daysBefore = entity.daysBefore,
                    customTitle = entity.customTitle,
                    isDiscreet = entity.isDiscreet
                )
            )
        }
    }

    override suspend fun refreshCyclePredictions() {
        val cycleReminders = listOf(
            ReminderType.PERIOD_APPROACHING,
            ReminderType.PERIOD_LATE,
            ReminderType.FERTILE_WINDOW
        )
        for (type in cycleReminders) {
            val entity = reminderDao.getReminderByTypeOnce(type)
            if (entity != null && entity.isEnabled) {
                scheduleReminder(
                    Reminder(
                        id = entity.id,
                        type = entity.type,
                        isEnabled = entity.isEnabled,
                        timeOfDay = entity.timeOfDay,
                        daysBefore = entity.daysBefore,
                        customTitle = entity.customTitle,
                        isDiscreet = entity.isDiscreet
                    )
                )
            }
        }
    }

    private suspend fun calculateNextTriggerMillis(reminder: Reminder): Long? {
        val now = LocalDateTime.now()

        return when (reminder.type) {
            ReminderType.PILL_REMINDER,
            ReminderType.LOG_SYMPTOMS,
            ReminderType.CUSTOM,
            ReminderType.PHASE_TRANSITION,
            ReminderType.SLEEP_PHASE_REMINDER,
            ReminderType.NUTRITION_PHASE_REMINDER,
            ReminderType.HYGIENE_PHASE_REMINDER -> {
                // Repeating daily schedule at configured timeOfDay
                var targetDateTime = now.toLocalDate().atTime(reminder.timeOfDay)
                if (!targetDateTime.isAfter(now)) {
                    targetDateTime = targetDateTime.plusDays(1)
                }
                targetDateTime.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
            }

            ReminderType.PERIOD_APPROACHING -> {
                val latestCycle = cycleDao.getCurrentCycle() ?: cycleDao.getAllCyclesOnce().maxByOrNull { it.startDate }
                    ?: return null
                val allCycles = cycleDao.getAllCyclesOnce().map { it.toDomain() }
                val lutealPhase = userPreferencesDataStore.lutealPhaseLength.first()

                val prediction = CycleCalculator.predictNextPeriod(
                    lastPeriodStart = latestCycle.startDate,
                    completedCycles = allCycles,
                    lutealPhaseLength = lutealPhase
                )

                val daysBefore = reminder.daysBefore ?: 2
                val alertDate = prediction.predictedStartDate.minusDays(daysBefore.toLong())

                var targetDateTime = alertDate.atTime(reminder.timeOfDay)
                if (!targetDateTime.isAfter(now)) {
                    // If alert date is today or already passed, but period has not arrived yet
                    val today = now.toLocalDate()
                    if (today.isBefore(prediction.predictedStartDate)) {
                        targetDateTime = today.atTime(reminder.timeOfDay)
                        if (!targetDateTime.isAfter(now)) {
                            targetDateTime = today.plusDays(1).atTime(reminder.timeOfDay)
                        }
                    } else {
                        // Already at or past predicted start date
                        return null
                    }
                }
                targetDateTime.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
            }

            ReminderType.PERIOD_LATE -> {
                val latestCycle = cycleDao.getCurrentCycle() ?: cycleDao.getAllCyclesOnce().maxByOrNull { it.startDate }
                    ?: return null
                val allCycles = cycleDao.getAllCyclesOnce().map { it.toDomain() }
                val lutealPhase = userPreferencesDataStore.lutealPhaseLength.first()

                val prediction = CycleCalculator.predictNextPeriod(
                    lastPeriodStart = latestCycle.startDate,
                    completedCycles = allCycles,
                    lutealPhaseLength = lutealPhase
                )

                val today = now.toLocalDate()
                val targetDateTime = if (today.isAfter(prediction.predictedStartDate)) {
                    // Already late! Alert today or tomorrow at configured reminder time
                    var dt = today.atTime(reminder.timeOfDay)
                    if (!dt.isAfter(now)) {
                        dt = today.plusDays(1).atTime(reminder.timeOfDay)
                    }
                    dt
                } else {
                    // Late reminder triggers 1 day after predicted start date
                    prediction.predictedStartDate.plusDays(1).atTime(reminder.timeOfDay)
                }

                if (!targetDateTime.isAfter(now)) return null
                targetDateTime.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
            }

            ReminderType.FERTILE_WINDOW -> {
                val latestCycle = cycleDao.getCurrentCycle() ?: cycleDao.getAllCyclesOnce().maxByOrNull { it.startDate }
                    ?: return null
                val allCycles = cycleDao.getAllCyclesOnce().map { it.toDomain() }
                val lutealPhase = userPreferencesDataStore.lutealPhaseLength.first()

                val prediction = CycleCalculator.predictNextPeriod(
                    lastPeriodStart = latestCycle.startDate,
                    completedCycles = allCycles,
                    lutealPhaseLength = lutealPhase
                )

                val targetDate = prediction.fertileWindowStart
                val targetDateTime = targetDate.atTime(reminder.timeOfDay)
                if (!targetDateTime.isAfter(now)) return null
                targetDateTime.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
            }
        }
    }
}

