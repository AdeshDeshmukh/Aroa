package com.aroa.app

import androidx.core.content.pm.PackageInfoCompat
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.aroa.app.data.local.datastore.UserPreferencesDataStore
import com.aroa.app.data.local.db.AroaDatabase
import com.aroa.app.data.local.db.entity.CycleEntity
import com.aroa.app.data.local.db.entity.DailyLogEntity
import com.aroa.app.data.local.db.entity.PeriodDayEntity
import com.aroa.app.data.local.db.entity.SymptomEntryEntity
import com.aroa.app.domain.model.enums.FlowIntensity
import java.time.LocalDate
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.koin.core.context.GlobalContext

@RunWith(AndroidJUnit4::class)
class PreviewUpgradeTest {
    @Test
    fun preservesRecordedDayAcrossUpdate() = runBlocking {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        assertEquals("com.aroa.app.preview.stable", context.packageName)
        val arguments = InstrumentationRegistry.getArguments()
        val build = context.packageManager.getPackageInfo(context.packageName, 0)
        assertEquals(arguments.getString("expectedVersion")!!.toLong(), PackageInfoCompat.getLongVersionCode(build))

        val database = GlobalContext.get().get<AroaDatabase>()
        val preferences = GlobalContext.get().get<UserPreferencesDataStore>()
        val date = LocalDate.of(2025, 5, 12)
        when (arguments.getString("phase")) {
            "seed" -> {
                assertTrue(database.cycleDao().getAllCyclesOnce().isEmpty())
                database.seedDefaults()
                database.cycleDao().insertNew(CycleEntity("cycle-1", date))
                database.periodDayDao().insertNew(PeriodDayEntity("day-1", "cycle-1", date, FlowIntensity.HEAVY))
                database.dailyLogDao().insertNew(DailyLogEntity("log-1", date, sleepHours = 7.5f))
                database.symptomEntryDao().insertNew(SymptomEntryEntity("symptom-1", "log-1", "opt_cramps", 2))
                preferences.setLutealPhaseLength(12)
            }
            "verify" -> {
                assertEquals(date, database.cycleDao().getCycleById("cycle-1")?.startDate)
                assertEquals(FlowIntensity.HEAVY, database.periodDayDao().getPeriodDayByDate(date)?.flowIntensity)
                assertEquals(7.5f, database.dailyLogDao().getDailyLogForDate(date)?.sleepHours)
                assertEquals(2, database.symptomEntryDao().getEntry("log-1", "opt_cramps")?.intensity)
                assertEquals(12, preferences.userPreferences.first().lutealPhaseLength)
            }
            else -> error("Run this test through the Aroa Test upgrade workflow")
        }
    }
}
