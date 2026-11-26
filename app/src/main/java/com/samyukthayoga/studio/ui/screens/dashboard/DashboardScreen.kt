package com.samyukthayoga.studio.ui.screens.dashboard

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CurrencyRupee
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.HowToReg
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.PieChart
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.samyukthayoga.studio.data.repository.StudioRepository
import com.samyukthayoga.studio.ui.components.AvatarBadge
import com.samyukthayoga.studio.ui.components.BookTrialScreenGradient
import com.samyukthayoga.studio.ui.components.EmptyStateCard
import com.samyukthayoga.studio.ui.components.KpiCard
import com.samyukthayoga.studio.ui.components.RevenueBarChart
import com.samyukthayoga.studio.ui.components.RevenueDonutChart
import com.samyukthayoga.studio.ui.components.StatusPill
import com.samyukthayoga.studio.ui.components.bookTrialFilterChipBorder
import com.samyukthayoga.studio.ui.components.bookTrialFilterChipColors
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
import com.samyukthayoga.studio.ui.theme.SageDeep
import com.samyukthayoga.studio.ui.theme.StatusInfo
import com.samyukthayoga.studio.ui.theme.StatusInfoBg
import com.samyukthayoga.studio.ui.theme.StatusWarning
import com.samyukthayoga.studio.ui.theme.StatusWarningBg
import java.time.LocalDate

