package com.samyukthayoga.studio.ui.screens.breathing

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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Spa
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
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
import com.samyukthayoga.studio.ui.theme.BookTrialOlive
import com.samyukthayoga.studio.ui.theme.BookTrialOliveSoft
import com.samyukthayoga.studio.ui.theme.BookTrialSurfaceHover
import com.samyukthayoga.studio.ui.theme.PlayfairDisplayFontFamily
import kotlin.math.roundToInt

@Composable
fun WeeklyBreathingAnalyticsCard(
    weeklyHistory: List<DailyBreathingStat>,
    modifier: Modifier = Modifier
) {
    val totalMinutes = remember(weeklyHistory) { weeklyHistory.sumOf { it.minutes } }
    val activeDays = remember(weeklyHistory) { weeklyHistory.count { it.minutes > 0 } }
    val avgMinutes = remember(weeklyHistory, totalMinutes) {
        if (weeklyHistory.isNotEmpty()) {
            (totalMinutes.toFloat() / weeklyHistory.size).roundToInt()
        } else {
            0
        }
    }
    val dailyGoalMinutes = 10 // Target daily minutes
    val cardShape = remember { RoundedCornerShape(24.dp) }
    val rowShape = remember { RoundedCornerShape(14.dp) }
    val pillShape = remember { RoundedCornerShape(999.dp) }
    val barBrush = remember {
        Brush.horizontalGradient(colors = listOf(BookTrialClay, BookTrialOlive))
    }

    Surface(
        shape = cardShape,
        color = BookTrialCardSurface,
        shadowElevation = 4.dp,
        modifier = modifier
            .fillMaxWidth()
            .border(1.dp, BookTrialBorder, cardShape)
            .testTag("weekly_breathing_analytics_card")
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(18.dp),
            modifier = Modifier.padding(20.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "WEEKLY PRANAYAMA ANALYTICS",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 1.2.sp,
                    color = BookTrialClayDark
                )
                Text(
                    text = "Breathing Practice Over the Last Week",
                    fontFamily = PlayfairDisplayFontFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 24.sp,
                    letterSpacing = 0.15.sp,
                    color = BookTrialInk
                )
                Text(
                    text = "Daily wellness progress and breathwork completion rings.",
                    style = MaterialTheme.typography.bodySmall,
                    color = BookTrialInkSoft
                )
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                WeeklyKpiTile(
                    label = "TOTAL",
                    value = "$totalMinutes",
                    unit = "min",
                    modifier = Modifier.weight(1f)
                )
                WeeklyKpiTile(
                    label = "ACTIVE",
                    value = "$activeDays",
                    unit = "/ 7 days",
                    modifier = Modifier.weight(1f)
                )
                WeeklyKpiTile(
                    label = "DAILY AVG",
                    value = "$avgMinutes",
                    unit = "min",
                    modifier = Modifier.weight(1f)
                )
            }

            HorizontalDivider(color = BookTrialBorder.copy(alpha = 0.7f))

            // Daily Progress Bars & Completion Visualizer (Replacing curve line chart)
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                weeklyHistory.forEach { stat ->
                    val progress = (stat.minutes.toFloat() / dailyGoalMinutes).coerceIn(0f, 1f)
                    val isCompleted = stat.minutes >= dailyGoalMinutes

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(rowShape)
                            .background(BookTrialSurfaceHover)
                            .border(1.dp, BookTrialBorder.copy(alpha = 0.6f), rowShape)
                            .padding(horizontal = 12.dp, vertical = 10.dp)
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(if (stat.minutes > 0) BookTrialOliveSoft else BookTrialBadgeBg)
                        ) {
                            Icon(
                                imageVector = if (isCompleted) Icons.Default.CheckCircle else Icons.Default.Spa,
                                contentDescription = null,
                                tint = if (stat.minutes > 0) BookTrialOlive else BookTrialInkMuted,
                                modifier = Modifier.size(18.dp)
                            )
                        }

                        Column(
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Row(
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = stat.dayLabel,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = BookTrialInk
                                )
                                Text(
                                    text = "${stat.minutes} min logged",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Medium,
                                    color = BookTrialClayDark
                                )
                            }

                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(6.dp)
                                    .clip(pillShape)
                                    .background(BookTrialBorder.copy(alpha = 0.4f))
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth(progress)
                                        .height(6.dp)
                                        .clip(pillShape)
                                        .background(barBrush)
                                )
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
                Text(
                    text = "Practice logs update automatically upon completing a breathing session.",
                    style = MaterialTheme.typography.labelSmall,
                    color = BookTrialInkSoft,
                    modifier = Modifier.weight(1f)
                )
                Spacer(modifier = Modifier.padding(horizontal = 6.dp))
                Text(
                    text = "Samyuktha Yoga Analytics",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = BookTrialClayDark
                )
            }
        }
    }
}

@Composable
private fun WeeklyKpiTile(
    label: String,
    value: String,
    unit: String,
    modifier: Modifier = Modifier
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(BookTrialSurfaceHover)
            .border(1.dp, BookTrialBorder, RoundedCornerShape(16.dp))
            .padding(horizontal = 10.dp, vertical = 10.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = 0.9.sp,
            color = BookTrialClay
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
                modifier = Modifier.padding(bottom = 2.dp)
            )
        }
    }
}
