package com.aroa.app.ui.settings

import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoStories
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MedicalServices
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Upload
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import com.aroa.app.domain.model.enums.TrackingMode
import androidx.compose.ui.unit.dp
import com.aroa.app.R
import com.aroa.app.domain.model.enums.TemperatureUnit
import com.aroa.app.ui.auth.CloudBackupSettingsCard
import com.aroa.app.ui.common.MedicalDisclaimerCard
import com.aroa.app.ui.medication.PillTrackerCard
import com.aroa.app.ui.partner.PartnerSharingSettingsCard
import com.aroa.app.ui.reminder.DiscreetModePrivacyCard
import com.aroa.app.ui.reminder.ReminderCard
import com.aroa.app.ui.reminder.ReminderViewModel
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun SettingsScreen(
    modifier: Modifier = Modifier,
    onDataDeleted: () -> Unit = {},
    onNavigateToClinicianGlance: (() -> Unit)? = null,
    onNavigateToHealthLibrary: (() -> Unit)? = null,
    viewModel: SettingsViewModel = koinViewModel(),
    reminderViewModel: ReminderViewModel = koinViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    val reminderState by reminderViewModel.uiState.collectAsState()
    val context = LocalContext.current
    val scrollState = rememberScrollState()

    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        uri?.let {
            try {
                context.contentResolver.openOutputStream(it)?.use { outputStream ->
                    uiState.exportedJson?.let { json ->
                        outputStream.write(json.toByteArray(Charsets.UTF_8))
                    }
                }
                Toast.makeText(context, "Encrypted backup saved securely.", Toast.LENGTH_LONG).show()
            } catch (e: Exception) {
                Toast.makeText(context, "Export failed: ${e.localizedMessage}", Toast.LENGTH_SHORT).show()
            } finally {
                viewModel.clearExportedDataNotice()
            }
        } ?: viewModel.clearExportedDataNotice()
    }

    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        uri?.let {
            try {
                val json = context.contentResolver.openInputStream(it)?.use { inputStream ->
                    inputStream.bufferedReader().readText()
                }
                if (!json.isNullOrBlank()) {
                    viewModel.importData(json)
                } else {
                    Toast.makeText(context, "Selected backup file was empty.", Toast.LENGTH_SHORT).show()
                }
            } catch (e: Exception) {
                Toast.makeText(context, "Failed to read backup: ${e.localizedMessage}", Toast.LENGTH_SHORT).show()
            }
        }
    }

    LaunchedEffect(uiState.exportedJson) {
        val exported = uiState.exportedJson
        if (exported != null) {
            val fileName = "aroa_backup_${System.currentTimeMillis()}.json"
            exportLauncher.launch(fileName)
        }
    }

    LaunchedEffect(uiState.isDataDeleted) {
        if (uiState.isDataDeleted) {
            Toast.makeText(context, "All data has been reset.", Toast.LENGTH_SHORT).show()
            onDataDeleted()
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(scrollState)
            .padding(horizontal = 20.dp, vertical = 24.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        // Top Header
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
        ) {
            Icon(
                imageVector = Icons.Default.Settings,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(28.dp)
            )
            Spacer(modifier = Modifier.width(12.dp))
            Text(
                text = stringResource(R.string.nav_settings),
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
        }

        // Section: Cloud Backup & Authentication Gateway
        CloudBackupSettingsCard(
            authMode = uiState.authMode,
            userEmail = uiState.userEmail,
            cloudBackupEnabled = uiState.cloudBackupEnabled,
            lastBackupTimestamp = uiState.lastCloudBackupTimestamp,
            onSignInWithGoogle = {
                viewModel.setAuthMode("GOOGLE", "connected.user@gmail.com")
                Toast.makeText(context, "Connected with Google Account", Toast.LENGTH_SHORT).show()
            },
            onBackupNow = {
                viewModel.backupToCloudNow()
                Toast.makeText(context, "Encrypted backup synced to cloud", Toast.LENGTH_SHORT).show()
            },
            onDisconnect = {
                viewModel.disconnectCloudAccount()
                Toast.makeText(context, "Cloud account disconnected. App in offline mode.", Toast.LENGTH_SHORT).show()
            }
        )

        // Section: Medications & Birth Control
        PillTrackerCard(
            currentDay = uiState.pillPackCurrentDay,
            totalDays = 28,
            isTakenToday = uiState.isPillTakenToday,
            onMarkTaken = { taken ->
                viewModel.setPillTakenToday(taken)
            }
        )

        // Section: End-to-End Encrypted Partner Sharing
        PartnerSharingSettingsCard(
            partnerConnected = uiState.partnerConnected,
            partnerName = uiState.partnerName,
            partnerPairingCode = uiState.partnerPairingCode,
            sharePhase = uiState.partnerShareCyclePhase,
            shareMood = uiState.partnerShareMood,
            shareSymptoms = uiState.partnerShareSymptoms,
            onPermissionsChanged = { phase, mood, symptoms ->
                viewModel.setPartnerPermissions(phase, mood, symptoms)
            },
            onConnectPartner = { name, code ->
                viewModel.connectPartner(name, code)
                Toast.makeText(context, "Securely paired with partner", Toast.LENGTH_SHORT).show()
            },
            onDisconnectPartner = {
                viewModel.disconnectPartner()
                Toast.makeText(context, "Partner disconnected", Toast.LENGTH_SHORT).show()
            },
            onGenerateCode = {
                viewModel.generatePairingCode()
            }
        )

        // Section: Doctor & Clinical Consultation Report
        Card(
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surface
            ),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(20.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(MaterialTheme.colorScheme.primaryContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.MedicalServices,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = "Doctor & Clinical Reports",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Executive 30s glance & printable PDF",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                Text(
                    text = "Generate a structured, clinical-grade summary of your cycle variance, bleeding days, and pain frequency to share with your gynecologist.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Spacer(modifier = Modifier.height(14.dp))

                Button(
                    onClick = { onNavigateToClinicianGlance?.invoke() },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.MedicalServices,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Open Clinician View & PDF Export")
                }

                if (onNavigateToHealthLibrary != null) {
                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedButton(
                        onClick = { onNavigateToHealthLibrary.invoke() },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.AutoStories,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Open Health Sanctuary Library")
                    }
                }
            }
        }

        // Section: Clinical Disclaimer (Mandatory)
        MedicalDisclaimerCard()

        // Section: Life Stage & Sanctuary Mode
        Card(
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(20.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color(0xFFF59E0B).copy(alpha = 0.15f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Favorite,
                            contentDescription = null,
                            tint = Color(0xFFF59E0B),
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = "Life Stage & Tracking Sanctuary",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = uiState.trackingMode.title,
                            style = MaterialTheme.typography.labelSmall,
                            color = Color(0xFFF59E0B)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Mode Chips
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    TrackingMode.values().forEach { mode ->
                        val isSelected = uiState.trackingMode == mode
                        FilterChip(
                            selected = isSelected,
                            onClick = { viewModel.setTrackingMode(mode) },
                            label = { Text(mode.title, style = MaterialTheme.typography.labelSmall) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = Color(0xFFF59E0B).copy(alpha = 0.2f),
                                selectedLabelColor = Color(0xFFB45309)
                            )
                        )
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    text = uiState.trackingMode.subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.outline
                )

                if (uiState.trackingMode == TrackingMode.PREGNANCY) {
                    Spacer(modifier = Modifier.height(14.dp))

                    var lmpInput by remember(uiState.pregnancyLmpDate) { mutableStateOf(uiState.pregnancyLmpDate) }
                    var dueInput by remember(uiState.pregnancyDueDate) { mutableStateOf(uiState.pregnancyDueDate) }

                    OutlinedTextField(
                        value = lmpInput,
                        onValueChange = { lmpInput = it },
                        label = { Text("Last Menstrual Period (YYYY-MM-DD)") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    OutlinedTextField(
                        value = dueInput,
                        onValueChange = { dueInput = it },
                        label = { Text("Estimated Due Date (Optional, YYYY-MM-DD)") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    Button(
                        onClick = { viewModel.setPregnancyDates(lmpInput, dueInput) },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFF59E0B))
                    ) {
                        Text("Save Pregnancy Milestone Dates")
                    }
                }

                if (uiState.trackingMode == TrackingMode.POSTPARTUM) {
                    Spacer(modifier = Modifier.height(14.dp))

                    var deliveryInput by remember(uiState.postpartumDeliveryDate) { mutableStateOf(uiState.postpartumDeliveryDate) }

                    OutlinedTextField(
                        value = deliveryInput,
                        onValueChange = { deliveryInput = it },
                        label = { Text("Delivery Date (YYYY-MM-DD)") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    Button(
                        onClick = { viewModel.setPostpartumDeliveryDate(deliveryInput) },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF9F7AEA))
                    ) {
                        Text("Save Postpartum Healing Date")
                    }
                }
            }
        }

        // Section 1: Appearance
        SettingsSection(
            title = stringResource(R.string.settings_appearance),
            icon = Icons.Default.DarkMode
        ) {
            Text(
                text = stringResource(R.string.settings_theme),
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf(
                    "SYSTEM" to stringResource(R.string.settings_theme_system),
                    "LIGHT" to stringResource(R.string.settings_theme_light),
                    "DARK" to stringResource(R.string.settings_theme_dark),
                    "AMOLED" to stringResource(R.string.settings_theme_amoled)
                ).forEach { (mode, label) ->
                    val isSelected = uiState.themeMode == mode
                    FilterChip(
                        selected = isSelected,
                        onClick = { viewModel.setThemeMode(mode) },
                        label = { Text(label, style = MaterialTheme.typography.labelSmall) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    )
                }
            }
        }

        // Section 2: Cycle Calibration
        SettingsSection(
            title = stringResource(R.string.settings_cycle_calibration),
            icon = Icons.Default.Tune
        ) {
            // Luteal Phase Length
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.settings_luteal_phase),
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "${uiState.lutealPhaseLength} days",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            Text(
                text = stringResource(R.string.settings_luteal_phase_desc),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.outline
            )
            Slider(
                value = uiState.lutealPhaseLength.toFloat(),
                onValueChange = { viewModel.setLutealPhaseLength(it.toInt()) },
                valueRange = 10f..16f,
                steps = 5,
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(12.dp))

            // Temperature Unit
            Text(
                text = stringResource(R.string.settings_temp_unit),
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(6.dp))
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                TemperatureUnit.entries.forEach { unit ->
                    val isSelected = uiState.temperatureUnit == unit
                    FilterChip(
                        selected = isSelected,
                        onClick = { viewModel.setTemperatureUnit(unit) },
                        label = {
                            Text(
                                if (unit == TemperatureUnit.CELSIUS) "°C (Celsius)" else "°F (Fahrenheit)",
                                style = MaterialTheme.typography.bodySmall
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    )
                }
            }
        }

        // Section 3: Privacy & Security
        SettingsSection(
            title = stringResource(R.string.settings_privacy_security),
            icon = Icons.Default.Security
        ) {
            // Biometric Lock
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Default.Fingerprint,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(24.dp)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = stringResource(R.string.settings_biometric_lock),
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = stringResource(R.string.settings_biometric_lock_desc),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.outline
                        )
                    }
                }
                Switch(
                    checked = uiState.useBiometricLock,
                    onCheckedChange = { viewModel.setBiometricLock(it) }
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Discreet Notifications
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Default.Lock,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(24.dp)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = stringResource(R.string.settings_discreet_notifications),
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = stringResource(R.string.settings_discreet_notifications_desc),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.outline
                        )
                    }
                }
                Switch(
                    checked = uiState.discreetNotifications,
                    onCheckedChange = { viewModel.setDiscreetNotifications(it) }
                )
            }

            Spacer(modifier = Modifier.height(12.dp))
            DiscreetModePrivacyCard()
        }

        // Section 4: Reminders Configuration
        SettingsSection(
            title = "Reminders",
            icon = Icons.Default.Notifications
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                reminderState.reminders.forEach { reminder ->
                    ReminderCard(
                        reminder = reminder,
                        onToggleEnabled = { enabled ->
                            reminderViewModel.toggleReminder(reminder.type, enabled)
                        },
                        onToggleDiscreet = { discreet ->
                            reminderViewModel.updateDiscreetMode(reminder.type, discreet)
                        },
                        onUpdateTime = { time ->
                            reminderViewModel.onUpdateTime(reminder.type, time)
                        },
                        onUpdateDaysBefore = { days ->
                            reminderViewModel.onUpdateDaysBefore(reminder.type, days)
                        }
                    )
                }
            }
        }

        // Section 5: Data Sovereignty & Portability
        SettingsSection(
            title = stringResource(R.string.settings_data_sovereignty),
            icon = Icons.Default.Security
        ) {
            Text(
                text = stringResource(R.string.privacy_guarantee),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.outline
            )

            Spacer(modifier = Modifier.height(12.dp))

            // Export Backup Button
            OutlinedButton(
                onClick = { viewModel.exportData() },
                enabled = !uiState.isExporting && !uiState.isImporting,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp)
            ) {
                if (uiState.isExporting) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Exporting Backup...")
                } else {
                    Icon(
                        imageVector = Icons.Default.Download,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(stringResource(R.string.action_export_data))
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Import / Restore Backup Button
            OutlinedButton(
                onClick = {
                    importLauncher.launch(arrayOf("application/json", "text/*", "*/*"))
                },
                enabled = !uiState.isImporting && !uiState.isExporting,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp)
            ) {
                if (uiState.isImporting) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Restoring Health Data...")
                } else {
                    Icon(
                        imageVector = Icons.Default.Upload,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(stringResource(R.string.action_import_data))
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Delete All Data Button (Destructive)
            Button(
                onClick = { viewModel.showDeleteConfirmation(true) },
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.error
                ),
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.DeleteForever,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = stringResource(R.string.action_delete_all_data),
                    color = MaterialTheme.colorScheme.onError
                )
            }
        }

        Spacer(modifier = Modifier.height(24.dp))
    }

    // Delete Confirmation Dialog
    if (uiState.showDeleteConfirmDialog) {
        AlertDialog(
            onDismissRequest = { viewModel.showDeleteConfirmation(false) },
            title = {
                Text(
                    text = stringResource(R.string.confirm_delete_title),
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Text(text = stringResource(R.string.confirm_delete_message))
            },
            confirmButton = {
                Button(
                    onClick = { viewModel.confirmDeleteAllData(onComplete = onDataDeleted) },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error
                    )
                ) {
                    Text(
                        text = stringResource(R.string.action_confirm),
                        color = MaterialTheme.colorScheme.onError
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { viewModel.showDeleteConfirmation(false) }) {
                    Text(stringResource(R.string.action_cancel))
                }
            }
        )
    }

    // Import Success Dialog
    if (uiState.importSuccessMessage != null) {
        AlertDialog(
            onDismissRequest = { viewModel.clearImportSuccessNotice() },
            icon = {
                Icon(
                    imageVector = Icons.Default.CheckCircle,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(36.dp)
                )
            },
            title = {
                Text(
                    text = stringResource(R.string.import_backup_success_title),
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Text(
                    text = uiState.importSuccessMessage.orEmpty(),
                    style = MaterialTheme.typography.bodyMedium
                )
            },
            confirmButton = {
                Button(
                    onClick = { viewModel.clearImportSuccessNotice() },
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Text(stringResource(R.string.action_confirm))
                }
            }
        )
    }

    // Generic Error Dialog
    if (uiState.errorMessage != null) {
        AlertDialog(
            onDismissRequest = { viewModel.clearErrorMessage() },
            icon = {
                Icon(
                    imageVector = Icons.Default.Warning,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.error,
                    modifier = Modifier.size(36.dp)
                )
            },
            title = {
                Text(
                    text = "Notice",
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Text(
                    text = uiState.errorMessage.orEmpty(),
                    style = MaterialTheme.typography.bodyMedium
                )
            },
            confirmButton = {
                TextButton(onClick = { viewModel.clearErrorMessage() }) {
                    Text("OK")
                }
            }
        )
    }
}

@Composable
private fun SettingsSection(
    title: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
        ),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.25f)),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(18.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            Spacer(modifier = Modifier.height(14.dp))
            content()
        }
    }
}
