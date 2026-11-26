package com.samyukthayoga.studio.ui.screens.membership

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.samyukthayoga.studio.data.model.AttendanceEntity
import com.samyukthayoga.studio.data.model.LeadEntity
import com.samyukthayoga.studio.data.model.MemberEntity
import com.samyukthayoga.studio.data.model.PackageEntity
import com.samyukthayoga.studio.data.repository.StudioRepository
import com.samyukthayoga.studio.ui.components.AvatarBadge
import com.samyukthayoga.studio.ui.components.StatusPill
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
import com.samyukthayoga.studio.ui.theme.BookTrialOnClay
import com.samyukthayoga.studio.ui.theme.SageDeep
import java.io.File
import java.time.LocalDate

@Composable
private fun bookTrialFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedTextColor = BookTrialInk,
    unfocusedTextColor = BookTrialInk,
    focusedContainerColor = BookTrialInputSurface,
    unfocusedContainerColor = BookTrialInputSurface,
    focusedBorderColor = BookTrialClay,
    unfocusedBorderColor = BookTrialBorder,
    focusedLabelColor = BookTrialClayDark,
    unfocusedLabelColor = BookTrialInkSoft,
    focusedTrailingIconColor = BookTrialClayDark,
    unfocusedTrailingIconColor = BookTrialInkSoft,
    cursorColor = BookTrialClay
)

private fun copyPickerUriToInternalStorage(context: Context, uri: Uri, prefix: String): String {
    return runCatching {
        val dir = File(context.filesDir, "photos").apply { mkdirs() }
        val file = File(dir, "${prefix}_${System.currentTimeMillis()}.jpg")
        context.contentResolver.openInputStream(uri)?.use { input ->
            file.outputStream().use { output -> input.copyTo(output) }
        }
        Uri.fromFile(file).toString()
    }.getOrDefault(uri.toString())
}

private fun createMemberCameraTarget(context: Context): Pair<File, Uri> {
    val dir = File(context.filesDir, "photos").apply { mkdirs() }
    val file = File(dir, "member_cam_${System.currentTimeMillis()}.jpg")
    val contentUri = FileProvider.getUriForFile(
        context,
        "${context.packageName}.fileprovider",
        file
    )
    return file to contentUri
}

