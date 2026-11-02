package com.aroa.app.domain.usecase.settings

import com.aroa.app.data.local.datastore.UserPreferencesDataStore
import com.aroa.app.data.local.db.AroaDatabase
import com.aroa.app.data.local.db.dao.CycleDao
import com.aroa.app.data.local.db.dao.DailyLogDao
import com.aroa.app.data.local.db.dao.PeriodDayDao
import com.aroa.app.data.local.db.dao.ReminderDao
import com.aroa.app.data.local.db.dao.SymptomEntryDao
import com.aroa.app.data.local.db.dao.UserProfileDao

class DeleteAllDataUseCase(
    private val userProfileDao: UserProfileDao,
    private val cycleDao: CycleDao,
    private val periodDayDao: PeriodDayDao,
    private val dailyLogDao: DailyLogDao,
    private val symptomEntryDao: SymptomEntryDao,
    private val reminderDao: ReminderDao,
    private val userPreferencesDataStore: UserPreferencesDataStore
) {
    suspend operator fun invoke() {
        // Erase all tracked health entities
        symptomEntryDao.deleteAll()
        dailyLogDao.deleteAll()
        periodDayDao.deleteAll()
        cycleDao.deleteAll()
        userProfileDao.deleteAll()
        reminderDao.deleteAll()

        // Re-seed default reminder configuration
        reminderDao.insertAll(AroaDatabase.DEFAULT_REMINDERS)

        // Clear all cached preferences & flags
        userPreferencesDataStore.clear()
    }
}

