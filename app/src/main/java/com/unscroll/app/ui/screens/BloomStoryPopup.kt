package com.unscroll.app.ui.screens

import android.provider.Settings
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.inset
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.unscroll.app.data.BloomStory
import com.unscroll.app.data.BloomStory.Scene
import com.unscroll.app.data.Growth
import com.unscroll.app.data.MascotReward
import com.unscroll.app.data.MascotTheme
import com.unscroll.app.data.MoodLevel
import com.unscroll.app.service.SoundFx
import com.unscroll.app.ui.components.CelebrationPopup
import com.unscroll.app.ui.components.Confetti
import com.unscroll.app.ui.mascot.LocalMascot
import com.unscroll.app.ui.mascot.MascotPose
import com.unscroll.app.ui.mascot.drawMascot
import com.unscroll.app.ui.theme.Brown
import com.unscroll.app.ui.theme.Ink
import com.unscroll.app.ui.theme.Lilac
import com.unscroll.app.ui.theme.Lime
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.sin

/**
 * Bloomy's catch-up pop-up on Home (2.3.4): plays what happened to the pot since Home last showed it
 * ([BloomStory.Plan]) once, while Bloomy says what happened. A new flower opens petal by petal; a full
 * pot moves onto the garden shelf and a new seed sprouts; a lost flower drops a petal and sinks back
 * into the soil (calm: a lilac card, no confetti, no sound). Tapping the picture skips to the end.
 * With "Remove animations" on, the final picture shows straight away.
 * [gardenPots] = pots in the garden now (the shelf shows the newest few).
 */
@Composable
internal fun BloomStoryDialog(plan: BloomStory.Plan, gardenPots: Int, onDone: () -> Unit, onOpenGarden: () -> Unit) {
    val popup = plan.popup ?: return
    val context = LocalContext.current
    val motionOn = remember {
        Settings.Global.getFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) > 0f
    }
    val total = plan.seconds
    val clock = remember { Animatable(if (motionOn) 0f else total) }
    val scope = rememberCoroutineScope()
    val celebrate = popup.mood == BloomStory.Mood.CELEBRATE
    // The confetti and the happy sound come the moment the (first) flower opens.
    val burstMs = if (motionOn) START_MS + (celebrationMoment(plan) * 1000).toLong() else 0L
    LaunchedEffect(Unit) {
        if (!motionOn) return@LaunchedEffect
        delay(START_MS)
        clock.animateTo(total, tween((total * 1000).toInt(), easing = LinearEasing))
    }
    LaunchedEffect(Unit) {
        if (!celebrate) return@LaunchedEffect // calm news: no sound
        delay(burstMs)
        SoundFx.play(context, SoundFx.Sfx.HAPPY)
    }
    val reward = LocalMascot.current.reward?.takeIf { it.theme == MascotTheme.BLOOMY } // keeps a pot colour
    CelebrationPopup(
        confetti = if (!celebrate) null else if (popup.toGarden) Confetti.FULL_POT else Confetti.FLOWER,
        confettiDelayMs = burstMs,
        cardColor = if (celebrate) Lime else Lilac,
        title = popup.title,
        text = popup.text,
        onDismiss = onDone,
        picture = { modifier ->
            Canvas(
                modifier
                    .size(240.dp, 170.dp)
                    .semantics { contentDescription = "Bloomy's pot" }
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClickLabel = "skip to the end"
                    ) { scope.launch { clock.snapTo(total) } }
            ) {
                drawStory(plan, clock.value, gardenPots, reward)
            }
        },
        buttons = {
            if (popup.toGarden) {
                TextButton(onClick = { onDone(); onOpenGarden() }) {
                    Text("See my garden", fontWeight = FontWeight.Bold, color = Ink)
                }
            }
            TextButton(onClick = onDone) { Text(if (celebrate) "Yay!" else "Okay", fontWeight = FontWeight.Bold, color = Ink) }
        }
    )
}

/** A short pause before the story starts, so the pop-up is settled. */
private const val START_MS = 350L

