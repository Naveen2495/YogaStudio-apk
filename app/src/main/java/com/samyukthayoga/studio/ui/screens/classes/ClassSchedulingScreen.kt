package com.samyukthayoga.studio.ui.screens.classes

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.samyukthayoga.studio.ui.components.BookTrialScreenGradient
import com.samyukthayoga.studio.ui.components.EmptyStateCard
import com.samyukthayoga.studio.ui.components.StatusPill
import com.samyukthayoga.studio.ui.components.TopRightAddButton
import com.samyukthayoga.studio.ui.components.bookTrialFilterChipBorder
import com.samyukthayoga.studio.ui.components.bookTrialFilterChipColors
import com.samyukthayoga.studio.ui.components.bookTrialOutlinedFieldColors
import com.samyukthayoga.studio.ui.theme.BookTrialBorder
import com.samyukthayoga.studio.ui.theme.BookTrialCardSurface
import com.samyukthayoga.studio.ui.theme.BookTrialClay
import com.samyukthayoga.studio.ui.theme.BookTrialClayDark
import com.samyukthayoga.studio.ui.theme.BookTrialClaySoft
import com.samyukthayoga.studio.ui.theme.BookTrialError
import com.samyukthayoga.studio.ui.theme.BookTrialInk
import com.samyukthayoga.studio.ui.theme.BookTrialInkMuted
import com.samyukthayoga.studio.ui.theme.BookTrialInkSoft
import com.samyukthayoga.studio.ui.theme.BookTrialOnClay
import kotlinx.coroutines.launch

