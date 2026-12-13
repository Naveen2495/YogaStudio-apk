package com.samyukthayoga.studio.ui.screens.breathing

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.sp
import com.samyukthayoga.studio.ui.theme.OutfitFontFamily
import kotlinx.coroutines.isActive
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

private const val VB_W = 560f
private const val VB_H = 500f

private const val LEFT_LUNG_SVG =
    "M 266 204 C 265 177, 234 171, 207 183 C 172 201, 140 257, 136 326 C 133 362, 147 380, 176 382 C 213 384, 246 378, 263 372 C 271 368, 271 348, 267 312 C 264 277, 268 237, 266 204 Z"
private const val RIGHT_LUNG_SVG =
    "M 294 204 C 295 177, 326 171, 353 183 C 388 201, 420 257, 424 326 C 427 362, 413 380, 384 382 C 347 384, 314 378, 297 372 C 289 368, 289 348, 293 312 C 296 277, 292 237, 294 204 Z"
private const val TRACHEA_SVG =
    "M 270 124 L 270 176 Q 270 186 256 196 L 245 204 L 252 213 L 269 200 Q 280 191 291 200 L 308 213 L 315 204 L 304 196 Q 290 186 290 176 L 290 124 Z"

private val BRONCHI_PATHS_SVG = listOf(
    "M 248 208 Q 230 220 212 246",
    "M 234 218 Q 214 216 196 226",
    "M 230 226 Q 232 250 224 272",
    "M 312 208 Q 330 220 348 246",
    "M 326 218 Q 346 216 364 226",
    "M 330 226 Q 328 250 336 272"
)

/**
 * Process-wide parsed vector paths so scrolling LazyColumn cards into view
 * never re-parses SVG paths on the UI thread.
 */
private object LungVectorAssets {
    val leftLungPath: Path by lazy { PathParser().parsePathString(LEFT_LUNG_SVG).toPath() }
    val rightLungPath: Path by lazy { PathParser().parsePathString(RIGHT_LUNG_SVG).toPath() }
    val tracheaPath: Path by lazy { PathParser().parsePathString(TRACHEA_SVG).toPath() }
    val bronchiPaths: List<Path> by lazy {
        BRONCHI_PATHS_SVG.map { PathParser().parsePathString(it).toPath() }
    }
    val combinedLungClip: Path by lazy {
        Path().apply {
            addPath(leftLungPath)
            addPath(rightLungPath)
        }
    }
    val lungPathsList: List<Path> by lazy {
        listOf(tracheaPath, leftLungPath, rightLungPath)
    }

    val bronchiStroke = Stroke(width = 1.8f, cap = StrokeCap.Round, join = StrokeJoin.Round)
    val glowStroke = Stroke(width = 5.4f, cap = StrokeCap.Round, join = StrokeJoin.Round)
    val outlineStroke = Stroke(width = 2.7f, cap = StrokeCap.Round, join = StrokeJoin.Round)
    val trachealRingsY = floatArrayOf(132f, 140f, 148f, 156f, 164f, 172f)
    val cavityColor = Color(0x8F0A0810)
    val topHairlineColor = Color.White.copy(alpha = 0.06f)
    val bottomHairlineColor = Color.White.copy(alpha = 0.08f)
    val lungHighlightColor = Color.White.copy(alpha = 0.24f)
    val bronchiColor = Color.White.copy(alpha = 0.52f)
    val trachealRingColor = Color.White.copy(alpha = 0.68f)
    val doubleLabels = listOf(1.45 to "in", 3.60 to "top up")
    val sipOffsets = doubleArrayOf(0.68, 1.68, 2.75)

