package com.samyukthayoga.studio.ui.screens.memberportal

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.AccessibilityNew
import androidx.compose.material.icons.filled.Air
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Eco
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.SelfImprovement
import androidx.compose.material.icons.filled.Spa
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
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

private val MilestoneCardShape = RoundedCornerShape(22.dp)
private val MilestoneTopCardShape = RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp)
private val MilestoneBottomCardShape = RoundedCornerShape(bottomStart = 22.dp, bottomEnd = 22.dp)
private val MilestoneCardBorder = BorderStroke(1.dp, BookTrialBorder)
private val MilestonePillShape = RoundedCornerShape(999.dp)
private val MilestoneBannerShape = RoundedCornerShape(16.dp)
private val MilestoneButtonShape = RoundedCornerShape(14.dp)
private val MilestoneStepCardShape = RoundedCornerShape(16.dp)
private val MilestoneBannerBrush = Brush.horizontalGradient(colors = listOf(BookTrialClayDark, BookTrialClay))
private val MilestoneTrackBg = BookTrialOnClay.copy(alpha = 0.25f)
private val MilestoneCurrentGlow = BookTrialClay.copy(alpha = 0.22f)
private val MilestoneCurrentStepBg = BookTrialClaySoft.copy(alpha = 0.72f)
private val MilestoneCompletedStepBg = BookTrialOliveSoft.copy(alpha = 0.7f)
private val MilestoneUpcomingStepBg = BookTrialInputSurface.copy(alpha = 0.85f)
private val MilestoneCompletedStepBorder = BookTrialOlive.copy(alpha = 0.55f)

@Composable
fun MilestoneTrackerSection(
    progress: MilestoneProgress,
    journeyNodes: List<MilestoneJourneyNode>,
    onOpenRewards: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = MilestoneCardShape,
        color = BookTrialCardSurface,
        shadowElevation = 0.dp,
        border = MilestoneCardBorder,
        modifier = modifier
            .fillMaxWidth()
            .testTag("portal_milestone_path_card")
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            MilestoneTrackerHeaderContent(
                progress = progress,
                journeyNodes = journeyNodes,
                modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 20.dp, bottom = 16.dp)
            )
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
            ) {
                journeyNodes.forEachIndexed { idx, node ->
                    MilestonePathwayStep(
                        node = node,
                        isFirst = idx == 0,
                        isLast = idx == journeyNodes.lastIndex
                    )
                }
            }
            if (onOpenRewards != null) {
                Box(modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 20.dp)) {
                    MilestoneRewardsButton(onOpenRewards = onOpenRewards)
                }
            } else {
                Spacer(modifier = Modifier.height(20.dp))
            }
        }
    }
}

@Composable
fun MilestoneTrackerHeaderCard(
    progress: MilestoneProgress,
    journeyNodes: List<MilestoneJourneyNode>,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .background(BookTrialCardSurface, MilestoneTopCardShape)
            .drawBehind {
                val stroke = 1.dp.toPx()
                val r = 22.dp.toPx()
                drawLine(BookTrialBorder, Offset(0f, r), Offset(0f, size.height), strokeWidth = stroke)
                drawLine(BookTrialBorder, Offset(size.width, r), Offset(size.width, size.height), strokeWidth = stroke)
                drawLine(BookTrialBorder, Offset(r, 0f), Offset(size.width - r, 0f), strokeWidth = stroke)
            }
            .padding(start = 20.dp, end = 20.dp, top = 20.dp, bottom = 14.dp)
            .testTag("portal_milestone_path_card")
    ) {
        MilestoneTrackerHeaderContent(
            progress = progress,
            journeyNodes = journeyNodes
        )
    }
}

@Composable
fun MilestonePathwayStepRow(
    node: MilestoneJourneyNode,
    isFirst: Boolean,
    isLast: Boolean,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .background(BookTrialCardSurface)
            .drawBehind {
                val stroke = 1.dp.toPx()
                drawLine(BookTrialBorder, Offset(0f, 0f), Offset(0f, size.height), strokeWidth = stroke)
                drawLine(BookTrialBorder, Offset(size.width, 0f), Offset(size.width, size.height), strokeWidth = stroke)
            }
            .padding(horizontal = 20.dp)
    ) {
        MilestonePathwayStep(
            node = node,
            isFirst = isFirst,
            isLast = isLast
        )
    }
}

@Composable
fun MilestoneTrackerFooterCard(
    onOpenRewards: (() -> Unit)?,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .background(BookTrialCardSurface, MilestoneBottomCardShape)
            .drawBehind {
                val stroke = 1.dp.toPx()
                val r = 22.dp.toPx()
                drawLine(BookTrialBorder, Offset(0f, 0f), Offset(0f, size.height - r), strokeWidth = stroke)
                drawLine(BookTrialBorder, Offset(size.width, 0f), Offset(size.width, size.height - r), strokeWidth = stroke)
                drawLine(BookTrialBorder, Offset(r, size.height), Offset(size.width - r, size.height), strokeWidth = stroke)
            }
            .padding(start = 20.dp, end = 20.dp, top = 14.dp, bottom = 20.dp)
    ) {
        if (onOpenRewards != null) {
            MilestoneRewardsButton(onOpenRewards = onOpenRewards)
        }
    }
}

