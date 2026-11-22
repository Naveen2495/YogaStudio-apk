package com.samyukthayoga.studio.ui.screens.attendance

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.samyukthayoga.studio.data.firebase.unwrapFirestoreException
import com.samyukthayoga.studio.data.model.AttendanceEntity
import com.samyukthayoga.studio.data.model.ClassScheduleEntity
import com.samyukthayoga.studio.data.model.MemberEntity
import com.samyukthayoga.studio.data.model.YogaClassEntity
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
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.time.temporal.TemporalAdjusters
import java.util.Locale

enum class AttendancePeriod(val label: String) {
    DAILY("Daily"),
    WEEKLY("Weekly"),
    MONTHLY("Monthly"),
    QUARTERLY("Quarterly"),
    YEARLY("Yearly")
}

data class AttendanceDateGroup(
    val date: String,
    val displayDate: String,
    val logs: List<AttendanceEntity>
)

data class AttendanceUiState(
    val searchQuery: String = "",
    val selectedPeriod: AttendancePeriod = AttendancePeriod.DAILY,
    val selectedDate: LocalDate = LocalDate.now(),
    val sortDescending: Boolean = true,
    val totalInPeriod: Int = 0,
    val groupedLogs: List<AttendanceDateGroup> = emptyList(),
    val activeMembers: List<MemberEntity> = emptyList(),
    val availableClassNames: List<String> = listOf("Morning Hatha Yoga", "Vinyasa Flow", "Evening Power Yoga", "General Yoga"),
    val allLogsForDateCheck: List<AttendanceEntity> = emptyList(),
    val errorMessage: String? = null
)

