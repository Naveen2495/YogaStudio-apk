package com.samyukthayoga.studio.ui.screens.progress

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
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
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.samyukthayoga.studio.data.model.RewardPalette
import com.samyukthayoga.studio.ui.theme.PlayfairDisplayFontFamily
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

data class YogaPoseDef(
    val id: String,
    val englishName: String,
    val sanskritName: String,
    val isFrontView: Boolean,
    val torsoLowerDeg: Float,
    val torsoUpperDeg: Float,
    val headDeg: Float,
    val arms: List<Pair<Float, Float>>,
    val legs: List<Triple<Float, Float, Float>>
) {
    constructor(
        id: String,
        englishName: String,
        sanskritName: String,
        isFrontView: Boolean,
        torsoDeg: Float,
        headDeg: Float,
        arms: List<Pair<Float, Float>>,
        legs: List<Triple<Float, Float, Float>>
    ) : this(id, englishName, sanskritName, isFrontView, torsoDeg, torsoDeg, headDeg, arms, legs)
}

object YogaPoseCatalog {
    private val POSES: Map<String, YogaPoseDef> = listOf(
        YogaPoseDef("mountain", "Mountain Pose", "Tadasana", true, -90f, -90f, listOf(78f to 86f, 102f to 94f), listOf(Triple(88f, 90f, 20f), Triple(92f, 90f, 160f))),
        YogaPoseDef("tree", "Tree Pose", "Vrikshasana", true, -90f, -90f, listOf(-62f to 200f, -118f to 340f), listOf(Triple(67f, 157f, 160f), Triple(90f, 90f, 160f))),
        YogaPoseDef("easy", "Easy Pose", "Sukhasana", true, -90f, -90f, listOf(60f to 40f, 120f to 140f), listOf(Triple(-15f, 165f, 180f), Triple(195f, 15f, 0f))),
        YogaPoseDef("child", "Child's Pose", "Balasana", false, 0f, 55f, listOf(35f to 10f, 38f to 12f), listOf(Triple(35f, 180f, 180f), Triple(38f, 180f, 180f))),
        YogaPoseDef("fold", "Standing Forward Fold", "Uttanasana", false, 62f, 95f, listOf(90f to 80f, 94f to 84f), listOf(Triple(90f, 90f, 0f), Triple(90f, 90f, 0f))),
        YogaPoseDef("downdog", "Downward Dog", "Adho Mukha Svanasana", false, 46f, 70f, listOf(46f to 46f, 46f to 46f), listOf(Triple(115f, 115f, 10f), Triple(115f, 115f, 10f))),
        YogaPoseDef("cobra", "Cobra Pose", "Bhujangasana", false, -55f, -40f, listOf(75f to 110f, 80f to 112f), listOf(Triple(180f, 180f, 180f), Triple(178f, 178f, 180f))),
        YogaPoseDef("bridge", "Bridge Pose", "Setu Bandhasana", false, 122f, 170f, listOf(10f to 5f, 12f to 6f), listOf(Triple(18f, 90f, 0f), Triple(14f, 90f, 0f))),
        YogaPoseDef("shava", "Corpse Pose", "Shavasana", false, 180f, 180f, listOf(8f to 5f, 12f to 8f), listOf(Triple(2f, 2f, -75f), Triple(-4f, -2f, -70f))),
        YogaPoseDef("warrior2", "Warrior II", "Virabhadrasana II", true, -90f, -90f, listOf(0f to 0f, 180f to 180f), listOf(Triple(30f, 90f, 0f), Triple(133f, 133f, 180f))),
        YogaPoseDef("warrior1", "Warrior I", "Virabhadrasana I", false, -90f, -85f, listOf(-88f to -88f, -84f to -84f), listOf(Triple(15f, 90f, 0f), Triple(140f, 140f, 20f))),
        YogaPoseDef("triangle", "Triangle Pose", "Trikonasana", true, -25f, -70f, listOf(90f to 90f, -90f to -90f), listOf(Triple(55f, 55f, 0f), Triple(125f, 125f, 180f))),
        YogaPoseDef("chair", "Chair Pose", "Utkatasana", false, -62f, -58f, listOf(-35f to -35f, -30f to -30f), listOf(Triple(15f, 100f, 0f), Triple(12f, 98f, 0f))),
        YogaPoseDef("boat", "Boat Pose", "Navasana", false, -115f, -110f, listOf(0f to 0f, 8f to 8f), listOf(Triple(-40f, -40f, -40f), Triple(-37f, -37f, -37f))),
        YogaPoseDef("lowlunge", "Low Lunge", "Anjaneyasana", false, -90f, -85f, listOf(-80f to -90f, -75f to -85f), listOf(Triple(10f, 90f, 0f), Triple(100f, 180f, 180f))),
        YogaPoseDef("halfmoon", "Half Moon", "Ardha Chandrasana", true, 180f, -170f, listOf(-90f to -90f, 90f to 90f), listOf(Triple(0f, 0f, -80f), Triple(90f, 90f, 0f))),
        YogaPoseDef("sideangle", "Extended Side Angle", "Utthita Parsvakonasana", true, -35f, -45f, listOf(80f to 85f, -35f to -35f), listOf(Triple(30f, 90f, 0f), Triple(133f, 133f, 180f))),
        YogaPoseDef("warrior3", "Warrior III", "Virabhadrasana III", false, 0f, 0f, listOf(0f to 0f, 4f to 4f), listOf(Triple(90f, 90f, 0f), Triple(180f, 180f, 90f))),
        YogaPoseDef("dancer", "Dancer Pose", "Natarajasana", false, -75f, -70f, listOf(-10f to -10f, 165f to 165f), listOf(Triple(90f, 90f, 0f), Triple(160f, -95f, -95f))),
        YogaPoseDef("sideplank", "Side Plank", "Vasisthasana", false, -22f, -45f, listOf(90f to 90f, -90f to -90f), listOf(Triple(158f, 158f, 160f), Triple(158f, 158f, 160f))),
        YogaPoseDef("camel", "Camel Pose", "Ustrasana", false, -85f, -120f, -140f, listOf(150f to 35f, 155f to 40f), listOf(Triple(90f, 180f, 180f), Triple(90f, 180f, 180f))),
        YogaPoseDef("lotus", "Lotus Pose", "Padmasana", true, -90f, -90f, listOf(60f to 40f, 120f to 140f), listOf(Triple(-10f, 170f, 180f), Triple(190f, 10f, 0f))),
        YogaPoseDef("crow", "Crow Pose", "Bakasana", false, -30f, -10f, listOf(90f to 90f, 90f to 90f), listOf(Triple(20f, 165f, 190f), Triple(24f, 168f, 190f))),
        YogaPoseDef("wheel", "Wheel Pose", "Urdhva Dhanurasana", false, -10f, 50f, 110f, listOf(90f to 90f, 90f to 90f), listOf(Triple(140.8f, 90f, 180f), Triple(138f, 90f, 180f))),
        YogaPoseDef("headstand", "Headstand", "Sirsasana", true, 90f, 90f, listOf(60f to 155f, 120f to 25f), listOf(Triple(-90f, -90f, -90f), Triple(-90f, -90f, -90f))),
        YogaPoseDef("handstand", "Handstand", "Adho Mukha Vrksasana", true, 90f, 90f, listOf(90f to 90f, 90f to 90f), listOf(Triple(-93f, -93f, -90f), Triple(-87f, -87f, -90f))),
        YogaPoseDef("splits", "Full Splits", "Hanumanasana", false, -90f, -90f, listOf(-90f to -90f, -88f to -88f), listOf(Triple(0f, 0f, -60f), Triple(180f, 180f, 120f)))
    ).associateBy { it.id }

