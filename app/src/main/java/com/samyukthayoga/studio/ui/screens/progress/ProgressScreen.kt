package com.samyukthayoga.studio.ui.screens.progress

import com.samyukthayoga.studio.data.model.RewardsPreferencesStore
import com.samyukthayoga.studio.data.model.RewardPalette
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.SelfImprovement
import androidx.compose.material.icons.filled.Spa
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.samyukthayoga.studio.ui.components.BookTrialScreenGradient
import com.samyukthayoga.studio.ui.screens.memberportal.MemberPortalViewModel
import com.samyukthayoga.studio.ui.theme.BookTrialBorder
import com.samyukthayoga.studio.ui.theme.BookTrialCardSurface
import com.samyukthayoga.studio.ui.theme.BookTrialClay
import com.samyukthayoga.studio.ui.theme.BookTrialClayDark
import com.samyukthayoga.studio.ui.theme.BookTrialCream
import com.samyukthayoga.studio.ui.theme.BookTrialInk
import com.samyukthayoga.studio.ui.theme.BookTrialInkMuted
import com.samyukthayoga.studio.ui.theme.BookTrialInkSoft
import com.samyukthayoga.studio.ui.theme.CormorantGaramondFontFamily
import com.samyukthayoga.studio.ui.theme.PlayfairDisplayFontFamily
import com.samyukthayoga.studio.ui.theme.PortalEmerald
import com.samyukthayoga.studio.ui.theme.PortalForestDeep
import com.samyukthayoga.studio.ui.theme.PortalGold
import com.samyukthayoga.studio.ui.theme.PortalGoldDeep
import com.samyukthayoga.studio.ui.theme.PortalGoldLight
import com.samyukthayoga.studio.data.repository.StudioRepository
import com.samyukthayoga.studio.ui.theme.PortalGoldSoft
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.ZoneId

enum class ProgressTab(val label: String) {
    DROP("Weekly Drop"),
    ALBUM("Card Album"),
    QUESTS("Quests & XP")
}

private val GoldGradientBrush = Brush.linearGradient(
    colors = listOf(
        Color(0xFFFFECB3),
        Color(0xFFE5C887),
        Color(0xFF8C6B32),
        Color(0xFFFFE082)
    )
)

private val SanctuaryHeroBackground = Brush.verticalGradient(
    colors = listOf(
        Color(0xFF142B22),
        Color(0xFF0F221B),
        Color(0xFF07120E)
    )
)

