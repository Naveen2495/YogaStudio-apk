package com.samyukthayoga.studio.ui.screens.membership

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.samyukthayoga.studio.data.firebase.unwrapFirestoreException
import com.samyukthayoga.studio.data.model.AttendanceEntity
import com.samyukthayoga.studio.data.model.LeadEntity
import com.samyukthayoga.studio.data.model.MemberEntity
import com.samyukthayoga.studio.data.model.PackageEntity
import com.samyukthayoga.studio.data.repository.StudioRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.util.Locale

enum class MemberStatusTab(val label: String) {
    ALL("All"),
    ACTIVE("Active"),
    EXPIRING_SOON("Expiring Soon"),
    EXPIRED("Expired"),
    PAUSED("Paused")
}

enum class MemberSortField(val label: String) {
    NAME("Name"),
    EXPIRY("Expiry"),
    PLAN("Plan"),
    STATUS("Status")
}

data class MemberWithStatus(
    val member: MemberEntity,
    val computedStatus: String,
    val daysRemaining: Int?
)

data class MembershipUiState(
    val searchQuery: String = "",
    val selectedTab: MemberStatusTab = MemberStatusTab.ALL,
    val sortField: MemberSortField = MemberSortField.NAME,
    val sortAscending: Boolean = true,
    val tabCounts: Map<MemberStatusTab, Int> = emptyMap(),
    val visibleMembers: List<MemberWithStatus> = emptyList(),
    val packages: List<PackageEntity> = emptyList(),
    val recentTrialsForImport: List<LeadEntity> = emptyList(),
    val allAttendance: List<AttendanceEntity> = emptyList(),
    val errorMessage: String? = null
)

