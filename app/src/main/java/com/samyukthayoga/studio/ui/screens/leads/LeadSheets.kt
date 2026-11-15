package com.samyukthayoga.studio.ui.screens.leads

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
import com.samyukthayoga.studio.ui.components.StatusPill
import com.samyukthayoga.studio.ui.theme.InkMuted
import com.samyukthayoga.studio.ui.theme.InkPrimary
import com.samyukthayoga.studio.ui.theme.InkSecondary
import com.samyukthayoga.studio.ui.theme.SagePrimary
import com.samyukthayoga.studio.ui.theme.SageSoft
import com.samyukthayoga.studio.ui.theme.StatusActive
import com.samyukthayoga.studio.ui.theme.StatusDanger
import com.samyukthayoga.studio.ui.theme.WarmBorder
import com.samyukthayoga.studio.ui.theme.WarmSurface
import com.samyukthayoga.studio.ui.theme.WarmSurfaceSubtle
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
    var trialDate by remember { mutableStateOf(LocalDate.now().toString()) }
    var trialTime by remember { mutableStateOf("07:00 AM") }
    var experience by remember { mutableStateOf("Beginner") }
    var healthNote by remember { mutableStateOf("") }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add Trial Lead") },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth().heightIn(max = 420.dp).verticalScroll(rememberScrollState())
            ) {
                errorMsg?.let { Text(it, color = StatusDanger, style = MaterialTheme.typography.bodySmall) }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = firstName,
                        onValueChange = { firstName = it },
                        label = { Text("First Name *") },
                        singleLine = true,
                        modifier = Modifier.weight(1f).testTag("add_lead_first_name")
                    )
                    OutlinedTextField(
                        value = lastName,
                        onValueChange = { lastName = it },
                        label = { Text("Last Name") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }

                OutlinedTextField(
                    value = mobile,
                    onValueChange = { mobile = it },
                    label = { Text("Mobile Number *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("add_lead_mobile")
                )

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("Female", "Male", "Other").forEach { g ->
                        FilterChip(selected = gender == g, onClick = { gender = g }, label = { Text(g) })
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = trialDate,
                        onValueChange = { trialDate = it },
                        label = { Text("Trial Date (YYYY-MM-DD)") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = trialTime,
                        onValueChange = { trialTime = it },
                        label = { Text("Time Slot") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }

                OutlinedTextField(
                    value = experience,
                    onValueChange = { experience = it },
                    label = { Text("Yoga Experience") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = healthNote,
                    onValueChange = { healthNote = it },
                    label = { Text("Health Conditions / Notes") },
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
                colors = ButtonDefaults.buttonColors(containerColor = SagePrimary),
                modifier = Modifier.testTag("add_lead_save_button")
            ) { Text("Add Lead") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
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

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = WarmSurface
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
                    Text(lead.fullName, style = MaterialTheme.typography.titleLarge, color = InkPrimary)
                    Text("${lead.mobile} • ${lead.source}", style = MaterialTheme.typography.bodyMedium, color = InkMuted)
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Default.Close, contentDescription = "Close lead details")
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            TabRow(selectedTabIndex = selectedTab, containerColor = WarmSurface) {
                Tab(selected = selectedTab == 0, onClick = { selectedTab = 0 }, text = { Text("Profile") }, modifier = Modifier.testTag("lead_detail_tab_profile"))
                Tab(selected = selectedTab == 1, onClick = { selectedTab = 1 }, text = { Text("Follow-Up (${lead.notes.size})") }, modifier = Modifier.testTag("lead_detail_tab_notes"))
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
                            modifier = Modifier.fillMaxWidth()
                        )
                        Box(modifier = Modifier.matchParentSize().clickable { statusExpanded = true })
                        DropdownMenu(expanded = statusExpanded, onDismissRequest = { statusExpanded = false }) {
                            LeadsViewModel.LEAD_STATUSES.forEach { st ->
                                DropdownMenuItem(
                                    text = { Text(st) },
                                    onClick = {
                                        onStatusChange(st)
                                        statusExpanded = false
                                    }
                                )
                            }
                        }
                    }

                    LeadProfileRow("Trial Date & Slot", "${lead.trialDate} • ${lead.trialTime.ifBlank { "TBD" }}")
                    LeadProfileRow("Gender / Age / Weight", "${lead.gender} • Age ${lead.age.ifBlank { "-" }} • ${lead.bodyWeight.ifBlank { "-" }} kg")
                    LeadProfileRow("Experience", lead.yogaExperience.ifBlank { "Beginner" })
                    LeadProfileRow("Yoga Mat", lead.hasYogaMat.ifBlank { "Not specified" })
                    val health = listOf(lead.healthCondition0, lead.healthCondition1).filter { it.isNotBlank() }.joinToString(", ")
                    LeadProfileRow("Health Notes", health.ifBlank { "None reported" })
                    LeadProfileRow("Booking / Pass ID", "${lead.bookingId.ifBlank { "-" }} / ${lead.passNumber.ifBlank { "-" }}")

                    Spacer(modifier = Modifier.height(6.dp))

                    Button(
                        onClick = onConvertToMember,
                        colors = ButtonDefaults.buttonColors(containerColor = SagePrimary),
                        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("lead_convert_member_button")
                    ) {
                        Icon(Icons.Default.PersonAdd, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Add as Active Member")
                    }

                    OutlinedButton(
                        onClick = onDeleteLead,
                        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("lead_delete_sheet_button")
                    ) {
                        Icon(Icons.Default.DeleteOutline, contentDescription = null, tint = StatusDanger)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Delete Lead", color = StatusDanger)
                    }
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState())
                    ) {
                        listOf("Call", "WhatsApp", "Trial Follow-Up", "General").forEach { cat ->
                            FilterChip(selected = noteCategory == cat, onClick = { noteCategory = cat }, label = { Text(cat) })
                        }
                    }

                    OutlinedTextField(
                        value = noteText,
                        onValueChange = { noteText = it },
                        label = { Text("Add follow-up note...") },
                        modifier = Modifier.fillMaxWidth().testTag("lead_note_input")
                    )

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        OutlinedTextField(
                            value = followUpDate,
                            onValueChange = { followUpDate = it },
                            label = { Text("Follow-up YYYY-MM-DD (Opt)") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        Button(
                            onClick = {
                                onAddNote(noteCategory, noteText, followUpDate)
                                noteText = ""
                                followUpDate = ""
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = SagePrimary),
                            modifier = Modifier.height(54.dp).testTag("lead_add_note_button")
                        ) {
                            Icon(Icons.Default.Add, contentDescription = "Add note")
                        }
                    }

                    HorizontalDivider(color = WarmBorder)

                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth().heightIn(max = 260.dp)
                    ) {
                        if (lead.notes.isEmpty()) {
                            item {
                                Text("No follow-up notes logged yet.", style = MaterialTheme.typography.bodyMedium, color = InkMuted, modifier = Modifier.padding(vertical = 12.dp))
                            }
                        } else {
                            items(lead.notes, key = { it.id }) { note ->
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(WarmSurfaceSubtle).padding(10.dp)
                                ) {
                                    IconButton(onClick = { onToggleNoteCompleted(note.id) }) {
                                        Icon(
                                            imageVector = if (note.completed) Icons.Default.CheckCircle else Icons.Default.RadioButtonUnchecked,
                                            contentDescription = "Toggle note done",
                                            tint = if (note.completed) StatusActive else InkMuted
                                        )
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            StatusPill(note.category, SageSoft, SagePrimary)
                                            note.followUpDate?.let { d -> StatusPill("Due $d", WarmSurface, InkSecondary) }
                                        }
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text(
                                            text = note.text,
                                            style = MaterialTheme.typography.bodyMedium,
                                            textDecoration = if (note.completed) TextDecoration.LineThrough else TextDecoration.None,
                                            color = InkPrimary
                                        )
                                        Text(note.timestamp, style = MaterialTheme.typography.labelSmall, color = InkMuted)
                                    }
                                    IconButton(onClick = { onDeleteNote(note.id) }) {
                                        Icon(Icons.Default.DeleteOutline, contentDescription = "Delete note", tint = StatusDanger)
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
            .background(WarmSurfaceSubtle)
            .border(1.dp, WarmBorder, RoundedCornerShape(10.dp))
            .padding(horizontal = 12.dp, vertical = 10.dp)
    ) {
        Text(text = label, style = MaterialTheme.typography.bodySmall, color = InkMuted)
        Spacer(modifier = Modifier.width(12.dp))
        Text(text = value, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium, color = InkPrimary)
    }
}
