package com.samyukthayoga.studio.ui.screens.breathing

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.FullscreenExit
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.samyukthayoga.studio.ui.theme.CormorantGaramondFontFamily
import kotlin.math.ceil
import kotlin.math.max

/**
 * Interactive card allowing users to assemble custom sequences of breathing exercises
 * (e.g., Double Breathing -> 5-5 Breathing -> 4-7-8 Breathing) with individual step timings,
 * reordering, quick-addition, and seamless sequential playback with live visualizer updates.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ComboBreathingCard(
    comboSteps: List<ComboBreathingStep>,
    cardState: CardSessionState,
    isRunning: Boolean,
    isFullscreen: Boolean,
    focusMode: Boolean,
    voiceEnabled: Boolean,
    voiceVolume: Float,
    voiceTrackId: String,
    ambienceEnabled: Boolean,
    ambienceVolume: Float,
    ambienceTrackId: String,
    onPlayToggle: () -> Unit,
    onReset: () -> Unit,
    onAddStep: (String, Int) -> Unit,
    onRemoveStep: (String) -> Unit,
    onUpdateStepMinutes: (String, Int) -> Unit,
    onUpdateStepExercise: (String, String) -> Unit,
    onMoveStep: (Int, Int) -> Unit,
    onSkipStep: () -> Unit,
    onToggleFullscreen: () -> Unit,
    onToggleFocus: () -> Unit,
    onToggleVoice: () -> Unit,
    onVoiceVolumeChange: (Float) -> Unit,
    onSelectVoiceTrack: (String) -> Unit,
    onToggleAmbience: () -> Unit,
    onAmbienceVolumeChange: (Float) -> Unit,
    onSelectAmbienceTrack: (String) -> Unit,
    modifier: Modifier = Modifier,
    customCadence: BreathCadence = BreathingCatalog.CUSTOM_EXERCISE.defaultCadence,
    elapsedMsProvider: (() -> Long)? = null
) {
    val comboExerciseSpec = BreathingCatalog.COMBO_EXERCISE
    val comboRuntime = remember(comboSteps, cardState.elapsedMs) {
        BreathMath.resolveComboState(comboSteps, cardState.elapsedMs)
    }
    val activeExercise = comboRuntime.activeExercise
    val activeStep = comboRuntime.activeStep

    val currentTheme = rememberAnimatedBreathingTheme(activeExercise.theme)
    val totalComboMinutes = remember(comboSteps) { comboSteps.sumOf { it.minutes } }
    val totalComboSec = totalComboMinutes * 60f
    val elapsedSec = cardState.elapsedMs / 1000f
    val remainingComboSec = max(0f, totalComboSec - elapsedSec)
    val overallProgressFrac = if (totalComboSec > 0f) (elapsedSec / totalComboSec).coerceIn(0f, 1f) else 0f

    val activeStepCadence = if (activeExercise.isCustom) customCadence else activeExercise.defaultCadence
    val stepCardState = remember(activeStep.minutes, activeStepCadence, comboRuntime.stepElapsedMs) {
        CardSessionState(
            minutes = activeStep.minutes,
            cadence = activeStepCadence,
            elapsedMs = comboRuntime.stepElapsedMs
        )
    }
    val snapshot = remember(
        stepCardState,
        activeExercise.isStaircaseSips,
        activeExercise.isDoubleBreath
    ) {
        BreathMath.computeSnapshot(
            cardState = stepCardState,
            isStaircaseSips = activeExercise.isStaircaseSips,
            isDoubleBreath = activeExercise.isDoubleBreath
        )
    }
    val stepStartOffsetMs = remember(comboRuntime.activeStepIndex, comboSteps) {
        comboSteps.take(comboRuntime.activeStepIndex).sumOf { it.minutes * 60_000L }
    }
    val stepElapsedMsProvider: () -> Long = remember(
        isRunning,
        elapsedMsProvider,
        stepStartOffsetMs,
        stepCardState.elapsedMs
    ) {
        {
            if (isRunning && elapsedMsProvider != null) {
                (elapsedMsProvider() - stepStartOffsetMs).coerceAtLeast(0L)
            } else {
                stepCardState.elapsedMs
            }
        }
    }

    val hideChrome = focusMode
    val isIdleStart = !isRunning && !cardState.isCompleted && cardState.elapsedMs == 0L

    val promptHeadline = when {
        cardState.isCompleted -> "Combo journey complete"
        activeExercise.isDoubleBreath && isIdleStart -> "Breathe in... top up... sigh"
        activeExercise.isDoubleBreath && snapshot.cueKey == "double_in" -> "Breathe in"
        activeExercise.isDoubleBreath && snapshot.cueKey == "double_topup" -> "Top up"
        activeExercise.isDoubleBreath && snapshot.cueKey == "double_sigh" -> "Sigh it out"
        activeExercise.isStaircaseSips && isIdleStart -> "Sip, sip, sip..."
        activeExercise.isStaircaseSips && snapshot.sipStep != null -> "sip"
        activeExercise.isStaircaseSips -> "release"
        isIdleStart -> "Ready to breathe"
        else -> snapshot.phase.promptTitle
    }
    val countdownLabel = when {
        cardState.isCompleted -> "Done"
        isIdleStart -> "${ceil(snapshot.phaseRemainingSec.toDouble()).toInt()}s"
        else -> "${max(1, ceil(snapshot.phaseRemainingSec.toDouble()).toInt())}s"
    }
    val promptCue = when {
        cardState.isCompleted -> "All ${comboSteps.size} exercises completed sequentially."
        activeExercise.isDoubleBreath && isIdleStart -> "A full breath through the nose, one more short sniff, then long sigh out"
        activeExercise.isDoubleBreath && snapshot.cueKey == "double_in" -> "a full breath through the nose"
        activeExercise.isDoubleBreath && snapshot.cueKey == "double_topup" -> "one more short sniff"
        activeExercise.isDoubleBreath && snapshot.cueKey == "double_sigh" -> "slow and long through the mouth"
        activeExercise.isStaircaseSips && isIdleStart -> "Three little sips in, one long breath out"
        activeExercise.isStaircaseSips && snapshot.sipStep != null -> "three little sips in · sip ${snapshot.sipStep} of 3"
        activeExercise.isStaircaseSips -> "one long breath out · slide out"
        isIdleStart -> "Step ${comboRuntime.activeStepIndex + 1}: ${activeExercise.name}"
        else -> snapshot.phase.cue
    }

    val playLabel = when {
        isRunning -> "Pause Combo"
        cardState.isCompleted -> "Restart Combo"
        cardState.elapsedMs > 0L -> "Resume Combo"
        else -> "Start Combo ($totalComboMinutes min)"
    }
    val playIcon = when {
        isRunning -> Icons.Default.Pause
        cardState.isCompleted -> Icons.Default.Refresh
        else -> Icons.Default.PlayArrow
    }

    val cardShape = remember(isFullscreen) {
        if (isFullscreen) RoundedCornerShape(0.dp) else RoundedCornerShape(24.dp)
    }
    val cardBrush = remember(currentTheme.surfaceTop, currentTheme.surfaceMid, currentTheme.surfaceBottom) {
        Brush.verticalGradient(
            colors = listOf(currentTheme.surfaceTop, currentTheme.surfaceMid, currentTheme.surfaceBottom)
        )
    }
    val glowBrush = remember(currentTheme.surfaceGlow) {
        Brush.radialGradient(
            colors = listOf(currentTheme.surfaceGlow, Color.Transparent),
            radius = 720f
        )
    }

    Box(
        propagateMinConstraints = isFullscreen,
        modifier = modifier
            .then(
                if (isFullscreen) {
                    Modifier.background(cardBrush)
                } else {
                    Modifier
                        .shadow(4.dp, cardShape)
                        .clip(cardShape)
                        .background(cardBrush)
                        .border(
                            width = if (isRunning) 1.5.dp else 1.dp,
                            color = if (isRunning) currentTheme.borderActive else currentTheme.borderIdle,
                            shape = cardShape
                        )
                }
            )
            .background(glowBrush)
            .padding(if (isFullscreen) 18.dp else 20.dp)
    ) {
        Column(
            verticalArrangement = if (isFullscreen) Arrangement.SpaceBetween else Arrangement.spacedBy(14.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            if (hideChrome) {
                Row(
                    horizontalArrangement = Arrangement.End,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    CardHeaderPillButton(
                        icon = Icons.Default.Visibility,
                        label = "Focus On",
                        onClick = onToggleFocus,
                        testTag = if (isFullscreen) "fs_focus_toggle_button" else "combo_focus_toggle_button"
                    )
                }
            } else {
                Column(
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    if (isFullscreen) {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            CardHeaderPillButton(
                                icon = Icons.Default.VisibilityOff,
                                label = "Focus",
                                onClick = onToggleFocus,
                                testTag = "fs_focus_toggle_button"
                            )
                            CardHeaderPillButton(
                                icon = if (voiceEnabled) Icons.AutoMirrored.Filled.VolumeUp else Icons.AutoMirrored.Filled.VolumeOff,
                                label = if (voiceEnabled) "Voice On" else "Voice Off",
                                onClick = onToggleVoice,
                                testTag = "fs_voice_toggle_button"
                            )
                            CardHeaderPillButton(
                                icon = Icons.Default.MusicNote,
                                label = if (ambienceEnabled) "Ambience On" else "Ambience Off",
                                onClick = onToggleAmbience,
                                testTag = "fs_ambience_toggle_button"
                            )
                            CardHeaderPillButton(
                                icon = Icons.Default.FullscreenExit,
                                label = "Exit",
                                onClick = onToggleFullscreen,
                                testTag = "breathing_fullscreen_combo"
                            )
                        }
                    }

                    // Card Title & Subtitle Row
                    Row(
                        verticalAlignment = Alignment.Top,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier
                                .weight(1f)
                                .then(if (!isFullscreen) Modifier.padding(end = 8.dp) else Modifier)
                        ) {
                            Text(
                                text = "03. ${comboExerciseSpec.subtitle} · $totalComboMinutes min total",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = currentTheme.accentColor
                            )
                            Text(
                                text = "Combo Breathing",
                                fontFamily = CormorantGaramondFontFamily,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = if (isFullscreen) 30.sp else 24.sp,
                                letterSpacing = 0.2.sp,
                                color = Color.White
                            )
                            Text(
                                text = comboExerciseSpec.benefit,
                                style = MaterialTheme.typography.bodySmall,
                                color = currentTheme.mutedText
                            )
                        }

                        if (!isFullscreen) {
                            CardHeaderPillButton(
                                icon = Icons.Default.Fullscreen,
                                label = "Fullscreen",
                                onClick = onToggleFullscreen,
                                testTag = "breathing_fullscreen_combo"
                            )
                        }
                    }

                    HorizontalDivider(color = Color.White.copy(alpha = 0.12f))

                    if (isFullscreen) {
                        FullscreenAudioControlBar(
                            voiceVolume = voiceVolume,
                            voiceTrackId = voiceTrackId,
                            ambienceVolume = ambienceVolume,
                            ambienceTrackId = ambienceTrackId,
                            accentColor = currentTheme.accentColor,
                            mutedText = currentTheme.mutedText,
                            onVoiceVolumeChange = onVoiceVolumeChange,
                            onSelectVoiceTrack = onSelectVoiceTrack,
                            onAmbienceVolumeChange = onAmbienceVolumeChange,
                            onSelectAmbienceTrack = onSelectAmbienceTrack
                        )
                    }
                }
            }

            // Central Area: Active Step Banner + Wave & Lung Visualizer
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                // Segmented Journey Step Progress Bar & Active Step Header
                if (!hideChrome) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(Color.White.copy(alpha = 0.06f))
                            .padding(10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(10.dp)
                                        .clip(CircleShape)
                                        .background(activeExercise.theme.accentColor)
                                )
                                Text(
                                    text = "Step ${comboRuntime.activeStepIndex + 1} of ${comboSteps.size}: ${activeExercise.name} (${activeStep.minutes}m)",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White
                                )
                            }

                            if (isRunning && comboRuntime.activeStepIndex < comboSteps.size - 1) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(currentTheme.accentColor.copy(alpha = 0.20f))
                                        .clickable { onSkipStep() }
                                        .padding(horizontal = 8.dp, vertical = 4.dp)
                                        .testTag("combo_skip_step_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.SkipNext,
                                        contentDescription = "Skip step",
                                        tint = currentTheme.accentColor,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = "Skip Step",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = currentTheme.accentColor
                                    )
                                }
                            }
                        }

                        // Segmented bar
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                        ) {
                            comboSteps.forEachIndexed { idx, step ->
                                val stepEx = BreathingCatalog.EXERCISES.firstOrNull { it.id == step.exerciseId }
                                    ?: activeExercise
                                val isPast = idx < comboRuntime.activeStepIndex
                                val isCurrent = idx == comboRuntime.activeStepIndex
                                val segWeight = max(0.1f, step.minutes.toFloat())

                                Box(
                                    modifier = Modifier
                                        .weight(segWeight)
                                        .height(6.dp)
                                        .clip(RoundedCornerShape(3.dp))
                                        .background(
                                            when {
                                                isPast -> stepEx.theme.accentColor
                                                isCurrent -> currentTheme.accentColor
                                                else -> Color.White.copy(alpha = 0.16f)
                                            }
                                        )
                                )
                            }
                        }
                    }
                }

                // Breathing Wave & Enlarged Anatomical Lungs Canvas
                BreathingVisualizerCanvas(
                    exercise = activeExercise,
                    cardState = stepCardState,
                    snapshot = snapshot,
                    isRunning = isRunning,
                    hideProgress = hideChrome,
                    theme = currentTheme,
                    elapsedMsProvider = stepElapsedMsProvider,
                    modifier = Modifier.fillMaxWidth()
                )

                // Live Vocal Guidance / Phase Headline
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = promptHeadline,
                            fontFamily = CormorantGaramondFontFamily,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = if (isFullscreen) 32.sp else 26.sp,
                            color = Color.White
                        )
                        if (!cardState.isCompleted) {
                            Text(
                                text = countdownLabel,
                                fontFamily = CormorantGaramondFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = if (isFullscreen) 32.sp else 26.sp,
                                color = currentTheme.accentColor
                            )
                        }
                    }
                    Text(
                        text = promptCue,
                        style = MaterialTheme.typography.bodySmall,
                        color = currentTheme.mutedText,
                        textAlign = TextAlign.Center
                    )
                }
            }

            // Bottom Section: Combo Steps Builder + Playback Actions
            if (hideChrome) {
                Spacer(modifier = Modifier.height(if (isFullscreen) 40.dp else 8.dp))
            } else {
                Column(
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    // Sequence Customizer Accordion
                    ComboSequenceEditor(
                        comboSteps = comboSteps,
                        activeStepIndex = if (isRunning || cardState.elapsedMs > 0L) comboRuntime.activeStepIndex else null,
                        theme = currentTheme,
                        onAddStep = onAddStep,
                        onRemoveStep = onRemoveStep,
                        onUpdateStepMinutes = onUpdateStepMinutes,
                        onUpdateStepExercise = onUpdateStepExercise,
                        onMoveStep = onMoveStep
                    )

                    HorizontalDivider(color = Color.White.copy(alpha = 0.10f))

                    // Overall Timer Progress Bar
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "Time Left: ${BreathMath.formatClock(remainingComboSec)}",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = currentTheme.accentColor
                            )
                            Text(
                                text = "Total: $totalComboMinutes min (${comboSteps.size} steps)",
                                style = MaterialTheme.typography.labelSmall,
                                color = currentTheme.mutedText
                            )
                        }
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(RoundedCornerShape(3.dp))
                                .background(Color.White.copy(alpha = 0.15f))
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(overallProgressFrac)
                                    .height(6.dp)
                                    .clip(RoundedCornerShape(3.dp))
                                    .background(currentTheme.accentColor)
                            )
                        }
                    }

                    // Primary Action Buttons
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Button(
                            onClick = onPlayToggle,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = currentTheme.buttonBg,
                                contentColor = Color.White
                            ),
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .weight(1.8f)
                                .heightIn(min = 52.dp)
                                .minimumInteractiveComponentSize()
                                .testTag("combo_play_button")
                        ) {
                            Icon(
                                imageVector = playIcon,
                                contentDescription = playLabel,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = playLabel,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        val resetBorderBrush = remember {
                            Brush.linearGradient(
                                listOf(Color.White.copy(alpha = 0.28f), Color.White.copy(alpha = 0.15f))
                            )
                        }
                        OutlinedButton(
                            onClick = onReset,
                            colors = ButtonDefaults.outlinedButtonColors(
                                contentColor = Color.White
                            ),
                            border = ButtonDefaults.outlinedButtonBorder(enabled = true).copy(
                                brush = resetBorderBrush
                            ),
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 52.dp)
                                .minimumInteractiveComponentSize()
                                .testTag("combo_reset_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Refresh,
                                contentDescription = "Reset combo",
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Reset",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ComboSequenceEditor(
    comboSteps: List<ComboBreathingStep>,
    activeStepIndex: Int?,
    theme: BreathingThemeTokens,
    onAddStep: (String, Int) -> Unit,
    onRemoveStep: (String) -> Unit,
    onUpdateStepMinutes: (String, Int) -> Unit,
    onUpdateStepExercise: (String, String) -> Unit,
    onMoveStep: (Int, Int) -> Unit
) {
    var addMenuExpanded by remember { mutableStateOf(false) }

    Column(
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = "Sequential Journey (${comboSteps.size} Practices)",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = theme.accentColor
            )

            Box {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color.White.copy(alpha = 0.10f))
                        .clickable { addMenuExpanded = true }
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                        .testTag("combo_add_step_trigger")
                ) {
                    Icon(
                        imageVector = Icons.Default.Add,
                        contentDescription = "Add step",
                        tint = Color.White,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "Add Practice",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                }

                DropdownMenu(
                    expanded = addMenuExpanded,
                    onDismissRequest = { addMenuExpanded = false },
                    containerColor = theme.surfaceMid,
                    modifier = Modifier.border(1.dp, Color.White.copy(alpha = 0.16f), RoundedCornerShape(12.dp))
                ) {
                    BreathingCatalog.EXERCISES.filterNot { it.isCombo }.forEach { ex ->
                        DropdownMenuItem(
                            text = {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(8.dp)
                                            .clip(CircleShape)
                                            .background(ex.theme.accentColor)
                                    )
                                    Text(
                                        text = "${ex.name} (Default ${ex.defaultMinutes}m)",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = Color.White
                                    )
                                }
                            },
                            onClick = {
                                addMenuExpanded = false
                                onAddStep(ex.id, ex.defaultMinutes)
                            },
                            modifier = Modifier.testTag("combo_add_item_${ex.id}")
                        )
                    }
                }
            }
        }

        // List of configurable steps
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            comboSteps.forEachIndexed { index, step ->
                val exercise = BreathingCatalog.EXERCISES.firstOrNull { it.id == step.exerciseId }
                    ?: BreathingCatalog.EXERCISES.first()
                val isStepActive = activeStepIndex == index

                ComboStepRow(
                    index = index,
                    step = step,
                    exercise = exercise,
                    isStepActive = isStepActive,
                    canDelete = comboSteps.size > 1,
                    canMoveUp = index > 0,
                    canMoveDown = index < comboSteps.size - 1,
                    theme = theme,
                    onRemove = { onRemoveStep(step.stepId) },
                    onMinutesChange = { newMin -> onUpdateStepMinutes(step.stepId, newMin) },
                    onExerciseChange = { newExId -> onUpdateStepExercise(step.stepId, newExId) },
                    onMoveUp = { onMoveStep(index, index - 1) },
                    onMoveDown = { onMoveStep(index, index + 1) }
                )
            }
        }
    }
}

@Composable
private fun ComboStepRow(
    index: Int,
    step: ComboBreathingStep,
    exercise: BreathingExerciseSpec,
    isStepActive: Boolean,
    canDelete: Boolean,
    canMoveUp: Boolean,
    canMoveDown: Boolean,
    theme: BreathingThemeTokens,
    onRemove: () -> Unit,
    onMinutesChange: (Int) -> Unit,
    onExerciseChange: (String) -> Unit,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit
) {
    var exDropdownExpanded by remember { mutableStateOf(false) }
    val rowShape = remember { RoundedCornerShape(14.dp) }

    Column(
        verticalArrangement = Arrangement.spacedBy(4.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clip(rowShape)
            .background(
                if (isStepActive) exercise.theme.buttonBg.copy(alpha = 0.35f)
                else Color.White.copy(alpha = 0.06f)
            )
            .border(
                width = if (isStepActive) 1.5.dp else 1.dp,
                color = if (isStepActive) exercise.theme.accentColor else Color.White.copy(alpha = 0.10f),
                shape = rowShape
            )
            .padding(horizontal = 10.dp, vertical = 8.dp)
            .testTag("combo_step_card_$index")
    ) {
        // Row 1: Step Badge + Practice Picker + Reorder/Remove actions
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth()
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(26.dp)
                    .clip(CircleShape)
                    .background(if (isStepActive) exercise.theme.accentColor else Color.White.copy(alpha = 0.16f))
            ) {
                Text(
                    text = "${index + 1}",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = if (isStepActive) theme.surfaceBottom else Color.White
                )
            }

            Spacer(modifier = Modifier.width(6.dp))

            Box(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { exDropdownExpanded = true }
                        .padding(vertical = 6.dp, horizontal = 6.dp)
                        .testTag("combo_step_dropdown_$index")
                ) {
                    Box(
                        modifier = Modifier
                            .size(9.dp)
                            .clip(CircleShape)
                            .background(exercise.theme.accentColor)
                    )
                    Text(
                        text = exercise.name,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    Icon(
                        imageVector = Icons.Default.ArrowDropDown,
                        contentDescription = "Select exercise",
                        tint = exercise.theme.accentColor,
                        modifier = Modifier.size(20.dp)
                    )
                }

                DropdownMenu(
                    expanded = exDropdownExpanded,
                    onDismissRequest = { exDropdownExpanded = false },
                    containerColor = theme.surfaceMid,
                    modifier = Modifier.border(1.dp, Color.White.copy(alpha = 0.16f), RoundedCornerShape(12.dp))
                ) {
                    BreathingCatalog.EXERCISES.filterNot { it.isCombo }.forEach { candidate ->
                        DropdownMenuItem(
                            text = {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(8.dp)
                                            .clip(CircleShape)
                                            .background(candidate.theme.accentColor)
                                    )
                                    Text(
                                        text = candidate.name,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = if (candidate.id == exercise.id) FontWeight.Bold else FontWeight.Medium,
                                        color = if (candidate.id == exercise.id) candidate.theme.accentColor else Color.White
                                    )
                                }
                            },
                            onClick = {
                                exDropdownExpanded = false
                                onExerciseChange(candidate.id)
                            }
                        )
                    }
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                if (canMoveUp) {
                    IconButton(
                        onClick = onMoveUp,
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        Icon(
                            imageVector = Icons.Default.KeyboardArrowUp,
                            contentDescription = "Move step up",
                            tint = Color.White.copy(alpha = 0.80f),
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
                if (canMoveDown) {
                    IconButton(
                        onClick = onMoveDown,
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        Icon(
                            imageVector = Icons.Default.KeyboardArrowDown,
                            contentDescription = "Move step down",
                            tint = Color.White.copy(alpha = 0.80f),
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
                if (canDelete) {
                    IconButton(
                        onClick = onRemove,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("combo_step_delete_$index")
                    ) {
                        Icon(
                            imageVector = Icons.Default.DeleteOutline,
                            contentDescription = "Remove step",
                            tint = Color.White.copy(alpha = 0.72f),
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }

        // Row 2: Cadence Subtitle + Duration Stepper
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = exercise.subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = theme.mutedText.copy(alpha = 0.88f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .weight(1f)
                    .padding(start = 32.dp, end = 8.dp)
            )

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Surface(
                    onClick = { onMinutesChange((step.minutes - 1).coerceAtLeast(1)) },
                    shape = RoundedCornerShape(8.dp),
                    color = Color.White.copy(alpha = 0.14f),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("combo_step_minus_$index")
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = "-",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                    }
                }

                Text(
                    text = "${step.minutes} min",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.widthIn(min = 44.dp)
                )

                Surface(
                    onClick = { onMinutesChange((step.minutes + 1).coerceAtMost(30)) },
                    shape = RoundedCornerShape(8.dp),
                    color = Color.White.copy(alpha = 0.14f),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("combo_step_plus_$index")
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = "+",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                    }
                }
            }
        }
    }
}
