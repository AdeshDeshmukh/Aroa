package com.aroa.app.data.local.datastore

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import java.io.File
import java.security.KeyStore
import java.time.LocalDate
import java.util.UUID
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.json.JSONObject
import org.junit.After
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ProtectedPreferencesTest {
    private val context = InstrumentationRegistry.getInstrumentation().targetContext
    private val fixtureId = "preferences-test-${UUID.randomUUID()}"
    private val file = File(context.cacheDir, "$fixtureId.preferences_pb")
    private val alias = "$fixtureId-key"
    private val pregnancy = stringPreferencesKey("pregnancy_due")
    private val pill = intPreferencesKey("pill_current_day")
    private val appLock = booleanPreferencesKey("use_biometric_lock")
    private val protected = stringPreferencesKey("protected_preferences_v1")
    private val sampleDate = "2031-06-28"
    private val keyStore: KeyStore get() = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }

    @After
    fun cleanup() {
        file.delete()
        File(file.path + ".tmp").delete()
        keyStore.deleteEntry(alias)
    }

    @Test
    fun legacySettingsAreEncryptedAndCanReopenWithoutChangingAppLock() = runBlocking {
        val legacyScope = storageScope()
        try {
            PreferenceDataStoreFactory.create(scope = legacyScope) { file }.edit {
                it[pregnancy] = sampleDate
                it[pill] = 12
                it[appLock] = true
            }
            assertTrue(file.readBytes().toString(Charsets.ISO_8859_1).contains(sampleDate))
        } finally {
            legacyScope.coroutineContext[Job]!!.cancelAndJoin()
        }

        val migrationScope = storageScope()
        try {
            val migration = createMigration()
            val store = PreferenceDataStoreFactory.create(migrations = listOf(migration), scope = migrationScope) { file }
            val saved = store.data.first()
            assertNull(saved[pregnancy])
            assertNull(saved[pill])
            assertNotNull(saved[protected])
            assertEquals(true, saved[appLock])
            assertEquals(sampleDate, migration.read(saved)[pregnancy])
            assertEquals(12, migration.read(saved)[pill])
            assertFalse(file.readBytes().toString(Charsets.ISO_8859_1).contains(sampleDate))

            store.edit { preferences -> migration.update(preferences) { it[pill] = 13 } }
        } finally {
            migrationScope.coroutineContext[Job]!!.cancelAndJoin()
        }

        val reopenedScope = storageScope()
        try {
            val migration = createMigration()
            val reopened = PreferenceDataStoreFactory.create(migrations = listOf(migration), scope = reopenedScope) { file }
            val disk = reopened.data.first()
            assertEquals(13, migration.read(disk)[pill])
            assertEquals(sampleDate, migration.read(disk)[pregnancy])

            val original = file.readBytes()
            keyStore.deleteEntry(alias)
            val failure = runCatching { reopened.edit { prefs -> migration.update(prefs) { it[pill] = 14 } } }
            assertTrue(failure.exceptionOrNull() is ProtectedPreferencesUnavailable)
            assertArrayEquals(original, file.readBytes())
            assertFalse(keyStore.containsAlias(alias))
        } finally {
            reopenedScope.coroutineContext[Job]!!.cancelAndJoin()
        }
    }

    @Test
    fun pillUpgradeKeepsPackDayAndOnlyRecognizesDatedDoses() = runBlocking {
        val taken = booleanPreferencesKey("pill_taken_today")
        val anchor = stringPreferencesKey("pill_pack_anchor_date")
        val history = stringPreferencesKey("pill_dose_dates")
        val date = LocalDate.parse(sampleDate)
        val dates = MutableStateFlow(date)

        val oldScope = storageScope()
        try {
            PreferenceDataStoreFactory.create(scope = oldScope) { file }.edit {
                it[pill] = 28
                it[taken] = true
            }
        } finally {
            oldScope.coroutineContext[Job]!!.cancelAndJoin()
        }

        val migration = ProtectedPreferences(UserPreferencesDataStore.protectedPreferenceFields, keyAlias = alias)
        val newScope = storageScope()
        try {
            val store = PreferenceDataStoreFactory.create(migrations = listOf(migration), scope = newScope) { file }
            val preferences = UserPreferencesDataStore(store, dates, migration)
            preferences.initializePillPackIfNeeded(date)
            assertEquals(28, preferences.userPreferences.first().pillPackCurrentDay)
            assertFalse(preferences.userPreferences.first().isPillTakenToday)

            preferences.setPillTaken(true, date)
            preferences.setPillTaken(true, date)
            assertTrue(preferences.userPreferences.first().isPillTakenToday)
            assertEquals(28, preferences.userPreferences.first().pillPackCurrentDay)

            val tomorrow = date.plusDays(1)
            dates.value = tomorrow
            assertEquals(1, preferences.userPreferences.first().pillPackCurrentDay)
            assertFalse(preferences.userPreferences.first().isPillTakenToday)
            preferences.setPillTaken(true, tomorrow)
            preferences.setPillTaken(false, tomorrow)
            preferences.setPillPackDay(7, tomorrow)

            val raw = store.data.first()
            assertNull(raw[anchor])
            assertNull(raw[history])
            assertNull(migration.read(raw)[taken])
            assertEquals(date.toString(), migration.read(raw)[history])
            assertFalse(file.readBytes().toString(Charsets.ISO_8859_1).contains(sampleDate))
        } finally {
            newScope.coroutineContext[Job]!!.cancelAndJoin()
        }

        val reopenedScope = storageScope()
        try {
            val store = PreferenceDataStoreFactory.create(migrations = listOf(migration), scope = reopenedScope) { file }
            val preferences = UserPreferencesDataStore(store, dates, migration)
            preferences.initializePillPackIfNeeded(dates.value)
            assertEquals(7, preferences.userPreferences.first().pillPackCurrentDay)
            assertFalse(preferences.userPreferences.first().isPillTakenToday)
            dates.value = date
            assertTrue(preferences.userPreferences.first().isPillTakenToday)
        } finally {
            reopenedScope.coroutineContext[Job]!!.cancelAndJoin()
        }
    }

    private fun createMigration() = ProtectedPreferences(
        listOf(
            ProtectedPreferenceField(pregnancy, JSONObject::getString),
            ProtectedPreferenceField(pill, JSONObject::getInt)
        ),
        keyAlias = alias
    )

    private fun storageScope(): CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
}