@Composable
fun ProgressScreen(
    viewModel: MemberPortalViewModel,
    snackbarHostState: SnackbarHostState,
    modifier: Modifier = Modifier
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current

    var selectedTab by remember { mutableStateOf(ProgressTab.DROP) }
    var tabSlideDirection by remember { mutableIntStateOf(1) }
    var currentWeekOffset by remember { mutableIntStateOf(0) }
    var activeModalCard by remember { mutableStateOf<WeeklyCardItem?>(null) }
    var localClaimMap by remember { mutableStateOf(mapOf<String, String>()) }

    val listState = rememberLazyListState()
    val tabTransition = remember { Animatable(1f) }
    LaunchedEffect(selectedTab) {
        tabTransition.snapTo(0f)
        tabTransition.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 220, easing = FastOutSlowInEasing)
        )
    }

    val member = state.member
    val memberId = member?.id ?: "default_member"
    val prefsStore = remember(memberId) { RewardsPreferencesStore(context) }

    LaunchedEffect(memberId) {
        localClaimMap = prefsStore.loadClaimedMap(memberId)
    }

    val scope = rememberCoroutineScope()
    val presentDates = state.presentDatesAsc
    val nowWeekIdx = remember { ProgressEngine.weekIndex(LocalDate.now()) }
    val memberJoinDate = remember(member?.startDate, member?.createdAt) {
        val fromStart = member?.startDate?.takeIf { it.isNotBlank() }?.let {
            StudioRepository.parseFlexibleDate(it)
        }
        fromStart ?: member?.createdAt?.toDate()?.toInstant()?.atZone(ZoneId.systemDefault())?.toLocalDate()
    }
    val joinWeekIdx = remember(memberJoinDate, presentDates, nowWeekIdx) {
        ProgressEngine.resolveJoinWeekIndex(
            joinDate = memberJoinDate,
            firstPresentDate = presentDates.firstOrNull()
        )
    }
    val totalMemberWeeks = (nowWeekIdx - joinWeekIdx + 1).coerceAtLeast(1)
    val minWeekOffset = joinWeekIdx - nowWeekIdx
    val clampedOffset = currentWeekOffset.coerceIn(minWeekOffset, 0)
    val displayWeekIdx = nowWeekIdx + clampedOffset
    val displayMemberWeekNumber = ProgressEngine.memberWeekNumber(displayWeekIdx, joinWeekIdx)
    val currentWeek = remember(presentDates, localClaimMap, displayWeekIdx) {
        ProgressEngine.buildWeek(presentDates, localClaimMap, displayWeekIdx)
    }

    val (breathCount, mindfulCount) = remember(currentWeek.startDate) {
        ProgressEngine.loadWeeklyWellnessCounts(context, currentWeek.startDate)
    }

    val playerStats = remember(presentDates, state.longestStreak, localClaimMap) {
        ProgressEngine.computeStats(
            presentCount = presentDates.size,
            longestStreak = state.longestStreak,
            claimedMap = localClaimMap
        )
    }

    val evaluatedQuests = remember(currentWeek, state.currentStreak, breathCount, mindfulCount, localClaimMap) {
        ProgressEngine.evaluateQuests(
            currentWeek = currentWeek,
            currentStreak = state.currentStreak,
            breathSessionsThisWeek = breathCount,
            mindfulLogsThisWeek = mindfulCount,
            claimedMap = localClaimMap
        )
    }

    val countdownLabel = remember(displayWeekIdx) {
        ProgressEngine.nextDropCountdownLabel(displayWeekIdx)
    }

    // Show only weeks from the member's joining date through the current week
    val albumWeeks = remember(presentDates, localClaimMap, joinWeekIdx, nowWeekIdx) {
        (nowWeekIdx downTo joinWeekIdx).map { w ->
            ProgressEngine.buildWeek(presentDates, localClaimMap, w)
        }
    }
    val albumRarityCounts = remember(albumWeeks) {
        val counts = mutableMapOf<CardRarity, Int>()
        CardRarity.entries.forEach { counts[it] = 0 }
        albumWeeks.forEach { week ->
            week.cards.forEach { card ->
                if (card.state == WeeklyCardState.CLAIMED) {
                    counts[card.rarity] = (counts[card.rarity] ?: 0) + 1
                }
            }
        }
        counts
    }

    val tabContentAnimModifier = Modifier.graphicsLayer {
        val p = tabTransition.value
        alpha = p
        translationX = (1f - p) * tabSlideDirection * 22.dp.toPx()
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(BookTrialScreenGradient)
            .drawBehind {
                // Subtle top ambient warm halo
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color(0x22C5A367), Color.Transparent),
                        center = Offset(size.width * 0.85f, 120.dp.toPx()),
                        radius = 280.dp.toPx()
                    ),
                    radius = 280.dp.toPx(),
                    center = Offset(size.width * 0.85f, 120.dp.toPx())
                )
            }
    ) {
        val isWide = maxWidth >= 768.dp

        LazyColumn(
            state = listState,
            contentPadding = PaddingValues(
                start = if (isWide) 24.dp else 16.dp,
                end = if (isWide) 24.dp else 16.dp,
                top = 16.dp,
                bottom = 96.dp
            ),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            modifier = Modifier
                .fillMaxSize()
                .testTag("progress_screen_list")
        ) {
            // Player XP Sanctuary Crest Hero
            item(key = "progress_hero", contentType = "hero") {
                ProgressHeroHeader(
                    playerStats = playerStats,
                    cardsCollected = playerStats.cardsCollected
                )
            }

            // Segmented Tabs Switcher with smooth sliding pill
            item(key = "progress_tabs", contentType = "tabs") {
                ProgressTabRow(
                    selectedTab = selectedTab,
                    onSelectTab = { newTab ->
                        if (newTab != selectedTab) {
                            tabSlideDirection = if (newTab.ordinal > selectedTab.ordinal) 1 else -1
                            selectedTab = newTab
                        }
                    },
                    readyCardsCount = currentWeek.readyCount
                )
            }

            // Virtualized Tab Content for silky-smooth 60fps switching
            when (selectedTab) {
                ProgressTab.DROP -> {
                    item(key = "drop_content", contentType = "drop_content") {
                        Box(modifier = tabContentAnimModifier) {
                            WeeklyDropContent(
                                dropSet = currentWeek,
                                memberWeekNumber = displayMemberWeekNumber,
                                totalMemberWeeks = totalMemberWeeks,
                                canSlidePrevious = displayWeekIdx > joinWeekIdx,
                                canSlideNext = displayWeekIdx < nowWeekIdx,
                                countdownLabel = countdownLabel,
                                onSlidePrevious = {
                                    if (displayWeekIdx > joinWeekIdx) {
                                        currentWeekOffset = (clampedOffset - 1).coerceAtLeast(minWeekOffset)
                                    }
                                },
                                onSlideNext = {
                                    if (displayWeekIdx < nowWeekIdx) {
                                        currentWeekOffset = (clampedOffset + 1).coerceAtMost(0)
                                    }
                                },
                                onResetCurrent = { currentWeekOffset = 0 },
                                onInspectCard = { card -> activeModalCard = card }
                            )
                        }
                    }
                }

                ProgressTab.ALBUM -> {
                    item(key = "album_header", contentType = "album_header") {
                        Box(modifier = tabContentAnimModifier) {
                            CardAlbumHeaderCard(rarityCounts = albumRarityCounts)
                        }
                    }
                    items(
                        items = albumWeeks,
                        key = { "album_week_${it.weekIndex}" },
                        contentType = { "album_week" }
                    ) { dropSet ->
                        Box(modifier = tabContentAnimModifier) {
                            CardAlbumWeekRow(
                                dropSet = dropSet,
                                memberWeekNumber = ProgressEngine.memberWeekNumber(dropSet.weekIndex, joinWeekIdx),
                                onInspectCard = { card -> activeModalCard = card }
                            )
                        }
                    }
                }

                ProgressTab.QUESTS -> {
                    item(key = "quests_content", contentType = "quests_content") {
                        Box(modifier = tabContentAnimModifier) {
                            QuestsContent(
                                quests = evaluatedQuests,
                                onClaimQuest = { q ->
                                    if (q.isDone && !q.isClaimed) {
                                        val updated = prefsStore.markRewardClaimed(memberId, q.claimKey)
                                        localClaimMap = updated
                                    }
                                }
                            )
                        }
                    }
                }
            }
        }
    }

    val viewingCard = activeModalCard
    if (viewingCard != null) {
        CardUnlockModal(
            card = viewingCard,
            theme = ProgressEngine.themeForWeek(viewingCard.weekIndex),
            memberWeekNumber = ProgressEngine.memberWeekNumber(viewingCard.weekIndex, joinWeekIdx),
            onClaim = {
                val updated = prefsStore.markRewardClaimed(memberId, viewingCard.id)
                localClaimMap = updated
                activeModalCard = viewingCard.copy(state = WeeklyCardState.CLAIMED, claimedOn = LocalDate.now().toString())
                scope.launch {
                    snackbarHostState.showSnackbar("Revealed ${viewingCard.englishName} · +${viewingCard.rarity.xp} XP collected")
                }
            },
            onDismiss = { activeModalCard = null }
        )
    }
}

