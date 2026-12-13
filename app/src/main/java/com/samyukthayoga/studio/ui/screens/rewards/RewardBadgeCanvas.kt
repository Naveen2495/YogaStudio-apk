package com.samyukthayoga.studio.ui.screens.rewards

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathOperation
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.samyukthayoga.studio.data.model.RewardMotif
import com.samyukthayoga.studio.data.model.RewardPalette
import kotlin.math.cos
import kotlin.math.sin

private val BadgeShadowOvalColor = Color.Black.copy(alpha = 0.14f)
private val BadgePlaqueShape = RoundedCornerShape(4.dp)

private class RewardBadgeDrawCache {
    val stemPath = Path()
    val plinthPath = Path()
    val outerMoon = Path()
    val cutout = Path()
    val crescent = Path()
    val petalPath = Path()
    val centerPetalPath = Path()
    val leafPath = Path()
    val armsPath = Path()
    val bentLegPath = Path()
    val rayPath = Path()
    val handleLeftPath = Path()
    val handleRightPath = Path()
    val cupPath = Path()
    val crownPath = Path()
    val bodyPath = Path()
    val legsPath = Path()
    val starPath = Path()

    var lastW = -1f
    var lastH = -1f
    var lastUnlocked = false
    var lastPrimary = Color.Unspecified
    var lastSecondary = Color.Unspecified
    var lastHighlight = Color.Unspecified
    var lastGlow = Color.Unspecified
    var lastPlinthDark = Color.Unspecified
    var lastPlinthMid = Color.Unspecified

    var haloStroke: Stroke = Stroke(width = 2f)
    var petalStroke: Stroke = Stroke(width = 1f)
    var leafWreathStroke: Stroke = Stroke(width = 2f, cap = StrokeCap.Round)
    var armsStroke: Stroke = Stroke(width = 2f, cap = StrokeCap.Round, join = StrokeJoin.Round)
    var bentLegStroke: Stroke = Stroke(width = 2f, cap = StrokeCap.Round, join = StrokeJoin.Round)
    var groundingStroke: Stroke = Stroke(width = 1.4f)
    var handleStroke: Stroke = Stroke(width = 2.5f, cap = StrokeCap.Round)
    var cupStroke: Stroke = Stroke(width = 1.5f, join = StrokeJoin.Round)

    var beadColor: Color = Color.Unspecified
    var petalBorderColor: Color = Color.Unspecified
    var shortRayColor: Color = Color.Unspecified
    var yogiHaloColor: Color = Color.Unspecified

    lateinit var haloBrush: Brush
    lateinit var backdropBrush: Brush
    lateinit var stemBrush: Brush
    lateinit var plinthBrush: Brush
    lateinit var crescentBrush: Brush
    lateinit var petalBrush: Brush
    lateinit var centerPetalBrush: Brush
    lateinit var lotusBowlBrush: Brush
    lateinit var sunBrush: Brush
    lateinit var handleBrush: Brush
    lateinit var cupBrush: Brush
    lateinit var lipBrush: Brush

    var lastShimmer = -1f
    var auraBrush: Brush? = null

