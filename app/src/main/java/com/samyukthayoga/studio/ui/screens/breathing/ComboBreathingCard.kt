package com.samyukthayoga.studio.ui.screens.breathing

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
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.FullscreenExit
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
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.samyukthayoga.studio.ui.theme.CormorantGaramondFontFamily
import kotlinx.coroutines.flow.StateFlow
import kotlin.math.ceil
import kotlin.math.max

private val ComboCardShape = RoundedCornerShape(24.dp)
private val ComboFullscreenCardShape = RoundedCornerShape(0.dp)
private val ComboStepRowShape = RoundedCornerShape(14.dp)
private val ComboStepFieldShape = RoundedCornerShape(8.dp)
private val ComboPillShape = RoundedCornerShape(999.dp)
private val ComboBtnShape = RoundedCornerShape(16.dp)
private val ComboAvailableExercises = BreathingCatalog.EXERCISES.filter { !it.isCombo }
private val ComboWhite04 = Color.White.copy(alpha = 0.04f)
private val ComboWhite06 = Color.White.copy(alpha = 0.06f)
private val ComboWhite08 = Color.White.copy(alpha = 0.08f)
private val ComboWhite09 = Color.White.copy(alpha = 0.09f)
private val ComboWhite10 = Color.White.copy(alpha = 0.10f)
private val ComboWhite12 = Color.White.copy(alpha = 0.12f)
private val ComboWhite14 = Color.White.copy(alpha = 0.14f)
private val ComboWhite22 = Color.White.copy(alpha = 0.22f)
private val ComboWhite40 = Color.White.copy(alpha = 0.40f)
private val ComboWhite72 = Color.White.copy(alpha = 0.72f)
private val ComboWhite80 = Color.White.copy(alpha = 0.80f)
private val ComboEnabledBorder = BorderStroke(1.dp, ComboWhite22)
private val ComboDisabledBorder = BorderStroke(1.dp, ComboWhite10)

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
    customCadence: BreathCadence,
    customProgressive: ProgressiveLoadConfig = ProgressiveLoadConfig(),
    elapsedMsProvider: (() -> Long)? = null,
    activeElapsedFlow: StateFlow<Long>? = null,
    modifier: Modifier = Modifier
) {
    val comboRuntime = remember(comboSteps, cardState.elapsedMs) {
        BreathMath.resolveComboState(comboSteps, cardState.elapsedMs)
    }
    val activeExercise = comboRuntime.activeExercise
    val hasDistinctExercises = remember(comboSteps) {
        comboSteps.asSequence().map { it.exerciseId }.distinct().take(2).count() > 1
    }
    val theme = if (hasDistinctExercises) {
        rememberAnimatedBreathingTheme(activeExercise.theme)
    } else {
        activeExercise.theme
    }
    val activeCadence = if (activeExercise.isCustom) customCadence else activeExercise.defaultCadence
    val activeProgressive = if (activeExercise.isCustom) customProgressive else ProgressiveLoadConfig()

    val stepElapsedMsProvider: (() -> Long)? = remember(elapsedMsProvider, comboSteps) {
        elapsedMsProvider?.let { totalProvider ->
            { BreathMath.resolveComboState(comboSteps, totalProvider()).stepElapsedMs }
        }
    }

    val hideChrome = focusMode
    val totalMinutes = remember(comboSteps) { comboSteps.sumOf { it.minutes }.coerceAtLeast(1) }

    val playLabel = when {
        isRunning -> "Pause"
        cardState.isCompleted -> "Restart"
        cardState.elapsedMs > 0L -> "Resume"
        else -> "Start Combo"
    }
    val playIcon = when {
        isRunning -> Icons.Default.Pause
        cardState.isCompleted -> Icons.Default.Refresh
        else -> Icons.Default.PlayArrow
    }

    var addStepMenuExpanded by remember { mutableStateOf(false) }

    val cardShape = if (isFullscreen) ComboFullscreenCardShape else ComboCardShape
    val cardBrush = remember(theme.surfaceTop, theme.surfaceMid, theme.surfaceBottom) {
        Brush.verticalGradient(colors = listOf(theme.surfaceTop, theme.surfaceMid, theme.surfaceBottom))
    }
    val glowBrush = remember(theme.surfaceGlow) {
        Brush.radialGradient(colors = listOf(theme.surfaceGlow, Color.Transparent), radius = 720f)
    }
    val progressBrush = remember(theme.wavePastStart, theme.wavePastEnd) {
        Brush.horizontalGradient(colors = listOf(theme.wavePastStart, theme.wavePastEnd))
    }

    val comboContent: @Composable () -> Unit = {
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
                            testTag = if (isFullscreen) "fs_focus_toggle_button" else "card_focus_toggle_button_combo-breathing"
                        )
                    }
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .align(Alignment.Center)
                            .fillMaxWidth()
                            .padding(
                                horizontal = if (isFullscreen) 12.dp else 8.dp,
                                vertical = if (isFullscreen) 0.dp else 44.dp
                            )
                    ) {
                        BreathingVisualizerCanvas(
                            exercise = activeExercise,
                            cadence = activeCadence,
                            isCompleted = cardState.isCompleted,
                            pausedElapsedMs = if (isRunning && !comboRuntime.isInTransitionGap) -1L else comboRuntime.stepElapsedMs,
                            isRunning = isRunning && !comboRuntime.isInTransitionGap,
                            hideProgress = true,
                            progressive = activeProgressive,
                            theme = theme,
                            elapsedMsProvider = stepElapsedMsProvider,
                            modifier = Modifier.widthIn(max = if (isFullscreen) 680.dp else 520.dp)
                        )
                        if (comboRuntime.isInTransitionGap) {
                            Spacer(modifier = Modifier.height(10.dp))
                            ComboGapFocusBadge(
                                comboSteps = comboSteps,
                                fallbackElapsedMs = cardState.elapsedMs,
                                accentColor = theme.accentColor,
                                activeElapsedFlow = activeElapsedFlow
                            )
                        }
                    }
                }
            } else {
            Column(
                verticalArrangement = if (isFullscreen) Arrangement.SpaceBetween else Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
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
                                testTag = "breathing_fullscreen_combo-breathing"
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
                            Text(
                                text = "05. SEQUENTIAL PRACTICE · ${comboSteps.size} STEPS · ${totalMinutes}m",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = theme.accentColor,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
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
                                text = if (comboRuntime.isInTransitionGap) {
                                    "Next: Step ${comboRuntime.activeStepIndex + 2}/${comboSteps.size} · ${comboRuntime.nextExercise?.name ?: activeExercise.name}"
                                } else {
                                    "Now: Step ${comboRuntime.activeStepIndex + 1}/${comboSteps.size} · ${activeExercise.name}"
                                },
                                style = MaterialTheme.typography.labelMedium,
                                color = theme.mutedText,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        if (!isFullscreen) {
                            CardHeaderPillButton(
                                icon = Icons.Default.Fullscreen,
                                label = "Fullscreen",
                                onClick = onToggleFullscreen,
                                testTag = "breathing_fullscreen_combo-breathing"
                            )
                        }
                    }

                    HorizontalDivider(color = ComboWhite12)
                }

            // Visualizer Canvas + Live Prompt
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(
                        horizontal = if (isFullscreen) 12.dp else 8.dp,
                        vertical = if (hideChrome) 16.dp else 8.dp
                    )
            ) {
                BreathingVisualizerCanvas(
                    exercise = activeExercise,
                    cadence = activeCadence,
                    isCompleted = cardState.isCompleted,
                    pausedElapsedMs = if (isRunning && !comboRuntime.isInTransitionGap) -1L else comboRuntime.stepElapsedMs,
                    isRunning = isRunning && !comboRuntime.isInTransitionGap,
                    hideProgress = false,
                    progressive = activeProgressive,
                    theme = theme,
                    elapsedMsProvider = stepElapsedMsProvider,
                    modifier = Modifier.widthIn(max = if (isFullscreen) 680.dp else 520.dp)
                )

                if (!hideChrome) {
                    Spacer(modifier = Modifier.height(4.dp))
                    ComboLivePromptSection(
                        comboSteps = comboSteps,
                        cardState = cardState,
                        customCadence = customCadence,
                        customProgressive = customProgressive,
                        totalMinutes = totalMinutes,
                        isRunning = isRunning,
                        isFullscreen = isFullscreen,
                        accentColor = theme.accentColor,
                        mutedText = theme.mutedText,
                        activeElapsedFlow = activeElapsedFlow
                    )
                }
            }

            if (hideChrome) {
                Spacer(modifier = Modifier.height(if (isFullscreen) 40.dp else 8.dp))
            } else {
                Column(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    // Sequence Steps Builder
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Practice Sequence",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = theme.accentColor
                        )
                        Box {
                            Surface(
                                onClick = { addStepMenuExpanded = true },
                                shape = ComboPillShape,
                                color = ComboWhite10,
                                border = BorderStroke(1.dp, theme.accentColor.copy(alpha = 0.45f)),
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .heightIn(min = 40.dp)
                                    .testTag("combo_add_step_button")
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Add,
                                        contentDescription = "Add practice step",
                                        tint = theme.accentColor,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = "Add Step",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = Color.White
                                    )
                                }
                            }
                            if (addStepMenuExpanded) {
                                DropdownMenu(
                                    expanded = true,
                                    onDismissRequest = { addStepMenuExpanded = false }
                                ) {
                                    ComboAvailableExercises.forEach { ex ->
                                        DropdownMenuItem(
                                            text = { Text("${ex.name} (2m)") },
                                            onClick = {
                                                addStepMenuExpanded = false
                                                onAddStep(ex.id, 2)
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    }

                    Column(
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        comboSteps.forEachIndexed { index, step ->
                            val isActiveStep = index == comboRuntime.activeStepIndex && !cardState.isCompleted
                            val stepEx = ComboAvailableExercises.firstOrNull { it.id == step.exerciseId }
                                ?: ComboAvailableExercises.first()
                            var stepMenuExpanded by remember(step.stepId) { mutableStateOf(false) }

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(
                                        if (isActiveStep) theme.accentColor.copy(alpha = 0.16f) else ComboWhite06,
                                        ComboStepRowShape
                                    )
                                    .border(
                                        width = if (isActiveStep) 1.2.dp else 1.dp,
                                        color = if (isActiveStep) theme.accentColor.copy(alpha = 0.7f) else ComboWhite10,
                                        shape = ComboStepRowShape
                                    )
                                    .padding(horizontal = 10.dp, vertical = 6.dp)
                                    .testTag("combo_step_row_$index")
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .size(24.dp)
                                        .background(if (isActiveStep) theme.accentColor else ComboWhite14, CircleShape)
                                ) {
                                    Text(
                                        text = "${index + 1}",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isActiveStep) Color(0xFF14111A) else Color.White
                                    )
                                }

                                Box(modifier = Modifier.weight(1f)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(min = 40.dp)
                                            .clip(ComboStepFieldShape)
                                            .clickable { stepMenuExpanded = true }
                                            .padding(horizontal = 4.dp, vertical = 4.dp)
                                    ) {
                                        Text(
                                            text = stepEx.name,
                                            style = MaterialTheme.typography.bodySmall,
                                            fontWeight = if (isActiveStep) FontWeight.Bold else FontWeight.Medium,
                                            color = Color.White,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Icon(
                                            imageVector = Icons.Default.ArrowDropDown,
                                            contentDescription = "Select step technique",
                                            tint = theme.accentColor,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                    if (stepMenuExpanded) {
                                        DropdownMenu(
                                            expanded = true,
                                            onDismissRequest = { stepMenuExpanded = false }
                                        ) {
                                            ComboAvailableExercises.forEach { option ->
                                                DropdownMenuItem(
                                                    text = { Text(option.name) },
                                                    onClick = {
                                                        stepMenuExpanded = false
                                                        onUpdateStepExercise(step.stepId, option.id)
                                                    }
                                                )
                                            }
                                        }
                                    }
                                }

                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.background(ComboWhite09, ComboStepFieldShape)
                                ) {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .size(34.dp)
                                            .clickable { onUpdateStepMinutes(step.stepId, step.minutes - 1) }
                                            .testTag("combo_step_dec_$index")
                                    ) {
                                        Text("-", color = Color.White, fontWeight = FontWeight.Bold)
                                    }
                                    Text(
                                        text = "${step.minutes}m",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White,
                                        modifier = Modifier.padding(horizontal = 4.dp)
                                    )
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .size(34.dp)
                                            .clickable { onUpdateStepMinutes(step.stepId, step.minutes + 1) }
                                            .testTag("combo_step_inc_$index")
                                    ) {
                                        Text("+", color = Color.White, fontWeight = FontWeight.Bold)
                                    }
                                }

                                if (index > 0) {
                                    IconButton(
                                        onClick = { onMoveStep(index, index - 1) },
                                        modifier = Modifier.size(34.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.ArrowUpward,
                                            contentDescription = "Move step up",
                                            tint = ComboWhite80,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                                if (index < comboSteps.lastIndex) {
                                    IconButton(
                                        onClick = { onMoveStep(index, index + 1) },
                                        modifier = Modifier.size(34.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.ArrowDownward,
                                            contentDescription = "Move step down",
                                            tint = ComboWhite80,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                                if (comboSteps.size > 1) {
                                    IconButton(
                                        onClick = { onRemoveStep(step.stepId) },
                                        modifier = Modifier
                                            .size(34.dp)
                                            .testTag("combo_step_remove_$index")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Close,
                                            contentDescription = "Remove step",
                                            tint = ComboWhite72,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Overall Combo Progress Bar (isolated 1Hz leaf)
                    ComboTotalProgressBar(
                        comboSteps = comboSteps,
                        totalMinutes = totalMinutes,
                        fallbackElapsedMs = cardState.elapsedMs,
                        mutedText = theme.mutedText,
                        progressBrush = progressBrush,
                        activeElapsedFlow = activeElapsedFlow
                    )

                    // Primary Action Row
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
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
                            shape = ComboBtnShape,
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("play_toggle_combo-breathing")
                        ) {
                            Icon(
                                imageVector = playIcon,
                                contentDescription = playLabel,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = playLabel,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        if (comboSteps.size > 1) {
                            val canSkip = comboRuntime.activeStepIndex < comboSteps.lastIndex && !cardState.isCompleted
                            OutlinedButton(
                                onClick = onSkipStep,
                                enabled = canSkip,
                                shape = ComboBtnShape,
                                colors = ButtonDefaults.outlinedButtonColors(
                                    containerColor = ComboWhite08,
                                    contentColor = Color.White,
                                    disabledContainerColor = ComboWhite04,
                                    disabledContentColor = ComboWhite40
                                ),
                                border = if (canSkip) ComboEnabledBorder else ComboDisabledBorder,
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 12.dp),
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("skip_combo_step")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.SkipNext,
                                    contentDescription = "Skip to next step",
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = "Skip",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }

                        val canReset = cardState.elapsedMs > 0L || isRunning || cardState.isCompleted
                        OutlinedButton(
                            onClick = onReset,
                            enabled = canReset,
                            shape = ComboBtnShape,
                            colors = ButtonDefaults.outlinedButtonColors(
                                containerColor = ComboWhite08,
                                contentColor = Color.White,
                                disabledContainerColor = ComboWhite04,
                                disabledContentColor = ComboWhite40
                            ),
                            border = if (canReset) ComboEnabledBorder else ComboDisabledBorder,
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 12.dp),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("reset_combo-breathing")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Refresh,
                                contentDescription = "Reset combo session",
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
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
            comboContent()
        }
    } else {
        Surface(
            shape = cardShape,
            color = Color.Transparent,
            shadowElevation = 0.dp,
            border = BorderStroke(
                width = if (isRunning) 1.5.dp else 1.dp,
                color = if (isRunning) theme.borderActive else theme.borderIdle
            ),
            modifier = modifier
        ) {
            comboContent()
        }
    }
}

@Composable
private fun ComboLivePromptSection(
    comboSteps: List<ComboBreathingStep>,
    cardState: CardSessionState,
    customCadence: BreathCadence,
    customProgressive: ProgressiveLoadConfig,
    totalMinutes: Int,
    isRunning: Boolean,
    isFullscreen: Boolean,
    accentColor: Color,
    mutedText: Color,
    activeElapsedFlow: StateFlow<Long>?
) {
    val liveElapsedMs = activeElapsedFlow?.collectAsStateWithLifecycle()?.value ?: cardState.elapsedMs
    val comboRuntime = remember(comboSteps, liveElapsedMs) {
        BreathMath.resolveComboState(comboSteps, liveElapsedMs)
    }
    val activeExercise = comboRuntime.activeExercise
    val activeCadence = if (activeExercise.isCustom) customCadence else activeExercise.defaultCadence
    val activeProgressive = if (activeExercise.isCustom) customProgressive else ProgressiveLoadConfig()
    val snapshot = remember(comboRuntime, activeCadence, activeProgressive, cardState.isCompleted) {
        BreathMath.computeSnapshot(
            cardState = CardSessionState(
                minutes = comboRuntime.activeStep.minutes,
                cadence = activeCadence,
                progressive = activeProgressive,
                elapsedMs = comboRuntime.stepElapsedMs,
                isCompleted = cardState.isCompleted
            ),
            isStaircaseSips = activeExercise.isStaircaseSips,
            isDoubleBreath = activeExercise.isDoubleBreath
        )
    }

    val isIdleStart = !isRunning && !cardState.isCompleted && !comboRuntime.isInTransitionGap && snapshot.phaseProgress == 0f && liveElapsedMs == 0L
    val gapSec = max(1, ceil(comboRuntime.gapRemainingMs / 1000.0).toInt())
    val promptHeadline = when {
        cardState.isCompleted -> "Combo complete"
        comboRuntime.isInTransitionGap -> "Next exercise"
        activeExercise.isDoubleBreath && isIdleStart -> "Breathe in... top up... sigh"
        activeExercise.isDoubleBreath && snapshot.cueKey == "double_in" -> "Breathe in"
        activeExercise.isDoubleBreath && snapshot.cueKey == "double_topup" -> "Top up"
        activeExercise.isDoubleBreath && snapshot.cueKey == "double_sigh" -> "Sigh it out"
        activeExercise.isStaircaseSips && isIdleStart -> "Sip, sip, sip..."
        activeExercise.isStaircaseSips && snapshot.sipStep != null -> "sip"
        activeExercise.isStaircaseSips -> "release"
        isIdleStart -> "Ready for sequence"
        else -> snapshot.phase.promptTitle
    }
    val countdownLabel = when {
        cardState.isCompleted -> "Done"
        comboRuntime.isInTransitionGap -> "${gapSec}s"
        isIdleStart -> "${ceil(snapshot.phaseRemainingSec.toDouble()).toInt()}s"
        else -> "${max(1, ceil(snapshot.phaseRemainingSec.toDouble()).toInt())}s"
    }
    val promptCue = when {
        cardState.isCompleted -> "You completed all ${comboSteps.size} steps (${totalMinutes} min)"
        comboRuntime.isInTransitionGap -> "Rest & prepare for ${comboRuntime.nextExercise?.name ?: activeExercise.name}"
        activeExercise.isDoubleBreath && isIdleStart -> "A full breath through the nose, one more short sniff, then long sigh out"
        activeExercise.isDoubleBreath && snapshot.cueKey == "double_in" -> "a full breath through the nose"
        activeExercise.isDoubleBreath && snapshot.cueKey == "double_topup" -> "one more short sniff"
        activeExercise.isDoubleBreath && snapshot.cueKey == "double_sigh" -> "slow and long through the mouth"
        activeExercise.isStaircaseSips && isIdleStart -> "Three little sips in, one long breath out"
        activeExercise.isStaircaseSips && snapshot.sipStep != null -> "three little sips in · sip ${snapshot.sipStep} of 3"
        activeExercise.isStaircaseSips -> "one long breath out · slide out"
        isIdleStart -> "Step 1 of ${comboSteps.size}: ${activeExercise.name}"
        else -> snapshot.phase.cue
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
            text = if (comboRuntime.isInTransitionGap) {
                "10s REST GAP · UP NEXT STEP ${comboRuntime.activeStepIndex + 2}/${comboSteps.size}"
            } else {
                "STEP LEFT ${BreathMath.formatClock(comboRuntime.stepRemainingMs / 1000f)} · LOOP ${snapshot.cycleCount}"
            },
            style = MaterialTheme.typography.labelSmall,
            letterSpacing = 1.2.sp,
            color = mutedText.copy(alpha = 0.78f),
            maxLines = 1
        )
    }
}

@Composable
private fun ComboGapFocusBadge(
    comboSteps: List<ComboBreathingStep>,
    fallbackElapsedMs: Long,
    accentColor: Color,
    activeElapsedFlow: StateFlow<Long>?
) {
    val liveElapsedMs = activeElapsedFlow?.collectAsStateWithLifecycle()?.value ?: fallbackElapsedMs
    val runtime = remember(comboSteps, liveElapsedMs) {
        BreathMath.resolveComboState(comboSteps, liveElapsedMs)
    }
    if (!runtime.isInTransitionGap) return
    val gapSec = max(1, ceil(runtime.gapRemainingMs / 1000.0).toInt())
    Text(
        text = "Next: ${runtime.nextExercise?.name ?: runtime.activeExercise.name} in ${gapSec}s",
        style = MaterialTheme.typography.labelLarge,
        fontWeight = FontWeight.SemiBold,
        color = accentColor,
        textAlign = TextAlign.Center
    )
}

@Composable
private fun ComboTotalProgressBar(
    comboSteps: List<ComboBreathingStep>,
    totalMinutes: Int,
    fallbackElapsedMs: Long,
    mutedText: Color,
    progressBrush: Brush,
    activeElapsedFlow: StateFlow<Long>?
) {
    val liveElapsedMs = activeElapsedFlow?.collectAsStateWithLifecycle()?.value ?: fallbackElapsedMs
    val totalSec = BreathMath.totalComboDurationMs(comboSteps) / 1000f
    val elapsedSec = liveElapsedMs / 1000f
    val remainingSec = max(0f, totalSec - elapsedSec)
    val progressFrac = if (totalSec > 0f) (elapsedSec / totalSec).coerceIn(0f, 1f) else 0f

    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = "Total Time Left: ${BreathMath.formatClock(remainingSec)}",
                style = MaterialTheme.typography.labelMedium,
                color = mutedText
            )
            Text(
                text = "Combo Total: ${totalMinutes} min",
                style = MaterialTheme.typography.labelMedium,
                color = Color.White
            )
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .background(ComboWhite10, ComboPillShape)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(progressFrac)
                    .height(6.dp)
                    .background(progressBrush, ComboPillShape)
            )
        }
    }
}
