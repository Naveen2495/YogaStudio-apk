package com.samyukthayoga.studio.ui.screens.memberportal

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
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Schedule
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
import com.samyukthayoga.studio.data.model.AttendanceEntity
import com.samyukthayoga.studio.data.model.AttendanceStatus
import com.samyukthayoga.studio.data.repository.StudioRepository
import com.samyukthayoga.studio.ui.components.StatusPill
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
import com.samyukthayoga.studio.ui.theme.BookTrialOnClay
import com.samyukthayoga.studio.ui.theme.BookTrialSurfaceHover
import com.samyukthayoga.studio.ui.theme.PlayfairDisplayFontFamily
import com.samyukthayoga.studio.ui.theme.SageDeep
import com.samyukthayoga.studio.ui.theme.StatusActive
import com.samyukthayoga.studio.ui.theme.StatusActiveBg
import com.samyukthayoga.studio.ui.theme.StatusDangerBg
import com.samyukthayoga.studio.ui.theme.StatusWarning
import com.samyukthayoga.studio.ui.theme.StatusWarningBg
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.TextStyle
import java.time.temporal.ChronoUnit
import java.util.Locale

private val CalendarCardShape = RoundedCornerShape(22.dp)
private val CalendarPillShape = RoundedCornerShape(999.dp)
private val CalendarDayCellShape = RoundedCornerShape(12.dp)
private val CalendarPanelShape = RoundedCornerShape(16.dp)
private val CalendarTodayPillShape = RoundedCornerShape(8.dp)
private val CalendarWeekDaysHeader = listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun")
private val CalendarFutureBg = BookTrialSurfaceHover.copy(alpha = 0.45f)
private val CalendarFutureBorder = BookTrialBorder.copy(alpha = 0.25f)
private val CalendarIdleBorder = BookTrialBorder.copy(alpha = 0.5f)
private val CalendarFutureText = BookTrialInkMuted.copy(alpha = 0.55f)
private val CalendarArrowDisabled = BookTrialInkMuted.copy(alpha = 0.4f)
private val CalendarDividerColor = BookTrialBorder.copy(alpha = 0.7f)