/** Seconds into the story when the first flower is fully open (or 0 without one). */
private fun celebrationMoment(plan: BloomStory.Plan): Float {
    var t = 0f
    for (scene in plan.scenes) {
        when (scene) {
            is Scene.Bloom -> return t + scene.seconds * OPEN_SHARE
            is Scene.FullPot -> return t + scene.seconds * POT_OPEN
            else -> t += scene.seconds
        }
    }
    return 0f
}

// Shares of a scene's time.
private const val OPEN_SHARE = 0.8f // a flower opening, then a short hold
private const val POT_OPEN = 0.35f   // full pot: the 4th flower opens...
private const val POT_SWAY = 0.5f    // ...all flowers sway...
private const val POT_MOVE = 0.78f   // ...the pot moves to the shelf, then a new seed sprouts

private fun ease(x: Float): Float {
    val c = x.coerceIn(0f, 1f)
    return c * c * (3f - 2f * c)
}

private fun part(p: Float, from: Float, to: Float) = ((p - from) / (to - from)).coerceIn(0f, 1f)

/** Draws the story at [time] seconds: the scene playing then, or the final pot after the last one. */
private fun DrawScope.drawStory(plan: BloomStory.Plan, time: Float, gardenPots: Int, reward: MascotReward?) {
    val sway = sin(time * 2.2f) * 0.6f // the plant is alive: a gentle breeze
    var start = 0f
    for (scene in plan.scenes) {
        val p = (time - start) / scene.seconds
        if (p < 1f) {
            drawScene(scene, p.coerceAtLeast(0f), sway, gardenPots, reward)
            return
        }
        start += scene.seconds
    }
    // The end: the real pot now (with the garden shelf if a pot just moved there).
    val moved = plan.scenes.any { it is Scene.FullPot }
    if (moved) shelf(gardenPots)
    plant(
        plan.endFlowers, if (plan.popup?.mood == BloomStory.Mood.CALM) MoodLevel.HAPPY else MoodLevel.THRIVING,
        MascotPose(sway = sway, bud = plan.endDays / Growth.DAYS_PER_FLOWER.toFloat()), reward, withShelf = moved
    )
}

private fun DrawScope.drawScene(scene: Scene, p: Float, sway: Float, gardenPots: Int, reward: MascotReward?) {
    when (scene) {
        is Scene.Bud -> {
            val from = scene.fromDays / Growth.DAYS_PER_FLOWER.toFloat()
            val to = scene.toDays / Growth.DAYS_PER_FLOWER.toFloat()
            // Shrinking: a little wobble as it goes.
            val wobble = if (scene.shrinks) sin(p * PI.toFloat() * 3f) * 0.03f * (1f - p) else 0f
            plant(
                scene.flowers, MoodLevel.HAPPY,
                MascotPose(sway = sway, bud = (from + (to - from) * ease(p) + wobble).coerceAtLeast(0f)), reward
            )
        }
        is Scene.Bloom -> {
            val open = ease(p / OPEN_SHARE)
            // A little hop of the pot once the flower is open.
            val hop = if (p > OPEN_SHARE) sin(part(p, OPEN_SHARE, 1f) * PI.toFloat()) * 8.dp.toPx() else 0f
            plant(scene.flowers, MoodLevel.THRIVING, MascotPose(sway = sway, opening = open), reward, lift = hop)
        }
        is Scene.Lose -> {
            // A petal drifts down, the flower closes and sinks; Bloomy blinks at the end and smiles.
            val blink = if (p in 0.86f..0.93f) 0.1f else 1f
            plant(
                scene.flowers, MoodLevel.HAPPY,
                MascotPose(
                    sway = sway * 0.5f,
                    petalFall = part(p, 0f, 0.65f),
                    retract = ease(part(p, 0.2f, 1f)),
                    eyeOpen = blink
                ),
                reward
            )
        }
        is Scene.FullPot -> fullPot(p, sway, gardenPots, reward)
    }
}

