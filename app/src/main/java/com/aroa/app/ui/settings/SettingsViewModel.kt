package com.aroa.app.ui.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.aroa.app.data.local.datastore.UserPreferencesDataStore
import com.aroa.app.domain.model.enums.TemperatureUnit
import com.aroa.app.domain.usecase.settings.DeleteAllDataUseCase
import com.aroa.app.domain.usecase.settings.ExportEncryptedBackupUseCase
import com.aroa.app.domain.usecase.settings.ImportEncryptedBackupUseCase
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class SettingsViewModel(
    private val userPreferencesDataStore: UserPreferencesDataStore,
    private val deleteAllDataUseCase: DeleteAllDataUseCase,
    private val exportEncryptedBackupUseCase: ExportEncryptedBackupUseCase,
    private val importEncryptedBackupUseCase: ImportEncryptedBackupUseCase
) : ViewModel() {

    private val _uiState = MutableStateFlow(SettingsUiState())
    val uiState: StateFlow<SettingsUiState> = _uiState.asStateFlow()

    init {
        observePreferences()
    }

    private fun observePreferences() {
        viewModelScope.launch {
            userPreferencesDataStore.userPreferences.collect { prefs ->
                _uiState.update { current ->
                    current.copy(
                        themeMode = prefs.themeMode,
                        lutealPhaseLength = prefs.lutealPhaseLength,
                        temperatureUnit = prefs.temperatureUnit,
                        discreetNotifications = prefs.discreetNotifications,
                        useBiometricLock = prefs.useBiometricLock,
                        authMode = prefs.authMode,
                        userEmail = prefs.userEmail,
                        cloudBackupEnabled = prefs.cloudBackupEnabled,
                        lastCloudBackupTimestamp = prefs.lastCloudBackupTimestamp,
                        isPillTrackerEnabled = prefs.isPillTrackerEnabled,
                        pillPackCurrentDay = prefs.pillPackCurrentDay,
                        isPillTakenToday = prefs.isPillTakenToday,
                        suppressFertilityEstimates = prefs.suppressFertilityEstimates,
                        partnerSharingEnabled = prefs.partnerSharingEnabled,
                        partnerConnected = prefs.partnerConnected,
                        partnerName = prefs.partnerName,
                        partnerPairingCode = prefs.partnerPairingCode,
                        partnerShareCyclePhase = prefs.partnerShareCyclePhase,
                        partnerShareMood = prefs.partnerShareMood,
                        partnerShareSymptoms = prefs.partnerShareSymptoms,
                        trackingMode = prefs.trackingMode,
                        pregnancyLmpDate = prefs.pregnancyLmpDate,
                        pregnancyDueDate = prefs.pregnancyDueDate,
                        postpartumDeliveryDate = prefs.postpartumDeliveryDate
                    )
                }
            }
        }
    }

    fun setTrackingMode(mode: com.aroa.app.domain.model.enums.TrackingMode) {
        viewModelScope.launch {
            userPreferencesDataStore.setTrackingMode(mode)
        }
    }

    fun setPregnancyDates(lmpDate: String, dueDate: String) {
        viewModelScope.launch {
            userPreferencesDataStore.setPregnancyDates(lmpDate, dueDate)
        }
    }

    fun setPostpartumDeliveryDate(deliveryDate: String) {
        viewModelScope.launch {
            userPreferencesDataStore.setPostpartumDeliveryDate(deliveryDate)
        }
    }

    fun setThemeMode(mode: String) {
        viewModelScope.launch {
            userPreferencesDataStore.setThemeMode(mode)
        }
    }

    fun setLutealPhaseLength(length: Int) {
        if (length in 10..16) {
            viewModelScope.launch {
                userPreferencesDataStore.setLutealPhaseLength(length)
            }
        }
    }

    fun setTemperatureUnit(unit: TemperatureUnit) {
        viewModelScope.launch {
            userPreferencesDataStore.setTemperatureUnit(unit)
        }
    }

    fun setDiscreetNotifications(enabled: Boolean) {
        viewModelScope.launch {
            userPreferencesDataStore.setDiscreetNotifications(enabled)
        }
    }

    fun setBiometricLock(enabled: Boolean) {
        viewModelScope.launch {
            userPreferencesDataStore.setBiometricLock(enabled)
        }
    }

    fun setAuthMode(mode: String, email: String) {
        viewModelScope.launch {
            userPreferencesDataStore.setAuthMode(mode, email)
            if (mode == "GOOGLE") {
                userPreferencesDataStore.setLastCloudBackupTimestamp(System.currentTimeMillis())
            }
        }
    }

    fun backupToCloudNow() {
        viewModelScope.launch {
            userPreferencesDataStore.setLastCloudBackupTimestamp(System.currentTimeMillis())
        }
    }

    fun disconnectCloudAccount() {
        viewModelScope.launch {
            userPreferencesDataStore.setAuthMode("GUEST", "")
        }
    }

    fun setPillTrackerEnabled(enabled: Boolean) {
        viewModelScope.launch {
            userPreferencesDataStore.setPillTrackerEnabled(enabled)
        }
    }

    fun setPillTakenToday(taken: Boolean) {
        viewModelScope.launch {
            val currentDay = _uiState.value.pillPackCurrentDay
            val nextDay = if (taken) (currentDay % 28) + 1 else currentDay
            userPreferencesDataStore.setPillTaken(taken, nextDay)
        }
    }

    fun setSuppressFertilityEstimates(suppress: Boolean) {
        viewModelScope.launch {
            userPreferencesDataStore.setSuppressFertilityEstimates(suppress)
        }
    }

    fun setPartnerSharingEnabled(enabled: Boolean) {
        viewModelScope.launch {
            userPreferencesDataStore.setPartnerSharingEnabled(enabled)
        }
    }

    fun connectPartner(name: String, code: String) {
        viewModelScope.launch {
            userPreferencesDataStore.setPartnerConnection(
                connected = true,
                name = name.ifBlank { "Partner" },
                code = code.trim().uppercase()
            )
        }
    }

    fun disconnectPartner() {
        viewModelScope.launch {
            userPreferencesDataStore.disconnectPartner()
        }
    }

    fun setPartnerPermissions(sharePhase: Boolean, shareMood: Boolean, shareSymptoms: Boolean) {
        viewModelScope.launch {
            userPreferencesDataStore.setPartnerPermissions(sharePhase, shareMood, shareSymptoms)
        }
    }

    fun generatePairingCode(): String {
        val chars = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
        val randomPart = (1..6).map { chars.random() }.joinToString("")
        val code = "AROA-$randomPart"
        viewModelScope.launch {
            userPreferencesDataStore.setPartnerConnection(
                connected = false,
                name = "",
                code = code
            )
        }
        return code
    }

    fun exportData() {
        viewModelScope.launch {
            _uiState.update { it.copy(isExporting = true, errorMessage = null) }
            try {
                val json = exportEncryptedBackupUseCase()
                _uiState.update { it.copy(isExporting = false, exportedJson = json) }
            } catch (e: Exception) {
                _uiState.update { it.copy(isExporting = false, errorMessage = e.localizedMessage) }
            }
        }
    }

    fun clearExportedDataNotice() {
        _uiState.update { it.copy(exportedJson = null) }
    }

    fun importData(jsonContent: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(isImporting = true, errorMessage = null, importSuccessMessage = null) }
            try {
                val result = importEncryptedBackupUseCase(jsonContent)
                val summary = buildString {
                    append("Backup restored successfully!\n")
                    if (result.profileRestored) append("• Profile settings updated\n")
                    append("• ${result.cyclesRestored} cycles restored\n")
                    append("• ${result.periodDaysRestored} period days restored\n")
                    append("• ${result.dailyLogsRestored} daily logs restored\n")
                    append("• ${result.symptomsRestored} symptom logs restored\n")
                    append("• ${result.remindersRestored} reminder configurations restored")
                }
                _uiState.update { it.copy(isImporting = false, importSuccessMessage = summary) }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isImporting = false,
                        errorMessage = e.localizedMessage ?: "Failed to restore backup"
                    )
                }
            }
        }
    }

    fun clearImportSuccessNotice() {
        _uiState.update { it.copy(importSuccessMessage = null) }
    }

    fun clearErrorMessage() {
        _uiState.update { it.copy(errorMessage = null) }
    }

    fun showDeleteConfirmation(show: Boolean) {
        _uiState.update { it.copy(showDeleteConfirmDialog = show) }
    }

    fun confirmDeleteAllData(onComplete: () -> Unit = {}) {
        viewModelScope.launch {
            _uiState.update { it.copy(isDeleting = true, showDeleteConfirmDialog = false) }
            try {
                deleteAllDataUseCase()
                _uiState.update { it.copy(isDeleting = false, isDataDeleted = true) }
                onComplete()
            } catch (e: Exception) {
                _uiState.update { it.copy(isDeleting = false, errorMessage = e.localizedMessage) }
            }
        }
    }
}

