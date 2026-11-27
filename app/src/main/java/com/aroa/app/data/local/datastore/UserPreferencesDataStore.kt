package com.aroa.app.data.local.datastore

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.aroa.app.domain.model.PillPackHistory
import com.aroa.app.domain.model.observeLocalPillDates
import com.aroa.app.domain.model.enums.TemperatureUnit
import com.aroa.app.domain.model.enums.TrackingMode
import androidx.datastore.preferences.core.emptyPreferences
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.retryWhen
import java.io.IOException
import java.time.LocalDate
import java.util.UUID
import org.json.JSONObject

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(
    name = "user_preferences",
    produceMigrations = { listOf(UserPreferencesDataStore.protectedPreferences) }
)

internal enum class AppLockPreference { ENABLED, DISABLED, UNAVAILABLE }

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
    val pillStatusDate: LocalDate? = null,
    val hasPillPackStarted: Boolean = false,
    val suppressFertilityEstimates: Boolean = false,
    val partnerSharingEnabled: Boolean = false,
    val partnerConnected: Boolean = false,
    val partnerName: String = "",
    val partnerPairingCode: String = "",
    val partnerShareCyclePhase: Boolean = true,
    val partnerShareMood: Boolean = true,
    val partnerShareSymptoms: Boolean = false,
    val trackingMode: TrackingMode = TrackingMode.MENSTRUAL,
    val pregnancyLmpDate: String = "",
    val pregnancyDueDate: String = "",
    val postpartumDeliveryDate: String = "",
    val dataResetPending: Boolean = false,
    val protectedFieldsAvailable: Boolean = true
)

