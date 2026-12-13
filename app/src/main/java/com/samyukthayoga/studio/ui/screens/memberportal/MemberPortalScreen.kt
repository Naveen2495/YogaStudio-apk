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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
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

private val PortalTileShape = RoundedCornerShape(18.dp)
private val PortalCardShape = RoundedCornerShape(24.dp)
private val PortalNoticeShape = RoundedCornerShape(14.dp)
private val PortalNoticeBorder = BookTrialError.copy(alpha = 0.35f)
private val PortalSkeletonPillShape = RoundedCornerShape(8.dp)
private val PortalSkeletonChipShape = RoundedCornerShape(12.dp)
private val PortalSkeletonCardShape = RoundedCornerShape(22.dp)

@Composable
fun MemberPortalScreen(
    viewModel: MemberPortalViewModel,
    snackbarHostState: SnackbarHostState,
    onOpenRewards: () -> Unit = {},
    onLogout: () -> Unit = {}
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val scrollState = rememberScrollState()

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
        val isWideHero = maxWidth >= 532.dp
        val isTabletOrDesktop = maxWidth >= 680.dp
        val onSelectPeriod: (PortalAttendancePeriod) -> Unit = remember(viewModel) { viewModel::selectPeriod }
        val onSlidePrevious: () -> Unit = remember(viewModel) { viewModel::slidePreviousPeriod }
        val onSlideNext: () -> Unit = remember(viewModel) { viewModel::slideNextPeriod }
        val onResetCurrent: () -> Unit = remember(viewModel) { viewModel::resetToCurrentPeriod }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(scrollState)
                .padding(horizontal = 16.dp, vertical = 16.dp)
        ) {
            Column(
                verticalArrangement = Arrangement.spacedBy(2.dp),
                modifier = Modifier.padding(bottom = 18.dp)
            ) {
                Text(
                    text = "SAMYUKTHA YOGA · MEMBER",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 1.1.sp,
                    color = BookTrialClayDark
                )
                Text(
                    text = "Profile",
                    fontFamily = PlayfairDisplayFontFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 30.sp,
                    lineHeight = 36.sp,
                    color = BookTrialInk,
                    modifier = Modifier.testTag("profile_page_title")
                )
            }

            if (!state.errorMessage.isNullOrBlank()) {
                PortalErrorNotice(
                    message = state.errorMessage.orEmpty(),
                    modifier = Modifier.padding(bottom = 18.dp)
                )
            }

            PortalHeroProfileCard(
                member = member,
                packageSummary = state.packageSummary,
                statusLabel = state.membershipStatusLabel,
                daysUntilExpiry = state.daysUntilExpiry,
                totalClasses = state.totalClasses,
                branchDisplay = state.branchDisplay,
                isWide = isWideHero,
                onLogout = onLogout,
                modifier = Modifier.padding(bottom = 18.dp).graphicsLayer {}
            )

            PortalQuickSummaryStrip(
                totalClasses = state.totalClasses,
                currentStreak = state.currentStreak,
                longestStreak = state.longestStreak,
                modifier = Modifier.padding(bottom = 18.dp).graphicsLayer {}
            )

            PortalCalendarStreakCard(
                dateStatusMap = state.dateStatusMap,
                dateLogsMap = state.dateLogsMap,
                currentStreak = state.currentStreak,
                longestStreak = state.longestStreak,
                modifier = Modifier.padding(bottom = 18.dp).graphicsLayer {}
            )

            if (isTabletOrDesktop) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                    verticalAlignment = Alignment.Top,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 18.dp)
                ) {
                    PortalAttendanceTrendsCard(
                        selectedPeriod = state.selectedPeriod,
                        periodStats = state.periodStats,
                        onSelectPeriod = onSelectPeriod,
                        onSlidePrevious = onSlidePrevious,
                        onSlideNext = onSlideNext,
                        onResetCurrent = onResetCurrent,
                        modifier = Modifier.weight(1f).graphicsLayer {}
                    )
                    PortalIntensityArcCard(
                        metrics = state.intensityMetrics,
                        modifier = Modifier.weight(1f).graphicsLayer {}
                    )
                }
            } else {
                PortalAttendanceTrendsCard(
                    selectedPeriod = state.selectedPeriod,
                    periodStats = state.periodStats,
                    onSelectPeriod = onSelectPeriod,
                    onSlidePrevious = onSlidePrevious,
                    onSlideNext = onSlideNext,
                    onResetCurrent = onResetCurrent,
                    modifier = Modifier.padding(bottom = 18.dp).graphicsLayer {}
                )
                PortalIntensityArcCard(
                    metrics = state.intensityMetrics,
                    modifier = Modifier.padding(bottom = 18.dp).graphicsLayer {}
                )
            }

            MilestoneTrackerHeaderCard(
                progress = state.milestoneProgress,
                journeyNodes = state.milestoneJourney
            )

            state.milestoneJourney.forEachIndexed { idx, node ->
                key("milestone_${node.id}") {
                    MilestonePathwayStepRow(
                        node = node,
                        isFirst = idx == 0,
                        isLast = idx == state.milestoneJourney.lastIndex
                    )
                }
            }

            MilestoneTrackerFooterCard(
                onOpenRewards = onOpenRewards,
                modifier = Modifier.padding(bottom = 18.dp)
            )

            PortalTrainerAssessmentCard(
                member = member,
                modifier = Modifier.padding(bottom = 18.dp).graphicsLayer {}
            )

            Spacer(modifier = Modifier.height(12.dp))
        }
    }
}

