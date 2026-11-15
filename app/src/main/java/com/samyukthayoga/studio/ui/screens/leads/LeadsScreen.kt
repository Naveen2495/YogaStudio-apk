package com.samyukthayoga.studio.ui.screens.leads

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.ui.draw.clip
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
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.samyukthayoga.studio.data.model.LeadEntity
import com.samyukthayoga.studio.ui.components.EmptyStateCard
import com.samyukthayoga.studio.ui.components.StatusPill
import com.samyukthayoga.studio.ui.components.shareTextCsv
import com.samyukthayoga.studio.ui.theme.InkMuted
import com.samyukthayoga.studio.ui.theme.InkPrimary
import com.samyukthayoga.studio.ui.theme.InkSecondary
import com.samyukthayoga.studio.ui.theme.SagePrimary
import com.samyukthayoga.studio.ui.theme.SageSoft
import com.samyukthayoga.studio.ui.theme.StatusActive
import com.samyukthayoga.studio.ui.theme.StatusActiveBg
import com.samyukthayoga.studio.ui.theme.StatusDanger
import com.samyukthayoga.studio.ui.theme.StatusDangerBg
import com.samyukthayoga.studio.ui.theme.StatusInfo
import com.samyukthayoga.studio.ui.theme.StatusInfoBg
import com.samyukthayoga.studio.ui.theme.StatusWarning
import com.samyukthayoga.studio.ui.theme.StatusWarningBg
import com.samyukthayoga.studio.ui.theme.WarmBorder
import com.samyukthayoga.studio.ui.theme.WarmSandBg
import com.samyukthayoga.studio.ui.theme.WarmSurface
import com.samyukthayoga.studio.ui.theme.WarmSurfaceSubtle
import kotlinx.coroutines.launch

