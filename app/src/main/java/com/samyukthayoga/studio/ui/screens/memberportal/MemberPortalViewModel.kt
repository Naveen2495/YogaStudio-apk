package com.samyukthayoga.studio.ui.screens.memberportal

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.samyukthayoga.studio.data.firebase.unwrapFirestoreException
import com.samyukthayoga.studio.data.model.AttendanceEntity
import com.samyukthayoga.studio.data.model.MemberEntity
import com.samyukthayoga.studio.data.model.MilestoneJourneyNode
import com.samyukthayoga.studio.data.model.MilestoneProgress
import com.samyukthayoga.studio.data.model.MilestoneSystem
import com.samyukthayoga.studio.data.model.YogicIntensityMetrics
import com.samyukthayoga.studio.data.repository.StudioRepository
import com.samyukthayoga.studio.ui.components.TrendPoint
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale

enum class PortalAttendancePeriod(val label: String) {
    WEEKLY("Weekly"),
    MONTHLY("Monthly"),
    QUARTERLY("Quarterly")
}

data class PeriodAttendanceStats(
    val period: PortalAttendancePeriod = PortalAttendancePeriod.WEEKLY,
    val periodSubtitle: String = "Last 7 days • Daily rhythm",
    val points: List<TrendPoint> = emptyList(),
    val attendedSessions: Int = 0,
    val targetSessions: Int = 5,
    val missedSessions: Int = 0,
    val attendancePercent: Int = 0,
    val periodStreakDays: Int = 0,
    val longestStreakDays: Int = 0
)

data class MemberPortalUiState(
    val isLoading: Boolean = true,
    val member: MemberEntity? = null,
    val membershipStatusLabel: String = "Active",
    val daysUntilExpiry: Int? = null,
    val totalClasses: Int = 0,
    val currentStreak: Int = 0,
    val longestStreak: Int = 0,
    val consistencyRate: Int = 0,
    val selectedPeriod: PortalAttendancePeriod = PortalAttendancePeriod.WEEKLY,
    val periodStats: PeriodAttendanceStats = PeriodAttendanceStats(),
    val intensityMetrics: YogicIntensityMetrics = MilestoneSystem.evaluateIntensity(0, 0, 0, 0, 0, 0),
    val milestoneProgress: MilestoneProgress = MilestoneSystem.evaluate(0, 0),
    val milestoneJourney: List<MilestoneJourneyNode> = MilestoneSystem.evaluateJourney(emptyList(), StudioRepository::formatDisplayDate),
    val attendedDatesSet: Set<LocalDate> = emptySet(),
    val recentLogs: List<AttendanceEntity> = emptyList(),
    val errorMessage: String? = null
)

