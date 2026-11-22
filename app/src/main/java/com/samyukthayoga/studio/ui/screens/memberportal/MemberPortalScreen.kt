package com.samyukthayoga.studio.ui.screens.memberportal

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.EventAvailable
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.SelfImprovement
import androidx.compose.material.icons.filled.Spa
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.samyukthayoga.studio.data.model.AttendanceEntity
import com.samyukthayoga.studio.data.repository.StudioRepository
import com.samyukthayoga.studio.ui.theme.InkMuted
import com.samyukthayoga.studio.ui.theme.InkPrimary
import com.samyukthayoga.studio.ui.theme.InkSecondary
import com.samyukthayoga.studio.ui.theme.PlayfairDisplayFontFamily
import com.samyukthayoga.studio.ui.theme.PortalBorder
import com.samyukthayoga.studio.ui.theme.PortalBorderGold
import com.samyukthayoga.studio.ui.theme.PortalCream
import com.samyukthayoga.studio.ui.theme.PortalEmerald
import com.samyukthayoga.studio.ui.theme.PortalForest
import com.samyukthayoga.studio.ui.theme.PortalGoldDeep
import com.samyukthayoga.studio.ui.theme.PortalGoldSoft
import com.samyukthayoga.studio.ui.theme.PortalIvory
import com.samyukthayoga.studio.ui.theme.PortalLinen
import com.samyukthayoga.studio.ui.theme.PortalSage
import com.samyukthayoga.studio.ui.theme.PortalSageSoft
import com.samyukthayoga.studio.ui.theme.StatusActive
import com.samyukthayoga.studio.ui.theme.StatusActiveBg
import com.samyukthayoga.studio.ui.theme.StatusDanger
import com.samyukthayoga.studio.ui.theme.StatusDangerBg
import com.samyukthayoga.studio.ui.theme.StatusWarning
import com.samyukthayoga.studio.ui.theme.StatusWarningBg
import com.samyukthayoga.studio.ui.theme.WarmSurface

