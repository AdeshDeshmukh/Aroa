package com.aroa.app.ui.common

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.annotation.StringRes
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.aroa.app.R
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private enum class DatabaseAccess { OPENING, READY, UNAVAILABLE }

@Composable
internal fun DatabaseRecoveryGate(
    openDatabase: suspend () -> Unit,
    @StringRes failureTitle: Int = R.string.database_recovery_title,
    @StringRes failureMessage: Int = R.string.database_recovery_message,
    @StringRes progressMessage: Int? = null,
    content: @Composable () -> Unit
) {
    var access by remember { mutableStateOf(DatabaseAccess.OPENING) }
    var attempt by remember { mutableIntStateOf(0) }

    LaunchedEffect(attempt) {
        access = try {
            withContext(Dispatchers.IO) { openDatabase() }
            DatabaseAccess.READY
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            DatabaseAccess.UNAVAILABLE
        }
    }

    if (access == DatabaseAccess.READY) {
        content()
    } else {
        Column(
            modifier = Modifier.fillMaxSize().padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterVertically)
        ) {
            if (access == DatabaseAccess.OPENING) {
                CircularProgressIndicator()
                progressMessage?.let { Text(stringResource(it)) }
            } else {
                Text(
                    text = stringResource(failureTitle),
                    style = MaterialTheme.typography.titleLarge
                )
                Text(text = stringResource(failureMessage))
                Button(onClick = {
                    access = DatabaseAccess.OPENING
                    attempt++
                }) {
                    Text(text = stringResource(R.string.database_recovery_retry))
                }
            }
        }
    }
}
