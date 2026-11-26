package com.samyukthayoga.studio.ui.screens.classes

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.samyukthayoga.studio.data.model.YogaClassEntity
import com.samyukthayoga.studio.ui.components.BookTrialScreenGradient
import com.samyukthayoga.studio.ui.components.EmptyStateCard
import com.samyukthayoga.studio.ui.components.StatusPill
import com.samyukthayoga.studio.ui.components.TopRightAddButton
import com.samyukthayoga.studio.ui.components.bookTrialFilterChipBorder
import com.samyukthayoga.studio.ui.components.bookTrialFilterChipColors
import com.samyukthayoga.studio.ui.components.bookTrialOutlinedFieldColors
import com.samyukthayoga.studio.ui.theme.BookTrialBadgeBg
import com.samyukthayoga.studio.ui.theme.BookTrialBorder
import com.samyukthayoga.studio.ui.theme.BookTrialCardSurface
import com.samyukthayoga.studio.ui.theme.BookTrialClay
import com.samyukthayoga.studio.ui.theme.BookTrialClayDark
import com.samyukthayoga.studio.ui.theme.BookTrialClaySoft
import com.samyukthayoga.studio.ui.theme.BookTrialError
import com.samyukthayoga.studio.ui.theme.BookTrialInk
import com.samyukthayoga.studio.ui.theme.BookTrialInkMuted
import com.samyukthayoga.studio.ui.theme.BookTrialInkSoft
import com.samyukthayoga.studio.ui.theme.BookTrialOliveSoft
import com.samyukthayoga.studio.ui.theme.BookTrialOnClay
import com.samyukthayoga.studio.ui.theme.SageDeep
import kotlinx.coroutines.launch

