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
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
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
import kotlinx.coroutines.flow.StateFlow
import kotlin.math.roundToInt

private val BreathingScreenCardShape = RoundedCornerShape(24.dp)
private val BreathingHeroBarShape = RoundedCornerShape(20.dp)
private val BreathingHeroTileShape = RoundedCornerShape(14.dp)
private val BreathingHeroDropdownShape = RoundedCornerShape(10.dp)
private val BreathingHeroPillShape = RoundedCornerShape(999.dp)
private val BreathingBorder1dp = androidx.compose.foundation.BorderStroke(1.dp, BookTrialBorder)
private val BreathingPlaceholderCardColor = BookTrialCardSurface.copy(alpha = 0.65f)
private val BreathingHeroBgBrush = Brush.linearGradient(
    colors = listOf(BookTrialHeroGlow, BookTrialCream, BookTrialCreamDeep)
)

@Composable
fun BreathingStudioScreen(
    viewModel: BreathingViewModel,
    modifier: Modifier = Modifier
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val liveElapsedProvider: () -> Long = remember(viewModel) {
        { viewModel.liveElapsedMs() }
    }
    val onToggleVoice = remember(viewModel) { viewModel::toggleVoice }
    val onVoiceVolumeChange: (Float) -> Unit = remember(viewModel) { viewModel::setVoiceVolume }
    val onSelectVoiceTrack: (String) -> Unit = remember(viewModel) { viewModel::selectVoiceTrack }
    val onToggleAmbience = remember(viewModel) { viewModel::toggleAmbience }
    val onAmbienceVolumeChange: (Float) -> Unit = remember(viewModel) { viewModel::setAmbienceVolume }
    val onSelectAmbienceTrack: (String) -> Unit = remember(viewModel) { viewModel::selectAmbienceTrack }
    val onToggleFocus = remember(viewModel) { viewModel::toggleFocusMode }
    val onSelectPreset: (String) -> Unit = remember(viewModel) { viewModel::selectPresetExercise }
    val onAddComboStep: (String, Int) -> Unit = remember(viewModel) { viewModel::addComboStep }
    val onRemoveComboStep: (String) -> Unit = remember(viewModel) { viewModel::removeComboStep }
    val onUpdateComboStepMinutes: (String, Int) -> Unit = remember(viewModel) { viewModel::updateComboStepMinutes }
    val onUpdateComboStepExercise: (String, String) -> Unit = remember(viewModel) { viewModel::updateComboStepExercise }
    val onMoveComboStep: (Int, Int) -> Unit = remember(viewModel) { viewModel::moveComboStep }
    val onSkipComboStep = remember(viewModel) { viewModel::skipToNextComboStep }
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val scrollState = rememberScrollState()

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
    val onCallStudio: () -> Unit = remember(context) {
        {
            runCatching {
                val dialIntent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:+918892213318"))
                context.startActivity(dialIntent)
            }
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
        val selectedPresetExercise = remember(state.selectedPresetId) {
            BreathingCatalog.PRESET_EXERCISES.firstOrNull {
                it.id == state.selectedPresetId
            } ?: BreathingCatalog.PRESET_EXERCISES.first()
        }
        val displayedExercises = remember(selectedPresetExercise) {
            listOf(
                selectedPresetExercise,
                BreathingCatalog.TRIPLE_EXERCISE,
                BreathingCatalog.DOUBLE_EXERCISE,
                BreathingCatalog.CUSTOM_EXERCISE
            )
        }
        val rows = remember(displayedExercises) { displayedExercises.chunked(2) }

        Column(
            verticalArrangement = Arrangement.spacedBy(20.dp),
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(scrollState)
                .padding(bottom = 28.dp)
                .testTag("breathing_studio_list")
        ) {
            // Hero Header + Audio Controls Bar
            BreathingHeroSection(
                focusMode = state.focusMode,
                voiceEnabled = state.voiceEnabled,
                voiceVolume = state.voiceVolume,
                voiceTrackId = state.voiceTrackId,
                ambienceEnabled = state.ambienceEnabled,
                ambienceVolume = state.ambienceVolume,
                ambienceTrackId = state.ambienceTrackId,
                isWideAudioBar = isWideAudioBar,
                onCallStudio = onCallStudio,
                onToggleVoice = onToggleVoice,
                onVoiceVolumeChange = onVoiceVolumeChange,
                onSelectVoiceTrack = onSelectVoiceTrack,
                onToggleAmbience = onToggleAmbience,
                onAmbienceVolumeChange = onAmbienceVolumeChange,
                onSelectAmbienceTrack = onSelectAmbienceTrack,
                onToggleFocus = onToggleFocus
            )

            // Separate Cards: 01 Guided Presets, 02 Triple Breathing, 03 Double Breathing, 04 Custom Breathing
            if (isWideGrid) {
                rows.forEachIndexed { rowIdx, rowExercises ->
                    key("breathing_cards_row_$rowIdx") {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(18.dp),
                            verticalAlignment = Alignment.Top,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp)
                        ) {
                            rowExercises.forEach { ex ->
                                val isPresetCard = !ex.isCustom && !ex.isCombo && ex.patternType == BreathPatternType.STANDARD
                                val cardState = state.cards[ex.id] ?: return@forEach
                                val onPlay = remember(startOrToggleBreathing, ex.id) { { startOrToggleBreathing(ex.id) } }
                                val onReset = remember(viewModel, ex.id) { { viewModel.resetCard(ex.id) } }
                                val onSetMinutes: (Int) -> Unit = remember(viewModel, ex.id) {
                                    { mins -> viewModel.setCardMinutes(ex.id, mins) }
                                }
                                val onUpdateCustomCadence: (CadenceField, Int) -> Unit = remember(viewModel, ex.id) {
                                    { field, secs -> viewModel.updateCustomCadence(ex.id, field, secs) }
                                }
                                val onUpdateProgressiveLoad: (ProgressiveLoadConfig) -> Unit = remember(viewModel, ex.id) {
                                    { prog -> viewModel.updateProgressiveLoad(ex.id, prog) }
                                }
                                val onToggleFullscreen = remember(viewModel, ex.id) {
                                    { viewModel.toggleFullscreen(ex.id) }
                                }
                                val isRunning = state.activeRunningId == ex.id
                                Box(modifier = Modifier.weight(1f)) {
                                    BreathingGridCardSlot(
                                        exercise = ex,
                                        cardState = cardState,
                                        isRunning = isRunning,
                                        isFullscreen = state.fullscreenId == ex.id,
                                        focusMode = state.focusMode,
                                        voiceEnabled = state.voiceEnabled,
                                        voiceVolume = state.voiceVolume,
                                        voiceTrackId = state.voiceTrackId,
                                        ambienceEnabled = state.ambienceEnabled,
                                        ambienceVolume = state.ambienceVolume,
                                        ambienceTrackId = state.ambienceTrackId,
                                        onPlayToggle = onPlay,
                                        onReset = onReset,
                                        onSetMinutes = onSetMinutes,
                                        onUpdateCustomCadence = onUpdateCustomCadence,
                                        onUpdateProgressiveLoad = onUpdateProgressiveLoad,
                                        onToggleFullscreen = onToggleFullscreen,
                                        onToggleFocus = onToggleFocus,
                                        onToggleVoice = onToggleVoice,
                                        onVoiceVolumeChange = onVoiceVolumeChange,
                                        onSelectVoiceTrack = onSelectVoiceTrack,
                                        onToggleAmbience = onToggleAmbience,
                                        onAmbienceVolumeChange = onAmbienceVolumeChange,
                                        onSelectAmbienceTrack = onSelectAmbienceTrack,
                                        elapsedMsProvider = liveElapsedProvider,
                                        activeElapsedFlow = if (isRunning) viewModel.activeDisplayElapsedMs else null,
                                        presetOptions = if (isPresetCard) BreathingCatalog.PRESET_EXERCISES else emptyList(),
                                        onSelectPreset = if (isPresetCard) onSelectPreset else null
                                    )
                                }
                            }
                            if (rowExercises.size == 1) {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }
            } else {
                displayedExercises.forEach { ex ->
                    val cardState = state.cards[ex.id] ?: return@forEach
                    val isPresetCard = !ex.isCustom && !ex.isCombo && ex.patternType == BreathPatternType.STANDARD
                    val itemKey = if (isPresetCard) "card_guided_preset" else "card_${ex.id}"
                    key(itemKey) {
                        val onPlay = remember(startOrToggleBreathing, ex.id) { { startOrToggleBreathing(ex.id) } }
                        val onReset = remember(viewModel, ex.id) { { viewModel.resetCard(ex.id) } }
                        val onSetMinutes: (Int) -> Unit = remember(viewModel, ex.id) {
                            { mins -> viewModel.setCardMinutes(ex.id, mins) }
                        }
                        val onUpdateCustomCadence: (CadenceField, Int) -> Unit = remember(viewModel, ex.id) {
                            { field, secs -> viewModel.updateCustomCadence(ex.id, field, secs) }
                        }
                        val onUpdateProgressiveLoad: (ProgressiveLoadConfig) -> Unit = remember(viewModel, ex.id) {
                            { prog -> viewModel.updateProgressiveLoad(ex.id, prog) }
                        }
                        val onToggleFullscreen = remember(viewModel, ex.id) {
                            { viewModel.toggleFullscreen(ex.id) }
                        }
                        val isRunning = state.activeRunningId == ex.id
                        Box(
                            modifier = Modifier
                                .padding(horizontal = 16.dp)
                                .graphicsLayer {}
                        ) {
                            BreathingGridCardSlot(
                                exercise = ex,
                                cardState = cardState,
                                isRunning = isRunning,
                                isFullscreen = state.fullscreenId == ex.id,
                                focusMode = state.focusMode,
                                voiceEnabled = state.voiceEnabled,
                                voiceVolume = state.voiceVolume,
                                voiceTrackId = state.voiceTrackId,
                                ambienceEnabled = state.ambienceEnabled,
                                ambienceVolume = state.ambienceVolume,
                                ambienceTrackId = state.ambienceTrackId,
                                onPlayToggle = onPlay,
                                onReset = onReset,
                                onSetMinutes = onSetMinutes,
                                onUpdateCustomCadence = onUpdateCustomCadence,
                                onUpdateProgressiveLoad = onUpdateProgressiveLoad,
                                onToggleFullscreen = onToggleFullscreen,
                                onToggleFocus = onToggleFocus,
                                onToggleVoice = onToggleVoice,
                                onVoiceVolumeChange = onVoiceVolumeChange,
                                onSelectVoiceTrack = onSelectVoiceTrack,
                                onToggleAmbience = onToggleAmbience,
                                onAmbienceVolumeChange = onAmbienceVolumeChange,
                                onSelectAmbienceTrack = onSelectAmbienceTrack,
                                elapsedMsProvider = liveElapsedProvider,
                                activeElapsedFlow = if (isRunning) viewModel.activeDisplayElapsedMs else null,
                                presetOptions = if (isPresetCard) BreathingCatalog.PRESET_EXERCISES else emptyList(),
                                onSelectPreset = if (isPresetCard) onSelectPreset else null
                            )
                        }
                    }
                }
            }

            // Combo Breathing Card
            key("card_combo_breathing") {
                val comboCardState = state.cards["combo-breathing"]
                    ?: CardSessionState(minutes = state.totalComboMinutes, cadence = BreathingCatalog.COMBO_EXERCISE.defaultCadence)
                val isComboRunning = state.activeRunningId == "combo-breathing"
                if (state.fullscreenId == "combo-breathing") {
                    Surface(
                        shape = BreathingScreenCardShape,
                        color = BreathingPlaceholderCardColor,
                        border = BreathingBorder1dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp)
                            .height(180.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = "Combo Breathing is playing in fullscreen mode",
                                style = MaterialTheme.typography.bodyMedium,
                                color = BookTrialInkSoft
                            )
                        }
                    }
                } else {
                    val onPlayCombo = remember(startOrToggleBreathing) { { startOrToggleBreathing("combo-breathing") } }
                    val onResetCombo = remember(viewModel) { { viewModel.resetCard("combo-breathing") } }
                    val onFullscreenCombo = remember(viewModel) { { viewModel.toggleFullscreen("combo-breathing") } }
                    Box(
                        modifier = Modifier
                            .padding(horizontal = 16.dp)
                            .graphicsLayer {}
                    ) {
                        ComboBreathingCard(
                            comboSteps = state.comboSteps,
                            cardState = comboCardState,
                            isRunning = isComboRunning,
                            isFullscreen = false,
                            focusMode = state.focusMode,
                            voiceEnabled = state.voiceEnabled,
                            voiceVolume = state.voiceVolume,
                            voiceTrackId = state.voiceTrackId,
                            ambienceEnabled = state.ambienceEnabled,
                            ambienceVolume = state.ambienceVolume,
                            ambienceTrackId = state.ambienceTrackId,
                            onPlayToggle = onPlayCombo,
                            onReset = onResetCombo,
                            onAddStep = onAddComboStep,
                            onRemoveStep = onRemoveComboStep,
                            onUpdateStepMinutes = onUpdateComboStepMinutes,
                            onUpdateStepExercise = onUpdateComboStepExercise,
                            onMoveStep = onMoveComboStep,
                            onSkipStep = onSkipComboStep,
                            onToggleFullscreen = onFullscreenCombo,
                            onToggleFocus = onToggleFocus,
                            onToggleVoice = onToggleVoice,
                            onVoiceVolumeChange = onVoiceVolumeChange,
                            onSelectVoiceTrack = onSelectVoiceTrack,
                            onToggleAmbience = onToggleAmbience,
                            onAmbienceVolumeChange = onAmbienceVolumeChange,
                            onSelectAmbienceTrack = onSelectAmbienceTrack,
                            customCadence = state.cards[BreathingCatalog.CUSTOM_EXERCISE.id]?.cadence
                                ?: BreathingCatalog.CUSTOM_EXERCISE.defaultCadence,
                            customProgressive = state.cards[BreathingCatalog.CUSTOM_EXERCISE.id]?.progressive
                                ?: ProgressiveLoadConfig(),
                            elapsedMsProvider = liveElapsedProvider,
                            activeElapsedFlow = if (isComboRunning) viewModel.activeDisplayElapsedMs else null,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }

            // Practice Calendar Streak + Weekly Practice Analytics (hidden in Focus Mode)
            if (!state.focusMode) {
                Box(
                    modifier = Modifier
                        .padding(horizontal = 16.dp)
                        .graphicsLayer {}
                ) {
                    BreathingPracticeCalendarCard(
                        practiceHistoryMap = state.practiceHistoryMap,
                        totalCompletedSessions = state.totalCompletedSessions,
                        totalCompletedMinutes = state.totalCompletedMinutes,
                        currentStreak = state.currentPracticeStreak,
                        longestStreak = state.longestPracticeStreak
                    )
                }
                Box(
                    modifier = Modifier
                        .padding(horizontal = 16.dp)
                        .graphicsLayer {}
                ) {
                    WeeklyBreathingAnalyticsCard(weeklyHistory = state.weeklyHistory)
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
            val isFsRunning = state.activeRunningId == fsExercise.id
            val isComboFs = fsExercise.id == "combo-breathing"
            val targetTheme = if (isComboFs) {
                BreathMath.resolveComboState(state.comboSteps, fsCardState.elapsedMs).activeExercise.theme
            } else {
                fsExercise.theme
            }
            val theme = if (isComboFs) rememberAnimatedBreathingTheme(targetTheme) else targetTheme
            val fsBackgroundBrush = remember(theme.surfaceTop, theme.surfaceMid, theme.surfaceBottom) {
                Brush.verticalGradient(
                    colors = listOf(theme.surfaceTop, theme.surfaceMid, theme.surfaceBottom)
                )
            }
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxSize()
                    .background(fsBackgroundBrush)
                    .safeDrawingPadding()
            ) {
                val viewportHeight = maxHeight
                val scrollState = rememberScrollState()
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .fillMaxSize()
                        .then(if (state.focusMode) Modifier else Modifier.verticalScroll(scrollState))
                ) {
                    if (isComboFs) {
                        ComboBreathingCard(
                            comboSteps = state.comboSteps,
                            cardState = fsCardState,
                            isRunning = isFsRunning,
                            isFullscreen = true,
                            focusMode = state.focusMode,
                            voiceEnabled = state.voiceEnabled,
                            voiceVolume = state.voiceVolume,
                            voiceTrackId = state.voiceTrackId,
                            ambienceEnabled = state.ambienceEnabled,
                            ambienceVolume = state.ambienceVolume,
                            ambienceTrackId = state.ambienceTrackId,
                            onPlayToggle = { startOrToggleBreathing(fsExercise.id) },
                            onReset = { viewModel.resetCard(fsExercise.id) },
                            onAddStep = onAddComboStep,
                            onRemoveStep = onRemoveComboStep,
                            onUpdateStepMinutes = onUpdateComboStepMinutes,
                            onUpdateStepExercise = onUpdateComboStepExercise,
                            onMoveStep = onMoveComboStep,
                            onSkipStep = onSkipComboStep,
                            onToggleFullscreen = { viewModel.toggleFullscreen(null) },
                            onToggleFocus = onToggleFocus,
                            onToggleVoice = onToggleVoice,
                            onVoiceVolumeChange = onVoiceVolumeChange,
                            onSelectVoiceTrack = onSelectVoiceTrack,
                            onToggleAmbience = onToggleAmbience,
                            onAmbienceVolumeChange = onAmbienceVolumeChange,
                            onSelectAmbienceTrack = onSelectAmbienceTrack,
                            customCadence = state.cards[BreathingCatalog.CUSTOM_EXERCISE.id]?.cadence
                                ?: BreathingCatalog.CUSTOM_EXERCISE.defaultCadence,
                            customProgressive = state.cards[BreathingCatalog.CUSTOM_EXERCISE.id]?.progressive
                                ?: ProgressiveLoadConfig(),
                            elapsedMsProvider = liveElapsedProvider,
                            activeElapsedFlow = if (isFsRunning) viewModel.activeDisplayElapsedMs else null,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = viewportHeight)
                        )
                    } else {
                        val isFsPreset = BreathingCatalog.PRESET_EXERCISES.any { it.id == fsExercise.id }
                        BreathingExerciseCard(
                            exercise = fsExercise,
                            cardState = fsCardState,
                            isRunning = isFsRunning,
                            isFullscreen = true,
                            focusMode = state.focusMode,
                            voiceEnabled = state.voiceEnabled,
                            voiceVolume = state.voiceVolume,
                            voiceTrackId = state.voiceTrackId,
                            ambienceEnabled = state.ambienceEnabled,
                            ambienceVolume = state.ambienceVolume,
                            ambienceTrackId = state.ambienceTrackId,
                            onPlayToggle = { startOrToggleBreathing(fsExercise.id) },
                            onReset = { viewModel.resetCard(fsExercise.id) },
                            onSetMinutes = { mins -> viewModel.setCardMinutes(fsExercise.id, mins) },
                            onUpdateCustomCadence = { field, secs ->
                                viewModel.updateCustomCadence(fsExercise.id, field, secs)
                            },
                            onUpdateProgressiveLoad = { prog ->
                                viewModel.updateProgressiveLoad(fsExercise.id, prog)
                            },
                            onToggleFullscreen = { viewModel.toggleFullscreen(null) },
                            onToggleFocus = onToggleFocus,
                            onToggleVoice = onToggleVoice,
                            onVoiceVolumeChange = onVoiceVolumeChange,
                            onSelectVoiceTrack = onSelectVoiceTrack,
                            onToggleAmbience = onToggleAmbience,
                            onAmbienceVolumeChange = onAmbienceVolumeChange,
                            onSelectAmbienceTrack = onSelectAmbienceTrack,
                            presetOptions = if (isFsPreset) BreathingCatalog.PRESET_EXERCISES else emptyList(),
                            onSelectPreset = if (isFsPreset) onSelectPreset else null,
                            elapsedMsProvider = liveElapsedProvider,
                            activeElapsedFlow = if (isFsRunning) viewModel.activeDisplayElapsedMs else null,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = viewportHeight)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun BreathingGridCardSlot(
    exercise: BreathingExerciseSpec,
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
    onSetMinutes: (Int) -> Unit,
    onUpdateCustomCadence: (CadenceField, Int) -> Unit,
    onUpdateProgressiveLoad: (ProgressiveLoadConfig) -> Unit,
    onToggleFullscreen: () -> Unit,
    onToggleFocus: () -> Unit,
    onToggleVoice: () -> Unit,
    onVoiceVolumeChange: (Float) -> Unit,
    onSelectVoiceTrack: (String) -> Unit,
    onToggleAmbience: () -> Unit,
    onAmbienceVolumeChange: (Float) -> Unit,
    onSelectAmbienceTrack: (String) -> Unit,
    elapsedMsProvider: () -> Long,
    activeElapsedFlow: StateFlow<Long>? = null,
    presetOptions: List<BreathingExerciseSpec> = emptyList(),
    onSelectPreset: ((String) -> Unit)? = null
) {
    if (isFullscreen) {
        Surface(
            shape = BreathingScreenCardShape,
            color = BreathingPlaceholderCardColor,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 380.dp)
                .border(1.dp, BookTrialBorder, BreathingScreenCardShape)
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
            isRunning = isRunning,
            isFullscreen = false,
            focusMode = focusMode,
            voiceEnabled = voiceEnabled,
            voiceVolume = voiceVolume,
            voiceTrackId = voiceTrackId,
            ambienceEnabled = ambienceEnabled,
            ambienceVolume = ambienceVolume,
            ambienceTrackId = ambienceTrackId,
            onPlayToggle = onPlayToggle,
            onReset = onReset,
            onSetMinutes = onSetMinutes,
            onUpdateCustomCadence = onUpdateCustomCadence,
            onUpdateProgressiveLoad = onUpdateProgressiveLoad,
            onToggleFullscreen = onToggleFullscreen,
            onToggleFocus = onToggleFocus,
            onToggleVoice = onToggleVoice,
            onVoiceVolumeChange = onVoiceVolumeChange,
            onSelectVoiceTrack = onSelectVoiceTrack,
            onToggleAmbience = onToggleAmbience,
            onAmbienceVolumeChange = onAmbienceVolumeChange,
            onSelectAmbienceTrack = onSelectAmbienceTrack,
            presetOptions = presetOptions,
            onSelectPreset = onSelectPreset,
            elapsedMsProvider = elapsedMsProvider,
            activeElapsedFlow = activeElapsedFlow,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
private fun BreathingHeroSection(
    focusMode: Boolean,
    voiceEnabled: Boolean,
    voiceVolume: Float,
    voiceTrackId: String,
    ambienceEnabled: Boolean,
    ambienceVolume: Float,
    ambienceTrackId: String,
    isWideAudioBar: Boolean,
    onCallStudio: () -> Unit,
    onToggleVoice: () -> Unit,
    onVoiceVolumeChange: (Float) -> Unit,
    onSelectVoiceTrack: (String) -> Unit,
    onToggleAmbience: () -> Unit,
    onAmbienceVolumeChange: (Float) -> Unit,
    onSelectAmbienceTrack: (String) -> Unit,
    onToggleFocus: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(BreathingHeroBgBrush)
            .graphicsLayer {}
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
                    shape = BreathingHeroPillShape,
                    color = BookTrialCardSurface,
                    border = BreathingBorder1dp,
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
                text = "Breathe with rhythm and calm your mind.",
                fontFamily = CormorantGaramondFontFamily,
                fontWeight = FontWeight.SemiBold,
                fontSize = 32.sp,
                lineHeight = 38.sp,
                letterSpacing = 0.2.sp,
                color = BookTrialInk
            )

            // Audio Controls Bar
            Surface(
                shape = BreathingHeroBarShape,
                color = BookTrialCardSurface,
                shadowElevation = 0.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, BookTrialBorder, BreathingHeroBarShape)
                    .testTag("breathing_audio_controls_card")
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.padding(14.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 2.dp)
                    ) {
                        Text(
                            text = "AUDIO & FOCUS CONTROLS",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.sp,
                            color = BookTrialClayDark
                        )
                        Surface(
                            onClick = onToggleFocus,
                            shape = BreathingHeroPillShape,
                            color = if (focusMode) BookTrialClay else BookTrialCardSurface,
                            border = androidx.compose.foundation.BorderStroke(
                                1.dp,
                                if (focusMode) BookTrialClay else BookTrialBorder
                            ),
                            modifier = Modifier
                                .heightIn(min = 36.dp)
                                .testTag("btn_focus_toggle")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp),
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            ) {
                                Icon(
                                    imageVector = if (focusMode) Icons.Default.Visibility else Icons.Default.VisibilityOff,
                                    contentDescription = "Toggle focus mode",
                                    tint = if (focusMode) Color.White else BookTrialInk,
                                    modifier = Modifier.size(15.dp)
                                )
                                Text(
                                    text = if (focusMode) "Focus Mode: ON" else "Focus Mode: OFF",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (focusMode) Color.White else BookTrialInk
                                )
                            }
                        }
                    }

                    if (isWideAudioBar) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.Top,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            VoiceAudioTile(
                                voiceEnabled = voiceEnabled,
                                voiceVolume = voiceVolume,
                                voiceTrackId = voiceTrackId,
                                onToggleVoice = onToggleVoice,
                                onVoiceVolumeChange = onVoiceVolumeChange,
                                onSelectVoiceTrack = onSelectVoiceTrack,
                                modifier = Modifier.weight(1f)
                            )
                            AmbienceAudioTile(
                                ambienceEnabled = ambienceEnabled,
                                ambienceVolume = ambienceVolume,
                                ambienceTrackId = ambienceTrackId,
                                onToggleAmbience = onToggleAmbience,
                                onAmbienceVolumeChange = onAmbienceVolumeChange,
                                onSelectAmbienceTrack = onSelectAmbienceTrack,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    } else {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            VoiceAudioTile(
                                voiceEnabled = voiceEnabled,
                                voiceVolume = voiceVolume,
                                voiceTrackId = voiceTrackId,
                                onToggleVoice = onToggleVoice,
                                onVoiceVolumeChange = onVoiceVolumeChange,
                                onSelectVoiceTrack = onSelectVoiceTrack,
                                modifier = Modifier.fillMaxWidth()
                            )
                            AmbienceAudioTile(
                                ambienceEnabled = ambienceEnabled,
                                ambienceVolume = ambienceVolume,
                                ambienceTrackId = ambienceTrackId,
                                onToggleAmbience = onToggleAmbience,
                                onAmbienceVolumeChange = onAmbienceVolumeChange,
                                onSelectAmbienceTrack = onSelectAmbienceTrack,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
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
    voiceTrackId: String,
    onToggleVoice: () -> Unit,
    onVoiceVolumeChange: (Float) -> Unit,
    onSelectVoiceTrack: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val selectedTrack = remember(voiceTrackId) {
        BreathingCatalog.BREATHING_VOICE_TRACKS.firstOrNull { it.id == voiceTrackId }
            ?: BreathingCatalog.BREATHING_VOICE_TRACKS.first()
    }

    Column(
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = modifier
            .background(BookTrialSurfaceHover, BreathingHeroTileShape)
            .padding(horizontal = 10.dp, vertical = 8.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Surface(
                onClick = onToggleVoice,
                shape = BreathingHeroPillShape,
                color = if (voiceEnabled) BookTrialClay else BookTrialCardSurface,
                border = if (voiceEnabled) null else BreathingBorder1dp,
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

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 42.dp)
                .clip(BreathingHeroDropdownShape)
                .background(BookTrialCardSurface)
                .border(1.dp, BookTrialBorder, BreathingHeroDropdownShape)
                .clickable { onSelectVoiceTrack(selectedTrack.id) }
                .padding(horizontal = 10.dp, vertical = 8.dp)
                .testTag("select_voice_guidance_track")
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.weight(1f)
            ) {
                Text(
                    text = "Voice:",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = BookTrialClayDark
                )
                Text(
                    text = selectedTrack.name,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = BookTrialInk,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Text(
                text = "Default",
                style = MaterialTheme.typography.labelSmall,
                color = BookTrialInkSoft
            )
        }
    }
}

@Composable
private fun AmbienceAudioTile(
    ambienceEnabled: Boolean,
    ambienceVolume: Float,
    ambienceTrackId: String,
    onToggleAmbience: () -> Unit,
    onAmbienceVolumeChange: (Float) -> Unit,
    onSelectAmbienceTrack: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var menuExpanded by remember { mutableStateOf(false) }
    val selectedIdx = remember(ambienceTrackId) {
        BreathingCatalog.AMBIENCE_TRACKS.indexOfFirst { it.id == ambienceTrackId }.coerceAtLeast(0)
    }
    val selectedTrack = BreathingCatalog.AMBIENCE_TRACKS[selectedIdx]

    Column(
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = modifier
            .background(BookTrialSurfaceHover, BreathingHeroTileShape)
            .padding(horizontal = 10.dp, vertical = 8.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Surface(
                onClick = onToggleAmbience,
                shape = BreathingHeroPillShape,
                color = if (ambienceEnabled) BookTrialInk else BookTrialCardSurface,
                border = if (ambienceEnabled) null else BreathingBorder1dp,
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

        Box(modifier = Modifier.fillMaxWidth()) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 42.dp)
                    .clip(BreathingHeroDropdownShape)
                    .background(BookTrialCardSurface)
                    .border(1.dp, BookTrialBorder, BreathingHeroDropdownShape)
                    .clickable { menuExpanded = true }
                    .padding(horizontal = 10.dp, vertical = 8.dp)
                    .testTag("select_ambience_track")
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        text = "Ambience:",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = BookTrialClayDark
                    )
                    Text(
                        text = "${selectedIdx + 1}. ${selectedTrack.name}",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = BookTrialInk,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Icon(
                    imageVector = Icons.Default.ArrowDropDown,
                    contentDescription = "Pick calming ambience sound",
                    tint = BookTrialInkSoft,
                    modifier = Modifier.size(18.dp)
                )
            }

            if (menuExpanded) {
                DropdownMenu(
                    expanded = true,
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
        }
    }
}
