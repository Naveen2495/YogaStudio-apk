package com.samyukthayoga.studio.ui.screens.memberportal

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.samyukthayoga.studio.data.model.MilestoneProgress
import com.samyukthayoga.studio.data.model.MilestoneSystem
import com.samyukthayoga.studio.ui.components.StatusPill
import com.samyukthayoga.studio.ui.theme.InkMuted
import com.samyukthayoga.studio.ui.theme.InkPrimary
import com.samyukthayoga.studio.ui.theme.InkSecondary
import com.samyukthayoga.studio.ui.theme.SagePrimary
import com.samyukthayoga.studio.ui.theme.SageSoft
import com.samyukthayoga.studio.ui.theme.StatusWarning
import com.samyukthayoga.studio.ui.theme.StatusWarningBg
import com.samyukthayoga.studio.ui.theme.WarmBorder
import com.samyukthayoga.studio.ui.theme.WarmSurface
import com.samyukthayoga.studio.ui.theme.WarmSurfaceSubtle

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MilestoneTrackerSection(
    progress: MilestoneProgress,
    currentStreak: Int,
    attendanceRate: Int
) {
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = WarmSurface),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, WarmBorder, RoundedCornerShape(16.dp))
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.padding(16.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Default.EmojiEvents, contentDescription = null, tint = StatusWarning)
                    Text("Yogic Milestone Path", style = MaterialTheme.typography.titleMedium, color = InkPrimary)
                }
                StatusPill("${progress.totalClasses} Sessions", SageSoft, SagePrimary)
            }

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "${progress.currentSolidification.rewardBadge} ${progress.currentSolidification.title}",
                        style = MaterialTheme.typography.titleSmall,
                        color = InkPrimary
                    )
                    val nextLabel = progress.nextSolidification?.let {
                        "Next: ${it.title} (${it.targetCount})"
                    } ?: "Mastery Reached"
                    Text(text = nextLabel, style = MaterialTheme.typography.bodySmall, color = InkMuted)
                }
                LinearProgressIndicator(
                    progress = { progress.solidificationPercent },
                    color = SagePrimary,
                    trackColor = WarmSurfaceSubtle,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(RoundedCornerShape(999.dp))
                )
            }

            // Solidification Path Milestones
            Text("Solidification Path", style = MaterialTheme.typography.labelLarge, color = InkSecondary)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                MilestoneSystem.SOLIDIFICATION_PATH.forEach { def ->
                    val unlocked = progress.totalClasses >= def.targetCount
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (unlocked) SageSoft else WarmSurfaceSubtle)
                            .border(1.dp, if (unlocked) SagePrimary else WarmBorder, RoundedCornerShape(12.dp))
                            .padding(horizontal = 10.dp, vertical = 8.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(def.rewardBadge, style = MaterialTheme.typography.titleMedium)
                            Spacer(modifier = Modifier.width(6.dp))
                            Column {
                                Text(
                                    text = def.title,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = if (unlocked) FontWeight.Bold else FontWeight.Medium,
                                    color = if (unlocked) SagePrimary else InkMuted
                                )
                                Text(
                                    text = "${def.targetCount} classes",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = InkMuted
                                )
                            }
                        }
                    }
                }
            }

            // Intensity Arc
            Text(
                text = "Intensity Arc (Streak: $currentStreak d • Consistency: $attendanceRate%)",
                style = MaterialTheme.typography.labelLarge,
                color = InkSecondary
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                MilestoneSystem.INTENSITY_ARC.forEach { arc ->
                    val unlocked = currentStreak >= arc.targetCount
                    StatusPill(
                        text = "${arc.rewardBadge} ${arc.title} (${arc.targetCount}d)",
                        containerColor = if (unlocked) StatusWarningBg else WarmSurfaceSubtle,
                        contentColor = if (unlocked) StatusWarning else InkMuted
                    )
                }
            }
        }
    }
}
