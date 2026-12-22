package com.example.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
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
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.ui.viewmodel.DailyChartPoint

@Composable
fun SalesProfitBarChart(
    points: List<DailyChartPoint>,
    modifier: Modifier = Modifier
) {
    if (points.isEmpty()) return

    var played by remember { mutableStateOf(false) }
    LaunchedEffect(points) { played = true }
    val animProgress by animateFloatAsState(
        targetValue = if (played) 1f else 0f,
        animationSpec = tween(durationMillis = 550),
        label = "chart_anim"
    )

    val salesColor = MaterialTheme.colorScheme.primary
    val profitColor = MaterialTheme.colorScheme.secondary
    val gridColor = MaterialTheme.colorScheme.outlineVariant
    val maxVal = remember(points) {
        points.maxOfOrNull { maxOf(it.sales, it.profit) }?.coerceAtLeast(10.0) ?: 10.0
    }

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            LegendItem(color = salesColor, label = "المبيعات")
            LegendItem(color = profitColor, label = "صافي الربح")
        }

        Spacer(modifier = Modifier.height(14.dp))

        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(160.dp)
                .padding(horizontal = 4.dp)
        ) {
            val chartW = size.width
            val chartH = size.height
            val dashEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 8f), 0f)

            // Draw 3 horizontal dashed reference lines
            for (i in 0..2) {
                val y = chartH * (i / 2f)
                drawLine(
                    color = gridColor,
                    start = Offset(0f, y),
                    end = Offset(chartW, y),
                    strokeWidth = 1.5f,
                    pathEffect = dashEffect
                )
            }

            val groupWidth = chartW / points.size.coerceAtLeast(1)
            val barWidth = (groupWidth * 0.26f).coerceIn(10f, 28f)
            val gap = barWidth * 0.28f

            points.forEachIndexed { index, point ->
                val centerX = groupWidth * index + groupWidth / 2f
                val salesH = ((point.sales / maxVal).toFloat().coerceIn(0f, 1f)) * chartH * animProgress
                val profitH = ((point.profit.coerceAtLeast(0.0) / maxVal).toFloat().coerceIn(0f, 1f)) * chartH * animProgress

                // Sales Bar
                if (salesH > 2f) {
                    drawRoundRect(
                        color = salesColor,
                        topLeft = Offset(centerX - barWidth - gap / 2f, chartH - salesH),
                        size = Size(barWidth, salesH),
                        cornerRadius = CornerRadius(8f, 8f)
                    )
                } else {
                    drawRoundRect(
                        color = salesColor.copy(alpha = 0.22f),
                        topLeft = Offset(centerX - barWidth - gap / 2f, chartH - 6f),
                        size = Size(barWidth, 6f),
                        cornerRadius = CornerRadius(4f, 4f)
                    )
                }

                // Profit Bar
                if (profitH > 2f) {
                    drawRoundRect(
                        color = profitColor,
                        topLeft = Offset(centerX + gap / 2f, chartH - profitH),
                        size = Size(barWidth, profitH),
                        cornerRadius = CornerRadius(8f, 8f)
                    )
                } else {
                    drawRoundRect(
                        color = profitColor.copy(alpha = 0.22f),
                        topLeft = Offset(centerX + gap / 2f, chartH - 6f),
                        size = Size(barWidth, 6f),
                        cornerRadius = CornerRadius(4f, 4f)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceAround
        ) {
            points.forEach { point ->
                Text(
                    text = point.label,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun LegendItem(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(10.dp)
                .clip(CircleShape)
                .background(color)
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
