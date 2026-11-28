package com.aroa.app.domain.usecase.settings

import androidx.room.withTransaction
import com.aroa.app.data.export.UnsupportedBackupException
import com.aroa.app.data.local.db.AroaDatabase
import com.aroa.app.data.local.db.entity.CycleEntity
import com.aroa.app.data.local.db.entity.DailyLogEntity
import com.aroa.app.data.local.db.entity.PeriodDayEntity
import com.aroa.app.data.local.db.entity.ReminderEntity
import com.aroa.app.data.local.db.entity.SymptomEntryEntity
import com.aroa.app.data.local.db.entity.UserProfileEntity
import com.aroa.app.domain.model.enums.FlowIntensity
import com.aroa.app.domain.model.enums.GoalType
import com.aroa.app.domain.model.enums.ReminderType
import com.aroa.app.notification.ReminderScheduler
import com.aroa.app.notification.reminderPrivacyMutex
import java.time.LocalDate
import java.time.LocalTime
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.sync.withLock
import org.json.JSONObject
import org.json.JSONTokener

data class RestoreResult(
    val cyclesRestored: Int,
    val periodDaysRestored: Int,
    val dailyLogsRestored: Int,
    val symptomsRestored: Int,
    val remindersRestored: Int,
    val profileRestored: Boolean,
    val remindersNeedAttention: Boolean = false
)

internal class BackupConflictException : IllegalStateException()

class ImportEncryptedBackupUseCase(
    private val database: AroaDatabase,
    private val reminderScheduler: ReminderScheduler
) {
    suspend operator fun invoke(jsonContent: String): RestoreResult {
        val snapshot = parseBackupSnapshot(jsonContent)
        return reminderPrivacyMutex.withLock {
            val result = database.withTransaction { restore(snapshot) }
            try {
                snapshot.reminders.filterNot(ReminderEntity::isEnabled).forEach { reminder ->
                    reminderScheduler.cancelReminder(reminder.type)
                }
                reminderScheduler.rescheduleAllActive()
                result
            } catch (error: CancellationException) {
                throw error
            } catch (_: Exception) {
                // Health records committed successfully even if Android could not reschedule alarms.
                result.copy(remindersNeedAttention = true)
            }
        }
    }

    private suspend fun restore(snapshot: BackupSnapshot): RestoreResult {
        database.seedDefaults()
        val profileDao = database.userProfileDao()
        val cycleDao = database.cycleDao()
        val periodDayDao = database.periodDayDao()
        val dailyLogDao = database.dailyLogDao()
        val symptomDao = database.symptomEntryDao()
        val reminderDao = database.reminderDao()
        val legacy = snapshot.version == 1

        val storedProfile = profileDao.getUserProfileOnce()
        snapshot.profile?.let { incoming ->
            if (storedProfile == null) profileDao.insertOrUpdate(incoming)
            else if (!storedProfile.matches(incoming, legacy)) throw BackupConflictException()
        }

        insertMissing(
            snapshot.cycles, cycleDao.getAllCyclesOnce(), CycleEntity::id, CycleEntity::startDate,
            { stored, incoming -> stored.matches(incoming, legacy) }, cycleDao::insertNew
        )
        insertMissing(
            snapshot.periodDays, periodDayDao.getAllPeriodDaysOnce(), PeriodDayEntity::id,
            { it.cycleId to it.date }, { stored, incoming -> stored.matches(incoming, legacy) }, periodDayDao::insertNew
        )
        insertMissing(
            snapshot.dailyLogs, dailyLogDao.getAllDailyLogsOnce(), DailyLogEntity::id, DailyLogEntity::date,
            { stored, incoming -> stored.matches(incoming, legacy) }, dailyLogDao::insertNew
        )
        insertMissing(
            snapshot.symptoms, symptomDao.getAllEntriesOnce(), SymptomEntryEntity::id,
            { it.dailyLogId to it.symptomOptionId }, { stored, incoming -> stored.matches(incoming, legacy) }, symptomDao::insertNew
        )

        val storedReminders = reminderDao.getAllRemindersOnce().associateBy(ReminderEntity::type)
        val defaultReminders = AroaDatabase.DEFAULT_REMINDERS.associateBy(ReminderEntity::type)
        for (incoming in snapshot.reminders) {
            val stored = storedReminders[incoming.type]
            if (stored == null) {
                reminderDao.insertNew(incoming)
            } else {
                val reminder = incoming.copy(
                    id = stored.id,
                    isDiscreet = if (legacy) stored.isDiscreet else incoming.isDiscreet,
                    customTitle = if (legacy) stored.customTitle else incoming.customTitle
                )
                if (!stored.sameSettingsAs(reminder)) {
                    val default = defaultReminders[incoming.type]
                    val oldSleepDefault = default?.takeIf { it.type == ReminderType.SLEEP_PHASE_REMINDER }
                        ?.copy(timeOfDay = LocalTime.of(21, 30))
                    if (default?.let(stored::sameSettingsAs) != true &&
                        oldSleepDefault?.let(stored::sameSettingsAs) != true
                    ) throw BackupConflictException()
                    reminderDao.update(reminder)
                }
            }
        }

        return RestoreResult(
            cyclesRestored = snapshot.cycles.size,
            periodDaysRestored = snapshot.periodDays.size,
            dailyLogsRestored = snapshot.dailyLogs.size,
            symptomsRestored = snapshot.symptoms.size,
            remindersRestored = snapshot.reminders.size,
            profileRestored = snapshot.profile != null
        )
    }

    private suspend fun <T, Key> insertMissing(
        incoming: List<T>,
        stored: List<T>,
        id: (T) -> String,
        key: (T) -> Key,
        matches: (T, T) -> Boolean,
        insert: suspend (T) -> Unit
    ) {
        val byId = stored.associateBy(id).toMutableMap()
        val byKey = stored.associateBy(key).toMutableMap()
        for (item in incoming) {
            val existing = byId[id(item)] ?: byKey[key(item)]
            if (existing == null) {
                insert(item)
                byId[id(item)] = item
                byKey[key(item)] = item
            } else if (!matches(existing, item)) {
                throw BackupConflictException()
            }
        }
    }
}

