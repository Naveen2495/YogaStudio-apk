package com.samyukthayoga.studio.ui.screens.membership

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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Autorenew
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PersonAddAlt1
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.ViewAgenda
import androidx.compose.material.icons.filled.ViewList
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.samyukthayoga.studio.data.model.MemberEntity
import com.samyukthayoga.studio.ui.components.AvatarBadge
import com.samyukthayoga.studio.ui.components.EmptyStateCard
import com.samyukthayoga.studio.ui.components.StatusPill
import com.samyukthayoga.studio.ui.theme.InkMuted
import com.samyukthayoga.studio.ui.theme.InkPrimary
import com.samyukthayoga.studio.ui.theme.InkSecondary
import com.samyukthayoga.studio.ui.theme.SagePrimary
import com.samyukthayoga.studio.ui.theme.StatusActive
import com.samyukthayoga.studio.ui.theme.StatusActiveBg
import com.samyukthayoga.studio.ui.theme.StatusDanger
import com.samyukthayoga.studio.ui.theme.StatusDangerBg
import com.samyukthayoga.studio.ui.theme.StatusWarning
import com.samyukthayoga.studio.ui.theme.StatusWarningBg
import com.samyukthayoga.studio.ui.theme.WarmBorder
import com.samyukthayoga.studio.ui.theme.WarmSandBg
import com.samyukthayoga.studio.ui.theme.WarmSurface
import com.samyukthayoga.studio.ui.theme.WarmSurfaceSubtle
import kotlinx.coroutines.launch
import java.time.LocalDate

