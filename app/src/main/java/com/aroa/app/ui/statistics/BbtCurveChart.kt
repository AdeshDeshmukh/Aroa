package com.aroa.app.ui.statistics

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Thermostat
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.aroa.app.domain.model.BbtThermalShiftResult
import com.aroa.app.ui.theme.AroaCashmereTerracotta
import com.aroa.app.ui.theme.AroaNectarGlow
import com.aroa.app.ui.theme.AroaSunriseLilac
import com.aroa.app.ui.theme.AroaSunsetNectar

@Composable
fun BbtCurveChart(
    result: BbtThermalShiftResult,
    modifier: Modifier = Modifier
) {
    Card(
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        border = BorderStroke(1.2.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp)
        ) {
            // Header: Title & Confirmation Badge
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(AroaSunsetNectar.copy(alpha = 0.15f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Thermostat,
                            contentDescription = null,
                            tint = AroaSunsetNectar,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(
                            text = "Thermal Shift & BBT",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "3-Over-6 Ovulation Confirmation",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.outline
                        )
                    }
                }

                if (result.isOvulationConfirmed) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(AroaSunsetNectar.copy(alpha = 0.18f))
                            .padding(horizontal = 10.dp, vertical = 5.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.CheckCircle,
                                contentDescription = null,
                                tint = AroaSunsetNectar,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "Day ${result.ovulationCycleDay ?: 14} Confirmed",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = AroaSunsetNectar
                            )
                        }
                    }
                } else {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(MaterialTheme.colorScheme.surfaceVariant)
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = if (result.dataPoints.size >= 6) "Screening Shift..." else "Awaiting Data",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.outline
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Metrics Summary Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceAround
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "Follicular Mean",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.outline
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = if (result.avgFollicularTemp != null) "${result.avgFollicularTemp} ${result.unit.symbol}" else "--",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = AroaSunriseLilac
                    )
                }

                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "Luteal Mean",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.outline
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = if (result.avgLutealTemp != null) "${result.avgLutealTemp} ${result.unit.symbol}" else "--",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = AroaSunsetNectar
                    )
                }

                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "Shift Delta",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.outline
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = if (result.thermalShiftDelta != null) "+${result.thermalShiftDelta} ${result.unit.symbol}" else "--",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            // Compose Canvas BBT Chart
            if (result.dataPoints.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(150.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Log your morning temperature in Daily Vitals to visualize your thermal shift curve.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.outline,
                        modifier = Modifier.padding(16.dp)
                    )
                }
            } else {
                val minTemp = (result.dataPoints.minOf { it.tempDisplay } - 0.2f)
                val maxTemp = (result.dataPoints.maxOf { it.tempDisplay } + 0.2f).coerceAtLeast(minTemp + 0.6f)
                val tempRange = maxTemp - minTemp

                val coverlineVal = result.coverlineDisplay
                val coverlineColor = AroaCashmereTerracotta
                val preShiftColor = AroaSunriseLilac
                val postShiftColor = AroaSunsetNectar
                val beaconHaloColor = AroaNectarGlow
                val curveStrokeColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.7f)
                val dotBackgroundColor = MaterialTheme.colorScheme.surface

                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(180.dp)
                        .padding(horizontal = 8.dp, vertical = 8.dp)
                ) {
                    val width = size.width
                    val height = size.height

                    // Draw baseline grid lines
                    val gridLines = 3
                    for (g in 0..gridLines) {
                        val y = height * (g.toFloat() / gridLines)
                        drawLine(
                            color = Color.LightGray.copy(alpha = 0.35f),
                            start = Offset(0f, y),
                            end = Offset(width, y),
                            strokeWidth = 1f
                        )
                    }

                    // Draw Coverline if available
                    if (coverlineVal != null && coverlineVal in minTemp..maxTemp) {
                        val coverlineY = height - ((coverlineVal - minTemp) / tempRange) * height
                        drawLine(
                            color = coverlineColor,
                            start = Offset(0f, coverlineY),
                            end = Offset(width, coverlineY),
                            strokeWidth = 2.dp.toPx(),
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 8f), 0f)
                        )
                    }

                    // Compute Point Coordinates
                    val stepX = if (result.dataPoints.size > 1) {
                        width / (result.dataPoints.size - 1)
                    } else width / 2

                    val points = result.dataPoints.mapIndexed { index, dp ->
                        val x = if (result.dataPoints.size > 1) index * stepX else width / 2
                        val y = height - ((dp.tempDisplay - minTemp) / tempRange) * height
                        Offset(x, y)
                    }

                    // Draw Curve Path
                    if (points.size > 1) {
                        val path = Path().apply {
                            moveTo(points[0].x, points[0].y)
                            for (p in 1 until points.size) {
                                val prev = points[p - 1]
                                val curr = points[p]
                                val cX = (prev.x + curr.x) / 2
                                cubicTo(cX, prev.y, cX, curr.y, curr.x, curr.y)
                            }
                        }
                        drawPath(
                            path = path,
                            color = curveStrokeColor,
                            style = Stroke(width = 3.dp.toPx())
                        )
                    }

                    // Draw Data Dots & Confirmation Beacons
                    points.forEachIndexed { i, pt ->
                        val dp = result.dataPoints[i]
                        val dotColor = if (dp.isPostShift) postShiftColor else preShiftColor

                        if (dp.isOvulationConfirmedDay) {
                            // Draw glowing halo around confirmed ovulation day
                            drawCircle(
                                color = beaconHaloColor.copy(alpha = 0.6f),
                                radius = 12.dp.toPx(),
                                center = pt
                            )
                            drawCircle(
                                color = AroaSunsetNectar,
                                radius = 6.dp.toPx(),
                                center = pt
                            )
                        } else {
                            drawCircle(
                                color = dotBackgroundColor,
                                radius = 5.dp.toPx(),
                                center = pt
                            )
                            drawCircle(
                                color = dotColor,
                                radius = 4.dp.toPx(),
                                center = pt
                            )
                        }
                    }
                }

                // X-Axis Day Markers
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    val firstDay = result.dataPoints.firstOrNull()?.cycleDay ?: 1
                    val midDay = result.dataPoints.getOrNull(result.dataPoints.size / 2)?.cycleDay ?: 14
                    val lastDay = result.dataPoints.lastOrNull()?.cycleDay ?: 28

                    Text("Day $firstDay", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.outline)
                    if (result.dataPoints.size > 2) {
                        Text("Day $midDay", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.outline)
                    }
                    Text("Day $lastDay", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.outline)
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Guidance Footnote
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(
                    imageVector = Icons.Default.Info,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.outline.copy(alpha = 0.7f),
                    modifier = Modifier.size(12.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "Luteal shift is confirmed when 3 consecutive temperatures rise above the previous 6 days' peak.",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.outline.copy(alpha = 0.7f)
                )
            }
        }
    }
}

