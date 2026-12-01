package com.unscroll.app.ui.mascot

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.clipRect
import com.unscroll.app.data.Growth
import com.unscroll.app.data.MoodLevel
import com.unscroll.app.ui.theme.Brown
import com.unscroll.app.ui.theme.CheekPink
import com.unscroll.app.ui.theme.DryPetal
import com.unscroll.app.ui.theme.Ink
import com.unscroll.app.ui.theme.Lilac
import com.unscroll.app.ui.theme.Lime
import com.unscroll.app.ui.theme.Orange
import com.unscroll.app.ui.theme.PaleLeaf
import com.unscroll.app.ui.theme.PalePetal
import com.unscroll.app.ui.theme.Soil
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

/**
 * Bloomy, a plant in a pot with a face, on the 140x140 grid.
 * [flowers] is the growth stage: 0 = sprout with two leaves, 1-4 = that many flowers.
 * [budDays] = good days toward the next flower (0-6): a new stem grows taller with a bud that
 * swells a little each day, so the plant visibly grows during the week. A full pot has no bud.
 * The mood changes how the plant stands (upright, leaning, bending, hanging) and its colours.
 */
internal fun DrawScope.drawBloomy(
    s: Float, mood: MoodLevel, flowers: Int, onOrange: Boolean, pose: MascotPose, budDays: Int = 0,
    potOverride: Color? = null // a pot colour earned with streaks
) {
    val potColor = potOverride ?: if (onOrange) Lilac else Orange
    val plantColor = when (mood) {
        MoodLevel.WORRIED -> PaleLeaf
        MoodLevel.OVER -> Brown
        else -> Lime
    }
    val shape = PlantShape.of(mood)
    val count = flowers.coerceIn(0, Growth.MAX_FLOWERS)
    val sway = pose.sway * 4f // degrees

    // Growth moments (pose): the newest flower opening, or closing and sinking back into the soil.
    val opening = pose.opening.coerceIn(0f, 1f)
    val retract = pose.retract.coerceIn(0f, 1f)
    val moment = count > 0 && (opening < 1f || retract > 0f)
    // Losing: the flower closes first (0..CLOSE), then its stem sinks while the others make room (CLOSE..1).
    val sink = if (retract > CLOSE) (retract - CLOSE) / (1f - CLOSE) else 0f
    val open = if (retract > 0f) 1f - (retract / CLOSE).coerceAtMost(1f) else opening // how open the newest flower is

    // 0 = no bud, up to 6/7 = almost ready to open (pose.bud animates a day's growth or a shrink).
    val budGrowth = when {
        count >= Growth.MAX_FLOWERS || moment -> 0f
        pose.bud != null -> pose.bud.coerceIn(0f, 1f)
        else -> budDays.coerceIn(0, Growth.DAYS_PER_FLOWER - 1) / Growth.DAYS_PER_FLOWER.toFloat()
    }
    val hasBud = budGrowth > 0f
    // With a bud the plant already has room for the next flower: stems laid out for count + 1.
    val stemCount = if (hasBud) count + 1 else count
    val budIndex = if (hasBud) budStem.getValue(stemCount) else -1
    // The newest flower grew where its bud was: that's the one opening or going away.
    val newest = if (moment) budStem.getValue(count) else -1

    // 1. Stems (their bottoms are hidden by the soil and pot, drawn later).
    val stems: List<Stem> = when {
        stemCount == 0 -> listOf(bend(70f, 52f, shape, sway, sprout = true, grow = pose.sprout.coerceIn(0.02f, 1f)))
        sink > 0f -> sinkingStems(count, newest, sink, shape, sway)
        else -> stemTips.getValue(stemCount).mapIndexed { i, (x, y) ->
            // The bud's stem starts short and reaches full height by the time it flowers.
            val grow = when (i) {
                budIndex -> 0.55f + 0.45f * budGrowth
                newest -> FULL_BUD_STEM + (1f - FULL_BUD_STEM) * opening
                else -> 1f
            }
            bend(x, y, shape, sway, sprout = false, grow = grow)
        }
    }
    val drawStems = stemCount > 0 || pose.sprout > 0.02f
    if (drawStems) stems.forEach { stem ->
        val path = Path().apply {
            moveTo(stem.base.x * s, stem.base.y * s)
            quadraticTo(stem.control.x * s, stem.control.y * s, stem.tip.x * s, stem.tip.y * s)
        }
        drawPath(path, Ink, style = Stroke(6.5f * s, cap = StrokeCap.Round))
        drawPath(path, plantColor, style = Stroke(3.5f * s, cap = StrokeCap.Round))
    }

    // 2. Two leaves: at the top of the sprout, or low on the middle stem.
    val (leftAngle, rightAngle) = shape.leafAngles
    if (stemCount == 0) {
        val grown = pose.sprout.coerceIn(0f, 1f)
        if (grown > 0.05f) {
            val tip = stems[0].tip
            // A wilting sprout's leaves hang sideways (pointing down they'd hide behind the pot).
            val (sproutLeft, sproutRight) = if (mood == MoodLevel.OVER) 165f to 15f else leftAngle to rightAngle
            leaf(tip, sproutLeft + sway, 22f * grown, 9f * grown, plantColor, s)
            leaf(tip, sproutRight + sway, 22f * grown, 9f * grown, plantColor, s)
        }
    } else if (sink > 0f) {
        // The leaves move from the middle stem of the old plant to the middle of the new one.
        val (at, length, width) = sinkingLeaves(count, sink, shape, sway)
        leaf(at, leftAngle + sway, length, width, plantColor, s)
        leaf(at, rightAngle + sway, length, width, plantColor, s)
    } else {
        val at = stems[(stemCount - 1) / 2].pointAt(0.35f)
        leaf(at, leftAngle + sway, 18f, 7f, plantColor, s)
        leaf(at, rightAngle + sway, 18f, 7f, plantColor, s)
    }

    // 3. Flowers on the stem tips, and the bud on its own stem.
    stems.forEachIndexed { i, stem ->
        when {
            i == budIndex -> bud(stem, budGrowth, mood, plantColor, s)
            i == newest && sink > 0f -> if (sink < 0.85f) bud(stem, FULL_BUD * (1f - sink), mood, plantColor, s)
            i == newest && open < 1f -> openingFlower(stem, open, mood, plantColor, s)
            stemCount > 0 -> flower(stem.tip, mood, s)
        }
    }

    // 4. Pot: soil, body, rim (a new colour can paint on from the bottom), then the face on the pot.
    drawOval(Soil, topLeft = pt(36f, 78.5f, s), size = Size(68f * s, 9f * s))
    drawOval(Ink, topLeft = pt(36f, 78.5f, s), size = Size(68f * s, 9f * s), style = Stroke(2f * s))
    val paint = pose.potPaint.coerceIn(0f, 1f)
    val oldColor = pose.potPaintFrom
    if (oldColor != null && paint < 1f) {
        pot(oldColor, s)
        clipRect(top = (136f - (136f - 82f) * paint) * s) { pot(potColor, s) }
    } else {
        pot(potColor, s)
    }
    face(mood, 70f, 115f, 0.5f, s, pose)

    // 5. Extras for the mood.
    when (mood) {
        MoodLevel.THRIVING -> {
            sparkle(18f, 24f, 6f * pose.twinkle, s)
            sparkle(124f, 22f, 7f * pose.twinkle, s)
            sparkle(128f, 72f, 5f * pose.twinkle, s)
        }
        MoodLevel.WORRIED -> drop(103f, 101f, 4f, s)
        MoodLevel.OVER -> if (count > 0) {
            fallenPetal(17f, 133f, s)
            fallenPetal(113f, 135f, s)
            fallenPetal(126f, 130f, s)
        }
        else -> {}
    }

    // 6. A petal drifting down from the newest flower (losing it), drawn in front of everything.
    if (pose.petalFall >= 0f && count > 0) fallingPetal(count, pose.petalFall.coerceIn(0f, 1f), mood, shape, s)
}

