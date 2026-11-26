package com.samyukthayoga.studio.ui.screens.membership

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Autorenew
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PersonAddAlt1
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.samyukthayoga.studio.R
import com.samyukthayoga.studio.data.model.MemberEntity
import com.samyukthayoga.studio.data.repository.StudioRepository
import com.samyukthayoga.studio.ui.components.AvatarBadge
import com.samyukthayoga.studio.ui.components.EmptyStateCard
import com.samyukthayoga.studio.ui.components.StatusPill
import com.samyukthayoga.studio.ui.components.TopRightAddButton
import com.samyukthayoga.studio.ui.theme.BookTrialBadgeBg
import com.samyukthayoga.studio.ui.theme.BookTrialBorder
import com.samyukthayoga.studio.ui.theme.BookTrialCardSurface
import com.samyukthayoga.studio.ui.theme.BookTrialClay
import com.samyukthayoga.studio.ui.theme.BookTrialClayDark
import com.samyukthayoga.studio.ui.theme.BookTrialClaySoft
import com.samyukthayoga.studio.ui.theme.BookTrialCream
import com.samyukthayoga.studio.ui.theme.BookTrialCreamDeep
import com.samyukthayoga.studio.ui.theme.BookTrialError
import com.samyukthayoga.studio.ui.theme.BookTrialHeroGlow
import com.samyukthayoga.studio.ui.theme.BookTrialInk
import com.samyukthayoga.studio.ui.theme.BookTrialInkMuted
import com.samyukthayoga.studio.ui.theme.BookTrialInkSoft
import com.samyukthayoga.studio.ui.theme.BookTrialInputSurface
import com.samyukthayoga.studio.ui.theme.BookTrialOlive
import com.samyukthayoga.studio.ui.theme.BookTrialOliveSoft
import com.samyukthayoga.studio.ui.theme.BookTrialOnClay
import com.samyukthayoga.studio.ui.theme.BookTrialSurfaceHover
import com.samyukthayoga.studio.ui.theme.SageDeep
import com.samyukthayoga.studio.ui.theme.StatusDangerBg
import com.samyukthayoga.studio.ui.theme.StatusWarning
import com.samyukthayoga.studio.ui.theme.WhatsAppGreen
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
    val context = LocalContext.current

    var editingMember by remember { mutableStateOf<MemberEntity?>(null) }
    var showCreateEditor by remember { mutableStateOf(false) }
    var showImportDialog by remember { mutableStateOf(false) }
    var renewingMember by remember { mutableStateOf<MemberEntity?>(null) }
    var deletingMember by remember { mutableStateOf<MemberEntity?>(null) }
    var attendanceLogMember by remember { mutableStateOf<MemberEntity?>(null) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        BookTrialHeroGlow,
                        BookTrialCream,
                        BookTrialCreamDeep
                    )
                )
            )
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
                Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                    Text(
                        text = "Memberships",
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold,
                        color = BookTrialInk
                    )
                    Text(
                        text = "${state.tabCounts[MemberStatusTab.ALL] ?: 0} enrolled members",
                        style = MaterialTheme.typography.bodyMedium,
                        color = BookTrialClayDark
                    )
                }

                if (canModify) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedButton(
                            onClick = { showImportDialog = true },
                            colors = ButtonDefaults.outlinedButtonColors(
                                containerColor = BookTrialCardSurface,
                                contentColor = BookTrialClayDark
                            ),
                            border = BorderStroke(1.5.dp, BookTrialClay),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                            modifier = Modifier.height(48.dp).testTag("membership_import_trials_button")
                        ) {
                            Icon(Icons.Default.PersonAddAlt1, contentDescription = "Import from trials")
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Import Trial")
                        }
                        TopRightAddButton(
                            contentDescription = "Add member",
                            onClick = {
                                editingMember = null
                                showCreateEditor = true
                            },
                            containerColor = BookTrialClay,
                            contentColor = BookTrialOnClay,
                            modifier = Modifier.testTag("membership_add_fab")
                        )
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
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = BookTrialInputSurface,
                    unfocusedContainerColor = BookTrialInputSurface,
                    focusedBorderColor = BookTrialClay,
                    unfocusedBorderColor = BookTrialBorder,
                    focusedTextColor = BookTrialInk,
                    unfocusedTextColor = BookTrialInk,
                    focusedLeadingIconColor = BookTrialClay,
                    unfocusedLeadingIconColor = BookTrialInkSoft,
                    focusedPlaceholderColor = BookTrialInkMuted,
                    unfocusedPlaceholderColor = BookTrialInkMuted,
                    cursorColor = BookTrialClay
                ),
                modifier = Modifier.fillMaxWidth().testTag("membership_search_input")
            )

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState())
            ) {
                MemberStatusTab.entries.forEach { tab ->
                    val count = state.tabCounts[tab] ?: 0
                    val isSelected = state.selectedTab == tab
                    FilterChip(
                        selected = isSelected,
                        onClick = { viewModel.selectTab(tab) },
                        label = {
                            Text(
                                text = "${tab.label} ($count)",
                                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            containerColor = BookTrialInputSurface,
                            labelColor = BookTrialInkSoft,
                            selectedContainerColor = BookTrialClay,
                            selectedLabelColor = BookTrialOnClay
                        ),
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = isSelected,
                            borderColor = BookTrialBorder,
                            selectedBorderColor = BookTrialClay
                        ),
                        modifier = Modifier.testTag("membership_tab_${tab.name.lowercase()}")
                    )
                }
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 6.dp)
                    .horizontalScroll(rememberScrollState())
            ) {
                MemberSortField.entries.forEach { field ->
                    val arrow = if (state.sortField == field) {
                        if (state.sortAscending) " ↑" else " ↓"
                    } else ""
                    val isSelected = state.sortField == field
                    FilterChip(
                        selected = isSelected,
                        onClick = { viewModel.selectSortField(field) },
                        label = {
                            Text(
                                text = "${field.label}$arrow",
                                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            containerColor = BookTrialInputSurface,
                            labelColor = BookTrialInkSoft,
                            selectedContainerColor = BookTrialClaySoft,
                            selectedLabelColor = BookTrialInk
                        ),
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = isSelected,
                            borderColor = BookTrialBorder,
                            selectedBorderColor = BookTrialClay
                        ),
                        modifier = Modifier.testTag("membership_sort_${field.name.lowercase()}")
                    )
                }
            }

            if (state.visibleMembers.isEmpty()) {
                EmptyStateCard(
                    icon = Icons.Default.Groups,
                    title = "No members match",
                    message = "Adjust your search or status filter to view studio members.",
                    containerColor = BookTrialCardSurface,
                    borderColor = BookTrialBorder,
                    iconTint = BookTrialClay,
                    titleColor = BookTrialInk,
                    messageColor = BookTrialInkSoft
                )
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(bottom = 16.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    items(state.visibleMembers, key = { it.member.id }) { item ->
                        MemberDetailCard(
                            item = item,
                            canModify = canModify,
                            onCall = {
                                dialMember(context, item.member) { msg ->
                                    scope.launch { snackbarHostState.showSnackbar(msg) }
                                }
                            },
                            onWhatsApp = {
                                openMemberWhatsApp(context, item.member) { msg ->
                                    scope.launch { snackbarHostState.showSnackbar(msg) }
                                }
                            },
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
                    startDate = StudioRepository.formatDisplayDate(LocalDate.now()),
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
            containerColor = BookTrialCardSurface,
            titleContentColor = BookTrialInk,
            textContentColor = BookTrialInkSoft,
            title = { Text("Remove Member?") },
            text = { Text("Remove ${target.name} from the active studio directory? This cannot be undone.") },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.deleteMember(target.id)
                        deletingMember = null
                        scope.launch { snackbarHostState.showSnackbar("Removed ${target.name}.") }
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = BookTrialError,
                        contentColor = BookTrialOnClay
                    ),
                    modifier = Modifier.testTag("member_delete_confirm_button")
                ) { Text("Delete") }
            },
            dismissButton = {
                TextButton(
                    onClick = { deletingMember = null },
                    colors = ButtonDefaults.textButtonColors(contentColor = BookTrialClayDark)
                ) { Text("Cancel") }
            }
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
        "Active" -> BookTrialOliveSoft to SageDeep
        "Expiring Soon" -> BookTrialBadgeBg to StatusWarning
        "Expired" -> StatusDangerBg to BookTrialError
        else -> BookTrialClaySoft to BookTrialClayDark
    }
    StatusPill(status, bg, fg)
}

