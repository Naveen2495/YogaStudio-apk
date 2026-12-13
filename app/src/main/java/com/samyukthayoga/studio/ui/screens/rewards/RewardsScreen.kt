package com.samyukthayoga.studio.ui.screens.rewards

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListPrefetchStrategy
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.samyukthayoga.studio.data.model.EvaluatedRewardItem
import com.samyukthayoga.studio.data.model.MilestoneJourneyNode
import com.samyukthayoga.studio.data.model.MilestoneStageStatus
import com.samyukthayoga.studio.data.model.RewardCadence
import com.samyukthayoga.studio.data.model.RewardMotif
import com.samyukthayoga.studio.data.model.RewardPalette
import com.samyukthayoga.studio.data.model.RewardSystem
import com.samyukthayoga.studio.ui.components.BookTrialScreenGradient
import com.samyukthayoga.studio.ui.components.StatusPill
import com.samyukthayoga.studio.ui.screens.memberportal.MemberPortalViewModel
import com.samyukthayoga.studio.ui.theme.BookTrialBorder
import com.samyukthayoga.studio.ui.theme.BookTrialCardSurface
import com.samyukthayoga.studio.ui.theme.BookTrialClay
import com.samyukthayoga.studio.ui.theme.BookTrialClayDark
import com.samyukthayoga.studio.ui.theme.BookTrialClaySoft
import com.samyukthayoga.studio.ui.theme.BookTrialInk
import com.samyukthayoga.studio.ui.theme.BookTrialInkMuted
import com.samyukthayoga.studio.ui.theme.BookTrialInkSoft
import com.samyukthayoga.studio.ui.theme.BookTrialInputSurface
import com.samyukthayoga.studio.ui.theme.BookTrialOliveSoft
import com.samyukthayoga.studio.ui.theme.BookTrialOnClay
import com.samyukthayoga.studio.ui.theme.PlayfairDisplayFontFamily
import com.samyukthayoga.studio.ui.theme.PortalBorderGold
import com.samyukthayoga.studio.ui.theme.PortalCream
import com.samyukthayoga.studio.ui.theme.PortalForest
import com.samyukthayoga.studio.ui.theme.PortalForestDeep
import com.samyukthayoga.studio.ui.theme.PortalGold
import com.samyukthayoga.studio.ui.theme.PortalGoldDeep
import com.samyukthayoga.studio.ui.theme.PortalGoldLight
import com.samyukthayoga.studio.ui.theme.SageDeep
import com.samyukthayoga.studio.ui.theme.StatusActive
import com.samyukthayoga.studio.ui.theme.StatusActiveBg
import java.time.LocalDate