/** The pot's body and rim. */
private fun DrawScope.pot(color: Color, s: Float) {
    val body = Path().apply {
        moveTo(38f * s, 96f * s)
        lineTo(102f * s, 96f * s)
        lineTo(95f * s, 132f * s)
        quadraticTo(94f * s, 136f * s, 90f * s, 136f * s)
        lineTo(50f * s, 136f * s)
        quadraticTo(46f * s, 136f * s, 45f * s, 132f * s)
        close()
    }
    outlined(body, color, s)
    val rim = Path().apply { addRoundRect(RoundRect(32f * s, 82f * s, 108f * s, 96f * s, CornerRadius(4f * s))) }
    outlined(rim, color, s)
}

/** Losing a flower: the share of the time spent closing it before its stem sinks. */
private const val CLOSE = 0.4f

/** A bud the day before it opens (6 of 7 days), and how tall its stem is then. */
private const val FULL_BUD = 6f / 7f
private const val FULL_BUD_STEM = 0.55f + 0.45f * FULL_BUD

/**
 * The stems while the newest flower sinks into the soil ([sink] 0..1): its stem shortens, and the
 * others move from where they stand with [count] flowers to where they stand with one fewer.
 * Losing the only flower leaves the sprout, so that stem shrinks to the sprout's height instead.
 */
