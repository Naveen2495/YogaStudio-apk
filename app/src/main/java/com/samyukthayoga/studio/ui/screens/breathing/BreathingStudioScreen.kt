package com.samyukthayoga.studio.ui.screens.breathing

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.samyukthayoga.studio.ui.components.BookTrialScreenGradient
import com.samyukthayoga.studio.ui.theme.BookTrialBorder
import com.samyukthayoga.studio.ui.theme.BookTrialCardSurface
import com.samyukthayoga.studio.ui.theme.BookTrialClay
import com.samyukthayoga.studio.ui.theme.BookTrialClayDark
import com.samyukthayoga.studio.ui.theme.BookTrialCream
import com.samyukthayoga.studio.ui.theme.BookTrialCreamDeep
import com.samyukthayoga.studio.ui.theme.BookTrialHeroGlow
import com.samyukthayoga.studio.ui.theme.BookTrialInk
import com.samyukthayoga.studio.ui.theme.BookTrialInkSoft
import com.samyukthayoga.studio.ui.theme.BookTrialSurfaceHover
import com.samyukthayoga.studio.ui.theme.CormorantGaramondFontFamily
import kotlin.math.roundToInt

@Composable
fun BreathingStudioScreen(
    viewModel: BreathingViewModel,
    modifier: Modifier = Modifier
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { _ -> }

    val startOrToggleBreathing: (String) -> Unit = remember(viewModel, context) {
        { exId ->
            val willStart = viewModel.uiState.value.activeRunningId != exId
            if (willStart &&
                Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
            ) {
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
            viewModel.togglePlay(exId)
        }
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_STOP) {
                viewModel.pauseAmbiencePreviewOnly()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            viewModel.pauseAmbiencePreviewOnly()
        }
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(BookTrialScreenGradient)
    ) {
        val isWideGrid = maxWidth >= 840.dp
        val isWideAudioBar = maxWidth >= 780.dp

        LazyColumn(
            verticalArrangement = Arrangement.spacedBy(20.dp),
            contentPadding = PaddingValues(bottom = 28.dp),
            modifier = Modifier
                .fillMaxSize()
                .testTag("breathing_studio_list")
        ) {
            // Hero Header + Audio Controls Bar
            item {
                BreathingHeroSection(
                    focusMode = state.focusMode,
                    voiceEnabled = state.voiceEnabled,
                    voiceVolume = state.voiceVolume,
                    ambienceEnabled = state.ambienceEnabled,
                    ambienceVolume = state.ambienceVolume,
                    ambienceTrackId = state.ambienceTrackId,
                    isWideAudioBar = isWideAudioBar,
                    onCallStudio = {
                        runCatching {
                            val dialIntent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:+918892213318"))
                            context.startActivity(dialIntent)
                        }
                    },
                    onToggleVoice = viewModel::toggleVoice,
                    onVoiceVolumeChange = viewModel::setVoiceVolume,
                    onToggleAmbience = viewModel::toggleAmbience,
                    onAmbienceVolumeChange = viewModel::setAmbienceVolume,
                    onSelectAmbienceTrack = viewModel::selectAmbienceTrack,
                    onToggleFocus = viewModel::toggleFocusMode
                )
            }

            // 4 Color-Themed Breathing Cards Grid
            if (isWideGrid) {
                val rows = BreathingCatalog.EXERCISES.chunked(2)
                rows.forEach { pair ->
                    item(key = "row_${pair.first().id}") {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(18.dp),
                            verticalAlignment = Alignment.Top,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp)
                        ) {
                            pair.forEach { ex ->
                                val cardState = state.cards[ex.id] ?: return@forEach
                                Box(modifier = Modifier.weight(1f)) {
                                    BreathingGridCardSlot(
                                        exercise = ex,
                                        cardState = cardState,
                                        state = state,
                                        viewModel = viewModel,
                                        onPlayToggle = { startOrToggleBreathing(ex.id) }
                                    )
                                }
                            }
                        }
                    }
                }
            } else {
                BreathingCatalog.EXERCISES.forEach { ex ->
                    item(key = "card_${ex.id}") {
                        val cardState = state.cards[ex.id] ?: return@item
                        Box(modifier = Modifier.padding(horizontal = 16.dp)) {
                            BreathingGridCardSlot(
                                exercise = ex,
                                cardState = cardState,
                                state = state,
                                viewModel = viewModel,
                                onPlayToggle = { startOrToggleBreathing(ex.id) }
                            )
                        }
                    }
                }
            }

            // Weekly Practice Analytics Bar Chart (hidden in Focus Mode)
            if (!state.focusMode) {
                item(key = "weekly_analytics") {
                    Box(modifier = Modifier.padding(horizontal = 16.dp)) {
                        WeeklyBreathingAnalyticsCard(weeklyHistory = state.weeklyHistory)
                    }
                }
            }
        }
    }

    // Fullscreen Guided Mode Dialog
    val fsExercise = state.fullscreenId?.let { id ->
        BreathingCatalog.EXERCISES.firstOrNull { it.id == id }
    }
    val fsCardState = fsExercise?.let { state.cards[it.id] }
    if (fsExercise != null && fsCardState != null) {
        Dialog(
            onDismissRequest = { viewModel.toggleFullscreen(null) },
            properties = DialogProperties(
                usePlatformDefaultWidth = false,
                decorFitsSystemWindows = false
            )
        ) {
            BackHandler {
                viewModel.toggleFullscreen(null)
            }
            val theme = fsExercise.theme
            Box(
                contentAlignment = Alignment.TopCenter,
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(theme.surfaceTop, theme.surfaceMid, theme.surfaceBottom)
                        )
                    )
                    .safeDrawingPadding()
                    .verticalScroll(rememberScrollState())
            ) {
                BreathingExerciseCard(
                    exercise = fsExercise,
                    cardState = fsCardState,
                    isRunning = state.activeRunningId == fsExercise.id,
                    isFullscreen = true,
                    focusMode = state.focusMode,
                    voiceEnabled = state.voiceEnabled,
                    voiceVolume = state.voiceVolume,
                    ambienceEnabled = state.ambienceEnabled,
                    ambienceVolume = state.ambienceVolume,
                    ambienceTrackId = state.ambienceTrackId,
                    onPlayToggle = { startOrToggleBreathing(fsExercise.id) },
                    onReset = { viewModel.resetCard(fsExercise.id) },
                    onSetMinutes = { mins -> viewModel.setCardMinutes(fsExercise.id, mins) },
                    onUpdateCustomCadence = { field, secs ->
                        viewModel.updateCustomCadence(fsExercise.id, field, secs)
                    },
                    onToggleFullscreen = { viewModel.toggleFullscreen(null) },
                    onToggleFocus = viewModel::toggleFocusMode,
                    onToggleVoice = viewModel::toggleVoice,
                    onVoiceVolumeChange = viewModel::setVoiceVolume,
                    onToggleAmbience = viewModel::toggleAmbience,
                    onAmbienceVolumeChange = viewModel::setAmbienceVolume,
                    onSelectAmbienceTrack = viewModel::selectAmbienceTrack,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

@Composable
private fun BreathingGridCardSlot(
    exercise: BreathingExerciseSpec,
    cardState: CardSessionState,
    state: BreathingStudioUiState,
    viewModel: BreathingViewModel,
    onPlayToggle: () -> Unit
) {
    if (state.fullscreenId == exercise.id) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = BookTrialCardSurface.copy(alpha = 0.65f),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 380.dp)
                .border(1.dp, BookTrialBorder, RoundedCornerShape(24.dp))
        ) {
            Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(24.dp)) {
                Text(
                    text = "Viewing ${exercise.name} in fullscreen",
                    style = MaterialTheme.typography.bodyMedium,
                    color = BookTrialInkSoft,
                    textAlign = TextAlign.Center
                )
            }
        }
    } else {
        BreathingExerciseCard(
            exercise = exercise,
            cardState = cardState,
            isRunning = state.activeRunningId == exercise.id,
            isFullscreen = false,
            focusMode = state.focusMode,
            voiceEnabled = state.voiceEnabled,
            voiceVolume = state.voiceVolume,
            ambienceEnabled = state.ambienceEnabled,
            ambienceVolume = state.ambienceVolume,
            ambienceTrackId = state.ambienceTrackId,
            onPlayToggle = onPlayToggle,
            onReset = { viewModel.resetCard(exercise.id) },
            onSetMinutes = { mins -> viewModel.setCardMinutes(exercise.id, mins) },
            onUpdateCustomCadence = { field, secs ->
                viewModel.updateCustomCadence(exercise.id, field, secs)
            },
            onToggleFullscreen = { viewModel.toggleFullscreen(exercise.id) },
            onToggleFocus = viewModel::toggleFocusMode,
            onToggleVoice = viewModel::toggleVoice,
            onVoiceVolumeChange = viewModel::setVoiceVolume,
            onToggleAmbience = viewModel::toggleAmbience,
            onAmbienceVolumeChange = viewModel::setAmbienceVolume,
            onSelectAmbienceTrack = viewModel::selectAmbienceTrack,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
private fun BreathingHeroSection(
    focusMode: Boolean,
    voiceEnabled: Boolean,
    voiceVolume: Float,
    ambienceEnabled: Boolean,
    ambienceVolume: Float,
    ambienceTrackId: String,
    isWideAudioBar: Boolean,
    onCallStudio: () -> Unit,
    onToggleVoice: () -> Unit,
    onVoiceVolumeChange: (Float) -> Unit,
    onToggleAmbience: () -> Unit,
    onAmbienceVolumeChange: (Float) -> Unit,
    onSelectAmbienceTrack: (String) -> Unit,
    onToggleFocus: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                Brush.linearGradient(
                    colors = listOf(BookTrialHeroGlow, BookTrialCream, BookTrialCreamDeep)
                )
            )
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 18.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                if (!focusMode) {
                    Text(
                        text = "SAMYUKTHA YOGA · GUIDED PRANAYAMA STUDIO",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = 1.1.sp,
                        color = BookTrialClayDark,
                        modifier = Modifier.weight(1f).padding(end = 8.dp)
                    )
                } else {
                    Spacer(modifier = Modifier.weight(1f))
                }

                Surface(
                    onClick = onCallStudio,
                    shape = RoundedCornerShape(999.dp),
                    color = BookTrialCardSurface,
                    border = androidx.compose.foundation.BorderStroke(1.dp, BookTrialBorder),
                    modifier = Modifier
                        .heightIn(min = 40.dp)
                        .testTag("breathing_call_studio_button")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Call,
                            contentDescription = "Call Studio",
                            tint = BookTrialClay,
                            modifier = Modifier.size(15.dp)
                        )
                        Text(
                            text = "Call Studio",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = BookTrialClay
                        )
                    }
                }
            }

            Text(
                text = buildAnnotatedString {
                    append("Breathe with rhythm and ")
                    withStyle(SpanStyle(color = BookTrialClay)) {
                        append("calm your mind")
                    }
                },
                fontFamily = CormorantGaramondFontFamily,
                fontWeight = FontWeight.SemiBold,
                fontSize = 32.sp,
                lineHeight = 38.sp,
                letterSpacing = 0.2.sp,
                color = BookTrialInk
            )

            AnimatedVisibility(visible = !focusMode) {
                Text(
                    text = "Choose from four color-themed breathwork cards, customize your session timer, and pair soothing voice guidance with 12 calming ambience soundscapes.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = BookTrialInkSoft
                )
            }

            // Audio Controls Bar
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = BookTrialCardSurface,
                shadowElevation = 3.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, BookTrialBorder, RoundedCornerShape(20.dp))
                    .testTag("breathing_audio_controls_card")
            ) {
                if (isWideAudioBar) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(14.dp)
                    ) {
                        VoiceAudioTile(
                            voiceEnabled = voiceEnabled,
                            voiceVolume = voiceVolume,
                            onToggleVoice = onToggleVoice,
                            onVoiceVolumeChange = onVoiceVolumeChange,
                            modifier = Modifier.weight(1f)
                        )
                        AmbienceAudioTile(
                            ambienceEnabled = ambienceEnabled,
                            ambienceVolume = ambienceVolume,
                            onToggleAmbience = onToggleAmbience,
                            onAmbienceVolumeChange = onAmbienceVolumeChange,
                            modifier = Modifier.weight(1f)
                        )
                        TrackAndFocusTile(
                            ambienceTrackId = ambienceTrackId,
                            focusMode = focusMode,
                            onSelectAmbienceTrack = onSelectAmbienceTrack,
                            onToggleFocus = onToggleFocus,
                            modifier = Modifier.weight(1.1f)
                        )
                    }
                } else {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.padding(14.dp)
                    ) {
                        VoiceAudioTile(
                            voiceEnabled = voiceEnabled,
                            voiceVolume = voiceVolume,
                            onToggleVoice = onToggleVoice,
                            onVoiceVolumeChange = onVoiceVolumeChange,
                            modifier = Modifier.fillMaxWidth()
                        )
                        AmbienceAudioTile(
                            ambienceEnabled = ambienceEnabled,
                            ambienceVolume = ambienceVolume,
                            onToggleAmbience = onToggleAmbience,
                            onAmbienceVolumeChange = onAmbienceVolumeChange,
                            modifier = Modifier.fillMaxWidth()
                        )
                        TrackAndFocusTile(
                            ambienceTrackId = ambienceTrackId,
                            focusMode = focusMode,
                            onSelectAmbienceTrack = onSelectAmbienceTrack,
                            onToggleFocus = onToggleFocus,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        }
        HorizontalDivider(color = BookTrialBorder)
    }
}

