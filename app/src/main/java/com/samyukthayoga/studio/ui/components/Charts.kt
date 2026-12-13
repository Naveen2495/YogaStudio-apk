package com.samyukthayoga.studio.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import com.samyukthayoga.studio.ui.theme.BookTrialCardSurface
import com.samyukthayoga.studio.ui.theme.BookTrialClay
import com.samyukthayoga.studio.ui.theme.BookTrialClaySoft
import com.samyukthayoga.studio.ui.theme.BookTrialInkMuted

data class TrendPoint(
    val label: String,
    val count: Int
)

private class TrendChartDrawCache {
    var lastWidth = -1f
    var lastHeight = -1f
    var lastPoints: List<TrendPoint> = emptyList()
    var coords: List<Offset> = emptyList()
    val areaPath = Path()
    val linePath = Path()
    var areaBrush: Brush? = null
    var lineStroke: Stroke? = null
    var dotOuterRadius = 0f
    var dotInnerRadius = 0f

    fun updateIfNeeded(
        width: Float,
        height: Float,
        points: List<TrendPoint>,
        maxCount: Int,
        strokeWidthPx: Float,
        outerRadiusPx: Float,
        innerRadiusPx: Float
    ) {
        if (width == lastWidth && height == lastHeight && points == lastPoints) return
        lastWidth = width
        lastHeight = height
        lastPoints = points
        dotOuterRadius = outerRadiusPx
        dotInnerRadius = innerRadiusPx
        lineStroke = Stroke(width = strokeWidthPx, cap = StrokeCap.Round)
        areaBrush = Brush.verticalGradient(
            colors = listOf(BookTrialClaySoft, Color.Transparent),
            startY = 0f,
            endY = height
        )

        val stepX = if (points.size > 1) width / (points.size - 1) else width
        coords = points.mapIndexed { idx, p ->
            val x = idx * stepX
            val y = height - (p.count.toFloat() / maxCount) * (height - 16f)
            Offset(x, y)
        }

        areaPath.reset()
        linePath.reset()
        if (coords.isNotEmpty()) {
            areaPath.moveTo(coords.first().x, height)
            coords.forEach { areaPath.lineTo(it.x, it.y) }
            areaPath.lineTo(coords.last().x, height)
            areaPath.close()

            coords.forEachIndexed { idx, pt ->
                if (idx == 0) linePath.moveTo(pt.x, pt.y) else linePath.lineTo(pt.x, pt.y)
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
    val maxCount = remember(points) { (points.maxOfOrNull { it.count } ?: 1).coerceAtLeast(1) }
    val cache = remember { TrendChartDrawCache() }

    Column(modifier = modifier.fillMaxWidth()) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(140.dp)
                .padding(horizontal = 8.dp, vertical = 10.dp)
        ) {
            cache.updateIfNeeded(
                width = size.width,
                height = size.height,
                points = points,
                maxCount = maxCount,
                strokeWidthPx = 3.dp.toPx(),
                outerRadiusPx = 4.5.dp.toPx(),
                innerRadiusPx = 2.dp.toPx()
            )

            cache.areaBrush?.let { brush ->
                drawPath(path = cache.areaPath, brush = brush)
            }
            cache.lineStroke?.let { stroke ->
                drawPath(path = cache.linePath, color = BookTrialClay, style = stroke)
            }
            cache.coords.forEach { pt ->
                drawCircle(color = BookTrialClay, radius = cache.dotOuterRadius, center = pt)
                drawCircle(color = BookTrialCardSurface, radius = cache.dotInnerRadius, center = pt)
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
