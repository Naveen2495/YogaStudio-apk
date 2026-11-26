package com.samyukthayoga.studio.ui.screens.attendance

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.HowToReg
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SwapVert
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDefaults
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.samyukthayoga.studio.data.repository.StudioRepository
import com.samyukthayoga.studio.ui.components.AvatarBadge
import com.samyukthayoga.studio.ui.components.BookTrialScreenGradient
import com.samyukthayoga.studio.ui.components.EmptyStateCard
import com.samyukthayoga.studio.ui.components.StatusPill
import com.samyukthayoga.studio.ui.components.TopRightAddButton
import com.samyukthayoga.studio.ui.components.bookTrialFilterChipBorder
import com.samyukthayoga.studio.ui.components.bookTrialFilterChipColors
import com.samyukthayoga.studio.ui.components.bookTrialOutlinedFieldColors
import com.samyukthayoga.studio.ui.components.shareTextCsv
import com.samyukthayoga.studio.ui.theme.BookTrialBorder
import com.samyukthayoga.studio.ui.theme.BookTrialCardSurface
import com.samyukthayoga.studio.ui.theme.BookTrialClay
import com.samyukthayoga.studio.ui.theme.BookTrialClayDark
import com.samyukthayoga.studio.ui.theme.BookTrialClaySoft
import com.samyukthayoga.studio.ui.theme.BookTrialError
import com.samyukthayoga.studio.ui.theme.BookTrialInk
import com.samyukthayoga.studio.ui.theme.BookTrialInkMuted
import com.samyukthayoga.studio.ui.theme.BookTrialInkSoft
import com.samyukthayoga.studio.ui.theme.BookTrialInputSurface
import com.samyukthayoga.studio.ui.theme.BookTrialOliveSoft
import com.samyukthayoga.studio.ui.theme.SageDeep
import com.samyukthayoga.studio.ui.theme.StatusInfo
import com.samyukthayoga.studio.ui.theme.StatusInfoBg
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.ZoneOffset

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AttendanceScreen(
    viewModel: AttendanceViewModel,
    snackbarHostState: SnackbarHostState,
    canDelete: Boolean
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var showManualSheet by remember { mutableStateOf(false) }
    var showDatePicker by remember { mutableStateOf(false) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(BookTrialScreenGradient)
    ) {
        LazyColumn(
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp, vertical = 12.dp)
        ) {
            item {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                        Text(
                            "Attendance Log",
                            style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.Bold,
                            color = BookTrialInk
                        )
                        Text(
                            text = "${state.totalInPeriod} check-ins in ${state.selectedPeriod.label.lowercase()} view",
                            style = MaterialTheme.typography.bodyMedium,
                            color = BookTrialClayDark
                        )
                    }
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedButton(
                            onClick = {
                                shareTextCsv(
                                    context,
                                    "Samyuktha Yoga Attendance (${StudioRepository.formatDisplayDate(state.selectedDate)})",
                                    viewModel.buildCsvExport()
                                )
                            },
                            colors = ButtonDefaults.outlinedButtonColors(
                                containerColor = BookTrialCardSurface,
                                contentColor = BookTrialClayDark
                            ),
                            border = BorderStroke(1.5.dp, BookTrialClay),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("attendance_export_csv_button")
                        ) {
                            Icon(Icons.Default.Download, contentDescription = "Export CSV")
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("CSV")
                        }
                        TopRightAddButton(
                            contentDescription = "Manual check-in",
                            onClick = { showManualSheet = true },
                            modifier = Modifier.testTag("attendance_manual_fab")
                        )
                    }
                }
            }

            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = state.searchQuery,
                        onValueChange = viewModel::updateSearch,
                        placeholder = { Text("Search member, visitor, or class...") },
                        leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        colors = bookTrialOutlinedFieldColors(),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("attendance_search_input")
                    )

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        OutlinedButton(
                            onClick = { showDatePicker = true },
                            colors = ButtonDefaults.outlinedButtonColors(
                                containerColor = BookTrialInputSurface,
                                contentColor = BookTrialInk
                            ),
                            border = BorderStroke(1.dp, BookTrialBorder),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("attendance_date_picker_button")
                        ) {
                            Icon(Icons.Default.CalendarMonth, contentDescription = "Choose anchor date", tint = BookTrialClay)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(StudioRepository.formatDisplayDate(state.selectedDate))
                        }

                        OutlinedButton(
                            onClick = viewModel::toggleSortOrder,
                            colors = ButtonDefaults.outlinedButtonColors(
                                containerColor = BookTrialInputSurface,
                                contentColor = BookTrialInk
                            ),
                            border = BorderStroke(1.dp, BookTrialBorder),
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("attendance_sort_button")
                        ) {
                            Icon(Icons.Default.SwapVert, contentDescription = "Toggle sort order", tint = BookTrialClay)
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(if (state.sortDescending) "Newest" else "Oldest")
                        }
                    }

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                    ) {
                        AttendancePeriod.entries.forEach { period ->
                            val selected = state.selectedPeriod == period
                            FilterChip(
                                selected = selected,
                                onClick = { viewModel.selectPeriod(period) },
                                label = { Text(period.label) },
                                colors = bookTrialFilterChipColors(),
                                border = bookTrialFilterChipBorder(selected),
                                modifier = Modifier.testTag("attendance_period_${period.name.lowercase()}")
                            )
                        }
                    }
                }
            }

            if (state.groupedLogs.isEmpty()) {
                item {
                    EmptyStateCard(
                        icon = Icons.Default.HowToReg,
                        title = "No attendance records",
                        message = "Tap + Manual Check-In to log studio attendance for this period."
                    )
                }
            } else {
                state.groupedLogs.forEach { group ->
                    item(key = "header_${group.date}") {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 6.dp)
                        ) {
                            Text(
                                text = group.displayDate,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = BookTrialInkSoft
                            )
                            StatusPill("${group.logs.size} Present", BookTrialClaySoft, BookTrialClayDark)
                        }
                    }

                    items(group.logs, key = { it.id }) { log ->
                        Card(
                            shape = RoundedCornerShape(14.dp),
                            colors = CardDefaults.cardColors(containerColor = BookTrialCardSurface),
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(1.dp, BookTrialBorder, RoundedCornerShape(14.dp))
                                .testTag("attendance_log_card_${log.id}")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp)
                            ) {
                                AvatarBadge(name = log.name, photoUri = log.photoUri, size = 42.dp)
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(log.name, style = MaterialTheme.typography.titleSmall, color = BookTrialInk)
                                    Text("${log.classType} • ${log.time}", style = MaterialTheme.typography.bodyMedium, color = BookTrialInkMuted)
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        StatusPill(
                                            text = log.type,
                                            containerColor = if (log.type == "Visitor") StatusInfoBg else BookTrialClaySoft,
                                            contentColor = if (log.type == "Visitor") StatusInfo else BookTrialClayDark
                                        )
                                        StatusPill(log.status, BookTrialOliveSoft, SageDeep)
                                    }
                                }
                                if (canDelete) {
                                    IconButton(
                                        onClick = { viewModel.deleteAttendance(log.id) },
                                        modifier = Modifier.testTag("attendance_delete_${log.id}")
                                    ) {
                                        Icon(
                                            Icons.Default.DeleteOutline,
                                            contentDescription = "Delete attendance entry",
                                            tint = BookTrialError
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(16.dp)) }
        }
    }

    if (showManualSheet) {
        ManualCheckInSheet(
            activeMembers = state.activeMembers,
            classOptions = state.availableClassNames,
            initialDate = state.selectedDate,
            onDismiss = { showManualSheet = false },
            onConfirmCheckIn = { date, classType, selectedIds, visitorName ->
                viewModel.recordManualCheckIn(date, classType, selectedIds, visitorName) { added, skipped ->
                    showManualSheet = false
                    scope.launch {
                        val formattedDate = StudioRepository.formatDisplayDate(date)
                        val msg = when {
                            added > 0 && skipped > 0 -> "Marked $added check-in(s). Skipped $skipped duplicate(s)."
                            added > 0 -> "Successfully marked $added check-in(s) for $formattedDate."
                            skipped > 0 -> "All selected entries already checked in on $formattedDate."
                            else -> "No entries recorded."
                        }
                        snackbarHostState.showSnackbar(msg)
                    }
                }
            }
        )
    }

    if (showDatePicker) {
        val pickerState = rememberDatePickerState(
            initialSelectedDateMillis = state.selectedDate.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
        )
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            colors = DatePickerDefaults.colors(containerColor = BookTrialCardSurface),
            confirmButton = {
                TextButton(
                    onClick = {
                        pickerState.selectedDateMillis?.let { millis ->
                            viewModel.setDate(Instant.ofEpochMilli(millis).atZone(ZoneOffset.UTC).toLocalDate())
                        }
                        showDatePicker = false
                    }
                ) { Text("OK", color = BookTrialClayDark) }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) { Text("Cancel", color = BookTrialClayDark) }
            }
        ) {
            DatePicker(
                state = pickerState,
                colors = DatePickerDefaults.colors(
                    containerColor = BookTrialCardSurface,
                    selectedDayContainerColor = BookTrialClay,
                    todayDateBorderColor = BookTrialClay,
                    todayContentColor = BookTrialClayDark
                )
            )
        }
    }
}
