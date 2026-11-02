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
    val useBiometricLock: Boolean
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

        UserPreferences(
            onboardingCompleted = onboardingCompleted,
            themeMode = themeMode,
            temperatureUnit = temperatureUnit,
            lutealPhaseLength = lutealPhaseLength,
            discreetNotifications = discreetNotifications,
            useBiometricLock = useBiometricLock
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
    }
}

