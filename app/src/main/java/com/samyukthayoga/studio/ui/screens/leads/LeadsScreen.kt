package com.samyukthayoga.studio.ui.screens.leads

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.samyukthayoga.studio.data.model.LeadEntity
import com.samyukthayoga.studio.data.repository.ExternalLeadsDbStatus
import com.samyukthayoga.studio.data.repository.StudioRepository
import com.samyukthayoga.studio.data.repository.TrialLeadsSyncHelper
import com.samyukthayoga.studio.ui.components.EmptyStateCard
import com.samyukthayoga.studio.ui.components.StatusPill
import com.samyukthayoga.studio.ui.components.TopRightAddButton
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
    var showSourceConfigSheet by remember { mutableStateOf(false) }
    var deletingLead by remember { mutableStateOf<LeadEntity?>(null) }

    val importFileLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            val fileName = resolveDisplayFileName(context, uri)
            val content = runCatching {
                context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
            }.getOrNull()
            if (content.isNullOrBlank()) {
                scope.launch { snackbarHostState.showSnackbar("Unable to read selected file.") }
            } else {
                viewModel.importLeadsFromFileContent(content, fileName) { message ->
                    scope.launch { snackbarHostState.showSnackbar(message) }
                }
            }
        }
    }

    Box(modifier = Modifier.fillMaxSize().background(WarmSandBg)) {
        Column(modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 12.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                    Text("Trial Bookings & Leads", style = MaterialTheme.typography.headlineMedium, color = InkPrimary)
                    Text("${state.totalFiltered} matching leads", style = MaterialTheme.typography.bodyMedium, color = InkMuted)
                }
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedButton(
                        onClick = { shareTextCsv(context, "Samyuktha Yoga Leads", viewModel.buildCsvExport()) },
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                        modifier = Modifier.height(48.dp).testTag("leads_export_csv_button")
                    ) {
                        Icon(Icons.Default.Download, contentDescription = "Export leads CSV")
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("CSV")
                    }
                    TopRightAddButton(
                        contentDescription = "Add trial lead",
                        onClick = { showAddLeadDialog = true },
                        modifier = Modifier.testTag("leads_add_fab")
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            TrialSourceBar(
                bookingUrl = state.trialBookingUrl,
                hasFeedUrl = state.trialLeadsFeedUrl.isNotBlank(),
                externalDbStatus = state.externalDbStatus,
                externalCollection = state.externalLeadsCollection,
                isSyncing = state.isSyncing,
                onConfigureClick = { showSourceConfigSheet = true },
                onSyncClick = {
                    viewModel.syncFromConfiguredSource { msg ->
                        scope.launch { snackbarHostState.showSnackbar(msg) }
                    }
                },
                onShareClick = { shareBookingLink(context, state.trialBookingUrl) },
                onOpenClick = { openBookingLink(context, state.trialBookingUrl, snackbarHostState, scope) }
            )

            Spacer(modifier = Modifier.height(8.dp))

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

            val dbError = state.externalDbStatus as? ExternalLeadsDbStatus.Error
            if (dbError != null) {
                ExternalDbDiagnosticCard(
                    dbErr = dbError,
                    isSyncing = state.isSyncing,
                    onAutoDetectClick = {
                        viewModel.autoDetectExternalDb(state.trialBookingUrl) { msg ->
                            scope.launch { snackbarHostState.showSnackbar(msg) }
                        }
                    },
                    onConfigureClick = { showSourceConfigSheet = true }
                )
                Spacer(modifier = Modifier.height(8.dp))
            }

            if (state.errorMessage != null && state.monthGroups.isEmpty()) {
                EmptyStateCard(
                    icon = Icons.Default.PersonAdd,
                    title = "Unable to load trial leads",
                    message = state.errorMessage.orEmpty()
                )
            } else if (state.monthGroups.isEmpty() && dbError == null) {
                EmptyStateCard(
                    icon = Icons.Default.PersonAdd,
                    title = "No leads found",
                    message = "Waiting for bookings in ${state.externalLeadsCollection} (${state.externalLeadsDatabaseId}), sync a feed/CSV from ${state.trialBookingUrl.removePrefix("https://").removePrefix("http://")}, or tap + to add a trial inquiry."
                )
            } else if (state.monthGroups.isNotEmpty()) {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(bottom = 16.dp),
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
    }

    if (showSourceConfigSheet) {
        TrialSourceConfigSheet(
            externalDbStatus = state.externalDbStatus,
            externalProjectId = state.externalLeadsProjectId,
            externalApiKey = state.externalLeadsApiKey,
            externalDatabaseId = state.externalLeadsDatabaseId,
            externalCollection = state.externalLeadsCollection,
            bookingUrl = state.trialBookingUrl,
            feedUrl = state.trialLeadsFeedUrl,
            isSyncing = state.isSyncing,
            syncNotice = state.syncNotice,
            syncNoticeIsError = state.syncNoticeIsError,
            onDismiss = { showSourceConfigSheet = false },
            onSaveAndTestExternalDb = { projectId, apiKey, databaseId, collectionName ->
                viewModel.saveAndTestExternalDb(projectId, apiKey, databaseId, collectionName) { msg ->
                    scope.launch { snackbarHostState.showSnackbar(msg) }
                }
            },
            onAutoDetectExternalDb = { bookingUrl ->
                viewModel.autoDetectExternalDb(bookingUrl) { msg ->
                    scope.launch { snackbarHostState.showSnackbar(msg) }
                }
            },
            onOpenUrl = { url -> openBookingLink(context, url, snackbarHostState, scope) },
            onShareUrl = { url -> shareBookingLink(context, url) },
            onSaveOnly = { booking, feed ->
                viewModel.saveTrialSourceConfig(booking, feed, syncAfterSave = false) { msg ->
                    scope.launch { snackbarHostState.showSnackbar(msg) }
                }
            },
            onSaveAndSync = { booking, feed ->
                viewModel.saveTrialSourceConfig(booking, feed, syncAfterSave = true) { msg ->
                    scope.launch { snackbarHostState.showSnackbar(msg) }
                }
            },
            onImportFileClick = {
                importFileLauncher.launch(
                    arrayOf(
                        "text/csv",
                        "text/comma-separated-values",
                        "application/json",
                        "text/plain",
                        "*/*"
                    )
                )
            }
        )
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
private fun ExternalDbDiagnosticCard(
    dbErr: ExternalLeadsDbStatus.Error,
    isSyncing: Boolean,
    onAutoDetectClick: () -> Unit,
    onConfigureClick: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = WarmSurface),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, StatusDanger.copy(alpha = 0.45f), RoundedCornerShape(16.dp))
            .testTag("leads_db_error_card")
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth().padding(14.dp)
        ) {
            Text(
                text = "Could not read ${dbErr.collectionName} (${dbErr.code})",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = StatusDanger
            )
            Text(
                text = dbErr.message,
                style = MaterialTheme.typography.bodySmall,
                color = InkSecondary
            )
            Text(
                text = "DB: ${dbErr.databaseId} • Project: ${dbErr.projectId}",
                style = MaterialTheme.typography.labelSmall,
                color = InkMuted
            )
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                OutlinedButton(
                    onClick = onAutoDetectClick,
                    enabled = !isSyncing,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("leads_autodetect_db_button")
                ) {
                    Text(if (isSyncing) "Detecting..." else "Auto-Detect")
                }
                Button(
                    onClick = onConfigureClick,
                    colors = ButtonDefaults.buttonColors(containerColor = SagePrimary),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("leads_fix_db_button")
                ) {
                    Text("Configure")
                }
            }
        }
    }
}