@Composable
private fun ProgressHeroHeader(
    playerStats: ProgressPlayerStats,
    cardsCollected: Int
) {
    Surface(
        shape = RoundedCornerShape(26.dp),
        color = Color.Transparent,
        border = BorderStroke(1.2.dp, GoldGradientBrush),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(26.dp))
            .background(SanctuaryHeroBackground)
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(16.dp),
            modifier = Modifier.padding(22.dp)
        ) {
            // Top Row: Rank Emblem & Collection Pill
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Ornate Gold Medallion Avatar
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(52.dp)
                            .background(
                                Brush.radialGradient(
                                    colors = listOf(PortalGold, PortalGoldDeep),
                                    center = Offset(26.dp.value, 20.dp.value),
                                    radius = 35.dp.value
                                ),
                                CircleShape
                            )
                            .border(1.5.dp, Color(0xFFFFECB3), CircleShape)
                    ) {
                        Icon(
                            imageVector = Icons.Default.WorkspacePremium,
                            contentDescription = null,
                            tint = Color(0xFF142B22),
                            modifier = Modifier.size(28.dp)
                        )
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = "SADHANA RANK",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = PortalGoldLight,
                                letterSpacing = 1.2.sp
                            )
                            Text(text = "·", color = PortalGold)
                            Text(
                                text = "LVL ${playerStats.level}",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = Color.White.copy(alpha = 0.9f)
                            )
                        }
                        Text(
                            text = playerStats.rankTitle,
                            fontFamily = CormorantGaramondFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 28.sp,
                            color = Color.White,
                            lineHeight = 30.sp
                        )
                    }
                }

                // Cards Count Gem Pill
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = Color.White.copy(alpha = 0.09f),
                    border = BorderStroke(1.dp, PortalGold.copy(alpha = 0.45f))
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.EmojiEvents,
                            contentDescription = null,
                            tint = PortalGold,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "$cardsCollected Cards",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = PortalGoldLight
                        )
                    }
                }
            }

            // Sacred Mantra Quote Banner
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color.White.copy(alpha = 0.05f), RoundedCornerShape(12.dp))
                    .padding(horizontal = 12.dp, vertical = 6.dp)
            ) {
                Text(
                    text = "✦",
                    color = PortalGold,
                    fontSize = 10.sp
                )
                Text(
                    text = "Sthira Sukham Asanam · Steady & Joyful in Practice",
                    fontFamily = CormorantGaramondFontFamily,
                    fontStyle = FontStyle.Italic,
                    fontSize = 14.sp,
                    color = PortalGoldLight.copy(alpha = 0.85f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            // XP Progress Bar & Metric
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Total XP ${playerStats.xp}",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White.copy(alpha = 0.9f)
                    )
                    Text(
                        text = "Next Rank: ${playerStats.nextXp} XP",
                        style = MaterialTheme.typography.labelSmall,
                        color = PortalGoldLight.copy(alpha = 0.8f)
                    )
                }

                val animatedProgress by animateFloatAsState(
                    targetValue = playerStats.levelFraction,
                    animationSpec = spring(stiffness = 300f),
                    label = "levelProgress"
                )

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .background(Color.White.copy(alpha = 0.12f))
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(animatedProgress)
                            .height(8.dp)
                            .clip(RoundedCornerShape(999.dp))
                            .background(GoldGradientBrush)
                    )
                }
            }
        }
    }
}

