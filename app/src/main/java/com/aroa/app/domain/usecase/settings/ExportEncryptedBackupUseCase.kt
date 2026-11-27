package com.aroa.app.domain.usecase.settings

import androidx.room.withTransaction
import com.aroa.app.data.local.db.AroaDatabase
import java.time.Instant
import org.json.JSONArray
import org.json.JSONObject

class ExportEncryptedBackupUseCase(private val database: AroaDatabase) {
    suspend operator fun invoke(encryptedBackup: Boolean = false): String {
        val snapshot = database.withTransaction {
            BackupSnapshot(
                version = if (encryptedBackup) 2 else 1,
                profile = database.userProfileDao().getUserProfileOnce(),
                cycles = database.cycleDao().getAllCyclesOnce(),
                periodDays = database.periodDayDao().getAllPeriodDaysOnce(),
                dailyLogs = database.dailyLogDao().getAllDailyLogsOnce(),
                symptoms = database.symptomEntryDao().getAllEntriesOnce(),
                reminders = database.reminderDao().getAllRemindersOnce()
            )
        }
        return serializeBackupSnapshot(snapshot)
    }
}

internal fun serializeBackupSnapshot(snapshot: BackupSnapshot): String = JSONObject().apply {
    put("app", "Aroa")
    put("version", snapshot.version)
    put("exportedAt", Instant.now().toString())
    put("profile", snapshot.profile?.let { profile ->
        JSONObject().apply {
            put("id", profile.id)
            put("averageCycleLength", profile.averageCycleLength)
            put("averagePeriodDuration", profile.averagePeriodDuration)
            if (snapshot.version == 1) {
                put("createdAt", profile.createdAt.toString())
            } else {
                put("birthYear", profile.birthYear ?: JSONObject.NULL)
                put("onboardingGoal", profile.onboardingGoal.name)
                put("createdAt", profile.createdAt)
                put("updatedAt", profile.updatedAt)
            }
        }
    } ?: JSONObject.NULL)
    put("cycles", JSONArray(snapshot.cycles.map { cycle ->
        JSONObject().apply {
            put("id", cycle.id)
            put("startDate", cycle.startDate.toString())
            put("endDate", cycle.endDate?.toString() ?: JSONObject.NULL)
            put("cycleLength", cycle.cycleLength ?: JSONObject.NULL)
            put("periodDuration", cycle.periodDuration ?: JSONObject.NULL)
            put("isExcludedFromCalculations", cycle.isExcludedFromCalculations)
            put("notes", cycle.notes ?: JSONObject.NULL)
            if (snapshot.version == 2) {
                put("periodEndDate", cycle.periodEndDate?.toString() ?: JSONObject.NULL)
                put("createdAt", cycle.createdAt)
                put("updatedAt", cycle.updatedAt)
            }
        }
    }))
    put("periodDays", JSONArray(snapshot.periodDays.map { day ->
        JSONObject().apply {
            put("id", day.id)
            put("cycleId", day.cycleId)
            put("date", day.date.toString())
            put("flowIntensity", day.flowIntensity.name)
            if (snapshot.version == 2) {
                put("createdAt", day.createdAt)
                put("updatedAt", day.updatedAt)
            }
        }
    }))
    put("dailyLogs", JSONArray(snapshot.dailyLogs.map { log ->
        JSONObject().apply {
            put("id", log.id)
            put("date", log.date.toString())
            put("notes", log.notes ?: JSONObject.NULL)
            put("basalBodyTemperature", log.basalBodyTemperature?.toDouble() ?: JSONObject.NULL)
            put("weight", log.weight?.toDouble() ?: JSONObject.NULL)
            put("sleepHours", log.sleepHours?.toDouble() ?: JSONObject.NULL)
            put("waterIntakeMl", log.waterIntakeMl ?: JSONObject.NULL)
            if (snapshot.version == 2) {
                put("sleepQuality", log.sleepQuality ?: JSONObject.NULL)
                put("createdAt", log.createdAt)
                put("updatedAt", log.updatedAt)
            }
        }
    }))
    put("symptoms", JSONArray(snapshot.symptoms.map { entry ->
        JSONObject().apply {
            put("id", entry.id)
            put("dailyLogId", entry.dailyLogId)
            put("symptomOptionId", entry.symptomOptionId)
            put("intensity", entry.intensity ?: JSONObject.NULL)
            if (snapshot.version == 2) put("createdAt", entry.createdAt)
        }
    }))
    put("reminders", JSONArray(snapshot.reminders.map { reminder ->
        JSONObject().apply {
            put("id", reminder.id)
            put("type", reminder.type.name)
            put("isEnabled", reminder.isEnabled)
            put("time", reminder.timeOfDay.toString())
            put("daysBefore", reminder.daysBefore)
            if (snapshot.version == 2) {
                put("customTitle", reminder.customTitle ?: JSONObject.NULL)
                put("isDiscreet", reminder.isDiscreet)
                put("createdAt", reminder.createdAt)
                put("updatedAt", reminder.updatedAt)
            }
        }
    }))
}.toString(2)