@Composable
private fun TrialSourceBar(
    bookingUrl: String,
    hasFeedUrl: Boolean,
    externalDbStatus: ExternalLeadsDbStatus,
    externalCollection: String,
    isSyncing: Boolean,
    onConfigureClick: () -> Unit,
    onSyncClick: () -> Unit,
    onShareClick: () -> Unit,
    onOpenClick: () -> Unit
) {
    val displayUrl = bookingUrl.removePrefix("https://").removePrefix("http://").trimEnd('/')
    val isDbError = externalDbStatus is ExternalLeadsDbStatus.Error
    val subtitleText = when (externalDbStatus) {
        is ExternalLeadsDbStatus.Connected ->
            "DB Connected • ${externalDbStatus.leadCount} in ${externalDbStatus.collectionName}"
        is ExternalLeadsDbStatus.Connecting ->
            "Connecting to ${externalDbStatus.collectionName}..."
        is ExternalLeadsDbStatus.Error ->
            "${externalDbStatus.code}: ${externalDbStatus.message}"
        ExternalLeadsDbStatus.NotConfigured ->
            if (hasFeedUrl) "Feed URL configured • Tap to sync" else "Firestore $externalCollection • Tap to configure"
    }
    val subtitleColor = when (externalDbStatus) {
        is ExternalLeadsDbStatus.Connected -> StatusActive
        is ExternalLeadsDbStatus.Connecting -> StatusInfo
        is ExternalLeadsDbStatus.Error -> StatusDanger
        ExternalLeadsDbStatus.NotConfigured -> InkMuted
    }
    val borderColor = if (isDbError) StatusDanger.copy(alpha = 0.45f) else WarmBorder

    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(WarmSurface)
            .border(1.dp, borderColor, RoundedCornerShape(14.dp))
            .clickable(onClick = onConfigureClick)
            .padding(start = 12.dp, end = 4.dp, top = 4.dp, bottom = 4.dp)
            .testTag("trial_source_bar")
    ) {
        Icon(
            imageVector = Icons.Default.Link,
            contentDescription = null,
            tint = if (isDbError) StatusDanger else SagePrimary,
            modifier = Modifier.size(18.dp)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = displayUrl,
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.SemiBold,
                color = InkPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = subtitleText,
                style = MaterialTheme.typography.labelSmall,
                color = subtitleColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        IconButton(
            onClick = onSyncClick,
            enabled = !isSyncing,
            modifier = Modifier.size(48.dp).testTag("trial_source_quick_sync_button")
        ) {
            if (isSyncing) {
                CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = SagePrimary)
            } else {
                Icon(Icons.Default.Sync, contentDescription = "Refresh trial leads database", tint = SagePrimary)
            }
        }
        IconButton(
            onClick = onShareClick,
            modifier = Modifier.size(48.dp).testTag("trial_source_quick_share_button")
        ) {
            Icon(Icons.Default.Share, contentDescription = "Share booking link", tint = InkSecondary)
        }
        IconButton(
            onClick = onOpenClick,
            modifier = Modifier.size(48.dp).testTag("trial_source_quick_open_button")
        ) {
            Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = "Open booking page", tint = InkSecondary)
        }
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
                    val formattedTrialDate = StudioRepository.formatDisplayDate(lead.trialDate).ifBlank { "Date TBD" }
                    Text("${lead.mobile} • $formattedTrialDate ${lead.trialTime}", style = MaterialTheme.typography.bodySmall, color = InkMuted)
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

