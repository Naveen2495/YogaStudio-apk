package com.samyukthayoga.studio.ui.screens.attendance

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Event
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDefaults
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.samyukthayoga.studio.data.model.MemberEntity
import com.samyukthayoga.studio.data.repository.StudioRepository
import com.samyukthayoga.studio.ui.components.AvatarBadge
import com.samyukthayoga.studio.ui.components.bookTrialFilterChipBorder
import com.samyukthayoga.studio.ui.components.bookTrialFilterChipColors
import com.samyukthayoga.studio.ui.components.bookTrialOutlinedFieldColors
import com.samyukthayoga.studio.ui.theme.BookTrialBadgeBg
import com.samyukthayoga.studio.ui.theme.BookTrialBorder
import com.samyukthayoga.studio.ui.theme.BookTrialCardSurface
import com.samyukthayoga.studio.ui.theme.BookTrialClay
import com.samyukthayoga.studio.ui.theme.BookTrialClayDark
import com.samyukthayoga.studio.ui.theme.BookTrialClaySoft
import com.samyukthayoga.studio.ui.theme.BookTrialInk
import com.samyukthayoga.studio.ui.theme.BookTrialInkMuted
import com.samyukthayoga.studio.ui.theme.BookTrialInkSoft
import com.samyukthayoga.studio.ui.theme.BookTrialInputSurface
import com.samyukthayoga.studio.ui.theme.BookTrialOnClay
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ManualCheckInSheet(
    activeMembers: List<MemberEntity>,
    classOptions: List<String>,
    initialDate: LocalDate,
    onDismiss: () -> Unit,
    onConfirmCheckIn: (date: LocalDate, classType: String, selectedMemberIds: Set<String>, visitorName: String) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var checkInDate by remember { mutableStateOf(initialDate) }
    var selectedClass by remember { mutableStateOf(classOptions.firstOrNull() ?: "General Yoga") }
    var classDropdownExpanded by remember { mutableStateOf(false) }
    var memberSearch by remember { mutableStateOf("") }
    var selectedIds by remember { mutableStateOf(setOf<String>()) }
    var visitorName by remember { mutableStateOf("") }
    var showDatePicker by remember { mutableStateOf(false) }

    val filteredMembers = remember(activeMembers, memberSearch) {
        val q = memberSearch.trim().lowercase(Locale.ROOT)
        if (q.isEmpty()) activeMembers
        else activeMembers.filter {
            it.name.lowercase(Locale.ROOT).contains(q) || it.mobile.contains(q)
        }
    }

    val fieldColors = bookTrialOutlinedFieldColors()

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = BookTrialCardSurface
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column {
                    Text(
                        text = "Manual / Past-Date Check-In",
                        style = MaterialTheme.typography.titleLarge,
                        color = BookTrialInk
                    )
                    Text(
                        text = "Mark attendance for active members or drop-in visitors",
                        style = MaterialTheme.typography.bodyMedium,
                        color = BookTrialInkSoft
                    )
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("manual_checkin_close_button")
                ) {
                    Icon(Icons.Default.Close, contentDescription = "Close check-in sheet", tint = BookTrialInkSoft)
                }
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
            ) {
                val today = LocalDate.now()
                val isToday = checkInDate == today
                val isYesterday = checkInDate == today.minusDays(1)
                val isTwoDaysAgo = checkInDate == today.minusDays(2)

                FilterChip(
                    selected = isToday,
                    onClick = { checkInDate = today },
                    label = { Text("Today") },
                    colors = bookTrialFilterChipColors(),
                    border = bookTrialFilterChipBorder(isToday),
                    modifier = Modifier.testTag("manual_checkin_preset_today")
                )
                FilterChip(
                    selected = isYesterday,
                    onClick = { checkInDate = today.minusDays(1) },
                    label = { Text("Yesterday") },
                    colors = bookTrialFilterChipColors(),
                    border = bookTrialFilterChipBorder(isYesterday),
                    modifier = Modifier.testTag("manual_checkin_preset_yesterday")
                )
                FilterChip(
                    selected = isTwoDaysAgo,
                    onClick = { checkInDate = today.minusDays(2) },
                    label = { Text("2 Days Ago") },
                    colors = bookTrialFilterChipColors(),
                    border = bookTrialFilterChipBorder(isTwoDaysAgo),
                    modifier = Modifier.testTag("manual_checkin_preset_2days")
                )
                OutlinedButton(
                    onClick = { showDatePicker = true },
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = BookTrialInputSurface,
                        contentColor = BookTrialClayDark
                    ),
                    border = BorderStroke(1.dp, BookTrialClay),
                    modifier = Modifier
                        .height(36.dp)
                        .testTag("manual_checkin_pick_date_button")
                ) {
                    Icon(Icons.Default.Event, contentDescription = null)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(StudioRepository.formatDisplayDate(checkInDate))
                }
            }

            Box(modifier = Modifier.fillMaxWidth()) {
                OutlinedTextField(
                    value = selectedClass,
                    onValueChange = {},
                    readOnly = true,
                    label = { Text("Session / Class") },
                    trailingIcon = { Icon(Icons.Default.ArrowDropDown, contentDescription = "Select class") },
                    colors = fieldColors,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("manual_checkin_class_selector")
                )
                Box(modifier = Modifier.matchParentSize().clickable { classDropdownExpanded = true })
                DropdownMenu(
                    expanded = classDropdownExpanded,
                    onDismissRequest = { classDropdownExpanded = false },
                    modifier = Modifier.background(BookTrialCardSurface)
                ) {
                    classOptions.forEach { className ->
                        DropdownMenuItem(
                            text = { Text(className, color = BookTrialInk) },
                            onClick = {
                                selectedClass = className
                                classDropdownExpanded = false
                            }
                        )
                    }
                }
            }

            OutlinedTextField(
                value = memberSearch,
                onValueChange = { memberSearch = it },
                label = { Text("Search active members (${selectedIds.size} selected)") },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                singleLine = true,
                colors = fieldColors,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("manual_checkin_member_search")
            )

            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 120.dp, max = 220.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(BookTrialBadgeBg)
                    .border(1.dp, BookTrialBorder, RoundedCornerShape(12.dp))
                    .padding(8.dp)
            ) {
                if (filteredMembers.isEmpty()) {
                    item {
                        Text(
                            text = "No matching active members.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = BookTrialInkMuted,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                } else {
                    items(filteredMembers, key = { it.id }) { member ->
                        val checked = member.id in selectedIds
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (checked) BookTrialClaySoft else BookTrialInputSurface)
                                .clickable {
                                    selectedIds = if (checked) selectedIds - member.id else selectedIds + member.id
                                }
                                .padding(horizontal = 10.dp, vertical = 8.dp)
                                .testTag("manual_checkin_member_${member.id}")
                        ) {
                            Checkbox(
                                checked = checked,
                                onCheckedChange = {
                                    selectedIds = if (checked) selectedIds - member.id else selectedIds + member.id
                                },
                                colors = CheckboxDefaults.colors(
                                    checkedColor = BookTrialClay,
                                    checkmarkColor = BookTrialOnClay,
                                    uncheckedColor = BookTrialInkSoft
                                )
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            AvatarBadge(name = member.name, photoUri = member.photoUri, size = 34.dp)
                            Spacer(modifier = Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(member.name, style = MaterialTheme.typography.titleSmall, color = BookTrialInk)
                                Text("${member.plan} • ${member.mobile}", style = MaterialTheme.typography.bodySmall, color = BookTrialInkMuted)
                            }
                        }
                    }
                }
            }

            HorizontalDivider(color = BookTrialBorder)

            OutlinedTextField(
                value = visitorName,
                onValueChange = { visitorName = it },
                label = { Text("Or Drop-In Visitor Name (Optional)") },
                singleLine = true,
                colors = fieldColors,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("manual_checkin_visitor_input")
            )

            val totalToLog = selectedIds.size + if (visitorName.trim().isNotEmpty()) 1 else 0
            Button(
                enabled = totalToLog > 0,
                onClick = { onConfirmCheckIn(checkInDate, selectedClass, selectedIds, visitorName) },
                colors = ButtonDefaults.buttonColors(containerColor = BookTrialClay, contentColor = BookTrialOnClay),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("manual_checkin_submit_button")
            ) {
                Icon(Icons.Default.Check, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = if (totalToLog > 0) "Mark $totalToLog Check-In(s)" else "Select Member or Enter Visitor",
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }

    if (showDatePicker) {
        val datePickerState = rememberDatePickerState(
            initialSelectedDateMillis = checkInDate.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
        )
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            colors = DatePickerDefaults.colors(containerColor = BookTrialCardSurface),
            confirmButton = {
                TextButton(
                    onClick = {
                        datePickerState.selectedDateMillis?.let { millis ->
                            checkInDate = Instant.ofEpochMilli(millis).atZone(ZoneOffset.UTC).toLocalDate()
                        }
                        showDatePicker = false
                    }
                ) { Text("Select", color = BookTrialClayDark) }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) { Text("Cancel", color = BookTrialClayDark) }
            }
        ) {
            DatePicker(
                state = datePickerState,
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