@Composable
fun MemberPortalScreen(
    viewModel: MemberPortalViewModel,
    snackbarHostState: SnackbarHostState,
    onLogout: () -> Unit = {}
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(state.errorMessage) {
        val message = state.errorMessage
        if (!message.isNullOrBlank()) {
            snackbarHostState.showSnackbar(message)
        }
    }

    if (state.isLoading) {
        PortalLoadingSkeleton(
            modifier = Modifier
                .fillMaxSize()
                .background(PortalIvory)
        )
        return
    }

    val member = state.member
    if (member == null) {
        PortalUnlinkedEmptyState(
            errorMessage = state.errorMessage,
            onLogout = onLogout,
            modifier = Modifier
                .fillMaxSize()
                .background(PortalIvory)
        )
        return
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(PortalIvory)
    ) {
        val isTabletOrDesktop = maxWidth >= 680.dp

        LazyColumn(
            verticalArrangement = Arrangement.spacedBy(18.dp),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 16.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            if (!state.errorMessage.isNullOrBlank()) {
                item {
                    PortalErrorNotice(message = state.errorMessage.orEmpty())
                }
            }

            item {
                PortalHeroProfileCard(
                    member = member,
                    statusLabel = state.membershipStatusLabel,
                    daysUntilExpiry = state.daysUntilExpiry,
                    totalClasses = state.totalClasses,
                    onLogout = onLogout
                )
            }

            item {
                PortalQuickSummaryStrip(
                    totalClasses = state.totalClasses,
                    currentStreak = state.currentStreak,
                    longestStreak = state.longestStreak
                )
            }

            if (isTabletOrDesktop) {
                item {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                        verticalAlignment = Alignment.Top,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        PortalAttendanceTrendsCard(
                            selectedPeriod = state.selectedPeriod,
                            periodStats = state.periodStats,
                            onSelectPeriod = viewModel::selectPeriod,
                            modifier = Modifier.weight(1f)
                        )
                        PortalIntensityArcCard(
                            metrics = state.intensityMetrics,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            } else {
                item {
                    PortalAttendanceTrendsCard(
                        selectedPeriod = state.selectedPeriod,
                        periodStats = state.periodStats,
                        onSelectPeriod = viewModel::selectPeriod
                    )
                }
                item {
                    PortalIntensityArcCard(metrics = state.intensityMetrics)
                }
            }

            item {
                MilestoneTrackerSection(
                    progress = state.milestoneProgress,
                    journeyNodes = state.milestoneJourney
                )
            }

            item {
                PortalRecentSessionsCard(recentLogs = state.recentLogs)
            }

            item {
                Spacer(modifier = Modifier.height(12.dp))
            }
        }
    }
}

@Composable
private fun PortalQuickSummaryStrip(
    totalClasses: Int,
    currentStreak: Int,
    longestStreak: Int
) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        PortalSummaryTile(
            icon = Icons.Default.SelfImprovement,
            label = "Total Sessions",
            value = "$totalClasses",
            iconTint = PortalEmerald,
            iconBg = PortalSageSoft,
            modifier = Modifier.weight(1f)
        )
        PortalSummaryTile(
            icon = Icons.Default.LocalFireDepartment,
            label = "Active Streak",
            value = "$currentStreak d",
            iconTint = PortalGoldDeep,
            iconBg = PortalGoldSoft,
            modifier = Modifier.weight(1f)
        )
        PortalSummaryTile(
            icon = Icons.Default.WorkspacePremium,
            label = "Best Streak",
            value = "$longestStreak d",
            iconTint = PortalForest,
            iconBg = PortalCream,
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun PortalSummaryTile(
    icon: ImageVector,
    label: String,
    value: String,
    iconTint: Color,
    iconBg: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = WarmSurface,
        shadowElevation = 2.dp,
        modifier = modifier.border(1.dp, PortalBorder, RoundedCornerShape(18.dp))
    ) {
        Column(
            horizontalAlignment = Alignment.Start,
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 14.dp)
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(iconBg)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = iconTint,
                    modifier = Modifier.size(18.dp)
                )
            }
            Text(
                text = value,
                fontFamily = PlayfairDisplayFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 22.sp,
                color = PortalForest,
                maxLines = 1
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = InkMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun PortalRecentSessionsCard(
    recentLogs: List<AttendanceEntity>
) {
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = WarmSurface,
        shadowElevation = 3.dp,
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, PortalBorder, RoundedCornerShape(22.dp))
            .testTag("portal_recent_sessions_card")
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(14.dp),
            modifier = Modifier.padding(20.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = "Recent Practice Sessions",
                    fontFamily = PlayfairDisplayFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 20.sp,
                    color = PortalForest
                )
                Text(
                    text = "Your latest studio attendance and mindful check-ins",
                    style = MaterialTheme.typography.bodySmall,
                    color = InkMuted
                )
            }

            if (recentLogs.isEmpty()) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(PortalCream)
                        .border(1.dp, PortalBorder, RoundedCornerShape(16.dp))
                        .padding(vertical = 24.dp, horizontal = 16.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.EventAvailable,
                        contentDescription = "No recorded sessions",
                        tint = PortalSage,
                        modifier = Modifier.size(30.dp)
                    )
                    Text(
                        text = "Your sanctuary mat awaits",
                        style = MaterialTheme.typography.titleSmall,
                        color = PortalForest,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = "Once your attendance is logged, your sessions and streaks will appear here automatically.",
                        style = MaterialTheme.typography.bodySmall,
                        color = InkMuted,
                        textAlign = TextAlign.Center
                    )
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    recentLogs.forEach { log ->
                        val statusLabel = log.status.ifBlank { "Attended" }
                        val (pillBg, pillFg) = when {
                            statusLabel.contains("absent", ignoreCase = true) ||
                                statusLabel.contains("miss", ignoreCase = true) -> StatusWarningBg to StatusWarning
                            else -> StatusActiveBg to PortalForest
                        }
                        val dateDisplay = StudioRepository.formatDisplayDate(log.date).ifBlank { log.date }
                        val timeSuffix = log.time.takeIf { it.isNotBlank() }?.let { " • $it" }.orEmpty()

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(PortalCream.copy(alpha = 0.72f))
                                .border(1.dp, PortalBorder, RoundedCornerShape(14.dp))
                                .padding(horizontal = 12.dp, vertical = 11.dp)
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .background(PortalSageSoft)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Spa,
                                    contentDescription = null,
                                    tint = PortalEmerald,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = log.classType.ifBlank { "Studio Yoga Session" },
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = InkPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "$dateDisplay$timeSuffix",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = InkMuted,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(pillBg)
                                    .padding(horizontal = 10.dp, vertical = 4.dp)
                            ) {
                                Text(
                                    text = statusLabel,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = pillFg
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PortalUnlinkedEmptyState(
    errorMessage: String?,
    onLogout: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier.padding(24.dp)
    ) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = WarmSurface,
            shadowElevation = 4.dp,
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, PortalBorderGold, RoundedCornerShape(24.dp))
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp),
                modifier = Modifier.padding(24.dp)
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(64.dp)
                        .clip(CircleShape)
                        .background(PortalSageSoft)
                        .border(1.dp, PortalBorderGold, CircleShape)
                ) {
                    Icon(
                        imageVector = Icons.Default.Spa,
                        contentDescription = "Samyuktha Sanctuary",
                        tint = PortalEmerald,
                        modifier = Modifier.size(32.dp)
                    )
                }
                Text(
                    text = "Welcome to Samyuktha Sanctuary",
                    fontFamily = PlayfairDisplayFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 22.sp,
                    color = PortalForest,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = "No active member profile is linked to this sign-in session yet. Please contact the studio desk if you expect an active membership.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = InkSecondary,
                    textAlign = TextAlign.Center
                )
                if (!errorMessage.isNullOrBlank()) {
                    PortalErrorNotice(message = errorMessage)
                }
                Spacer(modifier = Modifier.height(4.dp))
                OutlinedButton(
                    onClick = onLogout,
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = StatusDanger),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("member_portal_logout_button")
                ) {
                    Icon(Icons.AutoMirrored.Filled.ExitToApp, contentDescription = "Log out")
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Log Out")
                }
            }
        }
    }
}

