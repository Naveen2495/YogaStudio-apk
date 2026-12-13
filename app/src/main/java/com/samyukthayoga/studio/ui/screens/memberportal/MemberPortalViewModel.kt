package com.samyukthayoga.studio.ui.screens.memberportal

import android.util.Log
import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.samyukthayoga.studio.data.auth.AuthSessionManager
import com.samyukthayoga.studio.data.firebase.unwrapFirestoreException
import com.samyukthayoga.studio.data.model.AttendanceEntity
import com.samyukthayoga.studio.data.model.AttendanceStatus
import com.samyukthayoga.studio.data.model.BranchEntity
import com.samyukthayoga.studio.data.model.EvaluatedRewardItem
import com.samyukthayoga.studio.data.model.MemberEntity
import com.samyukthayoga.studio.data.model.MemberPaymentEntity
import com.samyukthayoga.studio.data.model.MilestoneJourneyNode
import com.samyukthayoga.studio.data.model.MilestoneProgress
import com.samyukthayoga.studio.data.model.MilestoneSystem
import com.samyukthayoga.studio.data.model.PackageEntity
import com.samyukthayoga.studio.data.model.ResolvedMembershipPackageSummary
import com.samyukthayoga.studio.data.model.RewardCadence
import com.samyukthayoga.studio.data.model.RewardSystem
import com.samyukthayoga.studio.data.model.StudioSettingsEntity
import com.samyukthayoga.studio.data.model.YogicIntensityMetrics
import com.samyukthayoga.studio.data.repository.StudioRepository
import com.samyukthayoga.studio.data.util.MemberPhotoUtils
import com.samyukthayoga.studio.ui.components.TrendPoint
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale

enum class PortalAttendancePeriod(val label: String) {
    WEEKLY("Weekly"),
    MONTHLY("Monthly"),
    QUARTERLY("Quarterly")
}

@Immutable
data class PeriodAttendanceStats(
    val period: PortalAttendancePeriod = PortalAttendancePeriod.WEEKLY,
    val periodSubtitle: String = "Last 7 days • Daily rhythm",
    val points: List<TrendPoint> = emptyList(),
    val attendedSessions: Int = 0,
    val targetSessions: Int = 5,
    val missedSessions: Int = 0,
    val attendancePercent: Int = 0,
    val periodStreakDays: Int = 0,
    val longestStreakDays: Int = 0,
    val windowOffset: Int = 0,
    val maxWindowOffset: Int = 11,
    val windowRangeTitle: String = "This Week",
    val windowDateRange: String = "",
    val canSlideOlder: Boolean = true,
    val canSlideNewer: Boolean = false
)

private data class AttendanceActionState(
    val isUpdating: Boolean = false,
    val message: String? = null
)

private data class PortalRepoInputs(
    val member: MemberEntity?,
    val payments: List<MemberPaymentEntity>,
    val packages: List<PackageEntity>,
    val branches: List<BranchEntity>
)

@Immutable
data class MemberPortalUiState(
    val isLoading: Boolean = true,
    val member: MemberEntity? = null,
    val branches: List<BranchEntity> = emptyList(),
    val branchDisplay: String = "",
    val packageSummary: ResolvedMembershipPackageSummary = ResolvedMembershipPackageSummary(),
    val studioSettings: StudioSettingsEntity = StudioSettingsEntity(),
    val membershipStatusLabel: String = "Active",
    val daysUntilExpiry: Int? = null,
    val totalClasses: Int = 0,
    val presentCount: Int = 0,
    val postponedCount: Int = 0,
    val cancelledCount: Int = 0,
    val currentStreak: Int = 0,
    val longestStreak: Int = 0,
    val consistencyRate: Int = 0,
    val selectedPeriod: PortalAttendancePeriod = PortalAttendancePeriod.WEEKLY,
    val periodStats: PeriodAttendanceStats = PeriodAttendanceStats(),
    val intensityMetrics: YogicIntensityMetrics = MilestoneSystem.evaluateIntensity(0, 0, 0, 0, 0, 0),
    val milestoneProgress: MilestoneProgress = MilestoneSystem.evaluate(0, 0),
    val milestoneJourney: List<MilestoneJourneyNode> = MilestoneSystem.evaluateJourney(emptyList(), StudioRepository::formatDisplayDate),
    val attendedDatesSet: Set<LocalDate> = emptySet(),
    val presentDatesAsc: List<LocalDate> = emptyList(),
    val dateStatusMap: Map<LocalDate, AttendanceStatus> = emptyMap(),
    val dateLogsMap: Map<LocalDate, List<AttendanceEntity>> = emptyMap(),
    val recentLogs: List<AttendanceEntity> = emptyList(),
    val evaluatedRewards: List<EvaluatedRewardItem> = RewardSystem.evaluateRewards(
        specs = RewardSystem.DEFAULT_REWARDS,
        presentDates = emptyList(),
        claimedDatesById = emptyMap()
    ),
    val rewardCountsByCadence: Map<RewardCadence, Int> = RewardCadence.entries.associateWith { 0 },
    val isUpdatingAttendance: Boolean = false,
    val attendanceActionMessage: String? = null,
    val errorMessage: String? = null
)