    fun get(id: String): YogaPoseDef = POSES[id] ?: POSES.getValue("mountain")
}

private data class Vec2(val x: Float, val y: Float) {
    operator fun plus(o: Vec2) = Vec2(x + o.x, y + o.y)
    operator fun minus(o: Vec2) = Vec2(x - o.x, y - o.y)
    operator fun times(s: Float) = Vec2(x * s, y * s)
}

private data class PoseGeometry(
    val def: YogaPoseDef,
    val head: Vec2,
    val neck: Vec2,
    val arms: List<List<Vec2>>,
    val legs: List<List<Vec2>>,
    val x0: Float,
    val y0: Float,
    val x1: Float,
    val y1: Float
)

private object PoseGeometryCache {
    private val cache = HashMap<String, PoseGeometry>(32)

    private fun vec(deg: Float, len: Float): Vec2 {
        val r = deg * (PI / 180.0)
        return Vec2((cos(r) * len).toFloat(), (sin(r) * len).toFloat())
    }

    fun get(poseId: String): PoseGeometry = cache.getOrPut(poseId) {
        val p = YogaPoseCatalog.get(poseId)
        val half = 23.5f / 2f
        val pelvis = Vec2(0f, 0f)
        val mid = pelvis + vec(p.torsoLowerDeg, half)
        val neck = mid + vec(p.torsoUpperDeg, half)
        val dl = hypot(neck.x, neck.y).let { if (it < 1e-5f) 1f else it }
        val perp = Vec2(-neck.y / dl, neck.x / dl)
        val front = p.isFrontView
        val head = neck + vec(p.headDeg, 9.6f)

        val arms = p.arms.mapIndexed { i, (uaDeg, faDeg) ->
            val s = if (i == 0) 1f else -1f
            val off = if (front) 7f else 0f
            val sh = neck + perp * (off * s)
            val el = sh + vec(uaDeg, 12f)
            val wr = el + vec(faDeg, 11f)
            listOf(sh, el, wr)
        }
        val legs = p.legs.mapIndexed { i, (thDeg, shDeg, ftDeg) ->
            val s = if (i == 0) 1f else -1f
            val off = if (front) 4.5f else 0f
            val hip = perp * (off * s)
            val kn = hip + vec(thDeg, 19f)
            val an = kn + vec(shDeg, 18f)
            val toe = an + vec(ftDeg, 6f)
            listOf(hip, kn, an, toe)
        }
        val tw0 = if (front) 6.4f else 3.6f
        val tw1 = if (front) 4.4f else 4.0f
        val twM = (tw0 + tw1) / 2f
        val torsoPts = listOf(
            neck + perp * tw0, mid + perp * twM, pelvis + perp * tw1,
            pelvis - perp * tw1, mid - perp * twM, neck - perp * tw0
        )

        var x0 = Float.POSITIVE_INFINITY
        var x1 = Float.NEGATIVE_INFINITY
        var y0 = Float.POSITIVE_INFINITY
        var y1 = Float.NEGATIVE_INFINITY
        fun include(v: Vec2) {
            if (v.x < x0) x0 = v.x
            if (v.x > x1) x1 = v.x
            if (v.y < y0) y0 = v.y
            if (v.y > y1) y1 = v.y
        }
        include(head)
        torsoPts.forEach(::include)
        arms.forEach { it.forEach(::include) }
        legs.forEach { it.forEach(::include) }
        y0 = min(y0, head.y - 10.5f)
        y1 += 3f
        x0 -= if (front) 6f else 5f
        x1 += if (front) 6f else 5f

        PoseGeometry(p, head, neck, arms, legs, x0, y0, x1, y1)
    }
}

