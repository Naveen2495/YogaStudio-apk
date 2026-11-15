package com.samyukthayoga.studio.ui.screens.booktrial

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.NightsStay
import androidx.compose.material.icons.filled.SelfImprovement
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Spa
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.samyukthayoga.studio.ui.components.StatusPill
import com.samyukthayoga.studio.ui.components.StudioLogoImage
import com.samyukthayoga.studio.ui.theme.InkMuted
import com.samyukthayoga.studio.ui.theme.InkPrimary
import com.samyukthayoga.studio.ui.theme.InkSecondary
import com.samyukthayoga.studio.ui.theme.SageDeep
import com.samyukthayoga.studio.ui.theme.SagePrimary
import com.samyukthayoga.studio.ui.theme.SageSoft
import com.samyukthayoga.studio.ui.theme.StatusActive
import com.samyukthayoga.studio.ui.theme.StatusActiveBg
import com.samyukthayoga.studio.ui.theme.StatusDanger
import com.samyukthayoga.studio.ui.theme.StatusWarningBg
import com.samyukthayoga.studio.ui.theme.TerracottaPrimary
import com.samyukthayoga.studio.ui.theme.TerracottaSoft
import com.samyukthayoga.studio.ui.theme.WarmBorder
import com.samyukthayoga.studio.ui.theme.WarmSandBg
import com.samyukthayoga.studio.ui.theme.WarmSurface
import com.samyukthayoga.studio.ui.theme.WarmSurfaceSubtle
import java.time.Instant
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun BookFreeTrialScreen(
    viewModel: BookFreeTrialViewModel,
    showBackButton: Boolean = false,
    onBack: () -> Unit = {}
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    var showDatePicker by remember { mutableStateOf(false) }

    val passLead = state.bookedPassLead
    val qrBmp = state.qrBitmap
    LaunchedEffect(passLead?.bookingId) {
        if (passLead != null && qrBmp != null) {
            val fullPassBitmap = viewModel.generateFullPassCardBitmap(context, passLead, qrBmp)
            viewModel.savePassToDownloads(context, fullPassBitmap, passLead.passNumber)
            viewModel.setFullPassBitmap(fullPassBitmap)
            viewModel.setPassDownloaded(true)
        }
    }

    LazyColumn(
        verticalArrangement = Arrangement.spacedBy(14.dp),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        modifier = Modifier
            .fillMaxSize()
            .background(WarmSandBg)
    ) {
        // 1. Official Samyuktha Yoga Academy Hero + ₹199 Trial Offer Banner
        item {
            Card(
                shape = RoundedCornerShape(22.dp),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Brush.linearGradient(listOf(SageDeep, SagePrimary)))
                        .padding(20.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            if (showBackButton) {
                                IconButton(
                                    onClick = onBack,
                                    modifier = Modifier.testTag("book_trial_back_button")
                                ) {
                                    Icon(
                                        Icons.AutoMirrored.Filled.ArrowBack,
                                        contentDescription = "Back",
                                        tint = WarmSurface
                                    )
                                }
                            }
                            StudioLogoImage(logoUri = "", size = 48.dp)
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Samyuktha Yoga Academy",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = WarmSurface,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "Realign, transform and thrive • Whitefield",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = SageSoft
                                )
                            }
                        }

                        Text(
                            text = "Book Your Trial Yoga Class",
                            style = MaterialTheme.typography.headlineMedium,
                            color = WarmSurface,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Experience authentic Hatha Yoga, Vinyasa Flow & therapeutic breathwork in small batches with personalized guidance before choosing a membership.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = WarmSurface.copy(alpha = 0.92f)
                        )

                        // Signature ₹199 Adjustable Trial Offer Pill
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(WarmSurface.copy(alpha = 0.16f))
                                .border(1.dp, WarmSurface.copy(alpha = 0.3f), RoundedCornerShape(14.dp))
                                .padding(horizontal = 14.dp, vertical = 10.dp)
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(SagePrimary)
                                    .padding(horizontal = 10.dp, vertical = 6.dp)
                            ) {
                                Text(
                                    text = "FREE",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = WarmSurface
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Complimentary Trial Pass",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = WarmSurface
                                )
                                Text(
                                    text = "Experience authentic yoga practice with expert guidance at zero cost.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = SageSoft
                                )
                            }
                        }

                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            TrialFeatureTag("Traditional Hatha & Vinyasa")
                            TrialFeatureTag("Small Batch Attention")
                            TrialFeatureTag("Beginner Friendly")
                            TrialFeatureTag("Mon – Fri Slots")
                        }

                        // Web Booking Link Quick Share Action
                        OutlinedButton(
                            onClick = {
                                val url = com.samyukthayoga.studio.data.repository.StudioRepository.PUBLIC_BOOKING_URL
                                val msg = "Namaste! Book your free trial yoga session at Samyuktha Yoga Academy (Whitefield) without installing any app:\n$url"
                                val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    putExtra(Intent.EXTRA_TEXT, msg)
                                    putExtra(Intent.EXTRA_SUBJECT, "Samyuktha Yoga Free Trial Session")
                                }
                                context.startActivity(Intent.createChooser(sendIntent, "Share Booking Link"))
                            },
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = WarmSurface),
                            border = androidx.compose.foundation.BorderStroke(1.dp, WarmSurface.copy(alpha = 0.45f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(44.dp)
                                .testTag("book_trial_share_web_link_button")
                        ) {
                            Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Share Booking Link (No App Required)", style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }
            }
        }

        val passLead = state.bookedPassLead
        if (passLead != null) {
            // Confirmed QR Trial Pass Ticket View matching the exact uploaded pass image design
            item {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = WarmSurface),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.5.dp, TerracottaPrimary.copy(alpha = 0.5f), RoundedCornerShape(20.dp))
                        .drawBehind {
                            drawRect(
                                color = TerracottaPrimary,
                                size = androidx.compose.ui.geometry.Size(10.dp.toPx(), size.height)
                            )
                        }
                        .testTag("trial_qr_pass_card")
                ) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 24.dp, end = 20.dp, top = 20.dp, bottom = 20.dp)
                    ) {
                        // Logo and Tagline
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            StudioLogoImage(logoUri = "", size = 36.dp)
                            Text(
                                text = "Realign, transform, and thrive.",
                                style = MaterialTheme.typography.bodySmall,
                                color = InkMuted,
                                fontStyle = FontStyle.Italic
                            )
                        }

                        // Header Label & Title
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = "YOUR ENTRY PASS",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = TerracottaPrimary
                            )
                            Text(
                                text = "TRIAL YOGA SESSION",
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = InkPrimary
                            )
                        }

                        // Details Grid & QR side by side
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Row(horizontalArrangement = Arrangement.spacedBy(24.dp)) {
                                    Column {
                                        Text("PASS NUMBER", style = MaterialTheme.typography.labelSmall, color = InkMuted, fontWeight = FontWeight.Bold)
                                        Text(passLead.passNumber, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold, color = InkPrimary)
                                    }
                                    Column {
                                        Text("VALID FOR", style = MaterialTheme.typography.labelSmall, color = InkMuted, fontWeight = FontWeight.Bold)
                                        Text("ONE TRIAL", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold, color = InkPrimary)
                                    }
                                }

                                Row(horizontalArrangement = Arrangement.spacedBy(24.dp)) {
                                    Column {
                                        Text("DATE", style = MaterialTheme.typography.labelSmall, color = InkMuted, fontWeight = FontWeight.Bold)
                                        Text(passLead.trialDate, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold, color = InkPrimary)
                                    }
                                    Column {
                                        Text("SESSION TIME", style = MaterialTheme.typography.labelSmall, color = InkMuted, fontWeight = FontWeight.Bold)
                                        Text(passLead.trialTime, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold, color = InkPrimary)
                                    }
                                }

                                Row(horizontalArrangement = Arrangement.spacedBy(24.dp)) {
                                    Column {
                                        Text("LOCATION", style = MaterialTheme.typography.labelSmall, color = InkMuted, fontWeight = FontWeight.Bold)
                                        Text("Borewell Road, Whitefield", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold, color = InkPrimary)
                                    }
                                    Column {
                                        Text("MEMBER", style = MaterialTheme.typography.labelSmall, color = InkMuted, fontWeight = FontWeight.Bold)
                                        Text(passLead.fullName, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold, color = InkPrimary)
                                    }
                                }
                            }

                            if (qrBmp != null) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    modifier = Modifier.padding(start = 8.dp)
                                ) {
                                    Image(
                                        bitmap = qrBmp.asImageBitmap(),
                                        contentDescription = "QR Pass",
                                        modifier = Modifier
                                            .size(110.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .border(1.dp, WarmBorder, RoundedCornerShape(10.dp))
                                            .padding(6.dp)
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = "SCAN AT ENTRY",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = TerracottaPrimary
                                    )
                                }
                            }
                        }

                        // Callout Box (Light tan background) containing all requested notices
                        Column(
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(WarmSurfaceSubtle)
                                .padding(16.dp)
                        ) {
                            Text(
                                text = "✨ Thank you for booking your session!",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = TerracottaPrimary
                            )
                            Text(
                                text = "Please arrive at the location at least 5 minutes before your scheduled time.",
                                style = MaterialTheme.typography.bodySmall,
                                color = InkSecondary
                            )
                            Text(
                                text = "If you miss the session, a new pass must be purchased for ₹299.",
                                style = MaterialTheme.typography.bodySmall,
                                color = InkSecondary
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "We provide only one complimentary (free) pass.",
                                style = MaterialTheme.typography.bodySmall,
                                color = InkMuted
                            )
                            Text(
                                text = "Thank you for your understanding.",
                                style = MaterialTheme.typography.bodySmall,
                                color = InkMuted
                            )
                            Text(
                                text = "We look forward to seeing you!",
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Medium,
                                color = InkPrimary
                            )
                        }

                        // Automatic download notice indicator
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(StatusActiveBg)
                                .padding(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Icon(Icons.Default.CheckCircle, contentDescription = null, tint = StatusActive, modifier = Modifier.size(16.dp))
                            Text(
                                text = "Entire trial pass card downloaded automatically to Downloads",
                                style = MaterialTheme.typography.labelSmall,
                                color = StatusActive,
                                fontWeight = FontWeight.SemiBold
                            )
                        }

                        // Action Buttons
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                            OutlinedButton(
                                onClick = {
                                    val fullCardBmp = state.fullPassBitmap ?: (qrBmp?.let {
                                        viewModel.generateFullPassCardBitmap(context, passLead, it)
                                    })
                                    if (fullCardBmp != null) {
                                        val uri = viewModel.cachePassForSharing(context, fullCardBmp, passLead.passNumber)
                                        if (uri != null) {
                                            val intent = Intent(Intent.ACTION_SEND).apply {
                                                type = "image/png"
                                                putExtra(Intent.EXTRA_STREAM, uri)
                                                putExtra(Intent.EXTRA_SUBJECT, "Samyuktha Yoga Trial Pass (${passLead.passNumber})")
                                                putExtra(Intent.EXTRA_TEXT, "Here is my Samyuktha Yoga Trial Session Pass for ${passLead.trialDate} at ${passLead.trialTime}.")
                                                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                            }
                                            context.startActivity(Intent.createChooser(intent, "Share Trial Pass"))
                                            return@OutlinedButton
                                        }
                                    }
                                    val shareText = buildString {
                                        appendLine("Samyuktha Yoga Academy — Trial Class Pass")
                                        appendLine("Guest: ${passLead.fullName}")
                                        appendLine("Pass No: ${passLead.passNumber} (${passLead.bookingId})")
                                        appendLine("Date: ${passLead.trialDate}")
                                        appendLine("Batch: ${passLead.trialTime}")
                                        appendLine("Location: Borewell Road, Whitefield")
                                    }
                                    val intent = Intent(Intent.ACTION_SEND).apply {
                                        type = "text/plain"
                                        putExtra(Intent.EXTRA_SUBJECT, "Samyuktha Yoga Trial Pass (${passLead.passNumber})")
                                        putExtra(Intent.EXTRA_TEXT, shareText)
                                    }
                                    context.startActivity(Intent.createChooser(intent, "Share Trial Pass"))
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("trial_share_pass_button")
                            ) {
                                Icon(Icons.Default.Share, contentDescription = null)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Share Pass")
                            }

                            Button(
                                onClick = viewModel::resetForm,
                                colors = ButtonDefaults.buttonColors(containerColor = SagePrimary),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("trial_book_another_button")
                            ) { Text("Book Another") }
                        }
                    }
                }
            }
        } else {
            // Section 1: Personal Details
            item {
                BookingSectionCard(
                    stepNumber = "1",
                    title = "Participant Details",
                    subtitle = "Tell us who is joining the mat"
                ) {
                    state.formError?.let {
                        Text(
                            text = it,
                            color = StatusDanger,
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Medium
                        )
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = state.firstName,
                            onValueChange = viewModel::updateFirstName,
                            label = { Text("First Name *") },
                            singleLine = true,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("book_trial_first_name")
                        )
                        OutlinedTextField(
                            value = state.lastName,
                            onValueChange = viewModel::updateLastName,
                            label = { Text("Last Name") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    OutlinedTextField(
                        value = state.mobile,
                        onValueChange = viewModel::updateMobile,
                        label = { Text("WhatsApp / Mobile Number *") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("book_trial_mobile")
                    )

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = state.age,
                            onValueChange = viewModel::updateAge,
                            label = { Text("Age (Yrs)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = state.bodyWeight,
                            onValueChange = viewModel::updateBodyWeight,
                            label = { Text("Weight (kg)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Text("Gender", style = MaterialTheme.typography.labelLarge, color = InkSecondary)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("Female", "Male", "Other").forEach { g ->
                            FilterChip(
                                selected = state.gender == g,
                                onClick = { viewModel.updateGender(g) },
                                label = { Text(g) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = SageSoft,
                                    selectedLabelColor = SagePrimary
                                )
                            )
                        }
                    }
                }
            }

            // Section 2: Date & Batch Timing
            item {
                BookingSectionCard(
                    stepNumber = "2",
                    title = "Select Date & Batch Timing",
                    subtitle = "Weekday studio sessions (Mon – Fri)"
                ) {
                    Text("Upcoming Weekdays", style = MaterialTheme.typography.labelLarge, color = InkSecondary)
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                    ) {
                        val dayFmt = DateTimeFormatter.ofPattern("EEE\nd MMM", Locale.ENGLISH)
                        state.upcomingWeekdays.forEach { d ->
                            val selected = state.trialDate == d
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(if (selected) SagePrimary else WarmSurfaceSubtle)
                                    .border(
                                        1.dp,
                                        if (selected) SagePrimary else WarmBorder,
                                        RoundedCornerShape(12.dp)
                                    )
                                    .clickable { viewModel.selectTrialDate(d) }
                                    .padding(horizontal = 14.dp, vertical = 10.dp)
                                    .testTag("trial_quick_date_$d")
                            ) {
                                Text(
                                    text = d.format(dayFmt),
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (selected) WarmSurface else InkPrimary
                                )
                            }
                        }
                    }

                    OutlinedButton(
                        onClick = { showDatePicker = true },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("book_trial_date_button")
                    ) {
                        Icon(Icons.Default.CalendarMonth, contentDescription = "Pick trial date")
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            "Chosen Date: ${
                                state.trialDate.format(
                                    DateTimeFormatter.ofPattern("EEE, d MMM yyyy", Locale.ENGLISH)
                                )
                            }"
                        )
                    }

                    state.dateError?.let {
                        Text(it, color = StatusDanger, style = MaterialTheme.typography.bodySmall)
                    }

                    HorizontalDivider(color = WarmBorder)

                    SlotGroupHeader(icon = Icons.Default.WbSunny, title = "Morning Batches")
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        BookFreeTrialViewModel.MORNING_SLOTS.forEach { slot ->
                            BatchSlotChip(
                                label = slot,
                                selected = state.trialTime == slot,
                                onClick = { viewModel.updateTrialTime(slot) }
                            )
                        }
                    }

                    SlotGroupHeader(icon = Icons.Default.NightsStay, title = "Evening Batches")
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        BookFreeTrialViewModel.EVENING_SLOTS.forEach { slot ->
                            BatchSlotChip(
                                label = slot,
                                selected = state.trialTime == slot,
                                onClick = { viewModel.updateTrialTime(slot) }
                            )
                        }
                    }
                }
            }

            // Section 3: Practice Experience, Yoga Mat & Health Profile
            item {
                BookingSectionCard(
                    stepNumber = "3",
                    title = "Practice & Health Profile",
                    subtitle = "Helps our teachers tailor posture modifications"
                ) {
                    Text("Yoga Experience", style = MaterialTheme.typography.labelLarge, color = InkSecondary)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        BookFreeTrialViewModel.EXPERIENCE_LEVELS.forEach { exp ->
                            FilterChip(
                                selected = state.yogaExperience == exp,
                                onClick = { viewModel.updateExperience(exp) },
                                label = { Text(exp) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = SageSoft,
                                    selectedLabelColor = SagePrimary
                                )
                            )
                        }
                    }

                    Text("Do you have a yoga mat?", style = MaterialTheme.typography.labelLarge, color = InkSecondary)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        BookFreeTrialViewModel.MAT_OPTIONS.forEach { matOpt ->
                            val selected = state.hasYogaMat == matOpt
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(if (selected) SageSoft else WarmSurfaceSubtle)
                                    .border(
                                        1.dp,
                                        if (selected) SagePrimary else WarmBorder,
                                        RoundedCornerShape(12.dp)
                                    )
                                    .clickable { viewModel.updateHasYogaMat(matOpt) }
                                    .padding(horizontal = 12.dp, vertical = 12.dp)
                            ) {
                                Text(
                                    text = if (matOpt.startsWith("Yes")) "I have my own mat" else "Need studio mat",
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                                    color = if (selected) SagePrimary else InkPrimary
                                )
                            }
                        }
                    }

                    Text("Health Considerations (Optional)", style = MaterialTheme.typography.labelLarge, color = InkSecondary)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        BookFreeTrialViewModel.HEALTH_CONDITIONS.forEach { cond ->
                            FilterChip(
                                selected = cond in state.selectedHealthConditions,
                                onClick = { viewModel.toggleHealthCondition(cond) },
                                label = { Text(cond) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = TerracottaSoft,
                                    selectedLabelColor = TerracottaPrimary
                                )
                            )
                        }
                    }
                }
            }

            // Section 4: Summary & Confirm CTA
            item {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = WarmSurface),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, SagePrimary.copy(alpha = 0.4f), RoundedCornerShape(18.dp))
                ) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.padding(16.dp)
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Booking Summary", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = InkPrimary)
                            StatusPill("Free Trial", StatusActiveBg, StatusActive)
                        }
                        PassInfoRow(
                            "Participant",
                            "${state.firstName.ifBlank { "Guest" }} ${state.lastName}".trim()
                        )
                        PassInfoRow(
                            "Trial Schedule",
                            "${state.trialDate.format(DateTimeFormatter.ofPattern("EEE, d MMM", Locale.ENGLISH))} • ${state.trialTime}"
                        )
                        PassInfoRow("Experience", state.yogaExperience)

                        Button(
                            enabled = !state.isSubmitting,
                            onClick = viewModel::submitBooking,
                            colors = ButtonDefaults.buttonColors(containerColor = SagePrimary),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp)
                                .testTag("book_trial_submit_button")
                        ) {
                            Icon(Icons.Default.CheckCircle, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = if (state.isSubmitting) "Generating Pass..." else "Confirm Trial Session & Get QR Pass",
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }
        }

        // Studio Location, What to Bring & Direct Help Card (matches yoga.samyukthayoga.com/book-trial)
        item {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = WarmSurface),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, WarmBorder, RoundedCornerShape(18.dp))
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.padding(16.dp)
                ) {
                    Text(
                        text = "Before You Arrive",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = InkPrimary
                    )
                    ChecklistRow(Icons.Default.AccessTime, "Arrive 10 minutes early for studio orientation and posture briefing.")
                    ChecklistRow(Icons.Default.SelfImprovement, "Wear comfortable, breathable yoga attire; practice on an empty/light stomach.")
                    ChecklistRow(Icons.Default.Verified, "Enjoy your complimentary trial session with expert teachers in Whitefield.")

                    HorizontalDivider(color = WarmBorder)

                    Row(
                        verticalAlignment = Alignment.Top,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(Icons.Default.LocationOn, contentDescription = null, tint = SagePrimary)
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Samyuktha Yoga Academy — Whitefield", style = MaterialTheme.typography.titleSmall, color = InkPrimary)
                            Text(
                                text = "2nd Floor, The Sujatha Nagesh T Building, near Ambedkar Circle (adj. Dhaba Square), Borewell Road, Nallurhalli, Whitefield, Bengaluru – 560066",
                                style = MaterialTheme.typography.bodySmall,
                                color = InkMuted
                            )
                        }
                    }

                    OutlinedButton(
                        onClick = {
                            runCatching {
                                context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:+918892213318")))
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("book_trial_call_studio_button")
                    ) {
                        Icon(Icons.Default.Call, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Call Studio: +91 88922 13318")
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(16.dp)) }
    }

    if (showDatePicker) {
        val pickerState = rememberDatePickerState(
            initialSelectedDateMillis = state.trialDate.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
        )
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        pickerState.selectedDateMillis?.let { millis ->
                            viewModel.selectTrialDate(Instant.ofEpochMilli(millis).atZone(ZoneOffset.UTC).toLocalDate())
                        }
                        showDatePicker = false
                    }
                ) { Text("Select") }
            },
            dismissButton = { TextButton(onClick = { showDatePicker = false }) { Text("Cancel") } }
        ) { DatePicker(state = pickerState) }
    }
}