@Composable
private fun MemberDetailCard(
    item: MemberWithStatus,
    canModify: Boolean,
    onCall: () -> Unit,
    onWhatsApp: () -> Unit,
    onAttendance: () -> Unit,
    onEdit: () -> Unit,
    onRenew: () -> Unit,
    onTogglePause: () -> Unit,
    onDelete: () -> Unit
) {
    val m = item.member
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = BookTrialCardSurface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.5.dp, BookTrialBorder, RoundedCornerShape(20.dp))
            .testTag("member_card_${m.id}")
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                AvatarBadge(name = m.name, photoUri = m.photoUri, size = 50.dp)
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = m.name,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = BookTrialInk,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (m.plan.isNotBlank()) {
                        Text(
                            text = m.plan,
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Medium,
                            color = BookTrialClayDark,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    if (m.mobile.isNotBlank()) {
                        Text(
                            text = m.mobile,
                            style = MaterialTheme.typography.bodyMedium,
                            color = BookTrialInkSoft
                        )
                    }
                }
                MemberStatusBadge(item.computedStatus)
            }

            Spacer(modifier = Modifier.height(10.dp))
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.horizontalScroll(rememberScrollState())
            ) {
                val expiryPillText = if (m.expires.isNotBlank()) StudioRepository.formatDisplayDate(m.expires) else "Ongoing"
                Surface(
                    color = BookTrialOliveSoft,
                    shape = RoundedCornerShape(999.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.CalendarMonth,
                            contentDescription = null,
                            tint = SageDeep,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = expiryPillText,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = SageDeep
                        )
                    }
                }

                item.daysRemaining?.let { days ->
                    val (bg, fg, label) = when {
                        days < 0 -> Triple(StatusDangerBg, BookTrialError, "Expired ${-days}d ago")
                        days <= 7 -> Triple(BookTrialBadgeBg, StatusWarning, "$days days left")
                        else -> Triple(BookTrialClaySoft, BookTrialClayDark, "$days days left")
                    }
                    StatusPill(label, bg, fg)
                }
            }

            if (m.healthConditions.isNotBlank()) {
                Spacer(modifier = Modifier.height(6.dp))
                Text(text = "Notes: ${m.healthConditions}", style = MaterialTheme.typography.bodySmall, color = BookTrialInkSoft)
            }

            Spacer(modifier = Modifier.height(10.dp))
            HorizontalDivider(color = BookTrialBorder)
            Spacer(modifier = Modifier.height(10.dp))

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
            ) {
                MemberActionIconTile(
                    icon = Icons.Default.History,
                    tint = BookTrialClayDark,
                    contentDescription = "Attendance log",
                    onClick = onAttendance,
                    modifier = Modifier.testTag("member_attendance_btn_${m.id}")
                )
                MemberActionIconTile(
                    icon = Icons.Default.Call,
                    tint = BookTrialClay,
                    contentDescription = "Call ${m.name}",
                    onClick = onCall,
                    modifier = Modifier.testTag("member_call_btn_${m.id}")
                )
                MemberActionPainterTile(
                    painter = painterResource(id = R.drawable.ic_whatsapp),
                    tint = WhatsAppGreen,
                    contentDescription = "WhatsApp ${m.name}",
                    onClick = onWhatsApp,
                    modifier = Modifier.testTag("member_whatsapp_btn_${m.id}")
                )
                if (canModify) {
                    MemberActionIconTile(
                        icon = Icons.Default.Autorenew,
                        tint = BookTrialOlive,
                        contentDescription = "Renew membership",
                        onClick = onRenew,
                        modifier = Modifier.testTag("member_renew_btn_${m.id}")
                    )
                    MemberActionIconTile(
                        icon = if (item.computedStatus == "Paused") Icons.Default.PlayArrow else Icons.Default.Pause,
                        tint = StatusWarning,
                        contentDescription = if (item.computedStatus == "Paused") "Resume member" else "Pause member",
                        onClick = onTogglePause,
                        modifier = Modifier.testTag("member_pause_btn_${m.id}")
                    )
                    MemberActionIconTile(
                        icon = Icons.Default.Edit,
                        tint = BookTrialClayDark,
                        contentDescription = "Edit member",
                        onClick = onEdit,
                        modifier = Modifier.testTag("member_edit_btn_${m.id}")
                    )
                    MemberActionIconTile(
                        icon = Icons.Default.DeleteOutline,
                        tint = BookTrialError,
                        contentDescription = "Delete member",
                        onClick = onDelete,
                        modifier = Modifier.testTag("member_delete_btn_${m.id}")
                    )
                }
            }
        }
    }
}