private fun lerpV(a: Vec2, b: Vec2, t: Float) = Vec2(a.x + (b.x - a.x) * t, a.y + (b.y - a.y) * t)

private fun extendV(a: Vec2, b: Vec2, d: Float): Vec2 {
    val dx = b.x - a.x
    val dy = b.y - a.y
    val l = hypot(dx, dy).let { if (it < 1e-5f) 1f else it }
    return Vec2(b.x + dx / l * d, b.y + dy / l * d)
}

private fun normalV(a: Vec2, b: Vec2): Vec2? {
    val dx = b.x - a.x
    val dy = b.y - a.y
    val d = hypot(dx, dy)
    return if (d < 1e-5f) null else Vec2(-dy / d, dx / d)
}

private fun unitV(a: Vec2, b: Vec2): Vec2 {
    val dx = b.x - a.x
    val dy = b.y - a.y
    val d = hypot(dx, dy).let { if (it < 1e-5f) 1f else it }
    return Vec2(dx / d, dy / d)
}

/** Smooth variable-width Catmull-Rom ribbon contour matching the HTML gxRibbon helper. */
private fun buildRibbonPath(pts: List<Vec2>, radii: List<Float>, capStart: Float = 1f, capEnd: Float = 1f): Path {
    val n = pts.size
    val left = ArrayList<Vec2>(n)
    val right = ArrayList<Vec2>(n)
    var last = Vec2(0f, -1f)
    for (i in 0 until n) {
        var a: Vec2?
        var b: Vec2?
        when (i) {
            0 -> { a = normalV(pts[0], pts[1]); b = a }
            n - 1 -> { a = normalV(pts[n - 2], pts[n - 1]); b = a }
            else -> { a = normalV(pts[i - 1], pts[i]); b = normalV(pts[i], pts[i + 1]) }
        }
        val aa = a ?: last
        val bb = b ?: aa
        last = bb
        val mx = aa.x + bb.x
        val my = aa.y + bb.y
        val md = hypot(mx, my)
        val m = if (md < 1e-5f) aa else Vec2(mx / md, my / md)
        val cs = max(0.62f, m.x * aa.x + m.y * aa.y)
        val o = radii[i] / cs
        left.add(Vec2(pts[i].x + m.x * o, pts[i].y + m.y * o))
        right.add(Vec2(pts[i].x - m.x * o, pts[i].y - m.y * o))
    }

    val path = Path()
    path.moveTo(left[0].x, left[0].y)

    fun appendCurve(q: List<Vec2>) {
        for (i in 0 until q.size - 1) {
            val p0 = q[max(0, i - 1)]
            val p1 = q[i]
            val p2 = q[i + 1]
            val p3 = q[min(q.size - 1, i + 2)]
            path.cubicTo(
                p1.x + (p2.x - p0.x) / 6f, p1.y + (p2.y - p0.y) / 6f,
                p2.x - (p3.x - p1.x) / 6f, p2.y - (p3.y - p1.y) / 6f,
                p2.x, p2.y
            )
        }
    }

    appendCurve(left)
    val dEnd = unitV(pts[n - 2], pts[n - 1])
    val cEnd = pts[n - 1] + dEnd * (2f * radii[n - 1] * capEnd)
    path.quadraticTo(cEnd.x, cEnd.y, right[n - 1].x, right[n - 1].y)

    val revRight = right.asReversed()
    appendCurve(revRight)
    val dStart = unitV(pts[1], pts[0])
    val cStart = pts[0] + dStart * (2f * radii[0] * capStart)
    path.quadraticTo(cStart.x, cStart.y, left[0].x, left[0].y)
    path.close()
    return path
}

