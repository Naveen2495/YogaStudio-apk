package com.samyukthayoga.studio.ui.screens.leads

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.samyukthayoga.studio.data.firebase.unwrapFirestoreException
import com.samyukthayoga.studio.data.local.SeedDataProvider
import com.samyukthayoga.studio.data.model.FollowUpNote
import com.samyukthayoga.studio.data.model.LeadEntity
import com.samyukthayoga.studio.data.model.StudioSettingsEntity
import com.samyukthayoga.studio.data.repository.ExternalLeadsDbStatus
import com.samyukthayoga.studio.data.repository.ExternalLeadsRemoteHelper
import com.samyukthayoga.studio.data.repository.StudioRepository
import com.samyukthayoga.studio.data.repository.TrialLeadSyncOutcome
import com.samyukthayoga.studio.data.repository.TrialLeadsSyncHelper
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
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
    val periodFilter: LeadPeriodFilter = LeadPeriodFilter.WEEK,
    val minPriorityFilter: Int = 0,
    val sortField: LeadSortField = LeadSortField.DATE,
    val sortDescending: Boolean = true,
    val totalFiltered: Int = 0,
    val monthGroups: List<LeadMonthGroup> = emptyList(),
    val selectedLead: LeadEntity? = null,
    val settings: StudioSettingsEntity = SeedDataProvider.defaultSettings,
    val trialBookingUrl: String = StudioRepository.PUBLIC_BOOKING_URL,
    val trialLeadsFeedUrl: String = "",
    val externalDbStatus: ExternalLeadsDbStatus = ExternalLeadsDbStatus.NotConfigured,
    val externalLeadsProjectId: String = "",
    val externalLeadsApiKey: String = "",
    val externalLeadsDatabaseId: String = "ai-studio-6ecf278f-6857-4b47-8777-9b7d0df5b4cb",
    val externalLeadsCollection: String = "trial_bookings",
    val isSyncing: Boolean = false,
    val syncNotice: String? = null,
    val syncNoticeIsError: Boolean = false,
    val errorMessage: String? = null
)