@Composable
fun ClassSchedulingScreen(
    viewModel: ClassesViewModel,
    snackbarHostState: SnackbarHostState,
    canModify: Boolean
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()
    var showAddDialog by remember { mutableStateOf(false) }

    val daysToRender = if (state.selectedDayFilter == "All") {
        ClassesViewModel.FULL_DAYS
    } else {
        listOf(state.selectedDayFilter)
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(BookTrialScreenGradient)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp, vertical = 12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Weekly Class Timetable",
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold,
                        color = BookTrialInk
                    )
                    Text(
                        text = "${state.schedules.size} scheduled weekly slots",
                        style = MaterialTheme.typography.bodyMedium,
                        color = BookTrialClayDark
                    )
                }
                if (canModify) {
                    Spacer(modifier = Modifier.width(12.dp))
                    TopRightAddButton(
                        contentDescription = "Add schedule slot",
                        onClick = { showAddDialog = true },
                        modifier = Modifier.testTag("schedule_add_fab")
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
            ) {
                (listOf("All") + ClassesViewModel.FULL_DAYS).forEach { day ->
                    val selected = state.selectedDayFilter == day
                    FilterChip(
                        selected = selected,
                        onClick = { viewModel.selectDayFilter(day) },
                        label = { Text(if (day == "All") "All Days" else day.take(3)) },
                        colors = bookTrialFilterChipColors(),
                        border = bookTrialFilterChipBorder(selected),
                        modifier = Modifier.testTag("schedule_day_filter_${day.lowercase()}")
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            if (state.schedules.isEmpty()) {
                EmptyStateCard(
                    icon = Icons.Default.CalendarMonth,
                    title = "No slots scheduled",
                    message = "Tap + to add weekly class timetable entries."
                )
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(bottom = 16.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    daysToRender.forEach { dayName ->
                        val daySlots = state.schedules
                            .filter { it.day.equals(dayName, ignoreCase = true) }
                            .sortedBy { it.startTime }

                        if (daySlots.isNotEmpty() || state.selectedDayFilter != "All") {
                            item(key = "day_header_$dayName") {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(top = 6.dp)
                                ) {
                                    Text(
                                        text = dayName,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = BookTrialInk
                                    )
                                    StatusPill("${daySlots.size} slots", BookTrialClaySoft, BookTrialClayDark)
                                }
                            }

                            if (daySlots.isEmpty()) {
                                item(key = "day_empty_$dayName") {
                                    Text(
                                        text = "No sessions on $dayName.",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = BookTrialInkMuted
                                    )
                                }
                            } else {
                                items(daySlots, key = { it.id }) { slot ->
                                    Card(
                                        shape = RoundedCornerShape(14.dp),
                                        colors = CardDefaults.cardColors(containerColor = BookTrialCardSurface),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .border(1.dp, BookTrialBorder, RoundedCornerShape(14.dp))
                                            .testTag("schedule_slot_${slot.id}")
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(14.dp)
                                        ) {
                                            Icon(Icons.Default.Schedule, contentDescription = null, tint = BookTrialClay)
                                            Spacer(modifier = Modifier.width(12.dp))
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = slot.classType,
                                                    style = MaterialTheme.typography.titleSmall,
                                                    color = BookTrialInk
                                                )
                                                Text(
                                                    text = "${slot.startTime} – ${slot.endTime} • ${slot.coach}",
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    color = BookTrialInkSoft
                                                )
                                            }
                                            if (canModify) {
                                                IconButton(
                                                    onClick = { viewModel.deleteScheduleEntry(slot.id) },
                                                    modifier = Modifier.testTag("schedule_delete_${slot.id}")
                                                ) {
                                                    Icon(
                                                        Icons.Default.DeleteOutline,
                                                        contentDescription = "Delete slot",
                                                        tint = BookTrialError
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddDialog) {
        AddScheduleSlotDialog(
            onDismiss = { showAddDialog = false },
            onSave = { classType, coach, days, startTime, endTime ->
                viewModel.addScheduleForDays(classType, coach, days, startTime, endTime) {
                    showAddDialog = false
                    scope.launch { snackbarHostState.showSnackbar("Added ${days.size} timetable slot(s).") }
                }
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AddScheduleSlotDialog(
    onDismiss: () -> Unit,
    onSave: (classType: String, coach: String, days: Set<String>, startTime: String, endTime: String) -> Unit
) {
    var classType by remember { mutableStateOf("") }
    var coach by remember { mutableStateOf("") }
    var startTime by remember { mutableStateOf("07:00") }
    var endTime by remember { mutableStateOf("08:00") }
    var selectedDays by remember { mutableStateOf(setOf("Monday", "Wednesday", "Friday")) }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    val fieldColors = bookTrialOutlinedFieldColors()

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = BookTrialCardSurface,
        titleContentColor = BookTrialInk,
        textContentColor = BookTrialInkSoft,
        title = { Text("Add Timetable Slot") },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.verticalScroll(rememberScrollState())
            ) {
                errorMsg?.let { Text(it, color = BookTrialError, style = MaterialTheme.typography.bodySmall) }

                OutlinedTextField(
                    value = classType,
                    onValueChange = { classType = it },
                    label = { Text("Class Style *") },
                    singleLine = true,
                    colors = fieldColors,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = coach,
                    onValueChange = { coach = it },
                    label = { Text("Coach / Instructor *") },
                    singleLine = true,
                    colors = fieldColors,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = startTime,
                        onValueChange = { startTime = it },
                        label = { Text("Start") },
                        singleLine = true,
                        colors = fieldColors,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = endTime,
                        onValueChange = { endTime = it },
                        label = { Text("End") },
                        singleLine = true,
                        colors = fieldColors,
                        modifier = Modifier.weight(1f)
                    )
                }

                Text("Select Days *", style = MaterialTheme.typography.labelLarge, color = BookTrialInkSoft)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    ClassesViewModel.FULL_DAYS.forEach { d ->
                        val selected = d in selectedDays
                        FilterChip(
                            selected = selected,
                            onClick = {
                                selectedDays = if (d in selectedDays) selectedDays - d else selectedDays + d
                            },
                            label = { Text(d.take(3)) },
                            colors = bookTrialFilterChipColors(),
                            border = bookTrialFilterChipBorder(selected)
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (classType.trim().isEmpty() || coach.trim().isEmpty() || selectedDays.isEmpty()) {
                        errorMsg = "Class style, coach, and at least one day are required."
                        return@Button
                    }
                    onSave(classType, coach, selectedDays, startTime, endTime)
                },
                colors = ButtonDefaults.buttonColors(containerColor = BookTrialClay, contentColor = BookTrialOnClay),
                modifier = Modifier.testTag("schedule_add_save_button")
            ) {
                Text("Add Slots")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel", color = BookTrialClayDark) }
        }
    )
}
