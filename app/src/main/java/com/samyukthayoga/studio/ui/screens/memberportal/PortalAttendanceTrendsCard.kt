package com.samyukthayoga.studio.ui.screens.memberportal

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.EventBusy
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Insights
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Today
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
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

private val TrendsCardShape = RoundedCornerShape(22.dp)
private val TrendsTabContainerShape = RoundedCornerShape(14.dp)
private val TrendsTabShape = RoundedCornerShape(10.dp)
private val TrendsPanelShape = RoundedCornerShape(16.dp)
private val TrendsTileShape = RoundedCornerShape(14.dp)
private val ChartContainerBg = BookTrialInputSurface.copy(alpha = 0.85f)
private val ChartLabelPillShape = RoundedCornerShape(999.dp)
private val ChartCalloutBadgeShape = RoundedCornerShape(999.dp)
private val ChartAvgDashEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f)
private val ChartGuideDashEffect = PathEffect.dashPathEffect(floatArrayOf(4f, 10f), 0f)
private val ChartTrackDefaultColor = BookTrialCardSurface.copy(alpha = 0.72f)
private val ChartTrackSelectedColor = BookTrialClaySoft.copy(alpha = 0.72f)
private val ChartTrackSelectedBorder = BookTrialClay.copy(alpha = 0.45f)
private val ChartTrackDefaultBorder = BookTrialBorder.copy(alpha = 0.6f)
private val ChartAvgLineColor = SageDeep.copy(alpha = 0.58f)
private val ChartGuideLineColor = BookTrialBorder.copy(alpha = 0.55f)
private val PeakBeadHaloColor = BookTrialClayDark.copy(alpha = 0.16f)
private val PeakBeadRingColor = BookTrialClayDark.copy(alpha = 0.42f)
private val ActiveBeadHaloColor = SageDeep.copy(alpha = 0.14f)
private val ActiveBeadRingColor = SageDeep.copy(alpha = 0.36f)
private val StemBeadHighlightColor = BookTrialCardSurface.copy(alpha = 0.85f)
private val PeakStemColors = listOf(BookTrialClayDark, BookTrialClay.copy(alpha = 0.45f))
private val ActiveStemColors = listOf(SageDeep, BookTrialOlive.copy(alpha = 0.38f))

private class LollipopChartDrawCache {
    var lastW = -1f
    var lastH = -1f
    var topPad = 0f
    var bottomY = 0f
    var usableH = 1f
    var trackTopY = 0f
    var trackH = 1f
    var trackMinW = 24f
    var trackMaxW = 54f
    var trackStroke: Stroke = Stroke(width = 1f)
    var guideStrokeW = 1f
    var avgStrokeW = 1.6f
    var baselineStrokeW = 1.2f
    var stemStrokeW = 3f
    var stemSelectedStrokeW = 3.6f
    var beadTickR = 1.5f
    var beadTickStep = 14f
    var rootDotR = 2.6f
    var restRingR = 4.2f
    var restRingStroke: Stroke = Stroke(width = 1.6f)
    var orbitalRingStroke: Stroke = Stroke(width = 1.4f)
    var avgCapR = 2.5f
    var minStemH = 14f
    var activeBeadR = 6.5f
    var peakBeadR = 8f
    var selectedBeadBoost = 1.6f
    var haloBoost = 6.5f
    var ringBoost = 3.4f
    var pearlR = 2.6f
    var peakStemBrush: Brush? = null
    var activeStemBrush: Brush? = null