private fun DrawScope.drawYogaFigure(
    poseId: String,
    cx: Float,
    groundY: Float,
    maxW: Float,
    maxH: Float,
    ink: Color,
    paper: Color,
    lineWidth: Float,
    flip: Boolean
) {
    val g = PoseGeometryCache.get(poseId)
    val w = g.x1 - g.x0
    val h = g.y1 - g.y0
    val sc = min(min(maxW / w, maxH / h), maxW / 26f)
    val fx = if (flip) -1f else 1f
    val tx = cx - ((g.x0 + g.x1) / 2f) * sc * fx
    val ty = groundY - g.y1 * sc
    fun f(v: Vec2) = Vec2(v.x * sc * fx + tx, v.y * sc + ty)
    fun s(v: Float) = v * sc

    val mainStroke = Stroke(width = lineWidth, cap = StrokeCap.Round, join = StrokeJoin.Round)
    val detailStroke = Stroke(width = lineWidth * 0.72f, cap = StrokeCap.Round, join = StrokeJoin.Round)
    val fr = g.def.isFrontView

    fun drawPart(path: Path) {
        drawPath(path, color = paper)
        drawPath(path, color = ink, style = mainStroke)
    }

    val legRad = if (fr) listOf(4.2f, 3.0f, 1.95f) else listOf(4.5f, 3.1f, 1.95f)
    fun drawLeg(lg: List<Vec2>) {
        val hip = f(lg[0])
        val kn = f(lg[1])
        val an = f(lg[2])
        val toe = f(lg[3])
        val heel = extendV(toe, an, 1.1f * sc)
        drawPart(buildRibbonPath(listOf(heel, toe), listOf(s(1.9f), s(1.05f))))
        drawPart(buildRibbonPath(listOf(hip, kn, an), legRad.map(::s)))
        // leggings cuff
        val cp = lerpV(kn, an, 0.8f)
        val dx = an.x - kn.x
        val dy = an.y - kn.y
        val l = hypot(dx, dy).let { if (it < 1e-5f) 1f else it }
        val dir = Vec2(-dy / l, dx / l)
        val rr = s(2.35f)
        drawLine(
            color = ink,
            start = Offset(cp.x + dir.x * rr, cp.y + dir.y * rr),
            end = Offset(cp.x - dir.x * rr, cp.y - dir.y * rr),
            strokeWidth = detailStroke.width,
            cap = StrokeCap.Round
        )
    }

    fun drawArm(ar: List<Vec2>) {
        val sh = f(ar[0])
        val el = f(ar[1])
        val wr = f(ar[2])
        val hand = extendV(el, wr, s(3.3f))
        drawPart(buildRibbonPath(listOf(sh, el, wr, hand), listOf(s(2.5f), s(2.0f), s(1.5f), s(1.1f))))
    }

    // Back leg, front leg, back arm
    drawLeg(g.legs[1])
    drawLeg(g.legs[0])
    drawArm(g.arms[1])

    // Neck & torso
    val neck = f(g.neck)
    val pel = f(Vec2(0f, 0f))
    val headCenter = f(g.head)
    drawPart(buildRibbonPath(listOf(neck, headCenter), listOf(s(1.75f), s(1.55f))))

    val midT = lerpV(pel, neck, 0.5f)
    val tr = if (fr) listOf(5.7f, 3.9f, 5.1f) else listOf(4.1f, 3.3f, 4.6f)
    drawPart(buildRibbonPath(listOf(neck, midT, pel), tr.map(::s), capStart = 0.3f, capEnd = 0.85f))

    // Sports top & leggings waistband lines
    val axDx = neck.x - pel.x
    val axDy = neck.y - pel.y
    val axLen = hypot(axDx, axDy).let { if (it < 1e-5f) 1f else it }
    val axU = Vec2(axDx / axLen, axDy / axLen)
    val axN = Vec2(-axDy / axLen, axDx / axLen)
    fun at(t: Float) = lerpV(pel, neck, t)
    fun rAt(t: Float) = s(if (t < 0.5f) tr[2] + (tr[1] - tr[2]) * (t / 0.5f) else tr[1] + (tr[0] - tr[1]) * ((t - 0.5f) / 0.5f))
    fun drawAcross(t: Float, k: Float, bow: Float) {
        val c = at(t)
        val r = rAt(t) * k
        val a = c + axN * r
        val b = c - axN * r
        val ctl = c - axU * s(bow)
        val p = Path().apply {
            moveTo(a.x, a.y)
            quadraticTo(ctl.x, ctl.y, b.x, b.y)
        }
        drawPath(p, color = ink, style = detailStroke)
    }
    drawAcross(0.31f, 0.97f, 1.3f)
    drawAcross(0.62f, 0.95f, 1.5f)
    if (fr) {
        val top = at(0.97f)
        val bot = at(0.64f)
        val rBot = rAt(0.64f) * 0.6f
        for (sign in listOf(-1f, 1f)) {
            val a = top + axN * (s(2.0f) * sign)
            val b = bot + axN * (rBot * sign)
            drawLine(ink, Offset(a.x, a.y), Offset(b.x, b.y), detailStroke.width, StrokeCap.Round)
        }
        val nv = at(0.2f)
        drawCircle(ink, radius = s(0.38f), center = Offset(nv.x, nv.y))
    }

    // Front arm
    drawArm(g.arms[0])

    // Head: hair bun, faceless oval, profile nose, hairline
    val cv = headCenter - neck
    val crownAng = atan2(cv.y.toDouble(), cv.x.toDouble())
    val rx = s(3.7f)
    val ry = s(4.7f)
    val rotDeg = (crownAng * 180.0 / PI + 90.0).toFloat()
    val face = if (flip) -1f else 1f
    val bunAng = if (fr) crownAng else crownAng - face * (28.0 * PI / 180.0)
    val bunCenter = Offset(
        headCenter.x + (cos(bunAng) * (ry + s(0.5f))).toFloat(),
        headCenter.y + (sin(bunAng) * (ry + s(0.5f))).toFloat()
    )
    drawCircle(paper, radius = s(2.15f), center = bunCenter)
    drawCircle(ink, radius = s(2.15f), center = bunCenter, style = mainStroke)

    withTransform({
        translate(headCenter.x, headCenter.y)
        rotate(rotDeg, pivot = Offset.Zero)
    }) {
        if (!fr) {
            val nose = Offset(face * rx * 0.98f, -ry * 0.08f)
            drawCircle(paper, radius = s(0.95f), center = nose)
            drawCircle(ink, radius = s(0.95f), center = nose, style = mainStroke)
        }
        drawOval(
            color = paper,
            topLeft = Offset(-rx, -ry),
            size = Size(rx * 2f, ry * 2f)
        )
        drawOval(
            color = ink,
            topLeft = Offset(-rx, -ry),
            size = Size(rx * 2f, ry * 2f),
            style = mainStroke
        )
        val hairPath = Path().apply {
            if (fr) {
                moveTo(-rx * 0.97f, -ry * 0.02f)
                quadraticTo(0f, -ry * 0.78f, rx * 0.97f, -ry * 0.02f)
            } else {
                moveTo(face * rx * 0.72f, -ry * 0.78f)
                quadraticTo(face * rx * 0.05f, -ry * 0.3f, -face * rx * 0.96f, ry * 0.12f)
            }
        }
        drawPath(hairPath, color = ink, style = detailStroke)
    }
}

