package com.samyukthayoga.studio.ui.screens.breathing

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.samyukthayoga.studio.ui.components.StatusPill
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
import com.samyukthayoga.studio.ui.theme.BookTrialOnClay
import com.samyukthayoga.studio.ui.theme.BookTrialSurfaceHover
import com.samyukthayoga.studio.ui.theme.PlayfairDisplayFontFamily
import com.samyukthayoga.studio.ui.theme.SageDeep
import com.samyukthayoga.studio.ui.theme.StatusActive
import com.samyukthayoga.studio.ui.theme.StatusActiveBg
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.time.temporal.ChronoUnit
import java.util.Locale

private val BreathingCalCardShape = RoundedCornerShape(24.dp)
private val BreathingCalPillShape = RoundedCornerShape(999.dp)
private val BreathingCalKpiShape = RoundedCornerShape(16.dp)
private val BreathingCalDayShape = RoundedCornerShape(12.dp)
private val BreathingCalPanelShape = RoundedCornerShape(16.dp)
private val BreathingCalTodayChipShape = RoundedCornerShape(8.dp)
private val BreathingCalWeekDays = listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun")
private val BreathingCalDateFormatter = DateTimeFormatter.ofPattern("MMM d, yyyy", Locale.US)

private val BreathingCalDividerColor = BookTrialBorder.copy(alpha = 0.7f)
private val BreathingCalDisabledArrowColor = BookTrialInkMuted.copy(alpha = 0.4f)
private val BreathingCalFutureBg = BookTrialSurfaceHover.copy(alpha = 0.45f)
private val BreathingCalFutureBorder = BookTrialBorder.copy(alpha = 0.25f)
private val BreathingCalIdleBorder = BookTrialBorder.copy(alpha = 0.5f)
private val BreathingCalFutureText = BookTrialInkMuted.copy(alpha = 0.55f)