    fun ensureStatic(
        w: Float,
        h: Float,
        isUnlocked: Boolean,
        primary: Color,
        secondary: Color,
        highlight: Color,
        glow: Color,
        plinthDark: Color,
        plinthMid: Color
    ) {
        if (w == lastW &&
            h == lastH &&
            isUnlocked == lastUnlocked &&
            primary == lastPrimary &&
            secondary == lastSecondary &&
            highlight == lastHighlight &&
            glow == lastGlow &&
            plinthDark == lastPlinthDark &&
            plinthMid == lastPlinthMid
        ) {
            return
        }
        lastW = w
        lastH = h
        lastUnlocked = isUnlocked
        lastPrimary = primary
        lastSecondary = secondary
        lastHighlight = highlight
        lastGlow = glow
        lastPlinthDark = plinthDark
        lastPlinthMid = plinthMid
        lastShimmer = -1f

        val cx = w / 2f
        val sc = Offset(cx, h * 0.41f)
        val haloRadius = w * 0.39f
        val figureR = haloRadius * 0.72f
        val baseY = sc.y + figureR * 0.56f

        haloStroke = Stroke(width = (w * 0.024f).coerceAtLeast(1.5f))
        petalStroke = Stroke(width = (figureR * 0.045f).coerceAtLeast(0.8f))
        leafWreathStroke = Stroke(width = (figureR * 0.085f).coerceAtLeast(1.4f), cap = StrokeCap.Round)
        armsStroke = Stroke(width = (figureR * 0.11f).coerceAtLeast(1.8f), cap = StrokeCap.Round, join = StrokeJoin.Round)
        bentLegStroke = Stroke(width = (figureR * 0.12f).coerceAtLeast(1.8f), cap = StrokeCap.Round, join = StrokeJoin.Round)
        handleStroke = Stroke(width = (figureR * 0.13f).coerceAtLeast(2f), cap = StrokeCap.Round)
        cupStroke = Stroke(width = (figureR * 0.05f).coerceAtLeast(1f), join = StrokeJoin.Round)

        beadColor = primary.copy(alpha = if (isUnlocked) 0.55f else 0.28f)
        petalBorderColor = secondary.copy(alpha = 0.55f)
        shortRayColor = highlight.copy(alpha = 0.9f)
        yogiHaloColor = glow.copy(alpha = 0.85f)

        haloBrush = Brush.linearGradient(
            colors = listOf(highlight, primary, secondary),
            start = Offset(cx - haloRadius, sc.y - haloRadius),
            end = Offset(cx + haloRadius, sc.y + haloRadius)
        )
        backdropBrush = Brush.radialGradient(
            colors = listOf(
                highlight,
                glow.copy(alpha = if (isUnlocked) 0.72f else 0.42f),
                primary.copy(alpha = if (isUnlocked) 0.20f else 0.10f)
            ),
            center = Offset(cx - haloRadius * 0.2f, sc.y - haloRadius * 0.25f),
            radius = (haloRadius * 0.95f).coerceAtLeast(1f)
        )
        stemBrush = Brush.horizontalGradient(
            colors = listOf(secondary, highlight, primary, secondary),
            startX = cx - w * 0.22f,
            endX = cx + w * 0.22f
        )
        plinthBrush = Brush.horizontalGradient(
            colors = listOf(plinthDark, plinthMid, plinthDark),
            startX = cx - w * 0.31f,
            endX = cx + w * 0.31f
        )
        crescentBrush = Brush.linearGradient(
            colors = listOf(highlight, primary, secondary),
            start = Offset(sc.x - figureR, sc.y - figureR),
            end = Offset(sc.x + figureR * 0.4f, sc.y + figureR)
        )
        petalBrush = Brush.verticalGradient(
            colors = listOf(highlight, primary),
            startY = baseY - figureR * 1.18f,
            endY = baseY
        )
        centerPetalBrush = Brush.verticalGradient(
            colors = listOf(primary, secondary),
            startY = baseY - figureR * 1.32f,
            endY = baseY
        )
        lotusBowlBrush = Brush.horizontalGradient(
            colors = listOf(secondary, highlight, primary, secondary),
            startX = sc.x - figureR * 0.64f,
            endX = sc.x + figureR * 0.64f
        )
        sunBrush = Brush.radialGradient(
            colors = listOf(highlight, primary),
            center = Offset(sc.x, sc.y - figureR * 0.05f),
            radius = (figureR * 0.44f).coerceAtLeast(1f)
        )
        handleBrush = Brush.verticalGradient(
            colors = listOf(highlight, primary, secondary),
            startY = sc.y - figureR * 0.36f,
            endY = sc.y + figureR * 0.42f
        )
        cupBrush = Brush.horizontalGradient(
            colors = listOf(secondary, highlight, primary, secondary),
            startX = sc.x - figureR * 0.58f,
            endX = sc.x + figureR * 0.58f
        )
        lipBrush = Brush.horizontalGradient(
            colors = listOf(secondary, highlight, primary),
            startX = sc.x - figureR * 0.64f,
            endX = sc.x + figureR * 0.64f
        )
    }