@Composable
private fun VoiceAudioTile(
    voiceEnabled: Boolean,
    voiceVolume: Float,
    onToggleVoice: () -> Unit,
    onVoiceVolumeChange: (Float) -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(BookTrialSurfaceHover)
            .padding(horizontal = 10.dp, vertical = 6.dp)
    ) {
        Surface(
            onClick = onToggleVoice,
            shape = RoundedCornerShape(999.dp),
            color = if (voiceEnabled) BookTrialClay else BookTrialCardSurface,
            border = if (voiceEnabled) null else androidx.compose.foundation.BorderStroke(1.dp, BookTrialBorder),
            modifier = Modifier
                .heightIn(min = 40.dp)
                .testTag("btn_voice_toggle")
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
            ) {
                Icon(
                    imageVector = if (voiceEnabled) Icons.AutoMirrored.Filled.VolumeUp else Icons.AutoMirrored.Filled.VolumeOff,
                    contentDescription = if (voiceEnabled) "Voice On" else "Voice Off",
                    tint = if (voiceEnabled) Color.White else BookTrialInkSoft,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = if (voiceEnabled) "Voice On" else "Voice Off",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = if (voiceEnabled) Color.White else BookTrialInkSoft,
                    maxLines = 1
                )
            }
        }

        Slider(
            value = voiceVolume,
            onValueChange = onVoiceVolumeChange,
            colors = SliderDefaults.colors(
                thumbColor = BookTrialClay,
                activeTrackColor = BookTrialClay,
                inactiveTrackColor = BookTrialBorder
            ),
            modifier = Modifier
                .weight(1f)
                .height(28.dp)
                .testTag("range_voice_vol")
        )

        Text(
            text = "${(voiceVolume * 100).roundToInt()}%",
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
            color = BookTrialInk
        )
    }
}