@Composable
fun DashboardScreen(
    viewModel: DashboardViewModel
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val todayDisplay = StudioRepository.formatDisplayDate(LocalDate.now())

    LazyColumn(
        verticalArrangement = Arrangement.spacedBy(16.dp),
        modifier = Modifier
            .fillMaxSize()
            .background(BookTrialScreenGradient)
            .padding(horizontal = 16.dp, vertical = 12.dp)
    ) {
        item {
            Column {
                Text(
                    text = "Studio Dashboard",
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                    color = BookTrialInk
                )
                Text(
                    text = "Welcome back! Studio overview for $todayDisplay.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = BookTrialClayDark
                )
            }
        }

        item {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    KpiCard(
                        title = "Member Attendance",
                        value = state.todayAttendanceCount.toString(),
                        icon = Icons.Default.HowToReg,
                        iconTint = BookTrialClay,
                        iconBg = BookTrialClaySoft,
                        subtitle = "Live",
                        modifier = Modifier.weight(1f)
                    )
                    KpiCard(
                        title = "Trial Bookings Today",
                        value = state.trialsTodayCount.toString(),
                        icon = Icons.Default.Bolt,
                        iconTint = SageDeep,
                        iconBg = BookTrialOliveSoft,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    KpiCard(
                        title = "Total Leads (Database)",
                        value = state.totalLeadsCount.toString(),
                        icon = Icons.Default.PersonAdd,
                        iconTint = BookTrialClayDark,
                        iconBg = BookTrialBadgeBg,
                        modifier = Modifier.weight(1f)
                    )
                    KpiCard(
                        title = "Active Members",
                        value = state.activeMembersCount.toString(),
                        icon = Icons.Default.Groups,
                        iconTint = BookTrialOlive,
                        iconBg = BookTrialOliveSoft,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        item {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = BookTrialCardSurface),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, BookTrialBorder, RoundedCornerShape(16.dp))
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Latest Check-ins",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = BookTrialInk
                        )
                        StatusPill("Today", BookTrialClaySoft, BookTrialClayDark)
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    HorizontalDivider(color = BookTrialBorder)
                    if (state.recentLogsToday.isEmpty()) {
                        Text(
                            text = "No activity recorded today.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = BookTrialInkMuted,
                            modifier = Modifier.padding(vertical = 18.dp)
                        )
                    } else {
                        state.recentLogsToday.forEach { log ->
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 10.dp)
                            ) {
                                AvatarBadge(name = log.name, photoUri = log.photoUri, size = 38.dp)
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(log.name, style = MaterialTheme.typography.titleSmall, color = BookTrialInk)
                                    Text("Arrived at ${log.time}", style = MaterialTheme.typography.bodyMedium, color = BookTrialInkSoft)
                                }
                                Box(
                                    modifier = Modifier
                                        .size(10.dp)
                                        .clip(CircleShape)
                                        .background(BookTrialOlive)
                                )
                            }
                        }
                    }
                }
            }
        }

        item {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = BookTrialCardSurface),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, BookTrialBorder, RoundedCornerShape(16.dp))
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Upcoming Trials", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, color = BookTrialInk)
                        Icon(Icons.Default.CalendarMonth, contentDescription = "Upcoming Trials", tint = BookTrialClay)
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    HorizontalDivider(color = BookTrialBorder)
                    if (state.upcomingTrials.isEmpty()) {
                        Text(
                            text = "No trials scheduled soon.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = BookTrialInkMuted,
                            modifier = Modifier.padding(vertical = 18.dp)
                        )
                    } else {
                        state.upcomingTrials.forEach { trial ->
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 10.dp)
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(trial.fullName, style = MaterialTheme.typography.titleSmall, color = BookTrialInk)
                                    Text(
                                        "${StudioRepository.formatDisplayDate(trial.trialDate)} • ${trial.trialTime.ifBlank { "TBD" }}",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = BookTrialInkSoft
                                    )
                                }
                                StatusPill(
                                    text = trial.yogaExperience.split(" ").firstOrNull().orEmpty().ifEmpty { "Trial" },
                                    containerColor = BookTrialClaySoft,
                                    contentColor = BookTrialClayDark
                                )
                            }
                        }
                    }
                }
            }
        }

        item {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.padding(top = 6.dp)
            ) {
                Icon(Icons.Default.AccountBalanceWallet, contentDescription = "Finance & Revenue", tint = BookTrialClay)
                Text("Finance & Revenue", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, color = BookTrialInk)
            }
        }

        item {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                    KpiCard(
                        title = "Total Revenue",
                        value = StudioRepository.formatCurrencyShort(state.totalRevenue, state.currencyCode),
                        icon = Icons.Default.CurrencyRupee,
                        iconTint = SageDeep,
                        iconBg = BookTrialOliveSoft,
                        subtitle = "Lifetime",
                        modifier = Modifier.weight(1f)
                    )
                    KpiCard(
                        title = "Avg Revenue / Month",
                        value = StudioRepository.formatCurrencyShort(state.avgRevenuePerMonth, state.currencyCode),
                        icon = Icons.Default.TrendingUp,
                        iconTint = BookTrialClay,
                        iconBg = BookTrialClaySoft,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                    KpiCard(
                        title = "Active Subscriptions",
                        value = state.activeMembersCount.toString(),
                        icon = Icons.Default.Groups,
                        iconTint = StatusWarning,
                        iconBg = StatusWarningBg,
                        modifier = Modifier.weight(1f)
                    )
                    KpiCard(
                        title = "Total Enrolled",
                        value = state.totalMembersCount.toString(),
                        icon = Icons.Default.BarChart,
                        iconTint = StatusInfo,
                        iconBg = StatusInfoBg,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        item {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = BookTrialCardSurface),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, BookTrialBorder, RoundedCornerShape(16.dp))
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                    ) {
                        RevenuePeriodTab.entries.forEach { tab ->
                            val selected = state.selectedRevenueTab == tab
                            FilterChip(
                                selected = selected,
                                onClick = { viewModel.selectTab(tab) },
                                label = { Text(tab.label) },
                                colors = bookTrialFilterChipColors(),
                                border = bookTrialFilterChipBorder(selected),
                                modifier = Modifier.testTag("revenue_tab_${tab.name.lowercase()}")
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    val periodTotal = state.barChartData.sumOf { it.value }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Revenue Overview", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, color = BookTrialInk)
                        Text(
                            text = StudioRepository.formatCurrencyShort(periodTotal, state.currencyCode),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = BookTrialClayDark
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    if (periodTotal > 0) {
                        RevenueBarChart(items = state.barChartData, currencyCode = state.currencyCode)
                    } else {
                        EmptyStateCard(
                            icon = Icons.Default.BarChart,
                            title = "No revenue data",
                            message = "No revenue recorded for this period."
                        )
                    }
                }
            }
        }

        item {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = BookTrialCardSurface),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, BookTrialBorder, RoundedCornerShape(16.dp))
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Default.PieChart, contentDescription = null, tint = BookTrialClay)
                        Text("Revenue by Plan", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, color = BookTrialInk)
                    }
                    Spacer(modifier = Modifier.height(14.dp))
                    if (state.pieChartData.isEmpty()) {
                        Text("No plan revenue data yet.", style = MaterialTheme.typography.bodyMedium, color = BookTrialInkMuted)
                    } else {
                        RevenueDonutChart(
                            slices = state.pieChartData,
                            totalFormatted = StudioRepository.formatCurrencyShort(state.totalRevenue, state.currencyCode)
                        )
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(12.dp)) }
    }
}
