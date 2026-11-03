package com.aroa.app.domain.usecase.settings

import com.aroa.app.data.local.db.dao.CycleDao
import com.aroa.app.data.local.db.dao.DailyLogDao
import com.aroa.app.data.local.db.dao.PeriodDayDao
import com.aroa.app.data.local.db.dao.ReminderDao
import com.aroa.app.data.local.db.dao.SymptomEntryDao
import com.aroa.app.data.local.db.dao.UserProfileDao
import com.aroa.app.notification.ReminderScheduler
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.fail
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test

class ImportEncryptedBackupUseCaseTest {

    private val userProfileDao = mockk<UserProfileDao>(relaxed = true)
    private val cycleDao = mockk<CycleDao>(relaxed = true)
    private val periodDayDao = mockk<PeriodDayDao>(relaxed = true)
    private val dailyLogDao = mockk<DailyLogDao>(relaxed = true)
    private val symptomEntryDao = mockk<SymptomEntryDao>(relaxed = true)
    private val reminderDao = mockk<ReminderDao>(relaxed = true)
    private val reminderScheduler = mockk<ReminderScheduler>(relaxed = true)

    private lateinit var useCase: ImportEncryptedBackupUseCase

    @BeforeEach
    fun setUp() {
        useCase = ImportEncryptedBackupUseCase(
            userProfileDao = userProfileDao,
            cycleDao = cycleDao,
            periodDayDao = periodDayDao,
            dailyLogDao = dailyLogDao,
            symptomEntryDao = symptomEntryDao,
            reminderDao = reminderDao,
            reminderScheduler = reminderScheduler
        )
    }

    @Test
    fun `invoking use case with valid json restores entities and refreshes scheduler`() = runTest {
        val json = """
            {
              "app": "Aroa",
              "version": 1,
              "exportedAt": "2026-11-03T09:00:00Z",
              "profile": {
                "id": "p1",
                "averageCycleLength": 29,
                "averagePeriodDuration": 6,
                "createdAt": "1700000000000"
              },
              "cycles": [
                {
                  "id": "c1",
                  "startDate": "2026-10-01",
                  "endDate": "2026-10-28",
                  "cycleLength": 28,
                  "periodDuration": 5,
                  "isExcludedFromCalculations": false,
                  "notes": "Regular"
                }
              ],
              "periodDays": [
                {
                  "id": "pd1",
                  "cycleId": "c1",
                  "date": "2026-10-01",
                  "flowIntensity": "HEAVY"
                }
              ],
              "dailyLogs": [
                {
                  "id": "dl1",
                  "date": "2026-10-01",
                  "notes": "Feeling good",
                  "basalBodyTemperature": 36.4,
                  "weight": 60.5,
                  "sleepHours": 7.5,
                  "waterIntakeMl": 2000
                }
              ],
              "symptoms": [
                {
                  "id": "s1",
                  "dailyLogId": "dl1",
                  "symptomOptionId": "cramps_mild",
                  "intensity": 1
                }
              ],
              "reminders": [
                {
                  "id": "r1",
                  "type": "PERIOD_APPROACHING",
                  "isEnabled": true,
                  "time": "09:00",
                  "daysBefore": 2
                }
              ]
            }
        """.trimIndent()

        val result = useCase(json)

        assertTrue(result.profileRestored)
        assertEquals(1, result.cyclesRestored)
        assertEquals(1, result.periodDaysRestored)
        assertEquals(1, result.dailyLogsRestored)
        assertEquals(1, result.symptomsRestored)
        assertEquals(1, result.remindersRestored)

        coVerify(exactly = 1) { userProfileDao.insertOrUpdate(any()) }
        coVerify(exactly = 1) { cycleDao.insert(any()) }
        coVerify(exactly = 1) { periodDayDao.insertOrUpdate(any()) }
        coVerify(exactly = 1) { dailyLogDao.insert(any()) }
        coVerify(exactly = 1) { symptomEntryDao.insert(any()) }
        coVerify(exactly = 1) { reminderDao.insert(any()) }
        coVerify(exactly = 1) { reminderScheduler.rescheduleAllActive() }
        coVerify(exactly = 1) { reminderScheduler.refreshCyclePredictions() }
    }

    @Test
    fun `invoking use case with non-Aroa json throws IllegalArgumentException`() = runTest {
        val nonAroaJson = """
            {
              "app": "OtherApp",
              "version": 1
            }
        """.trimIndent()

        try {
            useCase(nonAroaJson)
            fail("Expected IllegalArgumentException was not thrown")
        } catch (_: IllegalArgumentException) {
            // expected
        }
    }

    @Test
    fun `invoking use case with malformed json throws IllegalArgumentException`() = runTest {
        try {
            useCase("Not a JSON string")
            fail("Expected IllegalArgumentException was not thrown")
        } catch (_: IllegalArgumentException) {
            // expected
        }
    }
}