private fun DrawScope.drawSparkle(cx: Float, cy: Float, r: Float, color: Color) {
    val p = Path().apply {
        moveTo(cx, cy - r)
        quadraticTo(cx, cy, cx + r, cy)
        quadraticTo(cx, cy, cx, cy + r)
        quadraticTo(cx, cy, cx - r, cy)
        quadraticTo(cx, cy, cx, cy - r)
        close()
    }
    drawPath(p, color = color)
}

private fun DrawScope.drawRarityExtras(rarity: CardRarity, locked: Boolean, u: Float) {
    val ring = if (locked) Color.White.copy(alpha = 0.18f) else Color(0xFFFFF8EA).copy(alpha = 0.70f)
    val star = if (locked) Color.White.copy(alpha = 0.18f) else Color(0xFFFFF3C4)
    val cx = 60f * u
    val cy = 54f * u
    val rank = rarity.ordinal
    if (rank >= 1) {
        drawCircle(
            color = ring,
            radius = 52f * u,
            center = Offset(cx, cy),
            style = Stroke(
                width = 0.7f * u,
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(1.6f * u, 3.5f * u))
            )
        )
    }
    if (rank >= 2) {
        drawSparkle(16f * u, 28f * u, 4.5f * u, star.copy(alpha = 0.9f))
        drawSparkle(104f * u, 76f * u, 3.4f * u, star.copy(alpha = 0.8f))
        drawSparkle(100f * u, 20f * u, 2.6f * u, star.copy(alpha = 0.7f))
    }
    if (rank >= 3) {
        drawSparkle(22f * u, 88f * u, 3.2f * u, star.copy(alpha = 0.85f))
        drawSparkle(60f * u, 6f * u, 3.6f * u, star.copy(alpha = 0.9f))
        drawCircle(
            color = ring,
            radius = 56f * u,
            center = Offset(cx, cy),
            style = Stroke(width = 0.95f * u)
        )
    }
}

