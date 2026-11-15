package com.samyukthayoga.studio.ui.screens.memberportal

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Sell
import androidx.compose.material.icons.filled.Timeline
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.samyukthayoga.studio.ui.components.AttendanceTrendAreaChart
import com.samyukthayoga.studio.ui.components.AvatarBadge
import com.samyukthayoga.studio.ui.components.EmptyStateCard
import com.samyukthayoga.studio.ui.components.KpiCard
import com.samyukthayoga.studio.ui.components.StatusPill
import com.samyukthayoga.studio.ui.theme.InkMuted
import com.samyukthayoga.studio.ui.theme.InkPrimary
import com.samyukthayoga.studio.ui.theme.InkSecondary
import com.samyukthayoga.studio.ui.theme.SagePrimary
import com.samyukthayoga.studio.ui.theme.SageSoft
import com.samyukthayoga.studio.ui.theme.StatusActive
import com.samyukthayoga.studio.ui.theme.StatusActiveBg
import com.samyukthayoga.studio.ui.theme.StatusDanger
import com.samyukthayoga.studio.ui.theme.StatusWarning
import com.samyukthayoga.studio.ui.theme.StatusWarningBg
import com.samyukthayoga.studio.ui.theme.TerracottaPrimary
import com.samyukthayoga.studio.ui.theme.TerracottaSoft
import com.samyukthayoga.studio.ui.theme.WarmBorder
import com.samyukthayoga.studio.ui.theme.WarmSandBg
import com.samyukthayoga.studio.ui.theme.WarmSurface
import com.samyukthayoga.studio.ui.theme.WarmSurfaceSubtle
import kotlinx.coroutines.launch