    // Double Breathing dedicated anatomical lung palette & strokes (matching TH spec)
    val dbBaseColor = Color(0xFF08141C)
    val dbOrbGlow = Color(0xFFFFD369)
    val dbHaloCenter = Color(0x6BFFD369) // rgba(255,211,105,0.42)
    val dbHaloMid = Color(0x1A38BDF8)    // rgba(56,189,248,0.10)
    val dbLung1 = Color(0xFFE0F2FE)
    val dbLung2 = Color(0xFF7DD3FC)
    val dbLung3 = Color(0xFF0369A1)
    val dbBorderIdle = Color(0x52E0F2FE) // rgba(224,242,254,0.32)
    val dbBorderAct = Color(0xC7FFD369)  // rgba(255,211,105,0.78)
    val dbTracheaStrokeColor = Color(0x59FFFFFF) // rgba(255,255,255,0.35)
    val dbRingStrokeColor = Color(0x4DFFFFFF)    // rgba(255,255,255,0.30)
    val dbTracheaStroke = Stroke(width = 1.6f, join = StrokeJoin.Round)
    val dbBronchiStroke = Stroke(width = 3.4f, cap = StrokeCap.Round, join = StrokeJoin.Round)
    val dbOutlineStroke = Stroke(width = 3.2f, join = StrokeJoin.Round)
    val dbTracheaBrush: Brush by lazy {
        Brush.verticalGradient(
            0.0f to Color(0xAAE0F2FE),
            1.0f to Color(0x887DD3FC),
            startY = 124f,
            endY = 214f
        )
    }
    val dbLungFillBrush: Brush by lazy {
        Brush.verticalGradient(
            0.0f to dbLung1,
            0.5f to dbLung2,
            1.0f to dbLung3,
            startY = 176f,
            endY = 386f
        )
    }
    val dbLeftHighlightBrush: Brush by lazy {
        Brush.radialGradient(
            0.0f to Color(0x33FFFFFF), // rgba(255,255,255,0.20)
            1.0f to Color.Transparent,
            center = Offset(200f, 250f),
            radius = 120f
        )
    }
    val dbRightHighlightBrush: Brush by lazy {
        Brush.radialGradient(
            0.0f to Color(0x33FFFFFF),
            1.0f to Color.Transparent,
            center = Offset(360f, 250f),
            radius = 120f
        )
    }
    val dbHaloBaseBrush: Brush by lazy {
        Brush.radialGradient(
            0.0f to dbHaloCenter,
            0.6f to dbHaloMid,
            1.0f to Color.Transparent,
            center = Offset.Zero,
            radius = 150f
        )
    }
    val labelStyle = TextStyle(
        fontFamily = OutfitFontFamily,
        fontSize = 11.5.sp,
        fontWeight = FontWeight.SemiBold
    )
}

/**
 * Shared text-layout cache persisting across LazyColumn recycle passes so
 * cards entering the viewport don't re-shape Skia wave labels on the UI thread.
 */
private object VisualizerTextCache {
    private var cachedDensity = -1f
    private var cachedFontScale = -1f
    private val map = HashMap<String, TextLayoutResult>(32)

    fun mapFor(density: Float, fontScale: Float): HashMap<String, TextLayoutResult> {
        if (density != cachedDensity || fontScale != cachedFontScale) {
            cachedDensity = density
            cachedFontScale = fontScale
            map.clear()
        }
        return map
    }
}

private class VisualizerDrawCache {
    var lastW = -1f
    var lastH = -1f
    var lastPastStart = Color.Unspecified
    var lastPastMid = Color.Unspecified
    var lastPastEnd = Color.Unspecified
    var lastOrbHalo = Color.Unspecified
    var lastLungTop = Color.Unspecified
    var lastLungMid = Color.Unspecified
    var lastLungBottom = Color.Unspecified
    var lastHaloOrb = Color.Unspecified
    var lastHaloMid = Color.Unspecified

    var topDash: PathEffect? = null
    var channelDash: PathEffect? = null
    var pastBrush: Brush? = null
    var orbHaloBrush: Brush? = null
    var lungFillBrush: Brush? = null
    var lungTracheaBrush: Brush? = null
    var lungHaloBrush: Brush? = null
    var futureStroke: Stroke? = null
    var pastGlowStroke: Stroke? = null
    var pastMainStroke: Stroke? = null
    var orbRingStroke: Stroke? = null
    var orbHaloRadiusPx = 0f

    var lastWaveElapsedMs = Long.MIN_VALUE
    var lastWaveW = -1f
    var lastWaveH = -1f
    var lastWaveCadence: BreathCadence? = null
    var lastWaveProgressive: ProgressiveLoadConfig? = null
    var lastWaveIsSips = false
    var lastWaveIsDouble = false
    var lastWaveSamples = -1

    private var idleLayerValid = false
    private var idleW = -1f
    private var idleH = -1f
    private var idleElapsedMs = Long.MIN_VALUE
    private var idleCompleted = false
    private var idleHideProgress = false
    private var idleCadence: BreathCadence? = null
    private var idleProgressive: ProgressiveLoadConfig? = null
    private var idleTheme: BreathingThemeTokens? = null
    private var idleIsSips = false
    private var idleIsDouble = false

    fun invalidateIdleLayer() {
        idleLayerValid = false
    }

    fun needsIdleLayerRecord(
        w: Float,
        h: Float,
        elapsedMs: Long,
        isCompleted: Boolean,
        hideProgress: Boolean,
        cadence: BreathCadence,
        progressive: ProgressiveLoadConfig,
        theme: BreathingThemeTokens,
        isSips: Boolean,
        isDouble: Boolean
    ): Boolean {
        val dirty = !idleLayerValid ||
            w != idleW ||
            h != idleH ||
            elapsedMs != idleElapsedMs ||
            isCompleted != idleCompleted ||
            hideProgress != idleHideProgress ||
            cadence != idleCadence ||
            progressive != idleProgressive ||
            theme != idleTheme ||
            isSips != idleIsSips ||
            isDouble != idleIsDouble
        if (dirty) {
            idleLayerValid = true
            idleW = w
            idleH = h
            idleElapsedMs = elapsedMs
            idleCompleted = isCompleted
            idleHideProgress = hideProgress
            idleCadence = cadence
            idleProgressive = progressive
            idleTheme = theme
            idleIsSips = isSips
            idleIsDouble = isDouble
        }
        return dirty
    }

