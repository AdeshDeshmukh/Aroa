package com.aroa.app.ui.symptom

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import com.aroa.app.R
import java.text.NumberFormat

@Composable
internal fun SleepDurationEditor(
    currentHours: Float?,
    onSave: (Float?) -> Unit,
    enabled: Boolean = true
) {
    var isOpen by rememberSaveable { mutableStateOf(false) }
    var draft by rememberSaveable { mutableStateOf("") }
    TextButton(
        enabled = enabled,
        onClick = {
            draft = currentHours?.toString().orEmpty()
            isOpen = true
        }
    ) {
        Text(stringResource(if (currentHours == null) R.string.sleep_enter_hours else R.string.sleep_edit_hours))
    }

    if (isOpen) {
        val hours = draft.trim().replace(',', '.').toFloatOrNull()?.takeIf { it in 0f..24f }
        AlertDialog(
            onDismissRequest = { isOpen = false },
            title = { Text(stringResource(R.string.symptoms_sleep_label)) },
            text = {
                Column {
                    OutlinedTextField(
                        value = draft,
                        onValueChange = { draft = it },
                        label = { Text(stringResource(R.string.sleep_hours_range)) },
                        isError = draft.isNotBlank() && hours == null,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true
                    )
                    if (currentHours != null) {
                        TextButton(
                            enabled = enabled,
                            onClick = {
                                onSave(null)
                                isOpen = false
                            }
                        ) { Text(stringResource(R.string.sleep_clear_hours)) }
                    }
                }
            },
            confirmButton = {
                TextButton(
                    enabled = enabled && hours != null,
                    onClick = {
                        hours?.let(onSave)
                        isOpen = false
                    }
                ) { Text(stringResource(R.string.sleep_save_hours)) }
            },
            dismissButton = {
                TextButton(onClick = { isOpen = false }) { Text(stringResource(android.R.string.cancel)) }
            }
        )
    }
}

@Composable
internal fun sleepHoursLabel(hours: Float): String = stringResource(
    R.string.sleep_hours_value,
    NumberFormat.getNumberInstance().apply { maximumFractionDigits = 2 }.format(hours)
)