/** The 4th flower opens, all four sway, the pot shrinks onto the garden shelf, a new seed sprouts. */
private fun DrawScope.fullPot(p: Float, sway: Float, gardenPots: Int, reward: MascotReward?) {
    when {
        p < POT_OPEN -> plant(Growth.MAX_FLOWERS, MoodLevel.THRIVING, MascotPose(sway = sway, opening = ease(p / POT_OPEN)), reward)
        p < POT_SWAY -> {
            val dance = sin(part(p, POT_OPEN, POT_SWAY) * PI.toFloat() * 4f) * 1.6f
            plant(Growth.MAX_FLOWERS, MoodLevel.THRIVING, MascotPose(sway = dance, twinkle = 1.15f), reward)
        }
        p < POT_MOVE -> {
            shelf(gardenPots - 1)
            val q = ease(part(p, POT_SWAY, POT_MOVE))
            val (bigLeft, bigTop, big) = plantBox(withShelf = false)
            val (slotLeft, slotTop, small) = shelfSlot(0)
            plantAt(
                bigLeft + (slotLeft - bigLeft) * q, bigTop + (slotTop - bigTop) * q, big + (small - big) * q,
                Growth.MAX_FLOWERS, MoodLevel.THRIVING, MascotPose(), reward
            )
        }
        else -> {
            shelf(gardenPots) // the full pot sits on the shelf now
            // A new pot drops in from above with a small bounce, then the seed sprouts.
            val q = part(p, POT_MOVE, 1f)
            val drop = (1f - ease(q / 0.45f)) * size.height * 0.6f
            val bounce = if (q in 0.45f..0.7f) sin(part(q, 0.45f, 0.7f) * PI.toFloat()) * 6.dp.toPx() else 0f
            plant(
                0, MoodLevel.HAPPY,
                MascotPose(sway = sway, sprout = ease(part(q, 0.55f, 1f))), reward, lift = drop + bounce, withShelf = true
            )
        }
    }
}

/** Where the plant stands: a square in the middle (smaller while the garden shelf shows below it). */
private fun DrawScope.plantBox(withShelf: Boolean): Triple<Float, Float, Float> {
    val side = size.height * if (withShelf) 0.68f else 0.86f
    return Triple((size.width - side) / 2f, 0f, side)
}

private fun DrawScope.plant(
    flowers: Int, mood: MoodLevel, pose: MascotPose, reward: MascotReward?, lift: Float = 0f, withShelf: Boolean = false
) {
    val (left, top, side) = plantBox(withShelf)
    plantAt(left, top - lift, side, flowers, mood, pose, reward)
}

/** Bloomy drawn into a [side] x [side] square at ([left], [top]) of the canvas. */
private fun DrawScope.plantAt(left: Float, top: Float, side: Float, flowers: Int, mood: MoodLevel, pose: MascotPose, reward: MascotReward?) {
    inset(left, top, size.width - left - side, size.height - top - side) {
        drawMascot(MascotTheme.BLOOMY, mood, flowers, pose = pose, reward = reward)
    }
}

/** The garden shelf along the bottom, with the newest [pots] full pots on it (up to 3, newest on the right). */
private fun DrawScope.shelf(pots: Int) {
    val plankTop = size.height - 9.dp.toPx()
    val inset = 6.dp.toPx()
    drawRoundRect(Brown, Offset(inset, plankTop), Size(size.width - 2 * inset, 7.dp.toPx()), CornerRadius(3.dp.toPx()))
    drawRoundRect(Ink, Offset(inset, plankTop), Size(size.width - 2 * inset, 7.dp.toPx()), CornerRadius(3.dp.toPx()), style = Stroke(2.dp.toPx()))
    for (i in 0 until pots.coerceAtMost(3)) {
        val (left, top, side) = shelfSlot(i)
        plantAt(left, top, side, Growth.MAX_FLOWERS, MoodLevel.HAPPY, MascotPose(), null)
    }
}

/** Slot [i] on the shelf, counted from the right (0 = where the newest pot goes). */
private fun DrawScope.shelfSlot(i: Int): Triple<Float, Float, Float> {
    val side = 40.dp.toPx()
    val gap = 4.dp.toPx()
    val plankTop = size.height - 9.dp.toPx()
    val left = size.width - 10.dp.toPx() - side - i * (side + gap)
    return Triple(left, plankTop - side + 2.dp.toPx(), side)
}
