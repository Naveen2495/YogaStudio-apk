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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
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

@Composable
fun PortalIntensityArcCard(
    metrics: YogicIntensityMetrics,
    modifier: Modifier = Modifier
) {
    val animatedFraction by animateFloatAsState(
        targetValue = (metrics.score / 100f).coerceIn(0f, 1f),
        animationSpec = tween(durationMillis = 950, easing = FastOutSlowInEasing),
        label = "intensityArcProgress"
    )

    Surface(
        shape = RoundedCornerShape(22.dp),
        color = BookTrialCardSurface,
        shadowElevation = 3.dp,
        modifier = modifier
            .fillMaxWidth()
            .border(1.dp, BookTrialBorder, RoundedCornerShape(22.dp))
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
                        .clip(CircleShape)
                        .background(BookTrialClaySoft)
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
                    Canvas(modifier = Modifier.size(228.dp)) {
                        val startAngle = 145f
                        val totalSweep = 250f
                        val arcStroke = 18.dp.toPx()
                        val inset = arcStroke + 12.dp.toPx()
                        val arcTopLeft = Offset(inset, inset)
                        val arcSize = Size(size.width - inset * 2f, size.height - inset * 2f)
                        val center = Offset(size.width / 2f, size.height / 2f)
                        val arcRadius = arcSize.width / 2f

                        // Outer delicate tick ring
                        val tickCount = 24
                        val tickOuterR = arcRadius + arcStroke / 2f + 10.dp.toPx()
                        val tickInnerR = arcRadius + arcStroke / 2f + 4.dp.toPx()
                        for (i in 0..tickCount) {
                            val tickFraction = i.toFloat() / tickCount
                            val angleDeg = startAngle + totalSweep * tickFraction
                            val rad = Math.toRadians(angleDeg.toDouble())
                            val cosA = cos(rad).toFloat()
                            val sinA = sin(rad).toFloat()
                            val activeTick = tickFraction <= animatedFraction && metrics.score > 0
                            drawLine(
                                color = if (activeTick) BookTrialClay else BookTrialBorder,
                                start = Offset(center.x + tickInnerR * cosA, center.y + tickInnerR * sinA),
                                end = Offset(center.x + tickOuterR * cosA, center.y + tickOuterR * sinA),
                                strokeWidth = if (i % 6 == 0) 2.2.dp.toPx() else 1.2.dp.toPx(),
                                cap = StrokeCap.Round
                            )
                        }

                        // Inner subtle guide ring
                        drawArc(
                            color = BookTrialBorder.copy(alpha = 0.65f),
                            startAngle = startAngle,
                            sweepAngle = totalSweep,
                            useCenter = false,
                            topLeft = Offset(inset + 16.dp.toPx(), inset + 16.dp.toPx()),
                            size = Size(arcSize.width - 32.dp.toPx(), arcSize.height - 32.dp.toPx()),
                            style = Stroke(width = 1.5.dp.toPx(), cap = StrokeCap.Round)
                        )

                        // Ambient background arc track
                        drawArc(
                            color = BookTrialBadgeBg,
                            startAngle = startAngle,
                            sweepAngle = totalSweep,
                            useCenter = false,
                            topLeft = arcTopLeft,
                            size = arcSize,
                            style = Stroke(width = arcStroke, cap = StrokeCap.Round)
                        )

                        // Active gradient arc
                        if (animatedFraction > 0.005f) {
                            val activeSweep = (totalSweep * animatedFraction).coerceAtLeast(2f)

                            // Subtle glow behind active arc
                            drawArc(
                                color = BookTrialClay.copy(alpha = 0.14f),
                                startAngle = startAngle,
                                sweepAngle = activeSweep,
                                useCenter = false,
                                topLeft = arcTopLeft,
                                size = arcSize,
                                style = Stroke(width = arcStroke + 8.dp.toPx(), cap = StrokeCap.Round)
                            )

                            drawArc(
                                brush = Brush.linearGradient(
                                    colors = listOf(BookTrialClaySoft, BookTrialClay, BookTrialClayDark, BookTrialOlive),
                                    start = Offset(0f, size.height),
                                    end = Offset(size.width, 0f)
                                ),
                                startAngle = startAngle,
                                sweepAngle = activeSweep,
                                useCenter = false,
                                topLeft = arcTopLeft,
                                size = arcSize,
                                style = Stroke(width = arcStroke, cap = StrokeCap.Round)
                            )

                            // Indicator orb at tip
                            val tipAngle = Math.toRadians((startAngle + activeSweep).toDouble())
                            val tipCenter = Offset(
                                x = center.x + arcRadius * cos(tipAngle).toFloat(),
                                y = center.y + arcRadius * sin(tipAngle).toFloat()
                            )
                            drawCircle(
                                color = BookTrialClay.copy(alpha = 0.35f),
                                radius = 11.dp.toPx(),
                                center = tipCenter
                            )
                            drawCircle(
                                color = BookTrialCardSurface,
                                radius = 6.5.dp.toPx(),
                                center = tipCenter
                            )
                            drawCircle(
                                color = BookTrialInk,
                                radius = 3.5.dp.toPx(),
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
                                .clip(RoundedCornerShape(999.dp))
                                .background(BookTrialClaySoft)
                                .border(1.dp, BookTrialBorder, RoundedCornerShape(999.dp))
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
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (active) BookTrialClay else BookTrialInputSurface)
                                .border(
                                    width = 1.dp,
                                    color = if (active) BookTrialClayDark else BookTrialBorder,
                                    shape = RoundedCornerShape(12.dp)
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
                    .clip(RoundedCornerShape(14.dp))
                    .background(BookTrialBadgeBg.copy(alpha = 0.8f))
                    .border(1.dp, BookTrialBorder, RoundedCornerShape(14.dp))
                    .padding(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .padding(top = 4.dp)
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(BookTrialClayDark)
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
            .clip(RoundedCornerShape(12.dp))
            .background(BookTrialInputSurface)
            .border(1.dp, BookTrialBorder, RoundedCornerShape(12.dp))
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
