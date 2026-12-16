package com.unscroll.app.ui.screens

import android.provider.Settings
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.unscroll.app.data.IdeaKind
import com.unscroll.app.data.IdeaSpin
import com.unscroll.app.service.SoundFx
import com.unscroll.app.ui.components.Confetti
import com.unscroll.app.ui.components.ConfettiBurst
import com.unscroll.app.ui.components.IdeaIcon
import com.unscroll.app.ui.components.NeoShadowSurface
import com.unscroll.app.ui.theme.BorderWidth
import com.unscroll.app.ui.theme.DisplayFontFamily
import com.unscroll.app.ui.theme.Ink
import com.unscroll.app.ui.theme.Lime
import com.unscroll.app.ui.theme.Orange
import com.unscroll.app.ui.theme.PillShape
import com.unscroll.app.ui.theme.TileShape
import com.unscroll.app.ui.theme.White
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin

/*
 * The idea machine on the Pause screen (2.6.5, developer idea): after the breath it pops in,
 * pulls its own lever and spins the user's "Do this instead" ideas. Three reels of idea
 * pictures stop one by one on the same picture, and the idea shows on the display below.
 * Pull the lever (drag it down, or tap it) for another idea, up to 3 times; "I'll do it"
 * leaves the app and is counted in the weekly report.
 *
 * ScrollNah's own look on purpose: idea pictures, never 777s, coins or "jackpot", and only a
 * few spins, so it can't become a little slot machine of its own. The rules are in
 * data/IdeaSpin.kt. With "Remove animations" on it lands straight away.
 */

private val ReelHeight = 64.dp
private const val FIRST_REEL_ITEMS = 14 // pictures that pass on the first reel
private const val NEXT_REEL_EXTRA = 4   // each next reel runs a few more, so they stop one by one

/** One reel: where it is (in pictures) and which picture it shows where. */
private class ReelState(val reel: Int) {
    val position = Animatable(0f)
    var shownIndex by mutableIntStateOf(0)
    var shownKind by mutableStateOf<IdeaKind?>(null)
    var targetIndex by mutableIntStateOf(Int.MIN_VALUE)
    var targetKind by mutableStateOf<IdeaKind?>(null)

    fun kindAt(i: Int): IdeaKind = when (i) {
        targetIndex -> targetKind ?: IdeaSpin.filler(reel, i)
        shownIndex -> shownKind ?: IdeaSpin.filler(reel, i)
        else -> IdeaSpin.filler(reel, i)
    }
}