private fun UserProfileEntity.matches(incoming: UserProfileEntity, legacy: Boolean): Boolean =
    if (legacy) copy(birthYear = null, onboardingGoal = GoalType.TRACK_CYCLE, updatedAt = incoming.updatedAt) == incoming
    else this == incoming

private fun CycleEntity.matches(incoming: CycleEntity, legacy: Boolean): Boolean =
    if (legacy) copy(periodEndDate = null, createdAt = incoming.createdAt, updatedAt = incoming.updatedAt) == incoming
    else this == incoming

private fun DailyLogEntity.matches(incoming: DailyLogEntity, legacy: Boolean): Boolean =
    if (legacy) copy(sleepQuality = null, createdAt = incoming.createdAt, updatedAt = incoming.updatedAt) == incoming
    else this == incoming

private fun PeriodDayEntity.matches(incoming: PeriodDayEntity, legacy: Boolean): Boolean =
    if (legacy) copy(createdAt = incoming.createdAt, updatedAt = incoming.updatedAt) == incoming else this == incoming

private fun SymptomEntryEntity.matches(incoming: SymptomEntryEntity, legacy: Boolean): Boolean =
    if (legacy) copy(createdAt = incoming.createdAt) == incoming else this == incoming

private fun ReminderEntity.sameSettingsAs(other: ReminderEntity): Boolean =
    copy(id = other.id, createdAt = other.createdAt, updatedAt = other.updatedAt) == other

internal data class BackupSnapshot(
    val version: Int,
    val profile: UserProfileEntity?,
    val cycles: List<CycleEntity>,
    val periodDays: List<PeriodDayEntity>,
    val dailyLogs: List<DailyLogEntity>,
    val symptoms: List<SymptomEntryEntity>,
    val reminders: List<ReminderEntity>
)

