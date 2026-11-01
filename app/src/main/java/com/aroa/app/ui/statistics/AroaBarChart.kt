package com.aroa.app.ui.statistics

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aroa.app.domain.model.CycleChartPoint
import com.aroa.app.ui.theme.AroaRose
import java.time.format.TextStyle as JavaTextStyle
import java.util.Locale

@Composable
fun AroaBarChart(
    points: List<CycleChartPoint>,
    modifier: Modifier = Modifier,
    barColor: Color = AroaRose,
    excludedColor: Color = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)
) {
    if (points.isEmpty()) {
        Box(
            modifier = modifier
                .fillMaxWidth()
                .height(180.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "No cycle data in this time window",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.outline
            )
        }
        return
    }

    val textMeasurer = rememberTextMeasurer()
    val baselineColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)
    val labelColor = MaterialTheme.colorScheme.onSurfaceVariant

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(200.dp)
            .padding(horizontal = 8.dp, vertical = 12.dp)
    ) {
        val maxDays = (points.maxOfOrNull { it.cycleLength } ?: 35).coerceAtLeast(35).toFloat()
        val minDays = 0f
        val range = maxDays - minDays

        val bottomPadding = 28.dp.toPx()
        val topPadding = 24.dp.toPx()
        val chartHeight = size.height - bottomPadding - topPadding

        // 1. Draw 28-day baseline reference line
        val baselineY = topPadding + chartHeight * (1f - (28f / maxDays))
        drawLine(
            color = baselineColor,
            start = Offset(0f, baselineY),
            end = Offset(size.width, baselineY),
            strokeWidth = 1.dp.toPx(),
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 10f), 0f)
        )

        val barCount = points.size
        val availableWidth = size.width
        val barWidth = (availableWidth / (barCount * 1.8f)).coerceIn(16.dp.toPx(), 44.dp.toPx())
        val spacing = (availableWidth - (barWidth * barCount)) / (barCount + 1).coerceAtLeast(1)

        // 2. Draw bars and labels
        points.forEachIndexed { index, point ->
            val x = spacing + index * (barWidth + spacing)
            val barFraction = (point.cycleLength.toFloat() / maxDays).coerceIn(0f, 1f)
            val barH = chartHeight * barFraction
            val y = topPadding + (chartHeight - barH)

            val color = if (point.isExcluded) excludedColor else barColor

            drawRoundRect(
                color = color,
                topLeft = Offset(x, y),
                size = Size(barWidth, barH),
                cornerRadius = CornerRadius(8.dp.toPx(), 8.dp.toPx())
            )

            // Top Label: e.g. "28d"
            val topLabel = "${point.cycleLength}d"
            val topMeasured = textMeasurer.measure(
                text = topLabel,
                style = TextStyle(fontSize = 10.sp, fontWeight = FontWeight.Bold, color = labelColor)
            )
            drawText(
                textLayoutResult = topMeasured,
                topLeft = Offset(x + (barWidth - topMeasured.size.width) / 2, y - topMeasured.size.height - 2.dp.toPx())
            )

            // Bottom Label: Month abbreviation (e.g. "Oct")
            val monthLabel = point.startDate.month.getDisplayName(JavaTextStyle.SHORT, Locale.getDefault())
            val bottomMeasured = textMeasurer.measure(
                text = monthLabel,
                style = TextStyle(fontSize = 10.sp, color = labelColor)
            )
            drawText(
                textLayoutResult = bottomMeasured,
                topLeft = Offset(x + (barWidth - bottomMeasured.size.width) / 2, size.height - bottomPadding + 6.dp.toPx())
            )
        }
    }
}