@Composable
fun MemberEditorDialog(
    initialMember: MemberEntity?,
    packages: List<PackageEntity>,
    onComputeExpiry: suspend (String, String) -> String,
    onDismiss: () -> Unit,
    onSave: (MemberEntity) -> Unit
) {
    val context = LocalContext.current
    var name by remember { mutableStateOf(initialMember?.name.orEmpty()) }
    var mobile by remember { mutableStateOf(initialMember?.mobile.orEmpty()) }
    var gender by remember { mutableStateOf(initialMember?.gender?.ifBlank { "Female" } ?: "Female") }
    var age by remember { mutableStateOf(initialMember?.age.orEmpty()) }
    var plan by remember {
        mutableStateOf(
            initialMember?.plan?.ifBlank { packages.firstOrNull()?.name ?: "Monthly Standard" }
                ?: packages.firstOrNull()?.name ?: "Monthly Standard"
        )
    }
    var startDate by remember {
        mutableStateOf(
            initialMember?.startDate?.takeIf { it.isNotBlank() }?.let { StudioRepository.formatDisplayDate(it) }
                ?: StudioRepository.formatDisplayDate(LocalDate.now())
        )
    }
    var expires by remember {
        mutableStateOf(
            initialMember?.expires?.takeIf { it.isNotBlank() }?.let { StudioRepository.formatDisplayDate(it) }.orEmpty()
        )
    }
    var healthConditions by remember { mutableStateOf(initialMember?.healthConditions.orEmpty()) }
    var preferredSlot by remember { mutableStateOf(initialMember?.preferredSlot.orEmpty()) }
    var photoUri by remember { mutableStateOf(initialMember?.photoUri.orEmpty()) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    var planMenuExpanded by remember { mutableStateOf(false) }
    var genderMenuExpanded by remember { mutableStateOf(false) }

    var pendingCameraPath by rememberSaveable { mutableStateOf<String?>(null) }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            photoUri = copyPickerUriToInternalStorage(context, uri, "member")
            errorMsg = null
        }
    }

    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success ->
        val path = pendingCameraPath
        if (success && !path.isNullOrBlank()) {
            val capturedFile = File(path)
            if (capturedFile.exists() && capturedFile.length() > 0L) {
                photoUri = Uri.fromFile(capturedFile).toString()
                errorMsg = null
            }
        }
        pendingCameraPath = null
    }

    val launchCameraCapture = {
        runCatching {
            val (file, contentUri) = createMemberCameraTarget(context)
            pendingCameraPath = file.absolutePath
            cameraLauncher.launch(contentUri)
        }.onFailure {
            pendingCameraPath = null
            errorMsg = "No camera app available on this device. Use Gallery instead."
        }
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            launchCameraCapture()
        } else {
            errorMsg = "Camera permission is required to take a photo. You can also upload from Gallery."
        }
    }

    LaunchedEffect(startDate, plan) {
        val initialFormattedStart = initialMember?.startDate
            ?.takeIf { it.isNotBlank() }
            ?.let { StudioRepository.formatDisplayDate(it) }
            .orEmpty()
        if (initialMember == null || initialMember.plan != plan || initialFormattedStart != startDate || expires.isBlank()) {
            expires = onComputeExpiry(startDate, plan)
        }
    }

    val fieldColors = bookTrialFieldColors()

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = BookTrialCardSurface,
        titleContentColor = BookTrialInk,
        textContentColor = BookTrialInkSoft,
        title = { Text(if (initialMember == null) "Add New Member" else "Edit Member") },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 460.dp)
                    .verticalScroll(rememberScrollState())
            ) {
                errorMsg?.let { Text(it, color = BookTrialError, style = MaterialTheme.typography.bodySmall) }

                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    AvatarBadge(name = name.ifBlank { "M" }, photoUri = photoUri, size = 56.dp)
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.weight(1f)) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            Button(
                                onClick = {
                                    val hasCameraPermission = ContextCompat.checkSelfPermission(
                                        context,
                                        Manifest.permission.CAMERA
                                    ) == PackageManager.PERMISSION_GRANTED
                                    if (hasCameraPermission) {
                                        launchCameraCapture()
                                    } else {
                                        cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = BookTrialClay,
                                    contentColor = BookTrialOnClay
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("member_camera_button")
                            ) {
                                Icon(Icons.Default.PhotoCamera, contentDescription = "Take photo with camera")
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Camera")
                            }
                            OutlinedButton(
                                onClick = {
                                    photoPicker.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                    )
                                },
                                colors = ButtonDefaults.outlinedButtonColors(
                                    containerColor = BookTrialInputSurface,
                                    contentColor = BookTrialClayDark
                                ),
                                border = BorderStroke(1.dp, BookTrialClay),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("member_photo_picker_button")
                            ) {
                                Icon(Icons.Default.PhotoLibrary, contentDescription = "Pick photo from gallery")
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Gallery")
                            }
                        }
                        if (photoUri.isNotBlank()) {
                            TextButton(
                                onClick = { photoUri = "" },
                                modifier = Modifier.testTag("member_photo_remove_button")
                            ) {
                                Text("Remove Photo", color = BookTrialError)
                            }
                        }
                    }
                }

                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Full Name *") },
                    singleLine = true,
                    colors = fieldColors,
                    modifier = Modifier.fillMaxWidth().testTag("member_editor_name_input")
                )

                OutlinedTextField(
                    value = mobile,
                    onValueChange = { mobile = it },
                    label = { Text("Phone Number *") },
                    singleLine = true,
                    colors = fieldColors,
                    modifier = Modifier.fillMaxWidth().testTag("member_editor_mobile_input")
                )

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    Box(modifier = Modifier.weight(1f)) {
                        OutlinedTextField(
                            value = gender,
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("Gender") },
                            trailingIcon = { Icon(Icons.Default.ArrowDropDown, contentDescription = null) },
                            colors = fieldColors,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Box(modifier = Modifier.matchParentSize().clickable { genderMenuExpanded = true })
                        DropdownMenu(
                            expanded = genderMenuExpanded,
                            onDismissRequest = { genderMenuExpanded = false },
                            modifier = Modifier.background(BookTrialCardSurface)
                        ) {
                            listOf("Female", "Male", "Other").forEach { option ->
                                DropdownMenuItem(
                                    text = { Text(option, color = BookTrialInk) },
                                    onClick = {
                                        gender = option
                                        genderMenuExpanded = false
                                    }
                                )
                            }
                        }
                    }
                    OutlinedTextField(
                        value = age,
                        onValueChange = { age = it },
                        label = { Text("Age") },
                        singleLine = true,
                        colors = fieldColors,
                        modifier = Modifier.weight(0.7f)
                    )
                }

                Box(modifier = Modifier.fillMaxWidth()) {
                    OutlinedTextField(
                        value = plan,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Membership Plan") },
                        trailingIcon = { Icon(Icons.Default.ArrowDropDown, contentDescription = null) },
                        colors = fieldColors,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Box(modifier = Modifier.matchParentSize().clickable { planMenuExpanded = true })
                    DropdownMenu(
                        expanded = planMenuExpanded,
                        onDismissRequest = { planMenuExpanded = false },
                        modifier = Modifier.background(BookTrialCardSurface)
                    ) {
                        packages.forEach { pkg ->
                            DropdownMenuItem(
                                text = { Text("${pkg.name} (${pkg.duration})", color = BookTrialInk) },
                                onClick = {
                                    plan = pkg.name
                                    planMenuExpanded = false
                                }
                            )
                        }
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedTextField(
                        value = startDate,
                        onValueChange = { startDate = it },
                        label = { Text("Start (DD-MM-YYYY)") },
                        singleLine = true,
                        colors = fieldColors,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = expires,
                        onValueChange = { expires = it },
                        label = { Text("Expires") },
                        singleLine = true,
                        colors = fieldColors,
                        modifier = Modifier.weight(1f)
                    )
                }

                OutlinedTextField(
                    value = preferredSlot,
                    onValueChange = { preferredSlot = it },
                    label = { Text("Preferred Time Slot") },
                    singleLine = true,
                    colors = fieldColors,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = healthConditions,
                    onValueChange = { healthConditions = it },
                    label = { Text("Health Notes / Conditions") },
                    colors = fieldColors,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (name.trim().isEmpty() || mobile.trim().isEmpty()) {
                        errorMsg = "Name and phone number are required."
                        return@Button
                    }
                    val updatedMember = (initialMember?.copy(
                        name = name.trim(),
                        mobile = mobile.trim(),
                        gender = gender,
                        age = age.trim(),
                        plan = plan,
                        startDate = startDate.trim(),
                        expires = expires.trim(),
                        healthConditions = healthConditions.trim(),
                        preferredSlot = preferredSlot.trim(),
                        photoUri = photoUri
                    ) ?: MemberEntity(
                        id = "",
                        name = name.trim(),
                        mobile = mobile.trim(),
                        gender = gender,
                        age = age.trim(),
                        plan = plan,
                        status = "Active",
                        startDate = startDate.trim(),
                        expires = expires.trim(),
                        healthConditions = healthConditions.trim(),
                        preferredSlot = preferredSlot.trim(),
                        photoUri = photoUri
                    ))
                    onSave(updatedMember)
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = BookTrialClay,
                    contentColor = BookTrialOnClay
                ),
                modifier = Modifier.testTag("member_editor_save_button")
            ) {
                Text("Save Member")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel", color = BookTrialClayDark) }
        }
    )
}