    fun getAuraBrush(
        cx: Float,
        scY: Float,
        w: Float,
        shimmerAlpha: Float,
        glow: Color,
        primary: Color
    ): Brush {
        if (auraBrush == null || lastShimmer != shimmerAlpha) {
            lastShimmer = shimmerAlpha
            auraBrush = Brush.radialGradient(
                colors = listOf(
                    glow.copy(alpha = 0.90f * shimmerAlpha),
                    primary.copy(alpha = 0.22f * shimmerAlpha),
                    Color.Transparent
                ),
                center = Offset(cx, scY),
                radius = (w * 0.49f).coerceAtLeast(1f)
            )
        }
        return auraBrush!!
    }
}

@Composable
fun RewardBadgeCanvas(
    motif: RewardMotif,
    palette: RewardPalette,
    isUnlocked: Boolean,
    targetLabel: String = "",
    size: Dp = 88.dp,
    animateGlow: Boolean = false,
    modifier: Modifier = Modifier
) {
    val primary = if (isUnlocked) palette.primaryColor else Color(0xFFA9A096)
    val secondary = if (isUnlocked) palette.secondaryColor else Color(0xFF776F66)
    val highlight = if (isUnlocked) Color(0xFFFFF8E6) else Color(0xFFEBE5DC)
    val glow = if (isUnlocked) palette.glowColor else Color(0xFFE5DDD2)
    val plinthDark = if (isUnlocked) Color(0xFF341C13) else Color(0xFF6B645C)
    val plinthMid = if (isUnlocked) Color(0xFF5A3425) else Color(0xFF837B72)

    val pulseState = if (isUnlocked && animateGlow) {
        val transition = rememberInfiniteTransition(label = "trophyGlow")
        transition.animateFloat(
            initialValue = 0.62f,
            targetValue = 1.0f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 2200),
                repeatMode = RepeatMode.Reverse
            ),
            label = "auraPulse"
        )
    } else {
        null
    }
    val staticAlpha = if (isUnlocked) 0.88f else 0.35f

    val cache = remember { RewardBadgeDrawCache() }
    val plaqueBrush = remember(secondary, primary) {
        Brush.horizontalGradient(colors = listOf(secondary, primary, secondary))
    }
    val plaqueBorderColor = remember(highlight) { highlight.copy(alpha = 0.75f) }

    Box(
        contentAlignment = Alignment.BottomCenter,
        modifier = modifier
            .size(size)
            .semantics {
                contentDescription = "${motif.label} yoga trophy"
            }
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {}
        ) {
            val w = this.size.width
            val h = this.size.height
            if (w <= 0f || h <= 0f) return@Canvas

            cache.ensureStatic(
                w = w,
                h = h,
                isUnlocked = isUnlocked,
                primary = primary,
                secondary = secondary,
                highlight = highlight,
                glow = glow,
                plinthDark = plinthDark,
                plinthMid = plinthMid
            )

            val cx = w / 2f
            val sculptureCenter = Offset(cx, h * 0.41f)
            val haloRadius = w * 0.39f

            val shimmerAlpha = pulseState?.value ?: staticAlpha
            if (isUnlocked) {
                drawCircle(
                    brush = cache.getAuraBrush(cx, sculptureCenter.y, w, 1f, glow, primary),
                    radius = w * 0.49f,
                    center = sculptureCenter,
                    alpha = shimmerAlpha
                )
            }

            drawCircle(
                brush = cache.haloBrush,
                radius = haloRadius,
                center = sculptureCenter,
                style = cache.haloStroke
            )

            val beads = 20
            val beadRadius = (w * 0.009f).coerceAtLeast(0.8f)
            val beadRingR = haloRadius * 0.89f
            val beadColor = cache.beadColor
            for (i in 0 until beads) {
                val rad = i * (Math.PI * 2.0 / beads)
                val bx = cx + (beadRingR * cos(rad)).toFloat()
                val by = sculptureCenter.y + (beadRingR * sin(rad)).toFloat()
                drawCircle(
                    color = beadColor,
                    radius = if (i % 5 == 0) beadRadius * 1.45f else beadRadius,
                    center = Offset(bx, by)
                )
            }

            drawCircle(
                brush = cache.backdropBrush,
                radius = haloRadius * 0.84f,
                center = sculptureCenter
            )

            val figureR = haloRadius * 0.72f
            when (motif) {
                RewardMotif.CRESCENT_GLOW -> drawChandraDhyanaSculpture(
                    cache = cache,
                    center = sculptureCenter,
                    r = figureR,
                    primary = primary,
                    secondary = secondary,
                    glow = glow
                )
                RewardMotif.LOTUS_SEAL -> drawPadmaLotusSculpture(
                    cache = cache,
                    center = sculptureCenter,
                    r = figureR,
                    secondary = secondary,
                    glow = glow
                )
                RewardMotif.BOTANICAL_WREATH -> drawVrikshasanaLaurelSculpture(
                    cache = cache,
                    center = sculptureCenter,
                    r = figureR,
                    primary = primary,
                    secondary = secondary,
                    glow = glow
                )
                RewardMotif.SUNBURST_MANDALA -> drawSuryaNamaskarSculpture(
                    cache = cache,
                    center = sculptureCenter,
                    r = figureR,
                    primary = primary,
                    secondary = secondary,
                    highlight = highlight,
                    glow = glow
                )
                RewardMotif.ROYAL_CREST -> drawGuruChaliceSculpture(
                    cache = cache,
                    center = sculptureCenter,
                    r = figureR,
                    primary = primary,
                    secondary = secondary,
                    highlight = highlight,
                    glow = glow
                )
            }

            drawTrophyPedestalAndPlinth(
                cache = cache,
                w = w,
                h = h,
                cx = cx,
                stemTopY = sculptureCenter.y + haloRadius * 0.74f
            )

            if (isUnlocked) {
                drawSparkleStar(
                    starPath = cache.starPath,
                    center = Offset(cx - haloRadius * 0.92f, sculptureCenter.y - haloRadius * 0.52f),
                    radius = w * 0.048f * shimmerAlpha,
                    color = highlight
                )
                drawSparkleStar(
                    starPath = cache.starPath,
                    center = Offset(cx + haloRadius * 0.94f, sculptureCenter.y - haloRadius * 0.44f),
                    radius = w * 0.038f * shimmerAlpha,
                    color = primary
                )
            }
        }

        if (targetLabel.isNotBlank() && size >= 64.dp) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .offset(y = -(size * 0.032f))
                    .background(plaqueBrush, BadgePlaqueShape)
                    .border(0.6.dp, plaqueBorderColor, BadgePlaqueShape)
                    .padding(horizontal = 6.dp, vertical = 1.dp)
            ) {
                Text(
                    text = targetLabel,
                    fontSize = if (size >= 110.dp) 11.sp else 9.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = Color.White,
                    letterSpacing = 0.4.sp
                )
            }
        }
    }
}

