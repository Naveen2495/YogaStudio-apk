package com.samyukthayoga.studio.ui.screens.memberportal

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.samyukthayoga.studio.ui.theme.BookTrialBadgeBg
import com.samyukthayoga.studio.ui.theme.BookTrialBorder
import com.samyukthayoga.studio.ui.theme.BookTrialCardSurface
import com.samyukthayoga.studio.ui.theme.BookTrialClay
import com.samyukthayoga.studio.ui.theme.BookTrialClayDark
import com.samyukthayoga.studio.ui.theme.BookTrialClaySoft
import com.samyukthayoga.studio.ui.theme.BookTrialInk
import com.samyukthayoga.studio.ui.theme.BookTrialInkMuted
import com.samyukthayoga.studio.ui.theme.BookTrialInkSoft
import com.samyukthayoga.studio.ui.theme.BookTrialSurfaceHover
import com.samyukthayoga.studio.ui.theme.PlayfairDisplayFontFamily
import java.time.LocalDate

@Composable
fun PortalCalendarStreakCard(
    attendedDatesSet: Set<LocalDate>,
    currentStreak: Int,
    longestStreak: Int,
    modifier: Modifier = Modifier
) {
    val today = LocalDate.now()
    val daysList: List<LocalDate> = remember(today) {
        (27 downTo 0).map { offset -> today.minusDays(offset.toLong()) }
    }
    val weekDaysHeader = listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun")

    Surface(
        shape = RoundedCornerShape(22.dp),
        color = BookTrialCardSurface,
        shadowElevation = 3.dp,
        modifier = modifier
            .fillMaxWidth()
            .border(1.dp, BookTrialBorder, RoundedCornerShape(22.dp))
            .testTag("portal_calendar_streak_card")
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
                        text = "Your 28-day practice consistency map & streak tracker",
                        style = MaterialTheme.typography.bodySmall,
                        color = BookTrialInkMuted
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .background(BookTrialClaySoft)
                        .border(1.dp, BookTrialBorder, RoundedCornerShape(999.dp))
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

            // Weekday Headers
            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp)
            ) {
                weekDaysHeader.forEach { dayName ->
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

            // 4 Weeks Grid (28 Days)
            val weeks: List<List<LocalDate>> = daysList.chunked(7)
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                weeks.forEach { week ->
                    Row(
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        week.forEach { date ->
                            val isAttended = date in attendedDatesSet
                            val isToday = date == today
                            val dayNum = date.dayOfMonth

                            val (bgCol, borderCol, textCol) = when {
                                isAttended -> Triple(BookTrialClaySoft, BookTrialClay, BookTrialClayDark)
                                isToday -> Triple(BookTrialBadgeBg, BookTrialBorder, BookTrialInk)
                                else -> Triple(BookTrialSurfaceHover, Color.Transparent, BookTrialInkSoft)
                            }

                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center,
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(horizontal = 2.dp)
                                    .height(44.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(bgCol)
                                    .border(
                                        width = if (isToday || isAttended) 1.5.dp else 1.dp,
                                        color = if (isAttended) BookTrialClay else if (isToday) BookTrialBorder else BookTrialBorder.copy(alpha = 0.5f),
                                        shape = RoundedCornerShape(12.dp)
                                    )
                            ) {
                                Text(
                                    text = "$dayNum",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = if (isAttended || isToday) FontWeight.Bold else FontWeight.Medium,
                                    color = textCol
                                )
                                if (isAttended) {
                                    Box(
                                        modifier = Modifier
                                            .size(4.dp)
                                            .clip(CircleShape)
                                            .background(BookTrialClayDark)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            HorizontalDivider(color = BookTrialBorder.copy(alpha = 0.7f))

            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(10.dp)
                            .clip(CircleShape)
                            .background(BookTrialClay)
                    )
                    Text(
                        text = "Attended Practice",
                        style = MaterialTheme.typography.labelSmall,
                        color = BookTrialInkSoft
                    )
                }

                Text(
                    text = "Best Streak: $longestStreak Days",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = BookTrialClayDark
                )
            }
        }
    }
}