@Composable
private fun ProgressTabRow(
    selectedTab: ProgressTab,
    onSelectTab: (ProgressTab) -> Unit,
    readyCardsCount: Int
) {
    val tabCount = ProgressTab.entries.size
    val gap = 6.dp
    BoxWithConstraints(
        modifier = Modifier
            .fillMaxWidth()
            .background(BookTrialCardSurface, RoundedCornerShape(18.dp))
            .border(1.dp, BookTrialBorder, RoundedCornerShape(18.dp))
            .padding(4.dp)
    ) {
        val pillWidth = (maxWidth - gap * (tabCount - 1)) / tabCount
        val targetOffset = (pillWidth + gap) * selectedTab.ordinal
        val animatedOffset by animateDpAsState(
            targetValue = targetOffset,
            animationSpec = spring(
                dampingRatio = 0.82f,
                stiffness = Spring.StiffnessMedium
            ),
            label = "progressTabPillOffset"
        )

        // Smooth sliding clay gradient active indicator
        Box(
            modifier = Modifier
                .offset(x = animatedOffset)
                .width(pillWidth)
                .height(48.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(Brush.verticalGradient(listOf(BookTrialClay, BookTrialClayDark)))
        )

        Row(
            horizontalArrangement = Arrangement.spacedBy(gap),
            modifier = Modifier.fillMaxWidth()
        ) {
            ProgressTab.entries.forEach { tab ->
                val selected = selectedTab == tab
                val labelColor by animateColorAsState(
                    targetValue = if (selected) Color.White else BookTrialInkSoft,
                    animationSpec = tween(durationMillis = 180),
                    label = "tabLabelColor_${tab.name}"
                )
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .clickable { onSelectTab(tab) }
                        .padding(horizontal = 6.dp, vertical = 8.dp)
                        .testTag("progress_tab_${tab.name.lowercase()}")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Text(
                            text = tab.label,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            color = labelColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (tab == ProgressTab.DROP && readyCardsCount > 0) {
                            Surface(
                                shape = CircleShape,
                                color = PortalGold,
                                border = BorderStroke(0.5.dp, Color(0xFFFFECB3))
                            ) {
                                Text(
                                    text = "$readyCardsCount",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = PortalForestDeep,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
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
private fun WeeklyDropContent(
    dropSet: WeeklyDropSet,
    memberWeekNumber: Int,
    totalMemberWeeks: Int,
    canSlidePrevious: Boolean,
    canSlideNext: Boolean,
    countdownLabel: String,
    onSlidePrevious: () -> Unit,
    onSlideNext: () -> Unit,
    onResetCurrent: () -> Unit,
    onInspectCard: (WeeklyCardItem) -> Unit
) {
    val theme = dropSet.theme
    val palette = theme.palette

    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        // Celestial Theme Header Card
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = palette.surfaceColor,
            border = BorderStroke(1.2.dp, palette.primaryColor.copy(alpha = 0.45f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                verticalArrangement = Arrangement.spacedBy(14.dp),
                modifier = Modifier.padding(20.dp)
            ) {
                // Navigation Bar: Week index and arrows
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Surface(
                        onClick = onSlidePrevious,
                        enabled = canSlidePrevious,
                        shape = CircleShape,
                        color = Color.White.copy(alpha = if (canSlidePrevious) 0.9f else 0.4f),
                        border = BorderStroke(1.dp, BookTrialBorder.copy(alpha = if (canSlidePrevious) 1f else 0.4f)),
                        modifier = Modifier
                            .size(44.dp)
                            .testTag("progress_week_prev")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                                contentDescription = "Previous week",
                                tint = BookTrialInk.copy(alpha = if (canSlidePrevious) 1f else 0.3f),
                                modifier = Modifier.size(24.dp)
                            )
                        }
                    }

                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "WEEK $memberWeekNumber OF $totalMemberWeeks",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = palette.secondaryColor,
                            letterSpacing = 1.2.sp
                        )
                        Text(
                            text = dropSet.dateRangeLabel,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = BookTrialInkSoft
                        )
                        if (dropSet.weekIndex != ProgressEngine.weekIndex(LocalDate.now())) {
                            Surface(
                                onClick = onResetCurrent,
                                shape = RoundedCornerShape(999.dp),
                                color = palette.primaryColor.copy(alpha = 0.15f),
                                modifier = Modifier.padding(top = 4.dp)
                            ) {
                                Text(
                                    text = "Jump to Current Week",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = palette.secondaryColor,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                                )
                            }
                        }
                    }

                    Surface(
                        onClick = onSlideNext,
                        enabled = canSlideNext,
                        shape = CircleShape,
                        color = Color.White.copy(alpha = if (canSlideNext) 0.9f else 0.4f),
                        border = BorderStroke(1.dp, BookTrialBorder.copy(alpha = if (canSlideNext) 1f else 0.4f)),
                        modifier = Modifier
                            .size(44.dp)
                            .testTag("progress_week_next")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                contentDescription = "Next week",
                                tint = BookTrialInk.copy(alpha = if (canSlideNext) 1f else 0.3f),
                                modifier = Modifier.size(24.dp)
                            )
                        }
                    }
                }

                // Theme Title & Evocative Tagline
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(text = "✦", color = palette.primaryColor, fontSize = 12.sp)
                        Text(
                            text = theme.name,
                            fontFamily = CormorantGaramondFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 30.sp,
                            color = palette.inkColor,
                            textAlign = TextAlign.Center
                        )
                        Text(text = "✦", color = palette.primaryColor, fontSize = 12.sp)
                    }
                    Text(
                        text = theme.tagline,
                        fontFamily = CormorantGaramondFontFamily,
                        fontStyle = FontStyle.Italic,
                        fontSize = 17.sp,
                        color = BookTrialInkSoft,
                        textAlign = TextAlign.Center
                    )
                }

                // 5-Class Lotus Attendance Beads Banner
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = Color.White.copy(alpha = 0.85f),
                    border = BorderStroke(1.dp, BookTrialBorder.copy(alpha = 0.6f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.padding(14.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "Weekly Attendance (${dropSet.classCount}/5 Classes)",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = BookTrialInk
                            )
                            Text(
                                text = "Next Drop: $countdownLabel",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = palette.secondaryColor
                            )
                        }

                        // 5 Jewel Beads Row
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            for (beadIdx in 1..5) {
                                val isAttended = beadIdx <= dropSet.classCount
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(30.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(
                                            if (isAttended) {
                                                Brush.verticalGradient(listOf(PortalEmerald, Color(0xFF1B4E3C)))
                                            } else {
                                                Brush.verticalGradient(listOf(Color(0xFFF7F4EE), Color(0xFFEBE6DC)))
                                            }
                                        )
                                        .border(
                                            1.dp,
                                            if (isAttended) Color(0xFF8CE3C3) else BookTrialBorder,
                                            RoundedCornerShape(8.dp)
                                        )
                                ) {
                                    if (isAttended) {
                                        Icon(
                                            imageVector = Icons.Default.CheckCircle,
                                            contentDescription = "Attended",
                                            tint = Color(0xFFD1FAE5),
                                            modifier = Modifier.size(16.dp)
                                        )
                                    } else {
                                        Text(
                                            text = "$beadIdx",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = BookTrialInkMuted
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // 4 Weekly Cards Grid
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            dropSet.cards.forEach { card ->
                WeeklyCardRow(card = card, palette = palette, onInspect = { onInspectCard(card) })
            }
        }
    }
}

@Composable
private fun WeeklyCardRow(
    card: WeeklyCardItem,
    palette: RewardPalette,
    onInspect: () -> Unit
) {
    val isReady = card.state == WeeklyCardState.READY
    val isClaimed = card.state == WeeklyCardState.CLAIMED

    Surface(
        onClick = onInspect,
        shape = RoundedCornerShape(20.dp),
        color = if (isReady) {
            palette.surfaceColor
        } else if (isClaimed) {
            Color(0xFFFDFCFA)
        } else {
            BookTrialCardSurface
        },
        border = BorderStroke(
            1.2.dp,
            when {
                isReady -> Brush.linearGradient(listOf(Color(0xFFFFECB3), palette.primaryColor, Color(0xFFFFD54F)))
                isClaimed -> Brush.linearGradient(listOf(PortalEmerald.copy(alpha = 0.5f), PortalEmerald.copy(alpha = 0.8f)))
                else -> Brush.linearGradient(listOf(BookTrialBorder, BookTrialBorder))
            }
        ),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("progress_card_row_${card.id}")
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            modifier = Modifier.padding(14.dp)
        ) {
            // Medallion Artwork Tile (stays concealed until manually tapped & claimed)
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(74.dp, 66.dp)
                    .background(
                        when {
                            isClaimed -> palette.surfaceColor
                            isReady -> Color(0xFF2C2318)
                            else -> Color(0xFF1E1A17)
                        },
                        RoundedCornerShape(14.dp)
                    )
                    .border(
                        if (isReady) 1.3.dp else 1.dp,
                        when {
                            isClaimed -> palette.primaryColor.copy(alpha = 0.45f)
                            isReady -> PortalGold
                            else -> Color(0xFF3E362E)
                        },
                        RoundedCornerShape(14.dp)
                    )
                    .padding(3.dp)
            ) {
                if (isClaimed) {
                    YogaPoseMedallionCanvas(
                        poseId = card.poseId,
                        palette = palette,
                        rarity = card.rarity,
                        flip = card.flip,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    MysteryPoseCanvas(
                        palette = palette,
                        rarity = card.rarity,
                        locked = !isReady,
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }

            // Card Description & Sanskrit
            Column(
                verticalArrangement = Arrangement.spacedBy(3.dp),
                modifier = Modifier.weight(1f)
            ) {
                // Rarity Pill
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = card.rarity.borderStart.copy(alpha = 0.14f),
                        border = BorderStroke(0.8.dp, card.rarity.borderStart.copy(alpha = 0.5f))
                    ) {
                        Text(
                            text = "${card.rarity.label.uppercase()} · ${card.rarity.classesNeeded} CLASS${if (card.rarity.classesNeeded == 1) "" else "ES"}",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            fontSize = 10.sp,
                            color = card.rarity.borderEnd,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                        )
                    }
                    Text(
                        text = "+${card.rarity.xp} XP",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = PortalGoldDeep,
                        fontSize = 11.sp
                    )
                }

                Text(
                    text = when {
                        isClaimed -> card.englishName
                        isReady -> "Ready to Reveal"
                        else -> "Locked Yoga Posture"
                    },
                    fontFamily = PlayfairDisplayFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 17.sp,
                    color = BookTrialInk
                )
                Text(
                    text = when {
                        isClaimed -> card.sanskritName
                        isReady -> "Tap to reveal & collect"
                        else -> "Attend ${card.remaining} more class${if (card.remaining == 1) "" else "es"} to unlock"
                    },
                    fontFamily = CormorantGaramondFontFamily,
                    fontStyle = FontStyle.Italic,
                    fontSize = 14.sp,
                    color = when {
                        isClaimed -> palette.secondaryColor
                        isReady -> PortalGoldDeep
                        else -> BookTrialInkMuted
                    }
                )
            }

            // Right Action Column
            when {
                isClaimed -> {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = PortalEmerald.copy(alpha = 0.12f),
                        border = BorderStroke(1.dp, PortalEmerald.copy(alpha = 0.35f)),
                        modifier = Modifier.padding(end = 2.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.CheckCircle,
                                contentDescription = null,
                                tint = PortalEmerald,
                                modifier = Modifier.size(15.dp)
                            )
                            Text(
                                text = "Claimed",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = PortalEmerald
                            )
                        }
                    }
                }

                isReady -> {
                    Button(
                        onClick = onInspect,
                        colors = ButtonDefaults.buttonColors(containerColor = PortalGold),
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                        elevation = ButtonDefaults.buttonElevation(defaultElevation = 2.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.AutoAwesome,
                            contentDescription = null,
                            tint = PortalForestDeep,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(
                            text = "Reveal",
                            fontWeight = FontWeight.Bold,
                            color = PortalForestDeep
                        )
                    }
                }

                else -> {
                    Surface(
                        shape = CircleShape,
                        color = BookTrialInk.copy(alpha = 0.06f),
                        modifier = Modifier.size(38.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.Lock,
                                contentDescription = null,
                                tint = BookTrialInkMuted,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CardAlbumHeaderCard(
    rarityCounts: Map<CardRarity, Int>
) {
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = BookTrialCardSurface,
        border = BorderStroke(1.2.dp, BookTrialBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.padding(20.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column {
                    Text(
                        text = "Samyuktha Archival Album",
                        fontFamily = CormorantGaramondFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 26.sp,
                        color = BookTrialInk
                    )
                    Text(
                        text = "Your timeless chronicle of yogic postures and weekly milestones.",
                        style = MaterialTheme.typography.bodySmall,
                        color = BookTrialInkSoft
                    )
                }
            }

            // Rarity Stats Breakdown Chips
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                CardRarity.entries.forEach { rarity ->
                    val count = rarityCounts[rarity] ?: 0
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = rarity.borderStart.copy(alpha = 0.12f),
                        border = BorderStroke(0.8.dp, rarity.borderStart.copy(alpha = 0.45f)),
                        modifier = Modifier.weight(1f)
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.padding(vertical = 8.dp)
                        ) {
                            Text(
                                text = "$count",
                                fontWeight = FontWeight.Bold,
                                fontSize = 16.sp,
                                color = rarity.borderEnd
                            )
                            Text(
                                text = rarity.label,
                                style = MaterialTheme.typography.labelSmall,
                                fontSize = 10.sp,
                                color = BookTrialInkMuted
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CardAlbumWeekRow(
    dropSet: WeeklyDropSet,
    memberWeekNumber: Int,
    onInspectCard: (WeeklyCardItem) -> Unit
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = BookTrialCardSurface,
        border = BorderStroke(1.dp, dropSet.theme.palette.primaryColor.copy(alpha = 0.35f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.padding(18.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column {
                    Text(
                        text = "Week $memberWeekNumber · ${dropSet.theme.name}",
                        fontFamily = PlayfairDisplayFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp,
                        color = dropSet.theme.palette.secondaryColor
                    )
                    Text(
                        text = dropSet.dateRangeLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = BookTrialInkMuted
                    )
                }

                val claimedThisWeek = dropSet.cards.count { it.state == WeeklyCardState.CLAIMED }
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = dropSet.theme.palette.primaryColor.copy(alpha = 0.12f)
                ) {
                    Text(
                        text = "$claimedThisWeek / 4 Collected",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = dropSet.theme.palette.secondaryColor,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }

            // 4 Arched Tarot-style Miniature Tiles
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                dropSet.cards.forEach { card ->
                    val isClaimed = card.state == WeeklyCardState.CLAIMED
                    val isReady = card.state == WeeklyCardState.READY

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(12.dp))
                            .background(
                                when {
                                    isClaimed -> dropSet.theme.palette.surfaceColor
                                    isReady -> dropSet.theme.palette.primaryColor.copy(alpha = 0.2f)
                                    else -> Color(0xFF1E1A17)
                                }
                            )
                            .border(
                                1.dp,
                                when {
                                    isClaimed -> dropSet.theme.palette.primaryColor
                                    isReady -> PortalGold
                                    else -> Color(0xFF38312B)
                                },
                                RoundedCornerShape(12.dp)
                            )
                            .clickable { onInspectCard(card) }
                            .padding(vertical = 10.dp, horizontal = 4.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            MiniAlbumGemArt(card = card, palette = dropSet.theme.palette)
                            Text(
                                text = card.rarity.label.uppercase().take(3),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                fontSize = 10.sp,
                                color = if (isClaimed) dropSet.theme.palette.secondaryColor else Color.White.copy(alpha = 0.7f)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun QuestsContent(
    quests: List<EvaluatedQuest>,
    onClaimQuest: (EvaluatedQuest) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        // Quests Sanctuary Header
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = BookTrialCardSurface,
            border = BorderStroke(1.2.dp, BookTrialBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                verticalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.padding(20.dp)
            ) {
                Text(
                    text = "Weekly Sadhana Quests",
                    fontFamily = CormorantGaramondFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 26.sp,
                    color = BookTrialInk
                )
                Text(
                    text = "Daily devotion, mindful breathing, and regular asana practice grant bonus XP to elevate your yogic rank.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = BookTrialInkSoft
                )
            }
        }

        // Individual Quest Cards
        quests.forEach { quest ->
            val icon = when (quest.spec.id) {
                ProgressQuestId.STUDIO -> Icons.Default.WorkspacePremium
                ProgressQuestId.FLAME -> Icons.Default.AutoAwesome
                ProgressQuestId.BREATH -> Icons.Default.Spa
                ProgressQuestId.CALM -> Icons.Default.SelfImprovement
            }

            Surface(
                shape = RoundedCornerShape(20.dp),
                color = if (quest.isDone && !quest.isClaimed) Color(0xFFFFFDF5) else BookTrialCardSurface,
                border = BorderStroke(
                    1.2.dp,
                    if (quest.isDone && !quest.isClaimed) PortalGold else BookTrialBorder
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.padding(18.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = if (quest.isDone) PortalGoldSoft else BookTrialCream,
                                border = BorderStroke(1.dp, if (quest.isDone) PortalGold else BookTrialBorder),
                                modifier = Modifier.size(42.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = icon,
                                        contentDescription = null,
                                        tint = if (quest.isDone) PortalGoldDeep else BookTrialClay,
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                            }

                            Column {
                                Text(
                                    text = quest.spec.title,
                                    fontFamily = PlayfairDisplayFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 17.sp,
                                    color = BookTrialInk
                                )
                                Text(
                                    text = quest.spec.description,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = BookTrialInkSoft
                                )
                            }
                        }

                        // Gold XP Pill
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = PortalGoldSoft,
                            border = BorderStroke(1.dp, PortalGold.copy(alpha = 0.5f))
                        ) {
                            Text(
                                text = "+${quest.spec.xp} XP",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = PortalForestDeep,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }

                    // Progress Track
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "Progress: ${quest.current} / ${quest.spec.target}",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = BookTrialInkMuted
                            )
                            Text(
                                text = "${(quest.fraction * 100).toInt()}%",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = if (quest.isDone) PortalEmerald else BookTrialInkMuted
                            )
                        }

                        val animatedFraction by animateFloatAsState(
                            targetValue = quest.fraction,
                            animationSpec = spring(stiffness = 300f),
                            label = "questFraction"
                        )

                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(7.dp)
                                .clip(RoundedCornerShape(999.dp))
                                .background(Color(0xFFEBE6DC))
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(animatedFraction)
                                    .height(7.dp)
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(
                                        if (quest.isDone) {
                                            Brush.horizontalGradient(listOf(PortalEmerald, Color(0xFF48BB78)))
                                        } else {
                                            Brush.horizontalGradient(listOf(BookTrialClay, Color(0xFFD4883A)))
                                        }
                                    )
                            )
                        }
                    }

                    // Claim / Done State
                    if (quest.isDone && !quest.isClaimed) {
                        Button(
                            onClick = { onClaimQuest(quest) },
                            colors = ButtonDefaults.buttonColors(containerColor = PortalGold),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(46.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.AutoAwesome,
                                contentDescription = null,
                                tint = PortalForestDeep,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Claim Sadhana Reward (+${quest.spec.xp} XP)",
                                fontWeight = FontWeight.Bold,
                                color = PortalForestDeep
                            )
                        }
                    } else if (quest.isClaimed) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = PortalEmerald.copy(alpha = 0.12f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center,
                                modifier = Modifier.padding(10.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.CheckCircle,
                                    contentDescription = null,
                                    tint = PortalEmerald,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "Completed & Blessed",
                                    fontWeight = FontWeight.Bold,
                                    color = PortalEmerald,
                                    fontSize = 13.sp
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

