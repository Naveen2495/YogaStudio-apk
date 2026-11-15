package com.samyukthayoga.studio.ui.screens.leads

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.samyukthayoga.studio.data.firebase.unwrapFirestoreException
import com.samyukthayoga.studio.data.model.FollowUpNote
import com.samyukthayoga.studio.data.model.LeadEntity
import com.samyukthayoga.studio.data.repository.StudioRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.temporal.TemporalAdjusters
import java.util.Locale

enum class LeadPeriodFilter(val label: String) {
    WEEK("This Week"),
    MONTH("This Month"),
    QUARTER("This Quarter"),
    YEAR("This Year"),
    ALL("All Time")
}

enum class LeadSortField(val label: String) {
    DATE("Date"),
    PRIORITY("Priority")
}

data class LeadMonthGroup(
    val monthKey: String,
    val leads: List<LeadEntity>
)

data class LeadsUiState(
    val searchQuery: String = "",
    val periodFilter: LeadPeriodFilter = LeadPeriodFilter.ALL,
    val minPriorityFilter: Int = 0,
    val sortField: LeadSortField = LeadSortField.DATE,
    val sortDescending: Boolean = true,
    val totalFiltered: Int = 0,
    val monthGroups: List<LeadMonthGroup> = emptyList(),
    val selectedLead: LeadEntity? = null,
    val errorMessage: String? = null
)