@Composable
fun PortalCalendarStreakCard(
    dateStatusMap: Map<LocalDate, AttendanceStatus>,
    dateLogsMap: Map<LocalDate, List<AttendanceEntity>> = emptyMap(),
    currentStreak: Int,
    longestStreak: Int,
    modifier: Modifier = Modifier
) {
    val today = remember { LocalDate.now() }
    val currentMonth = remember(today) { YearMonth.from(today) }
    val allDatesSet = remember(dateStatusMap) { dateStatusMap.keys }
    val monthsList = remember(today, allDatesSet) {
        buildCalendarMonthsList(today = today, attendedDatesSet = allDatesSet)
    }
    val monthCountsTriple = remember(dateStatusMap) {
        val present = HashMap<YearMonth, Int>()
        val postponed = HashMap<YearMonth, Int>()
        val cancelled = HashMap<YearMonth, Int>()
        val any = HashMap<YearMonth, Int>()
        dateStatusMap.forEach { (date, status) ->
            val ym = YearMonth.from(date)
            any[ym] = (any[ym] ?: 0) + 1
            when (status) {
                AttendanceStatus.PRESENT -> present[ym] = (present[ym] ?: 0) + 1
                AttendanceStatus.POSTPONED -> postponed[ym] = (postponed[ym] ?: 0) + 1
                AttendanceStatus.CANCELLED -> cancelled[ym] = (cancelled[ym] ?: 0) + 1
            }
        }
        Triple(present, postponed to cancelled, any)
    }
    val presentCountByMonth = monthCountsTriple.first
    val postponedCountByMonth = monthCountsTriple.second.first
    val cancelledCountByMonth = monthCountsTriple.second.second
    val anyStatusCountByMonth = monthCountsTriple.third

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

    val activeMonth = monthsList.getOrElse(pagerState.currentPage) { currentMonth }
    val activeMonthTitle = remember(activeMonth) {
        val monthName = activeMonth.month.getDisplayName(TextStyle.FULL, Locale.US)
        "$monthName ${activeMonth.year}"
    }
    val presentInMonth = presentCountByMonth[activeMonth] ?: 0
    val postponedInMonth = postponedCountByMonth[activeMonth] ?: 0
    val cancelledInMonth = cancelledCountByMonth[activeMonth] ?: 0

    val isCurrentMonth = activeMonth == currentMonth

    Surface(
        shape = CalendarCardShape,
        color = BookTrialCardSurface,
        shadowElevation = 0.dp,
        modifier = modifier
            .fillMaxWidth()
            .border(1.dp, BookTrialBorder, CalendarCardShape)
            .testTag("portal_calendar_streak_card")
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(14.dp),
            modifier = Modifier.padding(20.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp), modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Practice Calendar Streak",
                        fontFamily = PlayfairDisplayFontFamily,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 22.sp,
                        letterSpacing = 0.15.sp,
                        color = BookTrialInk
                    )
                    Text(
                        text = "Tap any day to view synced Present, Postponed, or Cancelled status",
                        style = MaterialTheme.typography.bodySmall,
                        color = BookTrialInkMuted
                    )
                }

                Spacer(modifier = Modifier.width(8.dp))

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier
                        .background(BookTrialClaySoft, CalendarPillShape)
                        .border(1.dp, BookTrialBorder, CalendarPillShape)
                        .padding(horizontal = 10.dp, vertical = 6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.LocalFireDepartment,
                        contentDescription = null,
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

            // Scrollable Previous Months Selector Strip
            LazyRow(
                state = chipListState,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(horizontal = 2.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("calendar_month_strip")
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
                    val hasActivity = (anyStatusCountByMonth[ym] ?: 0) > 0
                    val hasPresent = (presentCountByMonth[ym] ?: 0) > 0

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                        modifier = Modifier
                            .heightIn(min = 40.dp)
                            .clip(CalendarPillShape)
                            .background(if (selected) BookTrialClay else BookTrialInputSurface)
                            .border(
                                width = 1.dp,
                                color = if (selected) BookTrialClayDark else BookTrialBorder,
                                shape = CalendarPillShape
                            )
                            .clickable {
                                coroutineScope.launch { pagerState.animateScrollToPage(index) }
                            }
                            .padding(horizontal = 12.dp, vertical = 8.dp)
                            .testTag("calendar_month_chip_$ym")
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            color = if (selected) BookTrialOnClay else BookTrialInk,
                            maxLines = 1
                        )
                        if (hasActivity) {
                            Box(
                                modifier = Modifier
                                    .size(6.dp)
                                    .background(
                                        when {
                                            selected -> BookTrialOnClay
                                            hasPresent -> StatusActive
                                            else -> StatusWarning
                                        },
                                        CircleShape
                                    )
                            )
                        }
                    }
                }
            }

            // Active Month Header + Prev/Next Controls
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
                        .testTag("calendar_prev_month_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                        contentDescription = "Previous month",
                        tint = if (pagerState.currentPage > 0) BookTrialInk else CalendarArrowDisabled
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
                        Text(
                            text = "$presentInMonth Present • $postponedInMonth Postponed • $cancelledInMonth Cancelled",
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
                                    .clip(CalendarTodayPillShape)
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
                        .testTag("calendar_next_month_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                        contentDescription = "Next month",
                        tint = if (pagerState.currentPage < monthsList.lastIndex) BookTrialInk else CalendarArrowDisabled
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
                CalendarWeekDaysHeader.forEach { dayName ->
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

            // Horizontally Swipeable Month Calendar Pager
            val onSelectDay: (LocalDate) -> Unit = remember { { clicked -> selectedDate = clicked } }
            HorizontalPager(
                state = pagerState,
                beyondViewportPageCount = 0,
                key = { pageIdx -> monthsList[pageIdx].toString() },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(318.dp)
                    .testTag("calendar_month_pager")
            ) { pageIdx ->
                val month = monthsList[pageIdx]
                MonthGridPage(
                    month = month,
                    today = today,
                    selectedDate = selectedDate,
                    dateStatusMap = dateStatusMap,
                    onSelectDate = onSelectDay
                )
            }

            HorizontalDivider(color = CalendarDividerColor)

            // Legend Row: Present / Postponed / Cancelled + Best Streak
            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    StatusLegendItem(color = StatusActive, label = "Present")
                    StatusLegendItem(color = StatusWarning, label = "Postponed")
                    StatusLegendItem(color = BookTrialError, label = "Cancelled")
                }

                Text(
                    text = "Best: $longestStreak d",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = BookTrialClayDark
                )
            }

            // Selected Date Inspector (Synced from Staff App)
            AnimatedVisibility(visible = selectedDate != null) {
                selectedDate?.let { activeDate ->
                    val statusForDay = dateStatusMap[activeDate]
                    val logsForDay = dateLogsMap[activeDate].orEmpty()
                    SelectedDateStatusPanel(
                        date = activeDate,
                        currentStatus = statusForDay,
                        logs = logsForDay,
                        onDismiss = { selectedDate = null }
                    )
                }
            }
        }
    }
}

