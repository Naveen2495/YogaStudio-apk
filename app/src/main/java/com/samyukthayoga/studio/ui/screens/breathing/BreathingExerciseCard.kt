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
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.FullscreenExit
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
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
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BreathingExerciseCard(
    exercise: BreathingExerciseSpec,
    cardState: CardSessionState,
    isRunning: Boolean,
    isFullscreen: Boolean,
    focusMode: Boolean,
    voiceEnabled: Boolean,
    voiceVolume: Float,
    voiceTrackId: String = BreathingCatalog.VOICE_GUIDANCE_TRACKS.first().id,
    ambienceEnabled: Boolean,
    ambienceVolume: Float,
    ambienceTrackId: String,
    onPlayToggle: () -> Unit,
    onReset: () -> Unit,
    onSetMinutes: (Int) -> Unit,
    onUpdateCustomCadence: (CadenceField, Int) -> Unit,
    onToggleFullscreen: () -> Unit,
    onToggleFocus: () -> Unit,
    onToggleVoice: () -> Unit,
    onVoiceVolumeChange: (Float) -> Unit,
    onSelectVoiceTrack: (String) -> Unit = {},
    onToggleAmbience: () -> Unit,
    onAmbienceVolumeChange: (Float) -> Unit,
    onSelectAmbienceTrack: (String) -> Unit,
    modifier: Modifier = Modifier,
    presetOptions: List<BreathingExerciseSpec> = emptyList(),
    onSelectPreset: ((String) -> Unit)? = null,
    elapsedMsProvider: (() -> Long)? = null
) {
    val theme = if (presetOptions.size > 1) {
        rememberAnimatedBreathingTheme(exercise.theme)
    } else {
        exercise.theme
    }
    val snapshot = remember(
        cardState.cadence,
        cardState.elapsedMs,
        exercise.isStaircaseSips,
        exercise.isDoubleBreath
    ) {
        BreathMath.computeSnapshot(
            cardState = cardState,
            isStaircaseSips = exercise.isStaircaseSips,
            isDoubleBreath = exercise.isDoubleBreath
        )
    }
    val hideChrome = focusMode
    val elapsedSec = cardState.elapsedMs / 1000f
    val totalSec = cardState.minutes * 60f
    val remainingSec = max(0f, totalSec - elapsedSec)
    val progressFrac = if (totalSec > 0f) (elapsedSec / totalSec).coerceIn(0f, 1f) else 0f

    val isIdleStart = !isRunning && !cardState.isCompleted && snapshot.phaseProgress == 0f && cardState.elapsedMs == 0L
    val promptHeadline = when {
        cardState.isCompleted -> "Session complete"
        exercise.isDoubleBreath && isIdleStart -> "Breathe in... top up... sigh"
        exercise.isDoubleBreath && snapshot.cueKey == "double_in" -> "Breathe in"
        exercise.isDoubleBreath && snapshot.cueKey == "double_topup" -> "Top up"
        exercise.isDoubleBreath && snapshot.cueKey == "double_sigh" -> "Sigh it out"
        exercise.isStaircaseSips && isIdleStart -> "Sip, sip, sip..."
        exercise.isStaircaseSips && snapshot.sipStep != null -> "sip"
        exercise.isStaircaseSips -> "release"
        isIdleStart -> "Ready to breathe"
        else -> snapshot.phase.promptTitle
    }
    val countdownLabel = when {
        cardState.isCompleted -> "Done"
        isIdleStart -> "${ceil(snapshot.phaseRemainingSec.toDouble()).toInt()}s"
        else -> "${max(1, ceil(snapshot.phaseRemainingSec.toDouble()).toInt())}s"
    }
    val promptCue = when {
        cardState.isCompleted -> {
            val unit = if (snapshot.cycleCount == 1) "loop" else "loops"
            "You completed ${snapshot.cycleCount} calm $unit of ${exercise.name}"
        }
        exercise.isDoubleBreath && isIdleStart -> "A full breath through the nose, one more short sniff, then long sigh out"
        exercise.isDoubleBreath && snapshot.cueKey == "double_in" -> "a full breath through the nose"
        exercise.isDoubleBreath && snapshot.cueKey == "double_topup" -> "one more short sniff"
        exercise.isDoubleBreath && snapshot.cueKey == "double_sigh" -> "slow and long through the mouth"
        exercise.isStaircaseSips && isIdleStart -> "Three little sips in, one long breath out"
        exercise.isStaircaseSips && snapshot.sipStep != null -> "three little sips in · sip ${snapshot.sipStep} of 3"
        exercise.isStaircaseSips -> "one long breath out · slide out"
        isIdleStart -> "Follow the rising wave and watch your lungs fill"
        else -> snapshot.phase.cue
    }

    val playLabel = when {
        isRunning -> "Pause"
        cardState.isCompleted -> "Restart"
        cardState.elapsedMs > 0L -> "Resume"
        else -> "Start Breathing"
    }
    val playIcon = when {
        isRunning -> Icons.Default.Pause
        cardState.isCompleted -> Icons.Default.Refresh
        else -> Icons.Default.PlayArrow
    }

    val cardShape = remember(isFullscreen) {
        if (isFullscreen) RoundedCornerShape(0.dp) else RoundedCornerShape(24.dp)
    }
    val cardBrush = remember(theme.surfaceTop, theme.surfaceMid, theme.surfaceBottom) {
        Brush.verticalGradient(
            colors = listOf(theme.surfaceTop, theme.surfaceMid, theme.surfaceBottom)
        )
    }
    val glowBrush = remember(theme.surfaceGlow) {
        Brush.radialGradient(
            colors = listOf(theme.surfaceGlow, Color.Transparent),
            radius = 720f
        )
    }
    val progressBrush = remember(theme.wavePastStart, theme.wavePastEnd) {
        Brush.horizontalGradient(
            colors = listOf(theme.wavePastStart, theme.wavePastEnd)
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
                            color = if (isRunning) theme.borderActive else theme.borderIdle,
                            shape = cardShape
                        )
                }
            )
            .background(glowBrush)
            .padding(if (isFullscreen) 18.dp else 20.dp)
    ) {
        Column(
            verticalArrangement = if (isFullscreen) Arrangement.SpaceBetween else Arrangement.spacedBy(12.dp),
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
                        testTag = if (isFullscreen) "fs_focus_toggle_button" else "card_focus_toggle_button_${exercise.id}"
                    )
                }
            } else {
                Column(
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                // Header Row
                val hasPresetSwitcher = presetOptions.isNotEmpty() && onSelectPreset != null
                var presetMenuExpanded by remember { mutableStateOf(false) }

                Column(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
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
                                testTag = "breathing_fullscreen_${exercise.id}"
                            )
                        }
                    }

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
                            val headerNum = if (exercise.isCustom) "02" else "0${exercise.index + 1}"
                            val cadenceLabel = if (exercise.isDoubleBreath) {
                                "Double breath in · long sigh out"
                            } else if (exercise.isStaircaseSips) {
                                "Three little sips in · one long breath out"
                            } else {
                                BreathMath.formatWaveHeadline(cardState.cadence)
                            }
                            Text(
                                text = "$headerNum. ${exercise.subtitle} · $cadenceLabel",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = theme.accentColor
                            )
                            if (hasPresetSwitcher) {
                                Box {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(10.dp))
                                            .clickable { presetMenuExpanded = true }
                                            .padding(vertical = 2.dp, horizontal = 2.dp)
                                            .testTag("breathing_preset_dropdown_trigger")
                                    ) {
                                        Text(
                                            text = exercise.name,
                                            fontFamily = CormorantGaramondFontFamily,
                                            fontWeight = FontWeight.SemiBold,
                                            fontSize = if (isFullscreen) 30.sp else 24.sp,
                                            letterSpacing = 0.2.sp,
                                            color = Color.White
                                        )
                                        Icon(
                                            imageVector = Icons.Default.ArrowDropDown,
                                            contentDescription = "Change breathing exercise",
                                            tint = theme.accentColor,
                                            modifier = Modifier.size(26.dp)
                                        )
                                    }

                                    DropdownMenu(
                                        expanded = presetMenuExpanded,
                                        onDismissRequest = { presetMenuExpanded = false },
                                        containerColor = theme.surfaceMid,
                                        modifier = Modifier.border(
                                            width = 1.dp,
                                            color = Color.White.copy(alpha = 0.16f),
                                            shape = RoundedCornerShape(12.dp)
                                        )
                                    ) {
                                        presetOptions.forEach { option ->
                                            val isSelected = option.id == exercise.id
                                            DropdownMenuItem(
                                                text = {
                                                    Row(
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                                    ) {
                                                        Box(
                                                            modifier = Modifier
                                                                .size(10.dp)
                                                                .clip(CircleShape)
                                                                .background(option.theme.accentColor)
                                                        )
                                                        Column(modifier = Modifier.weight(1f)) {
                                                            Text(
                                                                text = "0${option.index + 1}. ${option.name}",
                                                                style = MaterialTheme.typography.labelLarge,
                                                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                                                color = if (isSelected) option.theme.accentColor else Color.White
                                                            )
                                                            Text(
                                                                text = option.subtitle,
                                                                style = MaterialTheme.typography.labelSmall,
                                                                color = Color.White.copy(alpha = 0.72f)
                                                            )
                                                        }
                                                        if (isSelected) {
                                                            Icon(
                                                                imageVector = Icons.Default.Check,
                                                                contentDescription = "Selected",
                                                                tint = option.theme.accentColor,
                                                                modifier = Modifier.size(16.dp)
                                                            )
                                                        }
                                                    }
                                                },
                                                onClick = {
                                                    presetMenuExpanded = false
                                                    onSelectPreset(option.id)
                                                },
                                                modifier = Modifier.testTag("breathing_preset_menu_${option.id}")
                                            )
                                        }
                                    }
                                }
                            } else {
                                Text(
                                    text = exercise.name,
                                    fontFamily = CormorantGaramondFontFamily,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = if (isFullscreen) 30.sp else 24.sp,
                                    letterSpacing = 0.2.sp,
                                    color = Color.White
                                )
                            }
                        }

                        if (!isFullscreen) {
                            CardHeaderPillButton(
                                icon = Icons.Default.Fullscreen,
                                label = "Fullscreen",
                                onClick = onToggleFullscreen,
                                testTag = "breathing_fullscreen_${exercise.id}"
                            )
                        }
                    }

                    if (hasPresetSwitcher) {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            presetOptions.forEach { option ->
                                val isSelected = option.id == exercise.id
                                val shortLabel = option.name.removeSuffix(" Breathing")
                                val pillShape = RoundedCornerShape(12.dp)
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center,
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .heightIn(min = 44.dp)
                                        .clip(pillShape)
                                        .background(
                                            if (isSelected) option.theme.buttonBg.copy(alpha = 0.85f)
                                            else Color.White.copy(alpha = 0.08f)
                                        )
                                        .border(
                                            width = if (isSelected) 1.5.dp else 1.dp,
                                            color = if (isSelected) option.theme.accentColor else Color.White.copy(alpha = 0.14f),
                                            shape = pillShape
                                        )
                                        .clickable { onSelectPreset(option.id) }
                                        .padding(horizontal = 10.dp, vertical = 8.dp)
                                        .testTag("breathing_preset_chip_${option.id}")
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(7.dp)
                                            .clip(CircleShape)
                                            .background(if (isSelected) Color.White else option.theme.accentColor)
                                    )
                                    Spacer(modifier = Modifier.width(5.dp))
                                    Text(
                                        text = shortLabel,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontSize = 12.sp,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                        color = if (isSelected) Color.White else Color.White.copy(alpha = 0.86f),
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                            }
                        }
                    }

                    Text(
                        text = exercise.benefit,
                        style = MaterialTheme.typography.bodySmall,
                        color = theme.mutedText
                    )
                }

                HorizontalDivider(color = Color.White.copy(alpha = 0.12f))

                    // Fullscreen Inline Audio Strip
                    if (isFullscreen) {
                        FullscreenAudioControlBar(
                            voiceVolume = voiceVolume,
                            voiceTrackId = voiceTrackId,
                            ambienceVolume = ambienceVolume,
                            ambienceTrackId = ambienceTrackId,
                            accentColor = theme.accentColor,
                            mutedText = theme.mutedText,
                            onVoiceVolumeChange = onVoiceVolumeChange,
                            onSelectVoiceTrack = onSelectVoiceTrack,
                            onAmbienceVolumeChange = onAmbienceVolumeChange,
                            onSelectAmbienceTrack = onSelectAmbienceTrack
                        )
                    }
                }
            }

            // Visualizer Canvas + Live Prompt
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(
                        horizontal = if (isFullscreen) 12.dp else 8.dp,
                        vertical = if (hideChrome) 16.dp else 10.dp
                    )
            ) {
                BreathingVisualizerCanvas(
                    exercise = exercise,
                    cardState = cardState,
                    snapshot = snapshot,
                    isRunning = isRunning,
                    hideProgress = hideChrome,
                    theme = theme,
                    elapsedMsProvider = elapsedMsProvider,
                    modifier = Modifier.widthIn(max = if (isFullscreen) 680.dp else 520.dp)
                )

                if (!hideChrome) {
                    Spacer(modifier = Modifier.height(4.dp))

                    Row(
                        verticalAlignment = Alignment.Bottom,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = promptHeadline,
                            fontFamily = CormorantGaramondFontFamily,
                            fontWeight = FontWeight.Medium,
                            fontSize = if (isFullscreen) 34.sp else 25.sp,
                            letterSpacing = 0.25.sp,
                            color = Color.White
                        )
                        Text(
                            text = countdownLabel,
                            fontWeight = FontWeight.Bold,
                            fontSize = if (isFullscreen) 20.sp else 16.sp,
                            color = theme.accentColor
                        )
                    }

                    Spacer(modifier = Modifier.height(4.dp))

                    Text(
                        text = promptCue,
                        style = if (isFullscreen) MaterialTheme.typography.bodyLarge else MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Medium,
                        color = theme.mutedText,
                        textAlign = TextAlign.Center
                    )

                    if (snapshot.cycleCount > 0 && !cardState.isCompleted) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "LOOP ${snapshot.cycleCount}",
                            style = MaterialTheme.typography.labelSmall,
                            letterSpacing = 1.4.sp,
                            color = theme.mutedText.copy(alpha = 0.85f)
                        )
                    }
                }
            }

            // Bottom Controls (grouped so fullscreen Arrangement.SpaceBetween keeps visualizer centered)
            if (hideChrome) {
                Spacer(modifier = Modifier.height(if (isFullscreen) 40.dp else 8.dp))
            } else {
                Column(
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    // Custom Breathing Cadence Sliders
                    if (exercise.isCustom) {
                        Text(
                            text = "Customize Breath Intervals (seconds)",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = theme.accentColor
                        )
                        val controls = listOf(
                            Triple(CadenceField.INHALE, "Inhale", 1f),
                            Triple(CadenceField.HOLD_IN, "Hold Full", 0f),
                            Triple(CadenceField.EXHALE, "Exhale", 1f),
                            Triple(CadenceField.HOLD_OUT, "Hold Empty", 0f)
                        )
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            controls.chunked(2).forEach { pair ->
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    pair.forEach { (field, label, minVal) ->
                                        val currentVal = cardState.cadence.valueFor(field)
                                        Column(
                                            modifier = Modifier
                                                .weight(1f)
                                                .clip(RoundedCornerShape(12.dp))
                                                .background(Color.White.copy(alpha = 0.08f))
                                                .border(1.dp, Color.White.copy(alpha = 0.08f), RoundedCornerShape(12.dp))
                                                .padding(horizontal = 10.dp, vertical = 8.dp)
                                        ) {
                                            Row(
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                modifier = Modifier.fillMaxWidth()
                                            ) {
                                                Text(
                                                    text = label,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = theme.mutedText
                                                )
                                                Text(
                                                    text = "${currentVal}s",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontWeight = FontWeight.Bold,
                                                    color = Color.White
                                                )
                                            }
                                            Slider(
                                                value = currentVal.toFloat(),
                                                onValueChange = {
                                                    onUpdateCustomCadence(field, it.roundToInt())
                                                },
                                                valueRange = minVal..20f,
                                                steps = (20 - minVal.toInt() - 1).coerceAtLeast(0),
                                                colors = SliderDefaults.colors(
                                                    thumbColor = theme.accentColor,
                                                    activeTrackColor = theme.accentColor,
                                                    inactiveTrackColor = Color.White.copy(alpha = 0.2f)
                                                ),
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .height(28.dp)
                                                    .testTag("custom_cadence_${field.name.lowercase()}")
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    HorizontalDivider(color = Color.White.copy(alpha = 0.10f))

                    // Custom Session Timer Controls
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Custom Timer:",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = theme.mutedText
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            listOf(2, 5, 10).forEach { mins ->
                                val selected = cardState.minutes == mins
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .heightIn(min = 36.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(if (selected) Color.White else Color.White.copy(alpha = 0.10f))
                                        .clickable { onSetMinutes(mins) }
                                        .padding(horizontal = 10.dp, vertical = 6.dp)
                                        .testTag("timer_preset_${exercise.id}_$mins")
                                ) {
                                    Text(
                                        text = "${mins}m",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = if (selected) Color(0xFF1E121A) else Color.White.copy(alpha = 0.88f)
                                    )
                                }
                            }

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(Color.White.copy(alpha = 0.10f))
                                    .border(1.dp, Color.White.copy(alpha = 0.15f), RoundedCornerShape(8.dp))
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .size(36.dp)
                                        .clickable { onSetMinutes(cardState.minutes - 1) }
                                        .testTag("timer_dec_${exercise.id}")
                                ) {
                                    Text("-", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                                }
                                Text(
                                    text = "${cardState.minutes}m",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White,
                                    modifier = Modifier.padding(horizontal = 6.dp)
                                )
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .size(36.dp)
                                        .clickable { onSetMinutes(cardState.minutes + 1) }
                                        .testTag("timer_inc_${exercise.id}")
                                ) {
                                    Text("+", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                                }
                            }
                        }
                    }

                    // Time Left & Session Progress Bar
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "Time Left: ${BreathMath.formatClock(remainingSec)}",
                                style = MaterialTheme.typography.labelMedium,
                                color = theme.mutedText
                            )
                            val loopsSuffix = if (snapshot.cycleCount > 0) " · ${snapshot.cycleCount} loops" else ""
                            Text(
                                text = "Session: ${cardState.minutes} min$loopsSuffix",
                                style = MaterialTheme.typography.labelMedium,
                                color = Color.White
                            )
                        }
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(RoundedCornerShape(999.dp))
                                .background(Color.White.copy(alpha = 0.10f))
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(progressFrac)
                                    .height(6.dp)
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(progressBrush)
                            )
                        }
                    }

                // Primary Action Row (Start/Pause/Resume/Restart + Reset)
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp)
                ) {
                    Button(
                        onClick = onPlayToggle,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = theme.buttonBg,
                            contentColor = Color.White
                        ),
                        shape = RoundedCornerShape(16.dp),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("play_toggle_${exercise.id}")
                    ) {
                        Icon(
                            imageVector = playIcon,
                            contentDescription = playLabel,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = playLabel,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            letterSpacing = 0.35.sp
                        )
                    }

                    val canReset = cardState.elapsedMs > 0L || isRunning || cardState.isCompleted
                    OutlinedButton(
                        onClick = onReset,
                        enabled = canReset,
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = Color.White.copy(alpha = 0.08f),
                            contentColor = Color.White,
                            disabledContainerColor = Color.White.copy(alpha = 0.04f),
                            disabledContentColor = Color.White.copy(alpha = 0.40f)
                        ),
                        border = androidx.compose.foundation.BorderStroke(
                            width = 1.dp,
                            color = Color.White.copy(alpha = if (canReset) 0.22f else 0.10f)
                        ),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("reset_${exercise.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Refresh,
                            contentDescription = "Reset session",
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Reset",
                            style = MaterialTheme.typography.labelLarge,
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
internal fun CardHeaderPillButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    onClick: () -> Unit,
    testTag: String
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(999.dp),
        color = Color.White.copy(alpha = 0.10f),
        border = androidx.compose.foundation.BorderStroke(1.dp, Color.White.copy(alpha = 0.16f)),
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .heightIn(min = 40.dp)
            .testTag(testTag)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
            modifier = Modifier.padding(horizontal = 11.dp, vertical = 8.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = Color.White,
                modifier = Modifier.size(15.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = Color.White,
                maxLines = 1
            )
        }
    }
}

