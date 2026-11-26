package com.samyukthayoga.studio.ui.screens.breathing

import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.ArrowDropDown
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
    onToggleAmbience: () -> Unit,
    onAmbienceVolumeChange: (Float) -> Unit,
    onSelectAmbienceTrack: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val theme = exercise.theme
    val snapshot = BreathMath.computeSnapshot(cardState)
    val hideChrome = focusMode && !cardState.isCompleted
    val elapsedSec = cardState.elapsedMs / 1000f
    val totalSec = cardState.minutes * 60f
    val remainingSec = max(0f, totalSec - elapsedSec)
    val progressFrac = if (totalSec > 0f) (elapsedSec / totalSec).coerceIn(0f, 1f) else 0f

    val isIdleStart = !isRunning && !cardState.isCompleted && snapshot.phaseProgress == 0f && cardState.elapsedMs == 0L
    val promptHeadline = when {
        cardState.isCompleted -> "Session complete"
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

    val cardShape = if (isFullscreen) RoundedCornerShape(0.dp) else RoundedCornerShape(24.dp)
    val cardBrush = Brush.verticalGradient(
        colors = listOf(theme.surfaceTop, theme.surfaceMid, theme.surfaceBottom)
    )

    Box(
        modifier = modifier
            .then(
                if (isFullscreen) {
                    Modifier.background(cardBrush)
                } else {
                    Modifier
                        .shadow(14.dp, cardShape, ambientColor = Color(0x33201018), spotColor = Color(0x33201018))
                        .clip(cardShape)
                        .background(cardBrush)
                        .border(
                            width = if (isRunning) 1.5.dp else 1.dp,
                            color = if (isRunning) theme.borderActive else theme.borderIdle,
                            shape = cardShape
                        )
                }
            )
            .background(
                Brush.radialGradient(
                    colors = listOf(theme.surfaceGlow, Color.Transparent),
                    radius = 720f
                )
            )
            .padding(if (isFullscreen) 18.dp else 20.dp)
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            // Header Row
            Row(
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.weight(1f).padding(end = 8.dp)
                ) {
                    if (!hideChrome) {
                        Text(
                            text = "0${exercise.index + 1}. ${exercise.subtitle} · ${BreathMath.formatWaveHeadline(cardState.cadence)}",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = theme.accentColor
                        )
                    }
                    Text(
                        text = exercise.name,
                        fontFamily = CormorantGaramondFontFamily,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = if (isFullscreen) 30.sp else 24.sp,
                        letterSpacing = 0.2.sp,
                        color = Color.White
                    )
                    if (!hideChrome) {
                        Text(
                            text = exercise.benefit,
                            style = MaterialTheme.typography.bodySmall,
                            color = theme.mutedText
                        )
                    }
                }

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (isFullscreen) {
                        CardHeaderPillButton(
                            icon = if (focusMode) Icons.Default.Visibility else Icons.Default.VisibilityOff,
                            label = if (focusMode) "Focus On" else "Focus",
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
                    }
                    CardHeaderPillButton(
                        icon = if (isFullscreen) Icons.Default.FullscreenExit else Icons.Default.Fullscreen,
                        label = if (isFullscreen) "Exit" else "Fullscreen",
                        onClick = onToggleFullscreen,
                        testTag = "breathing_fullscreen_${exercise.id}"
                    )
                }
            }

            HorizontalDivider(color = Color.White.copy(alpha = 0.12f))

            // Fullscreen Inline Audio Strip
            if (isFullscreen) {
                FullscreenAudioControlBar(
                    voiceVolume = voiceVolume,
                    ambienceVolume = ambienceVolume,
                    ambienceTrackId = ambienceTrackId,
                    accentColor = theme.accentColor,
                    mutedText = theme.mutedText,
                    onVoiceVolumeChange = onVoiceVolumeChange,
                    onAmbienceVolumeChange = onAmbienceVolumeChange,
                    onSelectAmbienceTrack = onSelectAmbienceTrack
                )
            }

            // Visualizer Canvas + Live Prompt
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.fillMaxWidth()
            ) {
                BreathingVisualizerCanvas(
                    exercise = exercise,
                    cardState = cardState,
                    snapshot = snapshot,
                    isRunning = isRunning,
                    hideProgress = hideChrome,
                    modifier = Modifier.widthIn(max = if (isFullscreen) 640.dp else 460.dp)
                )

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
                    if (!hideChrome) {
                        Text(
                            text = countdownLabel,
                            fontWeight = FontWeight.Bold,
                            fontSize = if (isFullscreen) 20.sp else 16.sp,
                            color = theme.accentColor
                        )
                    }
                }

                Spacer(modifier = Modifier.height(4.dp))

                Text(
                    text = promptCue,
                    style = if (isFullscreen) MaterialTheme.typography.bodyLarge else MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.Medium,
                    color = theme.mutedText,
                    textAlign = TextAlign.Center
                )

                if (!hideChrome && snapshot.cycleCount > 0 && !cardState.isCompleted) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "LOOP ${snapshot.cycleCount}",
                        style = MaterialTheme.typography.labelSmall,
                        letterSpacing = 1.4.sp,
                        color = theme.mutedText.copy(alpha = 0.85f)
                    )
                }
            }

            // Phase Breakdown Strip
            AnimatedVisibility(visible = !hideChrome) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        snapshot.phases.forEach { segment ->
                            val isActive = (isRunning || cardState.elapsedMs > 0L) &&
                                !cardState.isCompleted &&
                                snapshot.phase == segment.phase
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(Color.White.copy(alpha = if (isActive) 0.14f else 0.06f))
                                    .border(
                                        width = 1.dp,
                                        color = if (isActive) Color.White.copy(alpha = 0.35f) else Color.Transparent,
                                        shape = RoundedCornerShape(12.dp)
                                    )
                                    .padding(horizontal = 6.dp, vertical = 8.dp)
                            ) {
                                Text(
                                    text = segment.phase.label.uppercase(),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    letterSpacing = 0.6.sp,
                                    color = if (isActive) theme.accentColor else theme.mutedText,
                                    maxLines = 1
                                )
                                Text(
                                    text = "${segment.durationSec}s",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White
                                )
                            }
                        }
                    }

                    // Custom Breathing Cadence Sliders
                    if (exercise.isCustom) {
                        HorizontalDivider(color = Color.White.copy(alpha = 0.10f))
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
                                    .background(
                                        Brush.horizontalGradient(
                                            colors = listOf(theme.wavePastStart, theme.wavePastEnd)
                                        )
                                    )
                            )
                        }
                    }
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

