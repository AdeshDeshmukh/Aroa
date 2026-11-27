package com.aroa.app.ui.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.aroa.app.data.export.writeReadableHealthDataExport
import com.aroa.app.data.local.datastore.UserPreferencesDataStore
import com.aroa.app.data.security.BiometricAuthManager
import com.aroa.app.domain.model.enums.TemperatureUnit
import com.aroa.app.domain.usecase.settings.DeleteAllDataUseCase
import com.aroa.app.domain.usecase.settings.ExportEncryptedBackupUseCase
import com.aroa.app.domain.usecase.settings.ImportEncryptedBackupUseCase
import com.aroa.app.notification.reminderPrivacyMutex
import java.io.OutputStream
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.getAndUpdate
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

class SettingsViewModel(
    private val userPreferencesDataStore: UserPreferencesDataStore,
    private val deleteAllDataUseCase: DeleteAllDataUseCase,
    private val exportEncryptedBackupUseCase: ExportEncryptedBackupUseCase,
    private val importEncryptedBackupUseCase: ImportEncryptedBackupUseCase,
    private val biometricAuthManager: BiometricAuthManager,
    private val exportDispatcher: CoroutineDispatcher = Dispatchers.IO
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
                        isPillTrackerEnabled = prefs.isPillTrackerEnabled,
                        pillPackCurrentDay = prefs.pillPackCurrentDay,
                        isPillTakenToday = prefs.isPillTakenToday,
                        suppressFertilityEstimates = prefs.suppressFertilityEstimates,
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

    fun setDiscreetNotifications(enabled: Boolean, onSaved: () -> Unit = {}) {
        viewModelScope.launch {
            withContext(NonCancellable) {
                reminderPrivacyMutex.withLock {
                    userPreferencesDataStore.setDiscreetNotifications(enabled)
                    onSaved()
                }
            }
        }
    }

    fun setBiometricLock(enabled: Boolean, onSaved: () -> Unit = {}) {
        viewModelScope.launch {
            if (enabled && !biometricAuthManager.canAuthenticate()) {
                _uiState.update { it.copy(errorMessage = biometricAuthManager.unavailableMessage()) }
                return@launch
            }
            withContext(NonCancellable) {
                reminderPrivacyMutex.withLock {
                    userPreferencesDataStore.setBiometricLock(enabled)
                    onSaved()
                }
            }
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

    fun exportData() {
        viewModelScope.launch {
            if (_uiState.value.isExporting || _uiState.value.exportedJson != null) return@launch
            _uiState.update { it.copy(isExporting = true, errorMessage = null, exportResult = null) }
            try {
                val json = exportEncryptedBackupUseCase()
                _uiState.update { it.copy(isExporting = false, exportedJson = json, exportPickerPending = true) }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                _uiState.update { it.copy(isExporting = false, exportResult = HealthDataExportResult.FAILED) }
            }
        }
    }

    fun takeExportPickerRequest(): Boolean =
        _uiState.getAndUpdate { it.copy(exportPickerPending = false) }.exportPickerPending

    fun cancelExport() {
        _uiState.update { it.copy(exportedJson = null, exportPickerPending = false) }
    }

    fun saveExport(openDestination: () -> OutputStream?) {
        viewModelScope.launch {
            if (_uiState.value.isExporting) return@launch
            val json = _uiState.value.exportedJson
            _uiState.update { it.copy(isExporting = true, exportResult = null) }
            val result = try {
                withContext(exportDispatcher) { writeReadableHealthDataExport(json, openDestination) }
                HealthDataExportResult.SAVED
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                HealthDataExportResult.FAILED
            }
            _uiState.update {
                it.copy(isExporting = false, exportedJson = null, exportPickerPending = false, exportResult = result)
            }
        }
    }

    fun clearExportResult() {
        _uiState.update { it.copy(exportResult = null) }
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

