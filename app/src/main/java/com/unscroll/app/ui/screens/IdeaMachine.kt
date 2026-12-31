package com.unscroll.app.ui.screens

import android.os.SystemClock
import android.provider.Settings
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.shape.GenericShape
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
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.LiveRegionMode
import com.unscroll.app.ui.components.AppTile
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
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
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.drop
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
 * pulls its own lever and rolls its one big barrel, which has the user's "Do this instead"
 * ideas printed on it (picture and words), round and round. It slows down, goes a little past
 * and settles back on one idea, in the lime band between the two pointers. Pull the lever
 * (drag it down, or tap it) to roll again, up to 3 times.
 *
 * Then it prints the idea on a paper ticket (the "ticket printer" design the developer picked,
 * 2026-12-17): the ticket slides out under the machine with the idea and what it opens.
 * Tearing it off (tap it, or pull it down) is "I'll do it": it leaves the app, opens the idea's
 * app if it has one, and is counted in the weekly report.
 *
 * ScrollNah's own look on purpose: idea pictures, never 777s, coins or "jackpot", and only a
 * few rolls, so it can't become a little slot machine of its own. The rules are in
 * data/IdeaSpin.kt. With "Remove animations" on it lands straight away.
 */

private val RowHeight = 56.dp
private const val ROW_DEGREES = 34f // how far round the barrel one row is
private const val MIN_ROWS = 16     // a roll passes at least this many rows