private fun DrawScope.drawTrophyPedestalAndPlinth(
    cache: RewardBadgeDrawCache,
    w: Float,
    h: Float,
    cx: Float,
    stemTopY: Float
) {
    val stemBottomY = h * 0.80f
    val stemPath = cache.stemPath
    stemPath.reset()
    stemPath.moveTo(cx - w * 0.085f, stemTopY)
    stemPath.cubicTo(
        cx - w * 0.03f, (stemTopY + stemBottomY) / 2f,
        cx - w * 0.14f, stemBottomY - h * 0.02f,
        cx - w * 0.17f, stemBottomY
    )
    stemPath.lineTo(cx + w * 0.17f, stemBottomY)
    stemPath.cubicTo(
        cx + w * 0.14f, stemBottomY - h * 0.02f,
        cx + w * 0.03f, (stemTopY + stemBottomY) / 2f,
        cx + w * 0.085f, stemTopY
    )
    stemPath.close()
    drawPath(path = stemPath, brush = cache.stemBrush)

    drawRoundRect(
        brush = cache.stemBrush,
        topLeft = Offset(cx - w * 0.22f, stemBottomY - h * 0.022f),
        size = Size(w * 0.44f, h * 0.045f),
        cornerRadius = CornerRadius(w * 0.03f, w * 0.03f)
    )

    val plinthTopY = h * 0.825f
    val plinthBottomY = h * 0.965f
    val plinthPath = cache.plinthPath
    plinthPath.reset()
    plinthPath.moveTo(cx - w * 0.26f, plinthTopY)
    plinthPath.lineTo(cx + w * 0.26f, plinthTopY)
    plinthPath.lineTo(cx + w * 0.31f, plinthBottomY)
    plinthPath.lineTo(cx - w * 0.31f, plinthBottomY)
    plinthPath.close()
    drawPath(path = plinthPath, brush = cache.plinthBrush)

    drawOval(
        color = BadgeShadowOvalColor,
        topLeft = Offset(cx - w * 0.34f, h * 0.955f),
        size = Size(w * 0.68f, h * 0.038f)
    )
}

