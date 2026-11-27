package com.aroa.app.domain.usecase.onboarding

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.emptyPreferences
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.aroa.app.data.local.datastore.AppLockPreference
import com.aroa.app.data.local.datastore.UserPreferencesDataStore
import com.aroa.app.data.local.db.AroaDatabase
import com.aroa.app.data.local.db.encryption.DatabasePassphrase
import com.aroa.app.data.local.db.entity.CycleEntity
import com.aroa.app.data.local.db.protectedDatabaseBuilder
import com.aroa.app.domain.model.enums.GoalType
import java.io.IOException
import java.time.LocalDate
import java.util.UUID
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class OnboardingPersistenceTest {
    private val context = InstrumentationRegistry.getInstrumentation().targetContext
    private val name = "onboarding-test-${UUID.randomUUID()}"
    private val preferenceFixture = PreferenceFixture()
    private val preferences = UserPreferencesDataStore(preferenceFixture)
    private lateinit var database: AroaDatabase
    private lateinit var complete: CompleteOnboardingUseCase

    @Before
    fun openDatabase() {
        database = protectedDatabaseBuilder(context, name, { DatabasePassphrase(ByteArray(32) { 9 }) }).build()
        complete = CompleteOnboardingUseCase(database, preferences)
    }

    @After
    fun closeDatabase() {
        database.close()
        context.deleteDatabase(name)
    }

    @Test
    fun unknownStartCompletesWithoutCreatingAnyHistory() = runBlocking {
        val result = complete(GoalType.TRACK_CYCLE, null, 35, 7, false)

        assertTrue(result.isSuccess)
        assertTrue(preferences.userPreferences.first().onboardingCompleted)
        assertTrue(database.cycleDao().getAllCyclesOnce().isEmpty())
        assertTrue(database.periodDayDao().getAllPeriodDaysOnce().isEmpty())
        assertEquals(35, database.userProfileDao().getUserProfileOnce()?.averageCycleLength)
        assertEquals(7, database.userProfileDao().getUserProfileOnce()?.averagePeriodDuration)
    }

    @Test
    fun dateAndLockRetryKeepsOneAnchorAndNeverInventsFlow() = runBlocking {
        val earlier = LocalDate.now().minusDays(2)
        preferenceFixture.writesBeforeFailure = 1
        val failed = complete(GoalType.TRACK_CYCLE, earlier, 30, 6, true)
        assertTrue(failed.isFailure)
        assertFalse(preferences.userPreferences.first().onboardingCompleted)

        preferenceFixture.writesBeforeFailure = Int.MAX_VALUE
        val today = LocalDate.now()
        assertTrue(complete(GoalType.TRACK_CYCLE, today, 30, 6, true).isSuccess)
        val anchor = database.cycleDao().getAllCyclesOnce().single()
        assertEquals(today, anchor.startDate)
        assertNull(anchor.periodDuration)
        assertNull(anchor.periodEndDate)
        assertTrue(database.periodDayDao().getAllPeriodDaysOnce().isEmpty())
        assertEquals(AppLockPreference.ENABLED, preferences.appLockPreference.first())
        assertTrue(preferences.userPreferences.first().onboardingCompleted)
    }

    @Test
    fun futureDateCannotWriteSetupHistory() = runBlocking {
        val result = complete(GoalType.TRACK_CYCLE, LocalDate.now().plusDays(1), 28, 5, false)
        assertTrue(result.isFailure)
        assertTrue(database.cycleDao().getAllCyclesOnce().isEmpty())
        assertNull(database.userProfileDao().getUserProfileOnce())
        assertFalse(preferences.userPreferences.first().onboardingCompleted)
    }

    @Test
    fun completingSetupWithoutADatePreservesAnImportedAnchor() = runBlocking {
        val restored = CycleEntity("imported-anchor", LocalDate.now().minusDays(20))
        database.cycleDao().insertNew(restored)

        assertTrue(complete(GoalType.TRACK_CYCLE, null, 28, 5, false).isSuccess)
        assertEquals(listOf(restored), database.cycleDao().getAllCyclesOnce())
        assertTrue(database.periodDayDao().getAllPeriodDaysOnce().isEmpty())
    }

    private class PreferenceFixture : DataStore<Preferences> {
        override val data = MutableStateFlow(emptyPreferences())
        var writesBeforeFailure = Int.MAX_VALUE

        override suspend fun updateData(transform: suspend (t: Preferences) -> Preferences): Preferences {
            if (writesBeforeFailure-- <= 0) throw IOException("Synthetic preferences write failure")
            return transform(data.value).also { data.value = it }
        }
    }
}