@Composable
private fun PortalErrorNotice(message: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(StatusDangerBg)
            .border(1.dp, StatusDanger.copy(alpha = 0.35f), RoundedCornerShape(14.dp))
            .padding(horizontal = 14.dp, vertical = 10.dp)
    ) {
        Icon(
            imageVector = Icons.Default.ErrorOutline,
            contentDescription = "Error",
            tint = StatusDanger,
            modifier = Modifier.size(18.dp)
        )
        Text(
            text = message,
            style = MaterialTheme.typography.bodySmall,
            color = StatusDanger,
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun PortalLoadingSkeleton(modifier: Modifier = Modifier) {
    val transition = rememberInfiniteTransition(label = "portalSkeletonPulse")
    val alpha by transition.animateFloat(
        initialValue = 0.45f,
        targetValue = 0.90f,
        animationSpec = infiniteRepeatable(
            animation = tween(950),
            repeatMode = RepeatMode.Reverse
        ),
        label = "skeletonAlpha"
    )
    val shimmer = PortalLinen.copy(alpha = alpha)

    Column(
        verticalArrangement = Arrangement.spacedBy(18.dp),
        modifier = modifier.padding(16.dp)
    ) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = WarmSurface,
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, PortalBorder, RoundedCornerShape(24.dp))
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp),
                modifier = Modifier.padding(20.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(120.dp)
                        .clip(CircleShape)
                        .background(shimmer)
                )
                Box(
                    modifier = Modifier
                        .width(180.dp)
                        .height(22.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(shimmer)
                )
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    Box(modifier = Modifier.weight(1f).height(46.dp).clip(RoundedCornerShape(12.dp)).background(shimmer))
                    Box(modifier = Modifier.weight(1f).height(46.dp).clip(RoundedCornerShape(12.dp)).background(shimmer))
                }
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
            repeat(3) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(88.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .background(shimmer)
                )
            }
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(230.dp)
                .clip(RoundedCornerShape(22.dp))
                .background(shimmer)
        )
    }
}
