package com.aroa.app.domain.usecase.settings

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.aroa.app.data.export.removeClinicalReportFiles
import com.aroa.app.data.local.datastore.UserPreferencesDataStore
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
import com.aroa.app.notification.resumeAfterDatabaseRecovery
import java.io.File
import java.time.LocalDate
import java.util.UUID
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class LocalDataResetTest {
    private val target = InstrumentationRegistry.getInstrumentation().targetContext
    private val fixtureName = "reset-test-${UUID.randomUUID()}"
    private val fixtureCache = File(target.cacheDir, fixtureName).apply { mkdirs() }
    private val prefsFile = File(fixtureCache, "test.preferences_pb")

    @After
    fun cleanup() {
        target.deleteDatabase(fixtureName)
        fixtureCache.deleteRecursively()
    }

    @Test
    fun interruptedResetRemainsPrivateAndResumesFromStoredMarker() = runBlocking {
        val database = protectedDatabaseBuilder(
            target, fixtureName, { DatabasePassphrase(ByteArray(32) { 19 }) }
        ).build()
        val initialScope = storageScope()
        val reminderScheduler = TestScheduler()
        val date = LocalDate.of(2026, 1, 2)

        try {
            database.seedDefaults()
            database.cycleDao().insertNew(CycleEntity("old-cycle", date))
            database.periodDayDao().insertNew(PeriodDayEntity("old-period", "old-cycle", date, FlowIntensity.LIGHT))
            database.dailyLogDao().insertNew(DailyLogEntity("old-log", date))
            database.userProfileDao().insertOrUpdate(UserProfileEntity("old-profile"))
            database.symptomEntryDao().insertNew(
                SymptomEntryEntity("old-symptom", "old-log", AroaDatabase.DEFAULT_OPTIONS.first().id)
            )
            val reports = File(fixtureCache, "reports").apply { mkdirs() }
            val report = File(reports, "Aroa_Clinical_Summary_synthetic.pdf").apply { writeText("synthetic") }
            var revoked = 0
            val clearVisibleData: () -> Unit = {
                removeClinicalReportFiles(reports) { revoked++ }
            }
            val initialPreferences = preferences(initialScope)
            initialPreferences.setOnboardingCompleted(true)
            initialPreferences.setThemeMode("AMOLED")
            initialPreferences.setDiscreetNotifications(false)

            reminderScheduler.failCancellation = true
            val result = runCatching {
                DeleteAllDataUseCase(database, initialPreferences, reminderScheduler) { clearVisibleData() }()
            }
            assertTrue(result.isFailure)
            assertTrue(initialPreferences.dataResetPending.first())
            assertTrue(initialPreferences.userPreferences.first().discreetNotifications)
            assertFalse(initialPreferences.canReadTrackingData())
            assertEquals(1, database.cycleDao().getAllCyclesOnce().size)
            assertEquals(1, revoked)
            assertFalse(report.exists())
            initialScope.coroutineContext[Job]!!.cancelAndJoin()

            val reopenedScope = storageScope()
            try {
                reminderScheduler.failCancellation = false
                val reopened = preferences(reopenedScope)
                assertTrue(reopened.dataResetPending.first())
                DeleteAllDataUseCase(database, reopened, reminderScheduler) { clearVisibleData() }.resumeIfPending()

                assertFalse(reopened.dataResetPending.first())
                assertFalse(reopened.userPreferences.first().onboardingCompleted)
                assertEquals("SYSTEM", reopened.userPreferences.first().themeMode)
                assertTrue(database.cycleDao().getAllCyclesOnce().isEmpty())
                assertTrue(database.periodDayDao().getAllPeriodDaysOnce().isEmpty())
                assertTrue(database.dailyLogDao().getAllDailyLogsOnce().isEmpty())
                assertTrue(database.symptomEntryDao().getAllEntriesOnce().isEmpty())
                assertNull(database.userProfileDao().getUserProfileOnce())
                assertEquals(AroaDatabase.DEFAULT_REMINDERS.size, database.reminderDao().getAllRemindersOnce().size)
                assertEquals(ReminderType.entries.toSet(), reminderScheduler.cancelled.toSet())
                assertEquals(2, revoked)
            } finally {
                reopenedScope.coroutineContext[Job]!!.cancelAndJoin()
            }
        } finally {
            initialScope.coroutineContext[Job]!!.cancelAndJoin()
            database.close()
        }
    }

    @Test
    fun pendingReminderRecoverySurvivesASchedulingFailureAndClearsOnSuccess() = runBlocking {
        val scope = storageScope()
        try {
            val settings = preferences(scope)
            val scheduler = TestScheduler()
            settings.setOnboardingCompleted(true)
            settings.recordReminderRecovery()

            scheduler.failRescheduling = true
            assertTrue(runCatching { scheduler.resumeAfterDatabaseRecovery(settings) }.isFailure)
            assertTrue(settings.reminderRecoveryPending())

            scheduler.failRescheduling = false
            scheduler.resumeAfterDatabaseRecovery(settings)
            scheduler.resumeAfterDatabaseRecovery(settings)
            assertFalse(settings.reminderRecoveryPending())
            assertEquals(1, scheduler.reschedules)
        } finally {
            scope.coroutineContext[Job]!!.cancelAndJoin()
        }
    }

    private fun preferences(scope: CoroutineScope) =
        UserPreferencesDataStore(PreferenceDataStoreFactory.create(scope = scope) { prefsFile })

    private fun storageScope(): CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private class TestScheduler : ReminderScheduler {
        var failCancellation = false
        var failRescheduling = false
        var reschedules = 0
        val cancelled = mutableListOf<ReminderType>()
        override suspend fun scheduleReminder(reminder: Reminder) = Unit
        override fun cancelReminder(type: ReminderType) {
            check(!failCancellation) { "Synthetic cancellation failure" }
            cancelled += type
        }
        override suspend fun rescheduleAllActive() {
            check(!failRescheduling) { "Synthetic scheduling failure" }
            reschedules++
        }
        override suspend fun refreshCyclePredictions() = Unit
    }
}
