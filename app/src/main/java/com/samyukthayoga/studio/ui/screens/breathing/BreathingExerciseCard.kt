package com.samyukthayoga.studio.ui.screens.breathing

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.fillMaxSize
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
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.samyukthayoga.studio.ui.theme.CormorantGaramondFontFamily
import kotlinx.coroutines.flow.StateFlow
import java.util.Locale
import kotlin.math.ceil
import kotlin.math.max
import kotlin.math.roundToInt

private val ExCardShape = RoundedCornerShape(24.dp)
private val ExFullscreenCardShape = RoundedCornerShape(0.dp)
private val ExPillShape12 = RoundedCornerShape(12.dp)
private val ExPillShape999 = RoundedCornerShape(999.dp)
private val ExChipShape8 = RoundedCornerShape(8.dp)
private val ExButtonShape16 = RoundedCornerShape(16.dp)
private val ExDropdownShape12 = RoundedCornerShape(12.dp)
private val ExSectionShape14 = RoundedCornerShape(14.dp)
private val ExRatePillShape10 = RoundedCornerShape(10.dp)
private val ExFsAudioBarShape16 = RoundedCornerShape(16.dp)
private val ExWhite04 = Color.White.copy(alpha = 0.04f)
private val ExWhite06 = Color.White.copy(alpha = 0.06f)
private val ExWhite08 = Color.White.copy(alpha = 0.08f)
private val ExWhite10 = Color.White.copy(alpha = 0.10f)
private val ExWhite12 = Color.White.copy(alpha = 0.12f)
private val ExWhite14 = Color.White.copy(alpha = 0.14f)
private val ExWhite15 = Color.White.copy(alpha = 0.15f)
private val ExWhite16 = Color.White.copy(alpha = 0.16f)
private val ExWhite18 = Color.White.copy(alpha = 0.18f)
private val ExWhite20 = Color.White.copy(alpha = 0.20f)
private val ExWhite22 = Color.White.copy(alpha = 0.22f)
private val ExWhite40 = Color.White.copy(alpha = 0.40f)
private val ExWhite72 = Color.White.copy(alpha = 0.72f)
private val ExWhite85 = Color.White.copy(alpha = 0.85f)
private val ExWhite88 = Color.White.copy(alpha = 0.88f)
private val ExHeaderPillBorder = BorderStroke(1.dp, ExWhite16)
private val ExDisabledResetBorder = BorderStroke(1.dp, ExWhite10)
private val ExEnabledResetBorder = BorderStroke(1.dp, ExWhite22)
private val ExCadenceControlsRows = listOf(
    listOf(Triple(CadenceField.INHALE, "Inhale", 1f), Triple(CadenceField.HOLD_IN, "Hold Full", 0f)),
    listOf(Triple(CadenceField.EXHALE, "Exhale", 1f), Triple(CadenceField.HOLD_OUT, "Hold Empty", 0f))
)
private val ExTimerPresets = listOf(2, 5, 10)
private val ExGrowthRates = listOf(5, 10, 15, 20, 30)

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
    onUpdateProgressiveLoad: (ProgressiveLoadConfig) -> Unit = {},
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
    elapsedMsProvider: (() -> Long)? = null,
    activeElapsedFlow: StateFlow<Long>? = null
) {
    val theme = if (presetOptions.size > 1) {
        rememberAnimatedBreathingTheme(exercise.theme)
    } else {
        exercise.theme
    }
    val hideChrome = focusMode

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

    val cardShape = if (isFullscreen) ExFullscreenCardShape else ExCardShape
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

    val cardContent: @Composable () -> Unit = {
        Box(
            propagateMinConstraints = isFullscreen,
            modifier = Modifier
                .fillMaxWidth()
                .drawBehind {
                    drawRect(cardBrush)
                    drawRect(glowBrush)
                }
                .padding(if (isFullscreen) 18.dp else 20.dp)
        ) {
            if (hideChrome) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .then(if (isFullscreen) Modifier.fillMaxSize() else Modifier.padding(vertical = 8.dp))
                ) {
                    Box(modifier = Modifier.align(Alignment.TopEnd)) {
                        CardHeaderPillButton(
                            icon = Icons.Default.Visibility,
                            label = "Focus On",
                            onClick = onToggleFocus,
                            testTag = if (isFullscreen) "fs_focus_toggle_button" else "card_focus_toggle_button_${exercise.id}"
                        )
                    }
                    BreathingVisualizerCanvas(
                        exercise = exercise,
                        cadence = cardState.cadence,
                        isCompleted = cardState.isCompleted,
                        pausedElapsedMs = if (isRunning) -1L else cardState.elapsedMs,
                        isRunning = isRunning,
                        hideProgress = true,
                        progressive = cardState.progressive,
                        theme = theme,
                        elapsedMsProvider = elapsedMsProvider,
                        modifier = Modifier
                            .align(Alignment.Center)
                            .padding(
                                horizontal = if (isFullscreen) 12.dp else 8.dp,
                                vertical = if (isFullscreen) 0.dp else 44.dp
                            )
                            .widthIn(max = if (isFullscreen) 680.dp else 520.dp)
                    )
                }
            } else {
            Column(
                verticalArrangement = if (isFullscreen) Arrangement.SpaceBetween else Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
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
                            val headerNum = when {
                                exercise.isCustom -> "04"
                                exercise.isDoubleBreath -> "03"
                                exercise.isStaircaseSips -> "02"
                                else -> "01"
                            }
                            val cadenceLabel = if (exercise.isDoubleBreath) {
                                "Double breath in · long sigh out"
                            } else if (exercise.isStaircaseSips) {
                                "Three little sips in · one long breath out"
                            } else if (exercise.isCustom && cardState.progressive.enabled) {
                                "${BreathMath.formatWaveHeadline(cardState.cadence)} · +${cardState.progressive.growthPercentPerCycle}%/breath"
                            } else {
                                BreathMath.formatWaveHeadline(cardState.cadence)
                            }
                            Text(
                                text = "$headerNum. ${exercise.subtitle} · $cadenceLabel",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = theme.accentColor,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (hasPresetSwitcher) {
                                Box {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                                        modifier = Modifier
                                            .clip(ExRatePillShape10)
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

                                    if (presetMenuExpanded) {
                                        DropdownMenu(
                                            expanded = true,
                                            onDismissRequest = { presetMenuExpanded = false },
                                            containerColor = theme.surfaceMid,
                                            modifier = Modifier.border(
                                                width = 1.dp,
                                                color = ExWhite16,
                                                shape = ExDropdownShape12
                                            )
                                        ) {
                                        presetOptions.forEachIndexed { presetIdx, option ->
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
                                                                .background(option.theme.accentColor, CircleShape)
                                                        )
                                                        Column(modifier = Modifier.weight(1f)) {
                                                            Text(
                                                                text = "${String.format(Locale.US, "%02d", presetIdx + 1)}. ${option.name}",
                                                                style = MaterialTheme.typography.labelLarge,
                                                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                                                color = if (isSelected) option.theme.accentColor else Color.White
                                                            )
                                                            Text(
                                                                text = option.subtitle,
                                                                style = MaterialTheme.typography.labelSmall,
                                                                color = ExWhite72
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
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center,
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .heightIn(min = 44.dp)
                                        .clip(ExPillShape12)
                                        .background(
                                            if (isSelected) option.theme.buttonBg.copy(alpha = 0.85f)
                                            else ExWhite08
                                        )
                                        .border(
                                            width = if (isSelected) 1.5.dp else 1.dp,
                                            color = if (isSelected) option.theme.accentColor else ExWhite14,
                                            shape = ExPillShape12
                                        )
                                        .clickable { onSelectPreset(option.id) }
                                        .padding(horizontal = 10.dp, vertical = 8.dp)
                                        .testTag("breathing_preset_chip_${option.id}")
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(7.dp)
                                            .background(if (isSelected) Color.White else option.theme.accentColor, CircleShape)
                                    )
                                    Spacer(modifier = Modifier.width(5.dp))
                                    Text(
                                        text = shortLabel,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontSize = 12.sp,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                        color = if (isSelected) Color.White else ExWhite88,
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
                        color = theme.mutedText,
                        minLines = 2,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                HorizontalDivider(color = ExWhite12)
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
                    cadence = cardState.cadence,
                    isCompleted = cardState.isCompleted,
                    pausedElapsedMs = if (isRunning) -1L else cardState.elapsedMs,
                    isRunning = isRunning,
                    hideProgress = hideChrome,
                    progressive = cardState.progressive,
                    theme = theme,
                    elapsedMsProvider = elapsedMsProvider,
                    modifier = Modifier.widthIn(max = if (isFullscreen) 680.dp else 520.dp)
                )

                if (!hideChrome) {
                    Spacer(modifier = Modifier.height(4.dp))
                    BreathingLivePromptSection(
                        exercise = exercise,
                        cardState = cardState,
                        isRunning = isRunning,
                        isFullscreen = isFullscreen,
                        accentColor = theme.accentColor,
                        mutedText = theme.mutedText,
                        activeElapsedFlow = activeElapsedFlow
                    )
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
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            ExCadenceControlsRows.forEach { pair ->
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    pair.forEach { (field, label, minVal) ->
                                        val currentVal = cardState.cadence.valueFor(field)
                                        Column(
                                            modifier = Modifier
                                                .weight(1f)
                                                .background(ExWhite08, ExDropdownShape12)
                                                .border(1.dp, ExWhite08, ExDropdownShape12)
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
                                                    inactiveTrackColor = ExWhite20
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

                        // Exponential Progressive Load Controls
                        CustomProgressiveLoadSection(
                            cadence = cardState.cadence,
                            progressive = cardState.progressive,
                            theme = theme,
                            onUpdateProgressiveLoad = onUpdateProgressiveLoad
                        )
                    }

                    HorizontalDivider(color = ExWhite10)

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
                            ExTimerPresets.forEach { mins ->
                                val selected = cardState.minutes == mins
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .heightIn(min = 36.dp)
                                        .clip(ExChipShape8)
                                        .background(if (selected) Color.White else ExWhite10)
                                        .clickable { onSetMinutes(mins) }
                                        .padding(horizontal = 10.dp, vertical = 6.dp)
                                        .testTag("timer_preset_${exercise.id}_$mins")
                                ) {
                                    Text(
                                        text = "${mins}m",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = if (selected) Color(0xFF1E121A) else ExWhite88
                                    )
                                }
                            }

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .background(ExWhite10, ExChipShape8)
                                    .border(1.dp, ExWhite15, ExChipShape8)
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

                    // Time Left & Session Progress Bar (isolated 1Hz leaf)
                    BreathingSessionProgressBar(
                        exercise = exercise,
                        cardState = cardState,
                        mutedText = theme.mutedText,
                        progressBrush = progressBrush,
                        activeElapsedFlow = activeElapsedFlow
                    )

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
                            shape = ExButtonShape16,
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
                                letterSpacing = 0.35.sp,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        val canReset = cardState.elapsedMs > 0L || isRunning || cardState.isCompleted
                        OutlinedButton(
                            onClick = onReset,
                            enabled = canReset,
                            shape = ExButtonShape16,
                            colors = ButtonDefaults.outlinedButtonColors(
                                containerColor = ExWhite08,
                                contentColor = Color.White,
                                disabledContainerColor = ExWhite04,
                                disabledContentColor = ExWhite40
                            ),
                            border = if (canReset) ExEnabledResetBorder else ExDisabledResetBorder,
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
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                }
            }
        }
    }
    }
    }

    if (isFullscreen) {
        Box(modifier = modifier) {
            cardContent()
        }
    } else {
        val cardBorder = remember(isRunning, theme.borderActive, theme.borderIdle) {
            BorderStroke(
                width = if (isRunning) 1.5.dp else 1.dp,
                color = if (isRunning) theme.borderActive else theme.borderIdle
            )
        }
        Surface(
            shape = cardShape,
            color = Color.Transparent,
            shadowElevation = 0.dp,
            border = cardBorder,
            modifier = modifier
        ) {
            cardContent()
        }
    }
}

@Composable
private fun BreathingLivePromptSection(
    exercise: BreathingExerciseSpec,
    cardState: CardSessionState,
    isRunning: Boolean,
    isFullscreen: Boolean,
    accentColor: Color,
    mutedText: Color,
    activeElapsedFlow: StateFlow<Long>?
) {
    val liveElapsedMs = activeElapsedFlow?.collectAsStateWithLifecycle()?.value ?: cardState.elapsedMs
    val snapshot = remember(
        cardState.cadence,
        cardState.progressive,
        liveElapsedMs,
        exercise.isStaircaseSips,
        exercise.isDoubleBreath
    ) {
        BreathMath.computeSnapshot(
            cardState = if (liveElapsedMs == cardState.elapsedMs) cardState else cardState.copy(elapsedMs = liveElapsedMs),
            isStaircaseSips = exercise.isStaircaseSips,
            isDoubleBreath = exercise.isDoubleBreath
        )
    }

    val isIdleStart = !isRunning && !cardState.isCompleted && snapshot.phaseProgress == 0f && liveElapsedMs == 0L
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
    val loopLabel = when {
        cardState.isCompleted -> "SESSION COMPLETE"
        snapshot.cycleCount > 0 && cardState.progressive.enabled ->
            "LOOP ${snapshot.cycleCount} · ${String.format(Locale.US, "%.2fx", snapshot.activeCycleScale)} PROGRESSIVE LOAD"
        snapshot.cycleCount > 0 -> "LOOP ${snapshot.cycleCount}"
        cardState.progressive.enabled ->
            "READY · EXPONENTIAL +${cardState.progressive.growthPercentPerCycle}% PER BREATH"
        else -> "READY TO BEGIN"
    }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.fillMaxWidth()
    ) {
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
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f, fill = false)
            )
            Text(
                text = countdownLabel,
                style = MaterialTheme.typography.titleMedium.copy(
                    fontWeight = FontWeight.Bold,
                    fontSize = if (isFullscreen) 20.sp else 16.sp,
                    fontFeatureSettings = "tnum"
                ),
                color = accentColor,
                textAlign = TextAlign.Center,
                modifier = Modifier.widthIn(min = 38.dp)
            )
        }

        Spacer(modifier = Modifier.height(4.dp))

        Text(
            text = promptCue,
            style = if (isFullscreen) MaterialTheme.typography.bodyLarge else MaterialTheme.typography.bodySmall,
            fontWeight = FontWeight.Medium,
            color = mutedText,
            textAlign = TextAlign.Center,
            minLines = 2,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )

        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = loopLabel,
            style = MaterialTheme.typography.labelSmall,
            letterSpacing = 1.4.sp,
            color = mutedText.copy(
                alpha = if (snapshot.cycleCount > 0 || cardState.isCompleted) 0.85f else 0.58f
            ),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun BreathingSessionProgressBar(
    exercise: BreathingExerciseSpec,
    cardState: CardSessionState,
    mutedText: Color,
    progressBrush: Brush,
    activeElapsedFlow: StateFlow<Long>?
) {
    val liveElapsedMs = activeElapsedFlow?.collectAsStateWithLifecycle()?.value ?: cardState.elapsedMs
    val snapshot = remember(
        cardState.cadence,
        cardState.progressive,
        liveElapsedMs,
        exercise.isStaircaseSips,
        exercise.isDoubleBreath
    ) {
        BreathMath.computeSnapshot(
            cardState = if (liveElapsedMs == cardState.elapsedMs) cardState else cardState.copy(elapsedMs = liveElapsedMs),
            isStaircaseSips = exercise.isStaircaseSips,
            isDoubleBreath = exercise.isDoubleBreath
        )
    }
    val elapsedSec = liveElapsedMs / 1000f
    val totalSec = cardState.minutes * 60f
    val remainingSec = max(0f, totalSec - elapsedSec)
    val progressFrac = if (totalSec > 0f) (elapsedSec / totalSec).coerceIn(0f, 1f) else 0f

    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = "Time Left: ${BreathMath.formatClock(remainingSec)}",
                style = MaterialTheme.typography.labelMedium,
                color = mutedText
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
                .background(ExWhite10, ExPillShape999)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(progressFrac)
                    .height(6.dp)
                    .background(progressBrush, ExPillShape999)
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CustomProgressiveLoadSection(
    cadence: BreathCadence,
    progressive: ProgressiveLoadConfig,
    theme: BreathingThemeTokens,
    onUpdateProgressiveLoad: (ProgressiveLoadConfig) -> Unit
) {
    Column(
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier
            .fillMaxWidth()
            .background(
                if (progressive.enabled) theme.accentColor.copy(alpha = 0.10f) else ExWhite06,
                ExSectionShape14
            )
            .border(
                width = 1.dp,
                color = if (progressive.enabled) theme.accentColor.copy(alpha = 0.45f) else ExWhite10,
                shape = ExSectionShape14
            )
            .padding(horizontal = 12.dp, vertical = 10.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier
                .fillMaxWidth()
                .clickable {
                    onUpdateProgressiveLoad(progressive.copy(enabled = !progressive.enabled))
                }
        ) {
            Column(
                verticalArrangement = Arrangement.spacedBy(2.dp),
                modifier = Modifier
                    .weight(1f)
                    .padding(end = 10.dp)
            ) {
                Text(
                    text = "Progressive Exponential Load",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = Color.White
                )
                Text(
                    text = if (progressive.enabled) {
                        "Grows +${progressive.growthPercentPerCycle}% exponentially each breath up to ${String.format(Locale.US, "%.2fx", progressive.maxScaleMultiplier)}"
                    } else {
                        "Exponentially deepen every breath cycle with custom growth & cap"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = theme.mutedText
                )
            }
            Switch(
                checked = progressive.enabled,
                onCheckedChange = { checked ->
                    onUpdateProgressiveLoad(progressive.copy(enabled = checked))
                },
                colors = SwitchDefaults.colors(
                    checkedThumbColor = Color(0xFF190C1C),
                    checkedTrackColor = theme.accentColor,
                    uncheckedThumbColor = ExWhite85,
                    uncheckedTrackColor = ExWhite18
                ),
                modifier = Modifier.testTag("custom_progressive_toggle")
            )
        }

        AnimatedVisibility(visible = progressive.enabled) {
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                // Quick Exponential Growth Presets + Fine Slider
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Exponential Growth / Breath",
                            style = MaterialTheme.typography.labelSmall,
                            color = theme.mutedText
                        )
                        Text(
                            text = "+${progressive.growthPercentPerCycle}%",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = theme.accentColor
                        )
                    }
                    Slider(
                        value = progressive.growthPercentPerCycle.toFloat(),
                        onValueChange = { value ->
                            onUpdateProgressiveLoad(
                                progressive.copy(growthPercentPerCycle = value.roundToInt().coerceIn(2, 50))
                            )
                        },
                        valueRange = 2f..50f,
                        steps = 47,
                        colors = SliderDefaults.colors(
                            thumbColor = theme.accentColor,
                            activeTrackColor = theme.accentColor,
                            inactiveTrackColor = ExWhite20
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(28.dp)
                            .testTag("custom_progressive_growth_slider")
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        ExGrowthRates.forEach { pct ->
                            val selected = progressive.growthPercentPerCycle == pct
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .heightIn(min = 36.dp)
                                    .clip(ExRatePillShape10)
                                    .background(if (selected) theme.buttonBg else ExWhite08)
                                    .border(
                                        width = 1.dp,
                                        color = if (selected) theme.accentColor else ExWhite14,
                                        shape = ExRatePillShape10
                                    )
                                    .clickable {
                                        onUpdateProgressiveLoad(progressive.copy(growthPercentPerCycle = pct))
                                    }
                                    .padding(horizontal = 10.dp, vertical = 6.dp)
                                    .testTag("custom_progressive_rate_pill_$pct")
                            ) {
                                Text(
                                    text = "+$pct%",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    color = Color.White
                                )
                            }
                        }
                    }
                }

                // Max Scale Cap Slider (0.25x steps from 1.25x to 5.0x)
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Max Progressive Load Cap",
                            style = MaterialTheme.typography.labelSmall,
                            color = theme.mutedText
                        )
                        Text(
                            text = String.format(Locale.US, "%.2fx base", progressive.maxScaleMultiplier),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                    }
                    Slider(
                        value = progressive.maxScaleMultiplier,
                        onValueChange = { raw ->
                            val snapped = ((raw * 4f).roundToInt() / 4f).coerceIn(1.25f, 5.0f)
                            onUpdateProgressiveLoad(progressive.copy(maxScaleMultiplier = snapped))
                        },
                        valueRange = 1.25f..5.0f,
                        steps = 14,
                        colors = SliderDefaults.colors(
                            thumbColor = theme.accentColor,
                            activeTrackColor = theme.accentColor,
                            inactiveTrackColor = ExWhite20
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(28.dp)
                            .testTag("custom_progressive_cap_slider")
                    )
                }

                // Phases Scaled Selector
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "Scale Target",
                        style = MaterialTheme.typography.labelSmall,
                        color = theme.mutedText
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        ProgressiveTarget.entries.forEach { target ->
                            val selected = progressive.target == target
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .heightIn(min = 38.dp)
                                    .clip(ExRatePillShape10)
                                    .background(if (selected) theme.buttonBg else ExWhite08)
                                    .border(
                                        width = 1.dp,
                                        color = if (selected) theme.accentColor else ExWhite14,
                                        shape = ExRatePillShape10
                                    )
                                    .clickable {
                                        onUpdateProgressiveLoad(progressive.copy(target = target))
                                    }
                                    .padding(horizontal = 10.dp, vertical = 6.dp)
                                    .testTag("custom_progressive_target_${target.name.lowercase()}")
                            ) {
                                Text(
                                    text = target.label,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    color = Color.White
                                )
                            }
                        }
                    }
                }

                // Live Cycle Curve Preview
                val previewCycles = remember(cadence, progressive) {
                    listOf(0, 1, 2, 4).map { cIdx ->
                        val phases = BreathMath.getCyclePhases(cadence, cIdx, progressive)
                        val total = BreathMath.formatSecondsTag(phases.sumOf { it.durationSec })
                        val inSec = BreathMath.formatSecondsTag(
                            phases.firstOrNull { it.phase == BreathPhase.INHALE }?.durationSec ?: 0.0
                        )
                        val outSec = BreathMath.formatSecondsTag(
                            phases.firstOrNull { it.phase == BreathPhase.EXHALE }?.durationSec ?: 0.0
                        )
                        "B${cIdx + 1}: ${inSec}s/${outSec}s (${total}s)"
                    }
                }
                Text(
                    text = previewCycles.joinToString("  ·  "),
                    style = MaterialTheme.typography.labelSmall,
                    color = theme.accentColor.copy(alpha = 0.92f),
                    modifier = Modifier.testTag("custom_progressive_preview")
                )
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
        shape = ExPillShape999,
        color = ExWhite10,
        border = ExHeaderPillBorder,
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
    var ambienceMenuOpen by remember { mutableStateOf(false) }

    val selectedVoiceTrack = BreathingCatalog.BREATHING_VOICE_TRACKS.firstOrNull { it.id == voiceTrackId }
        ?: BreathingCatalog.BREATHING_VOICE_TRACKS.first()
    val selectedAmbienceIdx = BreathingCatalog.AMBIENCE_TRACKS.indexOfFirst { it.id == ambienceTrackId }
        .coerceAtLeast(0)
    val selectedAmbienceTrack = BreathingCatalog.AMBIENCE_TRACKS[selectedAmbienceIdx]

    Column(
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier
            .fillMaxWidth()
            .background(ExWhite06, ExFsAudioBarShape16)
            .border(1.dp, ExWhite10, ExFsAudioBarShape16)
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
            // Voice Guidance default pill (Studio Voice Cues)
            Box(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 44.dp)
                        .clip(ExRatePillShape10)
                        .background(ExWhite10)
                        .border(1.dp, ExWhite16, ExRatePillShape10)
                        .clickable { onSelectVoiceTrack(selectedVoiceTrack.id) }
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
                        .clip(ExRatePillShape10)
                        .background(ExWhite10)
                        .border(1.dp, ExWhite16, ExRatePillShape10)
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
                if (ambienceMenuOpen) {
                    DropdownMenu(
                        expanded = true,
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
}

@Composable
internal fun rememberAnimatedBreathingTheme(target: BreathingThemeTokens): BreathingThemeTokens {
    var fromTheme by remember { mutableStateOf(target) }
    var toTheme by remember { mutableStateOf(target) }
    val progress = remember { Animatable(1f) }

    if (target != toTheme) {
        fromTheme = if (progress.value >= 0.999f) toTheme else lerpBreathingTheme(fromTheme, toTheme, progress.value)
        toTheme = target
    }

    LaunchedEffect(toTheme) {
        if (fromTheme != toTheme) {
            progress.snapTo(0f)
            progress.animateTo(1f, animationSpec = tween(durationMillis = 360))
            fromTheme = toTheme
        }
    }

    val fraction = progress.value
    if (fromTheme == toTheme || fraction >= 0.999f) {
        return toTheme
    }
    return lerpBreathingTheme(fromTheme, toTheme, fraction)
}

private fun lerpBreathingTheme(
    start: BreathingThemeTokens,
    stop: BreathingThemeTokens,
    fraction: Float
): BreathingThemeTokens = BreathingThemeTokens(
    surfaceTop = lerp(start.surfaceTop, stop.surfaceTop, fraction),
    surfaceMid = lerp(start.surfaceMid, stop.surfaceMid, fraction),
    surfaceBottom = lerp(start.surfaceBottom, stop.surfaceBottom, fraction),
    surfaceGlow = lerp(start.surfaceGlow, stop.surfaceGlow, fraction),
    strokeBg = lerp(start.strokeBg, stop.strokeBg, fraction),
    borderIdle = lerp(start.borderIdle, stop.borderIdle, fraction),
    borderActive = lerp(start.borderActive, stop.borderActive, fraction),
    waveBandFill = lerp(start.waveBandFill, stop.waveBandFill, fraction),
    wavePastStart = lerp(start.wavePastStart, stop.wavePastStart, fraction),
    wavePastMid = lerp(start.wavePastMid, stop.wavePastMid, fraction),
    wavePastEnd = lerp(start.wavePastEnd, stop.wavePastEnd, fraction),
    waveFutureStroke = lerp(start.waveFutureStroke, stop.waveFutureStroke, fraction),
    orbHalo = lerp(start.orbHalo, stop.orbHalo, fraction),
    orbMid = lerp(start.orbMid, stop.orbMid, fraction),
    lungTop = lerp(start.lungTop, stop.lungTop, fraction),
    lungMid = lerp(start.lungMid, stop.lungMid, fraction),
    lungBottom = lerp(start.lungBottom, stop.lungBottom, fraction),
    lungOutline = lerp(start.lungOutline, stop.lungOutline, fraction),
    accentColor = lerp(start.accentColor, stop.accentColor, fraction),
    buttonBg = lerp(start.buttonBg, stop.buttonBg, fraction),
    mutedText = lerp(start.mutedText, stop.mutedText, fraction)
)
