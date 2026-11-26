package com.samyukthayoga.studio.ui.screens.memberportal

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccessibilityNew
import androidx.compose.material.icons.filled.Air
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Eco
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.SelfImprovement
import androidx.compose.material.icons.filled.Spa
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.samyukthayoga.studio.data.model.MilestoneJourneyNode
import com.samyukthayoga.studio.data.model.MilestoneProgress
import com.samyukthayoga.studio.data.model.MilestoneStageStatus
import com.samyukthayoga.studio.ui.theme.BookTrialBadgeBg
import com.samyukthayoga.studio.ui.theme.BookTrialBorder
import com.samyukthayoga.studio.ui.theme.BookTrialCardSurface
import com.samyukthayoga.studio.ui.theme.BookTrialClay
import com.samyukthayoga.studio.ui.theme.BookTrialClayDark
import com.samyukthayoga.studio.ui.theme.BookTrialClaySoft
import com.samyukthayoga.studio.ui.theme.BookTrialCream
import com.samyukthayoga.studio.ui.theme.BookTrialInk
import com.samyukthayoga.studio.ui.theme.BookTrialInkMuted
import com.samyukthayoga.studio.ui.theme.BookTrialInkSoft
import com.samyukthayoga.studio.ui.theme.BookTrialInputSurface
import com.samyukthayoga.studio.ui.theme.BookTrialOlive
import com.samyukthayoga.studio.ui.theme.BookTrialOliveSoft
import com.samyukthayoga.studio.ui.theme.BookTrialOnClay
import com.samyukthayoga.studio.ui.theme.PlayfairDisplayFontFamily
import com.samyukthayoga.studio.ui.theme.SageDeep

@Composable
fun MilestoneTrackerSection(
    progress: MilestoneProgress,
    journeyNodes: List<MilestoneJourneyNode>,
    modifier: Modifier = Modifier
) {
    val completedCount = journeyNodes.count { it.status == MilestoneStageStatus.COMPLETED }
    val transition = rememberInfiniteTransition(label = "currentStageGlow")
    val pulseAlpha by transition.animateFloat(
        initialValue = 0.25f,
        targetValue = 0.65f,
        animationSpec = infiniteRepeatable(
            animation = tween(1600),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulseAlpha"
    )

    Surface(
        shape = RoundedCornerShape(22.dp),
        color = BookTrialCardSurface,
        shadowElevation = 3.dp,
        modifier = modifier
            .fillMaxWidth()
            .border(1.dp, BookTrialBorder, RoundedCornerShape(22.dp))
            .testTag("portal_milestone_path_card")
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
                        text = "Yogic Milestone Path",
                        fontFamily = PlayfairDisplayFontFamily,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 23.sp,
                        letterSpacing = 0.15.sp,
                        color = BookTrialInk
                    )
                    Text(
                        text = "$completedCount of ${journeyNodes.size} stages embodied • ${progress.totalClasses} classes completed",
                        style = MaterialTheme.typography.bodySmall,
                        color = BookTrialInkMuted
                    )
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .background(BookTrialBadgeBg)
                        .border(1.dp, BookTrialBorder, RoundedCornerShape(999.dp))
                        .padding(horizontal = 10.dp, vertical = 5.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.EmojiEvents,
                        contentDescription = null,
                        tint = BookTrialClayDark,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = "${progress.totalClasses} Mats",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = BookTrialClayDark
                    )
                }
            }

            // Overall stage progress summary banner
            Column(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(BookTrialClayDark, BookTrialClay)
                        )
                    )
                    .padding(14.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = if (progress.totalClasses == 0) {
                            "Begin Stage 1: Yoga Beginner"
                        } else {
                            "Current Focus: ${progress.nextSolidification?.title ?: progress.currentSolidification.title}"
                        },
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = BookTrialOnClay
                    )
                    Text(
                        text = progress.nextSolidification?.let {
                            "${progress.totalClasses}/${it.targetCount}"
                        } ?: "Mastered",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = BookTrialCream
                    )
                }
                LinearProgressIndicator(
                    progress = { progress.solidificationPercent },
                    color = BookTrialCream,
                    trackColor = BookTrialOnClay.copy(alpha = 0.25f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(7.dp)
                        .clip(RoundedCornerShape(999.dp))
                )
            }

            // Flowing Visual Pathway
            Column(modifier = Modifier.fillMaxWidth()) {
                journeyNodes.forEachIndexed { idx, node ->
                    MilestonePathwayStep(
                        node = node,
                        isFirst = idx == 0,
                        isLast = idx == journeyNodes.lastIndex,
                        pulseAlpha = pulseAlpha
                    )
                }
            }
        }
    }
}

