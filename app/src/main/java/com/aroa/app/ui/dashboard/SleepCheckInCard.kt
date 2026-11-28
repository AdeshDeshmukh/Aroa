package com.aroa.app.ui.dashboard

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.aroa.app.R
import com.aroa.app.ui.symptom.SleepDurationEditor
import com.aroa.app.ui.symptom.sleepHoursLabel

private val quickHours = listOf(5.5f, 6.5f, 7.5f, 8.5f)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SleepCheckInCard(
    hours: Float?,
    onSaveHours: (Float?) -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
        ),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(Modifier.fillMaxWidth().padding(16.dp)) {
            Text(
                text = stringResource(R.string.sleep_check_in_title),
                style = MaterialTheme.typography.titleMedium
            )
            Text(
                text = if (hours == null) stringResource(R.string.sleep_hours_unlogged)
                else sleepHoursLabel(hours),
                style = MaterialTheme.typography.bodyMedium
            )
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                quickHours.forEach { value ->
                    FilterChip(
                        selected = hours == value,
                        onClick = { onSaveHours(value) },
                        label = { Text(sleepHoursLabel(value)) }
                    )
                }
            }
            SleepDurationEditor(hours, onSaveHours)
        }
    }
}
