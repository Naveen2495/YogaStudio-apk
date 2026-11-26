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
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.sp
import com.samyukthayoga.studio.ui.theme.OutfitFontFamily
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min

private const val VB_W = 560f
private const val VB_H = 366f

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

@Composable
fun BreathingVisualizerCanvas(
    exercise: BreathingExerciseSpec,
    cardState: CardSessionState,
    snapshot: BreathSnapshot,
    isRunning: Boolean,
    hideProgress: Boolean,
    modifier: Modifier = Modifier
) {
    val textMeasurer = rememberTextMeasurer()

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

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .aspectRatio(VB_W / VB_H)
    ) {
        val sx = size.width / VB_W
        val sy = size.height / VB_H
        val theme = exercise.theme
        val elapsedSec = cardState.elapsedMs / 1000.0

        val windowSec = max(12.0, min(24.0, snapshot.cycleSec * 1.18))
        val halfWin = windowSec / 2.0
        val samples = 72
        val waveBot = 142f
        val waveAmp = 116f
        val cx = 280f

        // 1. Translucent wave band + baseline hairlines
        drawRoundRect(
            color = theme.waveBandFill,
            topLeft = Offset(4f * sx, 8f * sy),
            size = Size(552f * sx, 146f * sy),
            cornerRadius = CornerRadius(14f * sx, 14f * sy)
        )
        drawLine(
            color = Color.White.copy(alpha = 0.06f),
            start = Offset(20f * sx, 26f * sy),
            end = Offset(540f * sx, 26f * sy),
            strokeWidth = 1.2f * sy,
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(3f * sx, 6f * sx))
        )
        drawLine(
            color = Color.White.copy(alpha = 0.08f),
            start = Offset(20f * sx, 142f * sy),
            end = Offset(540f * sx, 142f * sy),
            strokeWidth = 1.2f * sy
        )

        // 2. Past & Future Wave Paths
        val pastPath = Path()
        val futurePath = Path()
        for (i in 0..samples) {
            val r = i.toFloat() / samples
            val xP = (r * cx) * sx
            val tP = elapsedSec - halfWin + r * halfWin
            val yP = (waveBot - BreathMath.getWaveLevelAtTime(tP, cardState.cadence) * waveAmp) * sy
            if (i == 0) pastPath.moveTo(xP, yP) else pastPath.lineTo(xP, yP)

            val xF = (cx + r * cx) * sx
            val tF = elapsedSec + r * halfWin
            val yF = (waveBot - BreathMath.getWaveLevelAtTime(tF, cardState.cadence) * waveAmp) * sy
            if (i == 0) futurePath.moveTo(xF, yF) else futurePath.lineTo(xF, yF)
        }

        drawPath(
            path = futurePath,
            color = theme.waveFutureStroke,
            style = Stroke(width = 2.0f * sx, cap = StrokeCap.Round)
        )

        val pastBrush = Brush.horizontalGradient(
            0.0f to theme.wavePastStart.copy(alpha = 0.25f),
            0.45f to theme.wavePastMid.copy(alpha = 0.78f),
            1.0f to theme.wavePastEnd,
            startX = 0f,
            endX = cx * sx
        )
        drawPath(
            path = pastPath,
            brush = pastBrush,
            alpha = 0.28f,
            style = Stroke(width = 8f * sx, cap = StrokeCap.Round)
        )
        drawPath(
            path = pastPath,
            brush = pastBrush,
            style = Stroke(width = 3.5f * sx, cap = StrokeCap.Round)
        )

        // 3. Wave Phase Crest/Trough Labels (hidden in Focus Mode)
        if (!hideProgress) {
            val startC = floor((elapsedSec - halfWin) / snapshot.cycleSec).toInt() - 1
            val endC = ceil((elapsedSec + halfWin) / snapshot.cycleSec).toInt() + 1
            for (c in startC..endC) {
                var cur = 0.0
                for (item in snapshot.phases) {
                    val dur = item.durationSec.toDouble()
                    val tMid = c * snapshot.cycleSec + cur + dur * 0.5
                    val xMidVb = cx + ((tMid - elapsedSec) / halfWin).toFloat() * cx
                    if (xMidVb in 24f..536f) {
                        val yWaveVb = waveBot - BreathMath.getWaveLevelAtTime(tMid, cardState.cadence) * waveAmp
                        val yLabelVb = if (item.phase == BreathPhase.HOLD_IN) yWaveVb + 19f else yWaveVb - 14f
                        val edgeFade = min(1f, min(xMidVb - 18f, 542f - xMidVb) / 42f)
                        val isPast = tMid <= elapsedSec
                        val opacity = max(0.18f, edgeFade * if (isPast) 0.94f else 0.64f)
                        val labelColor = (if (isPast) theme.wavePastEnd else theme.mutedText).copy(alpha = opacity)
                        val text = "${item.phase.waveTag} ${item.durationSec}"
                        val measured = textMeasurer.measure(
                            text = text,
                            style = TextStyle(
                                fontFamily = OutfitFontFamily,
                                fontSize = 11.5.sp,
                                fontWeight = if (isPast) FontWeight.SemiBold else FontWeight.Medium
                            )
                        )
                        val topLeft = Offset(
                            x = xMidVb * sx - measured.size.width / 2f,
                            y = yLabelVb * sy - measured.size.height / 2f
                        )
                        drawText(
                            textLayoutResult = measured,
                            color = theme.strokeBg.copy(alpha = 0.85f),
                            topLeft = topLeft + Offset(1f, 1f)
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

        // 4. Center Breathing Orb & Dashed Breath Channel
        val levelNow = if (cardState.isCompleted) {
            0.14f
        } else {
            BreathMath.getWaveLevelAtTime(elapsedSec, cardState.cadence)
        }
        val orbYVb = waveBot - levelNow * waveAmp
        val orbCenter = Offset(cx * sx, orbYVb * sy)

        drawLine(
            color = theme.wavePastEnd.copy(alpha = 0.28f),
            start = Offset(cx * sx, (orbYVb + 7f) * sy),
            end = Offset(cx * sx, 164f * sy),
            strokeWidth = 1.5f * sx,
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(2f * sy, 4f * sy))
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
            style = Stroke(width = 1.3f * sx)
        )

        // 5. Anatomical Lungs & Trachea
        // Transform matches SVG: translate(280 164) scale(0.72) translate(-280 -124)
        withTransform({
            scale(sx, sy, pivot = Offset.Zero)
            translate(280f, 164f)
            scale(0.72f, 0.72f, pivot = Offset.Zero)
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
                brush = Brush.verticalGradient(
                    colors = listOf(
                        theme.wavePastEnd.copy(alpha = 0.9f),
                        theme.lungMid.copy(alpha = 0.25f)
                    ),
                    startY = 124f,
                    endY = 213f
                ),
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
            bronchiPaths.forEach { bPath ->
                drawPath(
                    path = bPath,
                    color = Color.White.copy(alpha = 0.52f),
                    style = Stroke(
                        width = 1.8f,
                        cap = StrokeCap.Round,
                        join = StrokeJoin.Round
                    )
                )
            }

            // Tracheal cartilage rings
            listOf(132f, 140f, 148f, 156f, 164f, 172f).forEach { ry ->
                drawLine(
                    color = Color.White.copy(alpha = 0.68f),
                    start = Offset(272f, ry),
                    end = Offset(288f, ry),
                    strokeWidth = 1.6f,
                    cap = StrokeCap.Round
                )
            }

            // Outer soft glow & crisp anatomical outline
            val glowStroke = Stroke(width = 5.4f, cap = StrokeCap.Round, join = StrokeJoin.Round)
            val outlineStroke = Stroke(width = 2.7f, cap = StrokeCap.Round, join = StrokeJoin.Round)
            listOf(tracheaPath, leftLungPath, rightLungPath).forEach { p ->
                drawPath(path = p, color = theme.lungOutline.copy(alpha = 0.22f), style = glowStroke)
                drawPath(path = p, color = theme.lungOutline, style = outlineStroke)
            }
        }
    }
}