@Composable
private fun MemberActionIconTile(
    icon: ImageVector,
    tint: Color,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(48.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(BookTrialSurfaceHover)
            .border(1.dp, BookTrialBorder, RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = tint,
            modifier = Modifier.size(22.dp)
        )
    }
}

@Composable
private fun MemberActionPainterTile(
    painter: Painter,
    tint: Color,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(48.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(BookTrialSurfaceHover)
            .border(1.dp, BookTrialBorder, RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
    ) {
        Icon(
            painter = painter,
            contentDescription = contentDescription,
            tint = tint,
            modifier = Modifier.size(22.dp)
        )
    }
}

private fun dialMember(context: Context, member: MemberEntity, onError: (String) -> Unit) {
    val sanitized = member.mobile.filter { it.isDigit() || it == '+' }
    if (sanitized.isBlank()) {
        onError("No mobile number saved for ${member.name}.")
        return
    }
    runCatching {
        val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:$sanitized"))
        context.startActivity(intent)
    }.onFailure {
        onError("Unable to open phone dialer.")
    }
}

private fun openMemberWhatsApp(context: Context, member: MemberEntity, onError: (String) -> Unit) {
    val raw = member.mobile.trim()
    val digitsOnly = raw.filter { it.isDigit() }
    if (digitsOnly.isBlank()) {
        onError("No WhatsApp / mobile number saved for ${member.name}.")
        return
    }
    val waNumber = when {
        raw.startsWith("+") -> digitsOnly
        digitsOnly.length == 10 -> "91$digitsOnly"
        digitsOnly.length == 11 && digitsOnly.startsWith("0") -> "91${digitsOnly.drop(1)}"
        else -> digitsOnly
    }
    val greeting = Uri.encode("Namaste ${member.name}, reaching out from Samyuktha Yoga Academy regarding your ${member.plan.ifBlank { "yoga" }} membership.")
    val url = "https://wa.me/$waNumber?text=$greeting"
    runCatching {
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url))
        context.startActivity(intent)
    }.onFailure {
        onError("Unable to open WhatsApp on this device.")
    }
}