@Composable
private fun AmbienceAudioTile(
    ambienceEnabled: Boolean,
    ambienceVolume: Float,
    onToggleAmbience: () -> Unit,
    onAmbienceVolumeChange: (Float) -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(BookTrialSurfaceHover)
            .padding(horizontal = 10.dp, vertical = 6.dp)
    ) {
        Surface(
            onClick = onToggleAmbience,
            shape = RoundedCornerShape(999.dp),
            color = if (ambienceEnabled) BookTrialInk else BookTrialCardSurface,
            border = if (ambienceEnabled) null else androidx.compose.foundation.BorderStroke(1.dp, BookTrialBorder),
            modifier = Modifier
                .heightIn(min = 40.dp)
                .testTag("btn_ambience_toggle")
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.MusicNote,
                    contentDescription = if (ambienceEnabled) "Ambience On" else "Ambience Off",
                    tint = if (ambienceEnabled) BookTrialCardSurface else BookTrialInkSoft,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = if (ambienceEnabled) "Ambience On" else "Ambience Off",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = if (ambienceEnabled) BookTrialCardSurface else BookTrialInkSoft,
                    maxLines = 1
                )
            }
        }

        Slider(
            value = ambienceVolume,
            onValueChange = onAmbienceVolumeChange,
            colors = SliderDefaults.colors(
                thumbColor = BookTrialInk,
                activeTrackColor = BookTrialInk,
                inactiveTrackColor = BookTrialBorder
            ),
            modifier = Modifier
                .weight(1f)
                .height(28.dp)
                .testTag("range_ambience_vol")
        )

        Text(
            text = "${(ambienceVolume * 100).roundToInt()}%",
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
            color = BookTrialInk
        )
    }
}