private fun sinkingStems(count: Int, newest: Int, sink: Float, shape: PlantShape, sway: Float): List<Stem> {
    if (count == 1) {
        val from = bend(70f, 24f, shape, sway, sprout = false)
        val to = bend(70f, 52f, shape, sway, sprout = true)
        return listOf(lerp(from, to, sink))
    }
    val before = stemTips.getValue(count)
    val after = stemTips.getValue(count - 1)
    var j = 0
    return before.mapIndexed { i, (x, y) ->
        if (i == newest) {
            bend(x, y, shape, sway, sprout = false, grow = 1f - sink)
        } else {
            val (tx, ty) = after[j++]
            bend(x + (tx - x) * sink, y + (ty - y) * sink, shape, sway, sprout = false)
        }
    }
}

/** Where the two leaves sit while a flower sinks: from the old plant's middle stem to the new one's. */
private fun sinkingLeaves(count: Int, sink: Float, shape: PlantShape, sway: Float): Triple<Offset, Float, Float> {
    val before = stemTips.getValue(count).map { (x, y) -> bend(x, y, shape, sway, sprout = false) }
    val from = before[(count - 1) / 2].pointAt(0.35f)
    if (count == 1) {
        // Becoming a sprout: the leaves climb to the top and grow to sprout size.
        val to = bend(70f, 52f, shape, sway, sprout = true).tip
        return Triple(from + (to - from) * sink, 18f + 4f * sink, 7f + 2f * sink)
    }
    val after = stemTips.getValue(count - 1).map { (x, y) -> bend(x, y, shape, sway, sprout = false) }
    val to = after[(count - 2) / 2].pointAt(0.35f)
    return Triple(from + (to - from) * sink, 18f, 7f)
}

private fun lerp(a: Stem, b: Stem, t: Float) = Stem(
    a.base + (b.base - a.base) * t,
    a.control + (b.control - a.control) * t,
    a.tip + (b.tip - a.tip) * t
)

/**
 * The newest flower part-way open ([open] 0..1): first a closed bud that swells, then the green
 * sepals fold back while the petals unfold one after another around the centre.
 */
private fun DrawScope.openingFlower(stem: Stem, open: Float, mood: MoodLevel, plantColor: Color, s: Float) {
    if (open < 0.3f) {
        // The bud swells a little just before it opens.
        val swell = FULL_BUD + 0.12f * kotlin.math.sin((open / 0.3f) * Math.PI.toFloat())
        bud(stem, swell.coerceAtMost(1f), mood, plantColor, s)
        return
    }
    val e = (open - 0.3f) / 0.7f // 0..1
    if (e < 0.6f) bud(stem, FULL_BUD * (1f - e / 0.6f), mood, plantColor, s) // the sepals fold away
    flower(stem.tip, mood, s, e)
}

