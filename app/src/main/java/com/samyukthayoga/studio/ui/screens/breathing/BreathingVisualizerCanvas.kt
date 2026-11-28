package com.samyukthayoga.studio.ui.screens.breathing

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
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
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.sp
import com.samyukthayoga.studio.ui.theme.OutfitFontFamily
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min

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

private class VisualizerDrawCache {
    var lastW = -1f
    var lastH = -1f
    var lastPastStart = Color.Unspecified
    var lastPastMid = Color.Unspecified
    var lastPastEnd = Color.Unspecified

    var topDash: PathEffect? = null
    var channelDash: PathEffect? = null
    var pastBrush: Brush? = null
    var futureStroke: Stroke? = null
    var pastGlowStroke: Stroke? = null
    var pastMainStroke: Stroke? = null
    var orbRingStroke: Stroke? = null

    fun ensureFor(
        width: Float,
        height: Float,
        sx: Float,
        sy: Float,
        waveLeft: Float,
        cx: Float,
        pastStart: Color,
        pastMid: Color,
        pastEnd: Color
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
        }
        if (sizeChanged || pastStart != lastPastStart || pastMid != lastPastMid || pastEnd != lastPastEnd) {
            lastPastStart = pastStart
            lastPastMid = pastMid
            lastPastEnd = pastEnd
            pastBrush = Brush.horizontalGradient(
                0.0f to pastStart.copy(alpha = 0.25f),
                0.45f to pastMid.copy(alpha = 0.78f),
                1.0f to pastEnd,
                startX = waveLeft * sx,
                endX = cx * sx
            )
        }
    }
}