class LeadsViewModel(
    private val repository: StudioRepository,
    private val currentUserId: String
) : ViewModel() {

    private val searchQuery = MutableStateFlow("")
    private val periodFilter = MutableStateFlow(LeadPeriodFilter.WEEK)
    private val minPriorityFilter = MutableStateFlow(0)
    private val sortField = MutableStateFlow(LeadSortField.DATE)
    private val sortDescending = MutableStateFlow(true)
    private val selectedLeadId = MutableStateFlow<String?>(null)
    private val isSyncing = MutableStateFlow(false)
    private val syncNotice = MutableStateFlow<Pair<String, Boolean>?>(null)

    val uiState: StateFlow<LeadsUiState> = combine(
        repository.observeLeads(currentUserId),
        repository.observeSettings(currentUserId).catch { err ->
            if (err.unwrapFirestoreException() == null && err is CancellationException) throw err
            Log.w("LeadsVM", "Settings stream error", err)
            emit(SeedDataProvider.defaultSettings.copy(id = currentUserId, userId = currentUserId))
        },
        repository.externalLeadsDbStatus,
        searchQuery,
        periodFilter,
        minPriorityFilter,
        sortField,
        sortDescending,
        selectedLeadId,
        isSyncing,
        syncNotice
    ) { values ->
        @Suppress("UNCHECKED_CAST")
        val allLeads = values[0] as List<LeadEntity>
        val settings = values[1] as StudioSettingsEntity
        val dbStatus = values[2] as ExternalLeadsDbStatus
        val query = values[3] as String
        val period = values[4] as LeadPeriodFilter
        val minStar = values[5] as Int
        val sField = values[6] as LeadSortField
        val desc = values[7] as Boolean
        val activeLeadId = values[8] as String?
        val syncing = values[9] as Boolean
        @Suppress("UNCHECKED_CAST")
        val noticePair = values[10] as Pair<String, Boolean>?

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
        val resolvedBookingUrl = settings.trialBookingUrl.ifBlank { StudioRepository.PUBLIC_BOOKING_URL }

        LeadsUiState(
            searchQuery = query,
            periodFilter = period,
            minPriorityFilter = minStar,
            sortField = sField,
            sortDescending = desc,
            totalFiltered = sorted.size,
            monthGroups = groups,
            selectedLead = selected,
            settings = settings,
            trialBookingUrl = resolvedBookingUrl,
            trialLeadsFeedUrl = settings.trialLeadsFeedUrl.trim(),
            externalDbStatus = dbStatus,
            externalLeadsProjectId = settings.externalLeadsProjectId.trim(),
            externalLeadsApiKey = settings.externalLeadsApiKey.trim(),
            externalLeadsDatabaseId = settings.externalLeadsDatabaseId.trim()
                .ifBlank { "ai-studio-6ecf278f-6857-4b47-8777-9b7d0df5b4cb" },
            externalLeadsCollection = settings.externalLeadsCollection.trim()
                .ifBlank { "trial_bookings" },
            isSyncing = syncing,
            syncNotice = noticePair?.first,
            syncNoticeIsError = noticePair?.second == true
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

    fun clearSyncNotice() {
        syncNotice.value = null
    }

    fun saveAndTestExternalDb(
        projectId: String,
        apiKey: String,
        databaseId: String,
        collectionName: String,
        onComplete: (String) -> Unit = {}
    ) {
        val cleanDatabaseId = databaseId.trim().ifBlank { "ai-studio-6ecf278f-6857-4b47-8777-9b7d0df5b4cb" }
        val cleanCollection = collectionName.trim().ifBlank { "trial_bookings" }

        viewModelScope.launch {
            isSyncing.value = true
            try {
                val parsedSnippet = withContext(Dispatchers.IO) {
                    ExternalLeadsRemoteHelper.parseManualProjectInput(projectId, cleanDatabaseId)
                }
                val cleanProjectId = parsedSnippet?.projectId ?: projectId.trim()
                val cleanApiKey = parsedSnippet?.apiKey?.ifBlank { apiKey.trim() } ?: apiKey.trim()
                val resolvedDbId = parsedSnippet?.databaseId?.ifBlank { cleanDatabaseId } ?: cleanDatabaseId

                val updated = uiState.value.settings.copy(
                    externalLeadsProjectId = cleanProjectId,
                    externalLeadsApiKey = cleanApiKey,
                    externalLeadsDatabaseId = resolvedDbId,
                    externalLeadsCollection = cleanCollection
                )
                repository.saveSettings(updated)
                val status = repository.testExternalLeadsConnection(currentUserId, updated)
                val (msg, isErr) = formatExternalDbStatusMessage(status)
                syncNotice.value = msg to isErr
                onComplete(msg)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                val msg = e.localizedMessage ?: "Failed to save or test external database."
                syncNotice.value = msg to true
                onComplete(msg)
            } finally {
                isSyncing.value = false
            }
        }
    }

    fun testExternalDatabase(onComplete: (String) -> Unit = {}) {
        viewModelScope.launch {
            isSyncing.value = true
            try {
                val status = repository.testExternalLeadsConnection(currentUserId)
                val (msg, isErr) = formatExternalDbStatusMessage(status)
                syncNotice.value = msg to isErr
                onComplete(msg)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                val msg = e.localizedMessage ?: "Failed to test external database."
                syncNotice.value = msg to true
                onComplete(msg)
            } finally {
                isSyncing.value = false
            }
        }
    }

    fun autoDetectExternalDb(
        bookingUrl: String? = null,
        onComplete: (String) -> Unit = {}
    ) {
        viewModelScope.launch {
            isSyncing.value = true
            try {
                val status = repository.autoDetectAndConnectExternalDb(
                    workspaceId = currentUserId,
                    bookingUrlOverride = bookingUrl
                )
                val (msg, isErr) = formatExternalDbStatusMessage(status)
                syncNotice.value = msg to isErr
                onComplete(msg)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                val msg = e.localizedMessage ?: "Auto-detect failed. Please check the booking page link or enter Firebase Project ID manually."
                syncNotice.value = msg to true
                onComplete(msg)
            } finally {
                isSyncing.value = false
            }
        }
    }

    private fun formatExternalDbStatusMessage(status: ExternalLeadsDbStatus): Pair<String, Boolean> = when (status) {
        is ExternalLeadsDbStatus.Connected ->
            "Connected to ${status.databaseId} (${status.leadCount} lead(s) in ${status.collectionName})." to false
        is ExternalLeadsDbStatus.Error ->
            "${status.code}: ${status.message}" to true
        is ExternalLeadsDbStatus.Connecting ->
            "Connecting to ${status.databaseId}/${status.collectionName}..." to false
        ExternalLeadsDbStatus.NotConfigured ->
            "External trial bookings database is not configured." to false
    }

    fun saveTrialSourceConfig(
        bookingUrl: String,
        feedUrl: String,
        syncAfterSave: Boolean = false,
        onComplete: (String) -> Unit = {}
    ) {
        val cleanBooking = TrialLeadsSyncHelper.normalizeHttpUrl(bookingUrl)
            ?: StudioRepository.PUBLIC_BOOKING_URL
        val cleanFeed = feedUrl.trim()
        val normalizedFeed = if (cleanFeed.isBlank()) "" else {
            TrialLeadsSyncHelper.normalizeHttpUrl(cleanFeed) ?: cleanFeed
        }

        viewModelScope.launch {
            runCatching {
                val updated = uiState.value.settings.copy(
                    trialBookingUrl = cleanBooking,
                    trialLeadsFeedUrl = normalizedFeed
                )
                repository.saveSettings(updated)
            }.onSuccess {
                if (syncAfterSave) {
                    if (normalizedFeed.isNotBlank()) {
                        syncUrlInternal(normalizedFeed, onComplete)
                    } else {
                        testExternalDatabase(onComplete)
                    }
                } else {
                    val msg = "Trial lead source saved."
                    syncNotice.value = msg to false
                    onComplete(msg)
                }
            }.onFailure { err ->
                val msg = err.localizedMessage ?: "Failed to save trial source settings."
                syncNotice.value = msg to true
                onComplete(msg)
            }
        }
    }

    fun syncFromConfiguredSource(onComplete: (String) -> Unit = {}) {
        val state = uiState.value
        val feedUrl = state.trialLeadsFeedUrl
        if (feedUrl.isNotBlank()) {
            viewModelScope.launch {
                syncUrlInternal(feedUrl, onComplete)
            }
        } else {
            testExternalDatabase(onComplete)
        }
    }

    private suspend fun syncUrlInternal(targetUrl: String, onComplete: (String) -> Unit) {
        isSyncing.value = true
        try {
            val outcome = repository.syncTrialLeadsFromUrl(targetUrl, currentUserId)
            val (msg, isErr) = when (outcome) {
                is TrialLeadSyncOutcome.Imported -> {
                    when {
                        outcome.totalParsed == 0 ->
                            "Connected to ${outcome.sourceFormat}, but 0 lead rows were returned." to false
                        outcome.addedCount == 0 ->
                            "Synced ${outcome.sourceFormat}: all ${outcome.skippedDuplicates} leads are already in the studio." to false
                        else ->
                            "Imported ${outcome.addedCount} new trial lead(s) from ${outcome.sourceFormat}" +
                                (if (outcome.skippedDuplicates > 0) " (${outcome.skippedDuplicates} duplicates skipped)." else ".") to false
                    }
                }
                is TrialLeadSyncOutcome.PublicFormPageDetected -> {
                    val embedHint = outcome.embeddedFormUrl?.let { " Embedded form: $it." }.orEmpty()
                    "Verified ${outcome.formProvider} booking page (\"${outcome.pageTitle}\"). Public web forms do not expose submitted customer data at the page URL — add a Zoho/Google Sheets CSV or JSON feed URL above, or import a CSV/JSON export below.$embedHint" to false
                }
                is TrialLeadSyncOutcome.Error -> {
                    outcome.message to true
                }
            }
            syncNotice.value = msg to isErr
            onComplete(msg)
        } finally {
            isSyncing.value = false
        }
    }

    fun importLeadsFromFileContent(
        rawText: String,
        fileName: String,
        onComplete: (String) -> Unit = {}
    ) {
        viewModelScope.launch {
            isSyncing.value = true
            try {
                val parsed = withContext(Dispatchers.Default) {
                    TrialLeadsSyncHelper.parseDocumentText(
                        rawText = rawText,
                        sourceLabel = "samyukthayoga.com"
                    )
                }
                if (parsed.isEmpty()) {
                    val msg = "No valid trial leads found in ${fileName.ifBlank { "selected file" }}. Check CSV/JSON headers (Name, Mobile, Trial Date)."
                    syncNotice.value = msg to true
                    onComplete(msg)
                    return@launch
                }
                val (added, skipped) = repository.importLeadsBatch(parsed, currentUserId)
                val msg = if (added == 0) {
                    "All $skipped leads from ${fileName.ifBlank { "file" }} already exist."
                } else {
                    "Imported $added trial lead(s)" +
                        (if (skipped > 0) " ($skipped duplicates skipped)." else ".")
                }
                syncNotice.value = msg to false
                onComplete(msg)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                val msg = e.localizedMessage ?: "Failed to import trial leads."
                syncNotice.value = msg to true
                onComplete(msg)
            } finally {
                isSyncing.value = false
            }
        }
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
                timestamp = StudioRepository.formatDisplayDate(LocalDate.now()),
                followUpDate = followUpDate?.trim()?.takeIf { it.isNotBlank() }?.let { StudioRepository.formatDisplayDate(it) },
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
            listOf(
                l.fullName,
                l.mobile,
                StudioRepository.formatDisplayDate(l.trialDate),
                l.trialTime,
                l.yogaExperience,
                l.status,
                l.priority.toString(),
                l.source
            )
                .joinToString(",") { cell -> "\"${cell.replace("\"", "\"\"")}\"" }
        }
        return (listOf(header) + rows).joinToString("\n")
    }

    companion object {
        val LEAD_STATUSES = listOf("Pending", "Trial Completed", "Trial Postponed", "Membership Purchased", "Not Interested")
    }
}
