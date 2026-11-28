package com.aroa.app.ui.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.aroa.app.data.export.BackupAuthenticationException
import com.aroa.app.data.export.BackupTooLargeException
import com.aroa.app.data.export.LocalBackupArchive
import com.aroa.app.data.export.UnsupportedBackupException
import com.aroa.app.data.export.readBackupBytes
import com.aroa.app.data.export.writeReadableHealthDataExport
import com.aroa.app.data.local.datastore.UserPreferencesDataStore
import com.aroa.app.data.security.BiometricAuthManager
import com.aroa.app.domain.model.enums.TemperatureUnit
import com.aroa.app.domain.usecase.settings.BackupConflictException
import com.aroa.app.domain.usecase.settings.DeleteAllDataUseCase
import com.aroa.app.domain.usecase.settings.ExportEncryptedBackupUseCase
import com.aroa.app.domain.usecase.settings.ImportEncryptedBackupUseCase
import com.aroa.app.notification.reminderPrivacyMutex
import java.io.IOException
import java.io.InputStream
import java.io.OutputStream
import java.nio.ByteBuffer
import java.time.LocalDate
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

    private var encryptedOutput: ByteArray? = null
    private var encryptedInput: ByteArray? = null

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
                        pillStatusDate = prefs.pillStatusDate,
                        hasPillPackStarted = prefs.hasPillPackStarted,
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

    fun setTrackingMode(mode: com.aroa.app.domain.model.enums.TrackingMode, onSaved: () -> Unit = {}) {
        saveProtectedPreference {
            reminderPrivacyMutex.withLock {
                setTrackingMode(mode)
                onSaved()
            }
        }
    }

    fun setPregnancyDates(lmpDate: String, dueDate: String) {
        saveProtectedPreference { setPregnancyDates(lmpDate, dueDate) }
    }

    fun setPostpartumDeliveryDate(deliveryDate: String) {
        saveProtectedPreference { setPostpartumDeliveryDate(deliveryDate) }
    }

    fun setThemeMode(mode: String) {
        viewModelScope.launch {
            userPreferencesDataStore.setThemeMode(mode)
        }
    }

    fun setLutealPhaseLength(length: Int) {
        if (length in 10..16) {
            saveProtectedPreference { setLutealPhaseLength(length) }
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
        saveProtectedPreference { setPillTrackerEnabled(enabled) }
    }

    fun setPillTakenToday(taken: Boolean, date: LocalDate) {
        if (date != LocalDate.now() || date != _uiState.value.pillStatusDate) return
        saveProtectedPreference { setPillTaken(taken, date) }
    }

    fun setPillPackDay(day: Int, date: LocalDate) {
        if (date != LocalDate.now() || date != _uiState.value.pillStatusDate) return
        saveProtectedPreference { setPillPackDay(day, date) }
    }

    fun setSuppressFertilityEstimates(suppress: Boolean, onSaved: () -> Unit = {}) {
        saveProtectedPreference {
            reminderPrivacyMutex.withLock {
                setSuppressFertilityEstimates(suppress)
                onSaved()
            }
        }
    }

    private fun saveProtectedPreference(change: suspend UserPreferencesDataStore.() -> Unit) {
        viewModelScope.launch {
            try {
                userPreferencesDataStore.change()
            } catch (error: CancellationException) {
                throw error
            } catch (_: IOException) {
                _uiState.update { it.copy(errorMessage = "Could not save your setting. Try again.") }
            }
        }
    }

    fun exportData() {
        viewModelScope.launch {
            if (_uiState.value.transferInProgress || _uiState.value.isDeleting) return@launch
            _uiState.update { it.copy(isExporting = true, errorMessage = null, exportResult = null) }
            try {
                val json = withContext(exportDispatcher) { exportEncryptedBackupUseCase() }
                _uiState.update { it.copy(isExporting = false, exportedJson = json, exportPickerPending = true) }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                _uiState.update { it.copy(isExporting = false, exportResult = HealthDataExportResult.FAILED) }
            }
        }
    }

    fun prepareEncryptedBackup(password: CharArray) {
        viewModelScope.launch {
            try {
                if (_uiState.value.transferInProgress || _uiState.value.isDeleting) return@launch
                _uiState.update {
                    it.copy(isExporting = true, encryptedExport = true, errorMessage = null, exportResult = null)
                }
                encryptedOutput = withContext(exportDispatcher) {
                    LocalBackupArchive.encrypt(exportEncryptedBackupUseCase(encryptedBackup = true), password)
                }
                _uiState.update { it.copy(isExporting = false, encryptedExport = true, exportPickerPending = true) }
            } catch (error: CancellationException) {
                throw error
            } catch (_: Exception) {
                _uiState.update {
                    it.copy(isExporting = false, encryptedExport = false, exportResult = HealthDataExportResult.BACKUP_FAILED)
                }
            } finally {
                password.fill('\u0000')
            }
        }
    }

    fun takeExportPickerRequest(): Boolean =
        _uiState.getAndUpdate { it.copy(exportPickerPending = false) }.exportPickerPending

    fun cancelExport() {
        encryptedOutput = null
        _uiState.update { it.copy(exportedJson = null, encryptedExport = false, exportPickerPending = false) }
    }

    fun saveExport(openDestination: () -> OutputStream?) {
        viewModelScope.launch {
            if (_uiState.value.isExporting) return@launch
            val json = _uiState.value.exportedJson
            val ciphertext = encryptedOutput
            val isEncrypted = _uiState.value.encryptedExport
            _uiState.update { it.copy(isExporting = true, exportResult = null) }
            val result = try {
                withContext(exportDispatcher) {
                    if (isEncrypted) {
                        val payload = ciphertext ?: throw IOException("Backup preparation did not complete")
                        val destination = openDestination() ?: throw IOException("Backup destination is unavailable")
                        destination.use { it.write(payload) }
                    } else {
                        writeReadableHealthDataExport(json, openDestination)
                    }
                }
                if (isEncrypted) HealthDataExportResult.BACKUP_SAVED else HealthDataExportResult.SAVED
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                if (isEncrypted) HealthDataExportResult.BACKUP_FAILED else HealthDataExportResult.FAILED
            }
            encryptedOutput = null
            _uiState.update {
                it.copy(
                    isExporting = false, exportedJson = null, encryptedExport = false,
                    exportPickerPending = false, exportResult = result
                )
            }
        }
    }

    fun clearExportResult() {
        _uiState.update { it.copy(exportResult = null) }
    }

    fun readBackup(openSource: () -> InputStream?) {
        viewModelScope.launch {
            if (_uiState.value.transferInProgress || _uiState.value.isDeleting) return@launch
            startRestore()
            try {
                val bytes = withContext(exportDispatcher) { readBackupBytes(openSource()) }
                if (LocalBackupArchive.isEncrypted(bytes)) {
                    encryptedInput = bytes
                    _uiState.update { it.copy(isImporting = false, importNeedsPassword = true) }
                } else {
                    val json = withContext(exportDispatcher) {
                        try {
                            Charsets.UTF_8.newDecoder().decode(ByteBuffer.wrap(bytes)).toString()
                        } finally {
                            bytes.fill(0)
                        }
                    }
                    restore(json)
                }
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                showRestoreError(error)
            }
        }
    }

    fun unlockBackup(password: CharArray) {
        viewModelScope.launch {
            try {
                val bytes = encryptedInput ?: return@launch
                if (_uiState.value.isImporting) return@launch
                startRestore()
                val json = withContext(exportDispatcher) { LocalBackupArchive.decrypt(bytes, password) }
                restore(json)
                cancelBackupPassword()
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                if (error !is BackupAuthenticationException) cancelBackupPassword()
                showRestoreError(error)
            } finally {
                password.fill('\u0000')
            }
        }
    }

    fun cancelBackupPassword() {
        encryptedInput = null
        _uiState.update { it.copy(importNeedsPassword = false) }
    }

    private fun startRestore() {
        _uiState.update { it.copy(isImporting = true, errorMessage = null, importSuccessMessage = null) }
    }

    private suspend fun restore(json: String) {
        val result = withContext(exportDispatcher) { importEncryptedBackupUseCase(json) }
        val summary = buildString {
            append("Backup restored.\n")
            if (result.profileRestored) append("• Profile settings restored\n")
            append("• ${result.cyclesRestored} cycles\n")
            append("• ${result.periodDaysRestored} period days\n")
            append("• ${result.dailyLogsRestored} daily logs\n")
            append("• ${result.symptomsRestored} symptom logs\n")
            append("• ${result.remindersRestored} reminder settings")
            if (result.remindersNeedAttention) append("\nReview your reminder schedules in Settings.")
        }
        _uiState.update { it.copy(isImporting = false, importSuccessMessage = summary) }
    }

    internal fun completeSetupAfterRestore() {
        viewModelScope.launch {
            if (_uiState.value.isImporting || _uiState.value.importSuccessMessage == null) return@launch
            _uiState.update { it.copy(isImporting = true, errorMessage = null) }
            try {
                userPreferencesDataStore.finishSetupAfterRestore()
                _uiState.update { it.copy(isImporting = false, importSuccessMessage = null) }
            } catch (error: CancellationException) {
                throw error
            } catch (_: Exception) {
                _uiState.update {
                    it.copy(isImporting = false, errorMessage = "Your backup was restored. Try finishing setup again.")
                }
            }
        }
    }

    private fun showRestoreError(error: Exception) {
        val message = when (error) {
            is BackupAuthenticationException -> "The password is incorrect or the backup is damaged."
            is BackupConflictException -> "This backup conflicts with local records. Your records were kept."
            is BackupTooLargeException -> "The backup is larger than Aroa can open."
            is UnsupportedBackupException -> "This file is damaged or uses an unsupported Aroa backup format."
            else -> "Could not restore this backup."
        }
        _uiState.update { it.copy(isImporting = false, errorMessage = message) }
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
            if (_uiState.value.transferInProgress || _uiState.value.isDeleting) return@launch
            _uiState.update { it.copy(isDeleting = true, showDeleteConfirmDialog = false) }
            try {
                withContext(NonCancellable) { deleteAllDataUseCase() }
                _uiState.update { it.copy(isDeleting = false, isDataDeleted = true) }
                onComplete()
            } catch (error: CancellationException) {
                throw error
            } catch (_: Exception) {
                _uiState.update { it.copy(isDeleting = false, errorMessage = "Could not finish deleting your data. Try again.") }
            }
        }
    }
}