private val RewardsHeroShape = RoundedCornerShape(26.dp)
private val RewardsHeroBorder = BorderStroke(1.5.dp, PortalGold.copy(alpha = 0.65f))
private val RewardsHeroBgBrush = Brush.verticalGradient(colors = listOf(PortalForestDeep, PortalForest))
private val RewardsPedestalShape = RoundedCornerShape(20.dp)
private val RewardsTileShape = RoundedCornerShape(14.dp)
private val RewardsTabShape = RoundedCornerShape(12.dp)
private val RewardsCardShape = RoundedCornerShape(22.dp)
private val RewardsAlcoveShape = RoundedCornerShape(18.dp)
private val RewardsPillShape = RoundedCornerShape(999.dp)
private val RewardsPathHeaderShape = RoundedCornerShape(18.dp)
private val RewardsPathHeaderBorder = BorderStroke(1.dp, PortalBorderGold)
private val RewardsShowcaseShape = RoundedCornerShape(24.dp)
private val RewardsHeroSubtitleColor = PortalGoldLight.copy(alpha = 0.88f)
private val RewardsPedestalBg = Color.White.copy(alpha = 0.08f)
private val RewardsPedestalBorder = PortalGold.copy(alpha = 0.45f)
private val RewardsStatTileBg = Color.White.copy(alpha = 0.09f)
private val RewardsStatTileBorder = PortalGold.copy(alpha = 0.35f)
private val RewardsStatLabelColor = PortalCream.copy(alpha = 0.85f)
private val RewardsActivePillBorder = StatusActive.copy(alpha = 0.45f)
private val RewardsCurrentRowBg = BookTrialClaySoft.copy(alpha = 0.65f)

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun RewardsScreen(
    viewModel: MemberPortalViewModel,
    @Suppress("UNUSED_PARAMETER") snackbarHostState: SnackbarHostState
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val prefetchStrategy = remember { LazyListPrefetchStrategy(nestedPrefetchItemCount = 3) }
    val listState = rememberLazyListState(prefetchStrategy = prefetchStrategy)

    var selectedCadence by rememberSaveable { mutableStateOf(RewardCadence.WEEKLY) }
    var inspectedReward by remember { mutableStateOf<EvaluatedRewardItem?>(null) }

    val evaluatedRewards = state.evaluatedRewards
    val filteredRewards = remember(evaluatedRewards, selectedCadence) {
        evaluatedRewards.filter { it.spec.cadence == selectedCadence }
    }
    val countsByCadence = state.rewardCountsByCadence
    val unlockedTotal = remember(evaluatedRewards) { evaluatedRewards.count { it.isUnlocked } }
    val featuredTrophy = remember(evaluatedRewards) {
        evaluatedRewards.lastOrNull { it.isUnlocked } ?: evaluatedRewards.firstOrNull()
    }
    val onSelectCadence: (RewardCadence) -> Unit = remember {
        { cadence -> selectedCadence = cadence }
    }

    LazyColumn(
        state = listState,
        verticalArrangement = Arrangement.spacedBy(16.dp),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 16.dp),
        modifier = Modifier
            .fillMaxSize()
            .background(BookTrialScreenGradient)
            .testTag("rewards_screen_list")
    ) {
        item(key = "rewards_hero", contentType = "rewards_hero") {
            if (featuredTrophy != null) {
                val isScrolling by remember(listState) { derivedStateOf { listState.isScrollInProgress } }
                RewardsHeroTrophyCabinet(
                    memberName = state.member?.name ?: "Personal Practitioner",
                    presentTotal = state.presentCount,
                    currentStageTitle = state.milestoneProgress.currentSolidification.title,
                    unlockedCount = unlockedTotal,
                    totalRewards = evaluatedRewards.size,
                    featuredTrophy = featuredTrophy,
                    animateGlow = !isScrolling
                )
            }
        }

        item(key = "rewards_cadence_summary", contentType = "cadence_summary") {
            CadenceOverviewRow(
                countsByCadence = countsByCadence,
                selectedCadence = selectedCadence,
                onSelectCadence = onSelectCadence
            )
        }

        item(key = "rewards_cadence_tabs", contentType = "cadence_tabs") {
            CadenceFilterHeader(
                selectedCadence = selectedCadence,
                activeCount = countsByCadence[selectedCadence] ?: 0,
                onSelectCadence = onSelectCadence
            )
        }

        items(
            items = filteredRewards,
            key = { it.spec.id },
            contentType = { "reward_card" }
        ) { item ->
            val onInspect = remember(item.spec.id) { { inspectedReward = item } }
            RewardTrophyCard(
                item = item,
                onInspect = onInspect
            )
        }

        item(key = "rewards_path_header", contentType = "yogic_path_header") {
            YogicPathSectionHeader()
        }

        itemsIndexed(
            items = state.milestoneJourney,
            key = { _, node -> "yogic_path_${node.id}" },
            contentType = { _, _ -> "yogic_path_row" }
        ) { idx, node ->
            YogicPathStageRow(
                idx = idx,
                node = node,
                totalPresent = state.presentCount
            )
        }

        item(key = "rewards_bottom_spacer", contentType = "spacer") {
            Spacer(modifier = Modifier.height(12.dp))
        }
    }

    inspectedReward?.let { item ->
        val freshItem = evaluatedRewards.firstOrNull { it.spec.id == item.spec.id } ?: item
        TrophyShowcaseDialog(
            item = freshItem,
            onDismiss = { inspectedReward = null }
        )
    }
}