private val PaperLight = Color(0xFFFFFDF8)
private val PaperShade = Color(0xFFF3E7D0)
private val PaperEdgeWarmth = Color(0xFFE8D5B5)
private val MedallionGoldRim = Color(0xFFE5C887)
private val MedallionGoldBright = Color(0xFFFFF1C6)
private val MedallionGoldDeep = Color(0xFF9A7B3E)
private val MysteryHaloLocked = Color(0xFF5A524A)
private val MysteryGoldLocked = Color(0xFF9E958C)
private val MysteryGoldReady = Color(0xFFFFE8A3)

private fun DrawScope.drawMandalaRays(cx: Float, cy: Float, radius: Float, count: Int, color: Color, u: Float) {
    val step = (2.0 * PI / count).toFloat()
    for (i in 0 until count) {
        val angle = i * step
        val r0 = radius - 4.5f * u
        val r1 = radius
        val x0 = cx + cos(angle) * r0
        val y0 = cy + sin(angle) * r0
        val x1 = cx + cos(angle) * r1
        val y1 = cy + sin(angle) * r1
        drawLine(color = color, start = Offset(x0, y0), end = Offset(x1, y1), strokeWidth = 0.75f * u, cap = StrokeCap.Round)
    }
}

/** Revealed yoga card art: line-art posture on an opulent paper medallion with gold leaf accents. */
@Composable
fun YogaPoseMedallionCanvas(
    poseId: String,
    palette: RewardPalette,
    rarity: CardRarity,
    flip: Boolean,
    modifier: Modifier = Modifier
) {
    val glowColor = palette.glowColor
    val inkColor = palette.inkColor
    Canvas(modifier = modifier.aspectRatio(120f / 112f)) {
        val u = min(size.width / 120f, size.height / 112f)
        val cx = 60f * u
        val cy = 54f * u

        // Outer ethereal glow wash
        drawCircle(
            brush = Brush.radialGradient(
                0f to glowColor.copy(alpha = 0.95f),
                0.55f to glowColor.copy(alpha = 0.40f),
                1f to Color.Transparent,
                center = Offset(cx, 51f * u),
                radius = 56f * u
            ),
            radius = 56f * u,
            center = Offset(cx, cy)
        )

        // Rarity sparkling stars and outer rings
        drawRarityExtras(rarity, locked = false, u = u)

        // Sacred geometry mandala rays behind the parchment
        drawMandalaRays(cx, cy, 49f * u, count = 16, color = MedallionGoldRim.copy(alpha = 0.55f), u = u)

        // Warm parchment medallion with triple-tone gradient
        drawCircle(
            brush = Brush.radialGradient(
                0f to PaperLight,
                0.7f to PaperShade,
                1f to PaperEdgeWarmth,
                center = Offset(52f * u, 40f * u),
                radius = 65f * u
            ),
            radius = 45f * u,
            center = Offset(cx, cy)
        )

        // Outer 24k Gold Beveled Rim
        drawCircle(
            brush = Brush.linearGradient(
                colors = listOf(MedallionGoldBright, MedallionGoldRim, MedallionGoldDeep, MedallionGoldBright),
                start = Offset(cx - 45f * u, cy - 45f * u),
                end = Offset(cx + 45f * u, cy + 45f * u)
            ),
            radius = 45f * u,
            center = Offset(cx, cy),
            style = Stroke(width = 1.5f * u)
        )

        // Inner dashed filigree ring
        drawCircle(
            color = MedallionGoldRim.copy(alpha = 0.75f),
            radius = 41.5f * u,
            center = Offset(cx, cy),
            style = Stroke(
                width = 0.65f * u,
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(1.4f * u, 2.6f * u))
            )
        )

        // Grounding sacred baseline with diamond center
        drawLine(
            brush = Brush.linearGradient(
                listOf(Color.Transparent, inkColor.copy(alpha = 0.35f), inkColor.copy(alpha = 0.35f), Color.Transparent),
                start = Offset(34f * u, 85.5f * u),
                end = Offset(86f * u, 85.5f * u)
            ),
            start = Offset(34f * u, 85.5f * u),
            end = Offset(86f * u, 85.5f * u),
            strokeWidth = 0.9f * u,
            cap = StrokeCap.Round
        )
        // Center ground diamond accent
        val dp = Path().apply {
            moveTo(cx, 85.5f * u - 1.6f * u)
            lineTo(cx + 1.6f * u, 85.5f * u)
            lineTo(cx, 85.5f * u + 1.6f * u)
            lineTo(cx - 1.6f * u, 85.5f * u)
            close()
        }
        drawPath(dp, color = MedallionGoldDeep.copy(alpha = 0.7f))

        // Yoga posture figure
        drawYogaFigure(
            poseId = poseId,
            cx = cx,
            groundY = 85f * u,
            maxW = 68f * u,
            maxH = 68f * u,
            ink = inkColor,
            paper = PaperLight,
            lineWidth = 1.1f * u,
            flip = flip
        )
    }
}