@Composable
fun MembershipScreen(
    viewModel: MembershipViewModel,
    snackbarHostState: SnackbarHostState,
    canModify: Boolean
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()

    var editingMember by remember { mutableStateOf<MemberEntity?>(null) }
    var showCreateEditor by remember { mutableStateOf(false) }
    var showImportDialog by remember { mutableStateOf(false) }
    var renewingMember by remember { mutableStateOf<MemberEntity?>(null) }
    var deletingMember by remember { mutableStateOf<MemberEntity?>(null) }
    var attendanceLogMember by remember { mutableStateOf<MemberEntity?>(null) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(WarmSandBg)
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
                    Text("Memberships", style = MaterialTheme.typography.headlineMedium, color = InkPrimary)
                    Text("${state.tabCounts[MemberStatusTab.ALL] ?: 0} enrolled members", style = MaterialTheme.typography.bodyMedium, color = InkMuted)
                }

                if (canModify) {
                    OutlinedButton(
                        onClick = { showImportDialog = true },
                        modifier = Modifier.height(48.dp).testTag("membership_import_trials_button")
                    ) {
                        Icon(Icons.Default.PersonAddAlt1, contentDescription = "Import from trials")
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Import Trial")
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            OutlinedTextField(
                value = state.searchQuery,
                onValueChange = viewModel::updateSearch,
                placeholder = { Text("Search name, phone, or plan...") },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("membership_search_input")
            )

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState())
            ) {
                MemberStatusTab.entries.forEach { tab ->
                    val count = state.tabCounts[tab] ?: 0
                    FilterChip(
                        selected = state.selectedTab == tab,
                        onClick = { viewModel.selectTab(tab) },
                        label = { Text("${tab.label} ($count)") },
                        modifier = Modifier.testTag("membership_tab_${tab.name.lowercase()}")
                    )
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp)
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.weight(1f).horizontalScroll(rememberScrollState())
                ) {
                    MemberSortField.entries.forEach { field ->
                        val arrow = if (state.sortField == field) {
                            if (state.sortAscending) " ↑" else " ↓"
                        } else ""
                        FilterChip(
                            selected = state.sortField == field,
                            onClick = { viewModel.selectSortField(field) },
                            label = { Text("${field.label}$arrow") },
                            modifier = Modifier.testTag("membership_sort_${field.name.lowercase()}")
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                    IconButton(onClick = { viewModel.selectViewMode(MemberViewMode.TILES) }, modifier = Modifier.testTag("membership_view_tiles")) {
                        Icon(Icons.Default.ViewAgenda, contentDescription = "Tiles view", tint = if (state.viewMode == MemberViewMode.TILES) SagePrimary else InkMuted)
                    }
                    IconButton(onClick = { viewModel.selectViewMode(MemberViewMode.GRID) }, modifier = Modifier.testTag("membership_view_grid")) {
                        Icon(Icons.Default.GridView, contentDescription = "Grid view", tint = if (state.viewMode == MemberViewMode.GRID) SagePrimary else InkMuted)
                    }
                    IconButton(onClick = { viewModel.selectViewMode(MemberViewMode.LIST) }, modifier = Modifier.testTag("membership_view_list")) {
                        Icon(Icons.Default.ViewList, contentDescription = "List view", tint = if (state.viewMode == MemberViewMode.LIST) SagePrimary else InkMuted)
                    }
                }
            }

            if (state.visibleMembers.isEmpty()) {
                EmptyStateCard(
                    icon = Icons.Default.Groups,
                    title = "No members match",
                    message = "Adjust your search or status filter to view studio members."
                )
            } else {
                when (state.viewMode) {
                    MemberViewMode.GRID -> {
                        LazyVerticalGrid(
                            columns = GridCells.Adaptive(minSize = 175.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            contentPadding = PaddingValues(bottom = 84.dp),
                            modifier = Modifier.fillMaxSize()
                        ) {
                            items(state.visibleMembers, key = { it.member.id }) { item ->
                                MemberCompactGridCard(
                                    item = item,
                                    canModify = canModify,
                                    onAttendance = { attendanceLogMember = item.member },
                                    onEdit = { editingMember = item.member },
                                    onRenew = { renewingMember = item.member }
                                )
                            }
                        }
                    }

                    MemberViewMode.LIST, MemberViewMode.TILES -> {
                        LazyColumn(
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            contentPadding = PaddingValues(bottom = 84.dp),
                            modifier = Modifier.fillMaxSize()
                        ) {
                            items(state.visibleMembers, key = { it.member.id }) { item ->
                                MemberDetailCard(
                                    item = item,
                                    compactList = state.viewMode == MemberViewMode.LIST,
                                    canModify = canModify,
                                    onAttendance = { attendanceLogMember = item.member },
                                    onEdit = { editingMember = item.member },
                                    onRenew = { renewingMember = item.member },
                                    onTogglePause = { viewModel.togglePauseMember(item.member) },
                                    onDelete = { deletingMember = item.member }
                                )
                            }
                        }
                    }
                }
            }
        }

        if (canModify) {
            FloatingActionButton(
                onClick = {
                    editingMember = null
                    showCreateEditor = true
                },
                containerColor = SagePrimary,
                contentColor = WarmSurface,
                modifier = Modifier.align(Alignment.BottomEnd).padding(20.dp).testTag("membership_add_fab")
            ) {
                Icon(Icons.Default.Add, contentDescription = "Add member")
            }
        }
    }

    if (showCreateEditor || editingMember != null) {
        MemberEditorDialog(
            initialMember = editingMember,
            packages = state.packages,
            onComputeExpiry = viewModel::computeExpiryPreview,
            onDismiss = {
                showCreateEditor = false
                editingMember = null
            },
            onSave = { saved ->
                viewModel.saveMember(saved) {
                    showCreateEditor = false
                    editingMember = null
                    scope.launch { snackbarHostState.showSnackbar("Saved ${saved.name}.") }
                }
            }
        )
    }

    if (showImportDialog) {
        ImportFromTrialsDialog(
            trials = state.recentTrialsForImport,
            onDismiss = { showImportDialog = false },
            onSelectTrial = { lead ->
                showImportDialog = false
                val defaultPlan = state.packages.firstOrNull()?.name ?: "Monthly Standard"
                editingMember = MemberEntity(
                    id = "",
                    name = lead.fullName,
                    mobile = lead.mobile,
                    gender = lead.gender.ifBlank { "Female" },
                    age = lead.age,
                    plan = defaultPlan,
                    status = "Active",
                    startDate = LocalDate.now().toString(),
                    expires = "",
                    healthConditions = listOf(lead.healthCondition0, lead.healthCondition1).filter { it.isNotBlank() }.joinToString(", "),
                    yogaExperience = lead.yogaExperience,
                    preferredSlot = lead.trialTime
                )
            }
        )
    }

    renewingMember?.let { target ->
        RenewMemberDialog(
            member = target,
            packages = state.packages,
            onDismiss = { renewingMember = null },
            onConfirmRenew = { newPlan, startDate ->
                viewModel.renewMember(target, newPlan, startDate) {
                    renewingMember = null
                    scope.launch { snackbarHostState.showSnackbar("Renewed ${target.name} on $newPlan.") }
                }
            }
        )
    }

    deletingMember?.let { target ->
        AlertDialog(
            onDismissRequest = { deletingMember = null },
            title = { Text("Remove Member?") },
            text = { Text("Remove ${target.name} from the active studio directory? This cannot be undone.") },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.deleteMember(target.id)
                        deletingMember = null
                        scope.launch { snackbarHostState.showSnackbar("Removed ${target.name}.") }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = StatusDanger),
                    modifier = Modifier.testTag("member_delete_confirm_button")
                ) { Text("Delete") }
            },
            dismissButton = { TextButton(onClick = { deletingMember = null }) { Text("Cancel") } }
        )
    }

    attendanceLogMember?.let { target ->
        MemberAttendanceLogDialog(
            member = target,
            logs = viewModel.attendanceForMember(target),
            onDismiss = { attendanceLogMember = null }
        )
    }
}

