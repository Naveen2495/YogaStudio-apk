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
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.filled.Air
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
import com.samyukthayoga.studio.ui.components.BookTrialScreenGradient
import com.samyukthayoga.studio.ui.theme.BookTrialBadgeBg
import com.samyukthayoga.studio.ui.theme.BookTrialBorder
import com.samyukthayoga.studio.ui.theme.BookTrialCardSurface
import com.samyukthayoga.studio.ui.theme.BookTrialClay
import com.samyukthayoga.studio.ui.theme.BookTrialClayDark
import com.samyukthayoga.studio.ui.theme.BookTrialClaySoft
import com.samyukthayoga.studio.ui.theme.BookTrialError
import com.samyukthayoga.studio.ui.theme.BookTrialInk
import com.samyukthayoga.studio.ui.theme.BookTrialInkMuted
import com.samyukthayoga.studio.ui.theme.BookTrialInkSoft
import com.samyukthayoga.studio.ui.theme.BookTrialInputSurface
import com.samyukthayoga.studio.ui.theme.BookTrialOlive
import com.samyukthayoga.studio.ui.theme.BookTrialOliveSoft
import com.samyukthayoga.studio.ui.theme.PlayfairDisplayFontFamily
import com.samyukthayoga.studio.ui.theme.SageDeep
import com.samyukthayoga.studio.ui.theme.StatusDangerBg
import com.samyukthayoga.studio.ui.theme.StatusWarning
import com.samyukthayoga.studio.ui.theme.StatusWarningBg