private fun DrawScope.drawChandraDhyanaSculpture(
    cache: RewardBadgeDrawCache,
    center: Offset,
    r: Float,
    primary: Color,
    secondary: Color,
    glow: Color
) {
    cache.outerMoon.reset()
    cache.outerMoon.addOval(Rect(center = Offset(center.x - r * 0.06f, center.y + r * 0.06f), radius = r * 0.88f))
    cache.cutout.reset()
    cache.cutout.addOval(Rect(center = Offset(center.x + r * 0.32f, center.y - r * 0.16f), radius = r * 0.72f))
    cache.crescent.reset()
    cache.crescent.op(cache.outerMoon, cache.cutout, PathOperation.Difference)

    drawPath(path = cache.crescent, brush = cache.crescentBrush)

    drawMeditatingYogiSilhouette(
        cache = cache,
        center = Offset(center.x + r * 0.10f, center.y + r * 0.12f),
        scale = r * 0.66f,
        primary = secondary,
        highlight = glow
    )
    drawSparkleStar(
        starPath = cache.starPath,
        center = Offset(center.x + r * 0.46f, center.y - r * 0.54f),
        radius = r * 0.22f,
        color = primary
    )
}

private val LOTUS_PETAL_ANGLES = floatArrayOf(-62f, 62f, -34f, 34f)

private fun DrawScope.drawPadmaLotusSculpture(
    cache: RewardBadgeDrawCache,
    center: Offset,
    r: Float,
    secondary: Color,
    glow: Color
) {
    val base = Offset(center.x, center.y + r * 0.56f)
    val petalW = r * 0.38f
    val borderCol = cache.petalBorderColor

    for (idx in LOTUS_PETAL_ANGLES.indices) {
        val angle = LOTUS_PETAL_ANGLES[idx]
        rotate(degrees = angle, pivot = base) {
            val h = if (idx < 2) r * 0.94f else r * 1.18f
            val petal = cache.petalPath
            petal.reset()
            petal.moveTo(base.x, base.y)
            petal.cubicTo(base.x - petalW, base.y - h * 0.25f, base.x - petalW * 0.55f, base.y - h * 0.8f, base.x, base.y - h)
            petal.cubicTo(base.x + petalW * 0.55f, base.y - h * 0.8f, base.x + petalW, base.y - h * 0.25f, base.x, base.y)
            petal.close()
            drawPath(path = petal, brush = cache.petalBrush)
            drawPath(path = petal, color = borderCol, style = cache.petalStroke)
        }
    }

    val heroH = r * 1.32f
    val heroW = r * 0.44f
    val centerPetal = cache.centerPetalPath
    centerPetal.reset()
    centerPetal.moveTo(base.x, base.y)
    centerPetal.cubicTo(base.x - heroW, base.y - heroH * 0.28f, base.x - heroW * 0.5f, base.y - heroH * 0.82f, base.x, base.y - heroH)
    centerPetal.cubicTo(base.x + heroW * 0.5f, base.y - heroH * 0.82f, base.x + heroW, base.y - heroH * 0.28f, base.x, base.y)
    centerPetal.close()
    drawPath(path = centerPetal, brush = cache.centerPetalBrush)

    drawArc(
        brush = cache.lotusBowlBrush,
        startAngle = 12f,
        sweepAngle = 156f,
        useCenter = true,
        topLeft = Offset(center.x - r * 0.64f, center.y + r * 0.34f),
        size = Size(r * 1.28f, r * 0.56f)
    )
    drawCircle(
        color = glow,
        radius = r * 0.14f,
        center = Offset(center.x, center.y - r * 0.06f)
    )
}

