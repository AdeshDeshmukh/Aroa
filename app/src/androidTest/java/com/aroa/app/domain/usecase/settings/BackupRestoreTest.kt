package com.aroa.app.domain.usecase.settings

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.aroa.app.data.export.LocalBackupArchive
import com.aroa.app.data.local.db.AroaDatabase
import com.aroa.app.data.local.db.encryption.DatabasePassphrase
import com.aroa.app.data.local.db.entity.CycleEntity
import com.aroa.app.data.local.db.entity.DailyLogEntity
import com.aroa.app.data.local.db.entity.PeriodDayEntity
import com.aroa.app.data.local.db.entity.SymptomEntryEntity
import com.aroa.app.data.local.db.entity.UserProfileEntity
import com.aroa.app.data.local.db.protectedDatabaseBuilder
import com.aroa.app.domain.model.Reminder
import com.aroa.app.domain.model.enums.FlowIntensity
import com.aroa.app.domain.model.enums.ReminderType
import com.aroa.app.notification.ReminderScheduler
import java.time.LocalDate
import java.time.LocalTime
import java.util.UUID
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class BackupRestoreTest {
    private val context = InstrumentationRegistry.getInstrumentation().targetContext
    private val baseName = "backup-test-${UUID.randomUUID()}"
    private val sourceName = "$baseName-source"
    private val targetName = "$baseName-target"
    private val date = LocalDate.of(2026, 1, 1)
    private val cycle = CycleEntity(id = "source-cycle", startDate = date, notes = "Synthetic")
    private val day = PeriodDayEntity("period-day", cycle.id, date, FlowIntensity.HEAVY)
    private val log = DailyLogEntity(id = "daily-log", date = date, sleepHours = 7f, sleepQuality = "GOOD")
    private val symptom = SymptomEntryEntity("symptom", log.id, AroaDatabase.DEFAULT_OPTIONS.first().id)
    private var schedules = 0
    private val reminderScheduler = object : ReminderScheduler {
        override suspend fun scheduleReminder(reminder: Reminder) = Unit
        override fun cancelReminder(type: ReminderType) = Unit
        override suspend fun rescheduleAllActive() { schedules++ }
        override suspend fun refreshCyclePredictions() = Unit
    }

    @After
    fun cleanup() {
        context.deleteDatabase(sourceName)
        context.deleteDatabase(targetName)
    }

    @Test
    fun protectedBackupRestoresToDifferentLocalKeyAndSeedDoesNotOverwriteReminders() = runBlocking {
        val password = "synthetic backup passphrase".toCharArray()
        val reminder = AroaDatabase.DEFAULT_REMINDERS.first().copy(
            isEnabled = false,
            timeOfDay = LocalTime.of(7, 10),
            customTitle = "Synthetic title"
        )
        val source = open(sourceName, 31)
        val target = open(targetName, 12)
        try {
            source.seedDefaults()
            target.seedDefaults()
            val sleepDefault = AroaDatabase.DEFAULT_REMINDERS.single { it.type == ReminderType.SLEEP_PHASE_REMINDER }
            val restoredSleep = sleepDefault.copy(isEnabled = true, timeOfDay = LocalTime.of(8, 15))
            source.reminderDao().update(restoredSleep)
            target.reminderDao().update(sleepDefault.copy(timeOfDay = LocalTime.of(21, 30)))
            source.cycleDao().insertNew(cycle)
            source.periodDayDao().insertNew(day)
            source.dailyLogDao().insertNew(log)
            source.symptomEntryDao().insertNew(symptom)
            source.reminderDao().update(reminder)
            val json = ExportEncryptedBackupUseCase(source)(encryptedBackup = true)
            val archive = LocalBackupArchive.encrypt(json, password)

            val restore = ImportEncryptedBackupUseCase(target, reminderScheduler)
            val restoredJson = LocalBackupArchive.decrypt(archive, password.copyOf())
            val result = restore(restoredJson)
            assertEquals(1, result.cyclesRestored)
            assertEquals(1, result.dailyLogsRestored)
            assertEquals(cycle, target.cycleDao().getCycleById(cycle.id))
            assertEquals(listOf(day), target.periodDayDao().getAllPeriodDaysOnce())
            assertEquals(log, target.dailyLogDao().getDailyLogForDate(date))
            assertEquals(listOf(symptom), target.symptomEntryDao().getEntriesForDailyLogOnce(log.id))

            target.seedDefaults()
            restore(restoredJson)
            val restored = target.reminderDao().getReminderByTypeOnce(reminder.type)
            assertEquals(reminder, restored)
            assertEquals(restoredSleep, target.reminderDao().getReminderByTypeOnce(restoredSleep.type))
            assertEquals(2, schedules)
        } finally {
            source.close()
            target.close()
            password.fill('\u0000')
        }
    }

    @Test
    fun lateForeignKeyFailureRollsBackEarlierWritesAndDoesNotReschedule() = runBlocking {
        val target = open(targetName, 12)
        try {
            val existing = CycleEntity("old-cycle", date.minusDays(29))
            target.cycleDao().insertNew(existing)
            val snapshot = BackupSnapshot(
                version = 2,
                profile = UserProfileEntity("new-profile"),
                cycles = listOf(cycle),
                periodDays = listOf(day),
                dailyLogs = listOf(log),
                symptoms = listOf(symptom.copy(symptomOptionId = "missing-catalog-option")),
                reminders = emptyList()
            )
            val result = runCatching {
                ImportEncryptedBackupUseCase(target, reminderScheduler)(serializeBackupSnapshot(snapshot))
            }
            assertTrue(result.isFailure)
            assertEquals(listOf(existing), target.cycleDao().getAllCyclesOnce())
            assertNull(target.userProfileDao().getUserProfileOnce())
            assertTrue(target.periodDayDao().getAllPeriodDaysOnce().isEmpty())
            assertTrue(target.dailyLogDao().getAllDailyLogsOnce().isEmpty())
            assertTrue(target.symptomEntryDao().getAllEntriesOnce().isEmpty())
            assertEquals(0, schedules)
        } finally {
            target.close()
        }
    }

    @Test
    fun legacyDailyLogConflictDoesNotReplaceExistingLogOrCascadeSymptoms() = runBlocking {
        val target = open(targetName, 12)
        try {
            target.seedDefaults()
            target.dailyLogDao().insertNew(log)
            target.symptomEntryDao().insertNew(symptom)
            val legacy = """
                {"app":"Aroa","version":1,
                "cycles":[{"id":"cycle-to-rollback","startDate":"2026-01-01"}],
                "dailyLogs":[{"id":"other-log","date":"2026-01-01","sleepHours":6.0}]}
            """.trimIndent()

            val error = runCatching { ImportEncryptedBackupUseCase(target, reminderScheduler)(legacy) }.exceptionOrNull()
            assertTrue(error is BackupConflictException)
            assertTrue(target.cycleDao().getAllCyclesOnce().isEmpty())
            assertEquals(log, target.dailyLogDao().getDailyLogForDate(date))
            assertEquals(listOf(symptom), target.symptomEntryDao().getEntriesForDailyLogOnce(log.id))
            assertEquals(0, schedules)
        } finally {
            target.close()
        }
    }

    private fun open(name: String, key: Byte): AroaDatabase =
        protectedDatabaseBuilder(context, name, { DatabasePassphrase(ByteArray(32) { key }) }).build()
}