@Composable
fun MemberPortalScreen(
    viewModel: MemberPortalViewModel,
    snackbarHostState: SnackbarHostState,
    onOpenBreathing: () -> Unit = {},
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
                .background(BookTrialScreenGradient)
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
                .background(BookTrialScreenGradient)
        )
        return
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(BookTrialScreenGradient)
    ) {
        val isTabletOrDesktop = maxWidth >= 680.dp
        val listState = rememberLazyListState()

        LazyColumn(
            state = listState,
            verticalArrangement = Arrangement.spacedBy(18.dp),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 16.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            if (!state.errorMessage.isNullOrBlank()) {
                item(key = "portal_error", contentType = "error_notice") {
                    PortalErrorNotice(message = state.errorMessage.orEmpty())
                }
            }

            item(key = "portal_hero", contentType = "hero_profile") {
                PortalHeroProfileCard(
                    member = member,
                    statusLabel = state.membershipStatusLabel,
                    daysUntilExpiry = state.daysUntilExpiry,
                    totalClasses = state.totalClasses,
                    onLogout = onLogout
                )
            }

            item(key = "portal_summary", contentType = "summary_strip") {
                PortalQuickSummaryStrip(
                    totalClasses = state.totalClasses,
                    currentStreak = state.currentStreak,
                    longestStreak = state.longestStreak
                )
            }

            item(key = "portal_breathing_entry", contentType = "breathing_entry") {
                PortalBreathingEntryCard(onOpenBreathing = onOpenBreathing)
            }

            item(key = "portal_calendar", contentType = "calendar_streak") {
                PortalCalendarStreakCard(
                    attendedDatesSet = state.attendedDatesSet,
                    currentStreak = state.currentStreak,
                    longestStreak = state.longestStreak
                )
            }

            if (isTabletOrDesktop) {
                item(key = "portal_trends_wide", contentType = "trends_wide") {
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
                item(key = "portal_trends", contentType = "attendance_trends") {
                    PortalAttendanceTrendsCard(
                        selectedPeriod = state.selectedPeriod,
                        periodStats = state.periodStats,
                        onSelectPeriod = viewModel::selectPeriod
                    )
                }
                item(key = "portal_intensity", contentType = "intensity_arc") {
                    PortalIntensityArcCard(metrics = state.intensityMetrics)
                }
            }

            item(key = "portal_milestones", contentType = "milestones") {
                MilestoneTrackerSection(
                    progress = state.milestoneProgress,
                    journeyNodes = state.milestoneJourney
                )
            }

            item(key = "portal_bottom_spacer", contentType = "spacer") {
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
            iconTint = SageDeep,
            iconBg = BookTrialOliveSoft,
            modifier = Modifier.weight(1f)
        )
        PortalSummaryTile(
            icon = Icons.Default.LocalFireDepartment,
            label = "Active Streak",
            value = "$currentStreak d",
            iconTint = BookTrialClayDark,
            iconBg = BookTrialClaySoft,
            modifier = Modifier.weight(1f)
        )
        PortalSummaryTile(
            icon = Icons.Default.WorkspacePremium,
            label = "Best Streak",
            value = "$longestStreak d",
            iconTint = BookTrialClay,
            iconBg = BookTrialBadgeBg,
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun PortalBreathingEntryCard(
    onOpenBreathing: () -> Unit
) {
    Surface(
        onClick = onOpenBreathing,
        shape = RoundedCornerShape(20.dp),
        color = BookTrialCardSurface,
        shadowElevation = 3.dp,
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, BookTrialBorder, RoundedCornerShape(20.dp))
            .testTag("portal_open_breathing_card")
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp)
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(46.dp)
                    .clip(CircleShape)
                    .background(BookTrialClaySoft)
            ) {
                Icon(
                    imageVector = Icons.Default.Air,
                    contentDescription = "Guided Pranayama & Breathing Studio",
                    tint = BookTrialClayDark,
                    modifier = Modifier.size(22.dp)
                )
            }
            Column(
                verticalArrangement = Arrangement.spacedBy(2.dp),
                modifier = Modifier.weight(1f)
            ) {
                Text(
                    text = "Guided Pranayama & Breathing",
                    fontFamily = PlayfairDisplayFontFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 20.sp,
                    letterSpacing = 0.15.sp,
                    color = BookTrialInk
                )
                Text(
                    text = "5-5, 4-7-8, Box & Custom breathwork with voice cues & 12 soundscapes",
                    style = MaterialTheme.typography.bodySmall,
                    color = BookTrialInkMuted,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(BookTrialClay)
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                    contentDescription = "Open Breathing Studio",
                    tint = Color.White,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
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
        color = BookTrialCardSurface,
        shadowElevation = 2.dp,
        modifier = modifier.border(1.dp, BookTrialBorder, RoundedCornerShape(18.dp))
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
                fontWeight = FontWeight.SemiBold,
                fontSize = 24.sp,
                color = BookTrialInk,
                maxLines = 1
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = BookTrialInkMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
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
            color = BookTrialCardSurface,
            shadowElevation = 4.dp,
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, BookTrialBorder, RoundedCornerShape(24.dp))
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
                        .background(BookTrialClaySoft)
                        .border(1.dp, BookTrialBorder, CircleShape)
                ) {
                    Icon(
                        imageVector = Icons.Default.Spa,
                        contentDescription = "Samyuktha Sanctuary",
                        tint = BookTrialClay,
                        modifier = Modifier.size(32.dp)
                    )
                }
                Text(
                    text = "Welcome to Samyuktha Sanctuary",
                    fontFamily = PlayfairDisplayFontFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 25.sp,
                    letterSpacing = 0.15.sp,
                    color = BookTrialInk,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = "No active member profile is linked to this sign-in session yet. Please contact the studio desk if you expect an active membership.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = BookTrialInkSoft,
                    textAlign = TextAlign.Center
                )
                if (!errorMessage.isNullOrBlank()) {
                    PortalErrorNotice(message = errorMessage)
                }
                Spacer(modifier = Modifier.height(4.dp))
                OutlinedButton(
                    onClick = onLogout,
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = BookTrialError),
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
            .border(1.dp, BookTrialError.copy(alpha = 0.35f), RoundedCornerShape(14.dp))
            .padding(horizontal = 14.dp, vertical = 10.dp)
    ) {
        Icon(
            imageVector = Icons.Default.ErrorOutline,
            contentDescription = "Error",
            tint = BookTrialError,
            modifier = Modifier.size(18.dp)
        )
        Text(
            text = message,
            style = MaterialTheme.typography.bodySmall,
            color = BookTrialError,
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
    val shimmer = BookTrialBadgeBg.copy(alpha = alpha)

    Column(
        verticalArrangement = Arrangement.spacedBy(18.dp),
        modifier = modifier.padding(16.dp)
    ) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = BookTrialCardSurface,
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, BookTrialBorder, RoundedCornerShape(24.dp))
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