    fun ensureFor(
        width: Float,
        height: Float,
        sx: Float,
        sy: Float,
        waveLeft: Float,
        cx: Float,
        theme: BreathingThemeTokens
    ) {
        val sizeChanged = width != lastW || height != lastH
        if (sizeChanged) {
            lastW = width
            lastH = height
            topDash = PathEffect.dashPathEffect(floatArrayOf(3f * sx, 6f * sx))
            channelDash = PathEffect.dashPathEffect(floatArrayOf(2f * sy, 4f * sy))
            futureStroke = Stroke(width = 2.0f * sx, cap = StrokeCap.Round)
            pastGlowStroke = Stroke(width = 8f * sx, cap = StrokeCap.Round)
            pastMainStroke = Stroke(width = 3.5f * sx, cap = StrokeCap.Round)
            orbRingStroke = Stroke(width = 1.3f * sx)
            orbHaloRadiusPx = (24f * sx).coerceAtLeast(1f)
        }
        if (sizeChanged || theme.wavePastStart != lastPastStart || theme.wavePastMid != lastPastMid || theme.wavePastEnd != lastPastEnd) {
            lastPastStart = theme.wavePastStart
            lastPastMid = theme.wavePastMid
            lastPastEnd = theme.wavePastEnd
            pastBrush = Brush.horizontalGradient(
                0.0f to theme.wavePastStart.copy(alpha = 0.25f),
                0.45f to theme.wavePastMid.copy(alpha = 0.78f),
                1.0f to theme.wavePastEnd,
                startX = waveLeft * sx,
                endX = cx * sx
            )
        }
        if (sizeChanged || theme.orbHalo != lastOrbHalo) {
            lastOrbHalo = theme.orbHalo
            orbHaloBrush = Brush.radialGradient(
                0.0f to Color.White.copy(alpha = 0.95f),
                0.38f to theme.orbHalo.copy(alpha = 0.48f),
                1.0f to theme.orbHalo.copy(alpha = 0f),
                center = Offset.Zero,
                radius = orbHaloRadiusPx
            )
        }
        if (theme.lungTop != lastLungTop || theme.lungMid != lastLungMid || theme.lungBottom != lastLungBottom) {
            lastLungTop = theme.lungTop
            lastLungMid = theme.lungMid
            lastLungBottom = theme.lungBottom
            lungFillBrush = Brush.verticalGradient(
                0.0f to theme.lungTop,
                0.5f to theme.lungMid,
                1.0f to theme.lungBottom,
                startY = 176f,
                endY = 386f
            )
            lungTracheaBrush = Brush.verticalGradient(
                0.0f to theme.lungTop.copy(alpha = 0xAA / 255f),
                1.0f to theme.lungMid.copy(alpha = 0x88 / 255f),
                startY = 124f,
                endY = 214f
            )
        }
        if (theme.orbHalo != lastHaloOrb || theme.wavePastMid != lastHaloMid) {
            lastHaloOrb = theme.orbHalo
            lastHaloMid = theme.wavePastMid
            lungHaloBrush = Brush.radialGradient(
                0.0f to theme.orbHalo.copy(alpha = 0.42f),
                0.6f to theme.wavePastMid.copy(alpha = 0.10f),
                1.0f to Color.Transparent,
                center = Offset.Zero,
                radius = 150f
            )
        }
    }
}