/**
 * The machine. Shows nothing with no ideas. [onPick] = "I'll do it" on the idea showing.
 * [wide] = sideways phones: no sign, a shorter barrel and "I'll do it" beside it, so it fits above the buttons.
 * [first] = the idea to land on first (the one planned for this reason, see PauseSteps); null = any.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun IdeaMachine(
    ideas: List<String>,
    modifier: Modifier = Modifier,
    apps: Map<String, IdeaApp> = emptyMap(),
    wide: Boolean = false,
    first: String? = null,
    onPick: (String) -> Unit
) {
    val list = remember(ideas) { ideas.distinct() }
    if (list.isEmpty()) return
    val context = LocalContext.current
    val haptics = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val motionOn = remember {
        Settings.Global.getFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) > 0f
    }
    val latestList by rememberUpdatedState(list)

    // Saved across rotation: the idea showing, rolls left and the ideas shown so far.
    var current by rememberSaveable { mutableStateOf<String?>(null) }
    var pullsLeft by rememberSaveable { mutableIntStateOf(IdeaSpin.PULLS) }
    var shown by rememberSaveable { mutableStateOf(listOf<String>()) }
    var spinning by remember { mutableStateOf(false) }
    var landings by remember { mutableIntStateOf(0) } // a new confetti burst for each landing

    val position = remember { Animatable(0f) }  // the barrel, in rows rolled (row n shows idea n of the list)
    val lever = remember { Animatable(0f) }     // 0 = up, 1 = pulled all the way down
    val entrance = remember { Animatable(if (motionOn && current == null) 0.3f else 1f) }
    val inView = remember { BringIntoViewRequester() } // small phones: scroll the page so the machine shows
    val ticketInView = remember { BringIntoViewRequester() } // ...and then the whole printed ticket
    val printed = remember { Animatable(if (current != null) 1f else 0f) } // how far the ticket is out (0..1)
    val tear = remember { Animatable(0f) }      // the ticket being torn off: 0 = on the machine, 1 = gone
    var tearing by remember { mutableStateOf(false) }

    // The barrel rolls on to [idea]: fast, slowing down, a little past, then a bouncy settle.
    suspend fun rollTo(idea: String) {
        val all = latestList
        val to = IdeaSpin.landingRow(position.value.roundToInt(), MIN_ROWS, all.indexOf(idea).coerceAtLeast(0), all.size)
        if (motionOn) {
            position.animateTo(to + 0.25f, tween(1300, easing = CubicBezierEasing(0.2f, 0.1f, 0.15f, 1f)))
            position.animateTo(to.toFloat(), spring(dampingRatio = 0.4f, stiffness = Spring.StiffnessMedium))
        } else {
            position.snapTo(to.toFloat())
        }
    }

    // A roll: the lever goes down (if it isn't already), springs back, and the barrel rolls.
    fun spin(byLever: Boolean) {
        if (spinning) return
        val next = IdeaSpin.next(latestList, current, shown, first = first) ?: return
        spinning = true
        if (byLever) pullsLeft -= 1
        scope.launch {
            SoundFx.play(context, SoundFx.Sfx.POKE)
            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
            // The old ticket goes back in while the barrel rolls.
            val retract = launch { if (motionOn) printed.animateTo(0f, tween(180)) else printed.snapTo(0f) }
            if (motionOn) lever.animateTo(1f, tween(170)) else lever.snapTo(0f)
            launch { lever.animateTo(0f, spring(dampingRatio = 0.35f, stiffness = Spring.StiffnessLow)) }
            rollTo(next)
            retract.join() // (without animations nothing waits, so make sure it's in before the new one prints)
            current = next
            shown = shown + next
            spinning = false
            landings += 1
            SoundFx.play(context, SoundFx.Sfx.HAPPY)
            // The new ticket prints out, with a few little buzzes like a printer.
            if (motionOn) {
                launch {
                    repeat(4) {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        delay(130)
                    }
                }
                printed.animateTo(1f, tween(620, easing = CubicBezierEasing(0.3f, 0f, 0.2f, 1f)))
            } else {
                printed.snapTo(1f)
            }
            delay(50) // once the page has its new height
            ticketInView.bringIntoView()
        }
    }

    // Pop in, then the machine pulls its own lever. After a rotation, the saved idea shows as it was.
    LaunchedEffect(Unit) {
        val saved = current
        if (saved != null) {
            position.snapTo(list.indexOf(saved).coerceAtLeast(0).toFloat())
            printed.snapTo(1f)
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

    // A light tick each time a row passes the pointers, like a barrel clicking round.
    LaunchedEffect(Unit) {
        var lastTick = 0L
        snapshotFlow { floor(position.value).toInt() }.drop(1).collect {
            val now = SystemClock.uptimeMillis()
            if (now - lastTick > 60) {
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                lastTick = now
            }
        }
    }

    val ideaCount = list.size
    val canPull = IdeaSpin.canPull(ideaCount, pullsLeft, spinning)
    val hint = if (wide) IdeaSpin.shortHint(ideaCount, pullsLeft) else IdeaSpin.hint(ideaCount, pullsLeft)
    val leverTravelPx = with(LocalDensity.current) { 64.dp.toPx() }
    val tearTravelPx = with(LocalDensity.current) { 110.dp.toPx() }
    val barrelHeight = if (wide) 116.dp else 124.dp
    val spoken = if (spinning || current == null) "Spinning" else current.orEmpty()

    // Tearing the ticket off = "I'll do it" (leaves the app, opening the idea's app if it has one).
    fun tearOff() {
        val idea = current ?: return
        if (tearing || spinning) return
        tearing = true
        scope.launch {
            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
            if (motionOn) tear.animateTo(1f, tween(300))
            onPick(idea)
            // Still here (the preview): put the ticket back.
            delay(400)
            tear.snapTo(0f)
            tearing = false
        }
    }

    // The ticket: prints out from under the machine once the barrel has stopped.
    // [tuck] = how far its top hides under the machine (it takes no room for that part).
    val ticket: @Composable (Modifier, Dp) -> Unit = { mod, tuck ->
        val idea = current
        if (idea != null) {
            Ticket(
                idea = idea,
                app = apps[idea],
                compact = wide,
                modifier = mod
                    .bringIntoViewRequester(ticketInView)
                    .graphicsLayer {
                        // Torn off: it drops away with a little turn and fades.
                        translationY = tear.value * tearTravelPx
                        rotationZ = tear.value * 9f
                        alpha = 1f - ((tear.value - 0.4f) / 0.6f).coerceIn(0f, 1f)
                    }
                    .clipToBounds()
                    .layout { measurable, constraints ->
                        // Only the part that has come out of the printer takes up room.
                        val placeable = measurable.measure(constraints)
                        val out = (placeable.height * printed.value).roundToInt()
                        val tuckPx = tuck.roundToPx()
                        layout(placeable.width, (out - tuckPx).coerceAtLeast(0)) { placeable.place(0, out - placeable.height - tuckPx) }
                    }
                    .pointerInput(spinning) {
                        if (spinning) return@pointerInput
                        detectVerticalDragGestures(
                            onDragEnd = {
                                if (tear.value > 0.3f) tearOff()
                                else scope.launch { tear.animateTo(0f, spring(dampingRatio = 0.5f)) }
                            },
                            onDragCancel = { scope.launch { tear.animateTo(0f) } },
                            onVerticalDrag = { change, dy ->
                                change.consume()
                                scope.launch { tear.snapTo((tear.value + dy / tearTravelPx).coerceIn(0f, 0.6f)) }
                            }
                        )
                    }
                    .clickable(enabled = !spinning, role = Role.Button, onClickLabel = "tear it off") { tearOff() }
                    .semantics {
                        val opens = apps[idea]?.let { ", opens ${it.label}" } ?: ""
                        contentDescription = "Your idea: $idea. I'll do it$opens"
                    }
            )
        }
    }

    // The printer slot the ticket comes out of.
    val slot: @Composable (Modifier) -> Unit = { mod ->
        Box(mod.height(8.dp).background(Ink, PillShape))
    }

    Column(
        modifier = modifier
            .widthIn(max = if (wide) 520.dp else 420.dp)
            .fillMaxWidth()
            .bringIntoViewRequester(inView)
            .graphicsLayer {
                // The pop-in: grows from small with a bounce and a little tilt.
                scaleX = entrance.value
                scaleY = entrance.value
                rotationZ = (1f - entrance.value) * -10f
                alpha = min(1f, entrance.value * 1.6f)
            },
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        NeoShadowSurface(
            modifier = Modifier
                .fillMaxWidth()
                .zIndex(1f), // the ticket comes out from under it
            shape = RoundedCornerShape(24.dp),
            backgroundColor = Lime
        ) {
            Box {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (!wide) {
                        // The sign on top.
                        Box(
                            Modifier
                                .fillMaxWidth()
                                .background(Ink, TileShape)
                                .padding(vertical = 4.dp)
                                .semantics { contentDescription = "Idea printer" },
                            contentAlignment = Alignment.Center
                        ) {
                            Text("IDEA PRINTER", color = Lime, fontFamily = DisplayFontFamily, fontSize = 18.sp, letterSpacing = 2.sp)
                        }
                    }

                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        // The barrel. TalkBack reads the idea it lands on.
                        Barrel(
                            position = position.value,
                            ideas = list,
                            height = barrelHeight,
                            modifier = Modifier
                                .weight(1f)
                                .clearAndSetSemantics {
                                    contentDescription = spoken
                                    liveRegion = LiveRegionMode.Polite
                                }
                        )
                        // The lever: drag it down or tap it.
                        Lever(
                            pull = lever.value,
                            enabled = canPull,
                            modifier = Modifier
                                .width(48.dp)
                                .height(barrelHeight + 12.dp)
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
                        if (wide) {
                            // Sideways: a small printer beside the barrel, so the machine fits above the buttons.
                            Column(
                                Modifier
                                    .width(150.dp)
                                    .height(barrelHeight + 12.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(hint, fontSize = 12.sp, color = Ink, modifier = Modifier.padding(bottom = 4.dp))
                                slot(Modifier.fillMaxWidth())
                                ticket(Modifier.fillMaxWidth(0.88f), 4.dp)
                            }
                        }
                    }

                    if (!wide) {
                        slot(
                            Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 28.dp)
                        )
                        Text(hint, fontSize = 13.sp, color = Ink, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
                    }
                }
                // A small burst of confetti each time it lands (none with "Remove animations").
                if (landings > 0) key(landings) { ConfettiBurst(Confetti.IDEA, origin = null, modifier = Modifier.matchParentSize()) }
            }
        }
        if (!wide) {
            // Out from under the machine, as if from the slot.
            ticket(Modifier.fillMaxWidth(0.8f), 12.dp)
        }
    }
}

/**
 * The paper ticket: the idea, what it opens, and a dashed line to tear along. A zigzag bottom
 * edge like a receipt. [compact] = the small sideways one (the barrel already shows the idea).
 */
