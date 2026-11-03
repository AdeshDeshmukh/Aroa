package com.aroa.app.domain.usecase.settings

import com.aroa.app.data.local.db.dao.CycleDao
import com.aroa.app.data.local.db.dao.DailyLogDao
import com.aroa.app.data.local.db.dao.PeriodDayDao
import com.aroa.app.data.local.db.dao.ReminderDao
import com.aroa.app.data.local.db.dao.SymptomEntryDao
import com.aroa.app.data.local.db.dao.UserProfileDao
import com.aroa.app.data.local.db.entity.CycleEntity
import com.aroa.app.data.local.db.entity.DailyLogEntity
import com.aroa.app.data.local.db.entity.PeriodDayEntity
import com.aroa.app.data.local.db.entity.ReminderEntity
import com.aroa.app.data.local.db.entity.SymptomEntryEntity
import com.aroa.app.data.local.db.entity.UserProfileEntity
import com.aroa.app.domain.model.enums.FlowIntensity
import com.aroa.app.domain.model.enums.ReminderType
import com.aroa.app.notification.ReminderScheduler
import org.json.JSONObject
import java.time.LocalDate
import java.time.LocalTime
import java.util.UUID

data class RestoreResult(
    val cyclesRestored: Int,
    val periodDaysRestored: Int,
    val dailyLogsRestored: Int,
    val symptomsRestored: Int,
    val remindersRestored: Int,
    val profileRestored: Boolean
)

