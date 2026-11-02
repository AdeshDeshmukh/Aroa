package com.aroa.app.domain.usecase.settings

import com.aroa.app.data.local.datastore.UserPreferencesDataStore
import com.aroa.app.data.local.db.dao.CycleDao
import com.aroa.app.data.local.db.dao.DailyLogDao
import com.aroa.app.data.local.db.dao.PeriodDayDao
import com.aroa.app.data.local.db.dao.ReminderDao
import com.aroa.app.data.local.db.dao.SymptomEntryDao
import com.aroa.app.data.local.db.dao.UserProfileDao
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test

class DeleteAllDataUseCaseTest {

    private val userProfileDao = mockk<UserProfileDao>(relaxed = true)
    private val cycleDao = mockk<CycleDao>(relaxed = true)
    private val periodDayDao = mockk<PeriodDayDao>(relaxed = true)
    private val dailyLogDao = mockk<DailyLogDao>(relaxed = true)
    private val symptomEntryDao = mockk<SymptomEntryDao>(relaxed = true)
    private val reminderDao = mockk<ReminderDao>(relaxed = true)
    private val userPreferencesDataStore = mockk<UserPreferencesDataStore>(relaxed = true)

    private lateinit var useCase: DeleteAllDataUseCase

    @BeforeEach
    fun setUp() {
        useCase = DeleteAllDataUseCase(
            userProfileDao = userProfileDao,
            cycleDao = cycleDao,
            periodDayDao = periodDayDao,
            dailyLogDao = dailyLogDao,
            symptomEntryDao = symptomEntryDao,
            reminderDao = reminderDao,
            userPreferencesDataStore = userPreferencesDataStore
        )
    }

    @Test
    fun `invoking use case should purge all tables, re-seed default reminders, and clear preferences`() = runTest {
        coEvery { symptomEntryDao.deleteAll() } returns Unit
        coEvery { dailyLogDao.deleteAll() } returns Unit
        coEvery { periodDayDao.deleteAll() } returns Unit
        coEvery { cycleDao.deleteAll() } returns Unit
        coEvery { userProfileDao.deleteAll() } returns Unit
        coEvery { reminderDao.deleteAll() } returns Unit
        coEvery { reminderDao.insertAll(any()) } returns Unit
        coEvery { userPreferencesDataStore.clear() } returns Unit

        useCase()

        coVerify(exactly = 1) { symptomEntryDao.deleteAll() }
        coVerify(exactly = 1) { dailyLogDao.deleteAll() }
        coVerify(exactly = 1) { periodDayDao.deleteAll() }
        coVerify(exactly = 1) { cycleDao.deleteAll() }
        coVerify(exactly = 1) { userProfileDao.deleteAll() }
        coVerify(exactly = 1) { reminderDao.deleteAll() }
        coVerify(exactly = 1) { reminderDao.insertAll(any()) }
        coVerify(exactly = 1) { userPreferencesDataStore.clear() }
    }
}

