package com.aroa.app.domain.usecase.settings

import com.aroa.app.data.local.db.dao.CycleDao
import com.aroa.app.data.local.db.dao.DailyLogDao
import com.aroa.app.data.local.db.dao.PeriodDayDao
import com.aroa.app.data.local.db.dao.ReminderDao
import com.aroa.app.data.local.db.dao.SymptomEntryDao
import com.aroa.app.data.local.db.dao.UserProfileDao
import com.aroa.app.data.local.db.entity.UserProfileEntity
import io.mockk.coEvery
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import java.time.Instant

class ExportEncryptedBackupUseCaseTest {

    private val userProfileDao = mockk<UserProfileDao>(relaxed = true)
    private val cycleDao = mockk<CycleDao>(relaxed = true)
    private val periodDayDao = mockk<PeriodDayDao>(relaxed = true)
    private val dailyLogDao = mockk<DailyLogDao>(relaxed = true)
    private val symptomEntryDao = mockk<SymptomEntryDao>(relaxed = true)
    private val reminderDao = mockk<ReminderDao>(relaxed = true)

    private lateinit var useCase: ExportEncryptedBackupUseCase

    @BeforeEach
    fun setUp() {
        useCase = ExportEncryptedBackupUseCase(
            userProfileDao = userProfileDao,
            cycleDao = cycleDao,
            periodDayDao = periodDayDao,
            dailyLogDao = dailyLogDao,
            symptomEntryDao = symptomEntryDao,
            reminderDao = reminderDao
        )
    }

    @Test
    fun `invoking use case should generate valid JSON containing metadata and collections`() = runTest {
        coEvery { userProfileDao.getUserProfileOnce() } returns UserProfileEntity(
            id = "profile_1",
            averageCycleLengthDays = 28,
            averagePeriodDurationDays = 5,
            createdAt = Instant.now()
        )
        coEvery { cycleDao.getAllCyclesOnce() } returns emptyList()
        coEvery { periodDayDao.getAllPeriodDaysOnce() } returns emptyList()
        coEvery { dailyLogDao.getAllDailyLogsOnce() } returns emptyList()
        coEvery { symptomEntryDao.getAllEntriesOnce() } returns emptyList()
        coEvery { reminderDao.getAllRemindersOnce() } returns emptyList()

        val jsonResult = useCase()

        assertNotNull(jsonResult)
        assertTrue(jsonResult.contains("Aroa"))
        assertTrue(jsonResult.contains("version"))
        assertTrue(jsonResult.contains("cycles"))
    }
}