class MemberPortalViewModel(
    private val repository: StudioRepository,
    private val currentUserId: String
) : ViewModel() {

    private val selectedPeriod = MutableStateFlow(PortalAttendancePeriod.WEEKLY)
    private val targetMemberId = MutableStateFlow<String?>(null)

    val uiState: StateFlow<MemberPortalUiState> = combine(
        repository.observeMembers(currentUserId),
        repository.observeAttendance(currentUserId),
        selectedPeriod,
        targetMemberId
    ) { members, attendance, period, preferredMemberId ->
        val signedInEmail = runCatching {
            com.samyukthayoga.studio.data.auth.AuthSessionManager.currentStaffUser()?.email.orEmpty()
        }
            .getOrDefault("")
            .trim()
            .lowercase(Locale.ROOT)
        val emailLocalNormalized = signedInEmail.substringBefore("@").replace(Regex("[._+-]"), " ").trim()
        val matchedMember = preferredMemberId?.takeIf { it.isNotBlank() }?.let { id ->
            members.firstOrNull { it.id == id }
        } ?: members.firstOrNull { m ->
            val memberNameNorm = m.name.trim().lowercase(Locale.ROOT)
            emailLocalNormalized.isNotBlank() && (
                memberNameNorm == emailLocalNormalized ||
                    memberNameNorm.replace(" ", "") == emailLocalNormalized.replace(" ", "")
                )
        } ?: members.firstOrNull()
            ?: return@combine MemberPortalUiState(isLoading = false, selectedPeriod = period)

        val memberLogs = attendance
            .filter { it.name.trim().equals(matchedMember.name.trim(), ignoreCase = true) }
            .sortedWith(
                compareByDescending<AttendanceEntity> { StudioRepository.parseFlexibleDate(it.date) ?: LocalDate.MIN }
                    .thenByDescending { it.id }
            )

        val parsedLogDatesAsc = memberLogs
            .mapNotNull { StudioRepository.parseFlexibleDate(it.date) }
            .sorted()

        val uniqueDatesAsc = parsedLogDatesAsc.distinct()
        val uniqueDatesSet = uniqueDatesAsc.toSet()

        val today = LocalDate.now()
        val currentStreak = computeActiveStreak(uniqueDatesSet, today)
        val longestStreak = computeLongestStreak(uniqueDatesAsc)

        val last30Count = parsedLogDatesAsc.count { !it.isBefore(today.minusDays(29)) && !it.isAfter(today) }
        val last28Count = parsedLogDatesAsc.count { !it.isBefore(today.minusDays(27)) && !it.isAfter(today) }
        val last7Count = parsedLogDatesAsc.count { !it.isBefore(today.minusDays(6)) && !it.isAfter(today) }

        val periodStats = buildPeriodStats(
            period = period,
            today = today,
            parsedDatesAsc = parsedLogDatesAsc,
            overallLongestStreak = longestStreak
        )

        val daysRemaining = StudioRepository.daysUntilExpiry(matchedMember.expires)
        val computedStatus = when {
            matchedMember.status.equals("Paused", ignoreCase = true) -> "Paused"
            matchedMember.status.equals("Inactive", ignoreCase = true) -> "Inactive"
            matchedMember.status.equals("Expired", ignoreCase = true) -> "Expired"
            daysRemaining != null && daysRemaining < 0 -> "Expired"
            daysRemaining != null && daysRemaining <= 7 -> "Expiring Soon"
            else -> "Active"
        }

        val intensityMetrics = MilestoneSystem.evaluateIntensity(
            totalClasses = memberLogs.size,
            last30DaysCount = last30Count,
            last7DaysCount = last7Count,
            last28DaysCount = last28Count,
            activeStreakDays = currentStreak,
            longestStreakDays = longestStreak
        )

        MemberPortalUiState(
            isLoading = false,
            member = matchedMember,
            membershipStatusLabel = computedStatus,
            daysUntilExpiry = daysRemaining,
            totalClasses = memberLogs.size,
            currentStreak = currentStreak,
            longestStreak = longestStreak,
            consistencyRate = intensityMetrics.consistencyPercent,
            selectedPeriod = period,
            periodStats = periodStats,
            intensityMetrics = intensityMetrics,
            milestoneProgress = MilestoneSystem.evaluate(memberLogs.size, currentStreak),
            milestoneJourney = MilestoneSystem.evaluateJourney(parsedLogDatesAsc, StudioRepository::formatDisplayDate),
            attendedDatesSet = uniqueDatesSet,
            recentLogs = memberLogs.take(8)
        )
    }.catch { error ->
        val firestoreError = error.unwrapFirestoreException()
        if (firestoreError == null && error is CancellationException) throw error
        val rootError = firestoreError ?: error
        Log.w("MemberPortalVM", "Error observing member portal", rootError)
        emit(
            MemberPortalUiState(
                isLoading = false,
                errorMessage = rootError.message ?: "Failed to load member portal"
            )
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), MemberPortalUiState(isLoading = true))

    fun selectPeriod(period: PortalAttendancePeriod) {
        selectedPeriod.value = period
    }

    fun setTargetMemberId(memberId: String?) {
        val cleaned = memberId?.takeIf { it.isNotBlank() }
        if (targetMemberId.value != cleaned) {
            targetMemberId.value = cleaned
        }
    }

    companion object {
        internal fun computeActiveStreak(uniqueDates: Set<LocalDate>, today: LocalDate): Int {
            if (uniqueDates.isEmpty()) return 0
            var streak = 0
            var cursor = if (today in uniqueDates) today else today.minusDays(1)
            while (cursor in uniqueDates) {
                streak++
                cursor = cursor.minusDays(1)
            }
            return streak
        }

        internal fun computeLongestStreak(sortedUniqueDatesAsc: List<LocalDate>): Int {
            if (sortedUniqueDatesAsc.isEmpty()) return 0
            var best = 1
            var run = 1
            for (i in 1 until sortedUniqueDatesAsc.size) {
                if (sortedUniqueDatesAsc[i] == sortedUniqueDatesAsc[i - 1].plusDays(1)) {
                    run++
                    if (run > best) best = run
                } else {
                    run = 1
                }
            }
            return best
        }

        internal fun buildPeriodStats(
            period: PortalAttendancePeriod,
            today: LocalDate,
            parsedDatesAsc: List<LocalDate>,
            overallLongestStreak: Int
        ): PeriodAttendanceStats {
            return when (period) {
                PortalAttendancePeriod.WEEKLY -> {
                    val start = today.minusDays(6)
                    val fmt = DateTimeFormatter.ofPattern("EEE", Locale.ENGLISH)
                    val points = (6 downTo 0).map { offset ->
                        val d = today.minusDays(offset.toLong())
                        TrendPoint(d.format(fmt), parsedDatesAsc.count { it == d })
                    }
                    val windowDates = parsedDatesAsc.filter { !it.isBefore(start) && !it.isAfter(today) }
                    val attended = windowDates.size
                    val target = 5
                    val missed = (target - attended).coerceAtLeast(0)
                    val pct = ((attended.toFloat() / target) * 100f).toInt().coerceIn(0, 100)
                    val periodStreak = computeLongestStreak(windowDates.distinct().sorted())
                    PeriodAttendanceStats(
                        period = period,
                        periodSubtitle = "Last 7 days • Daily rhythm (5 sessions/wk goal)",
                        points = points,
                        attendedSessions = attended,
                        targetSessions = target,
                        missedSessions = missed,
                        attendancePercent = pct,
                        periodStreakDays = periodStreak,
                        longestStreakDays = overallLongestStreak
                    )
                }

                PortalAttendancePeriod.MONTHLY -> {
                    val start = today.minusDays(27)
                    val points = (3 downTo 0).map { weekBack ->
                        val wEnd = today.minusDays(weekBack * 7L)
                        val wStart = wEnd.minusDays(6)
                        val count = parsedDatesAsc.count { !it.isBefore(wStart) && !it.isAfter(wEnd) }
                        TrendPoint("Wk ${4 - weekBack}", count)
                    }
                    val windowDates = parsedDatesAsc.filter { !it.isBefore(start) && !it.isAfter(today) }
                    val attended = windowDates.size
                    val target = 20
                    val missed = (target - attended).coerceAtLeast(0)
                    val pct = ((attended.toFloat() / target) * 100f).toInt().coerceIn(0, 100)
                    val periodStreak = computeLongestStreak(windowDates.distinct().sorted())
                    PeriodAttendanceStats(
                        period = period,
                        periodSubtitle = "Last 4 weeks • Weekly consistency (20 sessions goal)",
                        points = points,
                        attendedSessions = attended,
                        targetSessions = target,
                        missedSessions = missed,
                        attendancePercent = pct,
                        periodStreakDays = periodStreak,
                        longestStreakDays = overallLongestStreak
                    )
                }

                PortalAttendancePeriod.QUARTERLY -> {
                    val currentYm = YearMonth.from(today)
                    val startYm = currentYm.minusMonths(2)
                    val start = startYm.atDay(1)
                    val monthFmt = DateTimeFormatter.ofPattern("MMM", Locale.ENGLISH)
                    val points = (2 downTo 0).map { mBack ->
                        val ym = currentYm.minusMonths(mBack.toLong())
                        val count = parsedDatesAsc.count { YearMonth.from(it) == ym }
                        TrendPoint(ym.format(monthFmt), count)
                    }
                    val windowDates = parsedDatesAsc.filter { !it.isBefore(start) && !it.isAfter(today) }
                    val attended = windowDates.size
                    val target = 60
                    val missed = (target - attended).coerceAtLeast(0)
                    val pct = ((attended.toFloat() / target) * 100f).toInt().coerceIn(0, 100)
                    val periodStreak = computeLongestStreak(windowDates.distinct().sorted())
                    PeriodAttendanceStats(
                        period = period,
                        periodSubtitle = "3-month horizon • Monthly trajectory (60 sessions goal)",
                        points = points,
                        attendedSessions = attended,
                        targetSessions = target,
                        missedSessions = missed,
                        attendancePercent = pct,
                        periodStreakDays = periodStreak,
                        longestStreakDays = overallLongestStreak
                    )
                }
            }
        }
    }
}