class ImportEncryptedBackupUseCase(
    private val userProfileDao: UserProfileDao,
    private val cycleDao: CycleDao,
    private val periodDayDao: PeriodDayDao,
    private val dailyLogDao: DailyLogDao,
    private val symptomEntryDao: SymptomEntryDao,
    private val reminderDao: ReminderDao,
    private val reminderScheduler: ReminderScheduler? = null
) {

    suspend operator fun invoke(jsonContent: String): RestoreResult {
        if (jsonContent.isBlank()) {
            throw IllegalArgumentException("Backup payload is empty.")
        }

        val root = try {
            JSONObject(jsonContent)
        } catch (e: Exception) {
            throw IllegalArgumentException("Malformed backup data: Not valid JSON.", e)
        }

        val appTag = root.optString("app")
        if (!appTag.equals("Aroa", ignoreCase = true)) {
            throw IllegalArgumentException("Invalid backup file: Payload does not originate from Aroa.")
        }

        val version = root.optInt("version", 1)
        if (version < 1) {
            throw IllegalArgumentException("Unsupported backup version: $version")
        }

        // 1. Restore Profile
        var profileRestored = false
        if (root.has("profile") && !root.isNull("profile")) {
            val pJson = root.getJSONObject("profile")
            val id = pJson.optString("id", "user_profile_default")
            val avgCycle = pJson.optInt("averageCycleLength", 28)
            val avgPeriod = pJson.optInt("averagePeriodDuration", 5)
            val createdAtStr = pJson.optString("createdAt")
            val createdAt = createdAtStr.toLongOrNull() ?: System.currentTimeMillis()

            userProfileDao.insertOrUpdate(
                UserProfileEntity(
                    id = id,
                    averageCycleLength = avgCycle,
                    averagePeriodDuration = avgPeriod,
                    createdAt = createdAt
                )
            )
            profileRestored = true
        }

        // 2. Restore Cycles (must precede period days due to foreign keys)
        var cyclesCount = 0
        if (root.has("cycles") && !root.isNull("cycles")) {
            val cyclesArr = root.getJSONArray("cycles")
            for (i in 0 until cyclesArr.length()) {
                val cJson = cyclesArr.getJSONObject(i)
                val id = cJson.optString("id", UUID.randomUUID().toString())
                val startDate = LocalDate.parse(cJson.getString("startDate"))
                val endDate = if (!cJson.isNull("endDate")) {
                    LocalDate.parse(cJson.getString("endDate"))
                } else null
                val cycleLength = if (!cJson.isNull("cycleLength")) cJson.getInt("cycleLength") else null
                val periodDuration = if (!cJson.isNull("periodDuration")) cJson.getInt("periodDuration") else null
                val isExcluded = cJson.optBoolean("isExcludedFromCalculations", false)
                val notes = if (!cJson.isNull("notes")) cJson.getString("notes") else null

                cycleDao.insert(
                    CycleEntity(
                        id = id,
                        startDate = startDate,
                        endDate = endDate,
                        cycleLength = cycleLength,
                        periodDuration = periodDuration,
                        isExcludedFromCalculations = isExcluded,
                        notes = notes
                    )
                )
                cyclesCount++
            }
        }

        // 3. Restore Period Days
        var periodDaysCount = 0
        if (root.has("periodDays") && !root.isNull("periodDays")) {
            val pDaysArr = root.getJSONArray("periodDays")
            for (i in 0 until pDaysArr.length()) {
                val pdJson = pDaysArr.getJSONObject(i)
                val id = pdJson.optString("id", UUID.randomUUID().toString())
                val cycleId = pdJson.getString("cycleId")
                val date = LocalDate.parse(pdJson.getString("date"))
                val flowIntensityStr = pdJson.optString("flowIntensity", FlowIntensity.MEDIUM.name)
                val flowIntensity = try {
                    FlowIntensity.valueOf(flowIntensityStr.uppercase())
                } catch (e: Exception) {
                    FlowIntensity.MEDIUM
                }

                periodDayDao.insertOrUpdate(
                    PeriodDayEntity(
                        id = id,
                        cycleId = cycleId,
                        date = date,
                        flowIntensity = flowIntensity
                    )
                )
                periodDaysCount++
            }
        }

        // 4. Restore Daily Logs (must precede symptom entries due to foreign keys)
        var dailyLogsCount = 0
        if (root.has("dailyLogs") && !root.isNull("dailyLogs")) {
            val dLogsArr = root.getJSONArray("dailyLogs")
            for (i in 0 until dLogsArr.length()) {
                val dlJson = dLogsArr.getJSONObject(i)
                val id = dlJson.optString("id", UUID.randomUUID().toString())
                val date = LocalDate.parse(dlJson.getString("date"))
                val notes = if (!dlJson.isNull("notes")) dlJson.getString("notes") else null
                val bbt = if (!dlJson.isNull("basalBodyTemperature")) {
                    dlJson.getDouble("basalBodyTemperature").toFloat()
                } else null
                val weight = if (!dlJson.isNull("weight")) {
                    dlJson.getDouble("weight").toFloat()
                } else null
                val sleepHours = if (!dlJson.isNull("sleepHours")) {
                    dlJson.getDouble("sleepHours").toFloat()
                } else null
                val waterIntake = if (!dlJson.isNull("waterIntakeMl")) {
                    dlJson.getInt("waterIntakeMl")
                } else null

                dailyLogDao.insert(
                    DailyLogEntity(
                        id = id,
                        date = date,
                        notes = notes,
                        basalBodyTemperature = bbt,
                        weight = weight,
                        sleepHours = sleepHours,
                        waterIntakeMl = waterIntake
                    )
                )
                dailyLogsCount++
            }
        }

        // 5. Restore Symptom Entries
        var symptomsCount = 0
        if (root.has("symptoms") && !root.isNull("symptoms")) {
            val symArr = root.getJSONArray("symptoms")
            for (i in 0 until symArr.length()) {
                val sJson = symArr.getJSONObject(i)
                val id = sJson.optString("id", UUID.randomUUID().toString())
                val dailyLogId = sJson.getString("dailyLogId")
                val symptomOptionId = sJson.getString("symptomOptionId")
                val intensity = if (!sJson.isNull("intensity")) sJson.getInt("intensity") else null

                try {
                    symptomEntryDao.insert(
                        SymptomEntryEntity(
                            id = id,
                            dailyLogId = dailyLogId,
                            symptomOptionId = symptomOptionId,
                            intensity = intensity
                        )
                    )
                    symptomsCount++
                } catch (_: Exception) {
                    // Safe guard against foreign key mismatches with deprecated options
                }
            }
        }

        // 6. Restore Reminders
        var remindersCount = 0
        if (root.has("reminders") && !root.isNull("reminders")) {
            val remArr = root.getJSONArray("reminders")
            for (i in 0 until remArr.length()) {
                val rJson = remArr.getJSONObject(i)
                val id = rJson.optString("id", UUID.randomUUID().toString())
                val typeStr = rJson.optString("type")
                val type = try {
                    ReminderType.valueOf(typeStr)
                } catch (e: Exception) {
                    continue
                }
                val isEnabled = rJson.optBoolean("isEnabled", false)
                val timeStr = rJson.optString("time", "09:00")
                val time = try {
                    LocalTime.parse(timeStr)
                } catch (e: Exception) {
                    LocalTime.of(9, 0)
                }
                val daysBefore = if (!rJson.isNull("daysBefore")) rJson.getInt("daysBefore") else null

                reminderDao.insert(
                    ReminderEntity(
                        id = id,
                        type = type,
                        isEnabled = isEnabled,
                        timeOfDay = time,
                        daysBefore = daysBefore
                    )
                )
                remindersCount++
            }
        }

        // 7. Refresh background reminders and recalculate cycle projections
        reminderScheduler?.rescheduleAllActive()
        reminderScheduler?.refreshCyclePredictions()

        return RestoreResult(
            cyclesRestored = cyclesCount,
            periodDaysRestored = periodDaysCount,
            dailyLogsRestored = dailyLogsCount,
            symptomsRestored = symptomsCount,
            remindersRestored = remindersCount,
            profileRestored = profileRestored
        )
    }
}
