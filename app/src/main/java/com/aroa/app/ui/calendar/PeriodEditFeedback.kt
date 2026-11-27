package com.aroa.app.ui.calendar

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.aroa.app.R
import com.aroa.app.domain.model.enums.FlowIntensity

internal val FlowIntensity.labelResource: Int
    get() = when (this) {
        FlowIntensity.SPOTTING -> R.string.flow_spotting
        FlowIntensity.LIGHT -> R.string.flow_light
        FlowIntensity.MEDIUM -> R.string.flow_medium
        FlowIntensity.HEAVY -> R.string.flow_heavy
    }

@Composable
internal fun PeriodEditFeedback(state: PeriodEditState, onUndo: () -> Unit) {
    val message = when (state.outcome) {
        PeriodEditOutcome.SAVED -> R.string.period_edit_saved
        PeriodEditOutcome.REMOVED -> R.string.period_edit_removed
        PeriodEditOutcome.UNDONE -> R.string.period_edit_undone
        PeriodEditOutcome.STALE_UNDO -> R.string.period_edit_undo_stale
        PeriodEditOutcome.FAILED -> R.string.period_edit_failed
        null -> return
    }
    Surface(
        modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceVariant
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = stringResource(message),
                modifier = Modifier.weight(1f).padding(vertical = 8.dp).semantics {
                    liveRegion = LiveRegionMode.Polite
                }
            )
            if (state.undo != null) {
                TextButton(onClick = onUndo, enabled = !state.isWriting) {
                    Text(stringResource(R.string.period_edit_undo))
                }
            }
        }
    }
}
