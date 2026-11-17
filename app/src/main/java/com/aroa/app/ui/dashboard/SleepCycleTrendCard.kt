package com.aroa.app.ui.dashboard

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bedtime
import androidx.compose.material.icons.filled.Info
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aroa.app.domain.model.enums.CyclePhase
import com.aroa.app.domain.model.sleep.DailySleepRecord
import com.aroa.app.domain.model.sleep.SleepCycleTrendData
import com.aroa.app.domain.model.sleep.SleepTrendRange
import com.aroa.app.ui.theme.AroaRose
import com.aroa.app.ui.theme.CalendarFertileWindow
import com.aroa.app.ui.theme.CalendarFollicular
import com.aroa.app.ui.theme.CalendarLuteal
import java.util.Locale

@Composable
fun SleepCycleTrendCard(
    trendData: SleepCycleTrendData,
    selectedRange: SleepTrendRange,
    onRangeSelected: (SleepTrendRange) -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedRecordIndex by remember { mutableStateOf<Int?>(null) }
    val selectedRecord = selectedRecordIndex?.let { trendData.records.getOrNull(it) }

    Card(
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
        ),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.secondary.copy(alpha = 0.15f),
                        modifier = Modifier.size(38.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.Bedtime,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.width(10.dp))

                    Column {
                        Text(
                            text = "Sleep & Cycle Rhythms",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Hormonal rest architecture",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.outline
                        )
                    }
                }

                // 7D / 14D Toggle Pills
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(MaterialTheme.colorScheme.surface)
                        .padding(2.dp)
                ) {
                    SleepTrendRange.values().forEach { range ->
                        val isSelected = range == selectedRange
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (isSelected) AroaRose else Color.Transparent)
                                .clickable { onRangeSelected(range) }
                                .padding(horizontal = 8.dp, vertical = 4.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = range.label,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                color = if (isSelected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Stat Summary Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom
            ) {
                Row(verticalAlignment = Alignment.Bottom) {
                    val avgStr = if (trendData.analysis.overallAverageHours > 0f) {
                        String.format(Locale.US, "%.1f", trendData.analysis.overallAverageHours)
                    } else "--"
                    Text(
                        text = avgStr,
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "hrs avg",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.outline,
                        modifier = Modifier.padding(bottom = 4.dp)
                    )
                }

                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = if (trendData.analysis.hasSleepDeficit) {
                        Color(0xFFF59E0B).copy(alpha = 0.15f)
                    } else {
                        Color(0xFF10B981).copy(alpha = 0.15f)
                    }
                ) {
                    Text(
                        text = if (trendData.analysis.hasSleepDeficit) "⚡ Sleep Deficit" else "🌙 Restorative Rhythm",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = if (trendData.analysis.hasSleepDeficit) Color(0xFFD97706) else Color(0xFF059669),
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            // Phase Breakdown Sub-metrics
            if (trendData.analysis.follicularAverageHours != null || trendData.analysis.lutealAverageHours != null) {
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    trendData.analysis.follicularAverageHours?.let {
                        Text(
                            text = "🌿 Follicular: ${String.format(Locale.US, "%.1f", it)}h",
                            style = MaterialTheme.typography.labelSmall,
                            color = CalendarFollicular,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    trendData.analysis.lutealAverageHours?.let {
                        Text(
                            text = "🪻 Luteal: ${String.format(Locale.US, "%.1f", it)}h",
                            style = MaterialTheme.typography.labelSmall,
                            color = CalendarLuteal,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    trendData.analysis.menstrualAverageHours?.let {
                        Text(
                            text = "🌸 Flow: ${String.format(Locale.US, "%.1f", it)}h",
                            style = MaterialTheme.typography.labelSmall,
                            color = AroaRose,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Interactive Bar Chart Canvas
            SleepBarChart(
                records = trendData.records,
                selectedIndex = selectedRecordIndex,
                onBarTapped = { index ->
                    selectedRecordIndex = if (selectedRecordIndex == index) null else index
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(130.dp)
            )

            // Selected Day Tooltip Callout
            AnimatedVisibility(
                visible = selectedRecord != null,
                enter = fadeIn(),
                exit = fadeOut()
            ) {
                selectedRecord?.let { record ->
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surface,
                        tonalElevation = 2.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 10.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    text = "${record.date.month.name.lowercase().replaceFirstChar { it.uppercase() }} ${record.date.dayOfMonth} (${record.dayLabel})",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "Phase: ${record.phase.name.lowercase().replaceFirstChar { it.uppercase() }}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = when (record.phase) {
                                        CyclePhase.FOLLICULAR -> CalendarFollicular
                                        CyclePhase.LUTEAL -> CalendarLuteal
                                        CyclePhase.OVULATORY -> CalendarFertileWindow
                                        CyclePhase.MENSTRUAL -> AroaRose
                                        else -> MaterialTheme.colorScheme.outline
                                    }
                                )
                            }
                            Text(
                                text = if (record.hours != null) "${record.hours} hrs" else "No log",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = if (record.hours != null) AroaRose else MaterialTheme.colorScheme.outline
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Chart Legend
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                LegendDot(color = AroaRose, label = "Menstrual")
                LegendDot(color = CalendarFollicular, label = "Follicular")
                LegendDot(color = CalendarFertileWindow, label = "Peak")
                LegendDot(color = CalendarLuteal, label = "Luteal")
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Clinical / Somatic Correlation Insight Card
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.8f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Icon(
                        imageVector = Icons.Default.Info,
                        contentDescription = null,
                        tint = AroaRose,
                        modifier = Modifier
                            .size(18.dp)
                            .padding(top = 2.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = trendData.analysis.correlationInsight,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontSize = 12.sp,
                        lineHeight = 16.sp
                    )
                }
            }
        }
    }
}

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
            val maxScaleHours = 10f

            // Draw 8.0h Ideal Sanctuary Sleep Target Line
            val targetY = chartBottom - ((8.0f / maxScaleHours) * chartHeight)
            drawLine(
                color = outlineColor,
                start = Offset(0f, targetY),
                end = Offset(size.width, targetY),
                strokeWidth = 1.dp.toPx(),
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 8f), 0f)
            )

            // Draw Bars
            records.forEachIndexed { i, record ->
                val slotLeft = i * barSlotWidth
                val barWidth = (barSlotWidth * 0.55f).coerceAtMost(24.dp.toPx())
                val barLeft = slotLeft + (barSlotWidth - barWidth) / 2f

                val hours = record.hours ?: 0f
                val barFillHeight = if (hours > 0f) {
                    ((hours / maxScaleHours) * chartHeight).coerceAtMost(chartHeight)
                } else {
                    4.dp.toPx() // Subtle baseline indicator for empty log
                }
                val barTop = chartBottom - barFillHeight

                val barColor = when (record.phase) {
                    CyclePhase.FOLLICULAR -> CalendarFollicular
                    CyclePhase.LUTEAL -> CalendarLuteal
                    CyclePhase.OVULATORY -> CalendarFertileWindow
                    CyclePhase.MENSTRUAL -> AroaRose
                    else -> Color(0xFFC4B5BD)
                }

                val isSelected = selectedIndex == i

                if (hours > 0f) {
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

@Composable
private fun LegendDot(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(7.dp)
                .clip(CircleShape)
                .background(color)
        )
        Spacer(modifier = Modifier.width(4.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            fontSize = 10.sp,
            color = MaterialTheme.colorScheme.outline
        )
    }
}