class MemberPortalViewModel(
    private val repository: StudioRepository,
    private val currentUserId: String
) : ViewModel() {

    private val selectedPeriod = MutableStateFlow(PortalAttendancePeriod.WEEKLY)
    private val targetMemberId = MutableStateFlow<String?>(null)
    private val actionState = MutableStateFlow(AttendanceActionState())

    private val weeklyOffset = MutableStateFlow(0)
    private val monthlyOffset = MutableStateFlow(0)
    private val quarterlyOffset = MutableStateFlow(0)

    private val periodWindowFlow = combine(
        selectedPeriod,
        weeklyOffset,
        monthlyOffset,
        quarterlyOffset
    ) { period, w, m, q ->
        val offset = when (period) {
            PortalAttendancePeriod.WEEKLY -> w
            PortalAttendancePeriod.MONTHLY -> m
            PortalAttendancePeriod.QUARTERLY -> q
        }
        period to offset
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    private val targetMemberFlow = targetMemberId.flatMapLatest { preferredMemberId ->
        val cleanId = preferredMemberId?.trim().orEmpty()
        if (cleanId.isBlank()) {
            flowOf(null)
        } else {
            repository.observeMemberById(memberId = cleanId, workspaceId = currentUserId)
        }
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    private val targetMemberPaymentsFlow = targetMemberId.flatMapLatest { preferredMemberId ->
        val cleanId = preferredMemberId?.trim().orEmpty()
        if (cleanId.isBlank()) {
            flowOf(emptyList())
        } else {
            repository.observeMemberPaymentsForMember(memberId = cleanId, workspaceId = currentUserId)
        }
    }

    private val memberAndPackageInputsFlow = combine(
        targetMemberFlow,
        targetMemberPaymentsFlow,
        repository.observePackages(currentUserId),
        repository.observeBranches(currentUserId)
    ) { observedMember, memberPayments, packages, branches ->
        PortalRepoInputs(observedMember, memberPayments, packages, branches)
    }

    private val portalDataFlow = combine(
        memberAndPackageInputsFlow,
        repository.observeAttendance(currentUserId),
        repository.observeSettings(currentUserId),
        periodWindowFlow,
        targetMemberId
    ) { (observedMember, memberPayments, packages, branches), attendance, studioSettings, periodWindow, preferredMemberId ->
        val (period, windowOffset) = periodWindow
        val cleanMemberId = preferredMemberId?.takeIf { it.isNotBlank() }
            ?: return@combine MemberPortalUiState(
                isLoading = true,
                studioSettings = studioSettings,
                selectedPeriod = period
            )

        val matchedMemberBase = observedMember?.takeIf { it.id == cleanMemberId }
            ?: return@combine MemberPortalUiState(
                isLoading = false,
                studioSettings = studioSettings,
                selectedPeriod = period
            )

        val normalizedMemberName = AuthSessionManager.normalizeMemberName(matchedMemberBase.name)
        val parsedDatePairs = attendance
            .asSequence()
            .filter { AuthSessionManager.normalizeMemberName(it.name) == normalizedMemberName }
            .map { log -> log to StudioRepository.parseFlexibleDate(log.date) }
            .sortedWith(
                compareByDescending<Pair<AttendanceEntity, LocalDate?>> { it.second ?: LocalDate.MIN }
                    .thenByDescending { it.first.id }
            )
            .toList()

        val memberLogs = parsedDatePairs.map { it.first }
        val matchedMember = if (MemberPhotoUtils.isSyncableCrossDevicePhoto(matchedMemberBase.photoUri)) {
            matchedMemberBase
        } else {
            val fallbackAttendancePhoto = memberLogs
                .firstOrNull { MemberPhotoUtils.isSyncableCrossDevicePhoto(it.photoUri) }
                ?.photoUri
            if (!fallbackAttendancePhoto.isNullOrBlank()) {
                matchedMemberBase.copy(photoUri = fallbackAttendancePhoto)
            } else {
                matchedMemberBase
            }
        }

        val presentLogs = ArrayList<Pair<AttendanceEntity, LocalDate?>>(parsedDatePairs.size)
        var postponedCount = 0
        var cancelledCount = 0
        for (pair in parsedDatePairs) {
            when (pair.first.parsedStatus) {
                AttendanceStatus.PRESENT -> presentLogs.add(pair)
                AttendanceStatus.POSTPONED -> postponedCount++
                AttendanceStatus.CANCELLED -> cancelledCount++
            }
        }

        val statusPriority = mapOf(
            AttendanceStatus.PRESENT to 3,
            AttendanceStatus.POSTPONED to 2,
            AttendanceStatus.CANCELLED to 1
        )
        val dateStatusMap = HashMap<LocalDate, AttendanceStatus>(parsedDatePairs.size)
        val dateLogsMap = HashMap<LocalDate, MutableList<AttendanceEntity>>(parsedDatePairs.size)
        for ((log, parsedDate) in parsedDatePairs) {
            val d = parsedDate ?: continue
            val st = log.parsedStatus
            val existing = dateStatusMap[d]
            if (existing == null || (statusPriority[st] ?: 0) > (statusPriority[existing] ?: 0)) {
                dateStatusMap[d] = st
            }
            dateLogsMap.getOrPut(d) { ArrayList(2) }.add(log)
        }

        val parsedPresentDatesAsc = presentLogs
            .mapNotNull { it.second }
            .sorted()

        val uniquePresentDatesAsc = parsedPresentDatesAsc.distinct()
        val uniquePresentDatesSet = uniquePresentDatesAsc.toSet()

        val today = LocalDate.now()
        val currentStreak = computeActiveStreak(uniquePresentDatesSet, today)
        val longestStreak = computeLongestStreak(uniquePresentDatesAsc)

        val cut30 = today.minusDays(29)
        val cut28 = today.minusDays(27)
        val cut7 = today.minusDays(6)
        var last30Count = 0
        var last28Count = 0
        var last7Count = 0
        for (d in parsedPresentDatesAsc) {
            if (!d.isAfter(today)) {
                if (!d.isBefore(cut30)) last30Count++
                if (!d.isBefore(cut28)) last28Count++
                if (!d.isBefore(cut7)) last7Count++
            }
        }

        val periodStats = buildPeriodStats(
            period = period,
            windowOffset = windowOffset,
            today = today,
            parsedDatesAsc = parsedPresentDatesAsc,
            overallLongestStreak = longestStreak
        )

        val packageSummary = StudioRepository.resolveMembershipPackageSummary(
            member = matchedMember,
            studioPayments = memberPayments,
            packages = packages,
            currencyCode = studioSettings.currency
        )

        val effectiveExpiryStr = packageSummary.rawEndDateForExpiry.ifBlank { matchedMember.expires }
        val daysRemaining = StudioRepository.daysUntilExpiry(effectiveExpiryStr)
        val computedStatus = when {
            matchedMember.status.equals("Paused", ignoreCase = true) -> "Paused"
            matchedMember.status.equals("Inactive", ignoreCase = true) -> "Inactive"
            matchedMember.status.equals("Expired", ignoreCase = true) -> "Expired"
            daysRemaining != null && daysRemaining < 0 -> "Expired"
            daysRemaining != null && daysRemaining <= 7 -> "Expiring Soon"
            else -> "Active"
        }

        val intensityMetrics = MilestoneSystem.evaluateIntensity(
            totalClasses = presentLogs.size,
            last30DaysCount = last30Count,
            last7DaysCount = last7Count,
            last28DaysCount = last28Count,
            activeStreakDays = currentStreak,
            longestStreakDays = longestStreak
        )

        val rewardCountsByCadence = RewardCadence.entries.associateWith { cadence ->
            RewardSystem.countSessionsForCadence(parsedPresentDatesAsc, cadence, today)
        }
        val evaluatedRewards = RewardSystem.evaluateRewards(
            specs = RewardSystem.DEFAULT_REWARDS,
            presentDates = parsedPresentDatesAsc,
            claimedDatesById = emptyMap(),
            referenceDate = today
        )

        val branchDisplay = StudioRepository.resolveBranchDisplayName(matchedMember, branches)

        MemberPortalUiState(
            isLoading = false,
            member = matchedMember,
            branches = branches,
            branchDisplay = branchDisplay,
            packageSummary = packageSummary,
            studioSettings = studioSettings,
            membershipStatusLabel = computedStatus,
            daysUntilExpiry = daysRemaining,
            totalClasses = presentLogs.size,
            presentCount = presentLogs.size,
            postponedCount = postponedCount,
            cancelledCount = cancelledCount,
            currentStreak = currentStreak,
            longestStreak = longestStreak,
            consistencyRate = intensityMetrics.consistencyPercent,
            selectedPeriod = period,
            periodStats = periodStats,
            intensityMetrics = intensityMetrics,
            milestoneProgress = MilestoneSystem.evaluate(presentLogs.size, currentStreak),
            milestoneJourney = MilestoneSystem.evaluateJourney(parsedPresentDatesAsc, StudioRepository::formatDisplayDate),
            attendedDatesSet = uniquePresentDatesSet,
            presentDatesAsc = parsedPresentDatesAsc,
            dateStatusMap = dateStatusMap,
            dateLogsMap = dateLogsMap,
            recentLogs = memberLogs,
            evaluatedRewards = evaluatedRewards,
            rewardCountsByCadence = rewardCountsByCadence
        )
    }
        .flowOn(Dispatchers.Default)
        .catch { error ->
            val firestoreError = error.unwrapFirestoreException()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            Log.w("MemberPortalVM", "Error observing member portal", rootError)
            emit(
                MemberPortalUiState(
                    isLoading = false,
                    errorMessage = rootError.message ?: "Failed to load client sanctuary"
                )
            )
        }

    val uiState: StateFlow<MemberPortalUiState> = combine(
        portalDataFlow,
        actionState
    ) { state, action ->
        state.copy(
            isUpdatingAttendance = action.isUpdating,
            attendanceActionMessage = action.message
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), MemberPortalUiState(isLoading = true))

    fun selectPeriod(period: PortalAttendancePeriod) {
        selectedPeriod.value = period
    }

    fun slidePreviousPeriod() {
        when (selectedPeriod.value) {
            PortalAttendancePeriod.WEEKLY -> weeklyOffset.value = (weeklyOffset.value + 1).coerceAtMost(11)
            PortalAttendancePeriod.MONTHLY -> monthlyOffset.value = (monthlyOffset.value + 1).coerceAtMost(11)
            PortalAttendancePeriod.QUARTERLY -> quarterlyOffset.value = (quarterlyOffset.value + 1).coerceAtMost(7)
        }
    }

    fun slideNextPeriod() {
        when (selectedPeriod.value) {
            PortalAttendancePeriod.WEEKLY -> weeklyOffset.value = (weeklyOffset.value - 1).coerceAtLeast(0)
            PortalAttendancePeriod.MONTHLY -> monthlyOffset.value = (monthlyOffset.value - 1).coerceAtLeast(0)
            PortalAttendancePeriod.QUARTERLY -> quarterlyOffset.value = (quarterlyOffset.value - 1).coerceAtLeast(0)
        }
    }

    fun resetToCurrentPeriod() {
        when (selectedPeriod.value) {
            PortalAttendancePeriod.WEEKLY -> weeklyOffset.value = 0
            PortalAttendancePeriod.MONTHLY -> monthlyOffset.value = 0
            PortalAttendancePeriod.QUARTERLY -> quarterlyOffset.value = 0
        }
    }

    fun setPeriodOffset(offset: Int) {
        val safe = offset.coerceAtLeast(0)
        when (selectedPeriod.value) {
            PortalAttendancePeriod.WEEKLY -> weeklyOffset.value = safe.coerceAtMost(11)
            PortalAttendancePeriod.MONTHLY -> monthlyOffset.value = safe.coerceAtMost(11)
            PortalAttendancePeriod.QUARTERLY -> quarterlyOffset.value = safe.coerceAtMost(7)
        }
    }

    fun setTargetMemberId(memberId: String?) {
        val cleaned = memberId?.takeIf { it.isNotBlank() }
        if (targetMemberId.value != cleaned) {
            targetMemberId.value = cleaned
        }
    }

    fun updateParticipantAttendanceStatus(log: AttendanceEntity, newStatus: AttendanceStatus) {
        if (actionState.value.isUpdating) return
        viewModelScope.launch {
            actionState.value = AttendanceActionState(isUpdating = true)
            val result = repository.updateAttendanceStatus(
                attendanceId = log.id,
                newStatus = newStatus,
                workspaceId = currentUserId
            )
            actionState.value = result.fold(
                onSuccess = {
                    val displayDate = StudioRepository.formatDisplayDate(log.date).ifBlank { log.date }
                    AttendanceActionState(
                        isUpdating = false,
                        message = "Updated $displayDate to ${newStatus.label}"
                    )
                },
                onFailure = { err ->
                    AttendanceActionState(
                        isUpdating = false,
                        message = err.message ?: "Could not update attendance status"
                    )
                }
            )
        }
    }

    fun markParticipantDateStatus(date: LocalDate, newStatus: AttendanceStatus) {
        val member = uiState.value.member ?: return
        if (actionState.value.isUpdating) return
        viewModelScope.launch {
            actionState.value = AttendanceActionState(isUpdating = true)
            val existingForDate = uiState.value.dateLogsMap[date].orEmpty()
            val result = if (existingForDate.isNotEmpty()) {
                repository.updateAttendanceStatus(
                    attendanceId = existingForDate.first().id,
                    newStatus = newStatus,
                    workspaceId = currentUserId
                )
            } else {
                repository.recordParticipantAttendanceStatus(
                    member = member,
                    date = date,
                    status = newStatus,
                    workspaceId = currentUserId
                )
            }
            actionState.value = result.fold(
                onSuccess = {
                    AttendanceActionState(
                        isUpdating = false,
                        message = "${member.name} marked ${newStatus.label} for ${StudioRepository.formatDisplayDate(date)}"
                    )
                },
                onFailure = { err ->
                    AttendanceActionState(
                        isUpdating = false,
                        message = err.message ?: "Could not save attendance status"
                    )
                }
            )
        }
    }

    fun clearActionMessage() {
        if (actionState.value.message != null) {
            actionState.value = actionState.value.copy(message = null)
        }
    }

    companion object {
        private val WEEKLY_DAY_FMT: DateTimeFormatter = DateTimeFormatter.ofPattern("EEE", Locale.ENGLISH)
        private val QUARTERLY_MONTH_FMT: DateTimeFormatter = DateTimeFormatter.ofPattern("MMM", Locale.ENGLISH)

        internal fun resolveDateStatuses(logs: List<AttendanceEntity>): Map<LocalDate, AttendanceStatus> {
            val priority = mapOf(
                AttendanceStatus.PRESENT to 3,
                AttendanceStatus.POSTPONED to 2,
                AttendanceStatus.CANCELLED to 1
            )
            val result = mutableMapOf<LocalDate, AttendanceStatus>()
            logs.forEach { log ->
                val date = StudioRepository.parseFlexibleDate(log.date) ?: return@forEach
                val parsed = log.parsedStatus
                val existing = result[date]
                if (existing == null || (priority[parsed] ?: 0) > (priority[existing] ?: 0)) {
                    result[date] = parsed
                }
            }
            return result
        }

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
            windowOffset: Int = 0,
            today: LocalDate,
            parsedDatesAsc: List<LocalDate>,
            overallLongestStreak: Int
        ): PeriodAttendanceStats {
            return when (period) {
                PortalAttendancePeriod.WEEKLY -> {
                    val maxOffset = 11
                    val safeOffset = windowOffset.coerceIn(0, maxOffset)
                    val end = today.minusDays(safeOffset * 7L)
                    val start = end.minusDays(6)
                    val points = (6 downTo 0).map { dayOffset ->
                        val d = end.minusDays(dayOffset.toLong())
                        TrendPoint(d.format(WEEKLY_DAY_FMT), parsedDatesAsc.count { it == d })
                    }
                    val windowDates = parsedDatesAsc.filter { !it.isBefore(start) && !it.isAfter(end) }
                    val attended = windowDates.size
                    val target = 5
                    val missed = (target - attended).coerceAtLeast(0)
                    val pct = ((attended.toFloat() / target) * 100f).toInt().coerceIn(0, 100)
                    val periodStreak = computeLongestStreak(windowDates.distinct().sorted())
                    val startFmt = start.format(DateTimeFormatter.ofPattern("dd MMM", Locale.ENGLISH))
                    val endFmt = end.format(DateTimeFormatter.ofPattern("dd MMM", Locale.ENGLISH))
                    val yearFmt = end.format(DateTimeFormatter.ofPattern("yyyy", Locale.ENGLISH))
                    val rangeLabel = "$startFmt – $endFmt $yearFmt"
                    val title = when (safeOffset) {
                        0 -> "This Week"
                        1 -> "Last Week"
                        else -> "$safeOffset Weeks Ago"
                    }
                    PeriodAttendanceStats(
                        period = period,
                        periodSubtitle = "$title • $rangeLabel (5 sessions/wk goal)",
                        points = points,
                        attendedSessions = attended,
                        targetSessions = target,
                        missedSessions = missed,
                        attendancePercent = pct,
                        periodStreakDays = periodStreak,
                        longestStreakDays = overallLongestStreak,
                        windowOffset = safeOffset,
                        maxWindowOffset = maxOffset,
                        windowRangeTitle = title,
                        windowDateRange = rangeLabel,
                        canSlideOlder = safeOffset < maxOffset,
                        canSlideNewer = safeOffset > 0
                    )
                }

                PortalAttendancePeriod.MONTHLY -> {
                    val maxOffset = 11
                    val safeOffset = windowOffset.coerceIn(0, maxOffset)
                    val targetYm = YearMonth.from(today).minusMonths(safeOffset.toLong())
                    val monthStart = targetYm.atDay(1)
                    val monthEnd = if (safeOffset == 0) today.coerceAtMost(targetYm.atEndOfMonth()) else targetYm.atEndOfMonth()
                    val points = (1..4).map { wk ->
                        val (wStart, wEnd) = when (wk) {
                            1 -> monthStart to targetYm.atDay(7.coerceAtMost(targetYm.lengthOfMonth()))
                            2 -> targetYm.atDay(8.coerceAtMost(targetYm.lengthOfMonth())) to targetYm.atDay(14.coerceAtMost(targetYm.lengthOfMonth()))
                            3 -> targetYm.atDay(15.coerceAtMost(targetYm.lengthOfMonth())) to targetYm.atDay(21.coerceAtMost(targetYm.lengthOfMonth()))
                            else -> targetYm.atDay(22.coerceAtMost(targetYm.lengthOfMonth())) to targetYm.atEndOfMonth()
                        }
                        val count = parsedDatesAsc.count { !it.isBefore(wStart) && !it.isAfter(wEnd) }
                        TrendPoint("Wk $wk", count)
                    }
                    val windowDates = parsedDatesAsc.filter { !it.isBefore(monthStart) && !it.isAfter(monthEnd) }
                    val attended = windowDates.size
                    val target = 20
                    val missed = (target - attended).coerceAtLeast(0)
                    val pct = ((attended.toFloat() / target) * 100f).toInt().coerceIn(0, 100)
                    val periodStreak = computeLongestStreak(windowDates.distinct().sorted())
                    val monthLabel = targetYm.format(DateTimeFormatter.ofPattern("MMMM yyyy", Locale.ENGLISH))
                    val title = when (safeOffset) {
                        0 -> "This Month"
                        1 -> "Last Month"
                        else -> "$safeOffset Months Ago"
                    }
                    PeriodAttendanceStats(
                        period = period,
                        periodSubtitle = "$title • $monthLabel (20 sessions goal)",
                        points = points,
                        attendedSessions = attended,
                        targetSessions = target,
                        missedSessions = missed,
                        attendancePercent = pct,
                        periodStreakDays = periodStreak,
                        longestStreakDays = overallLongestStreak,
                        windowOffset = safeOffset,
                        maxWindowOffset = maxOffset,
                        windowRangeTitle = title,
                        windowDateRange = monthLabel,
                        canSlideOlder = safeOffset < maxOffset,
                        canSlideNewer = safeOffset > 0
                    )
                }

                PortalAttendancePeriod.QUARTERLY -> {
                    val maxOffset = 7
                    val safeOffset = windowOffset.coerceIn(0, maxOffset)
                    val baseQuarterMonth = (today.monthValue - 1) / 3 * 3 + 1
                    val quarterStartMonth = YearMonth.of(today.year, baseQuarterMonth).minusMonths(safeOffset * 3L)
                    val m1 = quarterStartMonth
                    val m2 = quarterStartMonth.plusMonths(1)
                    val m3 = quarterStartMonth.plusMonths(2)
                    val points = listOf(m1, m2, m3).map { ym ->
                        val count = parsedDatesAsc.count { YearMonth.from(it) == ym }
                        TrendPoint(ym.format(QUARTERLY_MONTH_FMT), count)
                    }
                    val qStartDay = m1.atDay(1)
                    val qEndDay = if (safeOffset == 0) today.coerceAtMost(m3.atEndOfMonth()) else m3.atEndOfMonth()
                    val windowDates = parsedDatesAsc.filter { !it.isBefore(qStartDay) && !it.isAfter(qEndDay) }
                    val attended = windowDates.size
                    val target = 60
                    val missed = (target - attended).coerceAtLeast(0)
                    val pct = ((attended.toFloat() / target) * 100f).toInt().coerceIn(0, 100)
                    val periodStreak = computeLongestStreak(windowDates.distinct().sorted())
                    val qNumber = (m1.monthValue - 1) / 3 + 1
                    val qTitle = "Q$qNumber ${m1.year}"
                    val dateRangeLabel = "$qTitle (${m1.format(QUARTERLY_MONTH_FMT)} – ${m3.format(QUARTERLY_MONTH_FMT)})"
                    val title = when (safeOffset) {
                        0 -> "Current Quarter"
                        1 -> "Previous Quarter"
                        else -> "$safeOffset Quarters Ago"
                    }
                    PeriodAttendanceStats(
                        period = period,
                        periodSubtitle = "$title • $dateRangeLabel (60 sessions goal)",
                        points = points,
                        attendedSessions = attended,
                        targetSessions = target,
                        missedSessions = missed,
                        attendancePercent = pct,
                        periodStreakDays = periodStreak,
                        longestStreakDays = overallLongestStreak,
                        windowOffset = safeOffset,
                        maxWindowOffset = maxOffset,
                        windowRangeTitle = title,
                        windowDateRange = dateRangeLabel,
                        canSlideOlder = safeOffset < maxOffset,
                        canSlideNewer = safeOffset > 0
                    )
                }
            }
        }
    }
}