@Composable
private fun PortalQuickSummaryStrip(
    totalClasses: Int,
    currentStreak: Int,
    longestStreak: Int,
    modifier: Modifier = Modifier
) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        modifier = modifier.fillMaxWidth()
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
private fun PortalSummaryTile(
    icon: ImageVector,
    label: String,
    value: String,
    iconTint: Color,
    iconBg: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = PortalTileShape,
        color = BookTrialCardSurface,
        shadowElevation = 0.dp,
        modifier = modifier.border(1.dp, BookTrialBorder, PortalTileShape)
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
                    .background(iconBg, CircleShape)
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
            shape = PortalCardShape,
            color = BookTrialCardSurface,
            shadowElevation = 0.dp,
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, BookTrialBorder, PortalCardShape)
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
                        .background(BookTrialClaySoft, CircleShape)
                        .border(1.dp, BookTrialBorder, CircleShape)
                ) {
                    Icon(
                        imageVector = Icons.Default.Spa,
                        contentDescription = "Samyuktha Profile",
                        tint = BookTrialClay,
                        modifier = Modifier.size(32.dp)
                    )
                }
                Text(
                    text = "Samyuktha Yoga Profile",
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
private fun PortalErrorNotice(
    message: String,
    modifier: Modifier = Modifier
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        modifier = modifier
            .fillMaxWidth()
            .background(StatusDangerBg, PortalNoticeShape)
            .border(1.dp, PortalNoticeBorder, PortalNoticeShape)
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
            shape = PortalCardShape,
            color = BookTrialCardSurface,
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, BookTrialBorder, PortalCardShape)
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp),
                modifier = Modifier.padding(20.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(120.dp)
                        .background(shimmer, CircleShape)
                )
                Box(
                    modifier = Modifier
                        .width(180.dp)
                        .height(22.dp)
                        .background(shimmer, PortalSkeletonPillShape)
                )
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    Box(modifier = Modifier.weight(1f).height(46.dp).background(shimmer, PortalSkeletonChipShape))
                    Box(modifier = Modifier.weight(1f).height(46.dp).background(shimmer, PortalSkeletonChipShape))
                }
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
            repeat(3) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(88.dp)
                        .background(shimmer, PortalTileShape)
                )
            }
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(230.dp)
                .background(shimmer, PortalSkeletonCardShape)
        )
    }
}