@Composable
fun LeadsScreen(
    viewModel: LeadsViewModel,
    snackbarHostState: SnackbarHostState
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var showAddLeadDialog by remember { mutableStateOf(false) }
    var deletingLead by remember { mutableStateOf<LeadEntity?>(null) }

    Box(modifier = Modifier.fillMaxSize().background(WarmSandBg)) {
        Column(modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 12.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Trial Bookings & Leads", style = MaterialTheme.typography.headlineMedium, color = InkPrimary)
                    Text("${state.totalFiltered} matching leads", style = MaterialTheme.typography.bodyMedium, color = InkMuted)
                }
                OutlinedButton(
                    onClick = { shareTextCsv(context, "Samyuktha Yoga Leads", viewModel.buildCsvExport()) },
                    modifier = Modifier.height(48.dp).testTag("leads_export_csv_button")
                ) {
                    Icon(Icons.Default.Download, contentDescription = "Export leads CSV")
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("CSV")
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            PublicTrialBookingLinkCard(
                context = context,
                onCopied = {
                    scope.launch {
                        snackbarHostState.showSnackbar("Trial booking link copied! Share with prospective members.")
                    }
                }
            )

            Spacer(modifier = Modifier.height(10.dp))

            OutlinedTextField(
                value = state.searchQuery,
                onValueChange = viewModel::updateSearch,
                placeholder = { Text("Search lead name, phone, status...") },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("leads_search_input")
            )

            Spacer(modifier = Modifier.height(8.dp))

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState())
            ) {
                LeadPeriodFilter.entries.forEach { period ->
                    FilterChip(
                        selected = state.periodFilter == period,
                        onClick = { viewModel.selectPeriod(period) },
                        label = { Text(period.label) },
                        modifier = Modifier.testTag("leads_period_${period.name.lowercase()}")
                    )
                }
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(vertical = 4.dp)
            ) {
                listOf(0 to "All Stars", 1 to "1★+", 2 to "2★+", 3 to "3★+", 4 to "4★+", 5 to "5★").forEach { (stars, label) ->
                    FilterChip(
                        selected = state.minPriorityFilter == stars,
                        onClick = { viewModel.selectMinPriority(stars) },
                        label = { Text(label) },
                        modifier = Modifier.testTag("leads_star_filter_$stars")
                    )
                }
                LeadSortField.entries.forEach { sort ->
                    val arrow = if (state.sortField == sort) {
                        if (state.sortDescending) " ↓" else " ↑"
                    } else ""
                    FilterChip(
                        selected = state.sortField == sort,
                        onClick = { viewModel.selectSort(sort) },
                        label = { Text("Sort: ${sort.label}$arrow") },
                        modifier = Modifier.testTag("leads_sort_${sort.name.lowercase()}")
                    )
                }
            }

            if (state.monthGroups.isEmpty()) {
                EmptyStateCard(
                    icon = Icons.Default.PersonAdd,
                    title = "No leads found",
                    message = "Adjust your filters or tap + to register a new trial inquiry."
                )
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(bottom = 84.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    state.monthGroups.forEach { group ->
                        item(key = "month_${group.monthKey}") {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.fillMaxWidth().padding(top = 6.dp)
                            ) {
                                Text(group.monthKey, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = InkSecondary)
                                StatusPill("${group.leads.size}", SageSoft, SagePrimary)
                            }
                        }

                        items(group.leads, key = { it.id }) { lead ->
                            LeadCard(
                                lead = lead,
                                onOpenDetail = { viewModel.openLeadDetail(lead.id) },
                                onSetPriority = { stars -> viewModel.updateLeadPriority(lead, stars) },
                                onChangeStatus = { status -> viewModel.updateLeadStatus(lead, status) }
                            )
                        }
                    }
                }
            }
        }

        FloatingActionButton(
            onClick = { showAddLeadDialog = true },
            containerColor = SagePrimary,
            contentColor = WarmSurface,
            modifier = Modifier.align(Alignment.BottomEnd).padding(20.dp).testTag("leads_add_fab")
        ) {
            Icon(Icons.Default.Add, contentDescription = "Add trial lead")
        }
    }

    if (showAddLeadDialog) {
        AddTrialLeadDialog(
            onDismiss = { showAddLeadDialog = false },
            onSave = { lead ->
                viewModel.createLead(lead) {
                    showAddLeadDialog = false
                    scope.launch { snackbarHostState.showSnackbar("Added trial lead ${lead.fullName}.") }
                }
            }
        )
    }

    state.selectedLead?.let { activeLead ->
        LeadDetailSheet(
            lead = activeLead,
            onDismiss = { viewModel.openLeadDetail(null) },
            onStatusChange = { status -> viewModel.updateLeadStatus(activeLead, status) },
            onAddNote = { cat, text, followUp -> viewModel.addNote(activeLead, cat, text, followUp) },
            onToggleNoteCompleted = { noteId -> viewModel.toggleNoteCompleted(activeLead, noteId) },
            onDeleteNote = { noteId -> viewModel.deleteNote(activeLead, noteId) },
            onConvertToMember = {
                viewModel.convertLeadToMember(activeLead) { memberName ->
                    viewModel.openLeadDetail(null)
                    scope.launch { snackbarHostState.showSnackbar("$memberName added to active memberships!") }
                }
            },
            onDeleteLead = { deletingLead = activeLead }
        )
    }

    deletingLead?.let { target ->
        AlertDialog(
            onDismissRequest = { deletingLead = null },
            title = { Text("Delete Lead?") },
            text = { Text("Delete trial record for ${target.fullName}?") },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.deleteLead(target.id)
                        deletingLead = null
                        scope.launch { snackbarHostState.showSnackbar("Deleted ${target.fullName}.") }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = StatusDanger),
                    modifier = Modifier.testTag("lead_delete_confirm_button")
                ) { Text("Delete") }
            },
            dismissButton = { TextButton(onClick = { deletingLead = null }) { Text("Cancel") } }
        )
    }
}