@Composable
private fun MilestonePathwayStep(
    node: MilestoneJourneyNode,
    isFirst: Boolean,
    isLast: Boolean,
    pulseAlpha: Float
) {
    val isCompleted = node.status == MilestoneStageStatus.COMPLETED
    val isCurrent = node.status == MilestoneStageStatus.CURRENT
    val icon = milestoneVectorForKey(node.iconKey)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min)
    ) {
        // Left flowing pathway column (lines + node marker)
        Box(
            contentAlignment = Alignment.TopCenter,
            modifier = Modifier
                .width(46.dp)
                .fillMaxHeight()
        ) {
            Canvas(modifier = Modifier.matchParentSize()) {
                val centerX = size.width / 2f
                val markerCenterY = 26.dp.toPx()

                if (!isFirst) {
                    drawLine(
                        brush = Brush.verticalGradient(
                            colors = if (isCompleted || isCurrent) {
                                listOf(BookTrialClay, BookTrialClayDark)
                            } else {
                                listOf(BookTrialBorder, BookTrialBorder)
                            },
                            startY = 0f,
                            endY = markerCenterY
                        ),
                        start = Offset(centerX, 0f),
                        end = Offset(centerX, markerCenterY),
                        strokeWidth = 3.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                }

                if (!isLast) {
                    drawLine(
                        brush = Brush.verticalGradient(
                            colors = if (isCompleted) {
                                listOf(BookTrialClay, BookTrialOlive)
                            } else {
                                listOf(BookTrialBorder, BookTrialBadgeBg)
                            },
                            startY = markerCenterY,
                            endY = size.height
                        ),
                        start = Offset(centerX, markerCenterY),
                        end = Offset(centerX, size.height),
                        strokeWidth = 3.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                }
            }

            // Node Marker
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .padding(top = 6.dp)
                    .size(40.dp)
                    .then(
                        if (isCurrent) {
                            Modifier
                                .clip(CircleShape)
                                .background(BookTrialClay.copy(alpha = pulseAlpha * 0.45f))
                                .padding(4.dp)
                        } else {
                            Modifier
                        }
                    )
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(if (isCurrent) 32.dp else 36.dp)
                        .clip(CircleShape)
                        .background(
                            when {
                                isCompleted -> BookTrialClay
                                isCurrent -> BookTrialClaySoft
                                else -> BookTrialInputSurface
                            }
                        )
                        .border(
                            width = if (isCurrent || isCompleted) 1.5.dp else 1.dp,
                            color = when {
                                isCompleted -> BookTrialClayDark
                                isCurrent -> BookTrialClay
                                else -> BookTrialBorder
                            },
                            shape = CircleShape
                        )
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = node.title,
                        tint = when {
                            isCompleted -> BookTrialOnClay
                            isCurrent -> BookTrialClayDark
                            else -> BookTrialInkMuted
                        },
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.width(10.dp))

        // Right Stage Detail Card
        Column(
            verticalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier
                .weight(1f)
                .padding(bottom = if (isLast) 0.dp else 12.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(
                    when {
                        isCurrent -> BookTrialClaySoft.copy(alpha = 0.72f)
                        isCompleted -> BookTrialOliveSoft.copy(alpha = 0.7f)
                        else -> BookTrialInputSurface.copy(alpha = 0.85f)
                    }
                )
                .border(
                    width = if (isCurrent) 1.5.dp else 1.dp,
                    color = when {
                        isCurrent -> BookTrialClay
                        isCompleted -> BookTrialOlive.copy(alpha = 0.55f)
                        else -> BookTrialBorder
                    },
                    shape = RoundedCornerShape(16.dp)
                )
                .padding(14.dp)
                .testTag("milestone_stage_${node.id}")
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "${node.stageNumber}. ${node.title}",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = if (isCompleted || isCurrent) BookTrialInk else BookTrialInkSoft,
                    modifier = Modifier.weight(1f)
                )
                Spacer(modifier = Modifier.width(8.dp))
                when (node.status) {
                    MilestoneStageStatus.COMPLETED -> {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .background(BookTrialClayDark)
                                .padding(horizontal = 8.dp, vertical = 3.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Check,
                                contentDescription = "Completed",
                                tint = BookTrialCream,
                                modifier = Modifier.size(12.dp)
                            )
                            Text(
                                text = node.badgeTitle,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = BookTrialOnClay
                            )
                        }
                    }

                    MilestoneStageStatus.CURRENT -> {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .background(BookTrialClay)
                                .padding(horizontal = 8.dp, vertical = 3.dp)
                        ) {
                            Text(
                                text = "Current Stage",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = BookTrialOnClay
                            )
                        }
                    }

                    MilestoneStageStatus.UPCOMING -> {
                        Text(
                            text = "${node.targetCount} classes",
                            style = MaterialTheme.typography.labelSmall,
                            color = BookTrialInkMuted
                        )
                    }
                }
            }

            Text(
                text = node.description,
                style = MaterialTheme.typography.bodySmall,
                color = if (node.status == MilestoneStageStatus.UPCOMING) BookTrialInkMuted else BookTrialInkSoft
            )

            when (node.status) {
                MilestoneStageStatus.COMPLETED -> {
                    val achievedText = node.achievementDate?.let { "Achieved on $it" } ?: "Milestone unlocked"
                    Text(
                        text = achievedText,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = SageDeep
                    )
                }

                MilestoneStageStatus.CURRENT -> {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "${(node.progressFraction * 100).toInt()}% toward stage",
                                style = MaterialTheme.typography.labelSmall,
                                color = BookTrialClayDark,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = "${node.classesRemaining} class(es) left",
                                style = MaterialTheme.typography.labelSmall,
                                color = BookTrialInkMuted
                            )
                        }
                        LinearProgressIndicator(
                            progress = { node.progressFraction },
                            color = BookTrialClay,
                            trackColor = BookTrialCardSurface,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(RoundedCornerShape(999.dp))
                        )
                    }
                }

                MilestoneStageStatus.UPCOMING -> {
                    Text(
                        text = "Badge: ${node.badgeTitle} • ${node.classesRemaining} classes away",
                        style = MaterialTheme.typography.labelSmall,
                        color = BookTrialInkMuted
                    )
                }
            }
        }
    }
}

private fun milestoneVectorForKey(key: String): ImageVector = when (key) {
    "spa" -> Icons.Default.Spa
    "self_improvement" -> Icons.Default.SelfImprovement
    "air" -> Icons.Default.Air
    "accessibility_new" -> Icons.Default.AccessibilityNew
    "eco" -> Icons.Default.Eco
    else -> Icons.Default.AutoAwesome
}
