package com.aroa.app.ui.dashboard

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bedtime
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aroa.app.R
import com.aroa.app.domain.model.enums.CyclePhase
import com.aroa.app.domain.model.sleep.DailySleepRecord
import com.aroa.app.domain.model.sleep.SleepCycleTrendData
import com.aroa.app.domain.model.sleep.SleepTrendRange
import com.aroa.app.ui.symptom.sleepHoursLabel
import com.aroa.app.ui.theme.AroaRose
import com.aroa.app.ui.theme.CalendarFertileWindow
import com.aroa.app.ui.theme.CalendarFollicular
import com.aroa.app.ui.theme.CalendarLuteal
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SleepCycleTrendCard(
    trendData: SleepCycleTrendData,
    selectedRange: SleepTrendRange,
    onRangeSelected: (SleepTrendRange) -> Unit,
    modifier: Modifier = Modifier
) {
    val records = trendData.records
    val stats = trendData.analysis
    var selectedIndex by remember(records) { mutableStateOf<Int?>(null) }
    var showHistory by remember { mutableStateOf(false) }
    val dateFormatter = remember { DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM) }

    Card(
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
        ),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Bedtime, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                Spacer(Modifier.width(8.dp))
                Text(stringResource(R.string.sleep_trend_title), style = MaterialTheme.typography.titleMedium)
            }
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                SleepTrendRange.entries.forEach { range ->
                    FilterChip(
                        selected = range == selectedRange,
                        onClick = { onRangeSelected(range) },
                        label = { Text(range.label) }
                    )
                }
            }
            Text(
                stringResource(R.string.sleep_trend_coverage, stats.loggedDaysCount, records.size),
                style = MaterialTheme.typography.bodyMedium
            )
            stats.overallAverageHours?.let {
                Text(stringResource(R.string.sleep_trend_average, sleepHoursLabel(it)))
            }

            if (records.isNotEmpty()) {
                SleepBarChart(
                    records = records,
                    selectedIndex = selectedIndex,
                    onBarTapped = { index -> selectedIndex = index.takeUnless { it == selectedIndex } },
                    modifier = Modifier.fillMaxWidth().clearAndSetSemantics {}
                )
                selectedIndex?.let { index ->
                    records.getOrNull(index)?.let { record -> NightRow(record, dateFormatter) }
                }
            }

            stats.phaseSummaries.forEach { (phase, summary) ->
                Text(
                    stringResource(
                        R.string.sleep_trend_phase_average,
                        phaseLabel(phase),
                        sleepHoursLabel(summary.averageHours),
                        summary.loggedDays
                    ),
                    style = MaterialTheme.typography.bodyMedium
                )
            }

            val follicular = stats.phaseSummaries[CyclePhase.FOLLICULAR]
            val luteal = stats.phaseSummaries[CyclePhase.LUTEAL]
            if (follicular != null && follicular.loggedDays >= 3 && luteal != null && luteal.loggedDays >= 3) {
                Text(
                    stringResource(
                        R.string.sleep_trend_phase_comparison,
                        sleepHoursLabel(follicular.averageHours),
                        sleepHoursLabel(luteal.averageHours)
                    ),
                    style = MaterialTheme.typography.bodySmall
                )
            }

            TextButton(onClick = { showHistory = !showHistory }) {
                Text(stringResource(if (showHistory) R.string.sleep_trend_hide_history else R.string.sleep_trend_show_history))
            }
            if (showHistory) {
                records.forEach { record -> NightRow(record, dateFormatter) }
            }
        }
    }
}

@Composable
private fun NightRow(record: DailySleepRecord, formatter: DateTimeFormatter) {
    val hours = record.hours?.let { sleepHoursLabel(it) } ?: stringResource(R.string.sleep_hours_unlogged)
    Text(
        stringResource(R.string.sleep_trend_history_row, record.date.format(formatter), hours, phaseLabel(record.phase)),
        style = MaterialTheme.typography.bodyMedium
    )
}

