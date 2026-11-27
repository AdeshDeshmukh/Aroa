package com.aroa.app.ui.settings

import com.aroa.app.domain.model.enums.TemperatureUnit
import com.aroa.app.domain.model.enums.TrackingMode
import java.time.LocalDate

enum class HealthDataExportResult { SAVED, FAILED, BACKUP_SAVED, BACKUP_FAILED }

data class SettingsUiState(
    val themeMode: String = "SYSTEM",
    val lutealPhaseLength: Int = 14,
    val temperatureUnit: TemperatureUnit = TemperatureUnit.CELSIUS,
    val discreetNotifications: Boolean = true,
    val useBiometricLock: Boolean = false,
    val isPillTrackerEnabled: Boolean = false,
    val pillPackCurrentDay: Int = 1,
    val isPillTakenToday: Boolean = false,
    val pillStatusDate: LocalDate? = null,
    val hasPillPackStarted: Boolean = false,
    val suppressFertilityEstimates: Boolean = false,
    val trackingMode: TrackingMode = TrackingMode.MENSTRUAL,
    val pregnancyLmpDate: String = "",
    val pregnancyDueDate: String = "",
    val postpartumDeliveryDate: String = "",
    val isExporting: Boolean = false,
    val exportedJson: String? = null,
    val exportPickerPending: Boolean = false,
    val encryptedExport: Boolean = false,
    val exportResult: HealthDataExportResult? = null,
    val isImporting: Boolean = false,
    val importNeedsPassword: Boolean = false,
    val importSuccessMessage: String? = null,
    val showDeleteConfirmDialog: Boolean = false,
    val isDeleting: Boolean = false,
    val isDataDeleted: Boolean = false,
    val errorMessage: String? = null
) {
    val transferInProgress: Boolean
        get() = isExporting || isImporting || exportedJson != null || encryptedExport || importNeedsPassword
}