@Composable
fun BreathingPracticeCalendarCard(
    practiceHistoryMap: Map<String, BreathingDayPracticeRecord>,
    totalCompletedSessions: Int,
    totalCompletedMinutes: Int,
    currentStreak: Int,
    longestStreak: Int,
    modifier: Modifier = Modifier
) {
    val today = remember { LocalDate.now() }
    val currentMonth = remember(today) { YearMonth.from(today) }

    val parsedDateMap = remember(practiceHistoryMap) {
        buildMap<LocalDate, BreathingDayPracticeRecord> {
            practiceHistoryMap.forEach { (key, record) ->
                if (record.sessions > 0 || record.minutes > 0) {
                    val parsed = runCatching { LocalDate.parse(key) }.getOrNull()
                    if (parsed != null) put(parsed, record)
                }
            }
        }
    }

    val monthsList = remember(today, parsedDateMap) {
        buildBreathingCalendarMonthsList(today = today, practicedDates = parsedDateMap.keys)
    }

    var selectedDate by remember { mutableStateOf<LocalDate?>(today) }
    val pagerState = rememberPagerState(
        initialPage = monthsList.lastIndex,
        pageCount = { monthsList.size }
    )
    val chipListState = rememberLazyListState(initialFirstVisibleItemIndex = monthsList.lastIndex)
    val coroutineScope = rememberCoroutineScope()

    LaunchedEffect(pagerState.currentPage) {
        val target = pagerState.currentPage.coerceIn(0, monthsList.lastIndex)
        chipListState.animateScrollToItem(target)
    }

    val monthStatsMap = remember(parsedDateMap) {
        val acc = HashMap<YearMonth, Triple<Int, Int, Int>>()
        parsedDateMap.forEach { (date, record) ->
            val ym = YearMonth.from(date)
            val prev = acc[ym]
            acc[ym] = if (prev == null) {
                Triple(record.sessions, record.minutes, 1)
            } else {
                Triple(prev.first + record.sessions, prev.second + record.minutes, prev.third + 1)
            }
        }
        acc
    }

    val activeMonth = monthsList.getOrElse(pagerState.currentPage) { currentMonth }
    val activeMonthTitle = remember(activeMonth) {
        val monthName = activeMonth.month.getDisplayName(TextStyle.FULL, Locale.US)
        "$monthName ${activeMonth.year}"
    }
    val monthStats = monthStatsMap[activeMonth]
    val monthSessions = monthStats?.first ?: 0
    val monthMinutes = monthStats?.second ?: 0
    val monthActiveDays = monthStats?.third ?: 0
    val isCurrentMonth = activeMonth == currentMonth

    Surface(
        shape = BreathingCalCardShape,
        color = BookTrialCardSurface,
        shadowElevation = 0.dp,
        modifier = modifier
            .fillMaxWidth()
            .border(1.dp, BookTrialBorder, BreathingCalCardShape)
            .testTag("breathing_practice_calendar_card")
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
                Column(
                    verticalArrangement = Arrangement.spacedBy(3.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        text = "PRANAYAMA PRACTICE LOG",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = 1.2.sp,
                        color = BookTrialClayDark
                    )
                    Text(
                        text = "Practice Calendar Streak",
                        fontFamily = PlayfairDisplayFontFamily,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 24.sp,
                        letterSpacing = 0.15.sp,
                        color = BookTrialInk
                    )
                    Text(
                        text = "Tap any day to inspect completed breathing sessions and minutes.",
                        style = MaterialTheme.typography.bodySmall,
                        color = BookTrialInkSoft
                    )
                }

                Spacer(modifier = Modifier.width(8.dp))

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier
                        .background(BookTrialClaySoft, BreathingCalPillShape)
                        .border(1.dp, BookTrialBorder, BreathingCalPillShape)
                        .padding(horizontal = 12.dp, vertical = 7.dp)
                        .testTag("breathing_calendar_streak_badge")
                ) {
                    Icon(
                        imageVector = Icons.Default.LocalFireDepartment,
                        contentDescription = "Current practice streak",
                        tint = BookTrialClayDark,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "$currentStreak Day Streak",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = BookTrialClayDark
                    )
                }
            }

            // Completed Sessions, Total Minutes & Best Streak KPI Row
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                CalendarSummaryKpiTile(
                    label = "SESSIONS",
                    value = "$totalCompletedSessions",
                    unit = if (totalCompletedSessions == 1) "completed" else "completed",
                    modifier = Modifier
                        .weight(1f)
                        .testTag("breathing_total_sessions_kpi")
                )
                CalendarSummaryKpiTile(
                    label = "MINUTES",
                    value = "$totalCompletedMinutes",
                    unit = "min",
                    modifier = Modifier
                        .weight(1f)
                        .testTag("breathing_total_minutes_kpi")
                )
                CalendarSummaryKpiTile(
                    label = "BEST STREAK",
                    value = "$longestStreak",
                    unit = if (longestStreak == 1) "day" else "days",
                    modifier = Modifier
                        .weight(1f)
                        .testTag("breathing_best_streak_kpi")
                )
            }

            // Scrollable Month Selector Strip
            LazyRow(
                state = chipListState,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(horizontal = 2.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("breathing_calendar_month_strip")
            ) {
                itemsIndexed(
                    items = monthsList,
                    key = { _, ym -> ym.toString() }
                ) { index, ym ->
                    val selected = index == pagerState.currentPage
                    val shortMonth = ym.month.getDisplayName(TextStyle.SHORT, Locale.US)
                    val label = if (ym.year == currentMonth.year) {
                        shortMonth
                    } else {
                        "$shortMonth '${ym.year % 100}"
                    }
                    val hasPractice = ym in monthStatsMap

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                        modifier = Modifier
                            .heightIn(min = 40.dp)
                            .clip(BreathingCalPillShape)
                            .background(if (selected) BookTrialClay else BookTrialInputSurface)
                            .border(
                                width = 1.dp,
                                color = if (selected) BookTrialClayDark else BookTrialBorder,
                                shape = BreathingCalPillShape
                            )
                            .clickable {
                                coroutineScope.launch { pagerState.animateScrollToPage(index) }
                            }
                            .padding(horizontal = 12.dp, vertical = 8.dp)
                            .testTag("breathing_calendar_month_chip_$ym")
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            color = if (selected) BookTrialOnClay else BookTrialInk,
                            maxLines = 1
                        )
                        if (hasPractice) {
                            Box(
                                modifier = Modifier
                                    .size(6.dp)
                                    .background(if (selected) BookTrialOnClay else StatusActive, CircleShape)
                            )
                        }
                    }
                }
            }

            // Active Month Header + Prev / Next Arrows
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                IconButton(
                    onClick = {
                        val prev = (pagerState.currentPage - 1).coerceAtLeast(0)
                        coroutineScope.launch { pagerState.animateScrollToPage(prev) }
                    },
                    enabled = pagerState.currentPage > 0,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("breathing_calendar_prev_month_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                        contentDescription = "Previous month",
                        tint = if (pagerState.currentPage > 0) BookTrialInk else BreathingCalDisabledArrowColor
                    )
                }

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        text = activeMonthTitle,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = BookTrialInk,
                        maxLines = 1
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        val sessionWord = if (monthSessions == 1) "session" else "sessions"
                        val dayWord = if (monthActiveDays == 1) "day" else "days"
                        Text(
                            text = "$monthSessions $sessionWord · $monthMinutes min · $monthActiveDays $dayWord",
                            style = MaterialTheme.typography.labelSmall,
                            color = BookTrialInkSoft,
                            fontWeight = FontWeight.Medium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (!isCurrentMonth) {
                            Text(
                                text = "• Today",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = BookTrialClay,
                                modifier = Modifier
                                    .clip(BreathingCalTodayChipShape)
                                    .clickable {
                                        selectedDate = today
                                        coroutineScope.launch {
                                            pagerState.animateScrollToPage(monthsList.lastIndex)
                                        }
                                    }
                                    .padding(horizontal = 4.dp, vertical = 2.dp)
                            )
                        }
                    }
                }

                IconButton(
                    onClick = {
                        val next = (pagerState.currentPage + 1).coerceAtMost(monthsList.lastIndex)
                        coroutineScope.launch { pagerState.animateScrollToPage(next) }
                    },
                    enabled = pagerState.currentPage < monthsList.lastIndex,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("breathing_calendar_next_month_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                        contentDescription = "Next month",
                        tint = if (pagerState.currentPage < monthsList.lastIndex) BookTrialInk else BreathingCalDisabledArrowColor
                    )
                }
            }

            // Weekday Headers (Mon - Sun)
            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 2.dp)
            ) {
                BreathingCalWeekDays.forEach { dayName ->
                    Text(
                        text = dayName,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = BookTrialInkSoft,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // Swipeable Month Grid Pager
            val onSelectDay: (LocalDate) -> Unit = remember { { clicked -> selectedDate = clicked } }
            HorizontalPager(
                state = pagerState,
                beyondViewportPageCount = 0,
                key = { pageIdx -> monthsList[pageIdx].toString() },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(318.dp)
                    .testTag("breathing_calendar_month_pager")
            ) { pageIdx ->
                val month = monthsList[pageIdx]
                BreathingMonthGridPage(
                    month = month,
                    today = today,
                    selectedDate = selectedDate,
                    practiceByDate = parsedDateMap,
                    onSelectDate = onSelectDay
                )
            }

            HorizontalDivider(color = BreathingCalDividerColor)

            // Legend Row
            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    BreathingLegendItem(color = StatusActive, label = "Practiced")
                    BreathingLegendItem(color = BookTrialClay, label = "Today")
                }

                val activeDaysTotal = parsedDateMap.size
                Text(
                    text = "$activeDaysTotal active ${if (activeDaysTotal == 1) "day" else "days"} total",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = BookTrialClayDark
                )
            }

            // Selected Date Inspector
            AnimatedVisibility(visible = selectedDate != null) {
                selectedDate?.let { activeDate ->
                    BreathingSelectedDatePanel(
                        date = activeDate,
                        record = parsedDateMap[activeDate],
                        onDismiss = { selectedDate = null }
                    )
                }
            }
        }
    }
}

