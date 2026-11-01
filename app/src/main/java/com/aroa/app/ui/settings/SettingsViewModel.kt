package com.aroa.app.ui.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.aroa.app.data.local.datastore.UserPreferencesDataStore
import com.aroa.app.domain.model.enums.TemperatureUnit
import com.aroa.app.domain.usecase.settings.DeleteAllDataUseCase
import com.aroa.app.domain.usecase.settings.ExportEncryptedBackupUseCase
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class SettingsViewModel(
    private val userPreferencesDataStore: UserPreferencesDataStore,
    private val deleteAllDataUseCase: DeleteAllDataUseCase,
    private val exportEncryptedBackupUseCase: ExportEncryptedBackupUseCase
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
                        useBiometricLock = prefs.useBiometricLock
                    )
                }
            }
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