/**
 * The machine. Shows nothing with no ideas. [onPick] = "I'll do it" on the idea showing.
 * [wide] = the sideways layout (reels and idea side by side, no sign), for landscape.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun IdeaMachine(ideas: List<String>, modifier: Modifier = Modifier, wide: Boolean = false, onPick: (String) -> Unit) {
    if (ideas.isEmpty()) return
    val context = LocalContext.current
    val haptics = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val motionOn = remember {
        Settings.Global.getFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) > 0f
    }
    val latestIdeas by rememberUpdatedState(ideas)
    val ideaCount = ideas.distinct().size

    // Saved across rotation: the idea showing, spins left and the ideas shown so far.
    var current by rememberSaveable { mutableStateOf<String?>(null) }
    var pullsLeft by rememberSaveable { mutableIntStateOf(IdeaSpin.PULLS) }
    var shown by rememberSaveable { mutableStateOf(listOf<String>()) }
    var spinning by remember { mutableStateOf(false) }
    var landings by remember { mutableIntStateOf(0) } // a new confetti burst for each landing

    val reels = remember { List(3) { ReelState(it) } }
    val lever = remember { Animatable(0f) }       // 0 = up, 1 = pulled all the way down
    val entrance = remember { Animatable(if (motionOn && current == null) 0.3f else 1f) }
    val inView = remember { BringIntoViewRequester() } // small phones: scroll the page so the machine shows

    // All three reels spin and stop one by one on [idea]'s picture.
    suspend fun spinTo(idea: String) {
        val kind = IdeaKind.of(idea)
        coroutineScope {
            reels.forEachIndexed { i, reel ->
                launch {
                    val from = reel.position.value.roundToInt()
                    val to = from + FIRST_REEL_ITEMS + i * NEXT_REEL_EXTRA
                    reel.targetIndex = to
                    reel.targetKind = kind
                    if (motionOn) {
                        // Fast, then slowing down, a little past the picture, then a bouncy settle.
                        reel.position.animateTo(to + 0.22f, tween(760 + i * 230, easing = CubicBezierEasing(0.25f, 0.1f, 0.2f, 1f)))
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        reel.position.animateTo(to.toFloat(), spring(dampingRatio = 0.4f, stiffness = Spring.StiffnessMedium))
                    } else {
                        reel.position.snapTo(to.toFloat())
                    }
                    reel.shownIndex = to
                    reel.shownKind = kind
                }
            }
        }
    }

    // A spin: the lever goes down (if it isn't already), springs back, and the reels spin.
    fun spin(byLever: Boolean) {
        if (spinning) return
        val next = IdeaSpin.next(latestIdeas, current, shown) ?: return
        spinning = true
        if (byLever) pullsLeft -= 1
        scope.launch {
            SoundFx.play(context, SoundFx.Sfx.POKE)
            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
            if (motionOn) lever.animateTo(1f, tween(170)) else lever.snapTo(0f)
            launch { lever.animateTo(0f, spring(dampingRatio = 0.35f, stiffness = Spring.StiffnessLow)) }
            spinTo(next)
            current = next
            shown = shown + next
            spinning = false
            landings += 1
            SoundFx.play(context, SoundFx.Sfx.HAPPY)
            delay(250) // the idea can take two lines: keep the whole machine in view
            inView.bringIntoView()
        }
    }

    // Pop in, then the machine pulls its own lever. After a rotation, the saved idea shows as it was.
    LaunchedEffect(Unit) {
        val saved = current
        if (saved != null) {
            reels.forEach { it.shownKind = IdeaKind.of(saved) }
            return@LaunchedEffect
        }
        launch {
            delay(60) // once it has its size
            inView.bringIntoView()
        }
        if (motionOn) {
            launch { entrance.animateTo(1f, spring(dampingRatio = 0.45f, stiffness = Spring.StiffnessMediumLow)) }
            delay(380)
        }
        spin(byLever = false)
    }

    val canPull = IdeaSpin.canPull(ideaCount, pullsLeft, spinning)
    val hint = IdeaSpin.hint(ideaCount, pullsLeft)
    val leverTravelPx = with(LocalDensity.current) { 64.dp.toPx() }

    NeoShadowSurface(
        modifier = modifier
            .widthIn(max = 400.dp)
            .fillMaxWidth()
            .bringIntoViewRequester(inView)
            .graphicsLayer {
                // The pop-in: grows from small with a bounce and a little tilt.
                scaleX = entrance.value
                scaleY = entrance.value
                rotationZ = (1f - entrance.value) * -10f
                alpha = min(1f, entrance.value * 1.6f)
            },
        shape = RoundedCornerShape(24.dp),
        backgroundColor = Lime
    ) {
        Box {
            // The parts: the reels with the lever, the display with the idea, and "I'll do it".
            val reelsAndLever: @Composable (Modifier) -> Unit = { rowModifier ->
                Row(rowModifier, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    // The reels window (the display below says the idea, so TalkBack skips this).
                    Row(
                        Modifier
                            .weight(1f)
                            .clip(TileShape)
                            .background(White, TileShape)
                            .border(BorderWidth, Ink, TileShape)
                            .clearAndSetSemantics {}
                    ) {
                        reels.forEachIndexed { i, reel ->
                            if (i > 0) Box(Modifier.width(BorderWidth).height(ReelHeight).background(Ink))
                            Reel(reel, Modifier.weight(1f))
                        }
                    }
                    // The lever: drag it down or tap it.
                    Lever(
                        pull = lever.value,
                        enabled = canPull,
                        modifier = Modifier
                            .width(48.dp)
                            .height(ReelHeight + 36.dp)
                            .pointerInput(canPull) {
                                if (!canPull) return@pointerInput
                                detectVerticalDragGestures(
                                    onDragEnd = {
                                        if (lever.value > 0.45f) spin(byLever = true)
                                        else scope.launch { lever.animateTo(0f, spring(dampingRatio = 0.5f)) }
                                    },
                                    onDragCancel = { scope.launch { lever.animateTo(0f) } },
                                    onVerticalDrag = { change, dy ->
                                        change.consume()
                                        scope.launch { lever.snapTo((lever.value + dy / leverTravelPx).coerceIn(0f, 1f)) }
                                    }
                                )
                            }
                            .clickable(enabled = canPull, role = Role.Button, onClickLabel = "spin again") { spin(byLever = true) }
                            .semantics {
                                contentDescription = "Lever"
                                stateDescription = hint
                            }
                    )
                }
            }
            val ideaDisplay: @Composable () -> Unit = {
                // The display: the idea, in lime on ink. Read out when it changes.
                val display = if (spinning || current == null) "Spinning..." else current.orEmpty()
                Box(
                    Modifier
                        .fillMaxWidth()
                        .heightIn(min = 46.dp)
                        .background(Ink, TileShape)
                        .padding(horizontal = 14.dp, vertical = 8.dp)
                        .semantics { liveRegion = LiveRegionMode.Polite },
                    contentAlignment = Alignment.Center
                ) {
                    AnimatedContent(
                        targetState = display,
                        transitionSpec = { (fadeIn(tween(180)) + scaleIn(initialScale = 0.7f)) togetherWith fadeOut(tween(90)) },
                        label = "idea"
                    ) { text ->
                        Text(
                            text,
                            color = Lime,
                            fontWeight = FontWeight.Bold,
                            fontSize = 18.sp,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.alpha(if (text == "Spinning...") 0.6f else 1f)
                        )
                    }
                }
            }
            val doIt: @Composable () -> Unit = {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    val ready = !spinning && current != null
                    NeoShadowSurface(shape = PillShape, backgroundColor = Orange, shadowOffset = 3.dp, modifier = Modifier.alpha(if (ready) 1f else 0.5f)) {
                        Box(
                            Modifier
                                .heightIn(min = 44.dp)
                                .clip(PillShape)
                                .clickable(enabled = ready, role = Role.Button) { current?.let(onPick) }
                                .padding(horizontal = 18.dp, vertical = 10.dp),
                            contentAlignment = Alignment.Center
                        ) { Text("I'll do it", fontWeight = FontWeight.Bold, color = Ink) }
                    }
                    Text(if (wide) IdeaSpin.shortHint(ideaCount, pullsLeft) else hint, fontSize = 13.sp, color = Ink, modifier = Modifier.weight(1f))
                }
            }
            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (wide) {
                    // Sideways: side by side and without the sign, so it fits above the buttons.
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        reelsAndLever(Modifier.weight(1f))
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            ideaDisplay()
                            doIt()
                        }
                    }
                } else {
                    // The sign on top.
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .background(Ink, TileShape)
                            .padding(vertical = 4.dp)
                            .semantics { contentDescription = "Idea machine" },
                        contentAlignment = Alignment.Center
                    ) {
                        Text("IDEA MACHINE", color = Lime, fontFamily = DisplayFontFamily, fontSize = 18.sp, letterSpacing = 2.sp)
                    }
                    reelsAndLever(Modifier)
                    ideaDisplay()
                    doIt()
                }
            }
            // A small burst of confetti each time it lands (none with "Remove animations").
            if (landings > 0) key(landings) { ConfettiBurst(Confetti.IDEA, origin = null, modifier = Modifier.matchParentSize()) }
        }
    }
}

/** One reel: pictures rolling down past the window, shaded at the top and bottom like a drum. */
@Composable
private fun Reel(state: ReelState, modifier: Modifier) {
    Box(
        modifier
            .height(ReelHeight)
            .clipToBounds()
            .drawWithContent {
                drawContent()
                drawRect(
                    Brush.verticalGradient(
                        0f to Ink.copy(alpha = 0.22f),
                        0.3f to Ink.copy(alpha = 0f),
                        0.7f to Ink.copy(alpha = 0f),
                        1f to Ink.copy(alpha = 0.22f)
                    )
                )
            },
        contentAlignment = Alignment.Center
    ) {
        val position = state.position.value
        val base = floor(position).toInt()
        for (i in base - 1..base + 2) {
            val offset = position - i // 0 = in the middle; positive = further down
            if (abs(offset) > 1.3f) continue
            key(i) {
                IdeaIcon(
                    state.kindAt(i),
                    size = 34.dp,
                    tint = Ink,
                    modifier = Modifier.graphicsLayer {
                        translationY = offset * ReelHeight.toPx()
                        // Smaller and flatter towards the edges, like on a turning drum.
                        val edge = min(1f, abs(offset))
                        scaleY = 1f - 0.35f * edge
                        alpha = 1f - 0.4f * edge
                    }
                )
            }
        }
    }
}