    fun ensure(
        width: Float,
        height: Float,
        density: androidx.compose.ui.unit.Density
    ) {
        if (width == lastW && height == lastH && peakStemBrush != null) return
        lastW = width
        lastH = height
        with(density) {
            topPad = 18.dp.toPx()
            bottomY = height - 12.dp.toPx()
            usableH = (bottomY - topPad).coerceAtLeast(1f)
            trackTopY = 4.dp.toPx()
            trackH = (height - 8.dp.toPx()).coerceAtLeast(1f)
            trackMinW = 24.dp.toPx()
            trackMaxW = 54.dp.toPx()
            trackStroke = Stroke(width = 1.dp.toPx())
            guideStrokeW = 0.9.dp.toPx()
            avgStrokeW = 1.5.dp.toPx()
            baselineStrokeW = 1.1.dp.toPx()
            stemStrokeW = 3.dp.toPx()
            stemSelectedStrokeW = 3.8.dp.toPx()
            beadTickR = 1.4.dp.toPx()
            beadTickStep = 14.dp.toPx()
            rootDotR = 2.5.dp.toPx()
            restRingR = 4.dp.toPx()
            restRingStroke = Stroke(width = 1.6.dp.toPx())
            orbitalRingStroke = Stroke(width = 1.3.dp.toPx())
            avgCapR = 2.6.dp.toPx()
            minStemH = 16.dp.toPx()
            activeBeadR = 6.2.dp.toPx()
            peakBeadR = 7.6.dp.toPx()
            selectedBeadBoost = 1.6.dp.toPx()
            haloBoost = 6.2.dp.toPx()
            ringBoost = 3.2.dp.toPx()
            pearlR = 2.5.dp.toPx()
        }
        peakStemBrush = Brush.verticalGradient(
            colors = PeakStemColors,
            startY = topPad,
            endY = bottomY
        )
        activeStemBrush = Brush.verticalGradient(
            colors = ActiveStemColors,
            startY = topPad,
            endY = bottomY
        )
    }
}