@Composable
private fun MemberStatusBadge(status: String) {
    val (bg, fg) = when (status) {
        "Active" -> StatusActiveBg to StatusActive
        "Expiring Soon" -> StatusWarningBg to StatusWarning
        "Expired" -> StatusDangerBg to StatusDanger
        else -> WarmSurfaceSubtle to InkSecondary
    }
    StatusPill(status, bg, fg)
}

@Composable
private fun MemberCompactGridCard(
    item: MemberWithStatus,
    canModify: Boolean,
    onAttendance: () -> Unit,
    onEdit: () -> Unit,
    onRenew: () -> Unit
) {
    val m = item.member
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = WarmSurface),
        modifier = Modifier.fillMaxWidth().border(1.dp, WarmBorder, RoundedCornerShape(16.dp)).testTag("member_grid_card_${m.id}")
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(14.dp)) {
            AvatarBadge(name = m.name, photoUri = m.photoUri, size = 48.dp)
            Spacer(modifier = Modifier.height(8.dp))
            Text(m.name, style = MaterialTheme.typography.titleSmall, color = InkPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(m.plan, style = MaterialTheme.typography.bodySmall, color = InkMuted, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Spacer(modifier = Modifier.height(6.dp))
            MemberStatusBadge(item.computedStatus)
            Spacer(modifier = Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                IconButton(onClick = onAttendance) {
                    Icon(Icons.Default.History, contentDescription = "Attendance log", tint = SagePrimary)
                }
                if (canModify) {
                    IconButton(onClick = onEdit) {
                        Icon(Icons.Default.Edit, contentDescription = "Edit member", tint = InkSecondary)
                    }
                    IconButton(onClick = onRenew) {
                        Icon(Icons.Default.Autorenew, contentDescription = "Renew plan", tint = StatusActive)
                    }
                }
            }
        }
    }
}

@Composable
private fun MemberDetailCard(
    item: MemberWithStatus,
    compactList: Boolean,
    canModify: Boolean,
    onAttendance: () -> Unit,
    onEdit: () -> Unit,
    onRenew: () -> Unit,
    onTogglePause: () -> Unit,
    onDelete: () -> Unit
) {
    val m = item.member
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = WarmSurface),
        modifier = Modifier.fillMaxWidth().border(1.dp, WarmBorder, RoundedCornerShape(16.dp)).testTag("member_card_${m.id}")
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                AvatarBadge(name = m.name, photoUri = m.photoUri, size = if (compactList) 38.dp else 46.dp)
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(m.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, color = InkPrimary)
                    Text("${m.mobile} • ${m.plan}", style = MaterialTheme.typography.bodyMedium, color = InkMuted)
                }
                MemberStatusBadge(item.computedStatus)
            }

            if (!compactList) {
                Spacer(modifier = Modifier.height(8.dp))
                val expiryText = item.daysRemaining?.let { days ->
                    if (days >= 0) "Expires ${m.expires} ($days days left)" else "Expired on ${m.expires}"
                } ?: "Validity: ${m.expires.ifBlank { "Ongoing" }}"
                Text(text = expiryText, style = MaterialTheme.typography.bodySmall, color = InkSecondary)
                if (m.healthConditions.isNotBlank()) {
                    Text(text = "Notes: ${m.healthConditions}", style = MaterialTheme.typography.bodySmall, color = InkMuted)
                }
            }

            Spacer(modifier = Modifier.height(8.dp))
            HorizontalDivider(color = WarmBorder)
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.End,
                modifier = Modifier.fillMaxWidth()
            ) {
                TextButton(onClick = onAttendance, modifier = Modifier.testTag("member_attendance_btn_${m.id}")) {
                    Icon(Icons.Default.History, contentDescription = null)
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Log")
                }
                if (canModify) {
                    TextButton(onClick = onRenew, modifier = Modifier.testTag("member_renew_btn_${m.id}")) {
                        Icon(Icons.Default.Autorenew, contentDescription = null)
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Renew")
                    }
                    IconButton(onClick = onTogglePause, modifier = Modifier.testTag("member_pause_btn_${m.id}")) {
                        Icon(
                            imageVector = if (item.computedStatus == "Paused") Icons.Default.PlayArrow else Icons.Default.Pause,
                            contentDescription = if (item.computedStatus == "Paused") "Resume member" else "Pause member",
                            tint = StatusWarning
                        )
                    }
                    IconButton(onClick = onEdit, modifier = Modifier.testTag("member_edit_btn_${m.id}")) {
                        Icon(Icons.Default.Edit, contentDescription = "Edit member", tint = SagePrimary)
                    }
                    IconButton(onClick = onDelete, modifier = Modifier.testTag("member_delete_btn_${m.id}")) {
                        Icon(Icons.Default.DeleteOutline, contentDescription = "Delete member", tint = StatusDanger)
                    }
                }
            }
        }
    }
}