@Composable
private fun phaseLabel(phase: CyclePhase): String = stringResource(
    when (phase) {
        CyclePhase.MENSTRUAL -> R.string.sleep_trend_menstrual
        CyclePhase.FOLLICULAR -> R.string.sleep_trend_estimated_follicular
        CyclePhase.OVULATORY -> R.string.sleep_trend_estimated_ovulatory
        CyclePhase.LUTEAL -> R.string.sleep_trend_estimated_luteal
        CyclePhase.UNKNOWN -> R.string.sleep_trend_unknown_phase
    }
)

@Composable
private fun SleepBarChart(
    records: List<DailySleepRecord>,
    selectedIndex: Int?,
    onBarTapped: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val outlineColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)

    Column(modifier = modifier) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(105.dp)
                .pointerInput(records) {
                    detectTapGestures { offset ->
                        val barSlotWidth = size.width / records.size
                        val tappedIndex = (offset.x / barSlotWidth).toInt().coerceIn(0, records.size - 1)
                        onBarTapped(tappedIndex)
                    }
                }
        ) {
            val count = records.size
            val barSlotWidth = size.width / count
            val chartTop = 10f
            val chartBottom = size.height - 4f
            val chartHeight = chartBottom - chartTop
            val maxScaleHours = (records.mapNotNull { it.hours }.maxOrNull() ?: 0f).coerceAtLeast(10f)

            // Draw Bars
            records.forEachIndexed { i, record ->
                val slotLeft = i * barSlotWidth
                val barWidth = (barSlotWidth * 0.55f).coerceAtMost(24.dp.toPx())
                val barLeft = slotLeft + (barSlotWidth - barWidth) / 2f

                val hours = record.hours ?: 0f
                val barFillHeight = ((hours / maxScaleHours) * chartHeight).coerceAtLeast(3.dp.toPx())
                val barTop = chartBottom - barFillHeight

                val barColor = when (record.phase) {
                    CyclePhase.FOLLICULAR -> CalendarFollicular
                    CyclePhase.LUTEAL -> CalendarLuteal
                    CyclePhase.OVULATORY -> CalendarFertileWindow
                    CyclePhase.MENSTRUAL -> AroaRose
                    else -> Color(0xFFC4B5BD)
                }

                val isSelected = selectedIndex == i

                if (record.hours != null) {
                    // Solid Color Rounded Bar
                    drawRoundRect(
                        color = if (isSelected) barColor else barColor.copy(alpha = 0.85f),
                        topLeft = Offset(barLeft, barTop),
                        size = Size(barWidth, barFillHeight),
                        cornerRadius = CornerRadius(barWidth / 2f, barWidth / 2f)
                    )

                    if (isSelected) {
                        drawRoundRect(
                            color = Color.White,
                            topLeft = Offset(barLeft - 2f, barTop - 2f),
                            size = Size(barWidth + 4f, barFillHeight + 4f),
                            cornerRadius = CornerRadius((barWidth + 4f) / 2f, (barWidth + 4f) / 2f),
                            style = androidx.compose.ui.graphics.drawscope.Stroke(width = 2.dp.toPx())
                        )
                    }
                } else {
                    // Empty Logged Placeholder Pill
                    drawRoundRect(
                        color = outlineColor,
                        topLeft = Offset(barLeft, chartBottom - 8.dp.toPx()),
                        size = Size(barWidth, 8.dp.toPx()),
                        cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        // Day of Week Label Row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceAround
        ) {
            records.forEach { record ->
                Text(
                    text = record.dayLabel.take(1),
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = 11.sp,
                        fontWeight = if (record.isToday) FontWeight.Bold else FontWeight.Medium,
                        color = if (record.isToday) AroaRose else MaterialTheme.colorScheme.outline
                    ),
                    modifier = Modifier.weight(1f),
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center
                )
            }
        }
    }
}