/** Draws a symmetrical Anjali Mudra (Namaste folded hands) emblem centered at (cx, cy). */
private fun DrawScope.drawNamasteIcon(
    cx: Float,
    cy: Float,
    scale: Float,
    color: Color,
    locked: Boolean
) {
    val s = scale
    val strokeW = max(1.1f, 1.55f * s)
    val detailW = max(0.8f, 1.05f * s)
    val fillAlpha = if (locked) 0.22f else 0.28f
    val outlineColor = color.copy(alpha = if (locked) 0.94f else 1f)
    val stroke = Stroke(width = strokeW, cap = StrokeCap.Round, join = StrokeJoin.Round)
    val detailStroke = Stroke(width = detailW, cap = StrokeCap.Round, join = StrokeJoin.Round)

    // Three subtle radiance rays above the fingertips
    val rayColor = color.copy(alpha = if (locked) 0.45f else 0.7f)
    drawLine(
        color = rayColor,
        start = Offset(cx, cy - 22.0f * s),
        end = Offset(cx, cy - 25.8f * s),
        strokeWidth = detailW,
        cap = StrokeCap.Round
    )
    drawLine(
        color = rayColor,
        start = Offset(cx - 5.2f * s, cy - 20.6f * s),
        end = Offset(cx - 7.6f * s, cy - 23.8f * s),
        strokeWidth = detailW,
        cap = StrokeCap.Round
    )
    drawLine(
        color = rayColor,
        start = Offset(cx + 5.2f * s, cy - 20.6f * s),
        end = Offset(cx + 7.6f * s, cy - 23.8f * s),
        strokeWidth = detailW,
        cap = StrokeCap.Round
    )

    // Mirrored left (-1) and right (+1) pressed palms & fingers
    for (sign in listOf(-1f, 1f)) {
        val handPath = Path().apply {
            // Fingertips meeting at top center
            moveTo(cx, cy - 17.8f * s)
            // Tapered outer index/middle/ring finger slope
            cubicTo(
                cx + sign * 2.6f * s, cy - 17.6f * s,
                cx + sign * 4.8f * s, cy - 12.2f * s,
                cx + sign * 7.2f * s, cy - 5.2f * s
            )
            // Outer knuckle & palm curve
            cubicTo(
                cx + sign * 10.2f * s, cy + 2.4f * s,
                cx + sign * 12.4f * s, cy + 7.4f * s,
                cx + sign * 11.4f * s, cy + 11.8f * s
            )
            // Soft outer heel of palm curving toward wrist
            cubicTo(
                cx + sign * 10.6f * s, cy + 14.8f * s,
                cx + sign * 7.8f * s, cy + 16.0f * s,
                cx + sign * 4.6f * s, cy + 14.8f * s
            )
            // Base of palm back to center seam
            quadraticTo(
                cx + sign * 1.8f * s, cy + 13.6f * s,
                cx, cy + 11.6f * s
            )
            close()
        }
        drawPath(handPath, color = color.copy(alpha = fillAlpha))
        drawPath(handPath, color = outlineColor, style = stroke)

        // Subtle inner thumb contour nestled near the heart of the palms
        val thumbPath = Path().apply {
            moveTo(cx + sign * 1.1f * s, cy - 3.6f * s)
            cubicTo(
                cx + sign * 3.8f * s, cy - 1.2f * s,
                cx + sign * 4.8f * s, cy + 3.8f * s,
                cx + sign * 3.2f * s, cy + 8.4f * s
            )
        }
        drawPath(thumbPath, color = outlineColor.copy(alpha = 0.75f), style = detailStroke)

        // Subtle wrist / sleeve cuff flaring gently downward & outward
        val cuffPath = Path().apply {
            moveTo(cx + sign * 5.2f * s, cy + 15.0f * s)
            lineTo(cx + sign * 8.6f * s, cy + 20.6f * s)
            lineTo(cx + sign * 15.4f * s, cy + 16.2f * s)
            lineTo(cx + sign * 11.2f * s, cy + 11.6f * s)
            close()
        }
        drawPath(cuffPath, color = color.copy(alpha = fillAlpha * 1.25f))
        drawPath(cuffPath, color = outlineColor, style = stroke)
    }

    // Crisp center seam dividing the two pressed hands
    drawLine(
        color = outlineColor,
        start = Offset(cx, cy - 17.6f * s),
        end = Offset(cx, cy + 11.6f * s),
        strokeWidth = detailW,
        cap = StrokeCap.Round
    )
}