private fun openBookingLink(
    context: Context,
    rawUrl: String,
    snackbarHostState: SnackbarHostState,
    scope: kotlinx.coroutines.CoroutineScope
) {
    val normalized = TrialLeadsSyncHelper.normalizeHttpUrl(rawUrl)
    if (normalized == null) {
        scope.launch { snackbarHostState.showSnackbar("Invalid booking URL.") }
        return
    }
    runCatching {
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(normalized))
        context.startActivity(intent)
    }.onFailure {
        scope.launch { snackbarHostState.showSnackbar("No browser available to open $normalized") }
    }
}

private fun shareBookingLink(context: Context, rawUrl: String) {
    val normalized = TrialLeadsSyncHelper.normalizeHttpUrl(rawUrl) ?: rawUrl
    val shareIntent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_SUBJECT, "Book a Free Trial Session — Samyuktha Yoga")
        putExtra(
            Intent.EXTRA_TEXT,
            "Book your free yoga trial session at Samyuktha Yoga: $normalized"
        )
    }
    context.startActivity(Intent.createChooser(shareIntent, "Share Trial Booking Link"))
}

private fun resolveDisplayFileName(context: Context, uri: Uri): String {
    return runCatching {
        context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
            if (cursor.moveToFirst()) {
                val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (idx >= 0) cursor.getString(idx) else null
            } else {
                null
            }
        }
    }.getOrNull().orEmpty().ifBlank { uri.lastPathSegment.orEmpty() }
}
