package com.aroa.app.data.local.datastore

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.aroa.app.domain.model.enums.TemperatureUnit
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "user_preferences")

data class UserPreferences(
    val onboardingCompleted: Boolean,
    val themeMode: String,
    val temperatureUnit: TemperatureUnit,
    val lutealPhaseLength: Int,
    val discreetNotifications: Boolean,
    val useBiometricLock: Boolean,
    val authMode: String = "GUEST",
    val userEmail: String = "",
    val cloudBackupEnabled: Boolean = false,
    val lastCloudBackupTimestamp: Long = 0L,
    val isPillTrackerEnabled: Boolean = false,
    val pillPackCurrentDay: Int = 1,
    val isPillTakenToday: Boolean = false,
    val suppressFertilityEstimates: Boolean = false
)

class UserPreferencesDataStore(
    private val context: Context
) {
    private val dataStore = context.dataStore

    val userPreferences: Flow<UserPreferences> = dataStore.data.map { preferences ->
        val onboardingCompleted = preferences[KEY_ONBOARDING_COMPLETED] ?: false
        val themeMode = preferences[KEY_THEME_MODE] ?: "SYSTEM"
        val tempUnitName = preferences[KEY_TEMPERATURE_UNIT]
        val temperatureUnit = if (tempUnitName != null) {
            TemperatureUnit.valueOf(tempUnitName)
        } else {
            TemperatureUnit.defaultForCurrentLocale()
        }
        val lutealPhaseLength = preferences[KEY_LUTEAL_PHASE_LENGTH] ?: 14
        val discreetNotifications = preferences[KEY_DISCREET_NOTIFICATIONS] ?: true
        val useBiometricLock = preferences[KEY_BIOMETRIC_LOCK] ?: false
        val authMode = preferences[KEY_AUTH_MODE] ?: "GUEST"
        val userEmail = preferences[KEY_USER_EMAIL] ?: ""
        val cloudBackupEnabled = preferences[KEY_CLOUD_BACKUP_ENABLED] ?: false
        val lastCloudBackupTimestamp = preferences[KEY_LAST_CLOUD_BACKUP] ?: 0L
        val isPillTrackerEnabled = preferences[KEY_PILL_TRACKER_ENABLED] ?: false
        val pillPackCurrentDay = preferences[KEY_PILL_CURRENT_DAY] ?: 1
        val isPillTakenToday = preferences[KEY_PILL_TAKEN_TODAY] ?: false
        val suppressFertilityEstimates = preferences[KEY_SUPPRESS_FERTILITY] ?: false

        UserPreferences(
            onboardingCompleted = onboardingCompleted,
            themeMode = themeMode,
            temperatureUnit = temperatureUnit,
            lutealPhaseLength = lutealPhaseLength,
            discreetNotifications = discreetNotifications,
            useBiometricLock = useBiometricLock,
            authMode = authMode,
            userEmail = userEmail,
            cloudBackupEnabled = cloudBackupEnabled,
            lastCloudBackupTimestamp = lastCloudBackupTimestamp,
            isPillTrackerEnabled = isPillTrackerEnabled,
            pillPackCurrentDay = pillPackCurrentDay,
            isPillTakenToday = isPillTakenToday,
            suppressFertilityEstimates = suppressFertilityEstimates
        )
    }

    val lutealPhaseLength: Flow<Int> = dataStore.data.map { preferences ->
        preferences[KEY_LUTEAL_PHASE_LENGTH] ?: 14
    }

    suspend fun setLutealPhaseLength(length: Int) {
        dataStore.edit { it[KEY_LUTEAL_PHASE_LENGTH] = length }
    }

    suspend fun setDiscreetNotifications(enabled: Boolean) {
        dataStore.edit { it[KEY_DISCREET_NOTIFICATIONS] = enabled }
    }

    suspend fun setOnboardingCompleted(completed: Boolean) {
        dataStore.edit { it[KEY_ONBOARDING_COMPLETED] = completed }
    }

    suspend fun setThemeMode(mode: String) {
        dataStore.edit { it[KEY_THEME_MODE] = mode }
    }

    suspend fun setTemperatureUnit(unit: TemperatureUnit) {
        dataStore.edit { it[KEY_TEMPERATURE_UNIT] = unit.name }
    }

    suspend fun setBiometricLock(enabled: Boolean) {
        dataStore.edit { it[KEY_BIOMETRIC_LOCK] = enabled }
    }

    suspend fun setAuthMode(mode: String, email: String) {
        dataStore.edit {
            it[KEY_AUTH_MODE] = mode
            it[KEY_USER_EMAIL] = email
            it[KEY_CLOUD_BACKUP_ENABLED] = (mode == "GOOGLE")
        }
    }

    suspend fun setLastCloudBackupTimestamp(timestamp: Long) {
        dataStore.edit { it[KEY_LAST_CLOUD_BACKUP] = timestamp }
    }

    suspend fun setPillTrackerEnabled(enabled: Boolean) {
        dataStore.edit { it[KEY_PILL_TRACKER_ENABLED] = enabled }
    }

    suspend fun setPillTaken(taken: Boolean, currentDay: Int) {
        dataStore.edit {
            it[KEY_PILL_TAKEN_TODAY] = taken
            it[KEY_PILL_CURRENT_DAY] = currentDay
        }
    }

    suspend fun setSuppressFertilityEstimates(suppress: Boolean) {
        dataStore.edit { it[KEY_SUPPRESS_FERTILITY] = suppress }
    }

    suspend fun clear() {
        dataStore.edit { it.clear() }
    }

    companion object {
        private val KEY_ONBOARDING_COMPLETED = booleanPreferencesKey("onboarding_completed")
        private val KEY_THEME_MODE = stringPreferencesKey("theme_mode")
        private val KEY_TEMPERATURE_UNIT = stringPreferencesKey("temperature_unit")
        private val KEY_LUTEAL_PHASE_LENGTH = intPreferencesKey("luteal_phase_length")
        private val KEY_DISCREET_NOTIFICATIONS = booleanPreferencesKey("discreet_notifications")
        private val KEY_BIOMETRIC_LOCK = booleanPreferencesKey("use_biometric_lock")
        private val KEY_AUTH_MODE = stringPreferencesKey("auth_mode")
        private val KEY_USER_EMAIL = stringPreferencesKey("user_email")
        private val KEY_CLOUD_BACKUP_ENABLED = booleanPreferencesKey("cloud_backup_enabled")
        private val KEY_LAST_CLOUD_BACKUP = androidx.datastore.preferences.core.longPreferencesKey("last_cloud_backup")
        private val KEY_PILL_TRACKER_ENABLED = booleanPreferencesKey("pill_tracker_enabled")
        private val KEY_PILL_CURRENT_DAY = intPreferencesKey("pill_current_day")
        private val KEY_PILL_TAKEN_TODAY = booleanPreferencesKey("pill_taken_today")
        private val KEY_SUPPRESS_FERTILITY = booleanPreferencesKey("suppress_fertility")
    }
}

