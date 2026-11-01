package com.aroa.app.domain.usecase.settings

import com.aroa.app.data.local.db.dao.CycleDao
import com.aroa.app.data.local.db.dao.DailyLogDao
import com.aroa.app.data.local.db.dao.PeriodDayDao
import com.aroa.app.data.local.db.dao.ReminderDao
import com.aroa.app.data.local.db.dao.SymptomEntryDao
import com.aroa.app.data.local.db.dao.UserProfileDao
import org.json.JSONArray
import org.json.JSONObject
import java.time.Instant

class ExportEncryptedBackupUseCase(
    private val userProfileDao: UserProfileDao,
    private val cycleDao: CycleDao,
    private val periodDayDao: PeriodDayDao,
    private val dailyLogDao: DailyLogDao,
    private val symptomEntryDao: SymptomEntryDao,
    private val reminderDao: ReminderDao
) {
    suspend operator fun invoke(): String {
        val root = JSONObject()
        root.put("version", 1)
        root.put("appName", "Aroa")
        root.put("exportedAt", Instant.now().toString())

        // 1. Profile
        val profile = userProfileDao.getUserProfileOnce()
        if (profile != null) {
            val pJson = JSONObject().apply {
                put("id", profile.id)
                put("averageCycleLengthDays", profile.averageCycleLengthDays)
                put("averagePeriodDurationDays", profile.averagePeriodDurationDays)
                put("createdAt", profile.createdAt.toString())
            }
            root.put("profile", pJson)
        } else {
            root.put("profile", JSONObject.NULL)
        }

        // 2. Cycles
        val cycles = cycleDao.getAllCyclesOnce()
        val cyclesArr = JSONArray()
        for (c in cycles) {
            val cJson = JSONObject().apply {
                put("id", c.id)
                put("startDate", c.startDate.toString())
                put("endDate", c.endDate?.toString() ?: JSONObject.NULL)
                put("cycleLengthDays", c.cycleLengthDays ?: JSONObject.NULL)
                put("periodDurationDays", c.periodDurationDays ?: JSONObject.NULL)
                put("isExcluded", c.isExcluded)
                put("notes", c.notes ?: JSONObject.NULL)
            }
            cyclesArr.put(cJson)
        }
        root.put("cycles", cyclesArr)

        // 3. Period Days
        val periodDays = periodDayDao.getAllPeriodDaysOnce()
        val pDaysArr = JSONArray()
        for (pd in periodDays) {
            val pdJson = JSONObject().apply {
                put("id", pd.id)
                put("cycleId", pd.cycleId)
                put("date", pd.date.toString())
                put("flowIntensity", pd.flowIntensity.name)
            }
            pDaysArr.put(pdJson)
        }
        root.put("periodDays", pDaysArr)

        // 4. Daily Logs
        val dailyLogs = dailyLogDao.getAllDailyLogsOnce()
        val dLogsArr = JSONArray()
        for (dl in dailyLogs) {
            val dlJson = JSONObject().apply {
                put("id", dl.id)
                put("date", dl.date.toString())
                put("notes", dl.notes ?: JSONObject.NULL)
                put("basalBodyTemperature", dl.basalBodyTemperature?.toDouble() ?: JSONObject.NULL)
                put("weight", dl.weight?.toDouble() ?: JSONObject.NULL)
                put("sleepHours", dl.sleepHours?.toDouble() ?: JSONObject.NULL)
                put("waterIntakeMl", dl.waterIntakeMl ?: JSONObject.NULL)
            }
            dLogsArr.put(dlJson)
        }
        root.put("dailyLogs", dLogsArr)

        // 5. Symptom Entries
        val symptoms = symptomEntryDao.getAllEntriesOnce()
        val symArr = JSONArray()
        for (s in symptoms) {
            val sJson = JSONObject().apply {
                put("id", s.id)
                put("dailyLogId", s.dailyLogId)
                put("symptomOptionId", s.symptomOptionId)
                put("severity", s.severity ?: JSONObject.NULL)
            }
            symArr.put(sJson)
        }
        root.put("symptoms", symArr)

        // 6. Reminders
        val reminders = reminderDao.getAllRemindersOnce()
        val remArr = JSONArray()
        for (r in reminders) {
            val rJson = JSONObject().apply {
                put("id", r.id)
                put("type", r.type.name)
                put("isEnabled", r.isEnabled)
                put("timeOfDay", r.timeOfDay.toString())
                put("daysBefore", r.daysBefore ?: JSONObject.NULL)
                put("isDiscreet", r.isDiscreet)
            }
            remArr.put(rJson)
        }
        root.put("reminders", remArr)

        return root.toString(2)
    }
}