@Composable
private fun StatusLegendItem(color: Color, label: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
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
private fun MonthGridPage(
    month: YearMonth,
    today: LocalDate,
    selectedDate: LocalDate?,
    dateStatusMap: Map<LocalDate, AttendanceStatus>,
    onSelectDate: (LocalDate) -> Unit
) {
    val cells = remember(month) { buildMonthGridCells(month) }
    val weeks = remember(cells) { cells.chunked(7) }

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
                        val status = dateStatusMap[date]
                        val isToday = date == today
                        val isSelected = date == selectedDate
                        val isFuture = date.isAfter(today)

                        val bgCol = when (status) {
                            AttendanceStatus.PRESENT -> StatusActiveBg
                            AttendanceStatus.POSTPONED -> StatusWarningBg
                            AttendanceStatus.CANCELLED -> StatusDangerBg
                            null -> when {
                                isToday -> BookTrialBadgeBg
                                isFuture -> CalendarFutureBg
                                else -> BookTrialSurfaceHover
                            }
                        }
                        val borderCol = when {
                            isSelected -> BookTrialClayDark
                            status == AttendanceStatus.PRESENT -> StatusActive
                            status == AttendanceStatus.POSTPONED -> StatusWarning
                            status == AttendanceStatus.CANCELLED -> BookTrialError
                            isToday -> BookTrialClay
                            else -> if (isFuture) CalendarFutureBorder else CalendarIdleBorder
                        }
                        val textCol = when (status) {
                            AttendanceStatus.PRESENT -> SageDeep
                            AttendanceStatus.POSTPONED -> StatusWarning
                            AttendanceStatus.CANCELLED -> BookTrialError
                            null -> when {
                                isToday -> BookTrialInk
                                isFuture -> CalendarFutureText
                                else -> BookTrialInkSoft
                            }
                        }
                        val dotCol = when (status) {
                            AttendanceStatus.PRESENT -> StatusActive
                            AttendanceStatus.POSTPONED -> StatusWarning
                            AttendanceStatus.CANCELLED -> BookTrialError
                            null -> null
                        }

                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center,
                            modifier = Modifier
                                .weight(1f)
                                .padding(horizontal = 2.dp)
                                .height(48.dp)
                                .background(bgCol, CalendarDayCellShape)
                                .border(
                                    width = when {
                                        isSelected -> 2.dp
                                        status != null || isToday -> 1.5.dp
                                        else -> 1.dp
                                    },
                                    color = borderCol,
                                    shape = CalendarDayCellShape
                                )
                                .clickable { onSelectDate(date) }
                                .testTag("calendar_day_$date")
                        ) {
                            Text(
                                text = "${date.dayOfMonth}",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = if (status != null || isToday || isSelected) FontWeight.Bold else FontWeight.Medium,
                                color = textCol
                            )
                            if (dotCol != null) {
                                Spacer(modifier = Modifier.height(2.dp))
                                Box(
                                    modifier = Modifier
                                        .size(5.dp)
                                        .background(dotCol, CircleShape)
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
private fun SelectedDateStatusPanel(
    date: LocalDate,
    currentStatus: AttendanceStatus?,
    logs: List<AttendanceEntity>,
    onDismiss: () -> Unit
) {
    val displayDate = remember(date) { StudioRepository.formatDisplayDate(date) }
    val (pillBg, pillText) = when (currentStatus) {
        AttendanceStatus.PRESENT -> StatusActiveBg to SageDeep
        AttendanceStatus.POSTPONED -> StatusWarningBg to StatusWarning
        AttendanceStatus.CANCELLED -> StatusDangerBg to BookTrialError
        null -> BookTrialBadgeBg to BookTrialInkSoft
    }

    Column(
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier
            .fillMaxWidth()
            .background(BookTrialInputSurface, CalendarPanelShape)
            .border(1.dp, BookTrialBorder, CalendarPanelShape)
            .padding(14.dp)
            .testTag("calendar_selected_date_panel")
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Attendance on $displayDate",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = BookTrialInk
                )
                val firstLog = logs.firstOrNull()
                Text(
                    text = if (firstLog != null) {
                        listOf(firstLog.classType, firstLog.time, firstLog.method)
                            .filter { it.isNotBlank() }
                            .joinToString(" • ")
                    } else {
                        "Synced automatically when updated from the studio staff app"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = BookTrialInkMuted,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            StatusPill(
                text = currentStatus?.label ?: "No Session",
                containerColor = pillBg,
                contentColor = pillText
            )
            IconButton(
                onClick = onDismiss,
                modifier = Modifier.minimumInteractiveComponentSize()
            ) {
                Icon(
                    imageVector = Icons.Default.Close,
                    contentDescription = "Close selected day panel",
                    tint = BookTrialInkMuted,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

internal fun buildCalendarMonthsList(
    today: LocalDate,
    attendedDatesSet: Set<LocalDate>
): List<YearMonth> {
    val currentMonth = YearMonth.from(today)
    val earliestAttendedMonth = attendedDatesSet.minOrNull()?.let { YearMonth.from(it) } ?: currentMonth
    val diff = ChronoUnit.MONTHS.between(earliestAttendedMonth, currentMonth).toInt()
    val monthsBackCount = diff.coerceIn(11, 23)
    return (monthsBackCount downTo 0).map { offset -> currentMonth.minusMonths(offset.toLong()) }
}

internal fun buildMonthGridCells(month: YearMonth): List<LocalDate?> {
    val firstDay = month.atDay(1)
    val leadingEmpty = firstDay.dayOfWeek.value - 1
    val daysInMonth = month.lengthOfMonth()
    return List(42) { idx ->
        val dayIndex = idx - leadingEmpty
        if (dayIndex in 0 until daysInMonth) month.atDay(dayIndex + 1) else null
    }
}