@Composable
fun PortalAttendanceTrendsCard(
    selectedPeriod: PortalAttendancePeriod,
    periodStats: PeriodAttendanceStats,
    onSelectPeriod: (PortalAttendancePeriod) -> Unit,
    onSlidePrevious: () -> Unit = {},
    onSlideNext: () -> Unit = {},
    onResetCurrent: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    Surface(
        shape = TrendsCardShape,
        color = BookTrialCardSurface,
        shadowElevation = 0.dp,
        modifier = modifier
            .fillMaxWidth()
            .border(1.dp, BookTrialBorder, TrendsCardShape)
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
                    .background(BookTrialInputSurface, TrendsTabContainerShape)
                    .border(1.dp, BookTrialBorder, TrendsTabContainerShape)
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
                            .clip(TrendsTabShape)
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

            // Slidable Past Period Navigation Ribbon (Previous / Next Weeks & Months)
            SlidablePeriodNavigationStrip(
                stats = periodStats,
                onSlidePrevious = onSlidePrevious,
                onSlideNext = onSlideNext,
                onResetCurrent = onResetCurrent
            )

            AnimatedContent(
                targetState = periodStats,
                transitionSpec = {
                    if (initialState.period == targetState.period &&
                        initialState.windowOffset != targetState.windowOffset
                    ) {
                        val goingOlder = targetState.windowOffset > initialState.windowOffset
                        val enterOffset: (Int) -> Int = { w -> if (goingOlder) -w / 4 else w / 4 }
                        val exitOffset: (Int) -> Int = { w -> if (goingOlder) w / 4 else -w / 4 }
                        (slideInHorizontally(tween(240, easing = FastOutSlowInEasing), enterOffset) +
                            fadeIn(tween(200))) togetherWith
                            (slideOutHorizontally(tween(200, easing = FastOutSlowInEasing), exitOffset) +
                                fadeOut(tween(150)))
                    } else {
                        fadeIn(tween(220)) togetherWith fadeOut(tween(160))
                    }
                },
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

                    WellnessPracticeChart(
                        points = stats.points,
                        onSlidePrevious = onSlidePrevious,
                        onSlideNext = onSlideNext,
                        modifier = Modifier.heightIn(min = 274.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun SlidablePeriodNavigationStrip(
    stats: PeriodAttendanceStats,
    onSlidePrevious: () -> Unit,
    onSlideNext: () -> Unit,
    onResetCurrent: () -> Unit
) {
    var dragAccumulator by remember { mutableFloatStateOf(0f) }

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier
            .fillMaxWidth()
            .background(BookTrialInputSurface, TrendsPanelShape)
            .border(1.dp, BookTrialBorder, TrendsPanelShape)
            .padding(horizontal = 6.dp, vertical = 6.dp)
            .pointerInput(stats.windowOffset, stats.period) {
                detectHorizontalDragGestures(
                    onDragStart = { dragAccumulator = 0f },
                    onDragEnd = {
                        if (dragAccumulator > 35f && stats.canSlideOlder) {
                            onSlidePrevious()
                        } else if (dragAccumulator < -35f && stats.canSlideNewer) {
                            onSlideNext()
                        }
                        dragAccumulator = 0f
                    },
                    onHorizontalDrag = { change, dragAmount ->
                        change.consume()
                        dragAccumulator += dragAmount
                    }
                )
            }
            .testTag("portal_slidable_trend_strip")
    ) {
        // Older / Previous button
        Surface(
            onClick = onSlidePrevious,
            enabled = stats.canSlideOlder,
            shape = CircleShape,
            color = if (stats.canSlideOlder) BookTrialCardSurface else Color.Transparent,
            border = if (stats.canSlideOlder) androidx.compose.foundation.BorderStroke(1.dp, BookTrialBorder) else null,
            modifier = Modifier
                .size(48.dp)
                .testTag("portal_trend_slide_prev")
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                    contentDescription = "Previous ${stats.period.label.lowercase()} trend",
                    tint = if (stats.canSlideOlder) BookTrialInk else BookTrialInkMuted.copy(alpha = 0.35f),
                    modifier = Modifier.size(22.dp)
                )
            }
        }

        // Center period label & date range
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp),
            modifier = Modifier
                .weight(1f)
                .padding(horizontal = 8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = stats.windowRangeTitle,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = if (stats.windowOffset > 0) BookTrialClayDark else BookTrialInk,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (stats.windowOffset > 0) {
                    Surface(
                        onClick = onResetCurrent,
                        shape = RoundedCornerShape(999.dp),
                        color = BookTrialClaySoft,
                        border = androidx.compose.foundation.BorderStroke(0.8.dp, BookTrialClay.copy(alpha = 0.5f)),
                        modifier = Modifier.testTag("portal_trend_reset_current")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp),
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Today,
                                contentDescription = null,
                                tint = BookTrialClayDark,
                                modifier = Modifier.size(11.dp)
                            )
                            Text(
                                text = "Current",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = BookTrialClayDark
                            )
                        }
                    }
                }
            }

            Text(
                text = stats.windowDateRange,
                style = MaterialTheme.typography.bodySmall,
                color = BookTrialInkMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        // Newer / Next button
        Surface(
            onClick = onSlideNext,
            enabled = stats.canSlideNewer,
            shape = CircleShape,
            color = if (stats.canSlideNewer) BookTrialCardSurface else Color.Transparent,
            border = if (stats.canSlideNewer) androidx.compose.foundation.BorderStroke(1.dp, BookTrialBorder) else null,
            modifier = Modifier
                .size(48.dp)
                .testTag("portal_trend_slide_next")
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    contentDescription = "Next ${stats.period.label.lowercase()} trend",
                    tint = if (stats.canSlideNewer) BookTrialInk else BookTrialInkMuted.copy(alpha = 0.35f),
                    modifier = Modifier.size(22.dp)
                )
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
    val tileBg = remember(bgColor) { bgColor.copy(alpha = 0.72f) }
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = modifier
            .background(tileBg, TrendsTileShape)
            .border(1.dp, BookTrialBorder, TrendsTileShape)
            .padding(horizontal = 10.dp, vertical = 10.dp)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(30.dp)
                .background(BookTrialCardSurface, CircleShape)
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
    onSlidePrevious: () -> Unit = {},
    onSlideNext: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    if (points.isEmpty()) return

    val maxCount = remember(points) { (points.maxOfOrNull { it.count } ?: 1).coerceAtLeast(1) }
    val totalCount = remember(points) { points.sumOf { it.count } }
    val averageCount = remember(points, totalCount) {
        if (points.isEmpty()) 0f else totalCount.toFloat() / points.size
    }
    val averageLabel = remember(averageCount) {
        if (averageCount % 1f == 0f) {
            "Avg ${averageCount.toInt()}"
        } else {
            "Avg ${"%.1f".format(averageCount)}"
        }
    }
    val defaultPeakIndex = remember(points, maxCount) {
        val peakIdx = points.indexOfLast { it.count == maxCount && it.count > 0 }
        if (peakIdx >= 0) peakIdx else points.lastIndex
    }
    var selectedIndex by remember(points) { mutableIntStateOf(defaultPeakIndex) }
    val safeSelectedIndex = selectedIndex.coerceIn(0, points.lastIndex)
    val activePoint = points[safeSelectedIndex]

    val revealProgress = remember(points) { Animatable(0f) }
    LaunchedEffect(points) {
        revealProgress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 460, easing = FastOutSlowInEasing)
        )
    }

    val chartCache = remember { LollipopChartDrawCache() }
    val isSelectedPeak = activePoint.count == maxCount && activePoint.count > 0
    val isSelectedAboveAvg = activePoint.count > averageCount && activePoint.count > 0
    val sharePercent = if (totalCount > 0) {
        ((activePoint.count.toFloat() / totalCount) * 100f).toInt()
    } else {
        0
    }
    val statusBadgeText = when {
        activePoint.count == 0 -> "Rest"
        isSelectedPeak -> "Peak"
        isSelectedAboveAvg -> "Above avg"
        else -> "Active"
    }
    val statusBadgeBg = when {
        activePoint.count == 0 -> BookTrialBadgeBg
        isSelectedPeak -> BookTrialClaySoft
        else -> BookTrialOliveSoft
    }
    val statusBadgeFg = when {
        activePoint.count == 0 -> BookTrialInkMuted
        isSelectedPeak -> BookTrialClayDark
        else -> SageDeep
    }
    val sessionWord = if (activePoint.count == 1) "session" else "sessions"
    var canvasDragAccumulator by remember { mutableFloatStateOf(0f) }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(ChartContainerBg, TrendsPanelShape)
            .border(1.dp, BookTrialBorder, TrendsPanelShape)
            .padding(horizontal = 14.dp, vertical = 14.dp)
            .testTag("portal_attendance_chart")
    ) {
        // Live inspection header strip (fixed layout height, no jump on tap)
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.weight(1f)
            ) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .background(
                            color = when {
                                activePoint.count == 0 -> BookTrialBorder
                                isSelectedPeak -> BookTrialClayDark
                                else -> SageDeep
                            },
                            shape = CircleShape
                        )
                )
                Text(
                    text = "${activePoint.label} · ${activePoint.count} $sessionWord",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = BookTrialInk,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .background(statusBadgeBg, ChartCalloutBadgeShape)
                        .padding(horizontal = 8.dp, vertical = 3.dp)
                ) {
                    Text(
                        text = if (activePoint.count > 0) "$statusBadgeText · $sharePercent%" else statusBadgeText,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = statusBadgeFg,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }

            Spacer(modifier = Modifier.width(6.dp))

            // Average benchmark chip
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                modifier = Modifier
                    .background(BookTrialCardSurface, ChartCalloutBadgeShape)
                    .border(1.dp, BookTrialBorder, ChartCalloutBadgeShape)
                    .padding(horizontal = 8.dp, vertical = 3.dp)
            ) {
                Canvas(modifier = Modifier.size(width = 14.dp, height = 4.dp)) {
                    drawLine(
                        color = ChartAvgLineColor,
                        start = Offset(0f, size.height / 2f),
                        end = Offset(size.width, size.height / 2f),
                        strokeWidth = 1.6.dp.toPx(),
                        pathEffect = ChartAvgDashEffect
                    )
                }
                Text(
                    text = averageLabel,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Medium,
                    color = BookTrialInkSoft,
                    maxLines = 1,
                    softWrap = false
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Compact numeric counts aligned with each stem
        Row(
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth()
        ) {
            points.forEachIndexed { idx, p ->
                val isSelected = idx == safeSelectedIndex
                val isPeak = p.count == maxCount && p.count > 0
                Text(
                    text = if (p.count > 0) "${p.count}" else "—",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = if (isSelected || isPeak) FontWeight.Bold else FontWeight.Medium,
                    color = when {
                        isSelected && p.count > 0 -> if (isPeak) BookTrialClayDark else SageDeep
                        isPeak -> BookTrialClayDark
                        p.count > 0 -> BookTrialInkSoft
                        else -> BookTrialInkMuted.copy(alpha = 0.65f)
                    },
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    softWrap = false,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        Spacer(modifier = Modifier.height(4.dp))

        // Botanical Lollipop Stem & Bead Canvas with drag sliding and tap inspection
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(148.dp)
                .graphicsLayer {}
                .pointerInput(points, onSlidePrevious, onSlideNext) {
                    detectHorizontalDragGestures(
                        onDragStart = { canvasDragAccumulator = 0f },
                        onDragEnd = {
                            if (canvasDragAccumulator > 40f) {
                                onSlidePrevious()
                            } else if (canvasDragAccumulator < -40f) {
                                onSlideNext()
                            }
                            canvasDragAccumulator = 0f
                        },
                        onHorizontalDrag = { change, dragAmount ->
                            change.consume()
                            canvasDragAccumulator += dragAmount
                        }
                    )
                }
                .pointerInput(points) {
                    detectTapGestures { offset ->
                        if (size.width > 0 && points.isNotEmpty()) {
                            val slotW = size.width.toFloat() / points.size
                            val tapped = (offset.x / slotW).toInt().coerceIn(0, points.lastIndex)
                            selectedIndex = tapped
                        }
                    }
                }
        ) {
            chartCache.ensure(size.width, size.height, this)
            val progress = revealProgress.value
            val slotW = size.width / points.size.coerceAtLeast(1)
            val bottomY = chartCache.bottomY
            val usableH = chartCache.usableH
            val trackW = (slotW * 0.62f).coerceIn(chartCache.trackMinW, chartCache.trackMaxW)
            val trackRadius = CornerRadius(trackW / 2f, trackW / 2f)

            // Soft capsule track slots behind each lollipop stem
            for (idx in points.indices) {
                val cx = idx * slotW + slotW / 2f
                val isSelected = idx == safeSelectedIndex
                val left = cx - trackW / 2f
                drawRoundRect(
                    color = if (isSelected) ChartTrackSelectedColor else ChartTrackDefaultColor,
                    topLeft = Offset(left, chartCache.trackTopY),
                    size = Size(trackW, chartCache.trackH),
                    cornerRadius = trackRadius
                )
                drawRoundRect(
                    color = if (isSelected) ChartTrackSelectedBorder else ChartTrackDefaultBorder,
                    topLeft = Offset(left, chartCache.trackTopY),
                    size = Size(trackW, chartCache.trackH),
                    cornerRadius = trackRadius,
                    style = chartCache.trackStroke
                )
            }

            // Whisper-light quarter guide hairlines (mid + peak)
            val midY = bottomY - usableH * 0.5f
            drawLine(
                color = ChartGuideLineColor,
                start = Offset(0f, midY),
                end = Offset(size.width, midY),
                strokeWidth = chartCache.guideStrokeW,
                pathEffect = ChartGuideDashEffect
            )

            // Horizontal dashed average benchmark line
            if (averageCount > 0f) {
                val avgRatio = (averageCount / maxCount).coerceIn(0f, 1f)
                val avgY = bottomY - (usableH * avgRatio).coerceAtLeast(chartCache.minStemH)
                drawLine(
                    color = ChartAvgLineColor,
                    start = Offset(chartCache.avgCapR, avgY),
                    end = Offset(size.width - chartCache.avgCapR, avgY),
                    strokeWidth = chartCache.avgStrokeW,
                    pathEffect = ChartAvgDashEffect
                )
                drawCircle(
                    color = ChartAvgLineColor,
                    radius = chartCache.avgCapR,
                    center = Offset(chartCache.avgCapR, avgY)
                )
            }

            // Grounded baseline
            drawLine(
                color = BookTrialBorder,
                start = Offset(0f, bottomY),
                end = Offset(size.width, bottomY),
                strokeWidth = chartCache.baselineStrokeW
            )

            // Lollipop stems, subtle mala ticks, and glowing bead heads
            for (idx in points.indices) {
                val p = points[idx]
                val cx = idx * slotW + slotW / 2f
                val isSelected = idx == safeSelectedIndex
                val isPeak = p.count == maxCount && p.count > 0

                if (p.count > 0) {
                    val ratio = (p.count.toFloat() / maxCount).coerceIn(0f, 1f)
                    val targetStemH = (usableH * ratio).coerceAtLeast(chartCache.minStemH)
                    val animatedStemH = targetStemH * progress
                    val headY = bottomY - animatedStemH

                    // Tapered vertical stem
                    drawLine(
                        brush = if (isPeak) chartCache.peakStemBrush!! else chartCache.activeStemBrush!!,
                        start = Offset(cx, bottomY),
                        end = Offset(cx, headY),
                        strokeWidth = if (isSelected) chartCache.stemSelectedStrokeW else chartCache.stemStrokeW,
                        cap = StrokeCap.Round
                    )

                    // Grounded root dot on baseline
                    drawCircle(
                        color = if (isPeak) BookTrialClay else BookTrialOlive,
                        radius = chartCache.rootDotR,
                        center = Offset(cx, bottomY)
                    )

                    // Delicate rhythm beads along taller stems
                    val baseBeadR = if (isPeak) chartCache.peakBeadR else chartCache.activeBeadR
                    val beadR = if (isSelected) baseBeadR + chartCache.selectedBeadBoost else baseBeadR
                    val tickStart = bottomY - chartCache.beadTickStep
                    val tickLimit = headY + beadR + chartCache.beadTickStep * 0.55f
                    var tickY = tickStart
                    while (tickY > tickLimit) {
                        drawCircle(
                            color = StemBeadHighlightColor,
                            radius = chartCache.beadTickR,
                            center = Offset(cx, tickY)
                        )
                        tickY -= chartCache.beadTickStep
                    }

                    // Glowing bead head (halo + optional orbital ring + core + cream pearl)
                    val haloColor = if (isPeak) PeakBeadHaloColor else ActiveBeadHaloColor
                    val ringColor = if (isPeak) PeakBeadRingColor else ActiveBeadRingColor
                    val coreColor = when {
                        isPeak && isSelected -> BookTrialClayDark
                        isPeak -> BookTrialClay
                        isSelected -> SageDeep
                        else -> BookTrialOlive
                    }
                    val headCenter = Offset(cx, headY)

                    drawCircle(
                        color = haloColor,
                        radius = beadR + chartCache.haloBoost * (if (isSelected) 1.15f else 0.72f),
                        center = headCenter
                    )
                    if (isSelected || isPeak) {
                        drawCircle(
                            color = ringColor,
                            radius = beadR + chartCache.ringBoost,
                            center = headCenter,
                            style = chartCache.orbitalRingStroke
                        )
                    }
                    drawCircle(
                        color = coreColor,
                        radius = beadR,
                        center = headCenter
                    )
                    drawCircle(
                        color = BookTrialCardSurface,
                        radius = if (isSelected) chartCache.pearlR * 1.15f else chartCache.pearlR,
                        center = headCenter
                    )
                } else {
                    // Calm hollow rest ring on baseline
                    val restCenter = Offset(cx, bottomY)
                    drawCircle(
                        color = BookTrialInputSurface,
                        radius = chartCache.restRingR,
                        center = restCenter
                    )
                    drawCircle(
                        color = if (isSelected) BookTrialClay else BookTrialBorder,
                        radius = chartCache.restRingR,
                        center = restCenter,
                        style = chartCache.restRingStroke
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(4.dp))

        // Interactive period axis labels (48dp min touch targets)
        Row(
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
        ) {
            points.forEachIndexed { idx, p ->
                val isSelected = idx == safeSelectedIndex
                val isPeak = p.count == maxCount && p.count > 0
                val labelText = "${p.label}: ${p.count} ${if (p.count == 1) "session" else "sessions"}"
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .clip(ChartLabelPillShape)
                        .semantics {
                            selected = isSelected
                            contentDescription = labelText
                        }
                        .clickable(role = Role.Tab) { selectedIndex = idx }
                        .testTag("portal_chart_bucket_$idx")
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .background(
                                color = when {
                                    isSelected && isPeak -> BookTrialClayDark
                                    isSelected -> BookTrialInk
                                    else -> Color.Transparent
                                },
                                shape = ChartLabelPillShape
                            )
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = p.label,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                            color = if (isSelected) BookTrialOnClay else BookTrialInkSoft,
                            textAlign = TextAlign.Center,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Clip
                        )
                    }
                }
            }
        }

        // Subtle footer legend
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 2.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                ChartLegendItem(dotColor = BookTrialClay, label = "Peak")
                ChartLegendItem(dotColor = BookTrialOlive, label = "Active")
                ChartLegendItem(dotColor = BookTrialBorder, label = "Rest", hollow = true)
            }
            Text(
                text = "Tap point to inspect",
                style = MaterialTheme.typography.labelSmall,
                color = BookTrialInkMuted,
                maxLines = 1,
                softWrap = false
            )
        }
    }
}

@Composable
private fun ChartLegendItem(
    dotColor: Color,
    label: String,
    hollow: Boolean = false
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Box(
            modifier = Modifier
                .size(7.dp)
                .then(
                    if (hollow) {
                        Modifier
                            .background(BookTrialInputSurface, CircleShape)
                            .border(1.3.dp, dotColor, CircleShape)
                    } else {
                        Modifier.background(dotColor, CircleShape)
                    }
                )
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = BookTrialInkMuted,
            maxLines = 1,
            softWrap = false
        )
    }
}