@Composable
fun BreathingVisualizerCanvas(
    exercise: BreathingExerciseSpec,
    cardState: CardSessionState,
    snapshot: BreathSnapshot,
    isRunning: Boolean,
    hideProgress: Boolean,
    modifier: Modifier = Modifier,
    theme: BreathingThemeTokens = exercise.theme,
    elapsedMsProvider: (() -> Long)? = null
) {
    val textMeasurer = rememberTextMeasurer()
    val textLayoutCache = remember(textMeasurer) { HashMap<String, TextLayoutResult>() }
    val pastLabelStyle = remember {
        TextStyle(
            fontFamily = OutfitFontFamily,
            fontSize = 11.5.sp,
            fontWeight = FontWeight.SemiBold
        )
    }
    val futureLabelStyle = remember {
        TextStyle(
            fontFamily = OutfitFontFamily,
            fontSize = 11.5.sp,
            fontWeight = FontWeight.Medium
        )
    }

    val leftLungPath = remember { PathParser().parsePathString(LEFT_LUNG_SVG).toPath() }
    val rightLungPath = remember { PathParser().parsePathString(RIGHT_LUNG_SVG).toPath() }
    val tracheaPath = remember { PathParser().parsePathString(TRACHEA_SVG).toPath() }
    val bronchiPaths = remember {
        BRONCHI_PATHS_SVG.map { PathParser().parsePathString(it).toPath() }
    }
    val combinedLungClip = remember(leftLungPath, rightLungPath) {
        Path().apply {
            addPath(leftLungPath)
            addPath(rightLungPath)
        }
    }
    val lungPathsList = remember(tracheaPath, leftLungPath, rightLungPath) {
        listOf(tracheaPath, leftLungPath, rightLungPath)
    }

    val pastPath = remember { Path() }
    val futurePath = remember { Path() }
    val drawCache = remember { VisualizerDrawCache() }

    val bronchiStroke = remember {
        Stroke(width = 1.8f, cap = StrokeCap.Round, join = StrokeJoin.Round)
    }
    val glowStroke = remember {
        Stroke(width = 5.4f, cap = StrokeCap.Round, join = StrokeJoin.Round)
    }
    val outlineStroke = remember {
        Stroke(width = 2.7f, cap = StrokeCap.Round, join = StrokeJoin.Round)
    }
    val trachealRingsY = remember { floatArrayOf(132f, 140f, 148f, 156f, 164f, 172f) }
    val doubleLabels = remember { listOf(1.50 to "in", 3.60 to "top up") }
    val sipOffsets = remember { doubleArrayOf(0.68, 1.68, 2.75) }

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

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .aspectRatio(VB_W / VB_H)
            .graphicsLayer {}
    ) {
        val sx = size.width / VB_W
        val sy = size.height / VB_H
        val currentElapsedMs = if (isRunning && elapsedMsProvider != null) {
            elapsedMsProvider()
        } else {
            cardState.elapsedMs
        }
        val elapsedSec = currentElapsedMs / 1000.0

        val windowSec = max(12.0, min(24.0, snapshot.cycleSec * 1.18))
        val halfWin = windowSec / 2.0
        val samples = if (exercise.isStaircaseSips || exercise.isDoubleBreath) 108 else 72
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
            pastStart = theme.wavePastStart,
            pastMid = theme.wavePastMid,
            pastEnd = theme.wavePastEnd
        )

        fun measureCached(text: String, isPast: Boolean): TextLayoutResult {
            val cacheKey = if (isPast) "p:$text" else "f:$text"
            return textLayoutCache.getOrPut(cacheKey) {
                textMeasurer.measure(
                    text = text,
                    style = if (isPast) pastLabelStyle else futureLabelStyle
                )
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
            color = Color.White.copy(alpha = 0.06f),
            start = Offset(waveLeft * sx, waveTop * sy),
            end = Offset(waveRight * sx, waveTop * sy),
            strokeWidth = 1.2f * sy,
            pathEffect = drawCache.topDash
        )
        drawLine(
            color = Color.White.copy(alpha = 0.08f),
            start = Offset(waveLeft * sx, waveBot * sy),
            end = Offset(waveRight * sx, waveBot * sy),
            strokeWidth = 1.2f * sy
        )

        // 2. Past & Future Wave Paths (reusing pre-allocated Paths)
        pastPath.reset()
        futurePath.reset()
        for (i in 0..samples) {
            val r = i.toFloat() / samples
            val xP = (waveLeft + r * halfSpan) * sx
            val tP = elapsedSec - halfWin + r * halfWin
            val yP = (waveBot - BreathMath.getWaveLevelAtTime(tP, cardState.cadence, isStaircaseSips = exercise.isStaircaseSips, isDoubleBreath = exercise.isDoubleBreath) * waveAmp) * sy
            if (i == 0) pastPath.moveTo(xP, yP) else pastPath.lineTo(xP, yP)

            val xF = (cx + r * halfSpan) * sx
            val tF = elapsedSec + r * halfWin
            val yF = (waveBot - BreathMath.getWaveLevelAtTime(tF, cardState.cadence, isStaircaseSips = exercise.isStaircaseSips, isDoubleBreath = exercise.isDoubleBreath) * waveAmp) * sy
            if (i == 0) futurePath.moveTo(xF, yF) else futurePath.lineTo(xF, yF)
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
            val startC = floor((elapsedSec - halfWin) / snapshot.cycleSec).toInt() - 1
            val endC = ceil((elapsedSec + halfWin) / snapshot.cycleSec).toInt() + 1
            if (exercise.isDoubleBreath) {
                val slideAngleDeg = (atan2(
                    (waveAmp * sy).toDouble(),
                    ((5.3 / halfWin) * halfSpan * sx).toDouble()
                ) * (180.0 / PI)).toFloat()

                for (c in startC..endC) {
                    val cycleStart = c * 9.5
                    for (idx in doubleLabels.indices) {
                        val (offset, text) = doubleLabels[idx]
                        val tMid = cycleStart + offset
                        val xMidVb = cx + ((tMid - elapsedSec) / halfWin).toFloat() * halfSpan
                        if (xMidVb in 40f..520f) {
                            val yWaveVb = waveBot - BreathMath.getWaveLevelAtTime(
                                tMid,
                                cardState.cadence,
                                isDoubleBreath = true
                            ) * waveAmp
                            val yLabelVb = yWaveVb - 13f
                            val edgeFade = min(1f, min(xMidVb - 32f, 528f - xMidVb) / 42f)
                            val isPast = tMid <= elapsedSec
                            val opacity = max(0.22f, edgeFade * if (isPast) 0.96f else 0.70f)
                            val labelColor = (if (isPast) theme.wavePastEnd else theme.mutedText).copy(alpha = opacity)
                            val measured = measureCached(text, isPast)
                            val topLeft = Offset(
                                x = xMidVb * sx - measured.size.width / 2f,
                                y = yLabelVb * sy - measured.size.height / 2f
                            )
                            drawText(
                                textLayoutResult = measured,
                                color = theme.strokeBg.copy(alpha = 0.85f),
                                topLeft = Offset(topLeft.x + 1f, topLeft.y + 1f)
                            )
                            drawText(
                                textLayoutResult = measured,
                                color = labelColor,
                                topLeft = topLeft
                            )
                        }
                    }

                    val tSigh = cycleStart + 6.85
                    val xSighVb = cx + ((tSigh - elapsedSec) / halfWin).toFloat() * halfSpan
                    if (xSighVb in 44f..516f) {
                        val yWaveVb = waveBot - BreathMath.getWaveLevelAtTime(
                            tSigh,
                            cardState.cadence,
                            isDoubleBreath = true
                        ) * waveAmp
                        val yLabelVb = yWaveVb - 13f
                        val edgeFade = min(1f, min(xSighVb - 32f, 528f - xSighVb) / 42f)
                        val isPast = tSigh <= elapsedSec
                        val opacity = max(0.22f, edgeFade * if (isPast) 0.96f else 0.70f)
                        val labelColor = (if (isPast) theme.wavePastEnd else theme.mutedText).copy(alpha = opacity)
                        val measured = measureCached("sigh out", isPast)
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
                                color = theme.strokeBg.copy(alpha = 0.85f),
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
            } else if (exercise.isStaircaseSips) {
                val slideAngleDeg = (atan2(
                    (waveAmp * sy).toDouble(),
                    ((5.85 / halfWin) * halfSpan * sx).toDouble()
                ) * (180.0 / PI)).toFloat()

                for (c in startC..endC) {
                    val cycleStart = c * 9.0
                    for (idx in sipOffsets.indices) {
                        val offset = sipOffsets[idx]
                        val tMid = cycleStart + offset
                        val xMidVb = cx + ((tMid - elapsedSec) / halfWin).toFloat() * halfSpan
                        if (xMidVb in 40f..520f) {
                            val yWaveVb = waveBot - BreathMath.getWaveLevelAtTime(
                                tMid,
                                cardState.cadence,
                                isStaircaseSips = true
                            ) * waveAmp
                            val yLabelVb = if (idx == 2) max(21f, yWaveVb - 11f) else yWaveVb - 13f
                            val edgeFade = min(1f, min(xMidVb - 32f, 528f - xMidVb) / 42f)
                            val isPast = tMid <= elapsedSec
                            val opacity = max(0.22f, edgeFade * if (isPast) 0.96f else 0.70f)
                            val labelColor = (if (isPast) theme.wavePastEnd else theme.mutedText).copy(alpha = opacity)
                            val measured = measureCached("sip", isPast)
                            val topLeft = Offset(
                                x = xMidVb * sx - measured.size.width / 2f,
                                y = yLabelVb * sy - measured.size.height / 2f
                            )
                            drawText(
                                textLayoutResult = measured,
                                color = theme.strokeBg.copy(alpha = 0.85f),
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
                            cardState.cadence,
                            isStaircaseSips = true
                        ) * waveAmp
                        val yLabelVb = yWaveVb - 13f
                        val edgeFade = min(1f, min(xSlideVb - 32f, 528f - xSlideVb) / 42f)
                        val isPast = tSlide <= elapsedSec
                        val opacity = max(0.22f, edgeFade * if (isPast) 0.96f else 0.70f)
                        val labelColor = (if (isPast) theme.wavePastEnd else theme.mutedText).copy(alpha = opacity)
                        val measured = measureCached("slide out", isPast)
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
                                color = theme.strokeBg.copy(alpha = 0.85f),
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
                for (c in startC..endC) {
                    var cur = 0.0
                    for (item in snapshot.phases) {
                        val dur = item.durationSec.toDouble()
                        val tMid = c * snapshot.cycleSec + cur + dur * 0.5
                        val xMidVb = cx + ((tMid - elapsedSec) / halfWin).toFloat() * halfSpan
                        if (xMidVb in 40f..520f) {
                            val yWaveVb = waveBot - BreathMath.getWaveLevelAtTime(tMid, cardState.cadence) * waveAmp
                            val yLabelVb = if (item.phase == BreathPhase.HOLD_IN) yWaveVb + 19f else yWaveVb - 14f
                            val edgeFade = min(1f, min(xMidVb - 32f, 528f - xMidVb) / 42f)
                            val isPast = tMid <= elapsedSec
                            val opacity = max(0.18f, edgeFade * if (isPast) 0.94f else 0.64f)
                            val labelColor = (if (isPast) theme.wavePastEnd else theme.mutedText).copy(alpha = opacity)
                            val text = "${item.phase.waveTag} ${item.durationSec}"
                            val measured = measureCached(text, isPast)
                            val topLeft = Offset(
                                x = xMidVb * sx - measured.size.width / 2f,
                                y = yLabelVb * sy - measured.size.height / 2f
                            )
                            drawText(
                                textLayoutResult = measured,
                                color = theme.strokeBg.copy(alpha = 0.85f),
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
        val levelNow = if (cardState.isCompleted) {
            0.14f
        } else {
            BreathMath.getWaveLevelAtTime(
                elapsedSec,
                cardState.cadence,
                isStaircaseSips = exercise.isStaircaseSips,
                isDoubleBreath = exercise.isDoubleBreath
            )
        }
        val orbYVb = waveBot - levelNow * waveAmp
        val orbCenter = Offset(cx * sx, orbYVb * sy)

        drawLine(
            color = theme.wavePastEnd.copy(alpha = 0.28f),
            start = Offset(cx * sx, (orbYVb + 7f) * sy),
            end = Offset(cx * sx, lungTopY * sy),
            strokeWidth = 1.5f * sx,
            pathEffect = drawCache.channelDash
        )
        drawCircle(
            brush = Brush.radialGradient(
                0.0f to Color.White.copy(alpha = 0.95f),
                0.38f to theme.orbHalo.copy(alpha = 0.48f),
                1.0f to theme.orbHalo.copy(alpha = 0f),
                center = orbCenter,
                radius = 24f * sx
            ),
            radius = 24f * sx,
            center = orbCenter
        )
        drawCircle(
            color = theme.orbMid.copy(alpha = 0.64f),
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

        // 5. Anatomical Lungs & Trachea (enlarged with generous margins)
        // Transform: translate(280 lungTopY) scale(1.12) translate(-280 -124)
        withTransform({
            scale(sx, sy, pivot = Offset.Zero)
            translate(280f, lungTopY)
            scale(1.12f, 1.12f, pivot = Offset.Zero)
            translate(-280f, -124f)
        }) {
            val tracheaOpacity = if (isRunning && !cardState.isCompleted) {
                when (snapshot.phase) {
                    BreathPhase.INHALE -> 0.34f
                    BreathPhase.HOLD_IN -> 0.24f
                    else -> 0.16f
                }
            } else {
                0.08f
            }

            drawPath(
                path = tracheaPath,
                brush = tracheaBrush,
                alpha = tracheaOpacity
            )

            // Dark lung cavities
            val cavityColor = Color(0x8F0A0810)
            drawPath(path = leftLungPath, color = cavityColor)
            drawPath(path = rightLungPath, color = cavityColor)

            // Rising breath fill clipped inside both lungs
            val fillFrac = if (cardState.isCompleted) 0.22f else 0.045f + levelNow * 0.955f
            val fillTopY = 382f - fillFrac * 208f
            val fillH = max(8f, 382f - fillTopY + 12f)

            clipPath(combinedLungClip) {
                drawRect(
                    brush = Brush.verticalGradient(
                        0.0f to theme.lungTop.copy(alpha = 0.95f),
                        0.48f to theme.lungMid.copy(alpha = 0.92f),
                        1.0f to theme.lungBottom.copy(alpha = 0.95f),
                        startY = fillTopY,
                        endY = 394f
                    ),
                    topLeft = Offset(120f, fillTopY),
                    size = Size(320f, fillH)
                )
                drawRect(
                    color = Color.White.copy(alpha = 0.24f),
                    topLeft = Offset(120f, fillTopY),
                    size = Size(320f, 8f)
                )
                drawLine(
                    color = theme.lungOutline.copy(alpha = 0.92f),
                    start = Offset(120f, fillTopY),
                    end = Offset(440f, fillTopY),
                    strokeWidth = 2f
                )
            }

            // Inner bronchial tree branches
            for (i in bronchiPaths.indices) {
                drawPath(
                    path = bronchiPaths[i],
                    color = Color.White.copy(alpha = 0.52f),
                    style = bronchiStroke
                )
            }

            // Tracheal cartilage rings
            for (i in trachealRingsY.indices) {
                val ry = trachealRingsY[i]
                drawLine(
                    color = Color.White.copy(alpha = 0.68f),
                    start = Offset(272f, ry),
                    end = Offset(288f, ry),
                    strokeWidth = 1.6f,
                    cap = StrokeCap.Round
                )
            }

            // Outer soft glow & crisp anatomical outline
            val glowColor = theme.lungOutline.copy(alpha = 0.22f)
            for (i in lungPathsList.indices) {
                val p = lungPathsList[i]
                drawPath(path = p, color = glowColor, style = glowStroke)
                drawPath(path = p, color = theme.lungOutline, style = outlineStroke)
            }
        }
    }
}