class UserPreferencesDataStore internal constructor(
    private val dataStore: DataStore<Preferences>,
    private val localDates: Flow<LocalDate> = observeLocalPillDates(),
    private val protectedFields: ProtectedPreferences = protectedPreferences
) {
    constructor(context: Context) : this(context.dataStore)

    // A failed read is different from a successfully read, disabled lock.
    internal val appLockPreference = dataStore.data
        .map {
            if (it[KEY_BIOMETRIC_LOCK] == true) AppLockPreference.ENABLED else AppLockPreference.DISABLED
        }
        .retryWhen { error, _ ->
            if (error !is IOException) return@retryWhen false
            emit(AppLockPreference.UNAVAILABLE)
            delay(3_000)
            true
        }

    private val readablePreferences = dataStore.data
        .map { it to true }
        .catch { exception ->
            if (exception is IOException) {
                emit(emptyPreferences() to false)
            } else {
                throw exception
            }
        }

    val userPreferences: Flow<UserPreferences> = readablePreferences
        .combine(localDates) { (stored, fileAvailable), today ->
            val protected = try {
                protectedFields.read(stored)
            } catch (_: ProtectedPreferencesUnavailable) {
                null
            }
            val preferences = protected ?: stored
            val resetPending = stored[KEY_DATA_RESET_PENDING] == true
            val onboardingCompleted = preferences[KEY_ONBOARDING_COMPLETED] ?: false
            val themeMode = preferences[KEY_THEME_MODE] ?: "SYSTEM"
            val tempUnitName = preferences[KEY_TEMPERATURE_UNIT]
            val temperatureUnit = if (tempUnitName != null) {
                try {
                    TemperatureUnit.valueOf(tempUnitName)
                } catch (e: Exception) {
                    TemperatureUnit.defaultForCurrentLocale()
                }
            } else {
                TemperatureUnit.defaultForCurrentLocale()
            }
            val lutealPhaseLength = preferences[KEY_LUTEAL_PHASE_LENGTH] ?: 14
            val protectedFieldsAvailable = fileAvailable && protected != null
            val discreetNotifications = !protectedFieldsAvailable || resetPending || (preferences[KEY_DISCREET_NOTIFICATIONS] ?: true)
            val useBiometricLock = preferences[KEY_BIOMETRIC_LOCK] ?: false
            val authMode = preferences[KEY_AUTH_MODE] ?: "GUEST"
            val userEmail = preferences[KEY_USER_EMAIL] ?: ""
            val cloudBackupEnabled = preferences[KEY_CLOUD_BACKUP_ENABLED] ?: false
            val lastCloudBackupTimestamp = preferences[KEY_LAST_CLOUD_BACKUP] ?: 0L
            val isPillTrackerEnabled = preferences[KEY_PILL_TRACKER_ENABLED] ?: false
            val pillPack = preferences.pillPack()
            val pillPackCurrentDay = pillPack.packDay(today)
            val isPillTakenToday = pillPack.isTakenOn(today)
            val suppressFertilityEstimates = preferences[KEY_SUPPRESS_FERTILITY] ?: false
            val partnerSharingEnabled = preferences[KEY_PARTNER_SHARING_ENABLED] ?: false
            val partnerConnected = preferences[KEY_PARTNER_CONNECTED] ?: false
            val partnerName = preferences[KEY_PARTNER_NAME] ?: ""
            val partnerPairingCode = preferences[KEY_PARTNER_PAIRING_CODE] ?: ""
            val partnerShareCyclePhase = preferences[KEY_PARTNER_SHARE_PHASE] ?: true
            val partnerShareMood = preferences[KEY_PARTNER_SHARE_MOOD] ?: true
            val partnerShareSymptoms = preferences[KEY_PARTNER_SHARE_SYMPTOMS] ?: false

            val trackingModeName = preferences[KEY_TRACKING_MODE] ?: TrackingMode.MENSTRUAL.name
            val trackingMode = try {
                TrackingMode.valueOf(trackingModeName)
            } catch (e: Exception) {
                TrackingMode.MENSTRUAL
            }
            val pregnancyLmpDate = preferences[KEY_PREGNANCY_LMP] ?: ""
            val pregnancyDueDate = preferences[KEY_PREGNANCY_DUE_DATE] ?: ""
            val postpartumDeliveryDate = preferences[KEY_POSTPARTUM_DELIVERY_DATE] ?: ""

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
                pillStatusDate = today.takeIf { protectedFieldsAvailable && !resetPending },
                hasPillPackStarted = pillPack.anchor != null,
                suppressFertilityEstimates = suppressFertilityEstimates,
                partnerSharingEnabled = partnerSharingEnabled,
                partnerConnected = partnerConnected,
                partnerName = partnerName,
                partnerPairingCode = partnerPairingCode,
                partnerShareCyclePhase = partnerShareCyclePhase,
                partnerShareMood = partnerShareMood,
                partnerShareSymptoms = partnerShareSymptoms,
                trackingMode = trackingMode,
                pregnancyLmpDate = pregnancyLmpDate,
                pregnancyDueDate = pregnancyDueDate,
                postpartumDeliveryDate = postpartumDeliveryDate,
                dataResetPending = resetPending,
                protectedFieldsAvailable = protectedFieldsAvailable
            )
        }.flowOn(Dispatchers.IO)

    val lutealPhaseLength: Flow<Int> = userPreferences.map { it.lutealPhaseLength }

    val discreetNotifications: Flow<Boolean> = userPreferences.map { it.discreetNotifications }

    internal val dataResetPending: Flow<Boolean> = dataStore.data.map { it[KEY_DATA_RESET_PENDING] == true }

    internal suspend fun markDataResetPending() {
        dataStore.edit { it[KEY_DATA_RESET_PENDING] = true }
    }

    internal suspend fun canReadTrackingData(): Boolean {
        val preferences = dataStore.data.first()
        if (preferences[KEY_ONBOARDING_COMPLETED] != true || preferences[KEY_DATA_RESET_PENDING] == true) return false
        protectedFields.read(preferences)
        return true
    }

    internal suspend fun reminderRecoveryPending(): Boolean =
        dataStore.data.first()[KEY_REMINDER_RECOVERY_PENDING] == true

    internal suspend fun recordReminderRecovery() {
        try {
            dataStore.edit {
                if (it[KEY_ONBOARDING_COMPLETED] == true && it[KEY_DATA_RESET_PENDING] != true) {
                    it[KEY_REMINDER_RECOVERY_PENDING] = true
                }
            }
        } catch (_: IOException) {
            // A later boot event can retry if preferences are temporarily unavailable.
        }
    }

    internal suspend fun finishReminderRecovery() {
        dataStore.edit { it.remove(KEY_REMINDER_RECOVERY_PENDING) }
    }

    internal suspend fun finishSetupAfterRestore() {
        dataStore.edit {
            it[KEY_ONBOARDING_COMPLETED] = true
            it[KEY_REMINDER_RECOVERY_PENDING] = true
            it.remove(KEY_ONBOARDING_DRAFT_ID)
        }
    }

    val temperatureUnit: Flow<TemperatureUnit> = userPreferences.map { it.temperatureUnit }

    val trackingMode: Flow<TrackingMode> = userPreferences.map { it.trackingMode }

    suspend fun setTrackingMode(mode: TrackingMode) {
        editProtectedPreferences { it[KEY_TRACKING_MODE] = mode.name }
    }

    suspend fun setPregnancyDates(lmpDate: String, dueDate: String) {
        editProtectedPreferences {
            it[KEY_PREGNANCY_LMP] = lmpDate
            it[KEY_PREGNANCY_DUE_DATE] = dueDate
        }
    }

    suspend fun setPostpartumDeliveryDate(deliveryDate: String) {
        editProtectedPreferences {
            it[KEY_POSTPARTUM_DELIVERY_DATE] = deliveryDate
        }
    }

    suspend fun setLutealPhaseLength(length: Int) {
        editProtectedPreferences { it[KEY_LUTEAL_PHASE_LENGTH] = length }
    }

    suspend fun setDiscreetNotifications(enabled: Boolean) {
        dataStore.edit { it[KEY_DISCREET_NOTIFICATIONS] = enabled }
    }

    suspend fun setOnboardingCompleted(completed: Boolean) {
        dataStore.edit { it[KEY_ONBOARDING_COMPLETED] = completed }
    }

    internal suspend fun finishOnboarding(enableLock: Boolean) {
        dataStore.edit {
            check(it[KEY_DATA_RESET_PENDING] != true)
            it[KEY_BIOMETRIC_LOCK] = enableLock
            it[KEY_ONBOARDING_COMPLETED] = true
            it.remove(KEY_ONBOARDING_DRAFT_ID)
        }
    }

    internal suspend fun onboardingDraftId(): String {
        val saved = dataStore.edit {
            check(it[KEY_DATA_RESET_PENDING] != true && it[KEY_ONBOARDING_COMPLETED] != true)
            if (it[KEY_ONBOARDING_DRAFT_ID] == null) it[KEY_ONBOARDING_DRAFT_ID] = UUID.randomUUID().toString()
        }
        return checkNotNull(saved[KEY_ONBOARDING_DRAFT_ID])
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
        editProtectedPreferences {
            it[KEY_AUTH_MODE] = mode
            it[KEY_USER_EMAIL] = email
            it[KEY_CLOUD_BACKUP_ENABLED] = (mode == "GOOGLE")
        }
    }

    suspend fun setLastCloudBackupTimestamp(timestamp: Long) {
        editProtectedPreferences { it[KEY_LAST_CLOUD_BACKUP] = timestamp }
    }

    suspend fun setPillTrackerEnabled(enabled: Boolean) {
        editProtectedPreferences { it[KEY_PILL_TRACKER_ENABLED] = enabled }
    }

    suspend fun setPillTaken(taken: Boolean, date: LocalDate = LocalDate.now()) {
        editProtectedPreferences { it.savePillPack(it.pillPack().record(date, taken)) }
    }

    suspend fun setPillPackDay(day: Int, date: LocalDate = LocalDate.now()) {
        editProtectedPreferences { it.savePillPack(it.pillPack().adjustPackDay(date, day)) }
    }

    internal suspend fun initializePillPackIfNeeded(date: LocalDate = LocalDate.now()) {
        val current = protectedFields.read(dataStore.data.first())
        if (current[KEY_PILL_ANCHOR_DATE] != null || !current.hasLegacyPillPosition()) return

        try {
            editProtectedPreferences {
                if (it[KEY_PILL_ANCHOR_DATE] == null && it.hasLegacyPillPosition()) {
                    it.savePillPack(it.pillPack().adjustPackDay(date, it[KEY_PILL_CURRENT_DAY] ?: 1))
                }
            }
        } catch (_: IOException) {
            // Reads succeeded. Leave the old pack intact and retry on another open or pill edit.
        }
    }

    private fun Preferences.hasLegacyPillPosition(): Boolean =
        this[KEY_PILL_TRACKER_ENABLED] == true || KEY_PILL_CURRENT_DAY in this || KEY_PILL_TAKEN_TODAY in this

    private fun Preferences.pillPack(): PillPackHistory =
        PillPackHistory.fromStored(this[KEY_PILL_ANCHOR_DATE], this[KEY_PILL_CURRENT_DAY], this[KEY_PILL_DOSE_DATES])

    private fun MutablePreferences.savePillPack(pack: PillPackHistory) {
        this[KEY_PILL_ANCHOR_DATE] = checkNotNull(pack.anchor).toString()
        this[KEY_PILL_CURRENT_DAY] = pack.anchorDay
        this[KEY_PILL_DOSE_DATES] = pack.encodedDoses()
        remove(KEY_PILL_TAKEN_TODAY)
    }

    suspend fun setSuppressFertilityEstimates(suppress: Boolean) {
        editProtectedPreferences { it[KEY_SUPPRESS_FERTILITY] = suppress }
    }

    suspend fun setPartnerSharingEnabled(enabled: Boolean) {
        editProtectedPreferences { it[KEY_PARTNER_SHARING_ENABLED] = enabled }
    }

    suspend fun setPartnerConnection(connected: Boolean, name: String, code: String) {
        editProtectedPreferences {
            it[KEY_PARTNER_CONNECTED] = connected
            it[KEY_PARTNER_NAME] = name
            it[KEY_PARTNER_PAIRING_CODE] = code
            if (connected) {
                it[KEY_PARTNER_SHARING_ENABLED] = true
            }
        }
    }

    suspend fun setPartnerPermissions(sharePhase: Boolean, shareMood: Boolean, shareSymptoms: Boolean) {
        editProtectedPreferences {
            it[KEY_PARTNER_SHARE_PHASE] = sharePhase
            it[KEY_PARTNER_SHARE_MOOD] = shareMood
            it[KEY_PARTNER_SHARE_SYMPTOMS] = shareSymptoms
        }
    }

    suspend fun disconnectPartner() {
        editProtectedPreferences {
            it[KEY_PARTNER_CONNECTED] = false
            it[KEY_PARTNER_NAME] = ""
            it[KEY_PARTNER_PAIRING_CODE] = ""
        }
    }

    private suspend fun editProtectedPreferences(change: (MutablePreferences) -> Unit) {
        dataStore.edit {
            if (it[KEY_DATA_RESET_PENDING] != true) protectedFields.update(it, change)
        }
    }

    suspend fun clear() {
        dataStore.edit { it.clear() }
    }

    companion object {
        private val KEY_DATA_RESET_PENDING = booleanPreferencesKey("data_reset_pending")
        private val KEY_REMINDER_RECOVERY_PENDING = booleanPreferencesKey("reminder_recovery_pending")
        private val KEY_ONBOARDING_DRAFT_ID = stringPreferencesKey("onboarding_draft_id")
        private val KEY_ONBOARDING_COMPLETED = booleanPreferencesKey("onboarding_completed")
        private val KEY_THEME_MODE = stringPreferencesKey("theme_mode")
        private val KEY_TEMPERATURE_UNIT = stringPreferencesKey("temperature_unit")
        private val KEY_LUTEAL_PHASE_LENGTH = intPreferencesKey("luteal_phase_length")
        private val KEY_DISCREET_NOTIFICATIONS = booleanPreferencesKey("discreet_notifications")
        private val KEY_BIOMETRIC_LOCK = booleanPreferencesKey("use_biometric_lock")
        private val KEY_AUTH_MODE = stringPreferencesKey("auth_mode")
        private val KEY_USER_EMAIL = stringPreferencesKey("user_email")
        private val KEY_CLOUD_BACKUP_ENABLED = booleanPreferencesKey("cloud_backup_enabled")
        private val KEY_LAST_CLOUD_BACKUP = longPreferencesKey("last_cloud_backup")
        private val KEY_PILL_TRACKER_ENABLED = booleanPreferencesKey("pill_tracker_enabled")
        private val KEY_PILL_CURRENT_DAY = intPreferencesKey("pill_current_day")
        private val KEY_PILL_TAKEN_TODAY = booleanPreferencesKey("pill_taken_today")
        private val KEY_PILL_ANCHOR_DATE = stringPreferencesKey("pill_pack_anchor_date")
        private val KEY_PILL_DOSE_DATES = stringPreferencesKey("pill_dose_dates")
        private val KEY_SUPPRESS_FERTILITY = booleanPreferencesKey("suppress_fertility")
        private val KEY_PARTNER_SHARING_ENABLED = booleanPreferencesKey("partner_sharing_enabled")
        private val KEY_PARTNER_CONNECTED = booleanPreferencesKey("partner_connected")
        private val KEY_PARTNER_NAME = stringPreferencesKey("partner_name")
        private val KEY_PARTNER_PAIRING_CODE = stringPreferencesKey("partner_pairing_code")
        private val KEY_PARTNER_SHARE_PHASE = booleanPreferencesKey("partner_share_phase")
        private val KEY_PARTNER_SHARE_MOOD = booleanPreferencesKey("partner_share_mood")
        private val KEY_PARTNER_SHARE_SYMPTOMS = booleanPreferencesKey("partner_share_symptoms")
        private val KEY_TRACKING_MODE = stringPreferencesKey("tracking_mode")
        private val KEY_PREGNANCY_LMP = stringPreferencesKey("pregnancy_lmp")
        private val KEY_PREGNANCY_DUE_DATE = stringPreferencesKey("pregnancy_due_date")
        private val KEY_POSTPARTUM_DELIVERY_DATE = stringPreferencesKey("postpartum_delivery_date")

        internal val protectedPreferenceFields = listOf(
            ProtectedPreferenceField(KEY_LUTEAL_PHASE_LENGTH, JSONObject::getInt),
            ProtectedPreferenceField(KEY_AUTH_MODE, JSONObject::getString),
            ProtectedPreferenceField(KEY_USER_EMAIL, JSONObject::getString),
            ProtectedPreferenceField(KEY_CLOUD_BACKUP_ENABLED, JSONObject::getBoolean),
            ProtectedPreferenceField(KEY_LAST_CLOUD_BACKUP, JSONObject::getLong),
            ProtectedPreferenceField(KEY_PILL_TRACKER_ENABLED, JSONObject::getBoolean),
            ProtectedPreferenceField(KEY_PILL_CURRENT_DAY, JSONObject::getInt),
            ProtectedPreferenceField(KEY_PILL_TAKEN_TODAY, JSONObject::getBoolean),
            ProtectedPreferenceField(KEY_PILL_ANCHOR_DATE, JSONObject::getString),
            ProtectedPreferenceField(KEY_PILL_DOSE_DATES, JSONObject::getString),
            ProtectedPreferenceField(KEY_SUPPRESS_FERTILITY, JSONObject::getBoolean),
            ProtectedPreferenceField(KEY_PARTNER_SHARING_ENABLED, JSONObject::getBoolean),
            ProtectedPreferenceField(KEY_PARTNER_CONNECTED, JSONObject::getBoolean),
            ProtectedPreferenceField(KEY_PARTNER_NAME, JSONObject::getString),
            ProtectedPreferenceField(KEY_PARTNER_PAIRING_CODE, JSONObject::getString),
            ProtectedPreferenceField(KEY_PARTNER_SHARE_PHASE, JSONObject::getBoolean),
            ProtectedPreferenceField(KEY_PARTNER_SHARE_MOOD, JSONObject::getBoolean),
            ProtectedPreferenceField(KEY_PARTNER_SHARE_SYMPTOMS, JSONObject::getBoolean),
            ProtectedPreferenceField(KEY_TRACKING_MODE, JSONObject::getString),
            ProtectedPreferenceField(KEY_PREGNANCY_LMP, JSONObject::getString),
            ProtectedPreferenceField(KEY_PREGNANCY_DUE_DATE, JSONObject::getString),
            ProtectedPreferenceField(KEY_POSTPARTUM_DELIVERY_DATE, JSONObject::getString)
        )

        internal val protectedPreferences = ProtectedPreferences(protectedPreferenceFields)
    }
}