private val LAUREL_SIDES = floatArrayOf(-1f, 1f)
private val LAUREL_DEGREES = floatArrayOf(22f, 54f, 88f, 120f)

private fun DrawScope.drawVrikshasanaLaurelSculpture(
    cache: RewardBadgeDrawCache,
    center: Offset,
    r: Float,
    primary: Color,
    secondary: Color,
    glow: Color
) {
    val archTopLeft = Offset(center.x - r * 0.86f, center.y - r * 0.82f)
    val archSize = Size(r * 1.72f, r * 1.72f)
    for (sIdx in LAUREL_SIDES.indices) {
        val side = LAUREL_SIDES[sIdx]
        drawArc(
            color = secondary,
            startAngle = if (side < 0) 128f else -52f,
            sweepAngle = 104f,
            useCenter = false,
            topLeft = archTopLeft,
            size = archSize,
            style = cache.leafWreathStroke
        )
        for (idx in LAUREL_DEGREES.indices) {
            val degOffset = LAUREL_DEGREES[idx]
            val rad = Math.toRadians(if (side < 0) (212.0 - degOffset * 0.82) else (-32.0 + degOffset * 0.82))
            val anchor = Offset(
                center.x + (r * 0.80f * cos(rad)).toFloat(),
                center.y + (r * 0.80f * sin(rad)).toFloat()
            )
            val len = r * (0.28f - idx * 0.02f)
            val tilt = if (side < 0) -28f + idx * 14f else 28f - idx * 14f
            rotate(degrees = tilt, pivot = anchor) {
                val leaf = cache.leafPath
                leaf.reset()
                leaf.moveTo(anchor.x, anchor.y)
                leaf.cubicTo(anchor.x - len * 0.44f, anchor.y - len * 0.36f, anchor.x - len * 0.28f, anchor.y - len * 0.85f, anchor.x, anchor.y - len)
                leaf.cubicTo(anchor.x + len * 0.28f, anchor.y - len * 0.85f, anchor.x + len * 0.44f, anchor.y - len * 0.36f, anchor.x, anchor.y)
                leaf.close()
                drawPath(path = leaf, color = if (idx % 2 == 0) primary else secondary)
            }
        }
    }

    val yCenter = center.y + r * 0.08f
    drawCircle(color = secondary, radius = r * 0.14f, center = Offset(center.x, yCenter - r * 0.56f))

    val armsPath = cache.armsPath
    armsPath.reset()
    armsPath.moveTo(center.x, yCenter - r * 0.90f)
    armsPath.cubicTo(
        center.x - r * 0.28f, yCenter - r * 0.62f,
        center.x - r * 0.24f, yCenter - r * 0.36f,
        center.x - r * 0.09f, yCenter - r * 0.32f
    )
    armsPath.lineTo(center.x + r * 0.09f, yCenter - r * 0.32f)
    armsPath.cubicTo(
        center.x + r * 0.24f, yCenter - r * 0.36f,
        center.x + r * 0.28f, yCenter - r * 0.62f,
        center.x, yCenter - r * 0.90f
    )
    armsPath.close()
    drawPath(path = armsPath, color = primary, style = cache.armsStroke)

    drawLine(
        color = secondary,
        start = Offset(center.x, yCenter - r * 0.36f),
        end = Offset(center.x, yCenter + r * 0.54f),
        strokeWidth = (r * 0.16f).coerceAtLeast(2.4f),
        cap = StrokeCap.Round
    )

    val bentLeg = cache.bentLegPath
    bentLeg.reset()
    bentLeg.moveTo(center.x, yCenter + r * 0.08f)
    bentLeg.lineTo(center.x + r * 0.34f, yCenter + r * 0.20f)
    bentLeg.lineTo(center.x + r * 0.05f, yCenter + r * 0.34f)
    drawPath(path = bentLeg, color = primary, style = cache.bentLegStroke)
    drawCircle(color = glow, radius = r * 0.12f, center = Offset(center.x, yCenter - r * 0.56f), style = cache.groundingStroke)
}