internal fun parseBackupSnapshot(jsonContent: String): BackupSnapshot {
    val root = try {
        val json = jsonContent.removePrefix("\uFEFF")
        checkBackupNesting(json)
        val tokens = JSONTokener(json)
        val value = tokens.nextValue() as? JSONObject ?: throw UnsupportedBackupException()
        check(tokens.nextClean() == '\u0000')
        value
    } catch (_: Exception) {
        throw UnsupportedBackupException()
    }
    val version = (root.opt("version") as? Number)?.toDouble()
    if (root.opt("app") != "Aroa" || (version != 1.0 && version != 2.0)) {
        throw UnsupportedBackupException()
    }

    return try {
        val collections = listOf("cycles", "periodDays", "dailyLogs", "symptoms", "reminders")
        if (version == 2.0) {
            check(root.has("profile") && collections.all { root.optJSONArray(it) != null })
        } else {
            check(root.has("profile") || collections.any { root.has(it) })
        }
        val timestamp = System.currentTimeMillis()
        val profile = root.optJSONObject("profile")?.run {
            UserProfileEntity(
                id = id(),
                birthYear = optionalInt("birthYear"),
                onboardingGoal = optionalString("onboardingGoal")?.let(GoalType::valueOf) ?: GoalType.TRACK_CYCLE,
                averageCycleLength = getInt("averageCycleLength").also { check(it in 1..366) },
                averagePeriodDuration = getInt("averagePeriodDuration").also { check(it in 1..366) },
                createdAt = optionalLong("createdAt") ?: timestamp,
                updatedAt = optionalLong("updatedAt") ?: timestamp
            )
        }
        check(root.isNull("profile") || profile != null)
        BackupSnapshot(
            version = root.getInt("version"),
            profile = profile,
            cycles = root.items("cycles") {
                CycleEntity(
                    id = id(),
                    startDate = date("startDate"),
                    endDate = optionalString("endDate")?.let(::parseBackupDate),
                    cycleLength = optionalInt("cycleLength"),
                    periodEndDate = optionalString("periodEndDate")?.let(::parseBackupDate),
                    periodDuration = optionalInt("periodDuration"),
                    isExcludedFromCalculations = optBoolean("isExcludedFromCalculations", false),
                    notes = optionalString("notes"),
                    createdAt = optionalLong("createdAt") ?: timestamp,
                    updatedAt = optionalLong("updatedAt") ?: timestamp
                )
            },
            periodDays = root.items("periodDays") {
                PeriodDayEntity(
                    id = id(),
                    cycleId = getString("cycleId"),
                    date = date("date"),
                    flowIntensity = FlowIntensity.valueOf(getString("flowIntensity")),
                    createdAt = optionalLong("createdAt") ?: timestamp,
                    updatedAt = optionalLong("updatedAt") ?: timestamp
                )
            },
            dailyLogs = root.items("dailyLogs") {
                DailyLogEntity(
                    id = id(),
                    date = date("date"),
                    notes = optionalString("notes"),
                    basalBodyTemperature = optionalFloat("basalBodyTemperature"),
                    weight = optionalFloat("weight"),
                    sleepHours = optionalFloat("sleepHours"),
                    sleepQuality = optionalString("sleepQuality"),
                    waterIntakeMl = optionalInt("waterIntakeMl"),
                    createdAt = optionalLong("createdAt") ?: timestamp,
                    updatedAt = optionalLong("updatedAt") ?: timestamp
                )
            },
            symptoms = root.items("symptoms") {
                SymptomEntryEntity(
                    id = id(),
                    dailyLogId = getString("dailyLogId"),
                    symptomOptionId = getString("symptomOptionId"),
                    intensity = optionalInt("intensity"),
                    createdAt = optionalLong("createdAt") ?: timestamp
                )
            },
            reminders = root.items("reminders") {
                ReminderEntity(
                    id = id(),
                    type = ReminderType.valueOf(getString("type")),
                    isEnabled = getBoolean("isEnabled"),
                    timeOfDay = LocalTime.parse(getString("time")),
                    daysBefore = optionalInt("daysBefore"),
                    customTitle = optionalString("customTitle"),
                    isDiscreet = optBoolean("isDiscreet", true),
                    createdAt = optionalLong("createdAt") ?: timestamp,
                    updatedAt = optionalLong("updatedAt") ?: timestamp
                )
            }
        ).also { snapshot ->
            check(snapshot.reminders.map(ReminderEntity::type).distinct().size == snapshot.reminders.size)
        }
    } catch (_: Exception) {
        throw UnsupportedBackupException()
    }
}

private fun JSONObject.id(): String = getString("id").also { check(it.isNotBlank()) }

private fun checkBackupNesting(json: String) {
    var depth = 0
    var quote: Char? = null
    var escaped = false
    for (char in json) {
        if (quote != null) {
            if (!escaped && char == quote) quote = null
            escaped = !escaped && char == '\\'
        } else {
            when (char) {
                '"', '\'' -> quote = char
                '{', '[' -> check(++depth <= 16)
                '}', ']' -> check(--depth >= 0)
                '\u0000' -> throw UnsupportedBackupException()
            }
        }
    }
    check(depth == 0 && quote == null)
}

private fun JSONObject.date(name: String): LocalDate = parseBackupDate(getString(name))

private fun parseBackupDate(value: String): LocalDate =
    LocalDate.parse(value).also { check(it.year in 1900..2200) }

private fun JSONObject.optionalString(name: String): String? = if (isNull(name)) null else getString(name)
private fun JSONObject.optionalInt(name: String): Int? = if (isNull(name)) null else getInt(name)
private fun JSONObject.optionalLong(name: String): Long? = if (isNull(name)) null else getLong(name)
private fun JSONObject.optionalFloat(name: String): Float? =
    if (isNull(name)) null else getDouble(name).toFloat().also { check(it.isFinite()) }

private fun <T> JSONObject.items(name: String, item: JSONObject.() -> T): List<T> {
    if (isNull(name)) return emptyList()
    val array = getJSONArray(name)
    return List(array.length()) { index -> array.getJSONObject(index).item() }
}