/** Hidden card art: conceals the pose completely until opened and collected. */
@Composable
fun MysteryPoseCanvas(
    palette: RewardPalette,
    rarity: CardRarity,
    locked: Boolean,
    isBig: Boolean = false,
    modifier: Modifier = Modifier
) {
    val halo = if (locked) MysteryHaloLocked else palette.glowColor
    val gold = if (locked) MysteryGoldLocked else MysteryGoldReady
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier.aspectRatio(120f / 112f)
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val u = min(size.width / 120f, size.height / 112f)
            val cx = 60f * u
            val cy = 54f * u

            // Radial mystique glow
            drawCircle(
                brush = Brush.radialGradient(
                    0f to halo.copy(alpha = if (locked) 0.35f else 0.85f),
                    0.65f to halo.copy(alpha = if (locked) 0.12f else 0.35f),
                    1f to Color.Transparent,
                    center = Offset(cx, 51f * u),
                    radius = 56f * u
                ),
                radius = 56f * u,
                center = Offset(cx, cy)
            )

            drawRarityExtras(rarity, locked = locked, u = u)

            // Velvet dark background disc
            drawCircle(
                brush = Brush.radialGradient(
                    colors = if (locked) listOf(Color(0xFF26221E), Color(0xFF141210))
                    else listOf(Color(0xFF33291E), Color(0xFF1E1710)),
                    center = Offset(52f * u, 42f * u),
                    radius = 50f * u
                ),
                radius = 45f * u,
                center = Offset(cx, cy)
            )

            // Ornate mandala rays
            drawMandalaRays(cx, cy, 49f * u, count = 12, color = gold.copy(alpha = if (locked) 0.25f else 0.5f), u = u)

            // Metallic rim
            drawCircle(
                brush = Brush.linearGradient(
                    colors = if (locked) listOf(gold.copy(alpha = 0.5f), gold.copy(alpha = 0.25f), gold.copy(alpha = 0.5f))
                    else listOf(MedallionGoldBright, MedallionGoldRim, MedallionGoldDeep, MedallionGoldBright),
                    start = Offset(cx - 45f * u, cy - 45f * u),
                    end = Offset(cx + 45f * u, cy + 45f * u)
                ),
                radius = 45f * u,
                center = Offset(cx, cy),
                style = Stroke(width = 1.3f * u)
            )

            // Inner starry dashed ring
            drawCircle(
                color = gold.copy(alpha = if (locked) 0.35f else 0.65f),
                radius = 40.5f * u,
                center = Offset(cx, cy),
                style = Stroke(
                    width = 0.65f * u,
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(1.4f * u, 2.8f * u))
                )
            )

            // Centered Anjali Mudra (Namaste) emblem
            val iconScale = if (isBig) 1.08f * u else 1.02f * u
            drawNamasteIcon(
                cx = cx,
                cy = cy + 1.2f * u,
                scale = iconScale,
                color = gold,
                locked = locked
            )
        }
    }
}

/** Compact 34×44dp album gem art: mini line-art posture once collected, or `?` when hidden/missed. */
@Composable
fun MiniAlbumGemArt(
    card: WeeklyCardItem,
    palette: RewardPalette,
    width: Dp = 34.dp,
    height: Dp = 44.dp
) {
    val ink = remember(palette) { palette.inkColor }
    if (card.state != WeeklyCardState.CLAIMED) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.size(width, height)
        ) {
            Text(
                text = "?",
                fontFamily = PlayfairDisplayFontFamily,
                fontWeight = FontWeight.SemiBold,
                fontSize = 18.sp,
                color = if (card.state == WeeklyCardState.READY) {
                    Color.White
                } else {
                    Color(0xFF786C60).copy(alpha = 0.55f)
                }
            )
        }
    } else {
        Canvas(modifier = Modifier.size(width, height)) {
            val u = min(size.width / 34f, size.height / 44f)
            drawCircle(
                color = PaperLight,
                radius = 14.5f * u,
                center = Offset(17f * u, 22f * u)
            )
            drawCircle(
                color = Color.White.copy(alpha = 0.7f),
                radius = 14.5f * u,
                center = Offset(17f * u, 22f * u),
                style = Stroke(width = 1f * u)
            )
            drawYogaFigure(
                poseId = card.poseId,
                cx = 17f * u,
                groundY = 31.5f * u,
                maxW = 21f * u,
                maxH = 19f * u,
                ink = ink,
                paper = PaperLight,
                lineWidth = 0.68f * u,
                flip = card.flip
            )
        }
    }
}