@Composable
private fun Ticket(idea: String, app: IdeaApp?, compact: Boolean, modifier: Modifier) {
    Column(
        modifier
            .background(White, TicketShape)
            .border(BorderWidth, Ink, TicketShape)
            .padding(start = 12.dp, end = 12.dp, top = if (compact) 10.dp else 20.dp, bottom = 12.dp), // the top tucks under the machine
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        if (!compact) {
            Text("YOUR IDEA", fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp, color = Ink)
            Text(
                idea,
                fontFamily = DisplayFontFamily,
                fontSize = 20.sp,
                lineHeight = 23.sp,
                color = Ink,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(vertical = 2.dp)
            )
        }
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.padding(top = 2.dp)
        ) {
            if (app != null) AppTile(app.packageName, app.label, size = 22.dp)
            Text(
                when {
                    app != null -> "Opens ${app.label}"
                    compact -> "Goes home"
                    else -> "Goes to your home screen"
                },
                fontSize = if (compact) 12.sp else 13.sp,
                color = Ink,
                textAlign = TextAlign.Center,
                maxLines = if (compact) 1 else 2,
                overflow = TextOverflow.Ellipsis
            )
        }
        // The dashed line to tear along.
        Canvas(
            Modifier
                .fillMaxWidth()
                .padding(top = if (compact) 6.dp else 8.dp, bottom = 6.dp)
                .height(2.dp)
        ) {
            drawLine(
                Ink,
                Offset(0f, size.height / 2f),
                Offset(size.width, size.height / 2f),
                strokeWidth = size.height,
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(6.dp.toPx(), 4.dp.toPx()))
            )
        }
        Text(
            when {
                !compact -> "Tear it off: I'll do it"
                LocalDensity.current.fontScale > 1.15f -> "I'll do it" // the small ticket has no room with large text
                else -> "Tear off: I'll do it"
            },
            fontWeight = FontWeight.Bold,
            fontSize = if (compact) 13.sp else 14.sp,
            color = Ink,
            textAlign = TextAlign.Center
        )
    }
}