class AttendanceViewModel(
    private val repository: StudioRepository,
    private val currentUserId: String
) : ViewModel() {

    private val searchQuery = MutableStateFlow("")
    private val selectedPeriod = MutableStateFlow(AttendancePeriod.DAILY)
    private val selectedDate = MutableStateFlow(LocalDate.now())
    private val sortDescending = MutableStateFlow(true)

    val uiState: StateFlow<AttendanceUiState> = combine(
        repository.observeAttendance(currentUserId),
        repository.observeMembers(currentUserId),
        repository.observeYogaClasses(currentUserId),
        repository.observeClassSchedules(currentUserId),
        searchQuery,
        selectedPeriod,
        selectedDate,
        sortDescending
    ) { values ->
        @Suppress("UNCHECKED_CAST")
        val logs = values[0] as List<AttendanceEntity>
        @Suppress("UNCHECKED_CAST")
        val members = values[1] as List<MemberEntity>
        @Suppress("UNCHECKED_CAST")
        val classes = values[2] as List<YogaClassEntity>
        @Suppress("UNCHECKED_CAST")
        val schedules = values[3] as List<ClassScheduleEntity>
        val query = values[4] as String
        val period = values[5] as AttendancePeriod
        val anchorDate = values[6] as LocalDate
        val desc = values[7] as Boolean

        val activeMembers = members.filter {
            it.status.equals("Active", ignoreCase = true) ||
                it.status.equals("Expiring Soon", ignoreCase = true)
        }.sortedBy { it.name.lowercase(Locale.ROOT) }

        val classNames = (classes.map { it.name } + schedules.map { it.classType } + "General Yoga")
            .filter { it.isNotBlank() }
            .distinct()

        val filteredByPeriod = logs.filter { log ->
            val logDate = StudioRepository.parseFlexibleDate(log.date) ?: return@filter false
            when (period) {
                AttendancePeriod.DAILY -> logDate == anchorDate
                AttendancePeriod.WEEKLY -> {
                    val weekStart = anchorDate.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
                    val weekEnd = weekStart.plusDays(6)
                    !logDate.isBefore(weekStart) && !logDate.isAfter(weekEnd)
                }
                AttendancePeriod.MONTHLY -> logDate.year == anchorDate.year && logDate.month == anchorDate.month
                AttendancePeriod.QUARTERLY -> {
                    val anchorQ = (anchorDate.monthValue - 1) / 3
                    val logQ = (logDate.monthValue - 1) / 3
                    logDate.year == anchorDate.year && logQ == anchorQ
                }
                AttendancePeriod.YEARLY -> logDate.year == anchorDate.year
            }
        }

        val cleanQuery = query.trim().lowercase(Locale.ROOT)
        val filtered = if (cleanQuery.isEmpty()) {
            filteredByPeriod
        } else {
            filteredByPeriod.filter {
                it.name.lowercase(Locale.ROOT).contains(cleanQuery) ||
                    it.classType.lowercase(Locale.ROOT).contains(cleanQuery) ||
                    it.type.lowercase(Locale.ROOT).contains(cleanQuery)
            }
        }

        val sorted = if (desc) {
            filtered.sortedWith(
                compareByDescending<AttendanceEntity> { StudioRepository.parseFlexibleDate(it.date) ?: LocalDate.MIN }
                    .thenByDescending { it.id }
            )
        } else {
            filtered.sortedWith(
                compareBy<AttendanceEntity> { StudioRepository.parseFlexibleDate(it.date) ?: LocalDate.MIN }
                    .thenBy { it.id }
            )
        }

        val groups = sorted.groupBy {
            StudioRepository.parseFlexibleDate(it.date)?.let { d -> StudioRepository.formatDisplayDate(d) } ?: it.date
        }.map { (formattedDate, dateLogs) ->
            AttendanceDateGroup(
                date = formattedDate,
                displayDate = formattedDate,
                logs = dateLogs
            )
        }

        AttendanceUiState(
            searchQuery = query,
            selectedPeriod = period,
            selectedDate = anchorDate,
            sortDescending = desc,
            totalInPeriod = filteredByPeriod.size,
            groupedLogs = groups,
            activeMembers = activeMembers,
            availableClassNames = classNames,
            allLogsForDateCheck = logs
        )
    }.catch { error ->
        val firestoreError = error.unwrapFirestoreException()
        if (firestoreError == null && error is CancellationException) throw error
        val rootError = firestoreError ?: error
        Log.w("AttendanceVM", "Error observing attendance", rootError)
        emit(AttendanceUiState(errorMessage = rootError.message ?: "Failed to load attendance"))
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), AttendanceUiState())

    fun updateSearch(query: String) {
        searchQuery.value = query
    }

    fun selectPeriod(period: AttendancePeriod) {
        selectedPeriod.value = period
    }

    fun setDate(date: LocalDate) {
        selectedDate.value = date
    }

    fun toggleSortOrder() {
        sortDescending.value = !sortDescending.value
    }

    fun deleteAttendance(id: String) {
        viewModelScope.launch {
            runCatching { repository.deleteAttendance(id) }
        }
    }

    fun recordManualCheckIn(
        date: LocalDate,
        classType: String,
        selectedMemberIds: Set<String>,
        visitorName: String,
        onComplete: (addedCount: Int, skippedDuplicates: Int) -> Unit
    ) {
        viewModelScope.launch {
            val state = uiState.value
            val dateStr = StudioRepository.formatDisplayDate(date)
            val timeStr = LocalTime.now().format(DateTimeFormatter.ofPattern("hh:mm a", Locale.ENGLISH))
            val existingNamesForDate = state.allLogsForDateCheck
                .filter { StudioRepository.parseFlexibleDate(it.date) == date }
                .map { it.name.trim().lowercase(Locale.ROOT) }
                .toSet()

            val toSave = mutableListOf<AttendanceEntity>()
            var skipped = 0

            state.activeMembers.filter { it.id in selectedMemberIds }.forEach { member ->
                if (member.name.trim().lowercase(Locale.ROOT) in existingNamesForDate) {
                    skipped++
                } else {
                    toSave += AttendanceEntity(
                        id = "",
                        name = member.name,
                        date = dateStr,
                        time = timeStr,
                        type = "Member",
                        classType = classType,
                        method = "Manual",
                        status = "Present",
                        photoUri = member.photoUri
                    )
                }
            }

            val cleanVisitor = visitorName.trim()
            if (cleanVisitor.isNotEmpty()) {
                if (cleanVisitor.lowercase(Locale.ROOT) in existingNamesForDate) {
                    skipped++
                } else {
                    toSave += AttendanceEntity(
                        id = "",
                        name = cleanVisitor,
                        date = dateStr,
                        time = timeStr,
                        type = "Visitor",
                        classType = classType,
                        method = "Manual",
                        status = "Present"
                    )
                }
            }

            if (toSave.isNotEmpty()) {
                runCatching { repository.saveAttendanceBatch(toSave) }
            }
            onComplete(toSave.size, skipped)
        }
    }

    fun buildCsvExport(): String {
        val header = "Name,Type,Class,Date,Time,Method,Status"
        val rows = uiState.value.groupedLogs.flatMap { it.logs }.map { log ->
            listOf(
                log.name,
                log.type,
                log.classType,
                StudioRepository.formatDisplayDate(log.date),
                log.time,
                log.method,
                log.status
            )
                .joinToString(",") { cell -> "\"${cell.replace("\"", "\"\"")}\"" }
        }
        return (listOf(header) + rows).joinToString("\n")
    }
}
