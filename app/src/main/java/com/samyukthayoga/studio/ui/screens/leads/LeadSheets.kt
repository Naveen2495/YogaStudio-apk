package com.samyukthayoga.studio.ui.screens.leads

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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.samyukthayoga.studio.data.model.LeadEntity
import com.samyukthayoga.studio.data.repository.ExternalLeadsDbStatus
import com.samyukthayoga.studio.data.repository.StudioRepository
import com.samyukthayoga.studio.ui.components.StatusPill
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
import com.samyukthayoga.studio.ui.theme.BookTrialInputSurface
import com.samyukthayoga.studio.ui.theme.BookTrialOlive
import com.samyukthayoga.studio.ui.theme.BookTrialOliveSoft
import com.samyukthayoga.studio.ui.theme.BookTrialOnClay
import com.samyukthayoga.studio.ui.theme.SageDeep
import com.samyukthayoga.studio.ui.theme.StatusDangerBg
import com.samyukthayoga.studio.ui.theme.StatusInfo
import com.samyukthayoga.studio.ui.theme.StatusInfoBg
import java.time.LocalDate

@Composable
fun AddTrialLeadDialog(
    onDismiss: () -> Unit,
    onSave: (LeadEntity) -> Unit
) {
    var firstName by remember { mutableStateOf("") }
    var lastName by remember { mutableStateOf("") }
    var mobile by remember { mutableStateOf("") }
    var gender by remember { mutableStateOf("Female") }
    var trialDate by remember { mutableStateOf(StudioRepository.formatDisplayDate(LocalDate.now())) }
    var trialTime by remember { mutableStateOf("07:00 AM") }
    var experience by remember { mutableStateOf("Beginner") }
    var healthNote by remember { mutableStateOf("") }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    val fieldColors = bookTrialOutlinedFieldColors()

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = BookTrialCardSurface,
        titleContentColor = BookTrialInk,
        textContentColor = BookTrialInkSoft,
        title = { Text("Add Trial Lead") },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth().heightIn(max = 420.dp).verticalScroll(rememberScrollState())
            ) {
                errorMsg?.let { Text(it, color = BookTrialError, style = MaterialTheme.typography.bodySmall) }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = firstName,
                        onValueChange = { firstName = it },
                        label = { Text("First Name *") },
                        singleLine = true,
                        colors = fieldColors,
                        modifier = Modifier.weight(1f).testTag("add_lead_first_name")
                    )
                    OutlinedTextField(
                        value = lastName,
                        onValueChange = { lastName = it },
                        label = { Text("Last Name") },
                        singleLine = true,
                        colors = fieldColors,
                        modifier = Modifier.weight(1f)
                    )
                }

                OutlinedTextField(
                    value = mobile,
                    onValueChange = { mobile = it },
                    label = { Text("Mobile Number *") },
                    singleLine = true,
                    colors = fieldColors,
                    modifier = Modifier.fillMaxWidth().testTag("add_lead_mobile")
                )

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("Female", "Male", "Other").forEach { g ->
                        val selected = gender == g
                        FilterChip(
                            selected = selected,
                            onClick = { gender = g },
                            label = { Text(g) },
                            colors = bookTrialFilterChipColors(),
                            border = bookTrialFilterChipBorder(selected)
                        )
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = trialDate,
                        onValueChange = { trialDate = it },
                        label = { Text("Trial Date (DD-MM-YYYY)") },
                        singleLine = true,
                        colors = fieldColors,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = trialTime,
                        onValueChange = { trialTime = it },
                        label = { Text("Time Slot") },
                        singleLine = true,
                        colors = fieldColors,
                        modifier = Modifier.weight(1f)
                    )
                }

                OutlinedTextField(
                    value = experience,
                    onValueChange = { experience = it },
                    label = { Text("Yoga Experience") },
                    singleLine = true,
                    colors = fieldColors,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = healthNote,
                    onValueChange = { healthNote = it },
                    label = { Text("Health Conditions / Notes") },
                    colors = fieldColors,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (firstName.trim().isEmpty() || mobile.trim().isEmpty()) {
                        errorMsg = "First name and mobile number are required."
                        return@Button
                    }
                    val nowId = System.currentTimeMillis()
                    onSave(
                        LeadEntity(
                            id = "",
                            firstName = firstName.trim(),
                            lastName = lastName.trim(),
                            mobile = mobile.trim(),
                            gender = gender,
                            trialDate = trialDate.trim(),
                            trialTime = trialTime.trim(),
                            yogaExperience = experience.trim().ifBlank { "Beginner" },
                            healthCondition0 = healthNote.trim(),
                            status = "Pending",
                            bookingId = "TR-${nowId % 100000}",
                            passNumber = "EX${(1000..9999).random()}",
                            source = "Staff Entry"
                        )
                    )
                },
                colors = ButtonDefaults.buttonColors(containerColor = BookTrialClay, contentColor = BookTrialOnClay),
                modifier = Modifier.testTag("add_lead_save_button")
            ) { Text("Add Lead") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel", color = BookTrialClayDark) } }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LeadDetailSheet(
    lead: LeadEntity,
    onDismiss: () -> Unit,
    onStatusChange: (String) -> Unit,
    onAddNote: (category: String, text: String, followUpDate: String?) -> Unit,
    onToggleNoteCompleted: (noteId: String) -> Unit,
    onDeleteNote: (noteId: String) -> Unit,
    onConvertToMember: () -> Unit,
    onDeleteLead: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var selectedTab by remember { mutableIntStateOf(0) }
    var statusExpanded by remember { mutableStateOf(false) }

    var noteCategory by remember { mutableStateOf("Call") }
    var noteText by remember { mutableStateOf("") }
    var followUpDate by remember { mutableStateOf("") }
    val fieldColors = bookTrialOutlinedFieldColors()

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = BookTrialCardSurface
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp).padding(bottom = 28.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(lead.fullName, style = MaterialTheme.typography.titleLarge, color = BookTrialInk)
                    Text("${lead.mobile} • ${lead.source}", style = MaterialTheme.typography.bodyMedium, color = BookTrialInkSoft)
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Default.Close, contentDescription = "Close lead details", tint = BookTrialInkSoft)
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            TabRow(
                selectedTabIndex = selectedTab,
                containerColor = BookTrialCardSurface,
                contentColor = BookTrialClayDark,
                indicator = { tabPositions ->
                    if (selectedTab < tabPositions.size) {
                        TabRowDefaults.SecondaryIndicator(
                            modifier = Modifier.tabIndicatorOffset(tabPositions[selectedTab]),
                            color = BookTrialClay
                        )
                    }
                }
            ) {
                Tab(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    selectedContentColor = BookTrialClayDark,
                    unselectedContentColor = BookTrialInkMuted,
                    text = { Text("Profile") },
                    modifier = Modifier.testTag("lead_detail_tab_profile")
                )
                Tab(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    selectedContentColor = BookTrialClayDark,
                    unselectedContentColor = BookTrialInkMuted,
                    text = { Text("Follow-Up (${lead.notes.size})") },
                    modifier = Modifier.testTag("lead_detail_tab_notes")
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            if (selectedTab == 0) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth().heightIn(max = 420.dp).verticalScroll(rememberScrollState())
                ) {
                    Box(modifier = Modifier.fillMaxWidth()) {
                        OutlinedTextField(
                            value = lead.status,
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("Lead Status") },
                            trailingIcon = { Icon(Icons.Default.ArrowDropDown, contentDescription = null) },
                            colors = fieldColors,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Box(modifier = Modifier.matchParentSize().clickable { statusExpanded = true })
                        DropdownMenu(
                            expanded = statusExpanded,
                            onDismissRequest = { statusExpanded = false },
                            modifier = Modifier.background(BookTrialCardSurface)
                        ) {
                            LeadsViewModel.LEAD_STATUSES.forEach { st ->
                                DropdownMenuItem(
                                    text = { Text(st, color = BookTrialInk) },
                                    onClick = {
                                        onStatusChange(st)
                                        statusExpanded = false
                                    }
                                )
                            }
                        }
                    }

                    LeadProfileRow("Trial Date & Slot", "${StudioRepository.formatDisplayDate(lead.trialDate)} • ${lead.trialTime.ifBlank { "TBD" }}")
                    LeadProfileRow("Gender / Age / Weight", "${lead.gender} • Age ${lead.age.ifBlank { "-" }} • ${lead.bodyWeight.ifBlank { "-" }} kg")
                    LeadProfileRow("Experience", lead.yogaExperience.ifBlank { "Beginner" })
                    LeadProfileRow("Yoga Mat", lead.hasYogaMat.ifBlank { "Not specified" })
                    val health = listOf(lead.healthCondition0, lead.healthCondition1).filter { it.isNotBlank() }.joinToString(", ")
                    LeadProfileRow("Health Notes", health.ifBlank { "None reported" })
                    LeadProfileRow("Booking / Pass ID", "${lead.bookingId.ifBlank { "-" }} / ${lead.passNumber.ifBlank { "-" }}")

                    Spacer(modifier = Modifier.height(6.dp))

                    Button(
                        onClick = onConvertToMember,
                        colors = ButtonDefaults.buttonColors(containerColor = BookTrialClay, contentColor = BookTrialOnClay),
                        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("lead_convert_member_button")
                    ) {
                        Icon(Icons.Default.PersonAdd, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Add as Active Member")
                    }

                    OutlinedButton(
                        onClick = onDeleteLead,
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = BookTrialError),
                        border = BorderStroke(1.dp, BookTrialError.copy(alpha = 0.5f)),
                        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("lead_delete_sheet_button")
                    ) {
                        Icon(Icons.Default.DeleteOutline, contentDescription = null, tint = BookTrialError)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Delete Lead", color = BookTrialError)
                    }
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState())
                    ) {
                        listOf("Call", "WhatsApp", "Trial Follow-Up", "General").forEach { cat ->
                            val selected = noteCategory == cat
                            FilterChip(
                                selected = selected,
                                onClick = { noteCategory = cat },
                                label = { Text(cat) },
                                colors = bookTrialFilterChipColors(),
                                border = bookTrialFilterChipBorder(selected)
                            )
                        }
                    }

                    OutlinedTextField(
                        value = noteText,
                        onValueChange = { noteText = it },
                        label = { Text("Add follow-up note...") },
                        colors = fieldColors,
                        modifier = Modifier.fillMaxWidth().testTag("lead_note_input")
                    )

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        OutlinedTextField(
                            value = followUpDate,
                            onValueChange = { followUpDate = it },
                            label = { Text("Follow-up DD-MM-YYYY (Opt)") },
                            singleLine = true,
                            colors = fieldColors,
                            modifier = Modifier.weight(1f)
                        )
                        Button(
                            onClick = {
                                onAddNote(noteCategory, noteText, followUpDate)
                                noteText = ""
                                followUpDate = ""
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = BookTrialClay, contentColor = BookTrialOnClay),
                            modifier = Modifier.height(54.dp).testTag("lead_add_note_button")
                        ) {
                            Icon(Icons.Default.Add, contentDescription = "Add note")
                        }
                    }

                    HorizontalDivider(color = BookTrialBorder)

                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth().heightIn(max = 260.dp)
                    ) {
                        if (lead.notes.isEmpty()) {
                            item {
                                Text("No follow-up notes logged yet.", style = MaterialTheme.typography.bodyMedium, color = BookTrialInkMuted, modifier = Modifier.padding(vertical = 12.dp))
                            }
                        } else {
                            items(lead.notes, key = { it.id }) { note ->
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(BookTrialInputSurface)
                                        .border(1.dp, BookTrialBorder, RoundedCornerShape(12.dp))
                                        .padding(10.dp)
                                ) {
                                    IconButton(onClick = { onToggleNoteCompleted(note.id) }) {
                                        Icon(
                                            imageVector = if (note.completed) Icons.Default.CheckCircle else Icons.Default.RadioButtonUnchecked,
                                            contentDescription = "Toggle note done",
                                            tint = if (note.completed) BookTrialOlive else BookTrialInkMuted
                                        )
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            StatusPill(note.category, BookTrialClaySoft, BookTrialClayDark)
                                            note.followUpDate?.takeIf { it.isNotBlank() }?.let { d ->
                                                StatusPill("Due ${StudioRepository.formatDisplayDate(d)}", BookTrialBadgeBg, BookTrialInkSoft)
                                            }
                                        }
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text(
                                            text = note.text,
                                            style = MaterialTheme.typography.bodyMedium,
                                            textDecoration = if (note.completed) TextDecoration.LineThrough else TextDecoration.None,
                                            color = BookTrialInk
                                        )
                                        Text(StudioRepository.formatDisplayDate(note.timestamp), style = MaterialTheme.typography.labelSmall, color = BookTrialInkMuted)
                                    }
                                    IconButton(onClick = { onDeleteNote(note.id) }) {
                                        Icon(Icons.Default.DeleteOutline, contentDescription = "Delete note", tint = BookTrialError)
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

@Composable
private fun LeadProfileRow(label: String, value: String) {
    Row(
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(BookTrialInputSurface)
            .border(1.dp, BookTrialBorder, RoundedCornerShape(10.dp))
            .padding(horizontal = 12.dp, vertical = 10.dp)
    ) {
        Text(text = label, style = MaterialTheme.typography.bodySmall, color = BookTrialInkMuted)
        Spacer(modifier = Modifier.width(12.dp))
        Text(text = value, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium, color = BookTrialInk)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TrialSourceConfigSheet(
    externalDbStatus: ExternalLeadsDbStatus,
    externalProjectId: String,
    externalApiKey: String,
    externalDatabaseId: String,
    externalCollection: String,
    bookingUrl: String,
    feedUrl: String,
    isSyncing: Boolean,
    syncNotice: String?,
    syncNoticeIsError: Boolean,
    onDismiss: () -> Unit,
    onSaveAndTestExternalDb: (projectId: String, apiKey: String, databaseId: String, collectionName: String) -> Unit,
    onAutoDetectExternalDb: (bookingUrl: String) -> Unit,
    onOpenUrl: (String) -> Unit,
    onShareUrl: (String) -> Unit,
    onSaveAndSync: (bookingUrl: String, feedUrl: String) -> Unit,
    onSaveOnly: (bookingUrl: String, feedUrl: String) -> Unit,
    onImportFileClick: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var editableProjectId by remember(externalProjectId) { mutableStateOf(externalProjectId) }
    var editableApiKey by remember(externalApiKey) { mutableStateOf(externalApiKey) }
    var editableDatabaseId by remember(externalDatabaseId) { mutableStateOf(externalDatabaseId) }
    var editableCollection by remember(externalCollection) { mutableStateOf(externalCollection) }
    var editableBookingUrl by remember(bookingUrl) { mutableStateOf(bookingUrl) }
    var editableFeedUrl by remember(feedUrl) { mutableStateOf(feedUrl) }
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
                .verticalScroll(rememberScrollState())
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Trial Leads Link & Sync",
                        style = MaterialTheme.typography.titleLarge,
                        color = BookTrialInk
                    )
                    Text(
                        text = "Connect Firestore trial_bookings & booking link",
                        style = MaterialTheme.typography.bodySmall,
                        color = BookTrialInkSoft
                    )
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Default.Close, contentDescription = "Close trial source settings", tint = BookTrialInkSoft)
                }
            }

            // External Firestore Database section
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(BookTrialBadgeBg)
                    .border(1.dp, BookTrialBorder, RoundedCornerShape(14.dp))
                    .padding(12.dp)
            ) {
                Text(
                    text = "External Firestore Database (trial_bookings)",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = BookTrialInk
                )

                val (statusBg, statusBorder, statusFg, statusText) = when (externalDbStatus) {
                    is ExternalLeadsDbStatus.Connected -> QuadStatus(
                        bg = BookTrialOliveSoft,
                        border = BookTrialOlive.copy(alpha = 0.45f),
                        fg = SageDeep,
                        text = "Connected • ${externalDbStatus.leadCount} booking(s) in ${externalDbStatus.collectionName} (${externalDbStatus.projectId})"
                    )
                    is ExternalLeadsDbStatus.Connecting -> QuadStatus(
                        bg = StatusInfoBg,
                        border = StatusInfo.copy(alpha = 0.35f),
                        fg = StatusInfo,
                        text = "Connecting to ${externalDbStatus.databaseId} (${externalDbStatus.collectionName})..."
                    )
                    is ExternalLeadsDbStatus.Error -> QuadStatus(
                        bg = StatusDangerBg,
                        border = BookTrialError.copy(alpha = 0.35f),
                        fg = BookTrialError,
                        text = "${externalDbStatus.code}: ${externalDbStatus.message}"
                    )
                    ExternalLeadsDbStatus.NotConfigured -> QuadStatus(
                        bg = BookTrialInputSurface,
                        border = BookTrialBorder,
                        fg = BookTrialInkSoft,
                        text = "Ready to connect to Firestore trial_bookings."
                    )
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(statusBg)
                        .border(1.dp, statusBorder, RoundedCornerShape(10.dp))
                        .padding(10.dp)
                        .testTag("trial_db_status_banner")
                ) {
                    Text(
                        text = statusText,
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Medium,
                        color = statusFg
                    )
                }

                OutlinedTextField(
                    value = editableDatabaseId,
                    onValueChange = { editableDatabaseId = it },
                    label = { Text("Database ID") },
                    singleLine = true,
                    colors = fieldColors,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("trial_db_id_input")
                )

                OutlinedTextField(
                    value = editableCollection,
                    onValueChange = { editableCollection = it },
                    label = { Text("Collection Name") },
                    singleLine = true,
                    colors = fieldColors,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("trial_db_collection_input")
                )

                OutlinedTextField(
                    value = editableProjectId,
                    onValueChange = { editableProjectId = it },
                    label = { Text("Firebase Project ID (or paste config JSON)") },
                    placeholder = { Text("project-xxxx or firebase-applet-config.json") },
                    singleLine = true,
                    colors = fieldColors,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("trial_db_project_id_input")
                )

                OutlinedTextField(
                    value = editableApiKey,
                    onValueChange = { editableApiKey = it },
                    label = { Text("Web API Key (optional, only if separate project)") },
                    placeholder = { Text("Optional secondary project API key") },
                    singleLine = true,
                    colors = fieldColors,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("trial_db_api_key_input")
                )

                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    OutlinedButton(
                        onClick = { onAutoDetectExternalDb(editableBookingUrl) },
                        enabled = !isSyncing,
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = BookTrialInputSurface,
                            contentColor = BookTrialClayDark
                        ),
                        border = BorderStroke(1.dp, BookTrialClay),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("trial_db_autodetect_button")
                    ) {
                        Text(if (isSyncing) "Detecting..." else "Auto-Detect")
                    }
                    Button(
                        onClick = {
                            onSaveAndTestExternalDb(
                                editableProjectId,
                                editableApiKey,
                                editableDatabaseId,
                                editableCollection
                            )
                        },
                        enabled = !isSyncing,
                        colors = ButtonDefaults.buttonColors(containerColor = BookTrialClay, contentColor = BookTrialOnClay),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("trial_db_save_test_button")
                    ) {
                        Text(if (isSyncing) "Testing..." else "Save & Test DB")
                    }
                }
            }

            HorizontalDivider(color = BookTrialBorder)

            OutlinedTextField(
                value = editableBookingUrl,
                onValueChange = { editableBookingUrl = it },
                label = { Text("Trial Booking Page URL") },
                singleLine = true,
                colors = fieldColors,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("trial_booking_url_input")
            )

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedButton(
                    onClick = { onOpenUrl(editableBookingUrl) },
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = BookTrialInputSurface,
                        contentColor = BookTrialClayDark
                    ),
                    border = BorderStroke(1.dp, BookTrialBorder),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("trial_source_open_button")
                ) {
                    Text("Open Page")
                }
                OutlinedButton(
                    onClick = { onShareUrl(editableBookingUrl) },
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = BookTrialInputSurface,
                        contentColor = BookTrialClayDark
                    ),
                    border = BorderStroke(1.dp, BookTrialBorder),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("trial_source_share_button")
                ) {
                    Text("Share Link")
                }
            }

            HorizontalDivider(color = BookTrialBorder)

            OutlinedTextField(
                value = editableFeedUrl,
                onValueChange = { editableFeedUrl = it },
                label = { Text("Leads Feed URL (CSV / JSON) — Optional") },
                placeholder = { Text("https://... Zoho / Google Sheet CSV or JSON endpoint") },
                singleLine = true,
                colors = fieldColors,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("trial_feed_url_input")
            )

            Text(
                text = "Optionally paste a CSV/JSON export feed URL from your booking form backend, or import an exported CSV/JSON file below.",
                style = MaterialTheme.typography.bodySmall,
                color = BookTrialInkMuted
            )

            if (!syncNotice.isNullOrBlank()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (syncNoticeIsError) StatusDangerBg else BookTrialClaySoft)
                        .border(
                            1.dp,
                            if (syncNoticeIsError) BookTrialError.copy(alpha = 0.35f) else BookTrialClay.copy(alpha = 0.35f),
                            RoundedCornerShape(12.dp)
                        )
                        .padding(12.dp)
                ) {
                    Text(
                        text = syncNotice,
                        style = MaterialTheme.typography.bodySmall,
                        color = if (syncNoticeIsError) BookTrialError else BookTrialInk
                    )
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedButton(
                    onClick = { onSaveOnly(editableBookingUrl, editableFeedUrl) },
                    enabled = !isSyncing,
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = BookTrialInputSurface,
                        contentColor = BookTrialClayDark
                    ),
                    border = BorderStroke(1.dp, BookTrialClay),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("trial_source_save_button")
                ) {
                    Text("Save Link")
                }
                Button(
                    onClick = { onSaveAndSync(editableBookingUrl, editableFeedUrl) },
                    enabled = !isSyncing,
                    colors = ButtonDefaults.buttonColors(containerColor = BookTrialClay, contentColor = BookTrialOnClay),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("trial_source_sync_button")
                ) {
                    Text(if (isSyncing) "Checking..." else "Save & Sync")
                }
            }

            OutlinedButton(
                onClick = onImportFileClick,
                enabled = !isSyncing,
                colors = ButtonDefaults.outlinedButtonColors(
                    containerColor = BookTrialInputSurface,
                    contentColor = BookTrialClayDark
                ),
                border = BorderStroke(1.dp, BookTrialBorder),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("trial_source_import_file_button")
            ) {
                Text("Import Leads CSV / JSON File")
            }
        }
    }
}

private data class QuadStatus(
    val bg: androidx.compose.ui.graphics.Color,
    val border: androidx.compose.ui.graphics.Color,
    val fg: androidx.compose.ui.graphics.Color,
    val text: String
)

