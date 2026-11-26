package com.samyukthayoga.studio.ui.screens.settings

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Security
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import com.samyukthayoga.studio.data.model.UserRole
import com.samyukthayoga.studio.ui.components.BookTrialScreenGradient
import com.samyukthayoga.studio.ui.components.StudioLogoImage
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
import java.io.File

@Composable
fun SettingsScreen(
    viewModel: SettingsViewModel,
    snackbarHostState: SnackbarHostState,
    signedInEmail: String = "",
    onLogout: () -> Unit = {}
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var centerName by remember { mutableStateOf(state.settings.centerName) }
    var slogan by remember { mutableStateOf(state.settings.slogan) }
    var email by remember { mutableStateOf(state.settings.email) }
    var phone by remember { mutableStateOf(state.settings.phone) }
    var website by remember { mutableStateOf(state.settings.website) }
    var trialBookingUrl by remember { mutableStateOf(state.settings.trialBookingUrl) }
    var trialLeadsFeedUrl by remember { mutableStateOf(state.settings.trialLeadsFeedUrl) }
    var externalLeadsDatabaseId by remember { mutableStateOf(state.settings.externalLeadsDatabaseId) }
    var externalLeadsCollection by remember { mutableStateOf(state.settings.externalLeadsCollection) }
    var externalLeadsProjectId by remember { mutableStateOf(state.settings.externalLeadsProjectId) }
    var logoUri by remember { mutableStateOf(state.settings.logoUri) }
    var currency by remember { mutableStateOf(state.settings.currency) }

    LaunchedEffect(state.settings) {
        centerName = state.settings.centerName
        slogan = state.settings.slogan
        email = state.settings.email
        phone = state.settings.phone
        website = state.settings.website
        trialBookingUrl = state.settings.trialBookingUrl
        trialLeadsFeedUrl = state.settings.trialLeadsFeedUrl
        externalLeadsDatabaseId = state.settings.externalLeadsDatabaseId
        externalLeadsCollection = state.settings.externalLeadsCollection
        externalLeadsProjectId = state.settings.externalLeadsProjectId
        logoUri = state.settings.logoUri
        currency = state.settings.currency
    }

    val logoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            val savedPath = runCatching {
                val dir = File(context.filesDir, "branding").apply { mkdirs() }
                val file = File(dir, "studio_logo_${System.currentTimeMillis()}.jpg")
                context.contentResolver.openInputStream(uri)?.use { input ->
                    file.outputStream().use { out -> input.copyTo(out) }
                }
                Uri.fromFile(file).toString()
            }.getOrDefault(uri.toString())
            logoUri = savedPath
        }
    }

    val fieldColors = bookTrialOutlinedFieldColors()

    LazyColumn(
        verticalArrangement = Arrangement.spacedBy(14.dp),
        modifier = Modifier
            .fillMaxSize()
            .background(BookTrialScreenGradient)
            .padding(horizontal = 16.dp, vertical = 12.dp)
    ) {
        item {
            Column {
                Text(
                    text = "Studio Settings",
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                    color = BookTrialInk
                )
                Text(
                    text = "Configure branding, currency, and workspace view.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = BookTrialClayDark
                )
            }
        }

        // Studio Branding Card
        item {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = BookTrialCardSurface),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, BookTrialBorder, RoundedCornerShape(16.dp))
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.padding(16.dp)
                ) {
                    Text("Studio Branding", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, color = BookTrialInk)

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        StudioLogoImage(logoUri = logoUri, size = 56.dp)
                        OutlinedButton(
                            onClick = {
                                logoPicker.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            colors = ButtonDefaults.outlinedButtonColors(
                                containerColor = BookTrialCardSurface,
                                contentColor = BookTrialClayDark
                            ),
                            border = BorderStroke(1.5.dp, BookTrialClay),
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("settings_logo_picker_button")
                        ) {
                            Icon(Icons.Default.PhotoLibrary, contentDescription = "Pick studio logo")
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Change Studio Logo")
                        }
                    }

                    OutlinedTextField(
                        value = centerName,
                        onValueChange = { centerName = it },
                        label = { Text("Center Name") },
                        singleLine = true,
                        colors = fieldColors,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = slogan,
                        onValueChange = { slogan = it },
                        label = { Text("Slogan / Tagline") },
                        singleLine = true,
                        colors = fieldColors,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = email,
                        onValueChange = { email = it },
                        label = { Text("Contact Email") },
                        singleLine = true,
                        colors = fieldColors,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = phone,
                        onValueChange = { phone = it },
                        label = { Text("Contact Phone") },
                        singleLine = true,
                        colors = fieldColors,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = website,
                        onValueChange = { website = it },
                        label = { Text("Website") },
                        singleLine = true,
                        colors = fieldColors,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = trialBookingUrl,
                        onValueChange = { trialBookingUrl = it },
                        label = { Text("Trial Booking Link") },
                        singleLine = true,
                        colors = fieldColors,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("settings_trial_booking_url_input")
                    )
                    OutlinedTextField(
                        value = trialLeadsFeedUrl,
                        onValueChange = { trialLeadsFeedUrl = it },
                        label = { Text("Trial Leads Feed URL (CSV / JSON)") },
                        placeholder = { Text("Optional form export feed URL") },
                        singleLine = true,
                        colors = fieldColors,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("settings_trial_feed_url_input")
                    )
                    OutlinedTextField(
                        value = externalLeadsDatabaseId,
                        onValueChange = { externalLeadsDatabaseId = it },
                        label = { Text("Trial Bookings Firestore Database ID") },
                        singleLine = true,
                        colors = fieldColors,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("settings_external_leads_db_input")
                    )
                    OutlinedTextField(
                        value = externalLeadsCollection,
                        onValueChange = { externalLeadsCollection = it },
                        label = { Text("Trial Bookings Collection Name") },
                        singleLine = true,
                        colors = fieldColors,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("settings_external_leads_collection_input")
                    )
                    OutlinedTextField(
                        value = externalLeadsProjectId,
                        onValueChange = { externalLeadsProjectId = it },
                        label = { Text("External Firebase Project ID (Optional)") },
                        placeholder = { Text("Leave blank if in same Firebase project") },
                        singleLine = true,
                        colors = fieldColors,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("settings_external_leads_project_input")
                    )

                    Text("Currency", style = MaterialTheme.typography.labelLarge, color = BookTrialInkSoft)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        SettingsViewModel.CURRENCIES.forEach { code ->
                            val selected = currency == code
                            FilterChip(
                                selected = selected,
                                onClick = { currency = code },
                                label = { Text(code) },
                                colors = bookTrialFilterChipColors(),
                                border = bookTrialFilterChipBorder(selected),
                                modifier = Modifier.testTag("settings_currency_${code.lowercase()}")
                            )
                        }
                    }

                    Button(
                        onClick = {
                            viewModel.saveSettings(
                                state.settings.copy(
                                    centerName = centerName.trim(),
                                    slogan = slogan.trim(),
                                    email = email.trim(),
                                    phone = phone.trim(),
                                    website = website.trim(),
                                    trialBookingUrl = trialBookingUrl.trim().ifBlank { "https://samyukthayoga.com/book-a-free-trial/" },
                                    trialLeadsFeedUrl = trialLeadsFeedUrl.trim(),
                                    externalLeadsProjectId = externalLeadsProjectId.trim(),
                                    externalLeadsDatabaseId = externalLeadsDatabaseId.trim().ifBlank { "ai-studio-6ecf278f-6857-4b47-8777-9b7d0df5b4cb" },
                                    externalLeadsCollection = externalLeadsCollection.trim().ifBlank { "trial_bookings" },
                                    logoUri = logoUri,
                                    currency = currency
                                )
                            ) {
                                scope.launch { snackbarHostState.showSnackbar("Studio settings saved to Firestore.") }
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = BookTrialClay, contentColor = BookTrialOnClay),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("settings_save_button")
                    ) {
                        Icon(Icons.Default.Save, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Save Studio Profile")
                    }
                }
            }
        }

        // Workspace View Mode Card
        item {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = BookTrialCardSurface),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, BookTrialBorder, RoundedCornerShape(16.dp))
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.padding(16.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Default.Security, contentDescription = null, tint = BookTrialClay)
                        Text("Workspace Role View", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, color = BookTrialInk)
                    }
                    Text(
                        text = "Switch between Admin, Manager, or Member Portal workspace layouts.",
                        style = MaterialTheme.typography.bodySmall,
                        color = BookTrialInkMuted
                    )
                    HorizontalDivider(color = BookTrialBorder)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        UserRole.entries.forEach { role ->
                            val selected = state.settings.activeRole == role.name
                            FilterChip(
                                selected = selected,
                                onClick = {
                                    viewModel.switchRole(role) {
                                        scope.launch { snackbarHostState.showSnackbar("Switched to ${role.name} view") }
                                    }
                                },
                                label = { Text(role.name) },
                                colors = bookTrialFilterChipColors(),
                                border = bookTrialFilterChipBorder(selected),
                                modifier = Modifier.testTag("settings_role_${role.name.lowercase()}")
                            )
                        }
                    }
                }
            }
        }

        // Cloud Firestore Sync Summary
        item {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = BookTrialCardSurface),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, BookTrialBorder, RoundedCornerShape(16.dp))
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.padding(16.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Default.CloudDone, contentDescription = null, tint = BookTrialClay)
                        Text("Cloud Firestore Sync Summary", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, color = BookTrialInk)
                    }
                    Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                        Text("Enrolled Members", color = BookTrialInkSoft)
                        Text("${state.memberCount}", fontWeight = FontWeight.Bold, color = BookTrialInk)
                    }
                    Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                        Text("Trial Leads Database", color = BookTrialInkSoft)
                        Text("${state.leadCount}", fontWeight = FontWeight.Bold, color = BookTrialInk)
                    }
                    Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                        Text("Active Packages", color = BookTrialInkSoft)
                        Text("${state.packageCount}", fontWeight = FontWeight.Bold, color = BookTrialInk)
                    }
                }
            }
        }

        // Session & Logout Card
        item {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = BookTrialCardSurface),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, BookTrialBorder, RoundedCornerShape(16.dp))
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.padding(16.dp)
                ) {
                    Text("Account & Session", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, color = BookTrialInk)
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(BookTrialClaySoft, RoundedCornerShape(12.dp))
                            .border(1.dp, BookTrialBorder, RoundedCornerShape(12.dp))
                            .padding(horizontal = 12.dp, vertical = 10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.AccountCircle,
                            contentDescription = "Active signed-in email",
                            tint = BookTrialClayDark
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Active Signed-In Account",
                                style = MaterialTheme.typography.labelSmall,
                                color = BookTrialInkSoft
                            )
                            Text(
                                text = signedInEmail.ifBlank { "No active email" },
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = BookTrialInk,
                                modifier = Modifier.testTag("settings_signed_in_email")
                            )
                        }
                    }
                    Text(
                        text = "Sign out of your current studio session on this device.",
                        style = MaterialTheme.typography.bodySmall,
                        color = BookTrialInkMuted
                    )
                    OutlinedButton(
                        onClick = onLogout,
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = BookTrialError),
                        border = BorderStroke(1.dp, BookTrialError.copy(alpha = 0.5f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("settings_logout_button")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ExitToApp, contentDescription = "Log out")
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Log Out")
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(16.dp)) }
    }
}