@Composable
fun MemberPortalScreen(
    viewModel: MemberPortalViewModel,
    snackbarHostState: SnackbarHostState
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()
    val member = state.member

    if (member == null) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(WarmSandBg)
                .padding(20.dp)
        ) {
            EmptyStateCard(
                icon = Icons.Default.AutoAwesome,
                title = "Welcome to Samyuktha Yoga",
                message = "No active member profile is linked to your current session yet."
            )
        }
        return
    }

    LazyColumn(
        verticalArrangement = Arrangement.spacedBy(16.dp),
        modifier = Modifier
            .fillMaxSize()
            .background(WarmSandBg)
            .padding(horizontal = 16.dp, vertical = 12.dp)
    ) {
        item {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = WarmSurface),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, WarmBorder, RoundedCornerShape(18.dp))
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(16.dp)
                ) {
                    AvatarBadge(name = member.name, photoUri = member.photoUri, size = 54.dp)
                    Spacer(modifier = Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Welcome back, ${member.name}!",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = InkPrimary
                        )
                        val days = state.daysUntilExpiry
                        if (days != null) {
                            Text(
                                text = if (days > 0) "$days days left • ${member.plan}" else "Expired • ${member.plan}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = if (days <= 7) StatusDanger else InkSecondary
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            LinearProgressIndicator(
                                progress = { (days / 30f).coerceIn(0f, 1f) },
                                color = if (days <= 7) StatusDanger else StatusActive,
                                trackColor = WarmSurfaceSubtle,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(6.dp)
                                    .clip(RoundedCornerShape(999.dp))
                            )
                        } else {
                            Text(
                                text = "${member.plan} • ${member.expires}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = InkSecondary
                            )
                        }
                    }
                }
            }
        }

        item {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                    KpiCard(
                        title = "Total Sessions",
                        value = state.totalClasses.toString(),
                        icon = Icons.Default.CalendarToday,
                        iconTint = SagePrimary,
                        iconBg = SageSoft,
                        modifier = Modifier.weight(1f)
                    )
                    KpiCard(
                        title = "Active Streak",
                        value = "${state.currentStreak} Days",
                        icon = Icons.Default.LocalFireDepartment,
                        iconTint = TerracottaPrimary,
                        iconBg = TerracottaSoft,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                    KpiCard(
                        title = "Consistency Rate",
                        value = "${state.consistencyRate}%",
                        icon = Icons.Default.Timeline,
                        iconTint = StatusWarning,
                        iconBg = StatusWarningBg,
                        modifier = Modifier.weight(1f)
                    )
                    KpiCard(
                        title = "Days Remaining",
                        value = state.daysUntilExpiry?.toString() ?: "Ongoing",
                        icon = Icons.Default.AccessTime,
                        iconTint = StatusActive,
                        iconBg = StatusActiveBg,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        item {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = WarmSurface),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, WarmBorder, RoundedCornerShape(16.dp))
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("Weekly Attendance Trend", style = MaterialTheme.typography.titleMedium, color = InkPrimary)
                    Text("Daily practice distribution over the past 7 days", style = MaterialTheme.typography.bodyMedium, color = InkMuted)
                    Spacer(modifier = Modifier.height(10.dp))
                    AttendanceTrendAreaChart(points = state.weeklyTrend)
                }
            }
        }

        item {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = WarmSurface),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, WarmBorder, RoundedCornerShape(16.dp))
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Recent Check-Ins", style = MaterialTheme.typography.titleMedium, color = InkPrimary)
                    if (state.recentLogs.isEmpty()) {
                        Text("No attendance recorded yet.", style = MaterialTheme.typography.bodyMedium, color = InkMuted)
                    } else {
                        state.recentLogs.forEach { log ->
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 4.dp)
                            ) {
                                Column {
                                    Text(log.classType, style = MaterialTheme.typography.titleSmall, color = InkPrimary)
                                    Text("${log.date} • ${log.time}", style = MaterialTheme.typography.bodyMedium, color = InkMuted)
                                }
                                StatusPill("Attended", StatusActiveBg, StatusActive)
                            }
                        }
                    }
                }
            }
        }

        item {
            MilestoneTrackerSection(
                progress = state.milestoneProgress,
                currentStreak = state.currentStreak,
                attendanceRate = state.consistencyRate
            )
        }

        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Default.Sell, contentDescription = null, tint = SagePrimary)
                    Text("Sanctuary Membership Packages", style = MaterialTheme.typography.titleMedium, color = InkPrimary)
                }
                state.packages.forEach { pkg ->
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = WarmSurface),
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, WarmBorder, RoundedCornerShape(16.dp))
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Row(
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(pkg.name, style = MaterialTheme.typography.titleMedium, color = InkPrimary)
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                    if (pkg.discountedPrice.isNotBlank() && pkg.discountedPrice != pkg.price) {
                                        Text(
                                            text = "₹${pkg.price}",
                                            style = MaterialTheme.typography.bodyMedium,
                                            textDecoration = TextDecoration.LineThrough,
                                            color = InkMuted
                                        )
                                        Text(
                                            text = "₹${pkg.discountedPrice}",
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = StatusActive
                                        )
                                    } else {
                                        Text(
                                            text = "₹${pkg.price}",
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = InkPrimary
                                        )
                                    }
                                }
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                StatusPill(pkg.type, SageSoft, SagePrimary)
                                StatusPill(pkg.duration, WarmSurfaceSubtle, InkSecondary)
                            }
                            if (pkg.description.isNotBlank()) {
                                Spacer(modifier = Modifier.height(8.dp))
                                pkg.description.lines().filter { it.isNotBlank() }.forEach { line ->
                                    Text(
                                        text = "🌿 ${line.trimStart('•', '-', ' ')}",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = InkSecondary
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(12.dp))
                            Button(
                                onClick = {
                                    scope.launch {
                                        snackbarHostState.showSnackbar("Inquiry sent for ${pkg.name}. The studio concierge will connect with you!")
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = SagePrimary),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("member_inquire_package_${pkg.id}")
                            ) {
                                Icon(Icons.Default.CheckCircle, contentDescription = null)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Inquire / Renew Plan")
                            }
                        }
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(12.dp)) }
    }
}