class LeadsViewModel(
    private val repository: StudioRepository,
    private val currentUserId: String
) : ViewModel() {

    private val searchQuery = MutableStateFlow("")
    private val periodFilter = MutableStateFlow(LeadPeriodFilter.ALL)
    private val minPriorityFilter = MutableStateFlow(0)
    private val sortField = MutableStateFlow(LeadSortField.DATE)
    private val sortDescending = MutableStateFlow(true)
    private val selectedLeadId = MutableStateFlow<String?>(null)

    val uiState: StateFlow<LeadsUiState> = combine(
        repository.observeLeads(currentUserId),
        searchQuery,
        periodFilter,
        minPriorityFilter,
        sortField,
        sortDescending,
        selectedLeadId
    ) { values ->
        @Suppress("UNCHECKED_CAST")
        val allLeads = values[0] as List<LeadEntity>
        val query = values[1] as String
        val period = values[2] as LeadPeriodFilter
        val minStar = values[3] as Int
        val sField = values[4] as LeadSortField
        val desc = values[5] as Boolean
        val activeLeadId = values[6] as String?

        val today = LocalDate.now()
        val periodFiltered = allLeads.filter { lead ->
            if (period == LeadPeriodFilter.ALL) return@filter true
            val d = StudioRepository.parseFlexibleDate(lead.trialDate) ?: return@filter false
            when (period) {
                LeadPeriodFilter.WEEK -> {
                    val start = today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
                    val end = start.plusDays(6)
                    !d.isBefore(start) && !d.isAfter(end)
                }
                LeadPeriodFilter.MONTH -> d.year == today.year && d.month == today.month
                LeadPeriodFilter.QUARTER -> {
                    val qNow = (today.monthValue - 1) / 3
                    val qLead = (d.monthValue - 1) / 3
                    d.year == today.year && qLead == qNow
                }
                LeadPeriodFilter.YEAR -> d.year == today.year
                LeadPeriodFilter.ALL -> true
            }
        }

        val starFiltered = if (minStar <= 0) periodFiltered else {
            periodFiltered.filter { it.priority >= minStar }
        }

        val q = query.trim().lowercase(Locale.ROOT)
        val searched = if (q.isEmpty()) starFiltered else {
            starFiltered.filter {
                it.fullName.lowercase(Locale.ROOT).contains(q) ||
                    it.mobile.contains(q) ||
                    it.status.lowercase(Locale.ROOT).contains(q) ||
                    it.bookingId.lowercase(Locale.ROOT).contains(q)
            }
        }

        val comparator = when (sField) {
            LeadSortField.DATE -> compareBy<LeadEntity> {
                StudioRepository.parseFlexibleDate(it.trialDate) ?: LocalDate.MIN
            }.thenBy { it.id }
            LeadSortField.PRIORITY -> compareBy<LeadEntity> { it.priority }.thenBy {
                StudioRepository.parseFlexibleDate(it.trialDate) ?: LocalDate.MIN
            }
        }
        val sorted = if (desc) searched.sortedWith(comparator.reversed()) else searched.sortedWith(comparator)

        val monthFormatter = DateTimeFormatter.ofPattern("MMMM yyyy", Locale.ENGLISH)
        val groups = sorted.groupBy { lead ->
            val d = StudioRepository.parseFlexibleDate(lead.trialDate)
            if (d != null) YearMonth.from(d).format(monthFormatter) else "Unscheduled"
        }.map { (month, list) ->
            LeadMonthGroup(monthKey = month, leads = list)
        }

        val selected = activeLeadId?.let { id -> allLeads.firstOrNull { it.id == id } }

        LeadsUiState(
            searchQuery = query,
            periodFilter = period,
            minPriorityFilter = minStar,
            sortField = sField,
            sortDescending = desc,
            totalFiltered = sorted.size,
            monthGroups = groups,
            selectedLead = selected
        )
    }.catch { error ->
        val firestoreError = error.unwrapFirestoreException()
        if (firestoreError == null && error is CancellationException) throw error
        val rootError = firestoreError ?: error
        Log.w("LeadsVM", "Error observing leads", rootError)
        emit(LeadsUiState(errorMessage = rootError.message ?: "Failed to load leads"))
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), LeadsUiState())

    fun updateSearch(q: String) {
        searchQuery.value = q
    }

    fun selectPeriod(period: LeadPeriodFilter) {
        periodFilter.value = period
    }

    fun selectMinPriority(stars: Int) {
        minPriorityFilter.value = stars
    }

    fun selectSort(field: LeadSortField) {
        if (sortField.value == field) {
            sortDescending.value = !sortDescending.value
        } else {
            sortField.value = field
            sortDescending.value = true
        }
    }

    fun openLeadDetail(leadId: String?) {
        selectedLeadId.value = leadId
    }

    fun updateLeadPriority(lead: LeadEntity, stars: Int) {
        viewModelScope.launch {
            val next = if (lead.priority == stars) 0 else stars
            runCatching { repository.saveLead(lead.copy(priority = next)) }
        }
    }

    fun updateLeadStatus(lead: LeadEntity, status: String) {
        viewModelScope.launch {
            runCatching { repository.saveLead(lead.copy(status = status)) }
        }
    }

    fun createLead(lead: LeadEntity, onCreated: () -> Unit = {}) {
        viewModelScope.launch {
            runCatching {
                repository.saveLead(lead)
                onCreated()
            }
        }
    }

    fun deleteLead(id: String) {
        viewModelScope.launch {
            if (selectedLeadId.value == id) selectedLeadId.value = null
            runCatching { repository.deleteLead(id) }
        }
    }

    fun addNote(lead: LeadEntity, category: String, text: String, followUpDate: String?) {
        val clean = text.trim()
        if (clean.isEmpty()) return
        viewModelScope.launch {
            val note = FollowUpNote(
                id = "note_${System.currentTimeMillis()}",
                category = category,
                text = clean,
                timestamp = LocalDate.now().toString(),
                followUpDate = followUpDate?.takeIf { it.isNotBlank() },
                completed = false
            )
            runCatching { repository.addLeadNote(lead, note) }
        }
    }

    fun toggleNoteCompleted(lead: LeadEntity, noteId: String) {
        viewModelScope.launch {
            runCatching { repository.toggleLeadNoteCompleted(lead, noteId) }
        }
    }

    fun deleteNote(lead: LeadEntity, noteId: String) {
        viewModelScope.launch {
            runCatching { repository.deleteLeadNote(lead, noteId) }
        }
    }

    fun convertLeadToMember(lead: LeadEntity, onConverted: (String) -> Unit) {
        viewModelScope.launch {
            runCatching {
                val member = repository.convertLeadToMember(lead)
                onConverted(member.name)
            }
        }
    }

    fun buildCsvExport(): String {
        val header = "Name,Phone,Trial Date,Time,Experience,Status,Priority,Source"
        val rows = uiState.value.monthGroups.flatMap { it.leads }.map { l ->
            listOf(l.fullName, l.mobile, l.trialDate, l.trialTime, l.yogaExperience, l.status, l.priority.toString(), l.source)
                .joinToString(",") { cell -> "\"${cell.replace("\"", "\"\"")}\"" }
        }
        return (listOf(header) + rows).joinToString("\n")
    }

    companion object {
        val LEAD_STATUSES = listOf("Pending", "Trial Completed", "Trial Postponed", "Membership Purchased", "Not Interested")
    }
}
