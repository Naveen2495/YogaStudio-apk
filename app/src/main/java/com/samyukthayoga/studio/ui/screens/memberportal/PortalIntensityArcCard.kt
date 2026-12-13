package com.samyukthayoga.studio.ui.screens.memberportal

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.SelfImprovement
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.samyukthayoga.studio.data.model.IntensityZone
import com.samyukthayoga.studio.data.model.YogicIntensityMetrics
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
import com.samyukthayoga.studio.ui.theme.BookTrialOnClay
import com.samyukthayoga.studio.ui.theme.PlayfairDisplayFontFamily
import java.util.Locale
import kotlin.math.cos
import kotlin.math.sin

private val ArcCardShape = RoundedCornerShape(22.dp)
private val ArcPillShape = RoundedCornerShape(999.dp)
private val ArcMetricShape = RoundedCornerShape(12.dp)
private val ArcReflectionShape = RoundedCornerShape(14.dp)
private val ArcGuideColor = BookTrialBorder.copy(alpha = 0.65f)
private val ArcGlowColor = BookTrialClay.copy(alpha = 0.14f)
private val ArcTipHaloColor = BookTrialClay.copy(alpha = 0.35f)
private val ArcReflectionBg = BookTrialBadgeBg.copy(alpha = 0.8f)