private fun DrawScope.drawSuryaNamaskarSculpture(
    cache: RewardBadgeDrawCache,
    center: Offset,
    r: Float,
    primary: Color,
    secondary: Color,
    highlight: Color,
    glow: Color
) {
    val sunCenter = Offset(center.x, center.y - r * 0.05f)
    val shortCol = cache.shortRayColor
    for (i in 0 until 12) {
        rotate(degrees = i * 30f, pivot = sunCenter) {
            val isLong = i % 2 == 0
            val tip = if (isLong) r * 0.96f else r * 0.78f
            val ray = cache.rayPath
            ray.reset()
            ray.moveTo(sunCenter.x, sunCenter.y - tip)
            ray.lineTo(sunCenter.x + r * 0.13f, sunCenter.y - r * 0.42f)
            ray.lineTo(sunCenter.x - r * 0.13f, sunCenter.y - r * 0.42f)
            ray.close()
            drawPath(path = ray, color = if (isLong) primary else shortCol)
        }
    }
    drawCircle(brush = cache.sunBrush, radius = r * 0.44f, center = sunCenter)
    drawMeditatingYogiSilhouette(
        cache = cache,
        center = Offset(center.x, center.y + r * 0.10f),
        scale = r * 0.70f,
        primary = secondary,
        highlight = glow
    )
}

private fun DrawScope.drawGuruChaliceSculpture(
    cache: RewardBadgeDrawCache,
    center: Offset,
    r: Float,
    primary: Color,
    secondary: Color,
    highlight: Color,
    glow: Color
) {
    val hLeft = cache.handleLeftPath
    hLeft.reset()
    hLeft.moveTo(center.x - r * 0.52f, center.y - r * 0.24f)
    hLeft.cubicTo(
        center.x - r * 1.04f, center.y - r * 0.36f,
        center.x - r * 1.02f, center.y + r * 0.28f,
        center.x - r * 0.40f, center.y + r * 0.42f
    )
    drawPath(path = hLeft, brush = cache.handleBrush, style = cache.handleStroke)

    val hRight = cache.handleRightPath
    hRight.reset()
    hRight.moveTo(center.x + r * 0.52f, center.y - r * 0.24f)
    hRight.cubicTo(
        center.x + r * 1.04f, center.y - r * 0.36f,
        center.x + r * 1.02f, center.y + r * 0.28f,
        center.x + r * 0.40f, center.y + r * 0.42f
    )
    drawPath(path = hRight, brush = cache.handleBrush, style = cache.handleStroke)

    val cup = cache.cupPath
    cup.reset()
    cup.moveTo(center.x - r * 0.58f, center.y - r * 0.34f)
    cup.lineTo(center.x + r * 0.58f, center.y - r * 0.34f)
    cup.cubicTo(
        center.x + r * 0.56f, center.y + r * 0.38f,
        center.x + r * 0.22f, center.y + r * 0.64f,
        center.x, center.y + r * 0.68f
    )
    cup.cubicTo(
        center.x - r * 0.22f, center.y + r * 0.64f,
        center.x - r * 0.56f, center.y + r * 0.38f,
        center.x - r * 0.58f, center.y - r * 0.34f
    )
    cup.close()
    drawPath(path = cup, brush = cache.cupBrush)
    drawPath(path = cup, color = secondary, style = cache.cupStroke)

    drawRoundRect(
        brush = cache.lipBrush,
        topLeft = Offset(center.x - r * 0.64f, center.y - r * 0.42f),
        size = Size(r * 1.28f, r * 0.14f),
        cornerRadius = CornerRadius(r * 0.08f, r * 0.08f)
    )

    drawMeditatingYogiSilhouette(
        cache = cache,
        center = Offset(center.x, center.y + r * 0.14f),
        scale = r * 0.56f,
        primary = secondary,
        highlight = glow
    )

    val crownY = center.y - r * 0.56f
    val crownPath = cache.crownPath
    crownPath.reset()
    crownPath.moveTo(center.x - r * 0.34f, crownY + r * 0.08f)
    crownPath.lineTo(center.x - r * 0.40f, crownY - r * 0.20f)
    crownPath.lineTo(center.x - r * 0.16f, crownY - r * 0.04f)
    crownPath.lineTo(center.x, crownY - r * 0.36f)
    crownPath.lineTo(center.x + r * 0.16f, crownY - r * 0.04f)
    crownPath.lineTo(center.x + r * 0.40f, crownY - r * 0.20f)
    crownPath.lineTo(center.x + r * 0.34f, crownY + r * 0.08f)
    crownPath.close()
    drawPath(path = crownPath, color = primary)
    drawCircle(color = highlight, radius = r * 0.07f, center = Offset(center.x, crownY - r * 0.38f))
}