@Composable
fun ClassesScreen(
    viewModel: ClassesViewModel,
    snackbarHostState: SnackbarHostState,
    canModify: Boolean
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()

    var editingClass by remember { mutableStateOf<YogaClassEntity?>(null) }
    var showCreate by remember { mutableStateOf(false) }
    var deletingClass by remember { mutableStateOf<YogaClassEntity?>(null) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(BookTrialScreenGradient)
    ) {
        LazyColumn(
            verticalArrangement = Arrangement.spacedBy(12.dp),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 16.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            item {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Studio Classes",
                            style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.Bold,
                            color = BookTrialInk
                        )
                        Text(
                            text = "${state.classes.size} recurring yoga programs",
                            style = MaterialTheme.typography.bodyMedium,
                            color = BookTrialClayDark
                        )
                    }
                    if (canModify) {
                        Spacer(modifier = Modifier.width(12.dp))
                        TopRightAddButton(
                            contentDescription = "Add class",
                            onClick = {
                                editingClass = null
                                showCreate = true
                            },
                            modifier = Modifier.testTag("classes_add_fab")
                        )
                    }
                }
            }

            if (state.classes.isEmpty()) {
                item {
                    EmptyStateCard(
                        icon = Icons.Default.FitnessCenter,
                        title = "No classes configured",
                        message = "Tap + to add a studio yoga class."
                    )
                }
            } else {
                items(state.classes, key = { it.id }) { yc ->
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = BookTrialCardSurface),
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, BookTrialBorder, RoundedCornerShape(16.dp))
                            .testTag("class_card_${yc.id}")
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = yc.name,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = BookTrialInk
                                    )
                                    Text(
                                        text = "Coach: ${yc.instructor} • ${yc.startTime}",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = BookTrialInkSoft
                                    )
                                }
                                StatusPill(
                                    text = yc.status,
                                    containerColor = if (yc.status == "Active") BookTrialOliveSoft else BookTrialBadgeBg,
                                    contentColor = if (yc.status == "Active") SageDeep else BookTrialInkSoft
                                )
                            }

                            Spacer(modifier = Modifier.height(8.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                yc.days.forEach { d ->
                                    StatusPill(d, BookTrialClaySoft, BookTrialClayDark)
                                }
                            }

                            Spacer(modifier = Modifier.height(10.dp))
                            val ratio = if (yc.capacity > 0) (yc.enrolled.toFloat() / yc.capacity).coerceIn(0f, 1f) else 0f
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = "Capacity: ${yc.enrolled}/${yc.capacity} enrolled",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = BookTrialInkSoft
                                )
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            LinearProgressIndicator(
                                progress = { ratio },
                                color = BookTrialClay,
                                trackColor = BookTrialBadgeBg,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(6.dp)
                                    .clip(RoundedCornerShape(999.dp))
                            )

                            if (canModify) {
                                Spacer(modifier = Modifier.height(6.dp))
                                Row(
                                    horizontalArrangement = Arrangement.End,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    IconButton(
                                        onClick = { editingClass = yc },
                                        modifier = Modifier.testTag("class_edit_${yc.id}")
                                    ) {
                                        Icon(Icons.Default.Edit, contentDescription = "Edit class", tint = BookTrialClay)
                                    }
                                    IconButton(
                                        onClick = { deletingClass = yc },
                                        modifier = Modifier.testTag("class_delete_${yc.id}")
                                    ) {
                                        Icon(Icons.Default.DeleteOutline, contentDescription = "Delete class", tint = BookTrialError)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCreate || editingClass != null) {
        ClassEditorDialog(
            initial = editingClass,
            onDismiss = {
                showCreate = false
                editingClass = null
            },
            onSave = { saved ->
                viewModel.saveClass(saved) {
                    showCreate = false
                    editingClass = null
                    scope.launch { snackbarHostState.showSnackbar("Saved ${saved.name}.") }
                }
            }
        )
    }

    deletingClass?.let { target ->
        AlertDialog(
            onDismissRequest = { deletingClass = null },
            containerColor = BookTrialCardSurface,
            titleContentColor = BookTrialInk,
            textContentColor = BookTrialInkSoft,
            title = { Text("Delete Class?") },
            text = { Text("Remove ${target.name}?") },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.deleteClass(target.id)
                        deletingClass = null
                        scope.launch { snackbarHostState.showSnackbar("Deleted ${target.name}.") }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = BookTrialError, contentColor = BookTrialOnClay)
                ) { Text("Delete") }
            },
            dismissButton = {
                TextButton(onClick = { deletingClass = null }) { Text("Cancel", color = BookTrialClayDark) }
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ClassEditorDialog(
    initial: YogaClassEntity?,
    onDismiss: () -> Unit,
    onSave: (YogaClassEntity) -> Unit
) {
    var name by remember { mutableStateOf(initial?.name.orEmpty()) }
    var instructor by remember { mutableStateOf(initial?.instructor.orEmpty()) }
    var startTime by remember { mutableStateOf(initial?.startTime ?: "07:00") }
    var capacity by remember { mutableStateOf((initial?.capacity ?: 20).toString()) }
    var selectedDays by remember { mutableStateOf((initial?.days ?: listOf("Mon", "Wed", "Fri")).toSet()) }
    var status by remember { mutableStateOf(initial?.status ?: "Active") }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    val fieldColors = bookTrialOutlinedFieldColors()

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = BookTrialCardSurface,
        titleContentColor = BookTrialInk,
        textContentColor = BookTrialInkSoft,
        title = { Text(if (initial == null) "Add Yoga Class" else "Edit Class") },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.verticalScroll(rememberScrollState())
            ) {
                errorMsg?.let { Text(it, color = BookTrialError, style = MaterialTheme.typography.bodySmall) }

                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Class Name *") },
                    singleLine = true,
                    colors = fieldColors,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = instructor,
                    onValueChange = { instructor = it },
                    label = { Text("Instructor *") },
                    singleLine = true,
                    colors = fieldColors,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = startTime,
                        onValueChange = { startTime = it },
                        label = { Text("Time (e.g. 07:00)") },
                        singleLine = true,
                        colors = fieldColors,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = capacity,
                        onValueChange = { capacity = it },
                        label = { Text("Capacity") },
                        singleLine = true,
                        colors = fieldColors,
                        modifier = Modifier.weight(1f)
                    )
                }

                Text("Days", style = MaterialTheme.typography.labelLarge, color = BookTrialInkSoft)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    ClassesViewModel.SHORT_DAYS.forEach { d ->
                        val selected = d in selectedDays
                        FilterChip(
                            selected = selected,
                            onClick = {
                                selectedDays = if (d in selectedDays) selectedDays - d else selectedDays + d
                            },
                            label = { Text(d) },
                            colors = bookTrialFilterChipColors(),
                            border = bookTrialFilterChipBorder(selected)
                        )
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("Active", "Paused").forEach { st ->
                        val selected = status == st
                        FilterChip(
                            selected = selected,
                            onClick = { status = st },
                            label = { Text(st) },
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
                    if (name.trim().isEmpty() || instructor.trim().isEmpty()) {
                        errorMsg = "Class name and instructor are required."
                        return@Button
                    }
                    val updatedClass = initial?.copy(
                        name = name.trim(),
                        instructor = instructor.trim(),
                        startTime = startTime.trim(),
                        days = ClassesViewModel.SHORT_DAYS.filter { it in selectedDays },
                        capacity = capacity.toIntOrNull() ?: 20,
                        status = status
                    ) ?: YogaClassEntity(
                        id = "",
                        name = name.trim(),
                        instructor = instructor.trim(),
                        startTime = startTime.trim(),
                        days = ClassesViewModel.SHORT_DAYS.filter { it in selectedDays },
                        capacity = capacity.toIntOrNull() ?: 20,
                        enrolled = 0,
                        status = status
                    )
                    onSave(updatedClass)
                },
                colors = ButtonDefaults.buttonColors(containerColor = BookTrialClay, contentColor = BookTrialOnClay),
                modifier = Modifier.testTag("class_editor_save_button")
            ) {
                Text("Save Class")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel", color = BookTrialClayDark) }
        }
    )
}