/** A straight top (it comes out of the slot) and a zigzag bottom, like a receipt. */
private val TicketShape = GenericShape { size, _ ->
    val tooth = size.width / 24f // about 24 teeth across, on any screen
    val depth = tooth * 0.45f
    moveTo(0f, 0f)
    lineTo(size.width, 0f)
    lineTo(size.width, size.height - depth)
    var x = size.width
    var down = true
    while (x > 0f) {
        x = (x - tooth / 2f).coerceAtLeast(0f)
        lineTo(x, if (down) size.height else size.height - depth)
        down = !down
    }
    close()
}

/**
 * The barrel: rows of ideas (picture + words) on a turning drum. Each row is placed and tilted
 * by its angle round the drum, so rows above and below the middle squash and fade away.
 * A lime band and two pointers mark where the idea lands.
 */
@Composable
private fun Barrel(position: Float, ideas: List<String>, height: Dp, modifier: Modifier) {
    val rowPx = with(LocalDensity.current) { RowHeight.toPx() }
    val radiusPx = rowPx / Math.toRadians(ROW_DEGREES.toDouble()).toFloat() // so neighbouring rows touch
    Box(
        modifier
            .height(height)
            .clip(TileShape)
            .background(White, TileShape)
            .drawWithContent {
                drawContent()
                // Shade the top and bottom, like the curve of a drum.
                drawRect(
                    Brush.verticalGradient(
                        0f to Ink.copy(alpha = 0.32f),
                        0.3f to Ink.copy(alpha = 0f),
                        0.7f to Ink.copy(alpha = 0f),
                        1f to Ink.copy(alpha = 0.32f)
                    )
                )
                // The two pointers at the sides of the middle row.
                val mid = size.height / 2f
                val w = 9.dp.toPx()
                val h = 9.dp.toPx()
                drawPath(Path().apply { moveTo(0f, mid - h); lineTo(w, mid); lineTo(0f, mid + h); close() }, Ink)
                drawPath(Path().apply { moveTo(size.width, mid - h); lineTo(size.width - w, mid); lineTo(size.width, mid + h); close() }, Ink)
            }
            .border(BorderWidth, Ink, TileShape),
        contentAlignment = Alignment.Center
    ) {
        // Where the idea lands.
        Box(
            Modifier
                .fillMaxWidth()
                .height(RowHeight)
                .background(Lime.copy(alpha = 0.5f))
        )
        val base = floor(position).toInt()
        for (i in base - 2..base + 3) {
            val angle = (position - i) * ROW_DEGREES // 0 = in the middle; positive = further down
            if (abs(angle) >= 80f) continue
            key(i) {
                val idea = ideas[Math.floorMod(i, ideas.size)]
                Row(
                    Modifier
                        .fillMaxWidth()
                        .height(RowHeight)
                        .graphicsLayer {
                            val radians = Math.toRadians(angle.toDouble())
                            translationY = (radiusPx * sin(radians)).toFloat()
                            rotationX = -angle
                            cameraDistance = 14f * density
                            alpha = 1f - 0.55f * min(1f, abs(angle) / 70f)
                        }
                        .padding(horizontal = 18.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    IdeaIcon(IdeaKind.of(idea), size = 26.dp, tint = Ink)
                    Text(
                        idea,
                        color = Ink,
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp,
                        lineHeight = 19.sp,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

/** The lever on the side: a stick with an orange ball that swings down towards you when pulled. */
@Composable
private fun Lever(pull: Float, enabled: Boolean, modifier: Modifier) {
    Canvas(modifier) {
        val cx = size.width / 2f
        val baseY = size.height * 0.6f
        val length = size.height * 0.42f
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