@Composable
private fun LeadCard(
    lead: LeadEntity,
    onOpenDetail: () -> Unit,
    onSetPriority: (Int) -> Unit,
    onChangeStatus: (String) -> Unit
) {
    var statusMenuExpanded by remember { mutableStateOf(false) }

    val (statusBg, statusFg) = when (lead.status) {
        "Membership Purchased" -> StatusActiveBg to StatusActive
        "Trial Completed" -> StatusInfoBg to StatusInfo
        "Trial Postponed" -> StatusWarningBg to StatusWarning
        "Not Interested" -> StatusDangerBg to StatusDanger
        else -> WarmSurfaceSubtle to InkSecondary
    }

    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = WarmSurface),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, WarmBorder, RoundedCornerShape(16.dp))
            .clickable(onClick = onOpenDetail)
            .testTag("lead_card_${lead.id}")
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(lead.fullName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, color = InkPrimary)
                    Text("${lead.mobile} • ${lead.trialDate.ifBlank { "Date TBD" }} ${lead.trialTime}", style = MaterialTheme.typography.bodySmall, color = InkMuted)
                }

                Box {
                    StatusPill(
                        text = lead.status,
                        containerColor = statusBg,
                        contentColor = statusFg,
                        modifier = Modifier.clickable { statusMenuExpanded = true }.testTag("lead_status_pill_${lead.id}")
                    )
                    DropdownMenu(expanded = statusMenuExpanded, onDismissRequest = { statusMenuExpanded = false }) {
                        LeadsViewModel.LEAD_STATUSES.forEach { st ->
                            DropdownMenuItem(
                                text = { Text(st) },
                                onClick = {
                                    onChangeStatus(st)
                                    statusMenuExpanded = false
                                }
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    (1..5).forEach { star ->
                        IconButton(
                            onClick = { onSetPriority(star) },
                            modifier = Modifier.size(34.dp).testTag("lead_star_${lead.id}_$star")
                        ) {
                            Icon(
                                imageVector = if (star <= lead.priority) Icons.Filled.Star else Icons.Outlined.StarOutline,
                                contentDescription = "Set priority $star stars",
                                tint = if (star <= lead.priority) StatusWarning else InkMuted,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    if (lead.notes.isNotEmpty()) {
                        StatusPill("${lead.notes.size} Notes", SageSoft, SagePrimary)
                    }
                    StatusPill(lead.yogaExperience.split(" ").firstOrNull().orEmpty().ifBlank { "Trial" }, WarmSurfaceSubtle, InkSecondary)
                }
            }
        }
    }
}

@Composable
fun PublicTrialBookingLinkCard(
    context: Context,
    onCopied: () -> Unit
) {
    val bookingUrl = com.samyukthayoga.studio.data.repository.StudioRepository.PUBLIC_BOOKING_URL
    val shareMessage = "Namaste! Book your free trial yoga session at Samyuktha Yoga Academy (Whitefield) without installing any app:\n$bookingUrl"

    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = WarmSurface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, SagePrimary.copy(alpha = 0.35f), RoundedCornerShape(16.dp))
            .testTag("public_booking_link_card")
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(36.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(SageSoft)
                ) {
                    Icon(Icons.Default.Language, contentDescription = null, tint = SagePrimary, modifier = Modifier.size(20.dp))
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Public Web Booking Link",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = InkPrimary
                    )
                    Text(
                        text = "Prospective members can book online without installing the app",
                        style = MaterialTheme.typography.bodySmall,
                        color = InkMuted
                    )
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(8.dp))
                    .background(WarmSurfaceSubtle)
                    .border(1.dp, WarmBorder, RoundedCornerShape(8.dp))
                    .padding(horizontal = 10.dp, vertical = 8.dp)
            ) {
                Text(
                    text = bookingUrl,
                    style = MaterialTheme.typography.bodySmall,
                    color = SagePrimary,
                    fontWeight = FontWeight.Medium,
                    maxLines = 2,
                    modifier = Modifier.weight(1f)
                )
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                OutlinedButton(
                    onClick = {
                        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                        val clip = ClipData.newPlainText("Trial Booking Link", bookingUrl)
                        clipboard?.setPrimaryClip(clip)
                        onCopied()
                    },
                    modifier = Modifier
                        .weight(1f)
                        .height(40.dp)
                        .testTag("copy_booking_link_button")
                ) {
                    Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Copy Link", style = MaterialTheme.typography.labelMedium)
                }

                Button(
                    onClick = {
                        val sendIntent = Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(Intent.EXTRA_TEXT, shareMessage)
                            putExtra(Intent.EXTRA_SUBJECT, "Samyuktha Yoga Free Trial Session")
                        }
                        context.startActivity(Intent.createChooser(sendIntent, "Share Booking Link"))
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = SagePrimary),
                    modifier = Modifier
                        .weight(1f)
                        .height(40.dp)
                        .testTag("share_booking_link_button")
                ) {
                    Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Share", style = MaterialTheme.typography.labelMedium)
                }

                IconButton(
                    onClick = {
                        runCatching {
                            val browserIntent = Intent(Intent.ACTION_VIEW, Uri.parse(bookingUrl))
                            context.startActivity(browserIntent)
                        }
                    },
                    modifier = Modifier
                        .size(40.dp)
                        .border(1.dp, WarmBorder, RoundedCornerShape(8.dp))
                        .testTag("preview_booking_link_button")
                ) {
                    Icon(Icons.Default.Language, contentDescription = "Open in browser", tint = SagePrimary)
                }
            }
        }
    }
}