@Composable
private fun CalendarSummaryKpiTile(
    label: String,
    value: String,
    unit: String,
    modifier: Modifier = Modifier
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .background(BookTrialSurfaceHover, BreathingCalKpiShape)
            .border(1.dp, BookTrialBorder, BreathingCalKpiShape)
            .padding(horizontal = 8.dp, vertical = 10.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = 0.8.sp,
            color = BookTrialClay,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Row(
            verticalAlignment = Alignment.Bottom,
            horizontalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.SemiBold,
                color = BookTrialInk
            )
            Text(
                text = unit,
                style = MaterialTheme.typography.labelSmall,
                color = BookTrialInkSoft,
                maxLines = 1,
                modifier = Modifier.padding(bottom = 2.dp)
            )
        }
    }
}

@Composable
private fun BreathingLegendItem(color: Color, label: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .background(color, CircleShape)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = BookTrialInkSoft,
            maxLines = 1
        )
    }
}

@Composable
private fun BreathingMonthGridPage(
    month: YearMonth,
    today: LocalDate,
    selectedDate: LocalDate?,
    practiceByDate: Map<LocalDate, BreathingDayPracticeRecord>,
    onSelectDate: (LocalDate) -> Unit
) {
    val weeks = remember(month) { buildBreathingMonthGridCells(month).chunked(7) }

    Column(
        verticalArrangement = Arrangement.spacedBy(6.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        weeks.forEach { week ->
            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                week.forEach { date ->
                    if (date == null) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .padding(horizontal = 2.dp)
                                .height(48.dp)
                        )
                    } else {
                        val record = practiceByDate[date]
                        val hasPractice = record != null && (record.sessions > 0 || record.minutes > 0)
                        val isToday = date == today
                        val isSelected = date == selectedDate
                        val isFuture = date.isAfter(today)

                        val bgCol = when {
                            hasPractice -> StatusActiveBg
                            isToday -> BookTrialBadgeBg
                            isFuture -> BreathingCalFutureBg
                            else -> BookTrialSurfaceHover
                        }
                        val borderCol = when {
                            isSelected -> BookTrialClayDark
                            hasPractice -> StatusActive
                            isToday -> BookTrialClay
                            isFuture -> BreathingCalFutureBorder
                            else -> BreathingCalIdleBorder
                        }
                        val textCol = when {
                            hasPractice -> SageDeep
                            isToday -> BookTrialInk
                            isFuture -> BreathingCalFutureText
                            else -> BookTrialInkSoft
                        }

                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center,
                            modifier = Modifier
                                .weight(1f)
                                .padding(horizontal = 2.dp)
                                .height(48.dp)
                                .background(bgCol, BreathingCalDayShape)
                                .border(
                                    width = when {
                                        isSelected -> 2.dp
                                        hasPractice || isToday -> 1.5.dp
                                        else -> 1.dp
                                    },
                                    color = borderCol,
                                    shape = BreathingCalDayShape
                                )
                                .clickable { onSelectDate(date) }
                                .testTag("breathing_calendar_day_$date")
                        ) {
                            Text(
                                text = "${date.dayOfMonth}",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = if (hasPractice || isToday || isSelected) FontWeight.Bold else FontWeight.Medium,
                                color = textCol
                            )
                            if (hasPractice && record != null) {
                                Text(
                                    text = "${record.minutes}m",
                                    fontSize = 9.sp,
                                    lineHeight = 10.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = SageDeep,
                                    maxLines = 1
                                )
                            } else if (isToday) {
                                Spacer(modifier = Modifier.height(2.dp))
                                Box(
                                    modifier = Modifier
                                        .size(4.dp)
                                        .background(BookTrialClay, CircleShape)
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
private fun BreathingSelectedDatePanel(
    date: LocalDate,
    record: BreathingDayPracticeRecord?,
    onDismiss: () -> Unit
) {
    val displayDate = remember(date) { date.format(BreathingCalDateFormatter) }
    val hasPractice = record != null && (record.sessions > 0 || record.minutes > 0)
    val pillBg = if (hasPractice) StatusActiveBg else BookTrialBadgeBg
    val pillText = if (hasPractice) SageDeep else BookTrialInkSoft
    val pillLabel = if (hasPractice && record != null) {
        val sessionWord = if (record.sessions == 1) "Session" else "Sessions"
        "${record.sessions} $sessionWord · ${record.minutes} min"
    } else {
        "No Session"
    }

    Column(
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier
            .fillMaxWidth()
            .background(BookTrialInputSurface, BreathingCalPanelShape)
            .border(1.dp, BookTrialBorder, BreathingCalPanelShape)
            .padding(14.dp)
            .testTag("breathing_calendar_selected_date_panel")
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Practice on $displayDate",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = BookTrialInk
                )
                val summaryText = when {
                    hasPractice && record != null && record.exerciseNames.isNotEmpty() ->
                        record.exerciseNames.joinToString(" · ")
                    hasPractice && record != null ->
                        "Completed ${record.sessions} ${if (record.sessions == 1) "session" else "sessions"} (${record.minutes} min total)"
                    else ->
                        "Complete a breathing session to mark this day on your streak calendar."
                }
                Text(
                    text = summaryText,
                    style = MaterialTheme.typography.labelSmall,
                    color = BookTrialInkMuted,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            StatusPill(
                text = pillLabel,
                containerColor = pillBg,
                contentColor = pillText
            )
            IconButton(
                onClick = onDismiss,
                modifier = Modifier.minimumInteractiveComponentSize()
            ) {
                Icon(
                    imageVector = Icons.Default.Close,
                    contentDescription = "Close selected day details",
                    tint = BookTrialInkMuted,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

internal fun buildBreathingCalendarMonthsList(
    today: LocalDate,
    practicedDates: Set<LocalDate>
): List<YearMonth> {
    val currentMonth = YearMonth.from(today)
    val earliestMonth = practicedDates.minOrNull()?.let { YearMonth.from(it) } ?: currentMonth
    val diff = ChronoUnit.MONTHS.between(earliestMonth, currentMonth).toInt()
    val monthsBackCount = diff.coerceIn(11, 23)
    return (monthsBackCount downTo 0).map { offset -> currentMonth.minusMonths(offset.toLong()) }
}

internal fun buildBreathingMonthGridCells(month: YearMonth): List<LocalDate?> {
    val firstDay = month.atDay(1)
    val leadingEmpty = firstDay.dayOfWeek.value - 1
    val daysInMonth = month.lengthOfMonth()
    return List(42) { idx ->
        val dayIndex = idx - leadingEmpty
        if (dayIndex in 0 until daysInMonth) month.atDay(dayIndex + 1) else null
    }
}
