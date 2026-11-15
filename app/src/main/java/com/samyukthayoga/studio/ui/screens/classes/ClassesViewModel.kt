package com.samyukthayoga.studio.ui.screens.classes

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.samyukthayoga.studio.data.firebase.unwrapFirestoreException
import com.samyukthayoga.studio.data.model.ClassScheduleEntity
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

data class ClassesUiState(
    val classes: List<YogaClassEntity> = emptyList(),
    val schedules: List<ClassScheduleEntity> = emptyList(),
    val selectedDayFilter: String = "All",
    val errorMessage: String? = null
)

class ClassesViewModel(
    private val repository: StudioRepository,
    private val currentUserId: String
) : ViewModel() {

    private val selectedDayFilter = MutableStateFlow("All")

    val uiState: StateFlow<ClassesUiState> = combine(
        repository.observeYogaClasses(currentUserId),
        repository.observeClassSchedules(currentUserId),
        selectedDayFilter
    ) { classes, schedules, day ->
        ClassesUiState(
            classes = classes,
            schedules = schedules,
            selectedDayFilter = day
        )
    }.catch { error ->
        val firestoreError = error.unwrapFirestoreException()
        if (firestoreError == null && error is CancellationException) throw error
        val rootError = firestoreError ?: error
        Log.w("ClassesVM", "Error observing classes", rootError)
        emit(ClassesUiState(errorMessage = rootError.message ?: "Failed to load classes"))
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), ClassesUiState())

    fun selectDayFilter(day: String) {
        selectedDayFilter.value = day
    }

    fun saveClass(yogaClass: YogaClassEntity, onSaved: () -> Unit = {}) {
        viewModelScope.launch {
            runCatching {
                repository.saveYogaClass(yogaClass)
                onSaved()
            }
        }
    }

    fun deleteClass(id: String) {
        viewModelScope.launch {
            runCatching { repository.deleteYogaClass(id) }
        }
    }

    fun addScheduleForDays(
        classType: String,
        coach: String,
        days: Set<String>,
        startTime: String,
        endTime: String,
        onSaved: () -> Unit = {}
    ) {
        if (days.isEmpty()) return
        viewModelScope.launch {
            val base = System.currentTimeMillis()
            val entries = days.mapIndexed { index, day ->
                ClassScheduleEntity(
                    id = "sched_${base + index}_$day",
                    classType = classType.trim(),
                    coach = coach.trim(),
                    day = day,
                    startTime = startTime.trim(),
                    endTime = endTime.trim()
                )
            }
            runCatching {
                repository.addScheduleEntries(entries)
                onSaved()
            }
        }
    }

    fun deleteScheduleEntry(id: String) {
        viewModelScope.launch {
            runCatching { repository.deleteScheduleEntry(id) }
        }
    }

    companion object {
        val SHORT_DAYS = listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun")
        val FULL_DAYS = listOf("Monday", "Tuesday", "Wednesday", "Thursday", "Friday", "Saturday", "Sunday")
    }
}