@Composable
private fun TrialFeatureTag(text: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        modifier = Modifier
            .clip(RoundedCornerShape(999.dp))
            .background(WarmSurface.copy(alpha = 0.14f))
            .padding(horizontal = 10.dp, vertical = 5.dp)
    ) {
        Icon(Icons.Default.Spa, contentDescription = null, tint = SageSoft, modifier = Modifier.size(13.dp))
        Text(text = text, style = MaterialTheme.typography.labelSmall, color = WarmSurface)
    }
}

@Composable
private fun BookingSectionCard(
    stepNumber: String,
    title: String,
    subtitle: String,
    content: @Composable () -> Unit
) {
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = WarmSurface),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, WarmBorder, RoundedCornerShape(18.dp))
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.padding(16.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(SagePrimary)
                ) {
                    Text(stepNumber, style = MaterialTheme.typography.labelLarge, color = WarmSurface, fontWeight = FontWeight.Bold)
                }
                Column {
                    Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = InkPrimary)
                    Text(subtitle, style = MaterialTheme.typography.bodySmall, color = InkMuted)
                }
            }
            content()
        }
    }
}

@Composable
private fun SlotGroupHeader(icon: ImageVector, title: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Icon(icon, contentDescription = null, tint = TerracottaPrimary, modifier = Modifier.size(16.dp))
        Text(title, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold, color = InkSecondary)
    }
}

@Composable
private fun BatchSlotChip(label: String, selected: Boolean, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .background(if (selected) SagePrimary else WarmSurfaceSubtle)
            .border(1.dp, if (selected) SagePrimary else WarmBorder, RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 10.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            color = if (selected) WarmSurface else InkPrimary
        )
    }
}

@Composable
private fun PassInfoRow(label: String, value: String) {
    Row(
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier.fillMaxWidth()
    ) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = InkMuted)
        Spacer(modifier = Modifier.width(8.dp))
        Text(value, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold, color = InkPrimary)
    }
}

@Composable
private fun ChecklistRow(icon: ImageVector, text: String) {
    Row(verticalAlignment = Alignment.Top, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Icon(icon, contentDescription = null, tint = SagePrimary, modifier = Modifier.size(18.dp))
        Text(text = text, style = MaterialTheme.typography.bodySmall, color = InkSecondary)
    }
}
