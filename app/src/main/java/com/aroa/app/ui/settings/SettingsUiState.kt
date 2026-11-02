package com.aroa.app.ui.settings

import com.aroa.app.domain.model.enums.TemperatureUnit

data class SettingsUiState(
    val themeMode: String = "SYSTEM",
    val lutealPhaseLength: Int = 14,
    val temperatureUnit: TemperatureUnit = TemperatureUnit.CELSIUS,
    val discreetNotifications: Boolean = true,
    val useBiometricLock: Boolean = false,
    val isExporting: Boolean = false,
    val exportedJson: String? = null,
    val showDeleteConfirmDialog: Boolean = false,
    val isDeleting: Boolean = false,
    val isDataDeleted: Boolean = false,
    val errorMessage: String? = null
)