@Composable
private fun RewardsHeroTrophyCabinet(
    memberName: String,
    presentTotal: Int,
    currentStageTitle: String,
    unlockedCount: Int,
    totalRewards: Int,
    featuredTrophy: EvaluatedRewardItem,
    animateGlow: Boolean
) {
    Surface(
        shape = RewardsHeroShape,
        color = Color.Transparent,
        shadowElevation = 0.dp,
        border = RewardsHeroBorder,
        modifier = Modifier
            .fillMaxWidth()
            .graphicsLayer {}
            .testTag("rewards_hero_card")
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(16.dp),
            modifier = Modifier
                .fillMaxWidth()
                .background(RewardsHeroBgBrush)
                .padding(20.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(5.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        text = "YOGA TROPHY CABINET",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.4.sp,
                        color = PortalGoldLight
                    )
                    Text(
                        text = "Sadhana Achievements",
                        fontFamily = PlayfairDisplayFontFamily,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 25.sp,
                        letterSpacing = 0.15.sp,
                        color = PortalCream
                    )
                    Text(
                        text = "$memberName • $currentStageTitle",
                        style = MaterialTheme.typography.bodySmall,
                        color = RewardsHeroSubtitleColor,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(96.dp)
                        .background(RewardsPedestalBg, RewardsPedestalShape)
                        .border(1.dp, RewardsPedestalBorder, RewardsPedestalShape)
                        .padding(4.dp)
                ) {
                    RewardBadgeCanvas(
                        motif = featuredTrophy.spec.motif,
                        palette = featuredTrophy.spec.palette,
                        isUnlocked = featuredTrophy.isUnlocked,
                        targetLabel = "${featuredTrophy.spec.targetSessions}",
                        size = 86.dp,
                        animateGlow = animateGlow
                    )
                }
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                HeroCabinetStatTile(
                    label = "Present Classes",
                    value = "$presentTotal",
                    modifier = Modifier.weight(1f)
                )
                HeroCabinetStatTile(
                    label = "Trophies Earned",
                    value = "$unlockedCount / $totalRewards",
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun HeroCabinetStatTile(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp),
        modifier = modifier
            .background(RewardsStatTileBg, RewardsTileShape)
            .border(1.dp, RewardsStatTileBorder, RewardsTileShape)
            .padding(vertical = 11.dp, horizontal = 8.dp)
    ) {
        Text(
            text = value,
            fontFamily = PlayfairDisplayFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 22.sp,
            color = PortalGoldLight,
            maxLines = 1
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = RewardsStatLabelColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun CadenceOverviewRow(
    countsByCadence: Map<RewardCadence, Int>,
    selectedCadence: RewardCadence,
    onSelectCadence: (RewardCadence) -> Unit
) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        RewardCadence.entries.forEach { cadence ->
            val selected = cadence == selectedCadence
            val count = countsByCadence[cadence] ?: 0
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(2.dp),
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 60.dp)
                    .clip(RewardsTileShape)
                    .background(if (selected) BookTrialClaySoft else BookTrialCardSurface)
                    .border(
                        width = if (selected) 1.5.dp else 1.dp,
                        color = if (selected) BookTrialClay else BookTrialBorder,
                        shape = RewardsTileShape
                    )
                    .clickable { onSelectCadence(cadence) }
                    .padding(vertical = 8.dp, horizontal = 4.dp)
                    .testTag("cadence_summary_${cadence.name.lowercase()}")
            ) {
                Text(
                    text = "$count",
                    fontFamily = PlayfairDisplayFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp,
                    color = if (selected) BookTrialClayDark else BookTrialInk
                )
                Text(
                    text = cadence.label,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                    color = if (selected) BookTrialClayDark else BookTrialInkMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun CadenceFilterHeader(
    selectedCadence: RewardCadence,
    activeCount: Int,
    onSelectCadence: (RewardCadence) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            RewardCadence.entries.forEach { cadence ->
                val selected = cadence == selectedCadence
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .clip(RewardsTabShape)
                        .background(if (selected) BookTrialClay else BookTrialInputSurface)
                        .border(1.dp, if (selected) BookTrialClayDark else BookTrialBorder, RewardsTabShape)
                        .clickable { onSelectCadence(cadence) }
                        .padding(horizontal = 4.dp)
                        .testTag("rewards_tab_${cadence.name.lowercase()}")
                ) {
                    Text(
                        text = cadence.label,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
                        color = if (selected) BookTrialOnClay else BookTrialInkSoft,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
        Text(
            text = "${selectedCadence.periodSubtitle} • $activeCount Present session(s)",
            style = MaterialTheme.typography.labelMedium,
            color = BookTrialInkSoft,
            fontWeight = FontWeight.Medium
        )
    }
}

@Composable
private fun RewardTrophyCard(
    item: EvaluatedRewardItem,
    onInspect: () -> Unit
) {
    val spec = item.spec
    val palette = spec.palette
    val cardBgBrush = remember(item.isUnlocked, palette.surfaceColor) {
        if (item.isUnlocked) {
            Brush.horizontalGradient(colors = listOf(palette.surfaceColor, BookTrialCardSurface))
        } else {
            null
        }
    }
    val alcoveBorderColor = remember(item.isUnlocked, palette.primaryColor) {
        if (item.isUnlocked) palette.primaryColor.copy(alpha = 0.45f) else BookTrialBorder
    }

    val cardBorder = remember(item.isUnlocked, palette.primaryColor) {
        BorderStroke(
            width = if (item.isUnlocked) 1.5.dp else 1.dp,
            color = if (item.isUnlocked) palette.primaryColor else BookTrialBorder
        )
    }

    Surface(
        onClick = onInspect,
        shape = RewardsCardShape,
        color = if (cardBgBrush != null) Color.Transparent else BookTrialCardSurface,
        shadowElevation = 0.dp,
        border = cardBorder,
        modifier = Modifier
            .fillMaxWidth()
            .graphicsLayer {}
            .testTag("reward_card_${spec.id}")
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .then(
                    if (cardBgBrush != null) Modifier.background(cardBgBrush) else Modifier
                )
                .padding(16.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(96.dp)
                        .background(
                            if (item.isUnlocked) palette.surfaceColor else BookTrialInputSurface,
                            RewardsAlcoveShape
                        )
                        .border(
                            width = 1.dp,
                            color = alcoveBorderColor,
                            shape = RewardsAlcoveShape
                        )
                ) {
                    RewardBadgeCanvas(
                        motif = spec.motif,
                        palette = spec.palette,
                        isUnlocked = item.isUnlocked,
                        targetLabel = "${spec.targetSessions}",
                        size = 88.dp,
                        animateGlow = false
                    )
                }

                Column(
                    verticalArrangement = Arrangement.spacedBy(5.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        StatusPill(
                            text = spec.cadence.badgeTag,
                            containerColor = palette.surfaceColor,
                            contentColor = palette.secondaryColor
                        )
                        Text(
                            text = "${item.currentCount}/${spec.targetSessions}",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = if (item.isUnlocked) SageDeep else BookTrialInkSoft
                        )
                    }

                    Text(
                        text = spec.title,
                        fontFamily = PlayfairDisplayFontFamily,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 19.sp,
                        color = BookTrialInk,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )

                    Text(
                        text = spec.subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Medium,
                        color = BookTrialInkSoft,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            LinearProgressIndicator(
                progress = { item.progressFraction },
                color = if (item.isUnlocked) palette.primaryColor else BookTrialClay,
                trackColor = BookTrialInputSurface,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(7.dp)
                    .clip(RewardsPillShape)
            )

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                if (item.isUnlocked) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier
                            .background(StatusActiveBg, RewardsPillShape)
                            .border(1.dp, RewardsActivePillBorder, RewardsPillShape)
                            .padding(horizontal = 10.dp, vertical = 5.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.CheckCircle,
                            contentDescription = "Unlocked",
                            tint = StatusActive,
                            modifier = Modifier.size(15.dp)
                        )
                        Text(
                            text = "Trophy Earned",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = SageDeep
                        )
                    }
                } else {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Lock,
                            contentDescription = "Locked",
                            tint = BookTrialInkMuted,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = "${item.sessionsRemaining} more Present class(es) to earn",
                            style = MaterialTheme.typography.labelSmall,
                            color = BookTrialInkMuted
                        )
                    }
                }

                Text(
                    text = spec.motif.label,
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.secondaryColor,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun YogicPathSectionHeader() {
    Surface(
        shape = RewardsPathHeaderShape,
        color = BookTrialCardSurface,
        shadowElevation = 0.dp,
        border = RewardsPathHeaderBorder,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("rewards_yogic_path_shelf")
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 14.dp)
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Lifetime Yogic Path Trophies",
                    fontFamily = PlayfairDisplayFontFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 21.sp,
                    color = BookTrialInk
                )
                Text(
                    text = "Stages 1 to 7 including Pro Advanced Practitioner (200+)",
                    style = MaterialTheme.typography.bodySmall,
                    color = BookTrialInkMuted
                )
            }
            Icon(
                imageVector = Icons.Default.WorkspacePremium,
                contentDescription = "Lifetime Yogic Path",
                tint = PortalGoldDeep,
                modifier = Modifier.size(24.dp)
            )
        }
    }
}

@Composable
private fun YogicPathStageRow(
    idx: Int,
    node: MilestoneJourneyNode,
    totalPresent: Int
) {
    val completed = node.status == MilestoneStageStatus.COMPLETED
    val current = node.status == MilestoneStageStatus.CURRENT
    val stageMotif = when (idx) {
        0, 1 -> RewardMotif.CRESCENT_GLOW
        2 -> RewardMotif.LOTUS_SEAL
        3 -> RewardMotif.BOTANICAL_WREATH
        4, 5 -> RewardMotif.SUNBURST_MANDALA
        else -> RewardMotif.ROYAL_CREST
    }
    val stagePalette = when (idx) {
        0 -> RewardPalette.TERRACOTTA_ROSE
        1 -> RewardPalette.SANCTUARY_SAGE
        2 -> RewardPalette.EMERALD_CROWN
        3 -> RewardPalette.SANCTUARY_SAGE
        4 -> RewardPalette.MIDNIGHT_INDIGO
        else -> RewardPalette.SAFFRON_GOLD
    }
    val rowBg = when {
        completed -> BookTrialOliveSoft
        current -> RewardsCurrentRowBg
        else -> BookTrialInputSurface
    }
    val rowBorder = if (current) BookTrialClay else BookTrialBorder

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier
            .fillMaxWidth()
            .background(rowBg, RewardsTileShape)
            .border(width = 1.dp, color = rowBorder, shape = RewardsTileShape)
            .padding(horizontal = 12.dp, vertical = 10.dp)
    ) {
        RewardBadgeCanvas(
            motif = stageMotif,
            palette = stagePalette,
            isUnlocked = completed,
            size = 46.dp,
            animateGlow = false
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = "${node.stageNumber}. ${node.title}",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = BookTrialInk
            )
            Text(
                text = "${node.badgeTitle} • ${node.targetCount}+ classes",
                style = MaterialTheme.typography.labelSmall,
                color = BookTrialInkMuted
            )
        }
        Text(
            text = if (completed) "Earned" else "$totalPresent/${node.targetCount}",
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = if (completed) SageDeep else BookTrialClayDark
        )
    }
}

@Composable
private fun TrophyShowcaseDialog(
    item: EvaluatedRewardItem,
    onDismiss: () -> Unit
) {
    val spec = item.spec
    val showcaseBrush = remember(spec.palette.glowColor, spec.palette.surfaceColor) {
        Brush.radialGradient(
            colors = listOf(
                spec.palette.glowColor.copy(alpha = 0.45f),
                spec.palette.surfaceColor
            )
        )
    }
    val showcaseBorder = remember(spec.palette.primaryColor) {
        spec.palette.primaryColor.copy(alpha = 0.4f)
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = BookTrialCardSurface,
        title = {
            Text(
                text = spec.title,
                fontFamily = PlayfairDisplayFontFamily,
                fontWeight = FontWeight.Bold,
                color = BookTrialInk
            )
        },
        text = {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(164.dp)
                        .background(showcaseBrush, RewardsShowcaseShape)
                        .border(1.dp, showcaseBorder, RewardsShowcaseShape)
                ) {
                    RewardBadgeCanvas(
                        motif = spec.motif,
                        palette = spec.palette,
                        isUnlocked = item.isUnlocked,
                        targetLabel = "${spec.targetSessions}",
                        size = 152.dp,
                        animateGlow = true
                    )
                }

                StatusPill(
                    text = "${spec.cadence.label} • ${spec.motif.label}",
                    containerColor = spec.palette.surfaceColor,
                    contentColor = spec.palette.secondaryColor
                )
                Text(
                    text = spec.subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = BookTrialInkSoft,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = if (item.isUnlocked) {
                        "Trophy Earned (${item.currentCount} / ${spec.targetSessions} Present Classes)"
                    } else {
                        "${item.currentCount} of ${spec.targetSessions} Present Classes"
                    },
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = if (item.isUnlocked) SageDeep else BookTrialClayDark
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Text("Done", color = BookTrialClayDark, fontWeight = FontWeight.SemiBold)
            }
        }
    )
}