@Composable
fun PortalIntensityArcCard(
    metrics: YogicIntensityMetrics,
    modifier: Modifier = Modifier
) {
    val animatedFractionState = animateFloatAsState(
        targetValue = (metrics.score / 100f).coerceIn(0f, 1f),
        animationSpec = tween(durationMillis = 950, easing = FastOutSlowInEasing),
        label = "intensityArcProgress"
    )

    val arcCache = remember { IntensityArcDrawCache() }

    Surface(
        shape = ArcCardShape,
        color = BookTrialCardSurface,
        shadowElevation = 0.dp,
        modifier = modifier
            .fillMaxWidth()
            .border(1.dp, BookTrialBorder, ArcCardShape)
            .testTag("portal_intensity_arc_card")
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(16.dp),
            modifier = Modifier.padding(20.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Yogic Intensity Arc",
                        fontFamily = PlayfairDisplayFontFamily,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 23.sp,
                        letterSpacing = 0.15.sp,
                        color = BookTrialInk
                    )
                    Text(
                        text = "Practice depth, cadence & consistency score",
                        style = MaterialTheme.typography.bodySmall,
                        color = BookTrialInkMuted
                    )
                }
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(38.dp)
                        .background(BookTrialClaySoft, CircleShape)
                ) {
                    Icon(
                        imageVector = Icons.Default.SelfImprovement,
                        contentDescription = null,
                        tint = BookTrialClay,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            // Layered Radial Gauge
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp)
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.size(228.dp)
                ) {
                    Canvas(
                        modifier = Modifier
                            .size(228.dp)
                            .graphicsLayer {}
                    ) {
                        arcCache.ensureFor(size.width, size.height, this)
                        val startAngle = 145f
                        val totalSweep = 250f
                        val arcTopLeft = arcCache.arcTopLeft
                        val arcSize = arcCache.arcSize
                        val center = arcCache.center
                        val arcRadius = arcCache.arcRadius
                        val tickOuterR = arcCache.tickOuterR
                        val tickInnerR = arcCache.tickInnerR

                        val animatedFraction = animatedFractionState.value
                        // Outer delicate tick ring (precomputed trig LUT)
                        for (i in 0..24) {
                            val tickFraction = i / 24f
                            val cosA = arcCache.tickCos[i]
                            val sinA = arcCache.tickSin[i]
                            val activeTick = tickFraction <= animatedFraction && metrics.score > 0
                            drawLine(
                                color = if (activeTick) BookTrialClay else BookTrialBorder,
                                start = Offset(center.x + tickInnerR * cosA, center.y + tickInnerR * sinA),
                                end = Offset(center.x + tickOuterR * cosA, center.y + tickOuterR * sinA),
                                strokeWidth = if (i % 6 == 0) arcCache.majorTickStrokePx else arcCache.minorTickStrokePx,
                                cap = StrokeCap.Round
                            )
                        }

                        // Inner subtle guide ring
                        drawArc(
                            color = ArcGuideColor,
                            startAngle = startAngle,
                            sweepAngle = totalSweep,
                            useCenter = false,
                            topLeft = arcCache.guideTopLeft,
                            size = arcCache.guideSize,
                            style = arcCache.guideStroke!!
                        )

                        // Ambient background arc track
                        drawArc(
                            color = BookTrialBadgeBg,
                            startAngle = startAngle,
                            sweepAngle = totalSweep,
                            useCenter = false,
                            topLeft = arcTopLeft,
                            size = arcSize,
                            style = arcCache.mainStroke!!
                        )

                        // Active gradient arc
                        if (animatedFraction > 0.005f) {
                            val activeSweep = (totalSweep * animatedFraction).coerceAtLeast(2f)

                            // Subtle glow behind active arc
                            drawArc(
                                color = ArcGlowColor,
                                startAngle = startAngle,
                                sweepAngle = activeSweep,
                                useCenter = false,
                                topLeft = arcTopLeft,
                                size = arcSize,
                                style = arcCache.glowStroke!!
                            )

                            drawArc(
                                brush = arcCache.activeBrush!!,
                                startAngle = startAngle,
                                sweepAngle = activeSweep,
                                useCenter = false,
                                topLeft = arcTopLeft,
                                size = arcSize,
                                style = arcCache.mainStroke!!
                            )

                            // Indicator orb at tip
                            val tipAngle = Math.toRadians((startAngle + activeSweep).toDouble())
                            val tipCenter = Offset(
                                x = center.x + arcRadius * cos(tipAngle).toFloat(),
                                y = center.y + arcRadius * sin(tipAngle).toFloat()
                            )
                            drawCircle(
                                color = ArcTipHaloColor,
                                radius = arcCache.tipHaloR,
                                center = tipCenter
                            )
                            drawCircle(
                                color = BookTrialCardSurface,
                                radius = arcCache.tipMidR,
                                center = tipCenter
                            )
                            drawCircle(
                                color = BookTrialInk,
                                radius = arcCache.tipInnerR,
                                center = tipCenter
                            )
                        }
                    }

                    // Prominent center score & active zone badge
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                        modifier = Modifier.padding(top = 8.dp)
                    ) {
                        Text(
                            text = "INTENSITY",
                            style = MaterialTheme.typography.labelSmall,
                            letterSpacing = 1.2.sp,
                            color = BookTrialInkMuted
                        )
                        Text(
                            text = "${metrics.score}",
                            fontFamily = PlayfairDisplayFontFamily,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 44.sp,
                            lineHeight = 46.sp,
                            color = BookTrialInk
                        )
                        Box(
                            modifier = Modifier
                                .background(BookTrialClaySoft, ArcPillShape)
                                .border(1.dp, BookTrialBorder, ArcPillShape)
                                .padding(horizontal = 12.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = metrics.zone.title,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = BookTrialClayDark
                            )
                        }
                    }
                }
            }

            // Supporting Metrics Row
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                ArcMetricPill(
                    label = "Consistency",
                    value = "${metrics.consistencyPercent}%",
                    modifier = Modifier.weight(1f)
                )
                ArcMetricPill(
                    label = "Frequency",
                    value = String.format(Locale.US, "%.1f/wk", metrics.sessionsPerWeek),
                    modifier = Modifier.weight(1f)
                )
                ArcMetricPill(
                    label = "Streak",
                    value = "${metrics.activeStreakDays} days",
                    modifier = Modifier.weight(1f)
                )
            }

            // 4 Labeled Intensity Zones
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "Practice Intensity Zones",
                    style = MaterialTheme.typography.labelMedium,
                    color = BookTrialInkSoft
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    IntensityZone.entries.forEach { zone ->
                        val active = zone == metrics.zone
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(2.dp),
                            modifier = Modifier
                                .weight(1f)
                                .background(if (active) BookTrialClay else BookTrialInputSurface, ArcMetricShape)
                                .border(
                                    width = 1.dp,
                                    color = if (active) BookTrialClayDark else BookTrialBorder,
                                    shape = ArcMetricShape
                                )
                                .padding(horizontal = 4.dp, vertical = 8.dp)
                        ) {
                            Text(
                                text = zone.shortTitle,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                color = if (active) BookTrialOnClay else BookTrialInk,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                textAlign = TextAlign.Center
                            )
                            Text(
                                text = zone.rangeLabel,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (active) BookTrialBadgeBg else BookTrialInkMuted,
                                maxLines = 1
                            )
                        }
                    }
                }
            }

            // Personalized Interpretation
            Row(
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .background(ArcReflectionBg, ArcReflectionShape)
                    .border(1.dp, BookTrialBorder, ArcReflectionShape)
                    .padding(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .padding(top = 4.dp)
                        .size(8.dp)
                        .background(BookTrialClayDark, CircleShape)
                )
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "${metrics.zone.title} Reflection",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = BookTrialInk
                    )
                    Text(
                        text = metrics.zone.interpretation,
                        style = MaterialTheme.typography.bodySmall,
                        color = BookTrialInkSoft
                    )
                }
            }
        }
    }
}