@Composable
fun RenewMemberDialog(
    member: MemberEntity,
    packages: List<PackageEntity>,
    onDismiss: () -> Unit,
    onConfirmRenew: (newPlan: String, startDateIso: String) -> Unit
) {
    var selectedPlan by remember {
        mutableStateOf(member.plan.ifBlank { packages.firstOrNull()?.name ?: "Monthly Standard" })
    }
    var startDate by remember { mutableStateOf(StudioRepository.formatDisplayDate(LocalDate.now())) }
    var expanded by remember { mutableStateOf(false) }
    val fieldColors = bookTrialFieldColors()

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = BookTrialCardSurface,
        titleContentColor = BookTrialInk,
        textContentColor = BookTrialInkSoft,
        title = { Text("Renew Membership") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Renewing plan for ${member.name}", style = MaterialTheme.typography.bodyMedium, color = BookTrialInkSoft)
                Box(modifier = Modifier.fillMaxWidth()) {
                    OutlinedTextField(
                        value = selectedPlan,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Select Package") },
                        trailingIcon = { Icon(Icons.Default.ArrowDropDown, contentDescription = null) },
                        colors = fieldColors,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Box(modifier = Modifier.matchParentSize().clickable { expanded = true })
                    DropdownMenu(
                        expanded = expanded,
                        onDismissRequest = { expanded = false },
                        modifier = Modifier.background(BookTrialCardSurface)
                    ) {
                        packages.forEach { pkg ->
                            DropdownMenuItem(
                                text = { Text("${pkg.name} • ${pkg.duration}", color = BookTrialInk) },
                                onClick = {
                                    selectedPlan = pkg.name
                                    expanded = false
                                }
                            )
                        }
                    }
                }
                OutlinedTextField(
                    value = startDate,
                    onValueChange = { startDate = it },
                    label = { Text("Start Date (DD-MM-YYYY)") },
                    singleLine = true,
                    colors = fieldColors,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirmRenew(selectedPlan, startDate.trim()) },
                colors = ButtonDefaults.buttonColors(
                    containerColor = BookTrialClay,
                    contentColor = BookTrialOnClay
                ),
                modifier = Modifier.testTag("member_renew_confirm_button")
            ) {
                Text("Renew Plan")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel", color = BookTrialClayDark) }
        }
    )
}