@Composable
private fun TrackAndFocusTile(
    ambienceTrackId: String,
    focusMode: Boolean,
    onSelectAmbienceTrack: (String) -> Unit,
    onToggleFocus: () -> Unit,
    modifier: Modifier = Modifier
) {
    var menuExpanded by remember { mutableStateOf(false) }
    val selectedIdx = BreathingCatalog.AMBIENCE_TRACKS.indexOfFirst { it.id == ambienceTrackId }
        .coerceAtLeast(0)
    val selectedTrack = BreathingCatalog.AMBIENCE_TRACKS[selectedIdx]

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(BookTrialSurfaceHover)
            .padding(horizontal = 10.dp, vertical = 6.dp)
    ) {
        Box(modifier = Modifier.weight(1f)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 42.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(BookTrialCardSurface)
                    .border(1.dp, BookTrialBorder, RoundedCornerShape(10.dp))
                    .clickable { menuExpanded = true }
                    .padding(horizontal = 10.dp, vertical = 8.dp)
                    .testTag("select_ambience_track")
            ) {
                Text(
                    text = "${selectedIdx + 1}. ${selectedTrack.name}",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = BookTrialInk,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Icon(
                    imageVector = Icons.Default.ArrowDropDown,
                    contentDescription = "Select calming ambience track",
                    tint = BookTrialInkSoft,
                    modifier = Modifier.size(18.dp)
                )
            }

            DropdownMenu(
                expanded = menuExpanded,
                onDismissRequest = { menuExpanded = false }
            ) {
                BreathingCatalog.AMBIENCE_TRACKS.forEachIndexed { idx, track ->
                    DropdownMenuItem(
                        text = {
                            Column {
                                Text(
                                    text = "${idx + 1}. ${track.name}",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = if (track.id == ambienceTrackId) FontWeight.Bold else FontWeight.Medium,
                                    color = if (track.id == ambienceTrackId) BookTrialClayDark else BookTrialInk
                                )
                                Text(
                                    text = track.subtitle,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = BookTrialInkSoft
                                )
                            }
                        },
                        onClick = {
                            menuExpanded = false
                            onSelectAmbienceTrack(track.id)
                        }
                    )
                }
            }
        }

        Surface(
            onClick = onToggleFocus,
            shape = RoundedCornerShape(10.dp),
            color = if (focusMode) BookTrialInkSoft else BookTrialCardSurface,
            border = androidx.compose.foundation.BorderStroke(
                width = 1.dp,
                color = if (focusMode) BookTrialInkSoft else BookTrialBorder
            ),
            modifier = Modifier
                .heightIn(min = 42.dp)
                .testTag("btn_focus_toggle")
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
            ) {
                Icon(
                    imageVector = if (focusMode) Icons.Default.Visibility else Icons.Default.VisibilityOff,
                    contentDescription = "Toggle focus mode",
                    tint = if (focusMode) BookTrialCardSurface else BookTrialInk,
                    modifier = Modifier.size(15.dp)
                )
                Text(
                    text = if (focusMode) "Focus: On" else "Focus: Off",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = if (focusMode) BookTrialCardSurface else BookTrialInk,
                    maxLines = 1
                )
            }
        }
    }
}