/** A petal falling from the newest flower ([p] 0..1), zig-zagging down to the ground beside the pot. */
private fun DrawScope.fallingPetal(count: Int, p: Float, mood: MoodLevel, shape: PlantShape, s: Float) {
    val index = budStem.getValue(count)
    val (x, y) = stemTips.getValue(count)[index]
    val start = bend(x, y, shape, 0f, sprout = false).tip
    val side = if (start.x >= 70f) 1f else -1f
    val end = Offset(70f + side * 52f, 133f)
    val fall = p * p * (3f - 2f * p) // eases in and out
    val drift = kotlin.math.sin(p * 3f * Math.PI.toFloat()) * 7f * (1f - p)
    val at = Offset(start.x + (end.x - start.x) * p + drift, start.y + (end.y - start.y) * fall)
    val alpha = if (p > 0.85f) (1f - p) / 0.15f else 1f
    val color = when (mood) {
        MoodLevel.WORRIED -> PalePetal
        MoodLevel.OVER -> DryPetal
        else -> CheekPink
    }
    rotate(p * 220f * side, pivot = at * s) {
        drawOval(color, topLeft = pt(at.x - 4.5f, at.y - 2.8f, s), size = Size(9f * s, 5.6f * s), alpha = alpha)
        drawOval(Ink, topLeft = pt(at.x - 4.5f, at.y - 2.8f, s), size = Size(9f * s, 5.6f * s), alpha = alpha, style = Stroke(1.5f * s))
    }
}

/** Which stem carries the bud when there are this many stems (the newest-looking one). */
private val budStem = mapOf(1 to 0, 2 to 1, 3 to 1, 4 to 2)

/** Where each stem would end on a healthy plant, for 1-4 flowers. */
private val stemTips = mapOf(
    1 to listOf(70f to 24f),
    2 to listOf(54f to 32f, 88f to 26f),
    3 to listOf(46f to 38f, 70f to 20f, 96f to 34f),
    4 to listOf(40f to 44f, 60f to 22f, 82f to 18f, 102f to 40f)
)

/**
 * How the plant stands in each mood.
 * [bendOut] = how far stems bend away from the middle (degrees), [lean] = all stems tip right,
 * [height] = stem length factor, [leafAngles] = leaf directions (0 = right, -90 = up, 90 = down).
 */
private data class PlantShape(val bendOut: Float, val lean: Float, val height: Float, val leafAngles: Pair<Float, Float>) {
    companion object {
        fun of(mood: MoodLevel) = when (mood) {
            MoodLevel.THRIVING -> PlantShape(0f, 0f, 1.04f, -145f to -35f)
            MoodLevel.HAPPY -> PlantShape(0f, 0f, 1f, -150f to -30f)
            MoodLevel.OKAY -> PlantShape(0f, 12f, 0.98f, -138f to -18f)
            MoodLevel.WORRIED -> PlantShape(40f, 0f, 0.92f, 175f to 5f)
            MoodLevel.OVER -> PlantShape(105f, 0f, 0.8f, 140f to 40f)
        }
    }
}

/** A stem as a curve: from [base] towards [control], ending at [tip]. */
private class Stem(val base: Offset, val control: Offset, val tip: Offset) {
    /** A point along the curve: t = 0 at the base, 1 at the tip. */
    fun pointAt(t: Float): Offset {
        val u = 1f - t
        return base * (u * u) + control * (2f * u * t) + tip * (t * t)
    }
}

private fun rad(degrees: Float) = Math.toRadians(degrees.toDouble()).toFloat()

/**
 * Turns a healthy stem (from the soil up to (tipX, tipY)) into the stem for this mood.
 * Outer stems bend more than the middle ones so drooping flowers don't pile up.
 */
private fun bend(tipX: Float, tipY: Float, shape: PlantShape, sway: Float, sprout: Boolean, grow: Float = 1f): Stem {
    val baseX = 70f + (tipX - 70f) * 0.15f
    val baseY = 86f
    val dx = tipX - baseX
    val dy = baseY - tipY
    val length = hypot(dx, dy) * shape.height * grow
    val upright = atan2(dx, dy) // 0 = straight up, positive = leaning right

    val outward = if (tipX >= 70f) 1f else -1f
    val factor = when {
        sprout -> 0.45f
        kotlin.math.abs(tipX - 70f) < 15f -> 0.7f
        else -> 1f
    }
    val keepUpright = (1f - shape.bendOut / 150f).coerceAtLeast(0.2f)
    val angle = upright * keepUpright + rad(outward * shape.bendOut * factor + shape.lean + sway)
    val controlAngle = upright + rad((shape.lean + sway) * 0.5f)

    return Stem(
        base = Offset(baseX, baseY),
        control = Offset(baseX + 0.55f * length * sin(controlAngle), baseY - 0.55f * length * cos(controlAngle)),
        tip = Offset(baseX + length * sin(angle), baseY - length * cos(angle))
    )
}