@Composable
internal fun FullscreenAudioControlBar(
    voiceVolume: Float,
    voiceTrackId: String,
    ambienceVolume: Float,
    ambienceTrackId: String,
    accentColor: Color,
    mutedText: Color,
    onVoiceVolumeChange: (Float) -> Unit,
    onSelectVoiceTrack: (String) -> Unit,
    onAmbienceVolumeChange: (Float) -> Unit,
    onSelectAmbienceTrack: (String) -> Unit
) {
    var voiceMenuOpen by remember { mutableStateOf(false) }
    var ambienceMenuOpen by remember { mutableStateOf(false) }

    val selectedVoiceTrack = BreathingCatalog.VOICE_GUIDANCE_TRACKS.firstOrNull { it.id == voiceTrackId }
        ?: BreathingCatalog.VOICE_GUIDANCE_TRACKS.first()
    val selectedAmbienceIdx = BreathingCatalog.AMBIENCE_TRACKS.indexOfFirst { it.id == ambienceTrackId }
        .coerceAtLeast(0)
    val selectedAmbienceTrack = BreathingCatalog.AMBIENCE_TRACKS[selectedAmbienceIdx]

    Column(
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(Color.White.copy(alpha = 0.06f))
            .border(1.dp, Color.White.copy(alpha = 0.10f), RoundedCornerShape(16.dp))
            .padding(horizontal = 12.dp, vertical = 10.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Voice Vol (${(voiceVolume * 100).roundToInt()}%)",
                    style = MaterialTheme.typography.labelSmall,
                    color = mutedText
                )
                Slider(
                    value = voiceVolume,
                    onValueChange = onVoiceVolumeChange,
                    colors = SliderDefaults.colors(
                        thumbColor = accentColor,
                        activeTrackColor = accentColor,
                        inactiveTrackColor = Color.White.copy(alpha = 0.2f)
                    ),
                    modifier = Modifier.height(28.dp)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Ambience Vol (${(ambienceVolume * 100).roundToInt()}%)",
                    style = MaterialTheme.typography.labelSmall,
                    color = mutedText
                )
                Slider(
                    value = ambienceVolume,
                    onValueChange = onAmbienceVolumeChange,
                    colors = SliderDefaults.colors(
                        thumbColor = accentColor,
                        activeTrackColor = accentColor,
                        inactiveTrackColor = Color.White.copy(alpha = 0.2f)
                    ),
                    modifier = Modifier.height(28.dp)
                )
            }
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            // Voice Guidance Choosing Button
            Box(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 44.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color.White.copy(alpha = 0.10f))
                        .border(1.dp, Color.White.copy(alpha = 0.16f), RoundedCornerShape(10.dp))
                        .clickable { voiceMenuOpen = true }
                        .padding(horizontal = 10.dp, vertical = 8.dp)
                        .testTag("fs_select_voice_track")
                ) {
                    Text(
                        text = "Voice: ${selectedVoiceTrack.name}",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Icon(
                        imageVector = Icons.Default.ArrowDropDown,
                        contentDescription = "Choose voice guidance sound",
                        tint = Color.White,
                        modifier = Modifier.size(18.dp)
                    )
                }
                DropdownMenu(
                    expanded = voiceMenuOpen,
                    onDismissRequest = { voiceMenuOpen = false }
                ) {
                    BreathingCatalog.VOICE_GUIDANCE_TRACKS.forEachIndexed { idx, track ->
                        DropdownMenuItem(
                            text = {
                                Column {
                                    Text("${idx + 1}. ${track.name}", fontWeight = FontWeight.SemiBold)
                                    Text(track.subtitle, style = MaterialTheme.typography.bodySmall)
                                }
                            },
                            onClick = {
                                voiceMenuOpen = false
                                onSelectVoiceTrack(track.id)
                            }
                        )
                    }
                }
            }

            // Ambience Choosing Button
            Box(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 44.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color.White.copy(alpha = 0.10f))
                        .border(1.dp, Color.White.copy(alpha = 0.16f), RoundedCornerShape(10.dp))
                        .clickable { ambienceMenuOpen = true }
                        .padding(horizontal = 10.dp, vertical = 8.dp)
                        .testTag("fs_select_ambience_track")
                ) {
                    Text(
                        text = "Sound: ${selectedAmbienceTrack.name}",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Icon(
                        imageVector = Icons.Default.ArrowDropDown,
                        contentDescription = "Choose ambience track",
                        tint = Color.White,
                        modifier = Modifier.size(18.dp)
                    )
                }
                DropdownMenu(
                    expanded = ambienceMenuOpen,
                    onDismissRequest = { ambienceMenuOpen = false }
                ) {
                    BreathingCatalog.AMBIENCE_TRACKS.forEachIndexed { idx, track ->
                        DropdownMenuItem(
                            text = {
                                Column {
                                    Text("${idx + 1}. ${track.name}", fontWeight = FontWeight.SemiBold)
                                    Text(track.subtitle, style = MaterialTheme.typography.bodySmall)
                                }
                            },
                            onClick = {
                                ambienceMenuOpen = false
                                onSelectAmbienceTrack(track.id)
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
internal fun rememberAnimatedBreathingTheme(target: BreathingThemeTokens): BreathingThemeTokens {
    val spec = tween<Color>(durationMillis = 420)
    val surfaceTop by animateColorAsState(target.surfaceTop, spec, label = "surfaceTop")
    val surfaceMid by animateColorAsState(target.surfaceMid, spec, label = "surfaceMid")
    val surfaceBottom by animateColorAsState(target.surfaceBottom, spec, label = "surfaceBottom")
    val surfaceGlow by animateColorAsState(target.surfaceGlow, spec, label = "surfaceGlow")
    val strokeBg by animateColorAsState(target.strokeBg, spec, label = "strokeBg")
    val borderIdle by animateColorAsState(target.borderIdle, spec, label = "borderIdle")
    val borderActive by animateColorAsState(target.borderActive, spec, label = "borderActive")
    val waveBandFill by animateColorAsState(target.waveBandFill, spec, label = "waveBandFill")
    val wavePastStart by animateColorAsState(target.wavePastStart, spec, label = "wavePastStart")
    val wavePastMid by animateColorAsState(target.wavePastMid, spec, label = "wavePastMid")
    val wavePastEnd by animateColorAsState(target.wavePastEnd, spec, label = "wavePastEnd")
    val waveFutureStroke by animateColorAsState(target.waveFutureStroke, spec, label = "waveFutureStroke")
    val orbHalo by animateColorAsState(target.orbHalo, spec, label = "orbHalo")
    val orbMid by animateColorAsState(target.orbMid, spec, label = "orbMid")
    val lungTop by animateColorAsState(target.lungTop, spec, label = "lungTop")
    val lungMid by animateColorAsState(target.lungMid, spec, label = "lungMid")
    val lungBottom by animateColorAsState(target.lungBottom, spec, label = "lungBottom")
    val lungOutline by animateColorAsState(target.lungOutline, spec, label = "lungOutline")
    val accentColor by animateColorAsState(target.accentColor, spec, label = "accentColor")
    val buttonBg by animateColorAsState(target.buttonBg, spec, label = "buttonBg")
    val mutedText by animateColorAsState(target.mutedText, spec, label = "mutedText")

    return BreathingThemeTokens(
        surfaceTop = surfaceTop,
        surfaceMid = surfaceMid,
        surfaceBottom = surfaceBottom,
        surfaceGlow = surfaceGlow,
        strokeBg = strokeBg,
        borderIdle = borderIdle,
        borderActive = borderActive,
        waveBandFill = waveBandFill,
        wavePastStart = wavePastStart,
        wavePastMid = wavePastMid,
        wavePastEnd = wavePastEnd,
        waveFutureStroke = waveFutureStroke,
        orbHalo = orbHalo,
        orbMid = orbMid,
        lungTop = lungTop,
        lungMid = lungMid,
        lungBottom = lungBottom,
        lungOutline = lungOutline,
        accentColor = accentColor,
        buttonBg = buttonBg,
        mutedText = mutedText
    )
}
