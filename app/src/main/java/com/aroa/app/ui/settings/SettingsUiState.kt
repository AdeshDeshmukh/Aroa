package com.aroa.app.ui.settings

import com.aroa.app.domain.model.enums.TemperatureUnit
import com.aroa.app.domain.model.enums.TrackingMode

data class SettingsUiState(
    val themeMode: String = "SYSTEM",
    val lutealPhaseLength: Int = 14,
    val temperatureUnit: TemperatureUnit = TemperatureUnit.CELSIUS,
    val discreetNotifications: Boolean = true,
    val useBiometricLock: Boolean = false,
    val authMode: String = "GUEST",
    val userEmail: String = "",
    val cloudBackupEnabled: Boolean = false,
    val lastCloudBackupTimestamp: Long = 0L,
    val isPillTrackerEnabled: Boolean = false,
    val pillPackCurrentDay: Int = 1,
    val isPillTakenToday: Boolean = false,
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
    val isExporting: Boolean = false,
    val exportedJson: String? = null,
    val isImporting: Boolean = false,
    val importSuccessMessage: String? = null,
    val showDeleteConfirmDialog: Boolean = false,
    val isDeleting: Boolean = false,
    val isDataDeleted: Boolean = false,
    val errorMessage: String? = null
)