private fun DrawScope.drawMeditatingYogiSilhouette(
    cache: RewardBadgeDrawCache,
    center: Offset,
    scale: Float,
    primary: Color,
    highlight: Color
) {
    drawCircle(
        color = cache.yogiHaloColor,
        radius = scale * 0.26f,
        center = Offset(center.x, center.y - scale * 0.62f)
    )
    drawCircle(
        color = primary,
        radius = scale * 0.19f,
        center = Offset(center.x, center.y - scale * 0.62f)
    )
    val body = cache.bodyPath
    body.reset()
    body.moveTo(center.x, center.y - scale * 0.38f)
    body.cubicTo(
        center.x - scale * 0.44f, center.y - scale * 0.28f,
        center.x - scale * 0.54f, center.y + scale * 0.18f,
        center.x - scale * 0.30f, center.y + scale * 0.30f
    )
    body.lineTo(center.x + scale * 0.30f, center.y + scale * 0.30f)
    body.cubicTo(
        center.x + scale * 0.54f, center.y + scale * 0.18f,
        center.x + scale * 0.44f, center.y - scale * 0.28f,
        center.x, center.y - scale * 0.38f
    )
    body.close()
    drawPath(path = body, color = primary)

    val legs = cache.legsPath
    legs.reset()
    legs.moveTo(center.x - scale * 0.68f, center.y + scale * 0.36f)
    legs.cubicTo(
        center.x - scale * 0.52f, center.y + scale * 0.16f,
        center.x + scale * 0.52f, center.y + scale * 0.16f,
        center.x + scale * 0.68f, center.y + scale * 0.36f
    )
    legs.cubicTo(
        center.x + scale * 0.58f, center.y + scale * 0.52f,
        center.x - scale * 0.58f, center.y + scale * 0.52f,
        center.x - scale * 0.68f, center.y + scale * 0.36f
    )
    legs.close()
    drawPath(path = legs, color = primary)

    drawCircle(
        color = highlight,
        radius = scale * 0.08f,
        center = Offset(center.x, center.y - scale * 0.06f)
    )
}

private fun DrawScope.drawSparkleStar(
    starPath: Path,
    center: Offset,
    radius: Float,
    color: Color
) {
    if (radius <= 0.5f) return
    starPath.reset()
    starPath.moveTo(center.x, center.y - radius)
    starPath.lineTo(center.x + radius * 0.22f, center.y - radius * 0.22f)
    starPath.lineTo(center.x + radius, center.y)
    starPath.lineTo(center.x + radius * 0.22f, center.y + radius * 0.22f)
    starPath.lineTo(center.x, center.y + radius)
    starPath.lineTo(center.x - radius * 0.22f, center.y + radius * 0.22f)
    starPath.lineTo(center.x - radius, center.y)
    starPath.lineTo(center.x - radius * 0.22f, center.y - radius * 0.22f)
    starPath.close()
    drawPath(path = starPath, color = color)
}
