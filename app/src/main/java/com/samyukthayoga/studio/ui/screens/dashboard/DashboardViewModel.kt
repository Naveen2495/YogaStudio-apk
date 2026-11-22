package com.samyukthayoga.studio.ui.screens.dashboard

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.samyukthayoga.studio.data.firebase.unwrapFirestoreException
import com.samyukthayoga.studio.data.model.AttendanceEntity
import com.samyukthayoga.studio.data.model.LeadEntity
import com.samyukthayoga.studio.data.model.MemberEntity
import com.samyukthayoga.studio.data.model.PackageEntity
import com.samyukthayoga.studio.data.model.StudioSettingsEntity
import com.samyukthayoga.studio.data.repository.StudioRepository
import com.samyukthayoga.studio.ui.components.ChartBarDatum
import com.samyukthayoga.studio.ui.components.ChartPieSlice
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

enum class RevenuePeriodTab(val label: String) {
    WEEKLY("Weekly"),
    MONTHLY("Monthly"),
    QUARTERLY("Quarterly"),
    YEARLY("Yearly")
}

data class DashboardUiState(
    val todayAttendanceCount: Int = 0,
    val trialsTodayCount: Int = 0,
    val totalLeadsCount: Int = 0,
    val activeMembersCount: Int = 0,
    val totalMembersCount: Int = 0,
    val recentLogsToday: List<AttendanceEntity> = emptyList(),
    val upcomingTrials: List<LeadEntity> = emptyList(),
    val totalRevenue: Double = 0.0,
    val avgRevenuePerMonth: Double = 0.0,
    val selectedRevenueTab: RevenuePeriodTab = RevenuePeriodTab.MONTHLY,
    val barChartData: List<ChartBarDatum> = emptyList(),
    val pieChartData: List<ChartPieSlice> = emptyList(),
    val currencyCode: String = "INR",
    val errorMessage: String? = null
)

class DashboardViewModel(
    private val repository: StudioRepository,
    private val currentUserId: String
) : ViewModel() {

    private val selectedTab = MutableStateFlow(RevenuePeriodTab.MONTHLY)

    val uiState: StateFlow<DashboardUiState> = combine(
        repository.observeAttendance(currentUserId),
        repository.observeLeads(currentUserId).catch { err ->
            if (err.unwrapFirestoreException() == null && err is CancellationException) throw err
            Log.w("DashboardVM", "Leads stream error", err)
            emit(emptyList())
        },
        repository.observeMembers(currentUserId),
        repository.observePackages(currentUserId),
        repository.observeSettings(currentUserId),
        selectedTab
    ) { values ->
        @Suppress("UNCHECKED_CAST")
        val attendance = values[0] as List<AttendanceEntity>
        @Suppress("UNCHECKED_CAST")
        val leads = values[1] as List<LeadEntity>
        @Suppress("UNCHECKED_CAST")
        val members = values[2] as List<MemberEntity>
        @Suppress("UNCHECKED_CAST")
        val packages = values[3] as List<PackageEntity>
        val settings = values[4] as StudioSettingsEntity
        val tab = values[5] as RevenuePeriodTab

        val today = LocalDate.now()

        val logsToday = attendance.filter { StudioRepository.parseFlexibleDate(it.date) == today }
        val trialsToday = leads.count { StudioRepository.parseFlexibleDate(it.trialDate) == today }
        val activeMembers = members.filter {
            it.status.equals("Active", ignoreCase = true) ||
                it.status.equals("Expiring Soon", ignoreCase = true)
        }

        val upcomingTrials = leads
            .filter { lead ->
                val d = StudioRepository.parseFlexibleDate(lead.trialDate)
                d != null && !d.isBefore(today) && lead.status != "Membership Purchased"
            }
            .sortedBy { StudioRepository.parseFlexibleDate(it.trialDate) ?: LocalDate.MAX }
            .take(5)

        val pkgPriceMap = packages.associate { it.name to it.effectivePriceValue }
        val memberRevenues = members.map { m ->
            val price = pkgPriceMap[m.plan] ?: 3000.0
            val joinDate = StudioRepository.parseFlexibleDate(m.startDate) ?: today
            Triple(m.plan.ifBlank { "Standard" }, price, joinDate)
        }

        val totalRevenue = memberRevenues.sumOf { it.second }
        val distinctMonths = memberRevenues.map { "${it.third.year}-${it.third.monthValue}" }.distinct().size.coerceAtLeast(1)
        val avgPerMonth = totalRevenue / distinctMonths

        val barData = when (tab) {
            RevenuePeriodTab.WEEKLY -> {
                (6 downTo 0).map { offset ->
                    val day = today.minusDays(offset.toLong())
                    val label = day.format(DateTimeFormatter.ofPattern("EEE", Locale.ENGLISH))
                    val rev = memberRevenues.filter { it.third == day }.sumOf { it.second }
                    ChartBarDatum(label, rev)
                }
            }
            RevenuePeriodTab.MONTHLY -> {
                (5 downTo 0).map { offset ->
                    val monthDate = today.minusMonths(offset.toLong())
                    val label = monthDate.format(DateTimeFormatter.ofPattern("MMM", Locale.ENGLISH))
                    val rev = memberRevenues.filter {
                        it.third.year == monthDate.year && it.third.monthValue == monthDate.monthValue
                    }.sumOf { it.second }
                    ChartBarDatum(label, rev)
                }
            }
            RevenuePeriodTab.QUARTERLY -> {
                listOf("Q1", "Q2", "Q3", "Q4").mapIndexed { qIdx, qLabel ->
                    val rev = memberRevenues.filter {
                        it.third.year == today.year && ((it.third.monthValue - 1) / 3) == qIdx
                    }.sumOf { it.second }
                    ChartBarDatum(qLabel, rev)
                }
            }
            RevenuePeriodTab.YEARLY -> {
                (2 downTo 0).map { offset ->
                    val year = today.year - offset
                    val rev = memberRevenues.filter { it.third.year == year }.sumOf { it.second }
                    ChartBarDatum(year.toString(), rev)
                }
            }
        }

        val byPlan = memberRevenues.groupBy { it.first }
            .mapValues { (_, list) -> list.sumOf { it.second } }
            .entries
            .sortedByDescending { it.value }
        val pieSlices = if (totalRevenue > 0) {
            byPlan.map { (planName, amount) ->
                ChartPieSlice(
                    label = planName,
                    value = amount,
                    percentage = ((amount / totalRevenue) * 100.0).toInt().coerceAtLeast(1)
                )
            }
        } else {
            emptyList()
        }

        DashboardUiState(
            todayAttendanceCount = logsToday.size,
            trialsTodayCount = trialsToday,
            totalLeadsCount = leads.size,
            activeMembersCount = activeMembers.size,
            totalMembersCount = members.size,
            recentLogsToday = logsToday.take(5),
            upcomingTrials = upcomingTrials,
            totalRevenue = totalRevenue,
            avgRevenuePerMonth = avgPerMonth,
            selectedRevenueTab = tab,
            barChartData = barData,
            pieChartData = pieSlices,
            currencyCode = settings.currency
        )
    }.catch { error ->
        val firestoreError = error.unwrapFirestoreException()
        if (firestoreError == null && error is CancellationException) throw error
        val rootError = firestoreError ?: error
        Log.w("DashboardVM", "Error observing dashboard streams", rootError)
        emit(DashboardUiState(errorMessage = rootError.message ?: "Failed to load studio dashboard"))
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), DashboardUiState())

    fun selectTab(tab: RevenuePeriodTab) {
        selectedTab.value = tab
    }
}
