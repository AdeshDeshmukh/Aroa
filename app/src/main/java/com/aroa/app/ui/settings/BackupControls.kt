package com.aroa.app.ui.settings

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.aroa.app.R

internal val LocalBackupFileAccess = compositionLocalOf { false }

@Composable
internal fun ConsumeSelectedBackupFile(selectedFile: Uri?, consume: (Uri) -> Unit) {
    val mayOpenFile = LocalBackupFileAccess.current
    LaunchedEffect(mayOpenFile, selectedFile) {
        if (mayOpenFile && selectedFile != null) consume(selectedFile)
    }
}

@Composable
internal fun BackupRestoreButton(
    state: SettingsUiState,
    viewModel: SettingsViewModel,
    modifier: Modifier = Modifier,
    fromSetup: Boolean = false
) {
    val resolver = LocalContext.current.applicationContext.contentResolver
    var selectedFile by rememberSaveable { mutableStateOf<Uri?>(null) }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        selectedFile = uri
    }
    ConsumeSelectedBackupFile(selectedFile) { uri ->
        selectedFile = null
        viewModel.readBackup { resolver.openInputStream(uri) }
    }
    OutlinedButton(
        onClick = { picker.launch(arrayOf("*/*")) },
        enabled = !state.transferInProgress && !state.isDeleting,
        modifier = modifier.fillMaxWidth()
    ) {
        Text(stringResource(if (state.isImporting) R.string.backup_restoring else R.string.action_import_data))
    }

    when {
        state.importNeedsPassword -> BackupPasswordDialog(
            creating = false,
            busy = state.isImporting,
            error = state.errorMessage,
            onDismiss = {
                viewModel.cancelBackupPassword()
                viewModel.clearErrorMessage()
            },
            onConfirm = viewModel::unlockBackup
        )
        fromSetup && state.importSuccessMessage != null -> AlertDialog(
            onDismissRequest = {},
            title = { Text(stringResource(R.string.import_backup_success_title)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(state.importSuccessMessage)
                    Text(stringResource(R.string.backup_setup_preferences))
                    state.errorMessage?.let { Text(it, color = MaterialTheme.colorScheme.error) }
                }
            },
            confirmButton = {
                TextButton(onClick = viewModel::completeSetupAfterRestore, enabled = !state.isImporting) {
                    Text(stringResource(R.string.backup_finish_setup))
                }
            }
        )
        fromSetup && state.errorMessage != null -> AlertDialog(
            onDismissRequest = viewModel::clearErrorMessage,
            title = { Text(stringResource(R.string.action_import_data)) },
            text = { Text(state.errorMessage) },
            confirmButton = {
                TextButton(onClick = viewModel::clearErrorMessage) {
                    Text(stringResource(R.string.action_confirm))
                }
            }
        )
    }
}

@Composable
internal fun BackupPasswordDialog(
    creating: Boolean,
    busy: Boolean = false,
    error: String? = null,
    onDismiss: () -> Unit,
    onConfirm: (CharArray) -> Unit
) {
    var password by remember { mutableStateOf("") }
    var confirmation by remember { mutableStateOf("") }
    val passwordMatches = password == confirmation
    AlertDialog(
        onDismissRequest = { if (!busy) onDismiss() },
        title = { Text(stringResource(if (creating) R.string.backup_create_title else R.string.backup_unlock_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (creating) Text(stringResource(R.string.backup_password_help))
                BackupPasswordField(
                    label = stringResource(R.string.backup_password), value = password,
                    onChange = { password = it }, enabled = !busy
                )
                if (creating) {
                    BackupPasswordField(
                        label = stringResource(R.string.backup_password_repeat), value = confirmation,
                        onChange = { confirmation = it }, enabled = !busy
                    )
                    if (confirmation.isNotEmpty() && !passwordMatches) {
                        Text(stringResource(R.string.backup_password_mismatch), color = MaterialTheme.colorScheme.error)
                    }
                }
                error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    val secret = password.toCharArray()
                    password = ""
                    confirmation = ""
                    onConfirm(secret)
                },
                enabled = !busy && password.isNotBlank() && (!creating || (password.length >= 12 && passwordMatches))
            ) {
                Text(stringResource(if (creating) R.string.backup_action_create else R.string.backup_action_restore))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !busy) { Text(stringResource(R.string.action_cancel)) }
        }
    )
}

@Composable
private fun BackupPasswordField(label: String, value: String, onChange: (String) -> Unit, enabled: Boolean) {
    OutlinedTextField(
        value = value,
        onValueChange = { if (it.length <= 256) onChange(it) },
        label = { Text(label) },
        modifier = Modifier.fillMaxWidth(),
        enabled = enabled,
        singleLine = true,
        visualTransformation = PasswordVisualTransformation(),
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password)
    )
}