@Composable
private fun ArcMetricPill(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .background(BookTrialInputSurface, ArcMetricShape)
            .border(1.dp, BookTrialBorder, ArcMetricShape)
            .padding(vertical = 10.dp, horizontal = 8.dp)
    ) {
        Text(
            text = value,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = BookTrialInk,
            maxLines = 1
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = BookTrialInkMuted,
            maxLines = 1
        )
    }
}

private class IntensityArcDrawCache {
    var lastW = -1f
    var lastH = -1f
    var arcStrokePx = 0f
    var majorTickStrokePx = 2.2f
    var minorTickStrokePx = 1.2f
    var tickOuterR = 0f
    var tickInnerR = 0f
    var arcTopLeft = Offset.Zero
    var arcSize = Size.Zero
    var center = Offset.Zero
    var arcRadius = 0f
    var guideTopLeft = Offset.Zero
    var guideSize = Size.Zero
    var tipHaloR = 11f
    var tipMidR = 6.5f
    var tipInnerR = 3.5f

    var guideStroke: Stroke? = null
    var mainStroke: Stroke? = null
    var glowStroke: Stroke? = null
    var activeBrush: Brush? = null

    val tickCos = FloatArray(25) { i ->
        val angleDeg = 145f + 250f * (i / 24f)
        cos(Math.toRadians(angleDeg.toDouble())).toFloat()
    }
    val tickSin = FloatArray(25) { i ->
        val angleDeg = 145f + 250f * (i / 24f)
        sin(Math.toRadians(angleDeg.toDouble())).toFloat()
    }

    fun ensureFor(
        width: Float,
        height: Float,
        density: androidx.compose.ui.unit.Density
    ) {
        if (width == lastW && height == lastH && activeBrush != null) return
        lastW = width
        lastH = height
        with(density) {
            arcStrokePx = 18.dp.toPx()
            val guideStrokeWidth = 1.5.dp.toPx()
            val glowExtra = 8.dp.toPx()
            val inset = arcStrokePx + 12.dp.toPx()
            arcTopLeft = Offset(inset, inset)
            arcSize = Size(width - inset * 2f, height - inset * 2f)
            center = Offset(width / 2f, height / 2f)
            arcRadius = arcSize.width / 2f
            tickOuterR = arcRadius + arcStrokePx / 2f + 10.dp.toPx()
            tickInnerR = arcRadius + arcStrokePx / 2f + 4.dp.toPx()
            majorTickStrokePx = 2.2.dp.toPx()
            minorTickStrokePx = 1.2.dp.toPx()
            val guidePad = 16.dp.toPx()
            guideTopLeft = Offset(inset + guidePad, inset + guidePad)
            guideSize = Size(arcSize.width - guidePad * 2f, arcSize.height - guidePad * 2f)
            tipHaloR = 11.dp.toPx()
            tipMidR = 6.5.dp.toPx()
            tipInnerR = 3.5.dp.toPx()

            guideStroke = Stroke(width = guideStrokeWidth, cap = StrokeCap.Round)
            mainStroke = Stroke(width = arcStrokePx, cap = StrokeCap.Round)
            glowStroke = Stroke(width = arcStrokePx + glowExtra, cap = StrokeCap.Round)
        }
        activeBrush = Brush.linearGradient(
            colors = listOf(BookTrialClaySoft, BookTrialClay, BookTrialClayDark, BookTrialOlive),
            start = Offset(0f, height),
            end = Offset(width, 0f)
        )
    }
}
