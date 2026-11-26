package com.samyukthayoga.studio.ui.screens.memberportal

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.EventBusy
import androidx.compose.material.icons.filled.Insights
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.samyukthayoga.studio.ui.components.TrendPoint
import com.samyukthayoga.studio.ui.theme.BookTrialBadgeBg
import com.samyukthayoga.studio.ui.theme.BookTrialBorder
import com.samyukthayoga.studio.ui.theme.BookTrialCardSurface
import com.samyukthayoga.studio.ui.theme.BookTrialClay
import com.samyukthayoga.studio.ui.theme.BookTrialClayDark
import com.samyukthayoga.studio.ui.theme.BookTrialClaySoft
import com.samyukthayoga.studio.ui.theme.BookTrialInk
import com.samyukthayoga.studio.ui.theme.BookTrialInkMuted
import com.samyukthayoga.studio.ui.theme.BookTrialInkSoft
import com.samyukthayoga.studio.ui.theme.BookTrialInputSurface
import com.samyukthayoga.studio.ui.theme.BookTrialOlive
import com.samyukthayoga.studio.ui.theme.BookTrialOliveSoft
import com.samyukthayoga.studio.ui.theme.BookTrialOnClay
import com.samyukthayoga.studio.ui.theme.PlayfairDisplayFontFamily
import com.samyukthayoga.studio.ui.theme.SageDeep
import com.samyukthayoga.studio.ui.theme.StatusWarning
import com.samyukthayoga.studio.ui.theme.StatusWarningBg

@Composable
fun PortalAttendanceTrendsCard(
    selectedPeriod: PortalAttendancePeriod,
    periodStats: PeriodAttendanceStats,
    onSelectPeriod: (PortalAttendancePeriod) -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = BookTrialCardSurface,
        shadowElevation = 3.dp,
        modifier = modifier
            .fillMaxWidth()
            .border(1.dp, BookTrialBorder, RoundedCornerShape(22.dp))
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(16.dp),
            modifier = Modifier.padding(20.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "Attendance Trends",
                    fontFamily = PlayfairDisplayFontFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 23.sp,
                    letterSpacing = 0.15.sp,
                    color = BookTrialInk
                )
                Text(
                    text = periodStats.periodSubtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = BookTrialInkMuted
                )
            }

            // Segmented Interactive Tabs (Weekly / Monthly / Quarterly)
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(BookTrialInputSurface)
                    .border(1.dp, BookTrialBorder, RoundedCornerShape(14.dp))
                    .padding(4.dp)
            ) {
                PortalAttendancePeriod.entries.forEach { period ->
                    val selected = selectedPeriod == period
                    val pillColor by animateColorAsState(
                        targetValue = if (selected) BookTrialClay else Color.Transparent,
                        animationSpec = tween(220),
                        label = "tabBg"
                    )
                    val labelColor by animateColorAsState(
                        targetValue = if (selected) BookTrialOnClay else BookTrialInkSoft,
                        animationSpec = tween(220),
                        label = "tabFg"
                    )
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(pillColor)
                            .clickable { onSelectPeriod(period) }
                            .padding(horizontal = 8.dp, vertical = 10.dp)
                            .testTag("portal_trend_tab_${period.name.lowercase()}")
                    ) {
                        Text(
                            text = period.label,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                            color = labelColor,
                            maxLines = 1
                        )
                    }
                }
            }

            AnimatedContent(
                targetState = periodStats,
                transitionSpec = { fadeIn(tween(240)) togetherWith fadeOut(tween(180)) },
                label = "attendancePeriodContent"
            ) { stats ->
                Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    // 4 KPI Stats Grid
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            TrendStatTile(
                                icon = Icons.Default.CheckCircle,
                                label = "Attended",
                                value = "${stats.attendedSessions} sessions",
                                accentColor = SageDeep,
                                bgColor = BookTrialOliveSoft,
                                modifier = Modifier.weight(1f)
                            )
                            TrendStatTile(
                                icon = Icons.Default.EventBusy,
                                label = "Missed",
                                value = "${stats.missedSessions} of ${stats.targetSessions}",
                                accentColor = BookTrialClayDark,
                                bgColor = BookTrialClaySoft,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            TrendStatTile(
                                icon = Icons.Default.Insights,
                                label = "Consistency",
                                value = "${stats.attendancePercent}%",
                                accentColor = BookTrialInk,
                                bgColor = BookTrialBadgeBg,
                                modifier = Modifier.weight(1f)
                            )
                            TrendStatTile(
                                icon = Icons.Default.LocalFireDepartment,
                                label = "Longest Streak",
                                value = "${stats.longestStreakDays} days (${stats.periodStreakDays}d period)",
                                accentColor = StatusWarning,
                                bgColor = StatusWarningBg,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    if (stats.attendedSessions == 0) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .background(BookTrialInputSurface)
                                .border(1.dp, BookTrialBorder, RoundedCornerShape(16.dp))
                                .padding(vertical = 26.dp, horizontal = 16.dp)
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.CalendarToday,
                                    contentDescription = "No sessions in period",
                                    tint = BookTrialClay,
                                    modifier = Modifier.size(28.dp)
                                )
                                Text(
                                    text = "A calm pause in this ${stats.period.label.lowercase()} window",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = BookTrialInk,
                                    textAlign = TextAlign.Center
                                )
                                Text(
                                    text = "Your next studio check-in will light up your practice cadence.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = BookTrialInkMuted,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    } else {
                        WellnessPracticeChart(points = stats.points)
                    }
                }
            }
        }
    }
}

