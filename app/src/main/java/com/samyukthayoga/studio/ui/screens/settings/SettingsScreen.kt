package com.samyukthayoga.studio.ui.screens.settings

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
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
import com.samyukthayoga.studio.ui.components.StudioLogoImage
import com.samyukthayoga.studio.ui.theme.InkMuted
import com.samyukthayoga.studio.ui.theme.InkPrimary
import com.samyukthayoga.studio.ui.theme.InkSecondary
import com.samyukthayoga.studio.ui.theme.SagePrimary
import com.samyukthayoga.studio.ui.theme.WarmBorder
import com.samyukthayoga.studio.ui.theme.WarmSandBg
import com.samyukthayoga.studio.ui.theme.WarmSurface
import kotlinx.coroutines.launch
import java.io.File

@Composable
fun SettingsScreen(
    viewModel: SettingsViewModel,
    snackbarHostState: SnackbarHostState
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var centerName by remember { mutableStateOf(state.settings.centerName) }
    var slogan by remember { mutableStateOf(state.settings.slogan) }
    var email by remember { mutableStateOf(state.settings.email) }
    var phone by remember { mutableStateOf(state.settings.phone) }
    var website by remember { mutableStateOf(state.settings.website) }
    var logoUri by remember { mutableStateOf(state.settings.logoUri) }
    var currency by remember { mutableStateOf(state.settings.currency) }

    LaunchedEffect(state.settings) {
        centerName = state.settings.centerName
        slogan = state.settings.slogan
        email = state.settings.email
        phone = state.settings.phone
        website = state.settings.website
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

    LazyColumn(
        verticalArrangement = Arrangement.spacedBy(14.dp),
        modifier = Modifier
            .fillMaxSize()
            .background(WarmSandBg)
            .padding(horizontal = 16.dp, vertical = 12.dp)
    ) {
        item {
            Column {
                Text(
                    text = "Studio Settings",
                    style = MaterialTheme.typography.headlineMedium,
                    color = InkPrimary
                )
                Text(
                    text = "Configure branding, currency, and workspace view.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = InkMuted
                )
            }
        }

        // Studio Branding Card
        item {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = WarmSurface),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, WarmBorder, RoundedCornerShape(16.dp))
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.padding(16.dp)
                ) {
                    Text("Studio Branding", style = MaterialTheme.typography.titleMedium, color = InkPrimary)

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
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = slogan,
                        onValueChange = { slogan = it },
                        label = { Text("Slogan / Tagline") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = email,
                        onValueChange = { email = it },
                        label = { Text("Contact Email") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = phone,
                        onValueChange = { phone = it },
                        label = { Text("Contact Phone") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = website,
                        onValueChange = { website = it },
                        label = { Text("Website") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Text("Currency", style = MaterialTheme.typography.labelLarge, color = InkSecondary)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        SettingsViewModel.CURRENCIES.forEach { code ->
                            FilterChip(
                                selected = currency == code,
                                onClick = { currency = code },
                                label = { Text(code) },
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
                                    logoUri = logoUri,
                                    currency = currency
                                )
                            ) {
                                scope.launch { snackbarHostState.showSnackbar("Studio settings saved to Firestore.") }
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = SagePrimary),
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
                colors = CardDefaults.cardColors(containerColor = WarmSurface),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, WarmBorder, RoundedCornerShape(16.dp))
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.padding(16.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Default.Security, contentDescription = null, tint = SagePrimary)
                        Text("Workspace Role View", style = MaterialTheme.typography.titleMedium, color = InkPrimary)
                    }
                    Text(
                        text = "Switch between Admin, Manager, or Member Portal workspace layouts.",
                        style = MaterialTheme.typography.bodySmall,
                        color = InkMuted
                    )
                    HorizontalDivider(color = WarmBorder)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        UserRole.entries.forEach { role ->
                            FilterChip(
                                selected = state.settings.activeRole == role.name,
                                onClick = {
                                    viewModel.switchRole(role) {
                                        scope.launch { snackbarHostState.showSnackbar("Switched to ${role.name} view") }
                                    }
                                },
                                label = { Text(role.name) },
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
                colors = CardDefaults.cardColors(containerColor = WarmSurface),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, WarmBorder, RoundedCornerShape(16.dp))
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.padding(16.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Default.CloudDone, contentDescription = null, tint = SagePrimary)
                        Text("Cloud Firestore Sync Summary", style = MaterialTheme.typography.titleMedium, color = InkPrimary)
                    }
                    Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                        Text("Enrolled Members", color = InkSecondary)
                        Text("${state.memberCount}", fontWeight = FontWeight.Bold, color = InkPrimary)
                    }
                    Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                        Text("Trial Leads Database", color = InkSecondary)
                        Text("${state.leadCount}", fontWeight = FontWeight.Bold, color = InkPrimary)
                    }
                    Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                        Text("Active Packages", color = InkSecondary)
                        Text("${state.packageCount}", fontWeight = FontWeight.Bold, color = InkPrimary)
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(16.dp)) }
    }
}