@Composable
fun ImportFromTrialsDialog(
    trials: List<LeadEntity>,
    onDismiss: () -> Unit,
    onSelectTrial: (LeadEntity) -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = BookTrialCardSurface,
        titleContentColor = BookTrialInk,
        textContentColor = BookTrialInkSoft,
        title = { Text("Import from Recent Trials") },
        text = {
            if (trials.isEmpty()) {
                Text("No unconverted trial leads found from the last 30 days.", style = MaterialTheme.typography.bodyMedium, color = BookTrialInkMuted)
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth().heightIn(max = 340.dp)
                ) {
                    items(trials, key = { it.id }) { lead ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(BookTrialInputSurface)
                                .border(1.dp, BookTrialBorder, RoundedCornerShape(10.dp))
                                .clickable { onSelectTrial(lead) }
                                .padding(12.dp)
                                .testTag("import_trial_item_${lead.id}")
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(lead.fullName, style = MaterialTheme.typography.titleSmall, color = BookTrialInk)
                                Text("${lead.mobile} • Trial: ${StudioRepository.formatDisplayDate(lead.trialDate)}", style = MaterialTheme.typography.bodySmall, color = BookTrialInkMuted)
                            }
                            StatusPill("Select", BookTrialClaySoft, BookTrialClayDark)
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Close", color = BookTrialClayDark) } }
    )
}

@Composable
fun MemberAttendanceLogDialog(
    member: MemberEntity,
    logs: List<AttendanceEntity>,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = BookTrialCardSurface,
        titleContentColor = BookTrialInk,
        textContentColor = BookTrialInkSoft,
        title = { Text("${member.name} — Attendance") },
        text = {
            if (logs.isEmpty()) {
                Text("No check-ins recorded for ${member.name} yet.", style = MaterialTheme.typography.bodyMedium, color = BookTrialInkMuted)
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth().heightIn(max = 320.dp)
                ) {
                    items(logs, key = { it.id }) { log ->
                        Row(
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column {
                                Text(log.classType, style = MaterialTheme.typography.titleSmall, color = BookTrialInk)
                                Text("${StudioRepository.formatDisplayDate(log.date)} • ${log.time}", style = MaterialTheme.typography.bodySmall, color = BookTrialInkMuted)
                            }
                            StatusPill(log.status, BookTrialOliveSoft, SageDeep)
                        }
                        HorizontalDivider(color = BookTrialBorder, modifier = Modifier.padding(top = 6.dp))
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Close", color = BookTrialClayDark) } }
    )
}