class MembershipViewModel(
    private val repository: StudioRepository,
    private val currentUserId: String
) : ViewModel() {

    private val searchQuery = MutableStateFlow("")
    private val selectedTab = MutableStateFlow(MemberStatusTab.ALL)
    private val sortField = MutableStateFlow(MemberSortField.NAME)
    private val sortAscending = MutableStateFlow(true)

    val uiState: StateFlow<MembershipUiState> = combine(
        repository.observeMembers(currentUserId),
        repository.observePackages(currentUserId),
        repository.observeLeads(currentUserId).catch { err ->
            if (err.unwrapFirestoreException() == null && err is CancellationException) throw err
            Log.w("MembershipVM", "Leads stream error", err)
            emit(emptyList())
        },
        repository.observeAttendance(currentUserId),
        searchQuery,
        selectedTab,
        sortField,
        sortAscending
    ) { values ->
        @Suppress("UNCHECKED_CAST")
        val members = values[0] as List<MemberEntity>
        @Suppress("UNCHECKED_CAST")
        val packages = values[1] as List<PackageEntity>
        @Suppress("UNCHECKED_CAST")
        val leads = values[2] as List<LeadEntity>
        @Suppress("UNCHECKED_CAST")
        val attendance = values[3] as List<AttendanceEntity>
        val query = values[4] as String
        val tab = values[5] as MemberStatusTab
        val sField = values[6] as MemberSortField
        val sAsc = values[7] as Boolean

        val enriched = members.map { m ->
            val days = StudioRepository.daysUntilExpiry(m.expires)
            val computed = when {
                m.status.equals("Paused", ignoreCase = true) -> "Paused"
                m.status.equals("Expired", ignoreCase = true) -> "Expired"
                days != null && days < 0 -> "Expired"
                days != null && days <= 7 -> "Expiring Soon"
                else -> "Active"
            }
            MemberWithStatus(m, computed, days)
        }

        val counts = mapOf(
            MemberStatusTab.ALL to enriched.size,
            MemberStatusTab.ACTIVE to enriched.count { it.computedStatus == "Active" },
            MemberStatusTab.EXPIRING_SOON to enriched.count { it.computedStatus == "Expiring Soon" },
            MemberStatusTab.EXPIRED to enriched.count { it.computedStatus == "Expired" },
            MemberStatusTab.PAUSED to enriched.count { it.computedStatus == "Paused" }
        )

        val tabFiltered = when (tab) {
            MemberStatusTab.ALL -> enriched
            MemberStatusTab.ACTIVE -> enriched.filter { it.computedStatus == "Active" }
            MemberStatusTab.EXPIRING_SOON -> enriched.filter { it.computedStatus == "Expiring Soon" }
            MemberStatusTab.EXPIRED -> enriched.filter { it.computedStatus == "Expired" }
            MemberStatusTab.PAUSED -> enriched.filter { it.computedStatus == "Paused" }
        }

        val q = query.trim().lowercase(Locale.ROOT)
        val searchFiltered = if (q.isEmpty()) tabFiltered else {
            tabFiltered.filter {
                it.member.name.lowercase(Locale.ROOT).contains(q) ||
                    it.member.mobile.contains(q) ||
                    it.member.plan.lowercase(Locale.ROOT).contains(q)
            }
        }

        val comparator: Comparator<MemberWithStatus> = when (sField) {
            MemberSortField.NAME -> compareBy { it.member.name.lowercase(Locale.ROOT) }
            MemberSortField.EXPIRY -> compareBy { it.daysRemaining ?: Int.MAX_VALUE }
            MemberSortField.PLAN -> compareBy { it.member.plan.lowercase(Locale.ROOT) }
            MemberSortField.STATUS -> compareBy { it.computedStatus }
        }
        val sorted = if (sAsc) searchFiltered.sortedWith(comparator) else searchFiltered.sortedWith(comparator.reversed())

        val cutoff = LocalDate.now().minusDays(30)
        val existingPhones = members.map { it.mobile.filter { c -> c.isDigit() } }.toSet()
        val recentTrials = leads.filter { lead ->
            val d = StudioRepository.parseFlexibleDate(lead.trialDate)
            val phone = lead.mobile.filter { c -> c.isDigit() }
            val isRecent = d == null || !d.isBefore(cutoff)
            isRecent && phone !in existingPhones
        }.take(40)

        MembershipUiState(
            searchQuery = query,
            selectedTab = tab,
            sortField = sField,
            sortAscending = sAsc,
            tabCounts = counts,
            visibleMembers = sorted,
            packages = packages,
            recentTrialsForImport = recentTrials,
            allAttendance = attendance
        )
    }.catch { error ->
        val firestoreError = error.unwrapFirestoreException()
        if (firestoreError == null && error is CancellationException) throw error
        val rootError = firestoreError ?: error
        Log.w("MembershipVM", "Error observing members", rootError)
        emit(MembershipUiState(errorMessage = rootError.message ?: "Failed to load members"))
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), MembershipUiState())

    fun updateSearch(query: String) {
        searchQuery.value = query
    }

    fun selectTab(tab: MemberStatusTab) {
        selectedTab.value = tab
    }

    fun selectSortField(field: MemberSortField) {
        if (sortField.value == field) {
            sortAscending.value = !sortAscending.value
        } else {
            sortField.value = field
            sortAscending.value = true
        }
    }

    fun saveMember(member: MemberEntity, onSaved: () -> Unit = {}) {
        viewModelScope.launch {
            runCatching {
                val normalizedStart = member.startDate.ifBlank { StudioRepository.formatDisplayDate(LocalDate.now()) }
                val computedExpiry = if (member.expires.isBlank()) {
                    repository.calculateExpiry(
                        normalizedStart,
                        member.plan
                    )
                } else {
                    member.expires
                }
                repository.saveMember(member.copy(startDate = normalizedStart, expires = computedExpiry))
                onSaved()
            }
        }
    }

    fun renewMember(member: MemberEntity, newPlan: String, startDateIso: String, onSaved: () -> Unit = {}) {
        viewModelScope.launch {
            runCatching {
                val newExpiry = repository.calculateExpiry(startDateIso, newPlan)
                repository.saveMember(
                    member.copy(
                        plan = newPlan,
                        startDate = startDateIso,
                        expires = newExpiry,
                        status = "Active"
                    )
                )
                onSaved()
            }
        }
    }

    fun togglePauseMember(member: MemberEntity) {
        viewModelScope.launch {
            val nextStatus = if (member.status.equals("Paused", ignoreCase = true)) "Active" else "Paused"
            runCatching { repository.saveMember(member.copy(status = nextStatus)) }
        }
    }

    fun deleteMember(id: String) {
        viewModelScope.launch {
            runCatching { repository.deleteMember(id) }
        }
    }

    suspend fun computeExpiryPreview(startDateIso: String, planName: String): String {
        return repository.calculateExpiry(startDateIso, planName)
    }

    fun attendanceForMember(member: MemberEntity): List<AttendanceEntity> {
        val target = member.name.trim().lowercase(Locale.ROOT)
        return uiState.value.allAttendance
            .filter { it.name.trim().lowercase(Locale.ROOT) == target }
            .sortedWith(
                compareByDescending<AttendanceEntity> { StudioRepository.parseFlexibleDate(it.date) ?: LocalDate.MIN }
                    .thenByDescending { it.id }
            )
    }
}