@Composable
private fun MilestoneTrackerHeaderContent(
    progress: MilestoneProgress,
    journeyNodes: List<MilestoneJourneyNode>,
    modifier: Modifier = Modifier
) {
    val completedCount = remember(journeyNodes) {
        journeyNodes.count { it.status == MilestoneStageStatus.COMPLETED }
    }
    Column(
        verticalArrangement = Arrangement.spacedBy(16.dp),
        modifier = modifier.fillMaxWidth()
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
                    .background(BookTrialBadgeBg, MilestonePillShape)
                    .border(1.dp, BookTrialBorder, MilestonePillShape)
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

        Column(
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier
                .fillMaxWidth()
                .background(MilestoneBannerBrush, MilestoneBannerShape)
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
                trackColor = MilestoneTrackBg,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(7.dp)
                    .clip(MilestonePillShape)
            )
        }
    }
}

@Composable
private fun MilestoneRewardsButton(
    onOpenRewards: () -> Unit
) {
    OutlinedButton(
        onClick = onOpenRewards,
        shape = MilestoneButtonShape,
        modifier = Modifier
            .fillMaxWidth()
            .height(48.dp)
            .testTag("milestone_open_rewards_button")
    ) {
        Icon(
            imageVector = Icons.Default.EmojiEvents,
            contentDescription = null,
            tint = BookTrialClayDark,
            modifier = Modifier.size(18.dp)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = "View Achievement Rewards",
            fontWeight = FontWeight.SemiBold,
            color = BookTrialClayDark
        )
        Spacer(modifier = Modifier.width(6.dp))
        Icon(
            imageVector = Icons.AutoMirrored.Filled.ArrowForward,
            contentDescription = null,
            tint = BookTrialClayDark,
            modifier = Modifier.size(16.dp)
        )
    }
}

@Composable
private fun MilestonePathwayStep(
    node: MilestoneJourneyNode,
    isFirst: Boolean,
    isLast: Boolean
) {
    val isCompleted = node.status == MilestoneStageStatus.COMPLETED
    val isCurrent = node.status == MilestoneStageStatus.CURRENT
    val icon = milestoneVectorForKey(node.iconKey)
    val topColor = if (isCompleted || isCurrent) BookTrialClay else BookTrialBorder
    val bottomColor = if (isCompleted) BookTrialOlive else BookTrialBorder

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .drawBehind {
                val centerX = 23.dp.toPx()
                val markerCenterY = 26.dp.toPx()
                val lineWidth = 3.dp.toPx()

                if (!isFirst) {
                    drawLine(
                        color = topColor,
                        start = Offset(centerX, 0f),
                        end = Offset(centerX, markerCenterY),
                        strokeWidth = lineWidth,
                        cap = StrokeCap.Round
                    )
                }
                if (!isLast) {
                    drawLine(
                        color = bottomColor,
                        start = Offset(centerX, markerCenterY),
                        end = Offset(centerX, size.height),
                        strokeWidth = lineWidth,
                        cap = StrokeCap.Round
                    )
                }
            }
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(start = 3.dp, top = 6.dp)
                .size(40.dp)
        ) {
            if (isCurrent) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .background(MilestoneCurrentGlow, CircleShape)
                )
            }
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(if (isCurrent) 32.dp else 36.dp)
                    .background(
                        when {
                            isCompleted -> BookTrialClay
                            isCurrent -> BookTrialClaySoft
                            else -> BookTrialInputSurface
                        },
                        CircleShape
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

        Column(
            verticalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 56.dp, bottom = if (isLast) 0.dp else 12.dp)
                .background(
                    when {
                        isCurrent -> MilestoneCurrentStepBg
                        isCompleted -> MilestoneCompletedStepBg
                        else -> MilestoneUpcomingStepBg
                    },
                    MilestoneStepCardShape
                )
                .border(
                    width = if (isCurrent) 1.5.dp else 1.dp,
                    color = when {
                        isCurrent -> BookTrialClay
                        isCompleted -> MilestoneCompletedStepBorder
                        else -> BookTrialBorder
                    },
                    shape = MilestoneStepCardShape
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
                                .background(BookTrialClayDark, MilestonePillShape)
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
                                .background(BookTrialClay, MilestonePillShape)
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
                                .clip(MilestonePillShape)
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
    "workspace_premium" -> Icons.Default.WorkspacePremium
    else -> Icons.Default.AutoAwesome
}
