package com.aroa.app.ui.calendar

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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Today
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.aroa.app.R
import com.aroa.app.ui.symptom.SymptomLogSheet
import com.aroa.app.ui.symptom.SymptomViewModel
import com.aroa.app.ui.theme.AroaRose
import com.aroa.app.ui.theme.CalendarFertileWindow
import com.aroa.app.ui.theme.CalendarFollicular
import com.aroa.app.ui.theme.CalendarLuteal
import org.koin.compose.viewmodel.koinViewModel
import java.time.format.TextStyle
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CalendarScreen(
    modifier: Modifier = Modifier,
    viewModel: CalendarViewModel = koinViewModel(),
    symptomViewModel: SymptomViewModel = koinViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val periodEdit by viewModel.periodEdits.collectAsStateWithLifecycle()
    val symptomUiState by symptomViewModel.uiState.collectAsStateWithLifecycle()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val dayDetailSheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val symptomSheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var isSymptomSheetOpen by remember { mutableStateOf(false) }

    val monthDisplayName = uiState.currentYearMonth.month.getDisplayName(TextStyle.FULL, Locale.getDefault())
    val monthTitle = "$monthDisplayName ${uiState.currentYearMonth.year}"

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp)
    ) {
        if (!uiState.isPeriodLogSheetOpen) PeriodEditFeedback(periodEdit, viewModel::onUndoPeriodEdit)

        // Month Navigation Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = monthTitle,
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = viewModel::onPreviousMonth) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = stringResource(R.string.calendar_previous_month)
                    )
                }

                OutlinedButton(
                    onClick = viewModel::onJumpToToday,
                    modifier = Modifier.height(36.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Today,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.size(4.dp))
                    Text(
                        text = stringResource(R.string.calendar_jump_today),
                        style = MaterialTheme.typography.labelMedium
                    )
                }

                IconButton(onClick = viewModel::onNextMonth) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                        contentDescription = stringResource(R.string.calendar_next_month)
                    )
                }
            }
        }

        // Calendar Month Grid
        MonthCalendarGrid(
            yearMonth = uiState.currentYearMonth,
            daysMap = uiState.daysMap,
            selectedDate = uiState.selectedDate,
            onDayClick = viewModel::onDateSelected
        )

        Spacer(modifier = Modifier.height(12.dp))

        // Phase Legend Row (Female Psychology Graded)
        CyclePhaseLegend(isFertilitySuppressed = uiState.isFertilitySuppressed)

        Spacer(modifier = Modifier.height(16.dp))

        // Selected Day Detail Summary Card
        DayDetailCard(
            date = uiState.selectedDate,
            cycleDayNumber = uiState.selectedDayCycleNumber,
            flowIntensity = uiState.selectedDayPeriod?.flowIntensity,
            onLogFlowClick = viewModel::onOpenLogSheet,
            onLogSymptomsClick = {
                symptomViewModel.onDateSelected(uiState.selectedDate)
                isSymptomSheetOpen = true
            }
        )

        Spacer(modifier = Modifier.height(16.dp))
    }

    // Modal Bottom Sheet for Day Detail & Hormonal Insights
    if (uiState.isDayDetailSheetOpen) {
        DayDetailSheet(
            date = uiState.selectedDate,
            cycleDayNumber = uiState.selectedDayCycleNumber,
            cyclePhase = uiState.selectedDayPhase,
            flowIntensity = uiState.selectedDayPeriod?.flowIntensity,
            isOvulationDay = uiState.selectedDayIsOvulation,
            isFertileWindow = uiState.selectedDayIsFertile,
            isFertilitySuppressed = uiState.isFertilitySuppressed,
            sheetState = dayDetailSheetState,
            onLogFlowClick = viewModel::onOpenLogSheet,
            onLogSymptomsClick = {
                viewModel.onDismissDayDetailSheet()
                symptomViewModel.onDateSelected(uiState.selectedDate)
                isSymptomSheetOpen = true
            },
            onDismiss = viewModel::onDismissDayDetailSheet
        )
    }

    // Modal Bottom Sheet for Period Logging
    if (uiState.isPeriodLogSheetOpen) {
        PeriodLogSheet(
            date = uiState.selectedDate,
            initialIntensity = uiState.selectedDayPeriod?.flowIntensity,
            sheetState = sheetState,
            onSave = viewModel::onSavePeriodLog,
            onRemove = viewModel::onRemovePeriodLog,
            onDismiss = viewModel::onDismissLogSheet,
            isSaving = periodEdit.isWriting,
            saveFailed = periodEdit.outcome == PeriodEditOutcome.FAILED
        )
    }

    // Modal Bottom Sheet for Symptom Logging
    if (isSymptomSheetOpen) {
        SymptomLogSheet(
            date = uiState.selectedDate,
            uiState = symptomUiState,
            sheetState = symptomSheetState,
            onToggleSymptom = symptomViewModel::onToggleSymptom,
            onNotesChanged = symptomViewModel::onNotesChanged,
            onIncrementWater = symptomViewModel::onIncrementWater,
            onDecrementWater = symptomViewModel::onDecrementWater,
            onSleepHoursChanged = symptomViewModel::onSleepHoursChanged,
            onBbtChanged = symptomViewModel::onBbtChanged,
            onDismiss = {
                symptomViewModel.saveVitals()
                isSymptomSheetOpen = false
            }
        )
    }

    // Short Cycle Warning Confirmation Dialog
    periodEdit.pending?.let { pending ->
        ShortCycleWarningDialog(
            daysElapsed = pending.daysElapsed,
            onConfirm = viewModel::onConfirmShortCycle,
            onLogSpotting = viewModel::onLogSpotting,
            isSaving = periodEdit.isWriting,
            onDismiss = viewModel::onDismissShortCycleWarning
        )
    }
}

@Composable
fun CyclePhaseLegend(
    isFertilitySuppressed: Boolean,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically
    ) {
        LegendItem(color = AroaRose, label = "Period")
        if (!isFertilitySuppressed) {
            LegendItem(color = CalendarFertileWindow, label = "Fertile / Peak")
        }
        LegendItem(color = CalendarFollicular, label = "Follicular")
        LegendItem(color = CalendarLuteal, label = "Luteal")
    }
}

@Composable
private fun LegendItem(
    color: Color,
    label: String,
    modifier: Modifier = Modifier
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        modifier = modifier
    ) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .background(color, CircleShape)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.outline
        )
    }
}