/** The lever on the side: a stick with an orange ball that swings down towards you when pulled. */
@Composable
private fun Lever(pull: Float, enabled: Boolean, modifier: Modifier) {
    Canvas(modifier) {
        val cx = size.width / 2f
        val baseY = size.height * 0.62f
        val length = size.height * 0.45f
        val angle = pull * PI
        val knobY = baseY - length * cos(angle).toFloat()
        val knobRadius = 12.dp.toPx() * (1f + 0.25f * sin(angle).toFloat()) // closer to you halfway down
        val alpha = if (enabled) 1f else 0.45f
        drawLine(Ink, Offset(cx, baseY), Offset(cx, knobY), strokeWidth = 6.dp.toPx(), cap = StrokeCap.Round)
        // The block the lever turns in.
        drawRoundRect(
            Ink,
            topLeft = Offset(cx - 10.dp.toPx(), baseY - 14.dp.toPx()),
            size = Size(20.dp.toPx(), 28.dp.toPx()),
            cornerRadius = CornerRadius(6.dp.toPx())
        )
        drawCircle(Orange.copy(alpha = alpha), knobRadius, Offset(cx, knobY))
        drawCircle(Ink, knobRadius, Offset(cx, knobY), style = Stroke(BorderWidth.toPx()))
        drawCircle(White.copy(alpha = 0.8f * alpha), knobRadius * 0.3f, Offset(cx - knobRadius * 0.35f, knobY - knobRadius * 0.35f))
    }
}