/** A pointed leaf growing from [at] in the direction [angle] (degrees). */
private fun DrawScope.leaf(at: Offset, angle: Float, length: Float, width: Float, color: Color, s: Float) {
    val dir = Offset(cos(rad(angle)), sin(rad(angle)))
    val normal = Offset(-dir.y, dir.x)
    val mid = at + dir * (length / 2f)
    val end = at + dir * length
    val a = mid + normal * width
    val b = mid - normal * width
    val path = Path().apply {
        moveTo(at.x * s, at.y * s)
        quadraticTo(a.x * s, a.y * s, end.x * s, end.y * s)
        quadraticTo(b.x * s, b.y * s, at.x * s, at.y * s)
        close()
    }
    outlined(path, color, s, 2f)
}

/** A flower: round petals around an orange centre. Sadder moods = fewer, smaller, paler petals. */
private fun DrawScope.flower(center: Offset, mood: MoodLevel, s: Float, open: Float = 1f) {
    data class Look(val petals: Int, val radius: Float, val distance: Float, val color: Color, val startAngle: Float)
    val look = when (mood) {
        MoodLevel.THRIVING -> Look(6, 6.5f, 7.5f, CheekPink, -90f)
        MoodLevel.HAPPY -> Look(5, 6.5f, 7.5f, CheekPink, -90f)
        MoodLevel.OKAY -> Look(5, 6f, 7f, CheekPink, -70f)
        MoodLevel.WORRIED -> Look(5, 5.5f, 6.5f, PalePetal, 90f)
        MoodLevel.OVER -> Look(3, 5f, 6f, DryPetal, 90f)
    }
    repeat(look.petals) { i ->
        // Opening (open < 1): each petal unfolds a moment after the one before.
        val k = if (open >= 1f) 1f else ((open * 1.4f) - i * 0.4f / look.petals).coerceIn(0f, 1f)
        if (k <= 0f) return@repeat
        val a = rad(look.startAngle + i * 360f / look.petals)
        val c = center + Offset(cos(a), sin(a)) * (look.distance * k)
        drawCircle(look.color, look.radius * k * s, c * s)
        drawCircle(Ink, look.radius * k * s, c * s, style = Stroke(2f * s))
    }
    val middle = (if (mood == MoodLevel.THRIVING) 5.5f else 5f) * (open * 1.5f).coerceAtMost(1f)
    if (middle <= 0.3f) return
    drawCircle(Orange, middle * s, center * s)
    drawCircle(Ink, middle * s, center * s, style = Stroke(2f * s))
}

/**
 * A closed flower bud at the end of [stem]: two green sepals hugging a petal-coloured tip.
 * [growth] (0-1) makes it bigger and shows more colour; it points the way the stem grows.
 */
private fun DrawScope.bud(stem: Stem, growth: Float, mood: MoodLevel, plantColor: Color, s: Float) {
    val tip = stem.tip
    // Direction the stem is growing at its tip (so a drooping stem's bud hangs).
    val along = tip - stem.pointAt(0.9f)
    val dir = along / along.getDistance().coerceAtLeast(0.01f)
    val angle = Math.toDegrees(atan2(dir.y, dir.x).toDouble()).toFloat()
    val size = 4.5f + 4.5f * growth
    val petal = when (mood) {
        MoodLevel.WORRIED -> PalePetal
        MoodLevel.OVER -> DryPetal
        else -> CheekPink
    }
    // The coloured tip peeks out more as the bud grows.
    val center = tip + dir * (size * 0.9f)
    drawCircle(petal, size * s, center * s)
    drawCircle(Ink, size * s, center * s, style = Stroke(2f * s))
    leaf(tip, angle - 38f, size * 1.7f, size * 0.55f, plantColor, s)
    leaf(tip, angle + 38f, size * 1.7f, size * 0.55f, plantColor, s)
}

/** A dry petal lying on the ground (wilting). */
private fun DrawScope.fallenPetal(cx: Float, cy: Float, s: Float) {
    drawOval(DryPetal, topLeft = pt(cx - 4.5f, cy - 2.5f, s), size = Size(9f * s, 5f * s))
    drawOval(Ink, topLeft = pt(cx - 4.5f, cy - 2.5f, s), size = Size(9f * s, 5f * s), style = Stroke(1.5f * s))
}
