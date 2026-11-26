package com.samyukthayoga.studio.ui.components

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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.samyukthayoga.studio.data.repository.StudioRepository
import com.samyukthayoga.studio.ui.theme.BookTrialBorder
import com.samyukthayoga.studio.ui.theme.BookTrialCardSurface
import com.samyukthayoga.studio.ui.theme.BookTrialChartPalette
import com.samyukthayoga.studio.ui.theme.BookTrialClay
import com.samyukthayoga.studio.ui.theme.BookTrialClaySoft
import com.samyukthayoga.studio.ui.theme.BookTrialInk
import com.samyukthayoga.studio.ui.theme.BookTrialInkMuted
import com.samyukthayoga.studio.ui.theme.BookTrialInkSoft

data class ChartBarDatum(
    val label: String,
    val value: Double
)

data class ChartPieSlice(
    val label: String,
    val value: Double,
    val percentage: Int
)

data class TrendPoint(
    val label: String,
    val count: Int
)

@Composable
fun RevenueBarChart(
    items: List<ChartBarDatum>,
    currencyCode: String = "INR",
    modifier: Modifier = Modifier
) {
    if (items.isEmpty()) return
    val maxVal = items.maxOfOrNull { it.value }?.coerceAtLeast(1.0) ?: 1.0

    Column(modifier = modifier.fillMaxWidth()) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(170.dp)
                .padding(top = 8.dp)
        ) {
            val barCount = items.size
            val slotWidth = size.width / barCount
            val barWidth = (slotWidth * 0.56f).coerceAtMost(44.dp.toPx())
            val baseline = size.height - 6.dp.toPx()
            val usableHeight = baseline - 8.dp.toPx()

            items.forEachIndexed { index, datum ->
                val ratio = (datum.value / maxVal).toFloat().coerceIn(0f, 1f)
                val barHeight = (usableHeight * ratio).coerceAtLeast(if (datum.value > 0) 6f else 0f)
                val left = index * slotWidth + (slotWidth - barWidth) / 2f
                val top = baseline - barHeight

                drawRoundRect(
                    color = BookTrialClay,
                    topLeft = Offset(left, top),
                    size = Size(barWidth, barHeight),
                    cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
                )
            }

            drawLine(
                color = BookTrialBorder,
                start = Offset(0f, baseline),
                end = Offset(size.width, baseline),
                strokeWidth = 1.dp.toPx()
            )
        }

        Spacer(modifier = Modifier.height(6.dp))
        Row(
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth()
        ) {
            items.forEach { datum ->
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        text = datum.label,
                        style = MaterialTheme.typography.labelSmall,
                        color = BookTrialInkMuted,
                        maxLines = 1
                    )
                    if (datum.value > 0) {
                        Text(
                            text = StudioRepository.formatCurrencyShort(datum.value, currencyCode),
                            style = MaterialTheme.typography.labelSmall,
                            color = BookTrialInkSoft,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun RevenueDonutChart(
    slices: List<ChartPieSlice>,
    totalFormatted: String,
    modifier: Modifier = Modifier
) {
    if (slices.isEmpty()) return
    val total = slices.sumOf { it.value }.coerceAtLeast(1.0)

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        modifier = modifier.fillMaxWidth()
    ) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.size(136.dp)) {
            Canvas(modifier = Modifier.size(136.dp)) {
                val strokeWidth = 22.dp.toPx()
                var startAngle = -90f
                slices.forEachIndexed { idx, slice ->
                    val sweep = ((slice.value / total) * 360.0).toFloat()
                    drawArc(
                        color = BookTrialChartPalette[idx % BookTrialChartPalette.size],
                        startAngle = startAngle,
                        sweepAngle = (sweep - 2f).coerceAtLeast(1f),
                        useCenter = false,
                        style = Stroke(width = strokeWidth, cap = StrokeCap.Butt)
                    )
                    startAngle += sweep
                }
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text("Total", style = MaterialTheme.typography.labelSmall, color = BookTrialInkMuted)
                Text(
                    text = totalFormatted,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = BookTrialInk
                )
            }
        }

        Column(
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.weight(1f)
        ) {
            slices.forEachIndexed { idx, slice ->
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(10.dp)
                                .clip(CircleShape)
                                .background(BookTrialChartPalette[idx % BookTrialChartPalette.size])
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = slice.label,
                            style = MaterialTheme.typography.bodySmall,
                            color = BookTrialInk,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Text(
                        text = "${slice.percentage}%",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = BookTrialInkSoft
                    )
                }
            }
        }
    }
}

@Composable
fun AttendanceTrendAreaChart(
    points: List<TrendPoint>,
    modifier: Modifier = Modifier
) {
    if (points.isEmpty()) return
    val maxCount = (points.maxOfOrNull { it.count } ?: 1).coerceAtLeast(1)

    Column(modifier = modifier.fillMaxWidth()) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(140.dp)
                .padding(horizontal = 8.dp, vertical = 10.dp)
        ) {
            val stepX = if (points.size > 1) size.width / (points.size - 1) else size.width
            val coords = points.mapIndexed { idx, p ->
                val x = idx * stepX
                val y = size.height - (p.count.toFloat() / maxCount) * (size.height - 16f)
                Offset(x, y)
            }

            val areaPath = Path().apply {
                moveTo(coords.first().x, size.height)
                coords.forEach { lineTo(it.x, it.y) }
                lineTo(coords.last().x, size.height)
                close()
            }
            drawPath(
                path = areaPath,
                brush = Brush.verticalGradient(listOf(BookTrialClaySoft, Color.Transparent))
            )

            val linePath = Path().apply {
                coords.forEachIndexed { idx, pt ->
                    if (idx == 0) moveTo(pt.x, pt.y) else lineTo(pt.x, pt.y)
                }
            }
            drawPath(
                path = linePath,
                color = BookTrialClay,
                style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
            )

            coords.forEach { pt ->
                drawCircle(color = BookTrialClay, radius = 4.5.dp.toPx(), center = pt)
                drawCircle(color = BookTrialCardSurface, radius = 2.dp.toPx(), center = pt)
            }
        }

        Row(
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth()
        ) {
            points.forEach { p ->
                Text(
                    text = p.label,
                    style = MaterialTheme.typography.labelSmall,
                    color = BookTrialInkMuted
                )
            }
        }
    }
}