@Composable
fun BreathingVisualizerCanvas(
    exercise: BreathingExerciseSpec,
    cadence: BreathCadence,
    isCompleted: Boolean,
    pausedElapsedMs: Long,
    isRunning: Boolean,
    hideProgress: Boolean,
    modifier: Modifier = Modifier,
    progressive: ProgressiveLoadConfig = ProgressiveLoadConfig(),
    theme: BreathingThemeTokens = exercise.theme,
    elapsedMsProvider: (() -> Long)? = null
) {
    // Hardware-VSync-locked frame clock read strictly inside Canvas draw phase
    var vsyncFrameNanos by remember { mutableLongStateOf(0L) }
    LaunchedEffect(isRunning) {
        if (isRunning) {
            while (isActive) {
                withFrameNanos { frameNanos ->
                    vsyncFrameNanos = frameNanos
                }
            }
        }
    }

    val textMeasurer = rememberTextMeasurer()
    val density = LocalDensity.current
    val textLayoutCache = remember(density.density, density.fontScale) {
        VisualizerTextCache.mapFor(density.density, density.fontScale)
    }
    val labelStyle = LungVectorAssets.labelStyle

    val phases = remember(cadence, exercise.isDoubleBreath, exercise.isStaircaseSips) {
        when {
            exercise.isDoubleBreath -> listOf(
                PhaseSegment(BreathPhase.INHALE, 3),
                PhaseSegment(BreathPhase.HOLD_IN, 1),
                PhaseSegment(BreathPhase.EXHALE, 5)
            )
            exercise.isStaircaseSips -> BreathMath.getActivePhases(cadence)
            else -> BreathMath.getActivePhases(cadence)
        }
    }
    val cycleSec = remember(phases, exercise.isDoubleBreath, exercise.isStaircaseSips) {
        when {
            exercise.isDoubleBreath -> 9.5f
            exercise.isStaircaseSips -> 9.0f
            else -> max(2f, phases.sumOf { it.durationSec }.toFloat())
        }
    }

    val pastPath = remember { Path() }
    val futurePath = remember { Path() }
    val doubleRipplePath = remember { Path() }
    val drawCache = remember { VisualizerDrawCache() }
    val idleLayer = rememberGraphicsLayer()

    val tracheaBrush = remember(theme.wavePastEnd, theme.lungMid) {
        Brush.verticalGradient(
            colors = listOf(
                theme.wavePastEnd.copy(alpha = 0.9f),
                theme.lungMid.copy(alpha = 0.25f)
            ),
            startY = 124f,
            endY = 213f
        )
    }
    val channelLineColor = remember(theme.wavePastEnd) { theme.wavePastEnd.copy(alpha = 0.28f) }
    val orbMidColor = remember(theme.orbMid) { theme.orbMid.copy(alpha = 0.64f) }
    val lungOutlineFillTop = remember(theme.lungOutline) { theme.lungOutline.copy(alpha = 0.92f) }
    val lungGlowColor = remember(theme.lungOutline) { theme.lungOutline.copy(alpha = 0.22f) }
    val shadowLabelColor = remember(theme.strokeBg) { theme.strokeBg.copy(alpha = 0.85f) }

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .aspectRatio(VB_W / VB_H)
            .graphicsLayer {}
    ) {
        if (size.width <= 0f || size.height <= 0f) return@Canvas
        // Subscribe this Canvas draw pass to display VSync frames when running
        if (isRunning) {
            @Suppress("UNUSED_VARIABLE")
            val frameTick = vsyncFrameNanos
        }
        val currentElapsedMs = if (isRunning && elapsedMsProvider != null) {
            elapsedMsProvider()
        } else {
            pausedElapsedMs.coerceAtLeast(0L)
        }

        val drawVisualizerScene: DrawScope.() -> Unit = {
        val sx = size.width / VB_W
        val sy = size.height / VB_H
        val elapsedSec = currentElapsedMs / 1000.0

        val baseCycleSec = cycleSec.toDouble()
        val windowSec = max(12.0, min(28.0, baseCycleSec * (if (progressive.enabled) 1.35 else 1.18)))
        val halfWin = windowSec / 2.0
        val samples = if (exercise.isStaircaseSips || exercise.isDoubleBreath || progressive.enabled) 84 else 56
        val waveLeft = 32f
        val waveRight = 528f
        val cx = 280f
        val halfSpan = cx - waveLeft
        val waveTop = 32f
        val waveBot = 142f
        val waveAmp = waveBot - waveTop
        val lungTopY = 188f

        drawCache.ensureFor(
            width = size.width,
            height = size.height,
            sx = sx,
            sy = sy,
            waveLeft = waveLeft,
            cx = cx,
            theme = theme
        )

        fun measureCached(text: String): TextLayoutResult {
            return textLayoutCache.getOrPut(text) {
                textMeasurer.measure(text = text, style = labelStyle)
            }
        }

        // 1. Translucent wave band + baseline hairlines with clean padding & margin
        drawRoundRect(
            color = theme.waveBandFill,
            topLeft = Offset(16f * sx, 12f * sy),
            size = Size(528f * sx, 148f * sy),
            cornerRadius = CornerRadius(16f * sx, 16f * sy)
        )
        drawLine(
            color = LungVectorAssets.topHairlineColor,
            start = Offset(waveLeft * sx, waveTop * sy),
            end = Offset(waveRight * sx, waveTop * sy),
            strokeWidth = 1.2f * sy,
            pathEffect = drawCache.topDash
        )
        drawLine(
            color = LungVectorAssets.bottomHairlineColor,
            start = Offset(waveLeft * sx, waveBot * sy),
            end = Offset(waveRight * sx, waveBot * sy),
            strokeWidth = 1.2f * sy
        )

        // 2. Past & Future Wave Paths (reusing pre-allocated Paths; skip rebuild when inputs unchanged)
        val isSips = exercise.isStaircaseSips
        val isDouble = exercise.isDoubleBreath
        val needsWaveRebuild =
            currentElapsedMs != drawCache.lastWaveElapsedMs ||
                size.width != drawCache.lastWaveW ||
                size.height != drawCache.lastWaveH ||
                cadence != drawCache.lastWaveCadence ||
                progressive != drawCache.lastWaveProgressive ||
                isSips != drawCache.lastWaveIsSips ||
                isDouble != drawCache.lastWaveIsDouble ||
                samples != drawCache.lastWaveSamples

        if (needsWaveRebuild) {
            drawCache.lastWaveElapsedMs = currentElapsedMs
            drawCache.lastWaveW = size.width
            drawCache.lastWaveH = size.height
            drawCache.lastWaveCadence = cadence
            drawCache.lastWaveProgressive = progressive
            drawCache.lastWaveIsSips = isSips
            drawCache.lastWaveIsDouble = isDouble
            drawCache.lastWaveSamples = samples

            pastPath.reset()
            futurePath.reset()
            for (i in 0..samples) {
                val r = i.toFloat() / samples
                val xP = (waveLeft + r * halfSpan) * sx
                val tP = elapsedSec - halfWin + r * halfWin
                val yP = (waveBot - BreathMath.getWaveLevelAtTime(
                    tP,
                    cadence,
                    isStaircaseSips = isSips,
                    isDoubleBreath = isDouble,
                    progressive = progressive
                ) * waveAmp) * sy
                if (i == 0) pastPath.moveTo(xP, yP) else pastPath.lineTo(xP, yP)

                val xF = (cx + r * halfSpan) * sx
                val tF = elapsedSec + r * halfWin
                val yF = (waveBot - BreathMath.getWaveLevelAtTime(
                    tF,
                    cadence,
                    isStaircaseSips = isSips,
                    isDoubleBreath = isDouble,
                    progressive = progressive
                ) * waveAmp) * sy
                if (i == 0) futurePath.moveTo(xF, yF) else futurePath.lineTo(xF, yF)
            }
        }

        drawPath(
            path = futurePath,
            color = theme.waveFutureStroke,
            style = drawCache.futureStroke!!
        )

        val pastBrush = drawCache.pastBrush!!
        drawPath(
            path = pastPath,
            brush = pastBrush,
            alpha = 0.28f,
            style = drawCache.pastGlowStroke!!
        )
        drawPath(
            path = pastPath,
            brush = pastBrush,
            style = drawCache.pastMainStroke!!
        )

        // 3. Wave Phase Crest/Trough Labels (hidden in Focus Mode)
        if (!hideProgress) {
            val startC = floor((elapsedSec - halfWin) / cycleSec).toInt() - 1
            val endC = ceil((elapsedSec + halfWin) / cycleSec).toInt() + 1
            if (isDouble) {
                val slideAngleDeg = (atan2(
                    (waveAmp * sy).toDouble(),
                    ((5.3 / halfWin) * halfSpan * sx).toDouble()
                ) * (180.0 / PI)).toFloat()

                for (c in startC..endC) {
                    val cycleStart = c * 9.5
                    for (idx in LungVectorAssets.doubleLabels.indices) {
                        val (offset, text) = LungVectorAssets.doubleLabels[idx]
                        val tMid = cycleStart + offset
                        val xMidVb = cx + ((tMid - elapsedSec) / halfWin).toFloat() * halfSpan
                        if (xMidVb in 40f..520f) {
                            val yWaveVb = waveBot - BreathMath.getWaveLevelAtTime(
                                tMid,
                                cadence,
                                isDoubleBreath = true
                            ) * waveAmp
                            val yLabelVb = if (idx == 1) max(20f, yWaveVb - 17f) else yWaveVb - 15f
                            val edgeFade = min(1f, min(xMidVb - 32f, 528f - xMidVb) / 42f)
                            val isPast = tMid <= elapsedSec
                            val opacity = max(0.22f, edgeFade * if (isPast) 0.96f else 0.70f)
                            val labelColor = (if (isPast) theme.wavePastEnd else theme.mutedText).copy(alpha = opacity)
                            val measured = measureCached(text)
                            val topLeft = Offset(
                                x = xMidVb * sx - measured.size.width / 2f,
                                y = yLabelVb * sy - measured.size.height / 2f
                            )
                            drawText(
                                textLayoutResult = measured,
                                color = shadowLabelColor,
                                topLeft = Offset(topLeft.x + 1f, topLeft.y + 1f)
                            )
                            drawText(
                                textLayoutResult = measured,
                                color = labelColor,
                                topLeft = topLeft
                            )
                        }
                    }

                    val tSigh = cycleStart + 6.95
                    val xSighVb = cx + ((tSigh - elapsedSec) / halfWin).toFloat() * halfSpan
                    if (xSighVb in 44f..516f) {
                        val yWaveVb = waveBot - BreathMath.getWaveLevelAtTime(
                            tSigh,
                            cadence,
                            isDoubleBreath = true
                        ) * waveAmp
                        val yLabelVb = yWaveVb - 14f
                        val edgeFade = min(1f, min(xSighVb - 32f, 528f - xSighVb) / 42f)
                        val isPast = tSigh <= elapsedSec
                        val opacity = max(0.22f, edgeFade * if (isPast) 0.96f else 0.70f)
                        val labelColor = (if (isPast) theme.wavePastEnd else theme.mutedText).copy(alpha = opacity)
                        val measured = measureCached("sigh out")
                        val pivot = Offset(xSighVb * sx, yLabelVb * sy)
                        val topLeft = Offset(
                            x = pivot.x - measured.size.width / 2f,
                            y = pivot.y - measured.size.height / 2f
                        )
                        withTransform({
                            rotate(degrees = slideAngleDeg, pivot = pivot)
                        }) {
                            drawText(
                                textLayoutResult = measured,
                                color = shadowLabelColor,
                                topLeft = Offset(topLeft.x + 1f, topLeft.y + 1f)
                            )
                            drawText(
                                textLayoutResult = measured,
                                color = labelColor,
                                topLeft = topLeft
                            )
                        }
                    }
                }
            } else if (isSips) {
                val slideAngleDeg = (atan2(
                    (waveAmp * sy).toDouble(),
                    ((5.85 / halfWin) * halfSpan * sx).toDouble()
                ) * (180.0 / PI)).toFloat()

                for (c in startC..endC) {
                    val cycleStart = c * 9.0
                    for (idx in LungVectorAssets.sipOffsets.indices) {
                        val offset = LungVectorAssets.sipOffsets[idx]
                        val tMid = cycleStart + offset
                        val xMidVb = cx + ((tMid - elapsedSec) / halfWin).toFloat() * halfSpan
                        if (xMidVb in 40f..520f) {
                            val yWaveVb = waveBot - BreathMath.getWaveLevelAtTime(
                                tMid,
                                cadence,
                                isStaircaseSips = true
                            ) * waveAmp
                            val yLabelVb = if (idx == 2) max(21f, yWaveVb - 11f) else yWaveVb - 13f
                            val edgeFade = min(1f, min(xMidVb - 32f, 528f - xMidVb) / 42f)
                            val isPast = tMid <= elapsedSec
                            val opacity = max(0.22f, edgeFade * if (isPast) 0.96f else 0.70f)
                            val labelColor = (if (isPast) theme.wavePastEnd else theme.mutedText).copy(alpha = opacity)
                            val measured = measureCached("sip")
                            val topLeft = Offset(
                                x = xMidVb * sx - measured.size.width / 2f,
                                y = yLabelVb * sy - measured.size.height / 2f
                            )
                            drawText(
                                textLayoutResult = measured,
                                color = shadowLabelColor,
                                topLeft = Offset(topLeft.x + 1f, topLeft.y + 1f)
                            )
                            drawText(
                                textLayoutResult = measured,
                                color = labelColor,
                                topLeft = topLeft
                            )
                        }
                    }

                    val tSlide = cycleStart + 5.95
                    val xSlideVb = cx + ((tSlide - elapsedSec) / halfWin).toFloat() * halfSpan
                    if (xSlideVb in 44f..516f) {
                        val yWaveVb = waveBot - BreathMath.getWaveLevelAtTime(
                            tSlide,
                            cadence,
                            isStaircaseSips = true
                        ) * waveAmp
                        val yLabelVb = yWaveVb - 13f
                        val edgeFade = min(1f, min(xSlideVb - 32f, 528f - xSlideVb) / 42f)
                        val isPast = tSlide <= elapsedSec
                        val opacity = max(0.22f, edgeFade * if (isPast) 0.96f else 0.70f)
                        val labelColor = (if (isPast) theme.wavePastEnd else theme.mutedText).copy(alpha = opacity)
                        val measured = measureCached("slide out")
                        val pivot = Offset(xSlideVb * sx, yLabelVb * sy)
                        val topLeft = Offset(
                            x = pivot.x - measured.size.width / 2f,
                            y = pivot.y - measured.size.height / 2f
                        )
                        withTransform({
                            rotate(degrees = slideAngleDeg, pivot = pivot)
                        }) {
                            drawText(
                                textLayoutResult = measured,
                                color = shadowLabelColor,
                                topLeft = Offset(topLeft.x + 1f, topLeft.y + 1f)
                            )
                            drawText(
                                textLayoutResult = measured,
                                color = labelColor,
                                topLeft = topLeft
                            )
                        }
                    }
                }
            } else {
                val visibleCycles = BreathMath.getCyclesIntersectingWindow(
                    startSec = elapsedSec - halfWin,
                    endSec = elapsedSec + halfWin,
                    cadence = cadence,
                    progressive = progressive
                )
                for (cycleWindow in visibleCycles) {
                    var cur = 0.0
                    for (item in cycleWindow.phases) {
                        val dur = item.durationSec
                        val tMid = cycleWindow.startSec + cur + dur * 0.5
                        val xMidVb = cx + ((tMid - elapsedSec) / halfWin).toFloat() * halfSpan
                        if (xMidVb in 40f..520f) {
                            val yWaveVb = waveBot - BreathMath.getWaveLevelAtTime(
                                tMid,
                                cadence,
                                progressive = progressive
                            ) * waveAmp
                            val yLabelVb = if (item.phase == BreathPhase.HOLD_IN) yWaveVb + 19f else yWaveVb - 14f
                            val edgeFade = min(1f, min(xMidVb - 32f, 528f - xMidVb) / 42f)
                            val isPast = tMid <= elapsedSec
                            val opacity = max(0.18f, edgeFade * if (isPast) 0.94f else 0.64f)
                            val labelColor = (if (isPast) theme.wavePastEnd else theme.mutedText).copy(alpha = opacity)
                            val text = "${item.phase.waveTag} ${BreathMath.formatSecondsTag(dur)}"
                            val measured = measureCached(text)
                            val topLeft = Offset(
                                x = xMidVb * sx - measured.size.width / 2f,
                                y = yLabelVb * sy - measured.size.height / 2f
                            )
                            drawText(
                                textLayoutResult = measured,
                                color = shadowLabelColor,
                                topLeft = Offset(topLeft.x + 1f, topLeft.y + 1f)
                            )
                            drawText(
                                textLayoutResult = measured,
                                color = labelColor,
                                topLeft = topLeft
                            )
                        }
                        cur += dur
                    }
                }
            }
        }

        // 4. Center Breathing Orb & Dashed Breath Channel
        val levelNow = if (isCompleted) {
            0.14f
        } else {
            BreathMath.getWaveLevelAtTime(
                elapsedSec,
                cadence,
                isStaircaseSips = isSips,
                isDoubleBreath = isDouble,
                progressive = progressive
            )
        }
        val orbYVb = waveBot - levelNow * waveAmp
        val orbCenter = Offset(cx * sx, orbYVb * sy)

        drawLine(
            color = channelLineColor,
            start = Offset(cx * sx, (orbYVb + 7f) * sy),
            end = Offset(cx * sx, lungTopY * sy),
            strokeWidth = 1.5f * sx,
            pathEffect = drawCache.channelDash
        )
        withTransform({
            translate(left = orbCenter.x, top = orbCenter.y)
        }) {
            drawCircle(
                brush = drawCache.orbHaloBrush!!,
                radius = drawCache.orbHaloRadiusPx,
                center = Offset.Zero
            )
        }
        drawCircle(
            color = orbMidColor,
            radius = 8.5f * sx,
            center = orbCenter
        )
        drawCircle(
            color = Color.White,
            radius = 4.8f * sx,
            center = orbCenter
        )
        drawCircle(
            color = theme.wavePastEnd,
            radius = 4.8f * sx,
            center = orbCenter,
            style = drawCache.orbRingStroke!!
        )

        // 5. Anatomical Lungs & Trachea (unified Double Breathing sculpted lung design tinted per card theme)
        withTransform({
            scale(sx, sy, pivot = Offset.Zero)
            translate(280f, lungTopY)
            scale(1.12f, 1.12f, pivot = Offset.Zero)
            translate(-280f, -124f)
        }) {
            val active = isRunning && !isCompleted
            val lungLevel = if (active) levelNow else if (isCompleted) 0.14f else 0f

            // Halo behind the lungs (r = 150 + level * 70, scaled from unit radius 150)
            val haloScale = (150f + lungLevel * 70f) / 150f
            withTransform({
                translate(280f, 262f)
                scale(haloScale, haloScale, pivot = Offset.Zero)
            }) {
                drawCircle(
                    brush = drawCache.lungHaloBrush!!,
                    radius = 150f,
                    center = Offset.Zero
                )
            }

            val lungScale = 0.95f + 0.07f * lungLevel
            withTransform({
                translate(280f, 290f)
                scale(lungScale, lungScale, pivot = Offset.Zero)
                translate(-280f, -290f)
            }) {
                // Trachea and bronchi
                drawPath(
                    path = LungVectorAssets.tracheaPath,
                    brush = drawCache.lungTracheaBrush!!
                )
                drawPath(
                    path = LungVectorAssets.tracheaPath,
                    color = LungVectorAssets.dbTracheaStrokeColor,
                    style = LungVectorAssets.dbTracheaStroke
                )
                val rings = LungVectorAssets.trachealRingsY
                for (i in rings.indices) {
                    val ry = rings[i]
                    drawLine(
                        color = LungVectorAssets.dbRingStrokeColor,
                        start = Offset(272f, ry),
                        end = Offset(288f, ry),
                        strokeWidth = 1.5f
                    )
                }
                val bronchi = LungVectorAssets.bronchiPaths
                for (i in bronchi.indices) {
                    drawPath(
                        path = bronchi[i],
                        color = theme.lungMid,
                        alpha = 0.9f,
                        style = LungVectorAssets.dbBronchiStroke
                    )
                }

                // Lung bodies: dark base, then rising air fill with gentle ripple & radial highlight
                val shown = 0.05f + 0.95f * lungLevel
                val yTop = 386f - shown * (386f - 178f)
                val amp = (if (active) 4.5f else 1.8f) * (0.4f + lungLevel)
                val phase = if (active) (elapsedSec * 2.4).toFloat() else 0f

                doubleRipplePath.reset()
                doubleRipplePath.moveTo(120f, 420f)
                doubleRipplePath.lineTo(120f, yTop)
                var x = 120
                while (x <= 440) {
                    val xf = x.toFloat()
                    doubleRipplePath.lineTo(xf, yTop + sin(xf * 0.05f + phase) * amp)
                    x += 8
                }
                doubleRipplePath.lineTo(440f, 420f)
                doubleRipplePath.close()

                // Left lung
                drawPath(
                    path = LungVectorAssets.leftLungPath,
                    color = theme.surfaceBottom,
                    alpha = 0.9f
                )
                clipPath(LungVectorAssets.leftLungPath) {
                    drawPath(
                        path = doubleRipplePath,
                        brush = drawCache.lungFillBrush!!,
                        alpha = 0.9f
                    )
                    drawRect(
                        brush = LungVectorAssets.dbLeftHighlightBrush,
                        topLeft = Offset(120f, 170f),
                        size = Size(320f, 220f)
                    )
                }

                // Right lung
                drawPath(
                    path = LungVectorAssets.rightLungPath,
                    color = theme.surfaceBottom,
                    alpha = 0.9f
                )
                clipPath(LungVectorAssets.rightLungPath) {
                    drawPath(
                        path = doubleRipplePath,
                        brush = drawCache.lungFillBrush!!,
                        alpha = 0.9f
                    )
                    drawRect(
                        brush = LungVectorAssets.dbRightHighlightBrush,
                        topLeft = Offset(120f, 170f),
                        size = Size(320f, 220f)
                    )
                }

                // Outlines (glow while running: shadowBlur = 8 + 14 * level)
                if (active) {
                    val glowSpread = 8f + 14f * lungLevel
                    val outerGlow = Stroke(width = 3.2f + glowSpread * 0.65f, join = StrokeJoin.Round)
                    val innerGlow = Stroke(width = 3.2f + glowSpread * 0.28f, join = StrokeJoin.Round)
                    drawPath(
                        path = LungVectorAssets.leftLungPath,
                        color = theme.orbHalo.copy(alpha = 0.14f + 0.08f * lungLevel),
                        style = outerGlow
                    )
                    drawPath(
                        path = LungVectorAssets.rightLungPath,
                        color = theme.orbHalo.copy(alpha = 0.14f + 0.08f * lungLevel),
                        style = outerGlow
                    )
                    drawPath(
                        path = LungVectorAssets.leftLungPath,
                        color = theme.orbHalo.copy(alpha = 0.26f + 0.10f * lungLevel),
                        style = innerGlow
                    )
                    drawPath(
                        path = LungVectorAssets.rightLungPath,
                        color = theme.orbHalo.copy(alpha = 0.26f + 0.10f * lungLevel),
                        style = innerGlow
                    )
                }
                val strokeColor = if (active) {
                    theme.orbHalo.copy(alpha = 0.78f)
                } else {
                    theme.lungTop.copy(alpha = 0.32f)
                }
                drawPath(
                    path = LungVectorAssets.leftLungPath,
                    color = strokeColor,
                    style = LungVectorAssets.dbOutlineStroke
                )
                drawPath(
                    path = LungVectorAssets.rightLungPath,
                    color = strokeColor,
                    style = LungVectorAssets.dbOutlineStroke
                )
            }
        }
        }

        if (isRunning) {
            drawCache.invalidateIdleLayer()
            drawVisualizerScene()
        } else {
            val dirty = drawCache.needsIdleLayerRecord(
                w = size.width,
                h = size.height,
                elapsedMs = currentElapsedMs,
                isCompleted = isCompleted,
                hideProgress = hideProgress,
                cadence = cadence,
                progressive = progressive,
                theme = theme,
                isSips = exercise.isStaircaseSips,
                isDouble = exercise.isDoubleBreath
            )
            if (dirty) {
                idleLayer.record { drawVisualizerScene() }
            }
            drawLayer(idleLayer)
        }
    }
}