@Composable
private fun CardHeaderPillButton(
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
private fun FullscreenAudioControlBar(
    voiceVolume: Float,
    ambienceVolume: Float,
    ambienceTrackId: String,
    accentColor: Color,
    mutedText: Color,
    onVoiceVolumeChange: (Float) -> Unit,
    onAmbienceVolumeChange: (Float) -> Unit,
    onSelectAmbienceTrack: (String) -> Unit
) {
    var trackMenuOpen by remember { mutableStateOf(false) }
    val selectedTrack = BreathingCatalog.AMBIENCE_TRACKS.firstOrNull { it.id == ambienceTrackId }
        ?: BreathingCatalog.AMBIENCE_TRACKS.first()

    Column(
        verticalArrangement = Arrangement.spacedBy(8.dp),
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

        Box(modifier = Modifier.fillMaxWidth()) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 44.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color.White.copy(alpha = 0.10f))
                    .border(1.dp, Color.White.copy(alpha = 0.16f), RoundedCornerShape(10.dp))
                    .clickable { trackMenuOpen = true }
                    .padding(horizontal = 12.dp, vertical = 8.dp)
            ) {
                Text(
                    text = "Sound: ${selectedTrack.name}",
                    style = MaterialTheme.typography.labelMedium,
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Icon(
                    imageVector = Icons.Default.ArrowDropDown,
                    contentDescription = "Choose ambience track",
                    tint = Color.White
                )
            }
            DropdownMenu(
                expanded = trackMenuOpen,
                onDismissRequest = { trackMenuOpen = false }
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
                            trackMenuOpen = false
                            onSelectAmbienceTrack(track.id)
                        }
                    )
                }
            }
        }
    }
}