@Composable
private fun TrendStatTile(
    icon: ImageVector,
    label: String,
    value: String,
    accentColor: Color,
    bgColor: Color,
    modifier: Modifier = Modifier
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(bgColor.copy(alpha = 0.72f))
            .border(1.dp, BookTrialBorder, RoundedCornerShape(14.dp))
            .padding(horizontal = 10.dp, vertical = 10.dp)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(30.dp)
                .clip(CircleShape)
                .background(BookTrialCardSurface)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = accentColor,
                modifier = Modifier.size(16.dp)
            )
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = BookTrialInkMuted,
                maxLines = 1
            )
            Text(
                text = value,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = BookTrialInk,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun WellnessPracticeChart(
    points: List<TrendPoint>,
    modifier: Modifier = Modifier
) {
    if (points.isEmpty()) return
    val maxCount = (points.maxOfOrNull { it.count } ?: 1).coerceAtLeast(1)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(BookTrialInputSurface.copy(alpha = 0.8f))
            .border(1.dp, BookTrialBorder, RoundedCornerShape(16.dp))
            .padding(horizontal = 14.dp, vertical = 14.dp)
    ) {
        // Count labels above points
        Row(
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth()
        ) {
            points.forEach { p ->
                Text(
                    text = if (p.count > 0) "${p.count}" else "·",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = if (p.count == maxCount && p.count > 0) FontWeight.Bold else FontWeight.Medium,
                    color = if (p.count == maxCount && p.count > 0) BookTrialClayDark else BookTrialInkMuted,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(145.dp)
        ) {
            val slotW = size.width / points.size.coerceAtLeast(1)
            val topPad = 12.dp.toPx()
            val bottomY = size.height - 8.dp.toPx()
            val usableH = (bottomY - topPad).coerceAtLeast(1f)

            // Subtle dashed guidelines
            listOf(0.25f, 0.5f, 0.75f, 1f).forEach { frac ->
                val y = bottomY - usableH * frac
                drawLine(
                    color = BookTrialBorder,
                    start = Offset(0f, y),
                    end = Offset(size.width, y),
                    strokeWidth = 1.dp.toPx(),
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 8f), 0f)
                )
            }

            // Soft terracotta/olive pillar bars behind curve
            val barW = (slotW * 0.42f).coerceAtMost(28.dp.toPx())
            val coords = points.mapIndexed { idx, p ->
                val cx = idx * slotW + slotW / 2f
                val ratio = (p.count.toFloat() / maxCount).coerceIn(0f, 1f)
                val barH = if (p.count > 0) (usableH * ratio).coerceAtLeast(8.dp.toPx()) else 3.dp.toPx()
                val topY = bottomY - barH
                val isPeak = p.count == maxCount && p.count > 0

                drawRoundRect(
                    brush = Brush.verticalGradient(
                        colors = if (isPeak) {
                            listOf(BookTrialClay.copy(alpha = 0.48f), BookTrialClaySoft.copy(alpha = 0.25f))
                        } else {
                            listOf(BookTrialOlive.copy(alpha = 0.26f), BookTrialOliveSoft.copy(alpha = 0.14f))
                        }
                    ),
                    topLeft = Offset(cx - barW / 2f, topY),
                    size = Size(barW, barH),
                    cornerRadius = CornerRadius(8.dp.toPx(), 8.dp.toPx())
                )
                Offset(cx, if (p.count > 0) topY else bottomY - 2.dp.toPx())
            }

            // Smooth cubic spline area + stroke
            if (coords.size >= 2) {
                val linePath = Path().apply {
                    moveTo(coords.first().x, coords.first().y)
                    for (i in 0 until coords.lastIndex) {
                        val p0 = coords[i]
                        val p1 = coords[i + 1]
                        val midX = (p0.x + p1.x) / 2f
                        cubicTo(midX, p0.y, midX, p1.y, p1.x, p1.y)
                    }
                }
                val fillPath = Path().apply {
                    addPath(linePath)
                    lineTo(coords.last().x, bottomY)
                    lineTo(coords.first().x, bottomY)
                    close()
                }
                drawPath(
                    path = fillPath,
                    brush = Brush.verticalGradient(
                        colors = listOf(BookTrialClay.copy(alpha = 0.22f), Color.Transparent),
                        startY = topPad,
                        endY = bottomY
                    )
                )
                drawPath(
                    path = linePath,
                    brush = Brush.horizontalGradient(
                        colors = listOf(BookTrialOlive, BookTrialClay, BookTrialClayDark)
                    ),
                    style = Stroke(width = 2.6.dp.toPx(), cap = StrokeCap.Round)
                )
            }

            // Baseline
            drawLine(
                color = BookTrialBorder,
                start = Offset(0f, bottomY),
                end = Offset(size.width, bottomY),
                strokeWidth = 1.2.dp.toPx()
            )

            // Data point nodes
            coords.forEachIndexed { idx, pt ->
                val isPeak = points[idx].count == maxCount && points[idx].count > 0
                val nodeColor = if (isPeak) BookTrialClayDark else BookTrialClay
                if (points[idx].count > 0) {
                    drawCircle(color = nodeColor.copy(alpha = 0.2f), radius = 8.dp.toPx(), center = pt)
                    drawCircle(color = nodeColor, radius = 4.5.dp.toPx(), center = pt)
                    drawCircle(color = BookTrialCardSurface, radius = 2.dp.toPx(), center = pt)
                } else {
                    drawCircle(color = BookTrialBorder, radius = 3.dp.toPx(), center = pt)
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        Row(
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth()
        ) {
            points.forEach { p ->
                Text(
                    text = p.label,
                    style = MaterialTheme.typography.labelSmall,
                    color = BookTrialInkSoft,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}
