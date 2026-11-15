package com.samyukthayoga.studio.ui.screens.memberportal

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.samyukthayoga.studio.data.firebase.unwrapFirestoreException
import com.samyukthayoga.studio.data.model.AttendanceEntity
import com.samyukthayoga.studio.data.model.MemberEntity
import com.samyukthayoga.studio.data.model.MilestoneProgress
import com.samyukthayoga.studio.data.model.MilestoneSystem
import com.samyukthayoga.studio.data.model.PackageEntity
import com.samyukthayoga.studio.data.repository.StudioRepository
import com.samyukthayoga.studio.ui.components.TrendPoint
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

data class MemberPortalUiState(
    val member: MemberEntity? = null,
    val daysUntilExpiry: Int? = null,
    val totalClasses: Int = 0,
    val currentStreak: Int = 0,
    val consistencyRate: Int = 0,
    val weeklyTrend: List<TrendPoint> = emptyList(),
    val recentLogs: List<AttendanceEntity> = emptyList(),
    val milestoneProgress: MilestoneProgress = MilestoneSystem.evaluate(0, 0),
    val packages: List<PackageEntity> = emptyList(),
    val errorMessage: String? = null
)

class MemberPortalViewModel(
    private val repository: StudioRepository,
    private val currentUserId: String
) : ViewModel() {

    val uiState: StateFlow<MemberPortalUiState> = combine(
        repository.observeMembers(currentUserId),
        repository.observeAttendance(currentUserId),
        repository.observePackages(currentUserId)
    ) { members, attendance, packages ->

        val matchedMember = members.firstOrNull()

        if (matchedMember == null) {
            return@combine MemberPortalUiState(packages = packages)
        }

        val memberLogs = attendance.filter {
            it.name.trim().equals(matchedMember.name.trim(), ignoreCase = true)
        }
        val logDates = memberLogs.mapNotNull { StudioRepository.parseFlexibleDate(it.date) }.distinct()

        val today = LocalDate.now()
        var streak = 0
        var cursor = if (today in logDates) today else today.minusDays(1)
        while (cursor in logDates) {
            streak++
            cursor = cursor.minusDays(1)
        }

        val last30Count = logDates.count { !it.isBefore(today.minusDays(29)) }
        val consistency = ((last30Count / 20.0) * 100.0).toInt().coerceIn(0, 100)

        val trend = (6 downTo 0).map { offset ->
            val d = today.minusDays(offset.toLong())
            val label = d.format(DateTimeFormatter.ofPattern("EEE", Locale.ENGLISH))
            val cnt = memberLogs.count { StudioRepository.parseFlexibleDate(it.date) == d }
            TrendPoint(label, cnt)
        }

        MemberPortalUiState(
            member = matchedMember,
            daysUntilExpiry = StudioRepository.daysUntilExpiry(matchedMember.expires),
            totalClasses = memberLogs.size,
            currentStreak = streak,
            consistencyRate = consistency,
            weeklyTrend = trend,
            recentLogs = memberLogs.take(8),
            milestoneProgress = MilestoneSystem.evaluate(memberLogs.size, streak),
            packages = packages
        )
    }.catch { error ->
        val firestoreError = error.unwrapFirestoreException()
        if (firestoreError == null && error is CancellationException) throw error
        val rootError = firestoreError ?: error
        Log.w("MemberPortalVM", "Error observing member portal", rootError)
        emit(MemberPortalUiState(errorMessage = rootError.message ?: "Failed to load member portal"))
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), MemberPortalUiState())
}
